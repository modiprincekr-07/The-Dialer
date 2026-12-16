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
    CONVERSATIONAL_LLM,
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
        // RAM-Adaptive Oie Ai Conversational LLMs (.cact / GGUF quantized)
        AiModelSpec(
            id = "smollm2-360m-instruct",
            name = "SmolLM2-360M-Instruct",
            vendor = AiVendor.CACTUS,
            modality = AiModality.TEXT,
            taskType = AiTaskType.CONVERSATIONAL_LLM,
            taskSummary = "Ultra-light 4GB conversational LLM (~230 MB)",
            description = "Compact Q4 instruction model ideal for 4 GB RAM devices with near-instant RAM release after replies.",
            sizeMb = 230.0,
            downloadUrl = "$HF_CACTUS_BASE/SmolLM2-360M-Instruct/resolve/main/smollm2-360m-instruct.cact",
            minRamTier = RamTier.BUDGET_4GB,
            cactusCapabilityBit = CactusNative.TEXT
        ),
        AiModelSpec(
            id = "qwen2.5-0.5b-instruct",
            name = "Qwen2.5-0.5B-Instruct",
            vendor = AiVendor.CACTUS,
            modality = AiModality.TEXT,
            taskType = AiTaskType.CONVERSATIONAL_LLM,
            taskSummary = "4GB RAM multilingual Hinglish/Hindi LLM (~350 MB, Q4)",
            description = "High-efficiency Q4 multilingual assistant handling Hinglish, Hindi, and English queries on 4 GB devices.",
            sizeMb = 350.0,
            downloadUrl = "$HF_CACTUS_BASE/Qwen2.5-0.5B-Instruct/resolve/main/qwen2.5-0.5b-instruct.cact",
            minRamTier = RamTier.BUDGET_4GB,
            cactusCapabilityBit = CactusNative.TEXT
        ),
        AiModelSpec(
            id = "gemma-3-1b-it",
            name = "Gemma-3-1B-IT",
            vendor = AiVendor.CACTUS,
            modality = AiModality.TEXT,
            taskType = AiTaskType.CONVERSATIONAL_LLM,
            taskSummary = "8GB RAM Google Gemma 3 1B conversational LLM (~700 MB, Q4)",
            description = "Balanced 1B instruction-tuned LLM with strong Hindi/English reasoning and tool grounding on 8 GB phones.",
            sizeMb = 700.0,
            downloadUrl = "$HF_CACTUS_BASE/gemma-3-1b-it/resolve/main/gemma-3-1b-it.cact",
            minRamTier = RamTier.MID_8GB,
            cactusCapabilityBit = CactusNative.TEXT
        ),
        AiModelSpec(
            id = "qwen2.5-1.5b-instruct",
            name = "Qwen2.5-1.5B-Instruct",
            vendor = AiVendor.CACTUS,
            modality = AiModality.TEXT,
            taskType = AiTaskType.CONVERSATIONAL_LLM,
            taskSummary = "8GB RAM high-accuracy multilingual LLM (~950 MB, Q4)",
            description = "Sharp Hinglish & Hindi structured summarization and financial Q&A model tuned for 8 GB devices.",
            sizeMb = 950.0,
            downloadUrl = "$HF_CACTUS_BASE/Qwen2.5-1.5B-Instruct/resolve/main/qwen2.5-1.5b-instruct.cact",
            minRamTier = RamTier.MID_8GB,
            cactusCapabilityBit = CactusNative.TEXT
        ),
        AiModelSpec(
            id = "gemma-3n-e2b",
            name = "Gemma-3n-E2B",
            vendor = AiVendor.CACTUS,
            modality = AiModality.TEXT,
            taskType = AiTaskType.CONVERSATIONAL_LLM,
            taskSummary = "12GB+ Flagship Gemini Nano architecture (~1.5 GB)",
            description = "Flagship MatFormer on-device LLM engineered for mobile NPUs and 12 GB+ RAM flagships.",
            sizeMb = 1500.0,
            downloadUrl = "$HF_CACTUS_BASE/gemma-3n-E2B-it/resolve/main/gemma-3n-e2b.cact",
            minRamTier = RamTier.FLAGSHIP_12GB,
            cactusCapabilityBit = CactusNative.TEXT
        ),
        AiModelSpec(
            id = "qwen2.5-3b-instruct",
            name = "Qwen2.5-3B-Instruct",
            vendor = AiVendor.CACTUS,
            modality = AiModality.TEXT,
            taskType = AiTaskType.CONVERSATIONAL_LLM,
            taskSummary = "12GB+ Flagship multilingual 3B LLM (~1.8 GB, Q4)",
            description = "Desktop-class multi-turn Hinglish, Hindi & English assistant with deep instruction following.",
            sizeMb = 1800.0,
            downloadUrl = "$HF_CACTUS_BASE/Qwen2.5-3B-Instruct/resolve/main/qwen2.5-3b-instruct.cact",
            minRamTier = RamTier.FLAGSHIP_12GB,
            cactusCapabilityBit = CactusNative.TEXT
        ),
        // Cactus native tiny task models (.cact)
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
            id = "whisper-tiny-multilingual",
            name = "Whisper Tiny Multilingual",
            vendor = AiVendor.CACTUS,
            modality = AiModality.SOUND,
            taskType = AiTaskType.SPEECH_TO_TEXT,
            taskSummary = "Offline Hindi, Hinglish & 99 languages (4GB safe)",
            description = "Compact multilingual Whisper speech-to-text supporting Devanagari Hindi, Hinglish, and English offline.",
            sizeMb = 42.0,
            downloadUrl = "$HF_CACTUS_BASE/whisper-tiny/resolve/main/whisper-tiny.cact",
            minRamTier = RamTier.BUDGET_4GB,
            cactusCapabilityBit = CactusNative.SPEECH
        ),
        AiModelSpec(
            id = "whisper-base-multilingual",
            name = "Whisper Base Multilingual",
            vendor = AiVendor.CACTUS,
            modality = AiModality.SOUND,
            taskType = AiTaskType.SPEECH_TO_TEXT,
            taskSummary = "Higher-accuracy Hindi, Hinglish & multilingual STT",
            description = "Higher-accuracy multilingual Whisper speech model for clear Hindi, Hinglish, and Indian-accent dictation.",
            sizeMb = 78.0,
            downloadUrl = "$HF_CACTUS_BASE/whisper-base/resolve/main/whisper-base.cact",
            minRamTier = RamTier.MID_8GB,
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

    fun conversationalModels(): List<AiModelSpec> =
        all.filter { it.taskType == AiTaskType.CONVERSATIONAL_LLM }

    fun conversationalModelsForTier(tier: RamTier): List<AiModelSpec> = when (tier) {
        RamTier.BUDGET_4GB -> listOfNotNull(byId["smollm2-360m-instruct"], byId["qwen2.5-0.5b-instruct"])
        RamTier.MID_8GB -> listOfNotNull(byId["gemma-3-1b-it"], byId["qwen2.5-1.5b-instruct"])
        RamTier.FLAGSHIP_12GB -> listOfNotNull(byId["gemma-3n-e2b"], byId["qwen2.5-3b-instruct"])
    }

    fun recommendedForTier(tier: RamTier): List<AiModelSpec> = when (tier) {
        RamTier.BUDGET_4GB -> listOfNotNull(byId["whistle"], byId["needle3"], byId["tongue"])
        RamTier.MID_8GB -> listOfNotNull(byId["whistle"], byId["needle3"], byId["gist"], byId["redact"])
        RamTier.FLAGSHIP_12GB -> listOfNotNull(
            byId["whistle"], byId["needle3"], byId["gist"], byId["toxic"], byId["title"]
        )
    }
}
