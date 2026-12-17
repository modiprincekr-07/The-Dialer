package com.modiprincekr.thedialer.ai.audio

import android.content.Context
import android.speech.SpeechRecognizer
import com.modiprincekr.thedialer.ai.CactusRuntimeBridge
import com.modiprincekr.thedialer.ai.DeviceCapabilityDetector
import com.modiprincekr.thedialer.ai.OfflineModelManager
import com.modiprincekr.thedialer.ai.RamTier
import com.modiprincekr.thedialer.ai.WhisperCppBridge
import org.json.JSONObject
import java.io.File

/**
 * Abstract offline/in-app ASR backend contract so Whisper GGML, Cactus `.cact`,
 * Android headless `SpeechRecognizer`, or a future quantized `sherpa-onnx` engine
 * can be swapped cleanly without changing UI or orchestration callers.
 */
interface AsrEngineBackend {
    val backendType: AsrBackendType
    fun isReady(context: Context, language: TargetSpeechLanguage): Boolean
    suspend fun transcribePcm(
        context: Context,
        pcm16k: FloatArray,
        language: TargetSpeechLanguage
    ): Result<RawAsrDecode>
}

data class RawAsrDecode(
    val text: String,
    val confidence: Float,
    val noSpeechProb: Float,
    val backendType: AsrBackendType,
    val backendLabel: String,
    val modelId: String?,
    val audioDurationMs: Long,
    val transcribeMs: Long,
    val rtf: Float
)

/**
 * Manages ASR backend selection, model format isolation (`.bin` GGML -> [WhisperCppBridge],
 * `.cact` -> [CactusRuntimeBridge]), and RAM-tier sequential eviction.
 */
object AsrBackendManager {

    const val MODEL_WHISPER_TINY = "whisper-tiny-multilingual"
    const val MODEL_WHISPER_BASE = "whisper-base-multilingual"
    const val MODEL_WHISTLE_CACT = "whistle"

    data class BackendSelection(
        val backendType: AsrBackendType,
        val modelId: String?,
        val modelFile: File?,
        val badgeLabel: String
    )

    private val whisperBackend = object : AsrEngineBackend {
        override val backendType: AsrBackendType = AsrBackendType.WHISPER_CPP

        override fun isReady(context: Context, language: TargetSpeechLanguage): Boolean =
            resolveWhisperModel(context) != null

        override suspend fun transcribePcm(
            context: Context,
            pcm16k: FloatArray,
            language: TargetSpeechLanguage
        ): Result<RawAsrDecode> {
            val appCtx = context.applicationContext
            val resolved = resolveWhisperModel(appCtx)
                ?: return Result.failure(IllegalStateException("No offline Whisper GGML model ready"))
            val (modelId, file) = resolved

            val nativeRes = WhisperCppBridge.transcribePcm(
                context = appCtx,
                modelFile = file,
                modelId = modelId,
                pcm16k = pcm16k,
                languageHint = language.whisperLangHint
            )

            // Sequential RAM discipline: release Whisper weights promptly on 4 GB / 8 GB devices
            // so conversational Qwen2.5 LLM can load afterward without memory pressure.
            val profile = DeviceCapabilityDetector.detect(appCtx)
            if (profile.tier != RamTier.FLAGSHIP_12GB) {
                WhisperCppBridge.unloadModel(reason = "Sequential RAM release after transcription (${profile.tier.label})")
            }

            return nativeRes.map { out ->
                RawAsrDecode(
                    text = out.rawText,
                    confidence = out.confidence,
                    noSpeechProb = out.noSpeechProb,
                    backendType = AsrBackendType.WHISPER_CPP,
                    backendLabel = if (modelId == MODEL_WHISPER_BASE) "Offline • Whisper Base" else "Offline • Whisper Tiny",
                    modelId = modelId,
                    audioDurationMs = out.audioDurationMs,
                    transcribeMs = out.transcribeMs,
                    rtf = out.rtf
                )
            }
        }
    }

    private val whistleCactusBackend = object : AsrEngineBackend {
        override val backendType: AsrBackendType = AsrBackendType.WHISTLE_CACTUS

        override fun isReady(context: Context, language: TargetSpeechLanguage): Boolean {
            if (language != TargetSpeechLanguage.ENGLISH) return false
            val appCtx = context.applicationContext
            return CactusRuntimeBridge.isNativeAvailable &&
                OfflineModelManager.isModelDownloaded(appCtx, MODEL_WHISTLE_CACT) &&
                CactusRuntimeBridge.modelFile(appCtx, MODEL_WHISTLE_CACT).let { it.exists() && it.length() > 1024L }
        }

        override suspend fun transcribePcm(
            context: Context,
            pcm16k: FloatArray,
            language: TargetSpeechLanguage
        ): Result<RawAsrDecode> {
            val appCtx = context.applicationContext
            val t0 = System.currentTimeMillis()
            val audioMs = ((pcm16k.size.toLong() * 1000L) / 16_000L).coerceAtLeast(1L)
            val profile = DeviceCapabilityDetector.detect(appCtx)
            val res = CactusRuntimeBridge.transcribePcm(
                context = appCtx,
                modelId = MODEL_WHISTLE_CACT,
                pcm16k = pcm16k,
                language = "en"
            )
            CactusRuntimeBridge.scheduleAutoUnload(profile.idleUnloadMs)
            val elapsed = (System.currentTimeMillis() - t0).coerceAtLeast(1L)
            return res.map { raw ->
                val text = extractTranscriptString(raw)
                RawAsrDecode(
                    text = text,
                    confidence = if (text.isBlank()) 0f else 0.72f,
                    noSpeechProb = if (text.isBlank()) 1f else 0.1f,
                    backendType = AsrBackendType.WHISTLE_CACTUS,
                    backendLabel = "Offline • Whistle (.cact)",
                    modelId = MODEL_WHISTLE_CACT,
                    audioDurationMs = audioMs,
                    transcribeMs = elapsed,
                    rtf = elapsed.toFloat() / audioMs.toFloat()
                )
            }
        }
    }

    fun resolveWhisperModel(context: Context): Pair<String, File>? {
        val appCtx = context.applicationContext
        if (!WhisperCppBridge.isNativeAvailable) return null
        OfflineModelManager.initialize(appCtx)
        val profile = DeviceCapabilityDetector.detect(appCtx)
        val preferredOrder = if (profile.tier == RamTier.BUDGET_4GB) {
            listOf(MODEL_WHISPER_TINY, MODEL_WHISPER_BASE)
        } else {
            listOf(MODEL_WHISPER_BASE, MODEL_WHISPER_TINY)
        }
        for (modelId in preferredOrder) {
            if (!OfflineModelManager.isModelDownloaded(appCtx, modelId)) continue
            val file = CactusRuntimeBridge.modelFile(appCtx, modelId)
            if (WhisperCppBridge.isValidGgmlFile(file)) {
                return modelId to file
            }
        }
        return null
    }

    fun selectBestBackend(context: Context, language: TargetSpeechLanguage): BackendSelection {
        val appCtx = context.applicationContext
        val canRunNative = DeviceCapabilityDetector.canRunAiInference(appCtx)

        if (canRunNative) {
            val whisper = resolveWhisperModel(appCtx)
            if (whisper != null) {
                val (id, file) = whisper
                val label = if (id == MODEL_WHISPER_BASE) "Offline • Whisper Base" else "Offline • Whisper Tiny"
                return BackendSelection(AsrBackendType.WHISPER_CPP, id, file, label)
            }
            if (whistleCactusBackend.isReady(appCtx, language)) {
                val file = CactusRuntimeBridge.modelFile(appCtx, MODEL_WHISTLE_CACT)
                return BackendSelection(AsrBackendType.WHISTLE_CACTUS, MODEL_WHISTLE_CACT, file, "Offline • Whistle (.cact)")
            }
        }

        val srAvailable = runCatching { SpeechRecognizer.isRecognitionAvailable(appCtx) }.getOrDefault(false)
        return if (srAvailable) {
            BackendSelection(
                backendType = AsrBackendType.ANDROID_HEADLESS_STT,
                modelId = null,
                modelFile = null,
                badgeLabel = "In-App • ${language.chipLabel}"
            )
        } else {
            BackendSelection(
                backendType = AsrBackendType.NONE,
                modelId = null,
                modelFile = null,
                badgeLabel = "Download Whisper"
            )
        }
    }

    suspend fun transcribeOfflinePcm(
        context: Context,
        pcm16k: FloatArray,
        language: TargetSpeechLanguage
    ): Result<RawAsrDecode> {
        val appCtx = context.applicationContext
        if (!DeviceCapabilityDetector.canRunAiInference(appCtx)) {
            return Result.failure(IllegalStateException("Offline AI paused by low-battery / thermal guard"))
        }
        if (whisperBackend.isReady(appCtx, language)) {
            return whisperBackend.transcribePcm(appCtx, pcm16k, language)
        }
        if (whistleCactusBackend.isReady(appCtx, language)) {
            return whistleCactusBackend.transcribePcm(appCtx, pcm16k, language)
        }
        return Result.failure(IllegalStateException("No offline Whisper/Whistle model installed for ${language.displayLabel}"))
    }

    fun supportMatrix(context: Context): List<LanguageSupportInfo> {
        val appCtx = context.applicationContext
        return TargetSpeechLanguage.entries.map { lang ->
            val selection = selectBestBackend(appCtx, lang)
            val status = when {
                selection.backendType == AsrBackendType.WHISPER_CPP && lang.directOfflineModelSupported ->
                    "Ready (${selection.badgeLabel})"
                selection.backendType == AsrBackendType.WHISPER_CPP ->
                    "Best-Effort (${selection.badgeLabel} + Hindi phonetic fallback)"
                selection.backendType == AsrBackendType.WHISTLE_CACTUS ->
                    "Ready (${selection.badgeLabel})"
                selection.backendType == AsrBackendType.ANDROID_HEADLESS_STT ->
                    "Fallback (${selection.badgeLabel})"
                else -> "Unavailable — download Whisper Tiny/Base"
            }
            val limitation = when (lang) {
                TargetSpeechLanguage.KHORTHA ->
                    "Generic Whisper & Android Hindi STT are NOT natively trained on Khortha. Expect higher errors until you save local Hinglish/Khortha vocabulary corrections."
                TargetSpeechLanguage.OTHER_INDIC ->
                    "Regional dialects rely on Whisper auto-detect; accuracy depends on speaker clarity and Whisper Base."
                else -> null
            }
            LanguageSupportInfo(
                language = lang,
                activeBackend = selection.backendType,
                statusText = status,
                honestLimitationNote = limitation
            )
        }
    }

    suspend fun releaseNativeAsr(reason: String) {
        WhisperCppBridge.unloadModel(reason)
    }

    private fun extractTranscriptString(raw: String): String {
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
