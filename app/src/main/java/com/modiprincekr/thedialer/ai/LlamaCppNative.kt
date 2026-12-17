package com.modiprincekr.thedialer.ai

import androidx.annotation.Keep

@Keep
fun interface LlamaTokenCallback {
    @Keep
    fun onToken(token: String)
}

/**
 * Low-level JNI interface bound to `libthedialer_llama.so` (`llama_jni.cpp`, pinned to llama.cpp b13408).
 * Guarded with [Keep] + `try/catch(UnsatisfiedLinkError)` so non-CI or missing-native builds
 * degrade gracefully without crashing.
 */
@Keep
internal object LlamaCppNative {

    private val loadResult: Result<Unit> by lazy {
        try {
            System.loadLibrary("thedialer_llama")
            Result.success(Unit)
        } catch (err: UnsatisfiedLinkError) {
            Result.failure(err)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    val isAvailable: Boolean
        get() = loadResult.isSuccess

    val loadErrorMessage: String?
        get() = loadResult.exceptionOrNull()?.let { "${it::class.java.simpleName}: ${it.message}" }

    @Keep
    external fun loadModel(path: String, nCtx: Int, nBatch: Int, nThreads: Int): String

    @Keep
    external fun generateTurn(
        prompt: String,
        maxTokens: Int,
        temperature: Float,
        topP: Float,
        callback: LlamaTokenCallback
    ): String

    @Keep
    external fun resetKvCache()

    @Keep
    external fun unloadModel()

    @Keep
    external fun cancelGeneration()

    @Keep
    external fun isLoaded(): Boolean

    @Keep
    external fun lastTtftMs(): Long

    @Keep
    external fun lastTokensPerSec(): Float
}
