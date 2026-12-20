package com.modiprincekr.thedialer.ai.inference

import android.content.Context
import com.modiprincekr.thedialer.ai.AiModelCatalog
import com.modiprincekr.thedialer.ai.AiModelSpec
import com.modiprincekr.thedialer.ai.AiTaskType
import com.modiprincekr.thedialer.ai.CactusRuntimeBridge
import com.modiprincekr.thedialer.ai.DeviceAiProfile
import com.modiprincekr.thedialer.ai.DeviceCapabilityDetector
import com.modiprincekr.thedialer.ai.LlamaCppBridge
import com.modiprincekr.thedialer.ai.LlamaTierConfig
import com.modiprincekr.thedialer.ai.OfflineModelManager
import com.modiprincekr.thedialer.ai.RamTier
import com.modiprincekr.thedialer.ai.WhisperCppBridge
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import java.io.File
import java.util.Locale

enum class InferenceBackend {
    LLAMA_CPP_GGUF,
    CACTUS_CACT,
    UNSUPPORTED
}

data class SelectedLlmCandidate(
    val modelId: String,
    val label: String,
    val file: File,
    val formatExtension: String,
    val backend: InferenceBackend,
    val isLlama3Format: Boolean,
    val isGemmaFormat: Boolean = false,
    val isCactusNativeContainer: Boolean = (backend == InferenceBackend.CACTUS_CACT)
)

/**
 * Selects the optimal conversational LLM & native backend (`.gguf` -> [LlamaCppBridge],
 * `.cact` -> [CactusRuntimeBridge]) factoring in available RAM, total RAM, CPU cores,
 * thermal status, storage, model quantization footprint, and single-heavy-model concurrency.
 */
object ModelSelector {

    private const val MIN_PRIMARY_LLM_MB = 50.0

    fun detectProfile(context: Context): DeviceAiProfile =
        DeviceCapabilityDetector.detect(context.applicationContext)

    fun isAutoFreeRamEnabled(context: Context): Boolean {
        val appCtx = context.applicationContext
        val prefs = PreferenceManager(appCtx)
        val defaultOn = DeviceCapabilityDetector.detect(appCtx).tier != RamTier.FLAGSHIP_12GB
        return prefs.getBoolean(PreferenceManager.KEY_OIE_AI_AUTO_FREE_RAM, defaultOn)
    }

    /**
     * Pure Kotlin hardware-aware candidate selector suitable for both runtime and JVM unit tests.
     * Excludes internal helpers (e.g. `Needle 3`) and `< 50 MB` lightweight adapters from primary chat.
     */
    fun selectBestConversationalSpec(
        profile: DeviceAiProfile,
        allSpecs: List<AiModelSpec> = AiModelCatalog.all,
        downloadedIds: Set<String> = emptySet(),
        preferredId: String? = null,
        allowTierOverride: Boolean = false
    ): AiModelSpec? {
        val candidates = allSpecs.filter { spec ->
            spec.taskType == AiTaskType.CONVERSATIONAL_LLM &&
                !spec.isInternalHelper &&
                spec.sizeMb >= MIN_PRIMARY_LLM_MB
        }
        if (candidates.isEmpty()) return null

        val maxSafeModelMb = when (profile.tier) {
            RamTier.BUDGET_4GB -> 600.0
            RamTier.MID_8GB -> 1600.0
            RamTier.FLAGSHIP_12GB -> 4500.0
        }

        val eligible = if (allowTierOverride) {
            candidates
        } else {
            candidates.filter { it.minRamTier.ordinal <= profile.tier.ordinal && it.sizeMb <= maxSafeModelMb }
                .ifEmpty { candidates.filter { it.sizeMb <= maxSafeModelMb } }
                .ifEmpty { candidates }
        }

        if (!preferredId.isNullOrBlank()) {
            eligible.firstOrNull { it.id == preferredId }?.let { return it }
        }
        // Prefer already-downloaded eligible model matching device tier cleanly.
        val downloadedEligible = eligible.filter { it.id in downloadedIds }
        if (downloadedEligible.isNotEmpty()) {
            return downloadedEligible.maxByOrNull { it.sizeMb }
        }
        // Otherwise pick highest capability model fitting device tier (e.g. Qwen2.5-1.5B on 8 GB).
        return eligible.maxByOrNull { it.sizeMb }
    }

    fun computeAdaptiveLlamaConfig(
        profile: DeviceAiProfile,
        oomDowngradeSteps: Int = 0,
        modelSizeMb: Double = 0.0
    ): LlamaTierConfig {
        val isHeavyModel = modelSizeMb >= 3500.0
        val baseCtx = when (profile.tier) {
            RamTier.BUDGET_4GB -> 1024
            RamTier.MID_8GB -> if (isHeavyModel || profile.availableRamGb < 1.8 || profile.thermalLevel >= 2) 1024 else 2048
            RamTier.FLAGSHIP_12GB -> when {
                isHeavyModel -> 2048
                profile.thermalLevel >= 2 -> 2048
                else -> 4096
            }
        }
        val effectiveCtx = when {
            oomDowngradeSteps >= 2 -> 512
            oomDowngradeSteps == 1 -> (baseCtx / 2).coerceAtLeast(512)
            profile.availableRamGb in 0.01..1.05 -> 512
            else -> baseCtx
        }
        val effectiveBatch = when {
            effectiveCtx <= 512 -> 128
            effectiveCtx <= 1024 -> 128
            effectiveCtx <= 2048 -> 256
            else -> 512
        }
        val cores = profile.cpuCores.coerceAtLeast(2)
        val threads = when {
            profile.thermalLevel >= 2 || profile.isPowerSave -> 2
            profile.tier == RamTier.BUDGET_4GB -> cores.coerceIn(2, 4)
            profile.tier == RamTier.MID_8GB -> 4.coerceAtMost(cores)
            else -> cores.coerceIn(4, 6)
        }
        return LlamaTierConfig(nCtx = effectiveCtx, nBatch = effectiveBatch, nThreads = threads)
    }

    fun estimateKvAndWeightsMb(modelSizeMb: Double, nCtx: Int): Long {
        val kvPer512Mb = 28.0
        val overheadMb = 96.0
        return (modelSizeMb + (nCtx / 512.0) * kvPer512Mb + overheadMb).toLong()
    }

    /**
     * Enforces single-heavy-model concurrency on 4 GB & 8 GB RAM tiers by unloading STT (`whisper.cpp`)
     * before loading LLM (`llama.cpp`), and vice versa.
     */
    suspend fun ensureSingleHeavyBackend(context: Context, upcomingBackend: InferenceBackend) {
        val profile = detectProfile(context)
        if (profile.tier != RamTier.FLAGSHIP_12GB || profile.availableRamGb < 2.2) {
            if (upcomingBackend == InferenceBackend.LLAMA_CPP_GGUF && WhisperCppBridge.telemetry.value.isModelLoaded) {
                runCatching { WhisperCppBridge.unloadModel("Preempted by LLM (${profile.tierLabel})") }
            }
            if (upcomingBackend != InferenceBackend.CACTUS_CACT && CactusRuntimeBridge.telemetry.value.activeLoadedModelsCount > 0) {
                runCatching { CactusRuntimeBridge.unloadNow("Preempted by ${upcomingBackend.name}") }
            }
        }
    }

    suspend fun unloadAllAiEngines(reason: String = "Manual release") {
        runCatching { LlamaCppBridge.unloadModel(reason) }
        runCatching { WhisperCppBridge.unloadModel(reason) }
        runCatching { CactusRuntimeBridge.unloadNow(reason) }
    }

    fun selectConversationalModel(context: Context): SelectedLlmCandidate? {
        val appCtx = context.applicationContext
        OfflineModelManager.initialize(appCtx)
        val resolved = OfflineModelManager.resolvePreferredConversationalModel(appCtx) ?: return null
        val (label, file) = resolved
        val activeId = OfflineModelManager.getActiveLlmId(appCtx)
            ?: AiModelCatalog.conversationalModels().firstOrNull {
                CactusRuntimeBridge.modelFile(appCtx, it.id).absolutePath == file.absolutePath
            }?.id
            ?: file.nameWithoutExtension
        val ext = file.extension.lowercase(Locale.ROOT)
        val backend = when (ext) {
            "gguf" -> InferenceBackend.LLAMA_CPP_GGUF
            "cact" -> InferenceBackend.CACTUS_CACT
            else -> InferenceBackend.UNSUPPORTED
        }
        val combinedName = "$activeId $label ${file.name}".lowercase(Locale.ROOT)
        val isLlama3 = combinedName.contains("llama-3") || combinedName.contains("llama3") || combinedName.contains("llama_3")
        val isGemma = combinedName.contains("gemma")
        return SelectedLlmCandidate(
            modelId = activeId,
            label = label,
            file = file,
            formatExtension = ext,
            backend = backend,
            isLlama3Format = isLlama3,
            isGemmaFormat = isGemma
        )
    }

    fun canRunNativeInference(context: Context, candidate: SelectedLlmCandidate? = selectConversationalModel(context)): Boolean {
        val appCtx = context.applicationContext
        if (!DeviceCapabilityDetector.canRunAiInference(appCtx)) return false
        return when (candidate?.backend) {
            InferenceBackend.LLAMA_CPP_GGUF -> LlamaCppBridge.isNativeAvailable
            InferenceBackend.CACTUS_CACT -> CactusRuntimeBridge.isNativeAvailable
            else -> false
        }
    }
}
