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
 * - Syncs response language with the active App Language (`OieAiActionEngine.resolveEffectiveLanguageTag`).
 * - Grounds every answer strictly in live on-device Dialer data (Call Logs, Contacts, SMS, Finance).
 * - Uses ONLY genuine conversational LLMs (`Qwen2.5`, `Llama-3.2`, or user-imported `.gguf`/`.litertlm`/`.bin`),
 *   NEVER binding `Needle 3`, and strips any raw JSON/tool-call payload before displaying text.
 * - Immediately releases all native LLM memory (`CactusRuntimeBridge.releaseAllModels()`) right after reply
 *   when `Auto-Free RAM Immediately After Reply` is enabled.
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
                val langTag = OieAiActionEngine.resolveEffectiveLanguageTag(appCtx, query)
                val grounded = OieAiActionEngine.gatherGroundedContext(appCtx, query)
                val (deterministicReply, actions) = OieAiActionEngine.buildGroundedReplyAndActions(
                    query = query,
                    ctx = grounded,
                    langTag = langTag
                )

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
                    val targetLangInstruction = when (langTag) {
                        "hi" -> "Respond in natural Devanagari Hindi (हिन्दी)."
                        "hinglish" -> "Respond in natural Hinglish (Hindi in Roman script mixed with English)."
                        "ta" -> "Respond in natural Tamil (தமிழ்)."
                        "ar" -> "Respond in natural Arabic (العربية)."
                        else -> "Respond in clear, natural English."
                    }
                    val systemPrompt =
                        "You are Oie Ai inside The Dialer app. $targetLangInstruction " +
                            "Write 2 to 4 helpful sentences in plain prose (NEVER output JSON or tool calls). " +
                            "Use ONLY the verified device facts below.\n\n" +
                            "VERIFIED_FACTS:\n$factsBlock\nGROUNDED_ANSWER:\n$deterministicReply"

                    val llmRes = CactusRuntimeBridge.completeTextWithFile(
                        context = appCtx,
                        modelFile = file,
                        systemPrompt = systemPrompt,
                        toolsJson = null,
                        input = query,
                        maxTokens = 220,
                        releaseAfterReply = autoFree
                    )
                    val sanitized = llmRes.getOrNull()?.let { CactusRuntimeBridge.sanitizeLlmTextOutput(it) }.orEmpty()
                    if (sanitized.isNotBlank()) {
                        finalReply = sanitized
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
