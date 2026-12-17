package com.modiprincekr.thedialer.ai

import android.content.Context
import com.modiprincekr.thedialer.ai.core.ActionHistoryEntry
import com.modiprincekr.thedialer.ai.core.ActionHistoryStore
import com.modiprincekr.thedialer.ai.core.AiOrchestrator
import com.modiprincekr.thedialer.ai.core.ConfirmationManager
import com.modiprincekr.thedialer.ai.core.DisambiguationOption
import com.modiprincekr.thedialer.ai.core.ExecutionResult
import com.modiprincekr.thedialer.ai.core.PendingConfirmation
import com.modiprincekr.thedialer.ai.inference.ModelSelector
import com.modiprincekr.thedialer.ai.memory.ConversationMemory
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OieChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val actions: List<OieSuggestedAction> = emptyList(),
    val modelUsedLabel: String? = null,
    val ramReleasedImmediately: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
    val pendingConfirmation: PendingConfirmation? = null,
    val disambiguationOptions: List<DisambiguationOption> = emptyList(),
    val resolvedConfirmationState: String? = null
)

sealed class OieNavigationEvent {
    data class OpenScreen(val routeKey: String) : OieNavigationEvent()
    data class OpenSmsThread(val threadId: Long, val address: String, val title: String?) : OieNavigationEvent()
}

/**
 * Unified UI facade for Oie Ai delegating all routing, planning, validation, ambiguity handling,
 * risk-gated confirmations, memory grounding, and turn-scoped LLM sessions to [AiOrchestrator].
 */
object OieAiEngine {

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _messages = MutableStateFlow<List<OieChatMessage>>(emptyList())
    val messages: StateFlow<List<OieChatMessage>> = _messages.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _navigationEvents = MutableSharedFlow<OieNavigationEvent>(extraBufferCapacity = 8)
    val navigationEvents: SharedFlow<OieNavigationEvent> = _navigationEvents.asSharedFlow()

    val actionHistory: StateFlow<List<ActionHistoryEntry>> = ActionHistoryStore.entries

    fun initializeHistory(context: Context) {
        ActionHistoryStore.initialize(context.applicationContext)
    }

    suspend fun undoAction(context: Context, undoTokenOrId: String): String =
        AiOrchestrator.undoAction(context.applicationContext, undoTokenOrId)

    fun isAutoFreeRamEnabled(context: Context): Boolean =
        ModelSelector.isAutoFreeRamEnabled(context)

    fun setAutoFreeRamEnabled(context: Context, enabled: Boolean) {
        PreferenceManager(context.applicationContext)
            .setBoolean(PreferenceManager.KEY_OIE_AI_AUTO_FREE_RAM, enabled)
    }

    suspend fun loadPersistedHistory(context: Context) {
        if (_messages.value.isNotEmpty()) return
        val appCtx = context.applicationContext
        val rows = ConversationMemory.loadMessagesSnapshot(appCtx, limit = 60)
        if (rows.isNotEmpty() && _messages.value.isEmpty()) {
            _messages.value = rows.map { row ->
                OieChatMessage(
                    id = "db_${row.id}",
                    isUser = row.role == "user",
                    text = row.content,
                    modelUsedLabel = row.modelUsed,
                    timestamp = row.timestamp
                )
            }
        }
    }

    fun clearConversation(context: Context? = null) {
        ConfirmationManager.clearAll()
        _messages.value = emptyList()
        context?.applicationContext?.let { appCtx ->
            ioScope.launch {
                ConversationMemory.clearConversationHistory(appCtx)
            }
        }
    }

    suspend fun ask(context: Context, rawQuery: String) {
        val query = rawQuery.trim()
        if (query.isBlank() || _isGenerating.value) return
        val appCtx = context.applicationContext

        val recentTurns = _messages.value
            .filter { it.text.isNotBlank() && it.modelUsedLabel != "Streaming…" }
            .takeLast(4)
            .map { it.isUser to it.text }

        val userMsg = OieChatMessage(
            id = "u_${System.currentTimeMillis()}",
            isUser = true,
            text = query
        )
        _messages.update { it + userMsg }
        _isGenerating.value = true

        val streamMsgId = "a_stream_${System.currentTimeMillis()}"
        val streamBuffer = StringBuilder()
        var streamedToUi = false

        try {
            val result = AiOrchestrator.handleUserQuery(
                context = appCtx,
                rawQuery = query,
                shortTermTurns = recentTurns
            ) { tokenChunk ->
                synchronized(streamBuffer) {
                    streamBuffer.append(tokenChunk)
                    val textSoFar = streamBuffer.toString()
                    if (!streamedToUi) {
                        streamedToUi = true
                        _messages.update {
                            it + OieChatMessage(
                                id = streamMsgId,
                                isUser = false,
                                text = textSoFar,
                                modelUsedLabel = "Streaming…"
                            )
                        }
                    } else {
                        _messages.update { list ->
                            list.map { m -> if (m.id == streamMsgId) m.copy(text = textSoFar) else m }
                        }
                    }
                }
            }
            if (streamedToUi && result is ExecutionResult.Reply) {
                _messages.update { list ->
                    list.map { m ->
                        if (m.id == streamMsgId) {
                            m.copy(
                                text = result.text,
                                actions = result.actions,
                                modelUsedLabel = result.modelUsedLabel,
                                ramReleasedImmediately = result.ramReleasedImmediately
                            )
                        } else m
                    }
                }
            } else {
                if (streamedToUi) {
                    _messages.update { list -> list.filterNot { it.id == streamMsgId } }
                }
                emitExecutionResult(result)
            }
        } finally {
            _isGenerating.value = false
        }
    }

    suspend fun confirmPendingAction(context: Context, messageId: String, confirmationId: String) {
        if (_isGenerating.value) return
        _isGenerating.value = true
        try {
            _messages.update { list ->
                list.map { m ->
                    if (m.id == messageId) m.copy(resolvedConfirmationState = "Confirmed") else m
                }
            }
            val result = AiOrchestrator.confirmPendingAction(context.applicationContext, confirmationId)
            emitExecutionResult(result)
        } finally {
            _isGenerating.value = false
        }
    }

    suspend fun cancelPendingAction(context: Context, messageId: String, confirmationId: String) {
        val langTag = OieAiActionEngine.resolveEffectiveLanguageTag(context.applicationContext)
        _messages.update { list ->
            list.map { m ->
                if (m.id == messageId) m.copy(resolvedConfirmationState = "Cancelled") else m
            }
        }
        val res = AiOrchestrator.cancelPendingAction(context.applicationContext, confirmationId, langTag)
        _messages.update {
            it + OieChatMessage(
                id = "a_${System.currentTimeMillis()}",
                isUser = false,
                text = res.text,
                modelUsedLabel = res.modelUsedLabel
            )
        }
    }

    suspend fun selectDisambiguationOption(
        context: Context,
        messageId: String,
        option: DisambiguationOption
    ) {
        if (_isGenerating.value) return
        _isGenerating.value = true
        try {
            _messages.update { list ->
                list.map { m ->
                    if (m.id == messageId) {
                        m.copy(
                            disambiguationOptions = emptyList(),
                            resolvedConfirmationState = "Selected: ${option.displayTitle}"
                        )
                    } else m
                }
            }
            val result = AiOrchestrator.selectDisambiguationOption(context.applicationContext, option)
            emitExecutionResult(result)
        } finally {
            _isGenerating.value = false
        }
    }

    private suspend fun emitExecutionResult(result: ExecutionResult) {
        when (result) {
            is ExecutionResult.ActionExecuted -> {
                _messages.update {
                    it + OieChatMessage(
                        id = "a_${System.currentTimeMillis()}",
                        isUser = false,
                        text = result.text,
                        actions = result.actions,
                        modelUsedLabel = result.modelUsedLabel,
                        ramReleasedImmediately = result.ramReleasedImmediately
                    )
                }
                result.pendingScreenRoute?.let { routeKey ->
                    _navigationEvents.tryEmit(OieNavigationEvent.OpenScreen(routeKey))
                }
                result.pendingSmsThread?.let { (tid, addr, title) ->
                    _navigationEvents.tryEmit(OieNavigationEvent.OpenSmsThread(tid, addr, title))
                }
            }

            is ExecutionResult.NeedsConfirmation -> {
                val conf = result.confirmation
                val bubbleText = if (conf.priorSummaries.isNotEmpty()) {
                    conf.priorSummaries.joinToString("\n\n")
                } else {
                    conf.summary
                }
                _messages.update {
                    it + OieChatMessage(
                        id = "a_${System.currentTimeMillis()}",
                        isUser = false,
                        text = bubbleText,
                        actions = conf.priorActions,
                        modelUsedLabel = result.modelUsedLabel,
                        pendingConfirmation = conf
                    )
                }
            }

            is ExecutionResult.NeedsClarification -> {
                _messages.update {
                    it + OieChatMessage(
                        id = "a_${System.currentTimeMillis()}",
                        isUser = false,
                        text = result.prompt,
                        modelUsedLabel = result.modelUsedLabel,
                        disambiguationOptions = result.candidates
                    )
                }
            }

            is ExecutionResult.Reply -> {
                streamAssistantReply(
                    text = result.text,
                    actions = result.actions,
                    modelLabel = result.modelUsedLabel,
                    ramReleased = result.ramReleasedImmediately
                )
            }

            is ExecutionResult.Denied -> {
                _messages.update {
                    it + OieChatMessage(
                        id = "a_${System.currentTimeMillis()}",
                        isUser = false,
                        text = result.reason,
                        modelUsedLabel = "Blocked / Privacy Gate"
                    )
                }
            }

            is ExecutionResult.Error -> {
                _messages.update {
                    it + OieChatMessage(
                        id = "a_${System.currentTimeMillis()}",
                        isUser = false,
                        text = result.message,
                        modelUsedLabel = "Notice"
                    )
                }
            }
        }
    }

    private suspend fun streamAssistantReply(
        text: String,
        actions: List<OieSuggestedAction>,
        modelLabel: String?,
        ramReleased: Boolean
    ) {
        val msgId = "a_${System.currentTimeMillis()}"
        val words = text.split(Regex("""(?<=\s)""")).filter { it.isNotEmpty() }
        if (words.size > 4 && actions.isEmpty()) {
            _messages.update {
                it + OieChatMessage(
                    id = msgId,
                    isUser = false,
                    text = "",
                    actions = actions,
                    modelUsedLabel = modelLabel,
                    ramReleasedImmediately = ramReleased
                )
            }
            val sb = StringBuilder()
            val stepDelay = (320L / words.size.coerceAtLeast(1)).coerceIn(8L, 24L)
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
                    text = text,
                    actions = actions,
                    modelUsedLabel = modelLabel,
                    ramReleasedImmediately = ramReleased
                )
            }
        }
    }
}
