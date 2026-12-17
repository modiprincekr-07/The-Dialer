package com.modiprincekr.thedialer.ai.inference

import android.content.Context
import com.modiprincekr.thedialer.ai.CactusRuntimeBridge

/**
 * Turn-scoped LLM session manager (optimized for 8 GB RAM Motorola Edge 60 Pro while scaling 4–12 GB+):
 * - Keeps the selected LLM mapped and warm ACROSS all steps within a single user turn
 *   (e.g., Planner -> Tool Call -> Final Response), calling `cactus_reset()` between steps.
 * - Executes full native weight release (`CactusRuntimeBridge.releaseAllModels`) ONLY when the
 *   final turn completes (if Auto-Free RAM is enabled) or delegates to the RAM-tier idle timer.
 */
object InferenceSession {

    suspend fun runWarmStep(
        context: Context,
        candidate: SelectedLlmCandidate,
        systemPrompt: String,
        toolsJson: String? = null,
        userInput: String,
        maxTokens: Int? = null,
        timeoutMs: Long? = null,
        rawStructuredOutput: Boolean = (toolsJson != null)
    ): Result<String> {
        val fastCfg = CactusRuntimeBridge.fastChatConfig()
        return CactusRuntimeBridge.runWarmTurnStep(
            context = context,
            modelFile = candidate.file,
            modelId = candidate.modelId,
            systemPrompt = systemPrompt,
            toolsJson = toolsJson,
            input = userInput,
            maxTokens = maxTokens ?: fastCfg.maxTokens,
            timeoutMs = timeoutMs ?: fastCfg.hardTimeoutMs,
            releaseAfterStep = false,
            rawStructuredOutput = rawStructuredOutput
        )
    }

    suspend fun completeFinalStep(
        context: Context,
        candidate: SelectedLlmCandidate,
        systemPrompt: String,
        userInput: String,
        maxTokens: Int? = null,
        timeoutMs: Long? = null
    ): Pair<Result<String>, Boolean> {
        val appCtx = context.applicationContext
        val autoFree = ModelSelector.isAutoFreeRamEnabled(appCtx)
        val fastCfg = CactusRuntimeBridge.fastChatConfig()
        val result = CactusRuntimeBridge.runWarmTurnStep(
            context = appCtx,
            modelFile = candidate.file,
            modelId = candidate.modelId,
            systemPrompt = systemPrompt,
            toolsJson = null,
            input = userInput,
            maxTokens = maxTokens ?: fastCfg.maxTokens,
            timeoutMs = timeoutMs ?: fastCfg.hardTimeoutMs,
            releaseAfterStep = autoFree,
            rawStructuredOutput = false
        )
        if (!autoFree) {
            val profile = ModelSelector.detectProfile(appCtx)
            CactusRuntimeBridge.scheduleAutoUnload(profile.idleUnloadMs)
        }
        val releasedNow = autoFree && CactusRuntimeBridge.telemetry.value.activeLoadedModelsCount == 0
        return result to releasedNow
    }

    suspend fun finishTurn(context: Context): Boolean {
        val appCtx = context.applicationContext
        val autoFree = ModelSelector.isAutoFreeRamEnabled(appCtx)
        return if (autoFree) {
            CactusRuntimeBridge.releaseAllModels("Turn completed (Auto-Free RAM)")
            CactusRuntimeBridge.telemetry.value.activeLoadedModelsCount == 0
        } else {
            val profile = ModelSelector.detectProfile(appCtx)
            CactusRuntimeBridge.scheduleAutoUnload(profile.idleUnloadMs)
            false
        }
    }
}
