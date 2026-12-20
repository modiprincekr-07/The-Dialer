package com.modiprincekr.thedialer.ai.inference

import android.content.Context
import com.modiprincekr.thedialer.ai.CactusRuntimeBridge
import com.modiprincekr.thedialer.ai.LlamaCppBridge

/**
 * Dual-engine turn-scoped inference session manager:
 * - `.gguf` models -> [LlamaCppBridge] (`libthedialer_llama.so`, Qwen ChatML or Llama-3 prompt)
 * - `.cact` v2 models -> [CactusRuntimeBridge] (`libcactus.so`)
 *
 * Keeps weights mapped & warm across steps within a single turn (using KV reset between steps)
 * and unloads real native RAM on turn completion when Auto-Free RAM is enabled.
 */
object InferenceSession {

    suspend fun runWarmStep(
        context: Context,
        candidate: SelectedLlmCandidate,
        systemPrompt: String,
        toolsJson: String? = null,
        userInput: String,
        shortTermTurns: List<Pair<Boolean, String>> = emptyList(),
        maxTokens: Int? = null,
        timeoutMs: Long? = null,
        rawStructuredOutput: Boolean = (toolsJson != null),
        onToken: ((String) -> Unit)? = null
    ): Result<String> {
        val fastCfg = CactusRuntimeBridge.fastChatConfig()
        return when (candidate.backend) {
            InferenceBackend.LLAMA_CPP_GGUF -> {
                val formatted = PromptBuilder.buildFormattedTurnPrompt(
                    systemPrompt = systemPrompt,
                    userQuery = userInput,
                    isLlama3Format = candidate.isLlama3Format,
                    shortTermTurns = shortTermTurns,
                    isGemmaFormat = candidate.isGemmaFormat
                )
                LlamaCppBridge.runWarmTurnStep(
                    context = context,
                    modelFile = candidate.file,
                    modelId = candidate.modelId,
                    formattedPrompt = formatted,
                    maxTokens = maxTokens ?: fastCfg.maxTokens,
                    temperature = if (rawStructuredOutput) 0.1f else 0.65f,
                    timeoutMs = timeoutMs ?: 12_000L,
                    releaseAfterStep = false,
                    onToken = onToken
                )
            }
            InferenceBackend.CACTUS_CACT -> {
                CactusRuntimeBridge.runWarmTurnStep(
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
            InferenceBackend.UNSUPPORTED -> {
                Result.failure(UnsupportedOperationException("Unsupported model format '.${candidate.formatExtension}'"))
            }
        }
    }

    suspend fun completeFinalStep(
        context: Context,
        candidate: SelectedLlmCandidate,
        systemPrompt: String,
        userInput: String,
        shortTermTurns: List<Pair<Boolean, String>> = emptyList(),
        maxTokens: Int? = null,
        timeoutMs: Long? = null,
        onToken: ((String) -> Unit)? = null
    ): Pair<Result<String>, Boolean> {
        val appCtx = context.applicationContext
        val autoFree = ModelSelector.isAutoFreeRamEnabled(appCtx)
        val fastCfg = CactusRuntimeBridge.fastChatConfig()

        val result = when (candidate.backend) {
            InferenceBackend.LLAMA_CPP_GGUF -> {
                val formatted = PromptBuilder.buildFormattedTurnPrompt(
                    systemPrompt = systemPrompt,
                    userQuery = userInput,
                    isLlama3Format = candidate.isLlama3Format,
                    shortTermTurns = shortTermTurns,
                    isGemmaFormat = candidate.isGemmaFormat
                )
                val res = LlamaCppBridge.runWarmTurnStep(
                    context = appCtx,
                    modelFile = candidate.file,
                    modelId = candidate.modelId,
                    formattedPrompt = formatted,
                    maxTokens = maxTokens ?: fastCfg.maxTokens,
                    temperature = 0.65f,
                    timeoutMs = timeoutMs ?: 12_000L,
                    releaseAfterStep = autoFree,
                    onToken = onToken
                )
                if (!autoFree) {
                    val profile = ModelSelector.detectProfile(appCtx)
                    LlamaCppBridge.scheduleAutoUnload(profile.idleUnloadMs)
                }
                res
            }
            InferenceBackend.CACTUS_CACT -> {
                val res = CactusRuntimeBridge.runWarmTurnStep(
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
                res
            }
            InferenceBackend.UNSUPPORTED -> {
                Result.failure(UnsupportedOperationException("Unsupported model format '.${candidate.formatExtension}'"))
            }
        }

        val releasedNow = autoFree &&
            !LlamaCppBridge.telemetry.value.isModelLoaded &&
            CactusRuntimeBridge.telemetry.value.activeLoadedModelsCount == 0
        return result to releasedNow
    }

    suspend fun finishTurn(context: Context): Boolean {
        val appCtx = context.applicationContext
        val autoFree = ModelSelector.isAutoFreeRamEnabled(appCtx)
        return if (autoFree) {
            LlamaCppBridge.unloadModel("Turn completed (Auto-Free RAM)")
            CactusRuntimeBridge.releaseAllModels("Turn completed (Auto-Free RAM)")
            !LlamaCppBridge.telemetry.value.isModelLoaded &&
                CactusRuntimeBridge.telemetry.value.activeLoadedModelsCount == 0
        } else {
            val profile = ModelSelector.detectProfile(appCtx)
            LlamaCppBridge.scheduleAutoUnload(profile.idleUnloadMs)
            CactusRuntimeBridge.scheduleAutoUnload(profile.idleUnloadMs)
            false
        }
    }
}
