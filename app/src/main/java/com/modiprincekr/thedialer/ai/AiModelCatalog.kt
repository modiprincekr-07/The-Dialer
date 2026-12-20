package com.modiprincekr.thedialer.ai

enum class AiVendor(val label: String) {
    CACTUS("Cactus Engine"),
    QWEN("Qwen"),
    META("Meta Llama"),
    GOOGLE("Google Gemma"),
    WHISPER("Whisper.cpp")
}

enum class AiModality(val label: String) {
    CONVERSATIONAL("Oie Ai Chat"),
    SOUND("Voice STT"),
    HELPER("Background Helper")
}

enum class AiTaskType {
    CONVERSATIONAL_LLM,
    ACTION_ROUTER,
    SPEECH_TO_TEXT,
    VISION_OCR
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
    val downloadUrl: String,
    val sha256: String? = null,
    val bundled: Boolean = false,
    val minRamTier: RamTier = RamTier.BUDGET_4GB,
    val cactusCapabilityBit: Int = 0,
    val isInternalHelper: Boolean = false,
    val isHeavyModel: Boolean = false,
    val browserUrl: String? = null
)

/**
 * Curated catalog of 100% public, ungated HuggingFace `resolve/main/` GGUF / GGML / Cactus
 * models tuned by RAM tier for Oie Ai Chat, Hindi/Hinglish/Multilingual Voice, and background helpers.
 */
object AiModelCatalog {

    const val CACTUS_RUNTIME_VERSION = "4.0.0"
    const val CACTUS_LIB_ARM64_SHA256 =
        "4f75e975f6a859979a2715a89fdbc0fc32742cde001f8674598cf89017d39fdf"

    private const val HF_WHISPER_BASE = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main"
    private const val HF_QWEN_BASE = "https://huggingface.co/Qwen"
    private const val HF_BARTOWSKI_BASE = "https://huggingface.co/bartowski"
    private const val HF_CACTUS_BASE = "https://huggingface.co/Cactus-Compute"

    val all: List<AiModelSpec> = listOf(
        // Multilingual Offline Voice Models (GGML Whisper + Whistle)
        AiModelSpec(
            id = "whisper-tiny-multilingual",
            name = "Whisper Tiny Multilingual",
            vendor = AiVendor.WHISPER,
            modality = AiModality.SOUND,
            taskType = AiTaskType.SPEECH_TO_TEXT,
            taskSummary = "4GB Safe • Hindi, Hinglish, English & 99 languages",
            description = "Compact public GGML Whisper Tiny model for offline Devanagari Hindi, Hinglish, and English dictation.",
            sizeMb = 77.7,
            downloadUrl = "$HF_WHISPER_BASE/ggml-tiny.bin",
            minRamTier = RamTier.BUDGET_4GB,
            cactusCapabilityBit = CactusNative.SPEECH
        ),
        AiModelSpec(
            id = "whisper-base-multilingual",
            name = "Whisper Base Multilingual",
            vendor = AiVendor.WHISPER,
            modality = AiModality.SOUND,
            taskType = AiTaskType.SPEECH_TO_TEXT,
            taskSummary = "8GB+ Recommended • High-accuracy Hindi, Hinglish & English",
            description = "Higher-accuracy public GGML Whisper Base model for crisp Hindi, Hinglish, and noisy environments.",
            sizeMb = 148.0,
            downloadUrl = "$HF_WHISPER_BASE/ggml-base.bin",
            minRamTier = RamTier.MID_8GB,
            cactusCapabilityBit = CactusNative.SPEECH
        ),
        AiModelSpec(
            id = "whistle",
            name = "Whistle (Fast EN)",
            vendor = AiVendor.CACTUS,
            modality = AiModality.SOUND,
            taskType = AiTaskType.SPEECH_TO_TEXT,
            taskSummary = "Ultra-light 16.9 MB fast English speech model",
            description = "Compact on-device voice transcription optimized for fast English speech.",
            sizeMb = 16.9,
            downloadUrl = "$HF_CACTUS_BASE/whistle/resolve/main/whistle.cact",
            minRamTier = RamTier.BUDGET_4GB,
            cactusCapabilityBit = CactusNative.SPEECH
        ),

        // Oie Ai Conversational Multilingual LLMs (Public Ungated GGUF Q4_K_M)
        AiModelSpec(
            id = "qwen2.5-0.5b-instruct",
            name = "Qwen2.5-0.5B-Instruct (Q4_K_M)",
            vendor = AiVendor.QWEN,
            modality = AiModality.CONVERSATIONAL,
            taskType = AiTaskType.CONVERSATIONAL_LLM,
            taskSummary = "4GB Safe • Multilingual Hindi, Hinglish & English (~398 MB)",
            description = "Ungated public Q4_K_M GGUF tuned for 4 GB phones with instant post-reply RAM release.",
            sizeMb = 398.0,
            downloadUrl = "$HF_QWEN_BASE/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_k_m.gguf",
            minRamTier = RamTier.BUDGET_4GB,
            cactusCapabilityBit = CactusNative.TEXT
        ),
        AiModelSpec(
            id = "qwen2.5-1.5b-instruct",
            name = "Qwen2.5-1.5B-Instruct (Q4_K_M)",
            vendor = AiVendor.QWEN,
            modality = AiModality.CONVERSATIONAL,
            taskType = AiTaskType.CONVERSATIONAL_LLM,
            taskSummary = "6–8GB Recommended • Fluent English, Hindi, Hinglish, Arabic & Tamil (~986 MB)",
            description = "Multilingual public Q4_K_M GGUF delivering natural Hinglish, Hindi, English, Arabic, Tamil & Bengali responses.",
            sizeMb = 986.0,
            downloadUrl = "$HF_QWEN_BASE/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/qwen2.5-1.5b-instruct-q4_k_m.gguf",
            minRamTier = RamTier.MID_8GB,
            cactusCapabilityBit = CactusNative.TEXT
        ),
        AiModelSpec(
            id = "llama-3.2-1b-instruct",
            name = "Llama-3.2-1B-Instruct (Q4_K_M)",
            vendor = AiVendor.META,
            modality = AiModality.CONVERSATIONAL,
            taskType = AiTaskType.CONVERSATIONAL_LLM,
            taskSummary = "8GB Balanced • Fast mobile Llama 3.2 (~808 MB)",
            description = "Compact 1B instruction-tuned Llama 3.2 GGUF for snappy on-device Q&A.",
            sizeMb = 808.0,
            downloadUrl = "$HF_BARTOWSKI_BASE/Llama-3.2-1B-Instruct-GGUF/resolve/main/Llama-3.2-1B-Instruct-Q4_K_M.gguf",
            minRamTier = RamTier.MID_8GB,
            cactusCapabilityBit = CactusNative.TEXT
        ),
        AiModelSpec(
            id = "qwen2.5-3b-instruct",
            name = "Qwen2.5-3B-Instruct (Q4_K_M)",
            vendor = AiVendor.QWEN,
            modality = AiModality.CONVERSATIONAL,
            taskType = AiTaskType.CONVERSATIONAL_LLM,
            taskSummary = "12GB+ Flagship • Deep multilingual reasoning (~1.93 GB)",
            description = "High-capability 3B multilingual Q4_K_M model for 12 GB+ flagships.",
            sizeMb = 1930.0,
            downloadUrl = "$HF_QWEN_BASE/Qwen2.5-3B-Instruct-GGUF/resolve/main/qwen2.5-3b-instruct-q4_k_m.gguf",
            minRamTier = RamTier.FLAGSHIP_12GB,
            cactusCapabilityBit = CactusNative.TEXT
        ),
        AiModelSpec(
            id = "gemma-3n-e4b-it",
            name = "Gemma 3n E4B Instruct (Q4_K_M)",
            vendor = AiVendor.GOOGLE,
            modality = AiModality.CONVERSATIONAL,
            taskType = AiTaskType.CONVERSATIONAL_LLM,
            taskSummary = "Heavy • 8GB+ Tight / 12GB+ Ideal • Ungated GGUF (~4.33 GB)",
            description = "Google Gemma 3n E4B quantized Q4_K_M GGUF for llama.cpp (verified public unsloth mirror). Uses mmap + compact 1024-2048 context.",
            sizeMb = 4328.8,
            downloadUrl = "https://huggingface.co/unsloth/gemma-3n-E4B-it-GGUF/resolve/main/gemma-3n-E4B-it-Q4_K_M.gguf",
            minRamTier = RamTier.FLAGSHIP_12GB,
            cactusCapabilityBit = CactusNative.TEXT,
            isHeavyModel = true,
            browserUrl = "https://huggingface.co/unsloth/gemma-3n-E4B-it-GGUF"
        ),

        // Internal Background Helpers (Never selectable as Oie Ai chat LLM or SMS summarizer)
        AiModelSpec(
            id = "needle3",
            name = "Needle 3 (Internal Action Helper)",
            vendor = AiVendor.CACTUS,
            modality = AiModality.HELPER,
            taskType = AiTaskType.ACTION_ROUTER,
            taskSummary = "Internal background structured JSON extractor",
            description = "Lightweight background JSON helper for SMS finance/action card parsing (never used directly in chat).",
            sizeMb = 35.3,
            downloadUrl = "$HF_CACTUS_BASE/needle3/resolve/main/needle3.cact",
            minRamTier = RamTier.BUDGET_4GB,
            cactusCapabilityBit = CactusNative.TEXT,
            isInternalHelper = true
        ),
        AiModelSpec(
            id = "mirage",
            name = "Mirage (Vision OCR)",
            vendor = AiVendor.CACTUS,
            modality = AiModality.HELPER,
            taskType = AiTaskType.VISION_OCR,
            taskSummary = "Compact on-device image & OCR helper",
            description = "On-device vision model for Latin text extraction.",
            sizeMb = 21.6,
            downloadUrl = "$HF_CACTUS_BASE/mirage/resolve/main/mirage.cact",
            minRamTier = RamTier.MID_8GB,
            cactusCapabilityBit = CactusNative.VISION,
            isInternalHelper = true
        )
    )

    private val byId: Map<String, AiModelSpec> = all.associateBy { it.id }

    fun find(id: String): AiModelSpec? = byId[id]

    fun conversationalModels(): List<AiModelSpec> =
        all.filter { it.taskType == AiTaskType.CONVERSATIONAL_LLM && !it.isInternalHelper }

    fun conversationalModelsForTier(tier: RamTier): List<AiModelSpec> = when (tier) {
        RamTier.BUDGET_4GB -> listOfNotNull(byId["qwen2.5-0.5b-instruct"])
        RamTier.MID_8GB -> listOfNotNull(byId["qwen2.5-1.5b-instruct"], byId["llama-3.2-1b-instruct"])
        RamTier.FLAGSHIP_12GB -> listOfNotNull(byId["qwen2.5-3b-instruct"], byId["qwen2.5-1.5b-instruct"])
    }

    fun recommendedForTier(tier: RamTier): List<AiModelSpec> = when (tier) {
        RamTier.BUDGET_4GB -> listOfNotNull(byId["whisper-tiny-multilingual"], byId["qwen2.5-0.5b-instruct"])
        RamTier.MID_8GB -> listOfNotNull(byId["whisper-base-multilingual"], byId["qwen2.5-1.5b-instruct"])
        RamTier.FLAGSHIP_12GB -> listOfNotNull(byId["whisper-base-multilingual"], byId["qwen2.5-3b-instruct"])
    }
}
