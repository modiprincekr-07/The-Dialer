package com.modiprincekr.thedialer.ai

import android.content.Context
import android.os.SystemClock
import androidx.annotation.Keep
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.RandomAccessFile

@Keep
data class WhisperRuntimeTelemetry(
    val isNativeAvailable: Boolean = false,
    val isModelLoaded: Boolean = false,
    val activeModelId: String? = null,
    val activeModelPath: String? = null,
    val loadTimeMs: Long = 0L,
    val lastTranscribeMs: Long = 0L,
    val lastAudioDurationMs: Long = 0L,
    val lastRtf: Float = 0f,
    val lastError: String? = null,
    val lastUnloadReason: String = "None",
    val totalLoads: Int = 0,
    val totalUnloads: Int = 0
)

data class WhisperNativeOutput(
    val rawText: String,
    val confidence: Float,
    val noSpeechProb: Float,
    val segmentTexts: List<Triple<Long, Long, String>>,
    val transcribeMs: Long,
    val audioDurationMs: Long,
    val rtf: Float
)

/**
 * Thread-safe Kotlin bridge over isolated `libthedialer_whisper.so` (`whisper.cpp v1.8.3`).
 *
 * - Validates GGML magic (`ggml`/`ggmf`/`ggjt`) + `> 1 MB` minimum file size before native load.
 * - Serializes native calls with a [Mutex] on `Dispatchers.Default`.
 * - Coordinates with [CactusRuntimeBridge.onTrimMemory] & Force Release AI Memory.
 */
@Keep
object WhisperCppBridge {

    private const val MIN_GGML_BYTES = 1024L * 1024L
    private const val SAMPLE_RATE_HZ = 16_000

    private val mutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    private var autoUnloadJob: Job? = null

    @Volatile
    var activeModelId: String? = null
        private set

    @Volatile
    var activeModelPath: String? = null
        private set

    private val _telemetry = MutableStateFlow(
        WhisperRuntimeTelemetry(isNativeAvailable = isNativeAvailable)
    )
    val telemetry: StateFlow<WhisperRuntimeTelemetry> = _telemetry.asStateFlow()

    val isNativeAvailable: Boolean
        get() = runCatching { WhisperCppNative.isAvailable }.getOrDefault(false)

    val nativeLoadError: String?
        get() = runCatching { WhisperCppNative.loadErrorMessage }.getOrNull()

    fun isValidGgmlFile(file: File): Boolean {
        if (!file.exists() || !file.isFile || file.length() < MIN_GGML_BYTES) return false
        return runCatching {
            val b = ByteArray(4)
            RandomAccessFile(file, "r").use { raf ->
                if (raf.read(b) != 4) return@runCatching false
            }
            val leMagic = (b[0].toInt() and 0xFF) or
                ((b[1].toInt() and 0xFF) shl 8) or
                ((b[2].toInt() and 0xFF) shl 16) or
                ((b[3].toInt() and 0xFF) shl 24)
            leMagic == 0x67676d6c || leMagic == 0x67676d66 || leMagic == 0x67676a74
        }.getOrDefault(false)
    }

    fun threadsForDevice(context: Context): Int {
        val profile = DeviceCapabilityDetector.detect(context.applicationContext)
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(2)
        return when (profile.tier) {
            RamTier.BUDGET_4GB -> cores.coerceIn(2, 3)
            RamTier.MID_8GB -> 4.coerceAtMost(cores)
            RamTier.FLAGSHIP_12GB -> 4.coerceAtMost(cores)
        }
    }

    fun scheduleAutoUnload(idleMs: Long) {
        autoUnloadJob?.cancel()
        if (idleMs <= 0L) {
            scope.launch { unloadModel("Immediate idle release") }
            return
        }
        autoUnloadJob = scope.launch {
            delay(idleMs)
            unloadModel("Idle timeout (${idleMs / 1000L}s)")
        }
    }

    fun cancelTranscription() {
        if (isNativeAvailable) {
            runCatching { WhisperCppNative.cancelTranscription() }
        }
    }

    suspend fun unloadModel(reason: String = "Manual release") {
        autoUnloadJob?.cancel()
        autoUnloadJob = null
        if (!isNativeAvailable) {
            activeModelId = null
            activeModelPath = null
            _telemetry.update {
                it.copy(
                    isNativeAvailable = false,
                    isModelLoaded = false,
                    activeModelId = null,
                    activeModelPath = null,
                    lastUnloadReason = reason
                )
            }
            return
        }
        withContext(Dispatchers.Default) {
            val hadLoaded = activeModelPath != null || runCatching { WhisperCppNative.isLoaded() }.getOrDefault(false)
            runCatching { WhisperCppNative.cancelTranscription() }
            mutex.withLock {
                runCatching { WhisperCppNative.unloadModel() }
                activeModelId = null
                activeModelPath = null
                _telemetry.update { cur ->
                    cur.copy(
                        isNativeAvailable = true,
                        isModelLoaded = false,
                        activeModelId = null,
                        activeModelPath = null,
                        lastUnloadReason = reason,
                        totalUnloads = if (hadLoaded) cur.totalUnloads + 1 else cur.totalUnloads
                    )
                }
            }
        }
    }

    suspend fun transcribePcm(
        context: Context,
        modelFile: File,
        modelId: String,
        pcm16k: FloatArray,
        languageHint: String
    ): Result<WhisperNativeOutput> = withContext(Dispatchers.Default) {
        val appCtx = context.applicationContext
        if (!isNativeAvailable) {
            val msg = nativeLoadError ?: "libthedialer_whisper.so unavailable (build via CI with whisper.cpp)"
            _telemetry.update { it.copy(isNativeAvailable = false, lastError = msg) }
            return@withContext Result.failure(UnsupportedOperationException(msg))
        }
        if (!DeviceCapabilityDetector.canRunAiInference(appCtx)) {
            val msg = "Blocked by Battery/Thermal/Memory guard"
            _telemetry.update { it.copy(lastError = msg) }
            return@withContext Result.failure(IllegalStateException(msg))
        }
        if (!isValidGgmlFile(modelFile)) {
            val msg = "Invalid or incomplete GGML model: ${modelFile.name}"
            _telemetry.update { it.copy(lastError = msg) }
            return@withContext Result.failure(IllegalStateException(msg))
        }

        val audioDurationMs = ((pcm16k.size * 1000L) / SAMPLE_RATE_HZ).coerceAtLeast(1L)
        val nThreads = threadsForDevice(appCtx)

        mutex.withLock {
            runCatching {
                val needsLoad = activeModelPath != modelFile.absolutePath ||
                    !runCatching { WhisperCppNative.isLoaded() }.getOrDefault(false)
                if (needsLoad) {
                    val loadStart = SystemClock.elapsedRealtime()
                    val loadErr = WhisperCppNative.loadModel(modelFile.absolutePath)
                    val loadMs = (SystemClock.elapsedRealtime() - loadStart).coerceAtLeast(1L)
                    if (loadErr.isNotEmpty()) {
                        val cleaned = loadErr.removePrefix("!ERR").trim()
                        _telemetry.update { it.copy(isNativeAvailable = true, isModelLoaded = false, lastError = cleaned) }
                        throw IllegalStateException(cleaned)
                    }
                    activeModelId = modelId
                    activeModelPath = modelFile.absolutePath
                    _telemetry.update {
                        it.copy(
                            isNativeAvailable = true,
                            isModelLoaded = true,
                            activeModelId = modelId,
                            activeModelPath = modelFile.absolutePath,
                            loadTimeMs = loadMs,
                            lastError = null,
                            totalLoads = it.totalLoads + 1
                        )
                    }
                }

                val startMs = SystemClock.elapsedRealtime()
                val rawJson = WhisperCppNative.transcribePcm(pcm16k, languageHint, nThreads)
                val transcribeMs = (SystemClock.elapsedRealtime() - startMs).coerceAtLeast(1L)
                if (rawJson.startsWith("!ERR")) {
                    val cleaned = rawJson.removePrefix("!ERR").trim()
                    _telemetry.update { it.copy(lastError = cleaned) }
                    throw IllegalStateException(cleaned)
                }

                val obj = JSONObject(rawJson)
                val text = obj.optString("text", "").trim()
                val confidence = obj.optDouble("confidence", 0.0).toFloat().coerceIn(0f, 1f)
                val noSpeechProb = obj.optDouble("noSpeechProb", 0.0).toFloat().coerceIn(0f, 1f)
                val segmentsArr = obj.optJSONArray("segments")
                val segments = buildList {
                    if (segmentsArr != null) {
                        for (i in 0 until segmentsArr.length()) {
                            val s = segmentsArr.optJSONObject(i) ?: continue
                            add(Triple(s.optLong("t0", 0L), s.optLong("t1", 0L), s.optString("text", "").trim()))
                        }
                    }
                }
                val rtf = transcribeMs.toFloat() / audioDurationMs.toFloat()
                _telemetry.update {
                    it.copy(
                        isNativeAvailable = true,
                        isModelLoaded = true,
                        lastTranscribeMs = transcribeMs,
                        lastAudioDurationMs = audioDurationMs,
                        lastRtf = rtf,
                        lastError = null
                    )
                }

                val profile = DeviceCapabilityDetector.detect(appCtx)
                scheduleAutoUnload(profile.idleUnloadMs)

                WhisperNativeOutput(
                    rawText = text,
                    confidence = confidence,
                    noSpeechProb = noSpeechProb,
                    segmentTexts = segments,
                    transcribeMs = transcribeMs,
                    audioDurationMs = audioDurationMs,
                    rtf = rtf
                )
            }
        }
    }
}
