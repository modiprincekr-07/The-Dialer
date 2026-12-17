package com.modiprincekr.thedialer.ai.core

import android.content.Context
import com.modiprincekr.thedialer.ai.OieAiActionEngine
import com.modiprincekr.thedialer.ai.OieAiAgentExecutor
import com.modiprincekr.thedialer.ai.OieAiMemoryManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import java.util.UUID

/**
 * In-memory Action History log for Phase 1 tool executions (persisted via Room in Phase 3),
 * pairing every state-changing action with its summary and undo token.
 */
object ActionHistoryStore {

    private const val MAX_HISTORY = 50
    private val _entries = MutableStateFlow<List<ActionHistoryEntry>>(emptyList())
    val entries: StateFlow<List<ActionHistoryEntry>> = _entries.asStateFlow()

    fun record(toolName: String, summary: String, undoToken: String? = null): ActionHistoryEntry {
        val entry = ActionHistoryEntry(
            id = "act_${UUID.randomUUID()}",
            toolName = toolName,
            summary = summary,
            undoToken = undoToken
        )
        _entries.update { list -> (listOf(entry) + list).take(MAX_HISTORY) }
        return entry
    }
}

/**
 * Executes validated, risk-checked [ToolCallRequest]s against the deterministic Dialer helpers
 * and records mutating actions in [ActionHistoryStore].
 */
object ToolExecutor {

    suspend fun execute(
        context: Context,
        request: ToolCallRequest,
        modelLabel: String? = null
    ): ExecutionResult {
        val appCtx = context.applicationContext
        val rawQuery = request.args["rawQuery"].orEmpty()
        val langTag = request.langTag.ifBlank {
            OieAiActionEngine.resolveEffectiveLanguageTag(appCtx, rawQuery)
        }

        return when (request.toolName) {
            "save_memory" -> {
                val learned = OieAiMemoryManager.tryLearnFromMessage(appCtx, rawQuery, langTag)
                if (learned != null) {
                    val hist = ActionHistoryStore.record("save_memory", learned)
                    ExecutionResult.ActionExecuted(
                        text = learned,
                        historyEntry = hist,
                        modelUsedLabel = "Memory Saved"
                    )
                } else {
                    ExecutionResult.Denied("Could not extract a memory statement to save.")
                }
            }

            "get_birthday_countdown" -> {
                val targetQuery = rawQuery.ifBlank {
                    request.args["subject"].orEmpty().let { "$it birthday" }
                }
                val reply = OieAiMemoryManager.answerBirthdayQueryIfMatched(appCtx, targetQuery, langTag)
                if (reply != null) {
                    ExecutionResult.Reply(text = reply, modelUsedLabel = "Memory & Events")
                } else {
                    ExecutionResult.Error("Could not evaluate birthday countdown.")
                }
            }

            "open_screen" -> {
                val res = OieAiAgentExecutor.executeNavigationOnly(rawQuery.ifBlank {
                    "open ${request.args["route"].orEmpty()}"
                }, langTag)
                if (res != null) {
                    ExecutionResult.ActionExecuted(
                        text = res.reply,
                        actions = res.actions,
                        pendingScreenRoute = res.pendingScreenRoute,
                        modelUsedLabel = "Agent Executor"
                    )
                } else {
                    ExecutionResult.Error("Unknown destination requested.")
                }
            }

            "schedule_fake_call" -> {
                val res = OieAiAgentExecutor.executeFakeCallOnly(appCtx, rawQuery, langTag)
                val undoTok = res.actions.firstOrNull { !it.undoToken.isNullOrBlank() }?.undoToken
                val hist = ActionHistoryStore.record("schedule_fake_call", res.reply, undoTok)
                ExecutionResult.ActionExecuted(
                    text = res.reply,
                    actions = res.actions,
                    historyEntry = hist,
                    modelUsedLabel = "Agent Executor"
                )
            }

            "save_note" -> {
                val noteBody = request.args["body"].orEmpty().trim()
                val res = OieAiAgentExecutor.executeSaveNoteOnly(appCtx, noteBody, langTag)
                    ?: return ExecutionResult.Denied("Note content cannot be empty.")
                val undoTok = res.actions.firstOrNull { !it.undoToken.isNullOrBlank() }?.undoToken
                val hist = ActionHistoryStore.record("save_note", res.reply, undoTok)
                ExecutionResult.ActionExecuted(
                    text = res.reply,
                    actions = res.actions,
                    historyEntry = hist,
                    modelUsedLabel = "Agent Executor"
                )
            }

            "block_number" -> {
                val wantsUnblock = request.args["action"].equals("unblock", ignoreCase = true)
                val res = OieAiAgentExecutor.executeBlockLastCallerOnly(appCtx, wantsUnblock, langTag)
                val undoTok = res.actions.firstOrNull { !it.undoToken.isNullOrBlank() }?.undoToken
                val hist = ActionHistoryStore.record("block_number", res.reply, undoTok)
                ExecutionResult.ActionExecuted(
                    text = res.reply,
                    actions = res.actions,
                    historyEntry = hist,
                    modelUsedLabel = "Agent Executor"
                )
            }

            "toggle_ghost_mode" -> {
                val enable = request.args["enabled"].equals("true", ignoreCase = true)
                val res = OieAiAgentExecutor.executeGhostModeOnly(appCtx, enable, langTag)
                    ?: return ExecutionResult.Error("Ghost Mode engine is unavailable.")
                val undoTok = res.actions.firstOrNull { !it.undoToken.isNullOrBlank() }?.undoToken
                val hist = ActionHistoryStore.record("toggle_ghost_mode", res.reply, undoTok)
                ExecutionResult.ActionExecuted(
                    text = res.reply,
                    actions = res.actions,
                    historyEntry = hist,
                    modelUsedLabel = "Agent Executor"
                )
            }

            "toggle_setting" -> {
                val setting = request.args["setting"].orEmpty()
                val enable = request.args["enabled"].equals("true", ignoreCase = true)
                val res = OieAiAgentExecutor.executeSettingToggleOnly(appCtx, setting, enable, langTag)
                val undoTok = res.actions.firstOrNull { !it.undoToken.isNullOrBlank() }?.undoToken
                val hist = ActionHistoryStore.record("toggle_setting", res.reply, undoTok)
                ExecutionResult.ActionExecuted(
                    text = res.reply,
                    actions = res.actions,
                    historyEntry = hist,
                    modelUsedLabel = "Agent Executor"
                )
            }

            "place_call" -> {
                val phone = request.args["resolvedNumber"].orEmpty()
                val name = request.args["resolvedName"].orEmpty().ifBlank { phone }
                val isWhatsApp = request.args["channel"].equals("whatsapp", ignoreCase = true)
                val isVideo = request.args["video"].equals("true", ignoreCase = true)
                val res = OieAiAgentExecutor.executeConfirmedCall(appCtx, phone, name, isWhatsApp, isVideo, langTag)
                val hist = ActionHistoryStore.record("place_call", res.reply)
                ExecutionResult.ActionExecuted(
                    text = res.reply,
                    actions = res.actions,
                    historyEntry = hist,
                    modelUsedLabel = "Agent Executor"
                )
            }

            "send_sms" -> {
                val phone = request.args["resolvedNumber"].orEmpty()
                val name = request.args["resolvedName"].orEmpty().ifBlank { phone }
                val body = request.args["message"].orEmpty()
                val res = OieAiAgentExecutor.executeConfirmedSms(appCtx, phone, name, body, langTag)
                val hist = ActionHistoryStore.record("send_sms", res.reply)
                ExecutionResult.ActionExecuted(
                    text = res.reply,
                    actions = res.actions,
                    historyEntry = hist,
                    pendingSmsThread = res.pendingSmsThread,
                    modelUsedLabel = "Agent Executor"
                )
            }

            "get_last_call", "get_call_history", "get_missed_calls",
            "get_finance_summary", "summarize_unread_sms", "lookup_contact", "create_reminder" -> {
                val domain = when (request.toolName) {
                    "get_last_call", "get_call_history", "get_missed_calls" -> setOf(DataDomain.CALLS)
                    "get_finance_summary" -> setOf(DataDomain.FINANCE)
                    "summarize_unread_sms" -> setOf(DataDomain.SMS)
                    "lookup_contact" -> setOf(DataDomain.CONTACTS)
                    else -> emptySet()
                }
                val effectiveQuery = when (request.toolName) {
                    "lookup_contact" -> rawQuery.ifBlank { "find contact ${request.args["query"].orEmpty()}" }
                    else -> rawQuery.ifBlank { request.toolName.replace('_', ' ') }
                }
                val scopedCtx = OieAiActionEngine.gatherScopedContext(appCtx, effectiveQuery, domain)
                val structured = OieAiActionEngine.buildStructuredDataReplyIfMatched(effectiveQuery, scopedCtx, langTag)
                if (structured != null) {
                    ExecutionResult.Reply(
                        text = structured.first,
                        actions = structured.second,
                        modelUsedLabel = modelLabel ?: "Instant Grounded"
                    )
                } else {
                    val emptyMsg = when (langTag.lowercase(Locale.ROOT)) {
                        "hi" -> "इस अनुरोध के लिए कोई मिलान डेटा नहीं मिला।"
                        "hinglish" -> "Is query ke liye koi matching data nahi mila."
                        else -> "No matching data was found for that request."
                    }
                    ExecutionResult.Reply(text = emptyMsg, modelUsedLabel = "Instant Grounded")
                }
            }

            else -> ExecutionResult.Error("Unsupported tool: ${request.toolName}")
        }
    }
}
