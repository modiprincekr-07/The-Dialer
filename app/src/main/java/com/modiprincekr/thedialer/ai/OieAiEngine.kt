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
 * RAM-Adaptive Conversational, Learning & Agentic Engine powering "Oie Ai":
 * 1. Continuous Learning (`OieAiMemoryManager.tryLearnFromMessage`) extracts & persists personal facts,
 *    birthdays, relationships, preferences & corrections directly from chat.
 * 2. Birthday Countdown (`OieAiMemoryManager.answerBirthdayQueryIfMatched`) checks Learned Memory +
 *    Contacts birthday events with relationship normalization (`mother` -> `Maa`).
 * 3. In-App Agentic Control (`OieAiAgentExecutor.tryExecuteCommand`) executes real Dialer actions in <150ms.
 * 4. Structured Stats & Explicit Contact Search (`OieAiActionEngine.buildStructuredDataReplyIfMatched`) in <150ms.
 * 5. Greetings, Small Talk & Open-Ended Chat route to the downloaded conversational LLM (`Qwen2.5` /
 *    `Llama-3.2`) grounded with top 8 learned memories, streaming tokens and releasing RAM immediately.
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
            OieAiMemoryManager.initialize(appCtx)

            // Stage 1: Continuous Chat Memory Learning (<20ms)
            val learnedReply = withContext(Dispatchers.IO) {
                OieAiMemoryManager.tryLearnFromMessage(appCtx, query, langTag)
            }
            if (learnedReply != null) {
                _messages.update {
                    it + OieChatMessage(
                        id = "a_${System.currentTimeMillis()}",
                        isUser = false,
                        text = learnedReply,
                        modelUsedLabel = "Memory Saved"
                    )
                }
                return
            }

            // Stage 2: Birthday Countdown (Learned Memory + Android Contacts Events)
            val birthdayReply = withContext(Dispatchers.IO) {
                OieAiMemoryManager.answerBirthdayQueryIfMatched(appCtx, query, langTag)
            }
            if (birthdayReply != null) {
                _messages.update {
                    it + OieChatMessage(
                        id = "a_${System.currentTimeMillis()}",
                        isUser = false,
                        text = birthdayReply,
                        modelUsedLabel = "Memory & Events"
                    )
                }
                return
            }

            // Stage 3: In-App Agentic Command Execution (<150ms)
            val agentResult = withContext(Dispatchers.IO) {
                OieAiAgentExecutor.tryExecuteCommand(appCtx, query, langTag)
            }
            if (agentResult != null) {
                _messages.update {
                    it + OieChatMessage(
                        id = "a_${System.currentTimeMillis()}",
                        isUser = false,
                        text = agentResult.reply,
                        actions = agentResult.actions,
                        modelUsedLabel = "Agent Executor"
                    )
                }
                agentResult.pendingScreenRoute?.let { routeKey ->
                    _navigationEvents.tryEmit(OieNavigationEvent.OpenScreen(routeKey))
                }
                agentResult.pendingSmsThread?.let { (tid, addr, title) ->
                    _navigationEvents.tryEmit(OieNavigationEvent.OpenSmsThread(tid, addr, title))
                }
                return
            }

            val isGreeting = OieAiActionEngine.isGreetingOrSmallTalk(query)

            // Stage 4: Exact Device Stat Lookups / Explicit Contact Search (<150ms)
            val grounded = withContext(Dispatchers.IO) {
                OieAiActionEngine.gatherGroundedContext(appCtx, query)
            }
            if (!isGreeting) {
                val structuredMatch = withContext(Dispatchers.IO) {
                    OieAiActionEngine.buildStructuredDataReplyIfMatched(query, grounded, langTag)
                }
                if (structuredMatch != null) {
                    _messages.update {
                        it + OieChatMessage(
                            id = "a_${System.currentTimeMillis()}",
                            isUser = false,
                            text = structuredMatch.first,
                            actions = structuredMatch.second,
                            modelUsedLabel = "Instant Grounded"
                        )
                    }
                    return
                }
            }

            // Stage 5: Greetings & Open-Ended Chat -> Downloaded Conversational LLM (with Learned Memory grounding)
            val userNameMemory = OieAiMemoryManager.memories.value
                .firstOrNull { it.category == MemoryCategory.PREFERENCE && it.subject.equals("User Name", ignoreCase = true) }
                ?.value
            val fallbackReply = if (isGreeting) {
                OieAiActionEngine.buildGreetingFallbackReply(langTag, userNameMemory)
            } else {
                when (langTag) {
                    "hi" -> "मैं आपकी मदद करने के लिए तैयार हूँ! आप मुझसे कॉल लॉग, UPI खर्च, जन्मदिन, या कोई ऐप एक्शन पूछ सकते हैं — या बेहतर बातचीत के लिए Qwen2.5 डाउनलोड करें।"
                    "hinglish" -> "Main aapki madad ke liye ready hoon! Aap calls, UPI spend, birthdays ya koi bhi action pooch sakte hain — aur deep chat ke liye Oie Ai Hub se Qwen2.5 download karein."
                    else -> "I'm ready to help! Ask me about your calls, UPI spend, birthdays, teach me things to remember, or download Qwen2.5 in Oie Ai Hub for full offline chat."
                }
            }

            val preferredModel = OfflineModelManager.resolvePreferredConversationalModel(appCtx)
            val autoFree = isAutoFreeRamEnabled(appCtx)
            val canUseNativeLlm = preferredModel != null &&
                CactusRuntimeBridge.isNativeAvailable &&
                DeviceCapabilityDetector.canRunAiInference(appCtx)

            var finalReply = fallbackReply
            var modelLabel = if (isGreeting) "Friendly Assistant" else "Grounded Engine"
            var releasedImmediately = false

            if (canUseNativeLlm && preferredModel != null) {
                val (label, file) = preferredModel
                val fastCfg = CactusRuntimeBridge.fastChatConfig()
                val memoryContext = OieAiMemoryManager.buildPromptMemoryContext(appCtx, query, maxItems = 8)
                val langRule = when (langTag) {
                    "hi" -> "Reply naturally in Hindi."
                    "hinglish" -> "Reply naturally in Hinglish."
                    "ta" -> "Reply naturally in Tamil."
                    "ar" -> "Reply naturally in Arabic."
                    else -> "Reply warmly and naturally in clear English."
                }
                val memorySuffix = if (memoryContext.isNotBlank()) " MEMORY: $memoryContext." else ""
                val compactSystemPrompt =
                    "You are Oie Ai, a helpful personal assistant inside The Dialer app. $langRule Be concise (1-3 sentences), friendly, plain text only (no JSON).$memorySuffix"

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

            // Stream words smoothly into the live chat bubble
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
                            list.map { m -> if (m.id == msgId) m.copy(text = partial) else m }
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
                        actions = emptyList(),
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
