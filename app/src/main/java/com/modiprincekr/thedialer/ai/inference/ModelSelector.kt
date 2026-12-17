package com.modiprincekr.thedialer.ai.inference

import android.content.Context
import com.modiprincekr.thedialer.ai.AiModelCatalog
import com.modiprincekr.thedialer.ai.CactusRuntimeBridge
import com.modiprincekr.thedialer.ai.DeviceAiProfile
import com.modiprincekr.thedialer.ai.DeviceCapabilityDetector
import com.modiprincekr.thedialer.ai.OfflineModelManager
import com.modiprincekr.thedialer.ai.RamTier
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import java.io.File

data class SelectedLlmCandidate(
    val modelId: String,
    val label: String,
    val file: File,
    val formatExtension: String,
    val isCactusNativeContainer: Boolean
)

/**
 * Selects the optimal conversational LLM and runtime strategy for the current device's
 * RAM tier (tuned primarily for 8 GB Android 17 devices while scaling 4 GB <-> 12 GB+),
 * thermal state, battery guard, and active model files.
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
        val ext = file.extension.lowercase()
        return SelectedLlmCandidate(
            modelId = activeId,
            label = label,
            file = file,
            formatExtension = ext,
            isCactusNativeContainer = (ext == "cact")
        )
    }

    fun canRunNativeInference(context: Context): Boolean {
        val appCtx = context.applicationContext
        return CactusRuntimeBridge.isNativeAvailable &&
            DeviceCapabilityDetector.canRunAiInference(appCtx)
    }
}
