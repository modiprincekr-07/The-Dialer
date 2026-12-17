package com.modiprincekr.thedialer.ai.audio

/**
 * Target speech language profiles for The-Dialer's modular ASR pipeline.
 *
 * Notice on Khortha & low-resource Indic languages:
 * - Neither generic `whisper-tiny`/`whisper-base` nor Android `hi-IN` is natively trained
 *   on Khortha grammar/phonology.
 * - [KHORTHA] intentionally sets [directOfflineModelSupported] to `false`, routes best-effort
 *   decoding with a `"hi"` phonetic hint + user correction dictionary adaptation, and explicitly
 *   surfaces uncertainty warnings when confidence is low.
 */
enum class TargetSpeechLanguage(
    val code: String,
    val chipLabel: String,
    val displayLabel: String,
    val whisperLangHint: String,
    val androidLocaleTag: String,
    val directOfflineModelSupported: Boolean,
    val supportSummary: String
) {
    AUTO_HINGLISH(
        code = "auto_hinglish",
        chipLabel = "Auto/Hinglish",
        displayLabel = "Auto / Hinglish (IN)",
        whisperLangHint = "auto",
        androidLocaleTag = "hi-IN",
        directOfflineModelSupported = true,
        supportSummary = "Mixed Hindi + English (IN). Whisper Multilingual + Hinglish dictionary."
    ),
    ENGLISH(
        code = "en",
        chipLabel = "English",
        displayLabel = "English (India / Global)",
        whisperLangHint = "en",
        androidLocaleTag = "en-IN",
        directOfflineModelSupported = true,
        supportSummary = "Full offline support via Whisper Multilingual or Whistle (.cact)."
    ),
    HINDI(
        code = "hi",
        chipLabel = "हिन्दी",
        displayLabel = "Hindi (हिन्दी)",
        whisperLangHint = "hi",
        androidLocaleTag = "hi-IN",
        directOfflineModelSupported = true,
        supportSummary = "Offline support via Whisper Tiny/Base Multilingual (GGML)."
    ),
    HINGLISH(
        code = "hinglish",
        chipLabel = "Hinglish",
        displayLabel = "Hinglish (Roman Hindi + EN)",
        whisperLangHint = "hi",
        androidLocaleTag = "en-IN",
        directOfflineModelSupported = true,
        supportSummary = "Phonetic Hindi-English mix enhanced by editable Hinglish corrections."
    ),
    KHORTHA(
        code = "khortha",
        chipLabel = "Khortha*",
        displayLabel = "Khortha (खोरठा / Experimental)",
        whisperLangHint = "hi",
        androidLocaleTag = "hi-IN",
        directOfflineModelSupported = false,
        supportSummary = "Experimental / low-resource: no pretrained Khortha model yet; uses Hindi phonetic fallback + custom dictionary."
    ),
    OTHER_INDIC(
        code = "other_indic",
        chipLabel = "Indic",
        displayLabel = "Other Indic (Best Effort)",
        whisperLangHint = "auto",
        androidLocaleTag = "hi-IN",
        directOfflineModelSupported = false,
        supportSummary = "Best-effort auto-detect via Whisper Multilingual; accuracy varies by regional dialect."
    );

    companion object {
        fun fromCode(code: String?): TargetSpeechLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: AUTO_HINGLISH
    }
}

enum class AsrBackendType(val badgeLabel: String) {
    WHISPER_CPP("Offline • Whisper"),
    WHISTLE_CACTUS("Offline • Whistle"),
    ANDROID_HEADLESS_STT("In-App • Android STT"),
    NONE("Unavailable")
}

data class SpeechSegment(
    val index: Int,
    val startMs: Long,
    val endMs: Long,
    val samples: FloatArray,
    val rmsEnergy: Float,
    val zcr: Float
) {
    val durationMs: Long get() = (endMs - startMs).coerceAtLeast(0L)
}

data class TranscriptTurn(
    val turnIndex: Int,
    val speakerLabel: String,
    val startMs: Long,
    val endMs: Long,
    val rawText: String,
    val normalizedText: String,
    val isHeuristicEstimate: Boolean = true
)

data class AsrResult(
    val rawText: String,
    val normalizedText: String,
    val language: TargetSpeechLanguage,
    val backendUsed: AsrBackendType,
    val backendLabel: String,
    val confidence: Float,
    val noSpeechProb: Float = 0f,
    val isLowConfidence: Boolean,
    val hallucinationFiltered: Boolean = false,
    val uncertaintyMessage: String? = null,
    val correctionsApplied: List<String> = emptyList(),
    val audioDurationMs: Long = 0L,
    val transcribeMs: Long = 0L,
    val rtf: Float = 0f
)

data class AudioSummaryResult(
    val title: String,
    val fullTranscript: String,
    val summaryText: String,
    val keyPoints: List<String>,
    val actionItems: List<String>,
    val turns: List<TranscriptTurn>,
    val usedLocalLlm: Boolean,
    val backendLabel: String,
    val warningMessage: String? = null
)

data class LanguageEvalAggregate(
    val language: TargetSpeechLanguage,
    val sampleCount: Int,
    val avgWerPercent: Float,
    val avgCerPercent: Float,
    val avgConfidence: Float,
    val avgLatencyMs: Long
)

data class LanguageSupportInfo(
    val language: TargetSpeechLanguage,
    val activeBackend: AsrBackendType,
    val statusText: String,
    val honestLimitationNote: String? = null
)
