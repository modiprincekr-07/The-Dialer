package com.modiprincekr.thedialer.ai

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Base64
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
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

enum class VoiceLanguageMode(
    val id: String,
    val chipLabel: String,
    val displayLabel: String,
    val cactusLangCode: String?,
    val bhashiniSourceLang: String,
    val androidLocaleTag: String
) {
    AUTO_HINGLISH(
        id = "auto_hinglish",
        chipLabel = "Auto/Hinglish",
        displayLabel = "Auto / Hinglish (IN)",
        cactusLangCode = null,
        bhashiniSourceLang = "hi",
        androidLocaleTag = "en-IN"
    ),
    HINDI(
        id = "hindi",
        chipLabel = "हिन्दी",
        displayLabel = "Hindi (हिन्दी)",
        cactusLangCode = "hi",
        bhashiniSourceLang = "hi",
        androidLocaleTag = "hi-IN"
    ),
    ENGLISH(
        id = "english",
        chipLabel = "EN",
        displayLabel = "English (IN)",
        cactusLangCode = "en",
        bhashiniSourceLang = "en",
        androidLocaleTag = "en-IN"
    );

    companion object {
        fun fromId(id: String?): VoiceLanguageMode =
            entries.firstOrNull { it.id == id } ?: AUTO_HINGLISH
    }
}

/**
 * Offline Speech-to-Text engine backed by Cactus Whistle / Multilingual Whisper (`whisper-tiny-multilingual`,
 * `whisper-base-multilingual`, `whistle`) plus optional opt-in Bhashini ULCA ASR cloud fallback.
 *
 * Lifecycle guarantees:
 * - Never captures audio without `RECORD_AUDIO` permission check.
 * - Bounds capture buffer to `MAX_RECORDING_SECONDS` so memory stays deterministic across 4GB-12GB RAM tiers.
 * - Always stops and releases `AudioRecord` inside `finally`.
 * - Enforces RAM-tier idle unload after transcription completes.
 */
object WhistleVoiceEngine {

    private const val WHISTLE_MODEL_ID = "whistle"
    private const val WHISPER_TINY_MULTI_ID = "whisper-tiny-multilingual"
    private const val WHISPER_BASE_MULTI_ID = "whisper-base-multilingual"

    private const val BHASHINI_PIPELINE_URL =
        "https://meity-auth.ulcacontrib.org/ulca/apis/v0/model/getModelsPipeline"

    private const val SAMPLE_RATE_HZ = 16_000
    private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
    private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
    private const val MAX_RECORDING_SECONDS = 25
    private const val MAX_SAMPLES = SAMPLE_RATE_HZ * MAX_RECORDING_SECONDS

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var captureJob: Job? = null
    private val isCapturing = AtomicBoolean(false)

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

    fun isBhashiniConfigured(context: Context): Boolean {
        val prefs = PreferenceManager(context.applicationContext)
        val enabled = prefs.getBoolean(PreferenceManager.KEY_BHASHINI_ENABLED, false)
        val userId = prefs.getString(PreferenceManager.KEY_BHASHINI_USER_ID, "")?.trim().orEmpty()
        val apiKey = prefs.getString(PreferenceManager.KEY_BHASHINI_API_KEY, "")?.trim().orEmpty()
        return enabled && userId.isNotBlank() && apiKey.isNotBlank()
    }

    /**
     * Resolves the best local downloaded Cactus speech model for the active RAM tier & language mode.
     * Note: Hindi avoids the English/European-only 7-language `whistle` model unless multilingual Whisper is present.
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
            VoiceLanguageMode.HINDI -> {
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
            VoiceLanguageMode.AUTO_HINGLISH -> {
                if (profile.tier == RamTier.BUDGET_4GB) {
                    listOfNotNull(
                        WHISPER_TINY_MULTI_ID.takeIf { hasTinyMulti },
                        WHISPER_BASE_MULTI_ID.takeIf { hasBaseMulti },
                        WHISTLE_MODEL_ID.takeIf { hasWhistle && !isBhashiniConfigured(appCtx) }
                    )
                } else {
                    listOfNotNull(
                        WHISPER_BASE_MULTI_ID.takeIf { hasBaseMulti },
                        WHISPER_TINY_MULTI_ID.takeIf { hasTinyMulti },
                        WHISTLE_MODEL_ID.takeIf { hasWhistle && !isBhashiniConfigured(appCtx) }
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

    /**
     * True when the on-device AudioRecord voice recorder can handle speech input via either
     * a downloaded offline Cactus speech model OR user-configured Bhashini ULCA ASR.
     */
    fun canUseOfflineWhistle(context: Context): Boolean {
        val appCtx = context.applicationContext
        val mode = getLanguageMode(appCtx)
        val offlineModelReady = CactusRuntimeBridge.isNativeAvailable &&
            DeviceCapabilityDetector.canRunAiInference(appCtx) &&
            resolveOfflineSpeechModelId(appCtx, mode) != null
        return offlineModelReady || isBhashiniConfigured(appCtx)
    }

    fun activeBadgeForCurrentSetup(context: Context): String {
        val appCtx = context.applicationContext
        val mode = getLanguageMode(appCtx)
        val modelId = if (CactusRuntimeBridge.isNativeAvailable && DeviceCapabilityDetector.canRunAiInference(appCtx)) {
            resolveOfflineSpeechModelId(appCtx, mode)
        } else {
            null
        }
        return when {
            modelId == WHISPER_BASE_MULTI_ID || modelId == WHISPER_TINY_MULTI_ID -> "Offline • Whisper"
            modelId == WHISTLE_MODEL_ID -> "Offline • Whistle"
            isBhashiniConfigured(appCtx) -> "Bhashini ASR"
            else -> "Offline • Voice"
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
        if (!canUseOfflineWhistle(appCtx)) {
            onError("Offline voice model is unavailable")
            return
        }

        val initialMode = getLanguageMode(appCtx)
        cancelListening()
        _partialOrFinalText.value = ""
        _amplitude.value = 0f
        _isListening.value = true
        _isTranscribing.value = false
        _activeEngineLabel.value = activeBadgeForCurrentSetup(appCtx)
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
            // Read latest mode in case user toggled language pill mid-capture
            val activeMode = getLanguageMode(appCtx)
            _activeEngineLabel.value = activeBadgeForCurrentSetup(appCtx)
            val chosenModelId = if (CactusRuntimeBridge.isNativeAvailable && DeviceCapabilityDetector.canRunAiInference(appCtx)) {
                resolveOfflineSpeechModelId(appCtx, activeMode)
            } else {
                null
            }

            var spoken = ""
            var lastErr: String? = null

            if (chosenModelId != null) {
                val pcmFloat = toNormalizedFloatArray(pcmChunks, totalSamples)
                val profile = DeviceCapabilityDetector.detect(appCtx)
                val result = CactusRuntimeBridge.transcribePcm(
                    context = appCtx,
                    modelId = chosenModelId,
                    pcm16k = pcmFloat,
                    language = activeMode.cactusLangCode
                )
                CactusRuntimeBridge.scheduleAutoUnload(profile.idleUnloadMs)
                spoken = result.getOrNull()?.let { parseTranscriptText(it) }.orEmpty()
                lastErr = result.exceptionOrNull()?.message
            }

            if (spoken.isBlank() && isBhashiniConfigured(appCtx)) {
                val wavBytes = encodePcmChunksToWav(pcmChunks, totalSamples)
                val bhashiniResult = transcribeViaBhashiniUlca(
                    context = appCtx,
                    wavBytes = wavBytes,
                    sourceLanguage = activeMode.bhashiniSourceLang
                )
                spoken = bhashiniResult.getOrNull().orEmpty()
                if (spoken.isBlank()) {
                    lastErr = bhashiniResult.exceptionOrNull()?.message ?: lastErr
                }
            }

            pcmChunks.clear()

            withContext(Dispatchers.Main) {
                _partialOrFinalText.value = spoken
                _isTranscribing.value = false
                _activeEngineLabel.value = null
                if (spoken.isNotBlank()) {
                    onResult(spoken)
                } else {
                    onError(lastErr ?: "Could not recognize speech ($initialMode)")
                }
            }
        }
    }

    /**
     * Stops microphone capture cleanly and lets the background coroutine finish offline transcription.
     */
    fun stopAndTranscribe() {
        isCapturing.set(false)
    }

    /**
     * Aborts capture or pending transcription immediately and releases microphone hardware.
     */
    fun cancelListening() {
        isCapturing.set(false)
        captureJob?.cancel()
        captureJob = null
        resetState()
    }

    private fun resetState() {
        _isListening.value = false
        _isTranscribing.value = false
        _amplitude.value = 0f
        _activeEngineLabel.value = null
    }

    private fun transcribeViaBhashiniUlca(
        context: Context,
        wavBytes: ByteArray,
        sourceLanguage: String
    ): Result<String> = runCatching {
        val prefs = PreferenceManager(context.applicationContext)
        val userId = prefs.getString(PreferenceManager.KEY_BHASHINI_USER_ID, "")?.trim().orEmpty()
        val apiKey = prefs.getString(PreferenceManager.KEY_BHASHINI_API_KEY, "")?.trim().orEmpty()
        require(userId.isNotBlank() && apiKey.isNotBlank()) { "Bhashini credentials missing" }

        // Step 1: Query Bhashini ULCA pipeline config for ASR compute endpoint
        val pipelinePayload = JSONObject().apply {
            put("pipelineTasks", JSONArray().apply {
                put(JSONObject().apply {
                    put("taskType", "asr")
                    put("config", JSONObject().apply {
                        put("language", JSONObject().apply {
                            put("sourceLanguage", sourceLanguage)
                        })
                    })
                })
            })
            put("pipelineRequestConfig", JSONObject().apply {
                put("pipelineId", "64392f96daac500b55c543cd")
            })
        }

        val configResp = httpPostJson(
            url = BHASHINI_PIPELINE_URL,
            bodyJson = pipelinePayload.toString(),
            headers = mapOf(
                "userID" to userId,
                "ulcaApiKey" to apiKey
            )
        )
        val configJson = JSONObject(configResp)
        val endpointObj = configJson.optJSONObject("pipelineInferenceAPIEndPoint")
        val callbackUrl = endpointObj?.optString("callbackUrl", "").orEmpty()
        val authHeaderName = endpointObj?.optJSONObject("inferenceApiKey")?.optString("name", "Authorization").orEmpty()
        val authHeaderVal = endpointObj?.optJSONObject("inferenceApiKey")?.optString("value", "").orEmpty()
        val serviceId = configJson.optJSONArray("pipelineResponseConfig")
            ?.optJSONObject(0)
            ?.optJSONArray("config")
            ?.optJSONObject(0)
            ?.optString("serviceId", "").orEmpty()

        require(callbackUrl.isNotBlank() && serviceId.isNotBlank()) {
            "Bhashini ASR service unavailable for '$sourceLanguage'"
        }

        // Step 2: Execute Bhashini compute ASR call
        val audioB64 = Base64.encodeToString(wavBytes, Base64.NO_WRAP)
        val computePayload = JSONObject().apply {
            put("pipelineTasks", JSONArray().apply {
                put(JSONObject().apply {
                    put("taskType", "asr")
                    put("config", JSONObject().apply {
                        put("language", JSONObject().apply {
                            put("sourceLanguage", sourceLanguage)
                        })
                        put("serviceId", serviceId)
                        put("audioFormat", "wav")
                        put("samplingRate", SAMPLE_RATE_HZ)
                    })
                })
            })
            put("inputData", JSONObject().apply {
                put("audio", JSONArray().apply {
                    put(JSONObject().apply {
                        put("audioContent", audioB64)
                    })
                })
            })
        }

        val computeHeaders = if (authHeaderName.isNotBlank() && authHeaderVal.isNotBlank()) {
            mapOf(authHeaderName to authHeaderVal)
        } else {
            emptyMap()
        }
        val computeResp = httpPostJson(
            url = callbackUrl,
            bodyJson = computePayload.toString(),
            headers = computeHeaders
        )
        val transcript = JSONObject(computeResp)
            .optJSONArray("pipelineResponse")
            ?.optJSONObject(0)
            ?.optJSONArray("output")
            ?.optJSONObject(0)
            ?.optString("source", "")
            ?.trim()
            .orEmpty()
        require(transcript.isNotBlank()) { "Bhashini returned empty transcript" }
        transcript
    }

    private fun httpPostJson(
        url: String,
        bodyJson: String,
        headers: Map<String, String>
    ): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 15_000
            doInput = true
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        return try {
            conn.outputStream.use { os ->
                os.write(bodyJson.toByteArray(Charsets.UTF_8))
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code: ${responseText.take(120)}")
            }
            responseText
        } finally {
            conn.disconnect()
        }
    }

    private fun encodePcmChunksToWav(chunks: List<ShortArray>, totalSamples: Int): ByteArray {
        val dataSize = totalSamples * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1) // PCM format
            putShort(1) // Mono
            putInt(SAMPLE_RATE_HZ)
            putInt(SAMPLE_RATE_HZ * 2) // Byte rate
            putShort(2) // Block align
            putShort(16) // Bits per sample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        val out = ByteArrayOutputStream(44 + dataSize)
        out.write(header)
        val sampleBuf = ByteBuffer.allocate(2).order(ByteOrder.LITTLE_ENDIAN)
        var written = 0
        for (chunk in chunks) {
            for (sample in chunk) {
                if (written >= totalSamples) break
                sampleBuf.clear()
                sampleBuf.putShort(sample)
                out.write(sampleBuf.array())
                written++
            }
        }
        return out.toByteArray()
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
