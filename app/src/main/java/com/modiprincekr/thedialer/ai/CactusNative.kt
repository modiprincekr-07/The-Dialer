package com.modiprincekr.thedialer.ai

import androidx.annotation.Keep

/**
 * Low-level JNI interface bound to `libcactus.so` (`cactus_jni.cpp`).
 * Guarded with [Keep] + explicit ProGuard rules so R8 never renames or strips native symbols.
 * Native loading is performed lazily and safely — never in `Application.onCreate()`.
 */
@Keep
internal object CactusNative {

    private val loadResult: Result<Unit> by lazy {
        runCatching {
            System.loadLibrary("cactus")
        }
    }

    val isAvailable: Boolean
        get() = loadResult.isSuccess

    val loadErrorMessage: String?
        get() = loadResult.exceptionOrNull()?.let { "${it::class.java.simpleName}: ${it.message}" }

    @Keep
    external fun load(path: String): String

    @Keep
    external fun models(): Int

    @Keep
    external fun complete(system: String?, toolsJson: String?, input: String, maxTokens: Int): String

    @Keep
    external fun transcribe(pcm: FloatArray, language: String?, keywords: String?, wordTimestamps: Boolean): String

    @Keep
    external fun describe(rgb: ByteArray, width: Int, height: Int, options: String?, language: String?): String

    @Keep
    external fun embed(input: String): FloatArray?

    @Keep
    external fun lastError(): String

    @Keep
    external fun reset()

    const val TEXT = 1
    const val SPEECH = 2
    const val VISION = 4
}
