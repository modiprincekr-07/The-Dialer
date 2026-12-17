package com.modiprincekr.thedialer.ai

import androidx.annotation.Keep

/**
 * Low-level JNI interface bound to isolated `libthedialer_whisper.so` (`whisper_jni.cpp`,
 * pinned to whisper.cpp v1.8.3). Guarded with [Keep] + `UnsatisfiedLinkError` fallback.
 */
@Keep
internal object WhisperCppNative {

    private val loadResult: Result<Unit> by lazy {
        try {
            System.loadLibrary("thedialer_whisper")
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
    external fun loadModel(path: String): String

    @Keep
    external fun transcribePcm(pcm16k: FloatArray, languageHint: String, nThreads: Int): String

    @Keep
    external fun unloadModel()

    @Keep
    external fun isLoaded(): Boolean

    @Keep
    external fun cancelTranscription()
}
