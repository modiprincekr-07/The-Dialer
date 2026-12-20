package com.modiprincekr.thedialer.ai

import android.content.Context
import android.os.SystemClock
import androidx.annotation.Keep
import com.modiprincekr.thedialer.ai.inference.InferenceBackend
import com.modiprincekr.thedialer.ai.inference.ModelSelector
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.TimeoutException

@Keep
data class LlamaRuntimeTelemetry(
    val isModelLoaded: Boolean = false,
    val activeModelId: String? = null,
    val activeModelPath: String? = null,
    val loadTimeMs: Long = 0L,
    val ttftMs: Long = 0L,
    val tokensPerSec: Float = 0f,
    val lastError: String? = null,
    val lastUnloadReason: String = "None",
    val totalLoads: Int = 0,
    val totalUnloads: Int = 0
)

@Keep
data class LlamaTierConfig(
    val nCtx: Int,
    val nBatch: Int,
    val nThreads: Int
)

/**
 * Thread-safe Kotlin bridge over `llama.cpp` (`libthedialer_llama.so`) for all `.gguf` LLMs
 * (`Qwen2.5-*`, `Llama-3.2-*`, and user-imported custom `.gguf` models).
 *
 * - Validates `"GGUF"` file magic + > 1 MB minimum size before passing paths to native `mmap`.
 * - Applies RAM-adaptive `nCtx`, `nBatch`, and `nThreads` per [DeviceCapabilityDetector].
 * - Supports turn-scoped KV reset ([resetKvCache]) between steps and true native `llama_free` +
 *   `llama_model_free` + `llama_backend_free` on [unloadModel].
 */
@Keep
object LlamaCppBridge {

    private const val MIN_GGUF_BYTES = 1024L * 1024L

    private val mutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    private var autoUnloadJob: Job? = null

    @Volatile
    var oomDowngradeSteps: Int = 0
        private set

    @Volatile
    var activeModelId: String? = null
        private set

    @Volatile
    var activeModelPath: String? = null
        private set

    private val _telemetry = MutableStateFlow(LlamaRuntimeTelemetry())
    val telemetry: StateFlow<LlamaRuntimeTelemetry> = _telemetry.asStateFlow()

    val isNativeAvailable: Boolean
        get() = runCatching { LlamaCppNative.isAvailable }.getOrDefault(false)

    val nativeLoadError: String?
        get() = runCatching { LlamaCppNative.loadErrorMessage }.getOrNull()

    fun tierConfigFor(context: Context, modelSizeMb: Double = 0.0): LlamaTierConfig {
        val profile = DeviceCapabilityDetector.detect(context.applicationContext)
        return ModelSelector.computeAdaptiveLlamaConfig(profile, oomDowngradeSteps, modelSizeMb)
    }

    fun isValidGgufFile(file: File): Boolean {
        if (!file.exists() || !file.isFile || file.length() < MIN_GGUF_BYTES) return false
        return runCatching {
            val magic = ByteArray(4)
            RandomAccessFile(file, "r").use { raf ->
                if (raf.read(magic) != 4) return@runCatching false
            }
            magic[0] == 'G'.code.toByte() &&
                magic[1] == 'G'.code.toByte() &&
                magic[2] == 'U'.code.toByte() &&
                magic[3] == 'F'.code.toByte()
        }.getOrDefault(false)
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

    suspend fun resetKvCache() {
        if (!isNativeAvailable) return
        withContext(Dispatchers.Default) {
            mutex.withLock {
                runCatching { LlamaCppNative.resetKvCache() }
            }
        }
    }

    fun cancelGeneration() {
        if (isNativeAvailable) {
            runCatching { LlamaCppNative.cancelGeneration() }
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
                    isModelLoaded = false,
                    activeModelId = null,
                    activeModelPath = null,
                    lastUnloadReason = reason
                )
            }
            return
        }
        withContext(Dispatchers.Default) {
            val hadLoaded = activeModelPath != null || runCatching { LlamaCppNative.isLoaded() }.getOrDefault(false)
            runCatching { LlamaCppNative.cancelGeneration() }
            mutex.withLock {
                runCatching { LlamaCppNative.unloadModel() }
                activeModelId = null
                activeModelPath = null
                _telemetry.update { cur ->
                    cur.copy(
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

    suspend fun runWarmTurnStep(
        context: Context,
        modelFile: File,
        modelId: String?,
        formattedPrompt: String,
        maxTokens: Int = 96,
        temperature: Float = 0.65f,
        topP: Float = 0.9f,
        timeoutMs: Long = 12_000L,
        releaseAfterStep: Boolean = false,
        onToken: ((String) -> Unit)? = null
    ): Result<String> = withContext(Dispatchers.Default) {
        val appCtx = context.applicationContext
        if (!isNativeAvailable) {
            val msg = nativeLoadError ?: "libthedialer_llama.so unavailable (build via CI with llama.cpp)"
            _telemetry.update { it.copy(lastError = msg) }
            return@withContext Result.failure(UnsupportedOperationException(msg))
        }
        if (!DeviceCapabilityDetector.canRunAiInference(appCtx)) {
            val msg = "Blocked by Battery/Thermal/Memory guard"
            _telemetry.update { it.copy(lastError = msg) }
            return@withContext Result.failure(IllegalStateException(msg))
        }
        if (!isValidGgufFile(modelFile)) {
            val msg = "Invalid or incomplete GGUF file: ${modelFile.name}"
            _telemetry.update { it.copy(lastError = msg) }
            return@withContext Result.failure(IllegalStateException(msg))
        }

        val modelSizeMb = modelFile.length() / (1024.0 * 1024.0)
        val tierCfg = tierConfigFor(appCtx, modelSizeMb)
        ModelSelector.ensureSingleHeavyBackend(appCtx, InferenceBackend.LLAMA_CPP_GGUF)
        val effectiveId = modelId ?: modelFile.nameWithoutExtension
        val deferred = scope.async {
            try {
                mutex.withLock {
                    try {
                        val needsLoad = activeModelPath != modelFile.absolutePath ||
                            !runCatching { LlamaCppNative.isLoaded() }.getOrDefault(false)
                        if (needsLoad) {
                            val loadStart = SystemClock.elapsedRealtime()
                            val loadErr = LlamaCppNative.loadModel(
                                path = modelFile.absolutePath,
                                nCtx = tierCfg.nCtx,
                                nBatch = tierCfg.nBatch,
                                nThreads = tierCfg.nThreads
                            )
                            val loadMs = (SystemClock.elapsedRealtime() - loadStart).coerceAtLeast(1L)
                            if (loadErr.isNotEmpty()) {
                                val cleaned = loadErr.removePrefix("!ERR").trim()
                                if (cleaned.contains("alloc", ignoreCase = true) ||
                                    cleaned.contains("memory", ignoreCase = true) ||
                                    cleaned.contains("oom", ignoreCase = true)
                                ) {
                                    oomDowngradeSteps = (oomDowngradeSteps + 1).coerceAtMost(2)
                                }
                                _telemetry.update {
                                    it.copy(
                                        isModelLoaded = false,
                                        lastError = cleaned
                                    )
                                }
                                throw IllegalStateException(cleaned)
                            }
                            activeModelId = effectiveId
                            activeModelPath = modelFile.absolutePath
                            _telemetry.update {
                                it.copy(
                                    isModelLoaded = true,
                                    activeModelId = effectiveId,
                                    activeModelPath = modelFile.absolutePath,
                                    loadTimeMs = loadMs,
                                    lastError = null,
                                    totalLoads = it.totalLoads + 1
                                )
                            }
                        }

                        val raw = LlamaCppNative.generateTurn(
                            prompt = formattedPrompt,
                            maxTokens = maxTokens.coerceIn(16, 512),
                            temperature = temperature.coerceIn(0f, 1.5f),
                            topP = topP.coerceIn(0.1f, 1.0f),
                            callback = LlamaTokenCallback { token ->
                                onToken?.invoke(token)
                            }
                        )
                        if (raw.startsWith("!ERR")) {
                            val cleaned = raw.removePrefix("!ERR").trim()
                            _telemetry.update { it.copy(lastError = cleaned) }
                            throw IllegalStateException(cleaned)
                        }

                        val ttft = runCatching { LlamaCppNative.lastTtftMs() }.getOrDefault(0L)
                        val tps = runCatching { LlamaCppNative.lastTokensPerSec() }.getOrDefault(0f)
                        _telemetry.update {
                            it.copy(
                                ttftMs = ttft,
                                tokensPerSec = tps,
                                lastError = null
                            )
                        }
                        Result.success(raw.trim())
                    } catch (oom: OutOfMemoryError) {
                        oomDowngradeSteps = (oomDowngradeSteps + 1).coerceAtMost(2)
                        runCatching { LlamaCppNative.unloadModel() }
                        activeModelId = null
                        activeModelPath = null
                        System.gc()
                        val msg = "Low RAM triggered automatic context downgrade (retry now uses ${tierConfigFor(appCtx).nCtx} ctx)"
                        _telemetry.update { it.copy(isModelLoaded = false, lastError = msg) }
                        Result.failure(IllegalStateException(msg))
                    } catch (t: Throwable) {
                        Result.failure(t)
                    }
                }
            } finally {
                if (releaseAfterStep) {
                    unloadModel("Auto-freed immediately after reply")
                }
            }
        }

        val timed = withTimeoutOrNull(timeoutMs.coerceAtLeast(2_000L)) {
            deferred.await()
        }
        if (timed == null) {
            cancelGeneration()
            scope.launch {
                runCatching { deferred.await() }
                if (releaseAfterStep) {
                    unloadModel("Timeout cleanup (${timeoutMs}ms)")
                } else {
                    resetKvCache()
                }
            }
            _telemetry.update { it.copy(lastError = "Generation timed out after ${timeoutMs}ms") }
            return@withContext Result.failure(TimeoutException("Generation timed out after ${timeoutMs}ms"))
        }

        timed
    }

    /**
     * Quick smoke check for Offline AI Settings: validates GGUF header, loads with tier settings,
     * generates a short reply, records TTFT + tok/s, and releases RAM cleanly.
     */
    suspend fun runSelfTest(context: Context, modelId: String, file: File): Result<String> =
        withContext(Dispatchers.IO) {
            val prompt = "<|im_start|>system\nReply with OK only.<|im_end|>\n<|im_start|>user\nPing<|im_end|>\n<|im_start|>assistant\n"
            val res = runWarmTurnStep(
                context = context,
                modelFile = file,
                modelId = modelId,
                formattedPrompt = prompt,
                maxTokens = 16,
                temperature = 0f,
                timeoutMs = 15_000L,
                releaseAfterStep = true
            )
            res.map { out ->
                val tel = _telemetry.value
                val perf = if (tel.ttftMs > 0L || tel.tokensPerSec > 0f) {
                    " · TTFT ${tel.ttftMs}ms · ${"%.1f".format(tel.tokensPerSec)} tok/s"
                } else ""
                "llama.cpp passed: ${out.ifBlank { "OK" }}$perf"
            }
        }
}
