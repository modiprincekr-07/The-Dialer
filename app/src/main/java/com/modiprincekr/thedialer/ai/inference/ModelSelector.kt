package com.modiprincekr.thedialer.ai.inference

import android.content.Context
import com.modiprincekr.thedialer.ai.AiModelCatalog
import com.modiprincekr.thedialer.ai.CactusRuntimeBridge
import com.modiprincekr.thedialer.ai.DeviceAiProfile
import com.modiprincekr.thedialer.ai.DeviceCapabilityDetector
import com.modiprincekr.thedialer.ai.LlamaCppBridge
import com.modiprincekr.thedialer.ai.OfflineModelManager
import com.modiprincekr.thedialer.ai.RamTier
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
    val isCactusNativeContainer: Boolean = (backend == InferenceBackend.CACTUS_CACT)
)

/**
 * Selects the optimal conversational LLM & native backend (`.gguf` -> [LlamaCppBridge],
 * `.cact` -> [CactusRuntimeBridge]) based on RAM tier, thermal/battery state, and active model.
 */
object ModelSelector {

    fun detectProfile(context: Context): DeviceAiProfile =
        DeviceCapabilityDetector.detect(context.applicationContext)

    fun isAutoFreeRamEnabled(context: Context): Boolean {
        val appCtx = context.applicationContext
        val prefs = PreferenceManager(appCtx)
        val defaultOn = DeviceCapabilityDetector.detect(appCtx).tier != RamTier.FLAGSHIP_12GB
        return prefs.getBoolean(PreferenceManager.KEY_OIE_AI_AUTO_FREE_RAM, defaultOn)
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
        return SelectedLlmCandidate(
            modelId = activeId,
            label = label,
            file = file,
            formatExtension = ext,
            backend = backend,
            isLlama3Format = isLlama3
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
