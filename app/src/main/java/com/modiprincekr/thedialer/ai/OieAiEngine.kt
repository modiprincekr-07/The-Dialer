package com.modiprincekr.thedialer.ai

import android.content.Context
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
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

sealed class OieNavigationEvent {
    data class OpenScreen(val routeKey: String) : OieNavigationEvent()
    data class OpenSmsThread(val threadId: Long, val address: String, val title: String?) : OieNavigationEvent()
}

/**
 * RAM-Adaptive Conversational & Agentic Engine powering "Oie Ai":
 * 1. In-app Agentic Control (`OieAiAgentExecutor`) executes calls, WhatsApp calls, SMS, blocks,
 *    Ghost Mode, Silence Unknown, Spam Auto-Block, Fake Calls, Notes, and navigation in <150ms.
 * 2. Fast Tool-First Data Lookups (`OieAiActionEngine.buildStructuredDataReplyIfMatched`) answer
 *    recent calls, call history, missed calls, UPI spend, balance, and SMS summaries in <150ms
 *    in the active App Language without stalling on LLM generation.
 * 3. Open-ended conversational queries use tuned native Cactus inference (`nCtx=512`, `nBatch=256`,
 *    `threads=2..4`, `maxTokens=64`, compact <100-token system prompt, 4000ms hard timeout) with
 *    live word streaming and immediate post-reply RAM release.
 */
object OieAiEngine {

    private val _messages = MutableStateFlow<List<OieChatMessage>>(emptyList())
    val messages: StateFlow<List<OieChatMessage>> = _messages.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _navigationEvents = MutableSharedFlow<OieNavigationEvent>(extraBufferCapacity = 8)
    val navigationEvents: SharedFlow<OieNavigationEvent> = _navigationEvents.asSharedFlow()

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
            val langTag = OieAiActionEngine.resolveEffectiveLanguageTag(appCtx, query)

            // Stage 1: Agentic Command Execution (<150ms)
            val agentResult = withContext(Dispatchers.IO) {
                OieAiAgentExecutor.tryExecuteCommand(appCtx, query, langTag)
            }
            if (agentResult != null) {
                val replyMsg = OieChatMessage(
                    id = "a_${System.currentTimeMillis()}",
                    isUser = false,
                    text = agentResult.reply,
                    actions = agentResult.actions,
                    modelUsedLabel = "Agent Executor",
                    ramReleasedImmediately = false
                )
                _messages.update { it + replyMsg }
                agentResult.pendingScreenRoute?.let { routeKey ->
                    _navigationEvents.tryEmit(OieNavigationEvent.OpenScreen(routeKey))
                }
                agentResult.pendingSmsThread?.let { (tid, addr, title) ->
                    _navigationEvents.tryEmit(OieNavigationEvent.OpenSmsThread(tid, addr, title))
                }
                return
            }

            // Stage 2: Fast Structured Device Data Lookup (<150ms)
            val grounded = withContext(Dispatchers.IO) {
                OieAiActionEngine.gatherGroundedContext(appCtx, query)
            }
            val structuredMatch = withContext(Dispatchers.IO) {
                OieAiActionEngine.buildStructuredDataReplyIfMatched(query, grounded, langTag)
            }
            if (structuredMatch != null) {
                val replyMsg = OieChatMessage(
                    id = "a_${System.currentTimeMillis()}",
                    isUser = false,
                    text = structuredMatch.first,
                    actions = structuredMatch.second,
                    modelUsedLabel = "Instant Grounded",
                    ramReleasedImmediately = false
                )
                _messages.update { it + replyMsg }
                return
            }

            // Stage 3: Tuned Native C++ Inference for Open-Ended Chat (1–3s, hard 4000ms cap)
            val (fallbackReply, fallbackActions) = OieAiActionEngine.buildGroundedReplyAndActions(
                query = query,
                ctx = grounded,
                langTag = langTag
            )

            val preferredModel = OfflineModelManager.resolvePreferredConversationalModel(appCtx)
            val autoFree = isAutoFreeRamEnabled(appCtx)
            val canUseNativeLlm = preferredModel != null &&
                CactusRuntimeBridge.isNativeAvailable &&
                DeviceCapabilityDetector.canRunAiInference(appCtx)

            var finalReply = fallbackReply
            var modelLabel = "Grounded Engine"
            var releasedImmediately = false

            if (canUseNativeLlm && preferredModel != null) {
                val (label, file) = preferredModel
                val fastCfg = CactusRuntimeBridge.fastChatConfig()
                val langRule = when (langTag) {
                    "hi" -> "Reply in natural Hindi."
                    "hinglish" -> "Reply in natural Hinglish."
                    "ta" -> "Reply in natural Tamil."
                    "ar" -> "Reply in natural Arabic."
                    else -> "Reply in clear English."
                }
                // Compact <100-token prompt for 1-3s mobile inference
                val compactSystemPrompt =
                    "You are Oie Ai inside The Dialer. $langRule Answer concisely in 1-3 sentences, plain text only (no JSON)."

                val llmRes = withContext(Dispatchers.IO) {
                    CactusRuntimeBridge.completeTextWithFile(
                        context = appCtx,
                        modelFile = file,
                        systemPrompt = compactSystemPrompt,
                        toolsJson = null,
                        input = query,
                        maxTokens = fastCfg.maxTokens,
                        timeoutMs = fastCfg.hardTimeoutMs,
                        releaseAfterReply = autoFree
                    )
                }
                val sanitized = llmRes.getOrNull()?.let { CactusRuntimeBridge.sanitizeLlmTextOutput(it) }.orEmpty()
                if (sanitized.isNotBlank()) {
                    finalReply = sanitized
                    modelLabel = label
                    releasedImmediately = autoFree && CactusRuntimeBridge.telemetry.value.activeLoadedModelsCount == 0
                } else {
                    releasedImmediately = autoFree && CactusRuntimeBridge.telemetry.value.activeLoadedModelsCount == 0
                }
            }

            // Stream tokens cleanly into the live chat bubble so text appears responsively
            val msgId = "a_${System.currentTimeMillis()}"
            val words = finalReply.split(Regex("""(?<=\s)""")).filter { it.isNotEmpty() }
            if (words.size > 4) {
                _messages.update {
                    it + OieChatMessage(
                        id = msgId,
                        isUser = false,
                        text = "",
                        actions = emptyList(),
                        modelUsedLabel = modelLabel,
                        ramReleasedImmediately = releasedImmediately
                    )
                }
                val sb = StringBuilder()
                val stepDelay = (360L / words.size.coerceAtLeast(1)).coerceIn(8L, 28L)
                for ((idx, token) in words.withIndex()) {
                    sb.append(token)
                    if (idx % 2 == 1 || idx == words.lastIndex) {
                        val partial = sb.toString()
                        val isLast = idx == words.lastIndex
                        _messages.update { list ->
                            list.map { m ->
                                if (m.id == msgId) m.copy(
                                    text = partial,
                                    actions = if (isLast) fallbackActions else emptyList()
                                ) else m
                            }
                        }
                        if (!isLast) delay(stepDelay)
                    }
                }
            } else {
                _messages.update {
                    it + OieChatMessage(
                        id = msgId,
                        isUser = false,
                        text = finalReply,
                        actions = fallbackActions,
                        modelUsedLabel = modelLabel,
                        ramReleasedImmediately = releasedImmediately
                    )
                }
            }
        } finally {
            _isGenerating.value = false
        }
    }
}
