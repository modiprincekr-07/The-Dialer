package com.modiprincekr.thedialer.ai

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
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

/**
 * Phase 4 Offline Speech-to-Text engine backed by Cactus Whistle (`whistle` 16 kHz PCM model).
 *
 * Lifecycle guarantees:
 * - Never captures audio without `RECORD_AUDIO` permission check.
 * - Bounds capture buffer to `MAX_RECORDING_SECONDS` so memory stays deterministic across 4GB-12GB RAM tiers.
 * - Always stops and releases `AudioRecord` inside `finally`.
 * - Enforces RAM-tier idle unload after transcription completes.
 */
object WhistleVoiceEngine {

    private const val WHISTLE_MODEL_ID = "whistle"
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

    fun hasRecordAudioPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

    /**
     * True only when the native `cactus` library is loaded, the `whistle` model is downloaded
     * locally, and Battery/Thermal Guard permits AI inference.
     */
    fun canUseOfflineWhistle(context: Context): Boolean {
        val appCtx = context.applicationContext
        return CactusRuntimeBridge.isNativeAvailable &&
            OfflineModelManager.isModelDownloaded(appCtx, WHISTLE_MODEL_ID) &&
            DeviceCapabilityDetector.canRunAiInference(appCtx)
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
            onError("Offline Whistle model is unavailable")
            return
        }

        cancelListening()
        _partialOrFinalText.value = ""
        _amplitude.value = 0f
        _isListening.value = true
        _isTranscribing.value = false
        _activeEngineLabel.value = "Offline • Whistle"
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
            val pcmFloat = toNormalizedFloatArray(pcmChunks, totalSamples)
            pcmChunks.clear()

            val profile = DeviceCapabilityDetector.detect(appCtx)
            val result = CactusRuntimeBridge.transcribePcm(
                context = appCtx,
                modelId = WHISTLE_MODEL_ID,
                pcm16k = pcmFloat
            )
            CactusRuntimeBridge.scheduleAutoUnload(profile.idleUnloadMs)

            val spoken = result.getOrNull()?.let { parseTranscriptText(it) }.orEmpty()
            withContext(Dispatchers.Main) {
                _partialOrFinalText.value = spoken
                _isTranscribing.value = false
                _activeEngineLabel.value = null
                if (spoken.isNotBlank()) {
                    onResult(spoken)
                } else {
                    val errMsg = result.exceptionOrNull()?.message ?: "Could not recognize speech"
                    onError(errMsg)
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
