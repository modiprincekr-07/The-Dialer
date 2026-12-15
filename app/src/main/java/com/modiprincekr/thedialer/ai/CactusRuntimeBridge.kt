package com.modiprincekr.thedialer.ai

import android.content.Context
import androidx.annotation.Keep
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Thread-safe, RAM-aware Kotlin bridge around the Cactus C++ on-device inference engine.
 * - Loads `libcactus.so` lazily on demand (zero cold-start cost or crash risk).
 * - Exposes [isNativeAvailable] so unsupported ABIs (e.g. armeabi-v7a/x86) gracefully fall back
 *   to deterministic Tier-0 regex logic.
 * - Supports automatic idle unload via [scheduleAutoUnload] governed by [DeviceCapabilityDetector].
 */
@Keep
object CactusRuntimeBridge {

    private const val MODELS_DIR_NAME = "ai_models"

    private val runtimeMutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    private var autoUnloadJob: Job? = null

    val isNativeAvailable: Boolean
        get() = runCatching { CactusNative.isAvailable }.getOrDefault(false)

    val nativeLoadError: String?
        get() = runCatching { CactusNative.loadErrorMessage }.getOrNull()

    fun modelsDir(context: Context): File =
        File(context.applicationContext.filesDir, MODELS_DIR_NAME).apply { mkdirs() }

    fun modelFile(context: Context, modelId: String): File =
        File(modelsDir(context), "$modelId.cact")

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
            scope.launch { unloadNow() }
            return
        }
        autoUnloadJob = scope.launch {
            delay(idleMs)
            unloadNow()
        }
    }

    suspend fun unloadNow() {
        autoUnloadJob?.cancel()
        autoUnloadJob = null
        if (!isNativeAvailable) return
        withContext(Dispatchers.Default) {
            runtimeMutex.withLock {
                runCatching { CactusNative.reset() }
            }
        }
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
        val result = runtimeMutex.withLock {
            runCatching {
                ensureModelLoadedLocked(file, CactusNative.TEXT)
                val raw = CactusNative.complete(systemPrompt, toolsJson, input, maxTokens)
                if (raw.startsWith("!ERR")) {
                    throw IllegalStateException(raw.removePrefix("!ERR").trim())
                }
                raw
            }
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
        val result = runtimeMutex.withLock {
            runCatching {
                ensureModelLoadedLocked(file, CactusNative.SPEECH)
                val raw = CactusNative.transcribe(pcm16k, language, keywords, wordTimestamps)
                if (raw.startsWith("!ERR")) {
                    throw IllegalStateException(raw.removePrefix("!ERR").trim())
                }
                raw
            }
        }
        scheduleAutoUnload(profile.idleUnloadMs)
        result
    }

    private fun ensureModelLoadedLocked(file: File, capabilityBit: Int) {
        val currentMask = CactusNative.models()
        if ((currentMask and capabilityBit) != 0) return
        val err = CactusNative.load(file.absolutePath)
        if (err.isNotEmpty()) {
            throw IllegalStateException(err.removePrefix("!ERR").trim())
        }
    }
}
