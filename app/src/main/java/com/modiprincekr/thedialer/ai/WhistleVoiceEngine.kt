package com.modiprincekr.thedialer.ai

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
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
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

enum class VoiceLanguageMode(
    val id: String,
    val chipLabel: String,
    val displayLabel: String,
    val cactusLangCode: String,
    val androidLocaleTag: String
) {
    AUTO_HINGLISH(
        id = "auto_hinglish",
        chipLabel = "Auto/Hinglish",
        displayLabel = "Auto / Hinglish (IN)",
        cactusLangCode = "auto",
        androidLocaleTag = "hi-IN"
    ),
    HINDI(
        id = "hindi",
        chipLabel = "हिन्दी",
        displayLabel = "Hindi (हिन्दी)",
        cactusLangCode = "hi",
        androidLocaleTag = "hi-IN"
    ),
    ENGLISH(
        id = "english",
        chipLabel = "English",
        displayLabel = "English (India)",
        cactusLangCode = "en",
        androidLocaleTag = "en-IN"
    );

    companion object {
        fun fromId(id: String?): VoiceLanguageMode =
            entries.firstOrNull { it.id == id } ?: AUTO_HINGLISH
    }
}

/**
 * In-app Two-Tier Speech-to-Text Engine (Zero external Google popup dialogs):
 * - Tier 1: Offline Whisper Multilingual (`whisper-tiny-multilingual` / `whisper-base-multilingual`)
 *   or `whistle` (fast EN) via `CactusRuntimeBridge`.
 * - Tier 2: Headless in-app `SpeechRecognizer.createSpeechRecognizer(context)` on Main thread with
 *   `EXTRA_LANGUAGE` (`hi-IN` / `en-IN`), `EXTRA_PARTIAL_RESULTS = true`, and `EXTRA_PREFER_OFFLINE = true`.
 */
object WhistleVoiceEngine {

    private const val WHISTLE_MODEL_ID = "whistle"
    private const val WHISPER_TINY_MULTI_ID = "whisper-tiny-multilingual"
    private const val WHISPER_BASE_MULTI_ID = "whisper-base-multilingual"

    private const val SAMPLE_RATE_HZ = 16_000
    private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
    private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
    private const val MAX_RECORDING_SECONDS = 25
    private const val MAX_SAMPLES = SAMPLE_RATE_HZ * MAX_RECORDING_SECONDS

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var captureJob: Job? = null
    private val isCapturing = AtomicBoolean(false)

    @Volatile
    private var activeSpeechRecognizer: SpeechRecognizer? = null
    @Volatile
    private var activeUsingHeadlessSr: Boolean = false
    @Volatile
    private var pendingOnResult: ((String) -> Unit)? = null
    @Volatile
    private var pendingOnError: ((String) -> Unit)? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isTranscribing = MutableStateFlow(false)
    val isTranscribing: StateFlow<Boolean> = _isTranscribing.asStateFlow()

    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    private val _partialOrFinalText = MutableStateFlow("")
    val partialOrFinalText: StateFlow<String> = _partialOrFinalText.asStateFlow()

    private val _activeEngineLabel = MutableStateFlow<String?>(null)
    val activeEngineLabel: StateFlow<String?> = _activeEngineLabel.asStateFlow()

    private val _languageMode = MutableStateFlow(VoiceLanguageMode.AUTO_HINGLISH)
    val languageMode: StateFlow<VoiceLanguageMode> = _languageMode.asStateFlow()

    fun getLanguageMode(context: Context): VoiceLanguageMode {
        val prefs = PreferenceManager(context.applicationContext)
        val resolved = VoiceLanguageMode.fromId(
            prefs.getString(PreferenceManager.KEY_VOICE_LANGUAGE_MODE, VoiceLanguageMode.AUTO_HINGLISH.id)
        )
        _languageMode.value = resolved
        return resolved
    }

    fun setLanguageMode(context: Context, mode: VoiceLanguageMode) {
        PreferenceManager(context.applicationContext)
            .setString(PreferenceManager.KEY_VOICE_LANGUAGE_MODE, mode.id)
        _languageMode.value = mode
    }

    fun cycleLanguageMode(context: Context): VoiceLanguageMode {
        val current = getLanguageMode(context)
        val nextIdx = (current.ordinal + 1) % VoiceLanguageMode.entries.size
        val next = VoiceLanguageMode.entries[nextIdx]
        setLanguageMode(context, next)
        return next
    }

    fun hasRecordAudioPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

    /**
     * Resolves an offline Cactus speech model matching the selected language mode.
     * Note: If Hindi/Auto-Hinglish is chosen without Whisper Multilingual downloaded, returns null so
     * headless Android `SpeechRecognizer` (`hi-IN` offline/in-app) handles Hindi accurately rather
     * than feeding Hindi into the English-only `whistle` model.
     */
    fun resolveOfflineSpeechModelId(
        context: Context,
        mode: VoiceLanguageMode = getLanguageMode(context)
    ): String? {
        val appCtx = context.applicationContext
        val profile = DeviceCapabilityDetector.detect(appCtx)
        val hasBaseMulti = OfflineModelManager.isModelDownloaded(appCtx, WHISPER_BASE_MULTI_ID)
        val hasTinyMulti = OfflineModelManager.isModelDownloaded(appCtx, WHISPER_TINY_MULTI_ID)
        val hasWhistle = OfflineModelManager.isModelDownloaded(appCtx, WHISTLE_MODEL_ID)

        val candidates = when (mode) {
            VoiceLanguageMode.HINDI, VoiceLanguageMode.AUTO_HINGLISH -> {
                if (profile.tier == RamTier.BUDGET_4GB) {
                    listOfNotNull(
                        WHISPER_TINY_MULTI_ID.takeIf { hasTinyMulti },
                        WHISPER_BASE_MULTI_ID.takeIf { hasBaseMulti }
                    )
                } else {
                    listOfNotNull(
                        WHISPER_BASE_MULTI_ID.takeIf { hasBaseMulti },
                        WHISPER_TINY_MULTI_ID.takeIf { hasTinyMulti }
                    )
                }
            }
            VoiceLanguageMode.ENGLISH -> {
                listOfNotNull(
                    WHISTLE_MODEL_ID.takeIf { hasWhistle },
                    WHISPER_TINY_MULTI_ID.takeIf { hasTinyMulti },
                    WHISPER_BASE_MULTI_ID.takeIf { hasBaseMulti }
                )
            }
        }
        return candidates.firstOrNull()
    }

    fun isOfflineModelReady(context: Context): Boolean {
        val appCtx = context.applicationContext
        val mode = getLanguageMode(appCtx)
        return CactusRuntimeBridge.isNativeAvailable &&
            DeviceCapabilityDetector.canRunAiInference(appCtx) &&
            resolveOfflineSpeechModelId(appCtx, mode) != null
    }

    /**
     * True whenever either an offline Cactus Whisper/Whistle model OR Android's headless
     * in-app `SpeechRecognizer` can run inside our inline Voice Pill.
     */
    fun canUseVoiceRecorder(context: Context): Boolean {
        val appCtx = context.applicationContext
        if (isOfflineModelReady(appCtx)) return true
        return runCatching { SpeechRecognizer.isRecognitionAvailable(appCtx) }.getOrDefault(false)
    }

    fun canUseOfflineWhistle(context: Context): Boolean = canUseVoiceRecorder(context)

    fun activeBadgeForCurrentSetup(context: Context): String {
        val appCtx = context.applicationContext
        val mode = getLanguageMode(appCtx)
        val modelId = if (CactusRuntimeBridge.isNativeAvailable && DeviceCapabilityDetector.canRunAiInference(appCtx)) {
            resolveOfflineSpeechModelId(appCtx, mode)
        } else {
            null
        }
        return when (modelId) {
            WHISPER_BASE_MULTI_ID, WHISPER_TINY_MULTI_ID -> "Offline • Whisper"
            WHISTLE_MODEL_ID -> "Offline • Whistle"
            else -> "In-App • ${mode.chipLabel}"
        }
    }

    @SuppressLint("MissingPermission")
    fun startListening(
        context: Context,
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val appCtx = context.applicationContext
        if (!hasRecordAudioPermission(appCtx)) {
            onError("Microphone permission is required")
            return
        }

        val activeMode = getLanguageMode(appCtx)
        val offlineModelId = if (CactusRuntimeBridge.isNativeAvailable && DeviceCapabilityDetector.canRunAiInference(appCtx)) {
            resolveOfflineSpeechModelId(appCtx, activeMode)
        } else {
            null
        }

        cancelListening()
        _partialOrFinalText.value = ""
        _amplitude.value = 0f
        _isListening.value = true
        _isTranscribing.value = false
        pendingOnResult = onResult
        pendingOnError = onError

        if (offlineModelId != null) {
            activeUsingHeadlessSr = false
            _activeEngineLabel.value = if (offlineModelId == WHISTLE_MODEL_ID) "Offline • Whistle" else "Offline • Whisper"
            startOfflinePcmRecording(appCtx, offlineModelId, activeMode, onResult, onError)
        } else {
            activeUsingHeadlessSr = true
            _activeEngineLabel.value = "In-App • ${activeMode.chipLabel}"
            startHeadlessSpeechRecognizer(appCtx, activeMode)
        }
    }

    @SuppressLint("MissingPermission")
    private fun startOfflinePcmRecording(
        appCtx: Context,
        initialModelId: String,
        initialMode: VoiceLanguageMode,
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        isCapturing.set(true)
        captureJob = scope.launch {
            var recorder: AudioRecord? = null
            val pcmChunks = ArrayList<ShortArray>(64)
            var totalSamples = 0

            try {
                val minBufBytes = AudioRecord.getMinBufferSize(
                    SAMPLE_RATE_HZ,
                    CHANNEL_CONFIG,
                    AUDIO_FORMAT
                ).coerceAtLeast(SAMPLE_RATE_HZ / 2)
                val bufferBytes = (minBufBytes * 2).coerceAtLeast(4096)

                recorder = createAudioRecord(bufferBytes)
                if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
                    withContext(Dispatchers.Main) {
                        resetState()
                        onError("Could not initialize microphone")
                    }
                    return@launch
                }

                recorder.startRecording()
                val readBuffer = ShortArray(bufferBytes / 2)

                while (isActive && isCapturing.get() && totalSamples < MAX_SAMPLES) {
                    val readCount = recorder.read(readBuffer, 0, readBuffer.size)
                    if (readCount > 0) {
                        val remaining = (MAX_SAMPLES - totalSamples).coerceAtLeast(0)
                        val takeCount = readCount.coerceAtMost(remaining)
                        if (takeCount > 0) {
                            pcmChunks.add(readBuffer.copyOf(takeCount))
                            totalSamples += takeCount
                            _amplitude.value = computeNormalizedAmplitude(readBuffer, takeCount)
                        }
                    } else if (readCount < 0) {
                        break
                    }
                }
            } catch (sec: SecurityException) {
                isCapturing.set(false)
                withContext(Dispatchers.Main) {
                    resetState()
                    onError(sec.message ?: "Microphone permission denied")
                }
                return@launch
            } catch (t: Throwable) {
                isCapturing.set(false)
                withContext(Dispatchers.Main) {
                    resetState()
                    onError(t.message ?: "Audio capture error")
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
                withContext(Dispatchers.Main) { resetState() }
                return@launch
            }

            _isListening.value = false
            _amplitude.value = 0f

            if (totalSamples < SAMPLE_RATE_HZ / 4) {
                withContext(Dispatchers.Main) {
                    resetState()
                    onError("No speech detected")
                }
                return@launch
            }

            _isTranscribing.value = true
            val currentMode = getLanguageMode(appCtx)
            val chosenModelId = resolveOfflineSpeechModelId(appCtx, currentMode) ?: initialModelId
            val pcmFloat = toNormalizedFloatArray(pcmChunks, totalSamples)
            pcmChunks.clear()

            val profile = DeviceCapabilityDetector.detect(appCtx)
            val result = CactusRuntimeBridge.transcribePcm(
                context = appCtx,
                modelId = chosenModelId,
                pcm16k = pcmFloat,
                language = currentMode.cactusLangCode
            )
            CactusRuntimeBridge.scheduleAutoUnload(profile.idleUnloadMs)

            val spoken = result.getOrNull()?.let { parseTranscriptText(it) }.orEmpty()
            withContext(Dispatchers.Main) {
                _partialOrFinalText.value = spoken
                resetState()
                if (spoken.isNotBlank()) {
                    onResult(spoken)
                } else {
                    val errMsg = result.exceptionOrNull()?.message
                        ?: "Could not recognize speech ($initialMode)"
                    onError(errMsg)
                }
            }
        }
    }

    /**
     * Runs Android's headless background `SpeechRecognizer` directly inside our Voice Pill (zero
     * external Google popup Activity), streaming live partial text and amplitude bars.
     */
    private fun startHeadlessSpeechRecognizer(appCtx: Context, mode: VoiceLanguageMode) {
        mainHandler.post {
            val available = runCatching { SpeechRecognizer.isRecognitionAvailable(appCtx) }.getOrDefault(false)
            if (!available) {
                val errCb = pendingOnError
                resetState()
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
                        resetState()
                        if (partial.isNotBlank() && (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)) {
                            resCb?.invoke(partial)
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
                        val spoken = matches?.firstOrNull()?.trim().orEmpty().ifBlank {
                            _partialOrFinalText.value.trim()
                        }
                        val resCb = pendingOnResult
                        val errCb = pendingOnError
                        destroySpeechRecognizerLocked()
                        resetState()
                        if (spoken.isNotBlank()) {
                            _partialOrFinalText.value = spoken
                            resCb?.invoke(spoken)
                        } else {
                            errCb?.invoke("No speech detected")
                        }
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
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, mode.androidLocaleTag)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, mode.androidLocaleTag)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                    putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appCtx.packageName)
                }
                sr.startListening(intent)
            }.onFailure { err ->
                val errCb = pendingOnError
                destroySpeechRecognizerLocked()
                resetState()
                errCb?.invoke(err.message ?: "Could not start voice input")
            }
        }
    }

    /**
     * Stops active audio capture and finishes transcription (either offline Whisper or headless SpeechRecognizer).
     */
    fun stopAndTranscribe() {
        if (activeUsingHeadlessSr) {
            mainHandler.post {
                _isListening.value = false
                _isTranscribing.value = true
                _amplitude.value = 0f
                val partial = _partialOrFinalText.value.trim()
                val sr = activeSpeechRecognizer
                if (sr != null) {
                    runCatching { sr.stopListening() }
                    // Safety timeout in case OEM recognizer hangs after stopListening()
                    mainHandler.postDelayed({
                        if (_isTranscribing.value && activeSpeechRecognizer === sr) {
                            val resCb = pendingOnResult
                            val errCb = pendingOnError
                            destroySpeechRecognizerLocked()
                            resetState()
                            if (partial.isNotBlank()) {
                                resCb?.invoke(partial)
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

    /**
     * Aborts capture immediately and releases microphone & SpeechRecognizer resources.
     */
    fun cancelListening() {
        isCapturing.set(false)
        captureJob?.cancel()
        captureJob = null
        pendingOnResult = null
        pendingOnError = null
        if (Looper.myLooper() == Looper.getMainLooper()) {
            destroySpeechRecognizerLocked()
        } else {
            mainHandler.post { destroySpeechRecognizerLocked() }
        }
        resetState()
    }

    private fun destroySpeechRecognizerLocked() {
        runCatching { activeSpeechRecognizer?.cancel() }
        runCatching { activeSpeechRecognizer?.destroy() }
        activeSpeechRecognizer = null
    }

    private fun resetState() {
        _isListening.value = false
        _isTranscribing.value = false
        _amplitude.value = 0f
        _activeEngineLabel.value = null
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
                AudioRecord(
                    source,
                    SAMPLE_RATE_HZ,
                    CHANNEL_CONFIG,
                    AUDIO_FORMAT,
                    bufferBytes
                )
            }.getOrNull()
            if (candidate != null) {
                if (candidate.state == AudioRecord.STATE_INITIALIZED) {
                    return candidate
                }
                runCatching { candidate.release() }
            }
        }
        return null
    }

    private fun computeNormalizedAmplitude(samples: ShortArray, count: Int): Float {
        if (count <= 0) return 0f
        var sumSq = 0.0
        for (i in 0 until count) {
            val normalized = samples[i] / 32768.0
            sumSq += normalized * normalized
        }
        val rms = sqrt(sumSq / count).toFloat()
        return (rms * 4.5f).coerceIn(0f, 1f)
    }

    private fun toNormalizedFloatArray(chunks: List<ShortArray>, totalSamples: Int): FloatArray {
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

    private fun parseTranscriptText(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank() || trimmed.startsWith("!ERR")) return ""
        val jsonText = runCatching {
            val start = trimmed.indexOf('{')
            val end = trimmed.lastIndexOf('}')
            if (start >= 0 && end > start) {
                val obj = JSONObject(trimmed.substring(start, end + 1))
                obj.optString("text", "")
                    .ifBlank { obj.optString("transcript", "") }
                    .ifBlank { obj.optString("response", "") }
            } else {
                ""
            }
        }.getOrNull().orEmpty()
        return (if (jsonText.isNotBlank()) jsonText else trimmed)
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
