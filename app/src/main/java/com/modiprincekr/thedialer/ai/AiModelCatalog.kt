package com.modiprincekr.thedialer.ai

enum class AiVendor(val label: String) {
    CACTUS("Cactus Engine"),
    DESERT_ANT("Desert Ant Labs")
}

enum class AiModality(val label: String) {
    ACTION("Action"),
    TEXT("Text"),
    SOUND("Sound"),
    VISION("Vision"),
    INK("Ink")
}

enum class AiTaskType {
    ACTION_ROUTER,
    SPEECH_TO_TEXT,
    VISION_OCR,
    PII_REDACTION,
    EMOJI_SUGGESTION,
    LANGUAGE_DETECTION,
    TEXT_CLASSIFICATION,
    THREAT_SCORING,
    SUMMARIZATION,
    NOISE_REDUCTION,
    AUDIO_ANALYSIS,
    FACE_MATCH
}

enum class RamTier(val label: String) {
    BUDGET_4GB("Budget (<= 4 GB)"),
    MID_8GB("Mid-Range (6–8 GB)"),
    FLAGSHIP_12GB("Flagship (12 GB+)")
}

data class AiModelSpec(
    val id: String,
    val name: String,
    val vendor: AiVendor,
    val modality: AiModality,
    val taskType: AiTaskType,
    val taskSummary: String,
    val description: String,
    val sizeMb: Double,
    val downloadUrl: String? = null,
    val sha256: String? = null,
    val bundled: Boolean = false,
    val minRamTier: RamTier = RamTier.BUDGET_4GB,
    val cactusCapabilityBit: Int = 0
)

/**
 * Curated offline AI model catalog extracted from Bmax / Cactus v4.0.0 & Desert Ant Labs.
 * Used for RAM-tier scheduling, Phase 2 Model Manager downloads, and offline dialer features.
 */
object AiModelCatalog {

    const val CACTUS_RUNTIME_VERSION = "4.0.0"
    const val CACTUS_LIB_ARM64_SHA256 =
        "4f75e975f6a859979a2715a89fdbc0fc32742cde001f8674598cf89017d39fdf"

    private const val HF_CACTUS_BASE = "https://huggingface.co/Cactus-Compute"

    val all: List<AiModelSpec> = listOf(
        // Cactus native runtime models (.cact)
        AiModelSpec(
            id = "needle3",
            name = "Needle 3",
            vendor = AiVendor.CACTUS,
            modality = AiModality.ACTION,
            taskType = AiTaskType.ACTION_ROUTER,
            taskSummary = "Turns requests into structured actions",
            description = "Lightweight instruction & tool-calling model for SMS intent parsing, quick replies, and action routing.",
            sizeMb = 35.3,
            downloadUrl = "$HF_CACTUS_BASE/needle3/resolve/main/needle3.cact",
            minRamTier = RamTier.BUDGET_4GB,
            cactusCapabilityBit = CactusNative.TEXT
        ),
        AiModelSpec(
            id = "whistle",
            name = "Whistle",
            vendor = AiVendor.CACTUS,
            modality = AiModality.SOUND,
            taskType = AiTaskType.SPEECH_TO_TEXT,
            taskSummary = "Fast offline speech-to-text (7 languages)",
            description = "On-device call recording & voice note transcription (EN, DE, FR, ES, IT, NL, PL).",
            sizeMb = 16.9,
            downloadUrl = "$HF_CACTUS_BASE/whistle/resolve/main/whistle.cact",
            minRamTier = RamTier.BUDGET_4GB,
            cactusCapabilityBit = CactusNative.SPEECH
        ),
        AiModelSpec(
            id = "mirage",
            name = "Mirage",
            vendor = AiVendor.CACTUS,
            modality = AiModality.VISION,
            taskType = AiTaskType.VISION_OCR,
            taskSummary = "Describes scenes & printed text",
            description = "Tiny on-device vision model for scene description and Latin OCR on contact cards/documents.",
            sizeMb = 21.6,
            downloadUrl = "$HF_CACTUS_BASE/mirage/resolve/main/mirage.cact",
            minRamTier = RamTier.MID_8GB,
            cactusCapabilityBit = CactusNative.VISION
        ),
        // Desert Ant Labs tiny single-task metadata catalog
        AiModelSpec(
            id = "tongue",
            name = "Tongue",
            vendor = AiVendor.DESERT_ANT,
            modality = AiModality.TEXT,
            taskType = AiTaskType.LANGUAGE_DETECTION,
            taskSummary = "Detects 84 languages offline",
            description = "Ultra-tiny language classifier useful for Hinglish/regional script detection before routing.",
            sizeMb = 2.0,
            bundled = true,
            minRamTier = RamTier.BUDGET_4GB
        ),
        AiModelSpec(
            id = "emo",
            name = "Emo",
            vendor = AiVendor.DESERT_ANT,
            modality = AiModality.TEXT,
            taskType = AiTaskType.EMOJI_SUGGESTION,
            taskSummary = "Suggests emoji for quick replies",
            description = "Picks contextually relevant emoji from 812 candidates in 22 languages.",
            sizeMb = 11.0,
            minRamTier = RamTier.BUDGET_4GB
        ),
        AiModelSpec(
            id = "redact",
            name = "Redact",
            vendor = AiVendor.DESERT_ANT,
            modality = AiModality.TEXT,
            taskType = AiTaskType.PII_REDACTION,
            taskSummary = "Hides personal details in text",
            description = "Detects phone numbers, emails, names, and OTP/PII entities across 27 languages.",
            sizeMb = 24.5,
            minRamTier = RamTier.MID_8GB
        ),
        AiModelSpec(
            id = "gist",
            name = "Gist",
            vendor = AiVendor.DESERT_ANT,
            modality = AiModality.TEXT,
            taskType = AiTaskType.TEXT_CLASSIFICATION,
            taskSummary = "Classifies SMS & notes into topics",
            description = "36-topic taxonomy classifier across 101 languages for banking, OTP, delivery & promo SMS sorting.",
            sizeMb = 74.0,
            minRamTier = RamTier.MID_8GB
        ),
        AiModelSpec(
            id = "toxic",
            name = "Toxic",
            vendor = AiVendor.DESERT_ANT,
            modality = AiModality.TEXT,
            taskType = AiTaskType.THREAT_SCORING,
            taskSummary = "Scores scam, abuse & threat SMS",
            description = "Multi-label safety scorer flagging threatening, abusive, or coercive scam messages across 35 languages.",
            sizeMb = 103.0,
            minRamTier = RamTier.MID_8GB
        ),
        AiModelSpec(
            id = "title",
            name = "Title",
            vendor = AiVendor.DESERT_ANT,
            modality = AiModality.TEXT,
            taskType = AiTaskType.SUMMARIZATION,
            taskSummary = "Writes concise titles & summaries",
            description = "Generates 3–8 word titles and 1–2 sentence call-note / transcript summaries.",
            sizeMb = 364.0,
            minRamTier = RamTier.FLAGSHIP_12GB
        ),
        AiModelSpec(
            id = "clear",
            name = "Clear",
            vendor = AiVendor.DESERT_ANT,
            modality = AiModality.SOUND,
            taskType = AiTaskType.NOISE_REDUCTION,
            taskSummary = "Removes speech background noise",
            description = "Cleans up recorded call audio by stripping background noise and room echo.",
            sizeMb = 24.0,
            minRamTier = RamTier.MID_8GB
        ),
        AiModelSpec(
            id = "ear",
            name = "Ear",
            vendor = AiVendor.DESERT_ANT,
            modality = AiModality.SOUND,
            taskType = AiTaskType.LANGUAGE_DETECTION,
            taskSummary = "Identifies spoken language",
            description = "Identifies the spoken language from short call audio clips across ~100 languages.",
            sizeMb = 10.7,
            minRamTier = RamTier.BUDGET_4GB
        ),
        AiModelSpec(
            id = "who",
            name = "Who",
            vendor = AiVendor.DESERT_ANT,
            modality = AiModality.SOUND,
            taskType = AiTaskType.AUDIO_ANALYSIS,
            taskSummary = "Splits call audio by speaker",
            description = "Speaker diarization marking turn boundaries to 10ms precision for up to 4 speakers.",
            sizeMb = 32.0,
            minRamTier = RamTier.FLAGSHIP_12GB
        ),
        AiModelSpec(
            id = "voz",
            name = "Voz",
            vendor = AiVendor.DESERT_ANT,
            modality = AiModality.SOUND,
            taskType = AiTaskType.SPEECH_TO_TEXT,
            taskSummary = "High-accuracy STT (25 languages)",
            description = "Parakeet TDT 0.6B v3 offline speech recognizer with word-level timestamps.",
            sizeMb = 1245.0,
            minRamTier = RamTier.FLAGSHIP_12GB
        )
    )

    private val byId: Map<String, AiModelSpec> = all.associateBy { it.id }

    fun find(id: String): AiModelSpec? = byId[id]

    fun cactusModels(): List<AiModelSpec> = all.filter { it.vendor == AiVendor.CACTUS }

    fun recommendedForTier(tier: RamTier): List<AiModelSpec> = when (tier) {
        RamTier.BUDGET_4GB -> listOfNotNull(byId["whistle"], byId["needle3"], byId["tongue"])
        RamTier.MID_8GB -> listOfNotNull(byId["whistle"], byId["needle3"], byId["gist"], byId["redact"])
        RamTier.FLAGSHIP_12GB -> listOfNotNull(
            byId["whistle"], byId["needle3"], byId["gist"], byId["toxic"], byId["title"]
        )
    }
}
