package com.modiprincekr.thedialer.ai.audio

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

/**
 * Modular coordinator for all speech & audio workflows across The-Dialer:
 * - Short-lived mic capture (`AudioRecord`, released cleanly in `finally`)
 * - VAD noise/silence filtering ([EnergyVadProcessor])
 * - Isolated backend dispatch (`whisper.cpp` GGML vs `Whistle` `.cact` vs headless Android STT)
 * - Hallucination guard + Room vocabulary correction ([TextNormalizerAndCorrectionDict])
 * - Low-confidence / Khortha uncertainty reporting
 */
object AudioPipeline {

    private const val SAMPLE_RATE_HZ = 16_000
    private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
    private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
    private const val MAX_DICTATION_SECONDS = 25
    private const val MAX_SAMPLES = SAMPLE_RATE_HZ * MAX_DICTATION_SECONDS

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val vadProcessor = EnergyVadProcessor()

    private val isCapturing = AtomicBoolean(false)
    private var captureJob: Job? = null

    @Volatile
    private var activeSpeechRecognizer: SpeechRecognizer? = null
    @Volatile
    private var activeUsingHeadlessSr: Boolean = false
    @Volatile
    private var pendingOnResult: ((AsrResult) -> Unit)? = null
    @Volatile
    private var pendingOnError: ((String) -> Unit)? = null
    @Volatile
    private var activePcmCaptureHook: ((FloatArray) -> Unit)? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isTranscribing = MutableStateFlow(false)
    val isTranscribing: StateFlow<Boolean> = _isTranscribing.asStateFlow()

    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    private val _partialOrFinalText = MutableStateFlow("")
    val partialOrFinalText: StateFlow<String> = _partialOrFinalText.asStateFlow()

    private val _activeBackendLabel = MutableStateFlow<String?>(null)
    val activeBackendLabel: StateFlow<String?> = _activeBackendLabel.asStateFlow()

    private val _targetLanguage = MutableStateFlow(TargetSpeechLanguage.AUTO_HINGLISH)
    val targetLanguage: StateFlow<TargetSpeechLanguage> = _targetLanguage.asStateFlow()

    private val _lastResult = MutableStateFlow<AsrResult?>(null)
    val lastResult: StateFlow<AsrResult?> = _lastResult.asStateFlow()

    private val _lastCapturedPcm = MutableStateFlow<FloatArray?>(null)
    val lastCapturedPcm: StateFlow<FloatArray?> = _lastCapturedPcm.asStateFlow()

    fun getTargetLanguage(context: Context): TargetSpeechLanguage {
        val prefs = PreferenceManager(context.applicationContext)
        val raw = prefs.getString(PreferenceManager.KEY_VOICE_LANGUAGE_MODE, TargetSpeechLanguage.AUTO_HINGLISH.code)
        val resolved = TargetSpeechLanguage.fromCode(raw)
        _targetLanguage.value = resolved
        return resolved
    }

    fun setTargetLanguage(context: Context, language: TargetSpeechLanguage) {
        PreferenceManager(context.applicationContext)
            .setString(PreferenceManager.KEY_VOICE_LANGUAGE_MODE, language.code)
        _targetLanguage.value = language
    }

    fun hasRecordAudioPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    fun canUseRecorder(context: Context): Boolean {
        val selection = AsrBackendManager.selectBestBackend(context.applicationContext, getTargetLanguage(context))
        return selection.backendType != AsrBackendType.NONE
    }

    fun activeBadge(context: Context): String =
        AsrBackendManager.selectBestBackend(context.applicationContext, getTargetLanguage(context)).badgeLabel

    @SuppressLint("MissingPermission")
    fun startDictation(
        context: Context,
        languageOverride: TargetSpeechLanguage? = null,
        retainPcmForEval: Boolean = false,
        onResult: (AsrResult) -> Unit,
        onError: (String) -> Unit
    ) {
        val appCtx = context.applicationContext
        if (!hasRecordAudioPermission(appCtx)) {
            onError("Microphone permission is required")
            return
        }

        val lang = languageOverride ?: getTargetLanguage(appCtx)
        val selection = AsrBackendManager.selectBestBackend(appCtx, lang)

        cancelDictation()
        _partialOrFinalText.value = ""
        _amplitude.value = 0f
        _lastCapturedPcm.value = null
        _isListening.value = true
        _isTranscribing.value = false
        pendingOnResult = onResult
        pendingOnError = onError
        activePcmCaptureHook = if (retainPcmForEval) { pcm -> _lastCapturedPcm.value = pcm } else null

        if (selection.backendType == AsrBackendType.WHISPER_CPP || selection.backendType == AsrBackendType.WHISTLE_CACTUS) {
            activeUsingHeadlessSr = false
            _activeBackendLabel.value = selection.badgeLabel
            startOfflinePcmCapture(appCtx, lang, onResult, onError)
        } else if (selection.backendType == AsrBackendType.ANDROID_HEADLESS_STT) {
            activeUsingHeadlessSr = true
            _activeBackendLabel.value = selection.badgeLabel
            startHeadlessSpeechRecognizer(appCtx, lang)
        } else {
            resetUiState()
            onError("Download Whisper Tiny/Base in Offline AI settings for offline speech")
        }
    }

    @SuppressLint("MissingPermission")
    private fun startOfflinePcmCapture(
        appCtx: Context,
        initialLanguage: TargetSpeechLanguage,
        onResult: (AsrResult) -> Unit,
        onError: (String) -> Unit
    ) {
        isCapturing.set(true)
        captureJob = scope.launch {
            var recorder: AudioRecord? = null
            val pcmChunks = ArrayList<ShortArray>(64)
            var totalSamples = 0

            try {
                val minBuf = AudioRecord.getMinBufferSize(SAMPLE_RATE_HZ, CHANNEL_CONFIG, AUDIO_FORMAT)
                    .coerceAtLeast(SAMPLE_RATE_HZ / 2)
                val bufBytes = (minBuf * 2).coerceAtLeast(4096)

                recorder = createAudioRecord(bufBytes)
                if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
                    withContext(Dispatchers.Main) {
                        resetUiState()
                        onError("Could not initialize microphone")
                    }
                    return@launch
                }

                recorder.startRecording()
                val readBuffer = ShortArray(bufBytes / 2)

                while (isActive && isCapturing.get() && totalSamples < MAX_SAMPLES) {
                    val readCount = recorder.read(readBuffer, 0, readBuffer.size)
                    if (readCount > 0) {
                        val takeCount = readCount.coerceAtMost((MAX_SAMPLES - totalSamples).coerceAtLeast(0))
                        if (takeCount > 0) {
                            pcmChunks.add(readBuffer.copyOf(takeCount))
                            totalSamples += takeCount
                            _amplitude.value = computeAmplitude(readBuffer, takeCount)
                        }
                    } else if (readCount < 0) {
                        break
                    }
                }
            } catch (sec: SecurityException) {
                isCapturing.set(false)
                withContext(Dispatchers.Main) {
                    resetUiState()
                    onError(sec.message ?: "Microphone permission denied")
                }
                return@launch
            } catch (t: Throwable) {
                isCapturing.set(false)
                withContext(Dispatchers.Main) {
                    resetUiState()
                    onError(t.message ?: "Microphone audio error")
                }
                return@launch
            } finally {
                runCatching {
                    if (recorder?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                        recorder.stop()
                    }
                }
                runCatching { recorder?.release() }
            }

            if (!isActive) {
                withContext(Dispatchers.Main) { resetUiState() }
                return@launch
            }

            _isListening.value = false
            _amplitude.value = 0f

            if (totalSamples < SAMPLE_RATE_HZ / 5) {
                withContext(Dispatchers.Main) {
                    resetUiState()
                    onError("No speech detected")
                }
                return@launch
            }

            _isTranscribing.value = true
            val rawPcm = toFloatArray(pcmChunks, totalSamples)
            pcmChunks.clear()
            activePcmCaptureHook?.invoke(rawPcm)

            val trimmedPcm = vadProcessor.trimSilence(rawPcm)
            if (trimmedPcm.size < SAMPLE_RATE_HZ / 6) {
                withContext(Dispatchers.Main) {
                    resetUiState()
                    onError("Silence or background noise only — please speak closer to mic")
                }
                return@launch
            }

            val activeLang = getTargetLanguage(appCtx)
            val decodeRes = AsrBackendManager.transcribeOfflinePcm(appCtx, trimmedPcm, activeLang)
            if (decodeRes.isFailure) {
                val msg = decodeRes.exceptionOrNull()?.message ?: "Offline transcription failed"
                withContext(Dispatchers.Main) {
                    resetUiState()
                    onError(msg)
                }
                return@launch
            }

            val raw = decodeRes.getOrThrow()
            val norm = TextNormalizerAndCorrectionDict.normalizeAndCorrect(
                context = appCtx,
                rawText = raw.text,
                language = activeLang,
                noSpeechProb = raw.noSpeechProb,
                confidence = raw.confidence
            )

            val finalText = norm.cleanedText
            val isLowConfidence = norm.hallucinationFiltered ||
                raw.confidence < 0.56f ||
                !activeLang.directOfflineModelSupported

            val uncertaintyMsg = when {
                norm.hallucinationFiltered -> "Filtered likely noise/hallucination text."
                !activeLang.directOfflineModelSupported && raw.confidence < 0.68f ->
                    "${activeLang.displayLabel}: experimental fallback — review or save correction."
                raw.confidence < 0.56f -> "Low speech confidence — review text or save correction."
                else -> null
            }

            val resultObj = AsrResult(
                rawText = raw.text,
                normalizedText = finalText,
                language = activeLang,
                backendUsed = raw.backendType,
                backendLabel = raw.backendLabel,
                confidence = raw.confidence,
                noSpeechProb = raw.noSpeechProb,
                isLowConfidence = isLowConfidence,
                hallucinationFiltered = norm.hallucinationFiltered,
                uncertaintyMessage = uncertaintyMsg,
                correctionsApplied = norm.correctionsApplied,
                audioDurationMs = raw.audioDurationMs,
                transcribeMs = raw.transcribeMs,
                rtf = raw.rtf
            )
            _lastResult.value = resultObj

            withContext(Dispatchers.Main) {
                _partialOrFinalText.value = finalText
                resetUiState()
                if (finalText.isNotBlank()) {
                    onResult(resultObj)
                } else {
                    onError(uncertaintyMsg ?: "No speech detected")
                }
            }
        }
    }

    private fun startHeadlessSpeechRecognizer(appCtx: Context, lang: TargetSpeechLanguage) {
        mainHandler.post {
            val available = runCatching { SpeechRecognizer.isRecognitionAvailable(appCtx) }.getOrDefault(false)
            if (!available) {
                val errCb = pendingOnError
                resetUiState()
                errCb?.invoke("Download Whisper model in Offline AI settings for offline voice typing")
                return@post
            }

            runCatching {
                destroySpeechRecognizerLocked()
                val sr = SpeechRecognizer.createSpeechRecognizer(appCtx)
                activeSpeechRecognizer = sr

                sr.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _isListening.value = true
                        _isTranscribing.value = false
                    }

                    override fun onBeginningOfSpeech() = Unit

                    override fun onRmsChanged(rmsdB: Float) {
                        _amplitude.value = ((rmsdB + 2f) / 10f).coerceIn(0.06f, 1f)
                    }

                    override fun onBufferReceived(buffer: ByteArray?) = Unit

                    override fun onEndOfSpeech() {
                        _isListening.value = false
                        _isTranscribing.value = true
                        _amplitude.value = 0f
                    }

                    override fun onError(error: Int) {
                        val partial = _partialOrFinalText.value.trim()
                        val resCb = pendingOnResult
                        val errCb = pendingOnError
                        destroySpeechRecognizerLocked()
                        resetUiState()
                        if (partial.isNotBlank() && (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)) {
                            finishHeadlessText(appCtx, partial, 0.55f, lang, resCb, errCb)
                        } else {
                            val msg = when (error) {
                                SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error"
                                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required"
                                SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected"
                                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech heard"
                                SpeechRecognizer.ERROR_NETWORK,
                                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Offline speech pack missing — download Whisper in Offline AI"
                                else -> "Voice recognition unavailable (code $error)"
                            }
                            errCb?.invoke(msg)
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val scores = results?.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)
                        val spoken = matches?.firstOrNull()?.trim().orEmpty().ifBlank {
                            _partialOrFinalText.value.trim()
                        }
                        val conf = scores?.firstOrNull()?.takeIf { it in 0f..1f } ?: 0.72f
                        val resCb = pendingOnResult
                        val errCb = pendingOnError
                        destroySpeechRecognizerLocked()
                        resetUiState()
                        finishHeadlessText(appCtx, spoken, conf, lang, resCb, errCb)
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                            .orEmpty()
                        if (partial.isNotBlank()) {
                            _partialOrFinalText.value = partial
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang.androidLocaleTag)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, lang.androidLocaleTag)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                    putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appCtx.packageName)
                }
                sr.startListening(intent)
            }.onFailure { err ->
                val errCb = pendingOnError
                destroySpeechRecognizerLocked()
                resetUiState()
                errCb?.invoke(err.message ?: "Could not start voice input")
            }
        }
    }

    private fun finishHeadlessText(
        appCtx: Context,
        rawText: String,
        confidence: Float,
        lang: TargetSpeechLanguage,
        resCb: ((AsrResult) -> Unit)?,
        errCb: ((String) -> Unit)?
    ) {
        if (rawText.isBlank()) {
            errCb?.invoke("No speech detected")
            return
        }
        scope.launch {
            val norm = TextNormalizerAndCorrectionDict.normalizeAndCorrect(
                context = appCtx,
                rawText = rawText,
                language = lang,
                noSpeechProb = 0f,
                confidence = confidence
            )
            val cleaned = norm.cleanedText
            val isLow = norm.hallucinationFiltered || confidence < 0.56f || !lang.directOfflineModelSupported
            val resultObj = AsrResult(
                rawText = rawText,
                normalizedText = cleaned,
                language = lang,
                backendUsed = AsrBackendType.ANDROID_HEADLESS_STT,
                backendLabel = "In-App • ${lang.chipLabel}",
                confidence = confidence,
                isLowConfidence = isLow,
                hallucinationFiltered = norm.hallucinationFiltered,
                uncertaintyMessage = when {
                    !lang.directOfflineModelSupported -> "${lang.displayLabel}: experimental Hindi phonetic fallback."
                    confidence < 0.56f -> "Low confidence — check spelling."
                    else -> null
                },
                correctionsApplied = norm.correctionsApplied
            )
            _lastResult.value = resultObj
            withContext(Dispatchers.Main) {
                _partialOrFinalText.value = cleaned
                if (cleaned.isNotBlank()) {
                    resCb?.invoke(resultObj)
                } else {
                    errCb?.invoke("No speech detected")
                }
            }
        }
    }

    fun stopAndFinalize() {
        if (activeUsingHeadlessSr) {
            mainHandler.post {
                _isListening.value = false
                _isTranscribing.value = true
                _amplitude.value = 0f
                val partial = _partialOrFinalText.value.trim()
                val sr = activeSpeechRecognizer
                if (sr != null) {
                    runCatching { sr.stopListening() }
                    mainHandler.postDelayed({
                        if (_isTranscribing.value && activeSpeechRecognizer === sr) {
                            val resCb = pendingOnResult
                            val errCb = pendingOnError
                            destroySpeechRecognizerLocked()
                            resetUiState()
                            if (partial.isNotBlank()) {
                                resCb?.invoke(
                                    AsrResult(
                                        rawText = partial,
                                        normalizedText = partial,
                                        language = _targetLanguage.value,
                                        backendUsed = AsrBackendType.ANDROID_HEADLESS_STT,
                                        backendLabel = "In-App • ${_targetLanguage.value.chipLabel}",
                                        confidence = 0.6f,
                                        isLowConfidence = true
                                    )
                                )
                            } else {
                                errCb?.invoke("No speech detected")
                            }
                        }
                    }, 1800L)
                }
            }
        } else {
            isCapturing.set(false)
        }
    }

    fun cancelDictation() {
        isCapturing.set(false)
        captureJob?.cancel()
        captureJob = null
        pendingOnResult = null
        pendingOnError = null
        activePcmCaptureHook = null
        if (Looper.myLooper() == Looper.getMainLooper()) {
            destroySpeechRecognizerLocked()
        } else {
            mainHandler.post { destroySpeechRecognizerLocked() }
        }
        resetUiState()
    }

    suspend fun summarizeAudioUri(
        context: Context,
        uri: Uri,
        language: TargetSpeechLanguage = getTargetLanguage(context)
    ): Result<AudioSummaryResult> = AudioTranscriptSummarizer.summarizeAudioUri(context, uri, language)

    suspend fun releaseAll(reason: String = "Pipeline release") {
        cancelDictation()
        AsrBackendManager.releaseNativeAsr(reason)
    }

    private fun destroySpeechRecognizerLocked() {
        runCatching { activeSpeechRecognizer?.cancel() }
        runCatching { activeSpeechRecognizer?.destroy() }
        activeSpeechRecognizer = null
    }

    private fun resetUiState() {
        _isListening.value = false
        _isTranscribing.value = false
        _amplitude.value = 0f
        _activeBackendLabel.value = null
        activeUsingHeadlessSr = false
    }

    @SuppressLint("MissingPermission")
    private fun createAudioRecord(bufferBytes: Int): AudioRecord? {
        val sources = intArrayOf(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.MIC
        )
        for (source in sources) {
            val candidate = runCatching {
                AudioRecord(source, SAMPLE_RATE_HZ, CHANNEL_CONFIG, AUDIO_FORMAT, bufferBytes)
            }.getOrNull()
            if (candidate != null) {
                if (candidate.state == AudioRecord.STATE_INITIALIZED) return candidate
                runCatching { candidate.release() }
            }
        }
        return null
    }

    private fun computeAmplitude(samples: ShortArray, count: Int): Float {
        if (count <= 0) return 0f
        var sumSq = 0.0
        for (i in 0 until count) {
            val n = samples[i] / 32768.0
            sumSq += n * n
        }
        val rms = sqrt(sumSq / count).toFloat()
        return (rms * 4.5f).coerceIn(0f, 1f)
    }

    private fun toFloatArray(chunks: List<ShortArray>, totalSamples: Int): FloatArray {
        val out = FloatArray(totalSamples)
        var offset = 0
        for (chunk in chunks) {
            for (sample in chunk) {
                if (offset >= totalSamples) break
                out[offset++] = (sample / 32768f).coerceIn(-1f, 1f)
            }
        }
        return out
    }
}
