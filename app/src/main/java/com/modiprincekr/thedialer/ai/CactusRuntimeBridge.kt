package com.modiprincekr.thedialer.ai

import android.app.Application
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.res.Configuration
import android.os.SystemClock
import androidx.annotation.Keep
import com.modiprincekr.thedialer.ai.audio.AudioPipeline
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
import java.util.concurrent.TimeoutException

@Keep
data class AiRuntimeTelemetry(
    val activeLoadedModelsCount: Int = 0,
    val lastInferenceMs: Long = 0L,
    val lastUnloadReason: String = "None",
    val totalNativeLoads: Int = 0,
    val totalNativeUnloads: Int = 0,
    val lastTrimLevel: Int? = null,
    val activeModelId: String? = null,
    val activeModelPath: String? = null,
    val mappedRegionsCount: Int = 0
)

/**
 * Thread-safe, RAM-aware Kotlin bridge around the Cactus C++ on-device inference engine.
 * - Loads `libcactus.so` lazily on demand (zero cold-start cost or crash risk).
 * - Tracks [activeModelId] & [activeModelPath] per capability so swapping LLMs is never skipped.
 * - Exposes [unloadNow] (calling `CactusNative.unload()` -> `cactus_reset()` + `munmap()` on `g_maps`)
 *   separate from [resetKvCacheOnly] (turn-scoped KV-cache reset keeping weights warm across steps).
 * - Note: `cactus.h` v4.0.0 (`cactus_init`) does not expose `nCtx`, `nBatch`, or `threads` parameters,
 *   so [CactusFastInferenceConfig] enforces `maxTokens` + `hardTimeoutMs` at the Kotlin boundary.
 */
@Keep
data class CactusFastInferenceConfig(
    val nCtx: Int = 512,
    val nBatch: Int = 256,
    val threads: Int = Runtime.getRuntime().availableProcessors().coerceIn(2, 4),
    val maxTokens: Int = 96,
    val hardTimeoutMs: Long = 8000L
)

@Keep
object CactusRuntimeBridge {

    private const val MODELS_DIR_NAME = "ai_models"

    fun fastChatConfig(): CactusFastInferenceConfig = CactusFastInferenceConfig(
        nCtx = 512,
        nBatch = 256,
        threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4),
        maxTokens = 96,
        hardTimeoutMs = 8000L
    )

    private val runtimeMutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    private var autoUnloadJob: Job? = null

    @Volatile
    private var memoryCallbacksRegistered = false

    @Volatile
    var activeModelId: String? = null
        private set

    @Volatile
    var activeModelPath: String? = null
        private set

    @Volatile
    private var activeTextModelPath: String? = null

    @Volatile
    private var activeSpeechModelPath: String? = null

    private val _telemetry = MutableStateFlow(AiRuntimeTelemetry())
    val telemetry: StateFlow<AiRuntimeTelemetry> = _telemetry.asStateFlow()

    @Suppress("DEPRECATION")
    private val memoryCallbacks = object : ComponentCallbacks2 {
        override fun onTrimMemory(level: Int) {
            val shouldRelease =
                level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
                    level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL ||
                    level == ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN ||
                    level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND
            _telemetry.update { it.copy(lastTrimLevel = level) }
            if (shouldRelease) {
                autoUnloadJob?.cancel()
                autoUnloadJob = null
                scope.launch {
                    unloadNow(reason = "onTrimMemory($level)")
                    runCatching { LlamaCppBridge.unloadModel(reason = "onTrimMemory($level)") }
                    runCatching { AudioPipeline.releaseAll(reason = "onTrimMemory($level)") }
                }
            }
        }

        override fun onConfigurationChanged(newConfig: Configuration) = Unit

        override fun onLowMemory() {
            autoUnloadJob?.cancel()
            autoUnloadJob = null
            scope.launch {
                unloadNow(reason = "onLowMemory")
                runCatching { LlamaCppBridge.unloadModel(reason = "onLowMemory") }
                runCatching { AudioPipeline.releaseAll(reason = "onLowMemory") }
            }
        }
    }

    val isNativeAvailable: Boolean
        get() = runCatching { CactusNative.isAvailable }.getOrDefault(false)

    val nativeLoadError: String?
        get() = runCatching { CactusNative.loadErrorMessage }.getOrNull()

    fun registerMemoryCallbacks(application: Application) {
        if (memoryCallbacksRegistered) return
        synchronized(this) {
            if (memoryCallbacksRegistered) return
            runCatching {
                application.registerComponentCallbacks(memoryCallbacks)
                memoryCallbacksRegistered = true
            }
        }
    }

    fun modelsDir(context: Context): File =
        File(context.applicationContext.filesDir, MODELS_DIR_NAME).apply { mkdirs() }

    fun modelFile(context: Context, modelId: String): File {
        val dir = modelsDir(context)
        val url = AiModelCatalog.find(modelId)?.downloadUrl.orEmpty()
        val ext = when {
            url.endsWith(".gguf", ignoreCase = true) -> "gguf"
            url.endsWith(".bin", ignoreCase = true) -> "bin"
            else -> "cact"
        }
        val preferred = File(dir, "$modelId.$ext")
        if (preferred.exists() && preferred.length() > 0L) return preferred
        val legacyCact = File(dir, "$modelId.cact")
        if (legacyCact.exists() && legacyCact.length() > 0L) return legacyCact
        return preferred
    }

    /**
     * Strips raw tool-call JSON payloads (`{"type":"call",...}` / `{"tool_calls":...}`) if a small model
     * ever emits function-calling syntax instead of conversational prose.
     */
    fun sanitizeLlmTextOutput(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank() || trimmed.startsWith("!ERR")) return ""
        val looksLikeToolCall = trimmed.startsWith("{") && (
            trimmed.contains("\"type\"") && trimmed.contains("\"call\"") ||
                trimmed.contains("\"tool_calls\"") ||
                trimmed.contains("\"arguments\"") && trimmed.contains("\"name\"")
            )
        if (looksLikeToolCall) return ""
        if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
            val extracted = runCatching {
                val obj = org.json.JSONObject(trimmed)
                obj.optString("response", "")
                    .ifBlank { obj.optString("text", "") }
                    .ifBlank { obj.optString("answer", "") }
            }.getOrNull().orEmpty().trim()
            return extracted
        }
        return trimmed
    }

    fun isModelDownloaded(context: Context, modelId: String): Boolean {
        val file = modelFile(context, modelId)
        return file.exists() && file.length() > 0L
    }

    fun loadedCapabilityMask(): Int {
        if (!isNativeAvailable) return 0
        return runCatching { CactusNative.models() }.getOrDefault(0)
    }

    /**
     * Schedules an automatic reset/release of active Cactus runtime state after [idleMs] of
     * inactivity. Calling this again refreshes the idle countdown.
     */
    fun scheduleAutoUnload(idleMs: Long) {
        autoUnloadJob?.cancel()
        if (idleMs <= 0L) {
            scope.launch { unloadNow(reason = "Immediate idle release") }
            return
        }
        autoUnloadJob = scope.launch {
            delay(idleMs)
            unloadNow(reason = "Idle timeout (${idleMs / 1000L}s)")
        }
    }

    suspend fun releaseAllModels(reason: String = "Post-reply auto release") {
        unloadNow(reason = reason)
    }

    suspend fun unloadNow(reason: String = "Manual release") {
        autoUnloadJob?.cancel()
        autoUnloadJob = null
        if (!isNativeAvailable) {
            activeModelId = null
            activeModelPath = null
            activeTextModelPath = null
            activeSpeechModelPath = null
            _telemetry.update {
                it.copy(
                    activeLoadedModelsCount = 0,
                    lastUnloadReason = reason,
                    activeModelId = null,
                    activeModelPath = null,
                    mappedRegionsCount = 0
                )
            }
            return
        }
        withContext(Dispatchers.Default) {
            runtimeMutex.withLock {
                val hadMapped = runCatching { CactusNative.mappedCount() }.getOrDefault(0) > 0 ||
                    Integer.bitCount(loadedCapabilityMask()) > 0
                runCatching { CactusNative.unload() }
                activeModelId = null
                activeModelPath = null
                activeTextModelPath = null
                activeSpeechModelPath = null
                val remaining = Integer.bitCount(loadedCapabilityMask())
                val mapped = runCatching { CactusNative.mappedCount() }.getOrDefault(0)
                _telemetry.update { current ->
                    current.copy(
                        activeLoadedModelsCount = remaining,
                        lastUnloadReason = reason,
                        totalNativeUnloads = if (hadMapped) current.totalNativeUnloads + 1 else current.totalNativeUnloads,
                        activeModelId = null,
                        activeModelPath = null,
                        mappedRegionsCount = mapped
                    )
                }
            }
        }
    }

    /**
     * Resets only the runtime KV/session state without unmapping weights from memory,
     * allowing multi-step turns on 8 GB devices to stay warm between planning and final response.
     */
    suspend fun resetKvCacheOnly() {
        if (!isNativeAvailable) return
        withContext(Dispatchers.Default) {
            runtimeMutex.withLock {
                runCatching { CactusNative.reset() }
            }
        }
    }

    /**
     * Runs one step inside a turn-scoped warm session (does not unmap weights unless
     * [releaseAfterStep] is true). Keeps model weights mapped across multi-step turn calls.
     */
    suspend fun runWarmTurnStep(
        context: Context,
        modelFile: File,
        modelId: String?,
        systemPrompt: String?,
        toolsJson: String? = null,
        input: String,
        maxTokens: Int = 96,
        timeoutMs: Long = 8000L,
        releaseAfterStep: Boolean = false,
        rawStructuredOutput: Boolean = (toolsJson != null)
    ): Result<String> = completeTextWithFileInternal(
        context = context,
        modelFile = modelFile,
        modelId = modelId,
        systemPrompt = systemPrompt,
        toolsJson = toolsJson,
        input = input,
        maxTokens = maxTokens,
        timeoutMs = timeoutMs,
        releaseAfterReply = releaseAfterStep,
        resetOnlyBetweenSteps = true,
        rawStructuredOutput = rawStructuredOutput
    )

    /**
     * Runs on-device text completion against a concrete model [File] (supports both catalog `.cact`
     * models and user-imported `.gguf` / `.litertlm` / `.bin` files).
     * When [releaseAfterReply] is true, immediately invokes [releaseAllModels] in `finally`
     * so background RAM returns to 0 MB as soon as the reply finishes generating.
     */
    suspend fun completeTextWithFile(
        context: Context,
        modelFile: File,
        systemPrompt: String?,
        toolsJson: String? = null,
        input: String,
        maxTokens: Int = 96,
        timeoutMs: Long = 8000L,
        releaseAfterReply: Boolean = false
    ): Result<String> = completeTextWithFileInternal(
        context = context,
        modelFile = modelFile,
        modelId = modelFile.nameWithoutExtension,
        systemPrompt = systemPrompt,
        toolsJson = toolsJson,
        input = input,
        maxTokens = maxTokens,
        timeoutMs = timeoutMs,
        releaseAfterReply = releaseAfterReply,
        resetOnlyBetweenSteps = false,
        rawStructuredOutput = (toolsJson != null)
    )

    private suspend fun completeTextWithFileInternal(
        context: Context,
        modelFile: File,
        modelId: String?,
        systemPrompt: String?,
        toolsJson: String?,
        input: String,
        maxTokens: Int,
        timeoutMs: Long,
        releaseAfterReply: Boolean,
        resetOnlyBetweenSteps: Boolean,
        rawStructuredOutput: Boolean
    ): Result<String> = withContext(Dispatchers.Default) {
        if (!isNativeAvailable) {
            return@withContext Result.failure(
                UnsupportedOperationException(nativeLoadError ?: "Cactus native library unavailable on this ABI")
            )
        }
        if (!DeviceCapabilityDetector.canRunAiInference(context)) {
            return@withContext Result.failure(
                IllegalStateException("Blocked by Battery/PowerSaver guard — use grounded fallback")
            )
        }
        if (!modelFile.exists() || modelFile.length() <= 0L) {
            return@withContext Result.failure(IllegalStateException("Model file not found: ${modelFile.name}"))
        }

        val config = fastChatConfig()
        val effectiveTokens = maxTokens.coerceIn(16, config.maxTokens.coerceAtLeast(maxTokens))
        val profile = DeviceCapabilityDetector.detect(context)
        val startMs = SystemClock.elapsedRealtime()
        val deferred = scope.async {
            try {
                runtimeMutex.withLock {
                    runCatching {
                        ensureModelLoadedLocked(modelFile, CactusNative.TEXT, modelId ?: modelFile.nameWithoutExtension)
                        val raw = if (resetOnlyBetweenSteps) {
                            val initErr = CactusNative.initSession(systemPrompt, toolsJson)
                            if (initErr.startsWith("!ERR")) {
                                throw IllegalStateException(initErr.removePrefix("!ERR").trim())
                            }
                            val res = CactusNative.completeTurn(input, effectiveTokens)
                            runCatching { CactusNative.reset() }
                            res
                        } else {
                            CactusNative.complete(systemPrompt, toolsJson, input, effectiveTokens)
                        }
                        if (raw.startsWith("!ERR")) {
                            throw IllegalStateException(raw.removePrefix("!ERR").trim())
                        }
                        if (rawStructuredOutput) raw.trim() else sanitizeLlmTextOutput(raw)
                    }
                }
            } finally {
                if (releaseAfterReply) {
                    releaseAllModels("Auto-freed immediately after reply")
                }
            }
        }

        val timedResult = withTimeoutOrNull(timeoutMs.coerceAtLeast(1000L)) {
            deferred.await()
        }
        if (timedResult == null) {
            scope.launch {
                runCatching { deferred.await() }
                releaseAllModels("Timeout cleanup (${timeoutMs}ms)")
            }
            return@withContext Result.failure(TimeoutException("Inference timed out after ${timeoutMs}ms"))
        }

        val elapsedMs = (SystemClock.elapsedRealtime() - startMs).coerceAtLeast(1L)
        _telemetry.update {
            it.copy(
                activeLoadedModelsCount = Integer.bitCount(loadedCapabilityMask()),
                lastInferenceMs = elapsedMs,
                mappedRegionsCount = runCatching { CactusNative.mappedCount() }.getOrDefault(0)
            )
        }
        if (!releaseAfterReply && !resetOnlyBetweenSteps) {
            scheduleAutoUnload(profile.idleUnloadMs)
        }
        timedResult
    }

    suspend fun completeText(
        context: Context,
        modelId: String = "needle3",
        systemPrompt: String?,
        toolsJson: String? = null,
        input: String,
        maxTokens: Int = 256
    ): Result<String> = withContext(Dispatchers.Default) {
        if (!isNativeAvailable) {
            return@withContext Result.failure(
                UnsupportedOperationException(nativeLoadError ?: "Cactus native library unavailable on this ABI")
            )
        }
        if (!DeviceCapabilityDetector.canRunAiInference(context)) {
            return@withContext Result.failure(
                IllegalStateException("Blocked by Battery/PowerSaver guard — use Tier-0 regex fallback")
            )
        }
        val file = modelFile(context, modelId)
        if (!file.exists() || file.length() <= 0L) {
            return@withContext Result.failure(IllegalStateException("Model '$modelId' is not downloaded"))
        }

        val profile = DeviceCapabilityDetector.detect(context)
        val startMs = SystemClock.elapsedRealtime()
        val result = runtimeMutex.withLock {
            runCatching {
                ensureModelLoadedLocked(file, CactusNative.TEXT, modelId)
                val raw = CactusNative.complete(systemPrompt, toolsJson, input, maxTokens)
                if (raw.startsWith("!ERR")) {
                    throw IllegalStateException(raw.removePrefix("!ERR").trim())
                }
                raw
            }
        }
        val elapsedMs = (SystemClock.elapsedRealtime() - startMs).coerceAtLeast(1L)
        _telemetry.update {
            it.copy(
                activeLoadedModelsCount = Integer.bitCount(loadedCapabilityMask()),
                lastInferenceMs = elapsedMs
            )
        }
        scheduleAutoUnload(profile.idleUnloadMs)
        result
    }

    suspend fun transcribePcm(
        context: Context,
        modelId: String = "whistle",
        pcm16k: FloatArray,
        language: String? = null,
        keywords: String? = null,
        wordTimestamps: Boolean = false
    ): Result<String> = withContext(Dispatchers.Default) {
        if (!isNativeAvailable) {
            return@withContext Result.failure(
                UnsupportedOperationException(nativeLoadError ?: "Cactus native library unavailable on this ABI")
            )
        }
        if (!DeviceCapabilityDetector.canRunAiInference(context)) {
            return@withContext Result.failure(
                IllegalStateException("Blocked by Battery/PowerSaver guard — defer transcription")
            )
        }
        val file = modelFile(context, modelId)
        if (!file.exists() || file.length() <= 0L) {
            return@withContext Result.failure(IllegalStateException("Model '$modelId' is not downloaded"))
        }

        val profile = DeviceCapabilityDetector.detect(context)
        val startMs = SystemClock.elapsedRealtime()
        val result = runtimeMutex.withLock {
            runCatching {
                ensureModelLoadedLocked(file, CactusNative.SPEECH, modelId)
                val raw = CactusNative.transcribe(pcm16k, language, keywords, wordTimestamps)
                if (raw.startsWith("!ERR")) {
                    throw IllegalStateException(raw.removePrefix("!ERR").trim())
                }
                raw
            }
        }
        val elapsedMs = (SystemClock.elapsedRealtime() - startMs).coerceAtLeast(1L)
        _telemetry.update {
            it.copy(
                activeLoadedModelsCount = Integer.bitCount(loadedCapabilityMask()),
                lastInferenceMs = elapsedMs
            )
        }
        scheduleAutoUnload(profile.idleUnloadMs)
        result
    }

    private fun ensureModelLoadedLocked(
        file: File,
        capabilityBit: Int,
        modelId: String = file.nameWithoutExtension
    ) {
        val desiredPath = file.absolutePath
        val currentPathForBit = when (capabilityBit) {
            CactusNative.TEXT -> activeTextModelPath
            CactusNative.SPEECH -> activeSpeechModelPath
            else -> activeModelPath
        }
        val currentMask = CactusNative.models()
        val bitActive = (currentMask and capabilityBit) != 0
        if (bitActive && currentPathForBit == desiredPath) {
            return
        }

        // If swapping a different model into the same capability (or stale native state), unmap cleanly first
        if (currentPathForBit != null && currentPathForBit != desiredPath) {
            runCatching { CactusNative.unload() }
            activeTextModelPath = null
            activeSpeechModelPath = null
            activeModelId = null
            activeModelPath = null
        }

        val err = CactusNative.load(desiredPath)
        if (err.isNotEmpty()) {
            throw IllegalStateException(err.removePrefix("!ERR").trim())
        }
        when (capabilityBit) {
            CactusNative.TEXT -> activeTextModelPath = desiredPath
            CactusNative.SPEECH -> activeSpeechModelPath = desiredPath
        }
        activeModelId = modelId
        activeModelPath = desiredPath

        val afterMask = runCatching { CactusNative.models() }.getOrDefault(capabilityBit)
        val mapped = runCatching { CactusNative.mappedCount() }.getOrDefault(1)
        _telemetry.update {
            it.copy(
                activeLoadedModelsCount = Integer.bitCount(afterMask),
                totalNativeLoads = it.totalNativeLoads + 1,
                activeModelId = modelId,
                activeModelPath = desiredPath,
                mappedRegionsCount = mapped
            )
        }
    }
}
