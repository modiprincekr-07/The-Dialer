package com.modiprincekr.thedialer.ai

import android.content.Context
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

data class OieChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val actions: List<OieSuggestedAction> = emptyList(),
    val modelUsedLabel: String? = null,
    val ramReleasedImmediately: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * RAM-Adaptive Conversational Engine powering "Oie Ai".
 * - Grounds every answer strictly in live on-device Dialer data (Call Logs, Contacts, SMS, Finance).
 * - Uses the selected local LLM (`Qwen2.5`, `Gemma-3`, `SmolLM2`, or user-imported `.gguf`/`.litertlm`/`.bin`)
 *   when present & eligible, falling back cleanly to the zero-hallucination deterministic engine.
 * - Enforces `Auto-Free RAM Immediately After Reply` (default ON for 4 GB & 8 GB RAM) by calling
 *   `CactusRuntimeBridge.releaseAllModels()` as soon as generation completes.
 */
object OieAiEngine {

    private val _messages = MutableStateFlow<List<OieChatMessage>>(emptyList())
    val messages: StateFlow<List<OieChatMessage>> = _messages.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    fun isAutoFreeRamEnabled(context: Context): Boolean {
        val appCtx = context.applicationContext
        val prefs = PreferenceManager(appCtx)
        val defaultOn = DeviceCapabilityDetector.detect(appCtx).tier != RamTier.FLAGSHIP_12GB
        return prefs.getBoolean(PreferenceManager.KEY_OIE_AI_AUTO_FREE_RAM, defaultOn)
    }

    fun setAutoFreeRamEnabled(context: Context, enabled: Boolean) {
        PreferenceManager(context.applicationContext)
            .setBoolean(PreferenceManager.KEY_OIE_AI_AUTO_FREE_RAM, enabled)
    }

    fun clearConversation() {
        _messages.value = emptyList()
    }

    suspend fun ask(context: Context, rawQuery: String) {
        val query = rawQuery.trim()
        if (query.isBlank() || _isGenerating.value) return
        val appCtx = context.applicationContext

        val userMsg = OieChatMessage(
            id = "u_${System.currentTimeMillis()}",
            isUser = true,
            text = query
        )
        _messages.update { it + userMsg }
        _isGenerating.value = true

        try {
            val replyMsg = withContext(Dispatchers.IO) {
                val grounded = OieAiActionEngine.gatherGroundedContext(appCtx, query)
                val (deterministicReply, actions) = OieAiActionEngine.buildGroundedReplyAndActions(query, grounded)

                val preferredModel = OfflineModelManager.resolvePreferredConversationalModel(appCtx)
                val autoFree = isAutoFreeRamEnabled(appCtx)
                val canUseNativeLlm = preferredModel != null &&
                    CactusRuntimeBridge.isNativeAvailable &&
                    DeviceCapabilityDetector.canRunAiInference(appCtx)

                var finalReply = deterministicReply
                var modelLabel = "Grounded Engine"
                var releasedImmediately = false

                if (canUseNativeLlm && preferredModel != null) {
                    val (label, file) = preferredModel
                    val factsBlock = OieAiActionEngine.buildLlmGroundingSummary(grounded)
                    val systemPrompt =
                        "You are Oie Ai, an on-device assistant inside The Dialer app. " +
                            "Answer concisely in the exact language/tone of the user (Hinglish, Hindi, or English). " +
                            "Use ONLY the verified facts below; never invent names, numbers, or amounts.\n\n" +
                            "VERIFIED_FACTS:\n$factsBlock\nBASE_SUMMARY:\n$deterministicReply"

                    val llmRes = CactusRuntimeBridge.completeTextWithFile(
                        context = appCtx,
                        modelFile = file,
                        systemPrompt = systemPrompt,
                        input = query,
                        maxTokens = 260,
                        releaseAfterReply = autoFree
                    )
                    val llmText = llmRes.getOrNull()?.trim().orEmpty()
                    if (llmText.isNotBlank() && !llmText.startsWith("!ERR")) {
                        finalReply = llmText
                        modelLabel = label
                        releasedImmediately = autoFree && CactusRuntimeBridge.telemetry.value.activeLoadedModelsCount == 0
                    }
                }

                OieChatMessage(
                    id = "a_${System.currentTimeMillis()}",
                    isUser = false,
                    text = finalReply,
                    actions = actions,
                    modelUsedLabel = modelLabel,
                    ramReleasedImmediately = releasedImmediately
                )
            }
            _messages.update { it + replyMsg }
        } finally {
            _isGenerating.value = false
        }
    }
}
