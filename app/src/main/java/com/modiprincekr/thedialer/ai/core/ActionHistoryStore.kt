package com.modiprincekr.thedialer.ai.core

import android.content.Context
import com.modiprincekr.thedialer.ai.OieAiAgentExecutor
import com.modiprincekr.thedialer.ai.engines.AudioEngine
import com.modiprincekr.thedialer.ai.engines.ContactEngine
import com.modiprincekr.thedialer.ai.engines.FinanceEngine
import com.modiprincekr.thedialer.ai.engines.MemoryEngine
import com.modiprincekr.thedialer.ai.engines.PrivacyEngine
import com.modiprincekr.thedialer.ai.engines.ScheduleEngine
import com.modiprincekr.thedialer.ai.engines.SmsEngine
import com.modiprincekr.thedialer.ai.memory.MemoryRepository
import com.modiprincekr.thedialer.ai.memory.toHistoryEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

/**
 * Persistent JSON-backed Action History & Undo log (`filesDir/oie_ai_action_history.json`)
 * for Phase 2 (migrating to Room in Phase 3).
 *
 * Security guarantees:
 * - Never stores raw OTP digits, full SMS bodies, PINs, or hidden contact details.
 * - Guards disk writes with [Mutex] + atomic `.tmp` rename, capped at 200 entries.
 */
object ActionHistoryStore {

    private const val FILE_NAME = "oie_ai_action_history.json"
    private const val MAX_HISTORY = 200

    private val mutex = Mutex()
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var loaded = false

    private val _entries = MutableStateFlow<List<ActionHistoryEntry>>(emptyList())
    val entries: StateFlow<List<ActionHistoryEntry>> = _entries.asStateFlow()

    private val OTP_REDACT_REGEX = Regex(
        """\b((?:otp|code|pin|passcode)\s*(?:is|:|=)?\s*)(\d{4,8})\b""",
        RegexOption.IGNORE_CASE
    )
    private val QUOTED_SMS_REDACT_REGEX = Regex(
        "\":\\s*\"[^\"]{16,}\"|saying\\s+\"[^\"]+\"",
        RegexOption.IGNORE_CASE
    )

    fun initialize(context: Context) {
        if (loaded) return
        val appCtx = context.applicationContext
        ioScope.launch {
            ensureLoaded(appCtx)
        }
    }

    suspend fun ensureLoaded(context: Context) {
        if (loaded) return
        val appCtx = context.applicationContext
        mutex.withLock {
            if (loaded) return@withLock
            MemoryRepository.ensureInitialized(appCtx)
            _entries.value = MemoryRepository.getActionLogs(appCtx)
            loaded = true
            ioScope.launch {
                MemoryRepository.actionLogs.collect { logs ->
                    _entries.value = logs.map { it.toHistoryEntry() }
                }
            }
        }
    }

    fun redactSummary(raw: String): String {
        if (raw.isBlank()) return ""
        var s = raw.replace(Regex("\\s+"), " ").trim()
        s = OTP_REDACT_REGEX.replace(s) { m -> "${m.groupValues[1]}[REDACTED]" }
        s = QUOTED_SMS_REDACT_REGEX.replace(s, "[redacted message]")
        return if (s.length <= 160) s else s.take(157).trimEnd() + "..."
    }

    fun categoryForTool(toolName: String): ActionCategory {
        val t = toolName.lowercase(Locale.ROOT)
        return when {
            t.startsWith("contact") || t == "lookup_contact" -> ActionCategory.CONTACTS
            t.startsWith("sms") || t == "send_sms" || t == "summarize_unread_sms" -> ActionCategory.SMS
            t.startsWith("call") || t in setOf("place_call", "get_last_call", "get_call_history", "get_missed_calls") -> ActionCategory.CALLS
            t.startsWith("finance") || t == "get_finance_summary" -> ActionCategory.FINANCE
            t.startsWith("schedule") || t in setOf("schedule_fake_call", "create_reminder") -> ActionCategory.SCHEDULE
            t.startsWith("memory") || t.contains("memory") || t.contains("birthday") || t == "save_note" -> ActionCategory.MEMORY
            else -> ActionCategory.PRIVACY
        }
    }

    fun record(
        context: Context? = null,
        toolName: String,
        title: String,
        summary: String,
        status: ActionStatus = ActionStatus.COMPLETED,
        verificationNote: String = "",
        idempotencyKey: String = "",
        undoPayload: String? = null,
        undoToken: String? = null
    ): ActionHistoryEntry {
        val entry = ActionHistoryEntry(
            actionId = "act_${UUID.randomUUID()}",
            idempotencyKey = idempotencyKey,
            toolName = toolName,
            category = categoryForTool(toolName),
            title = title.ifBlank { humanTitleForTool(toolName) },
            redactedSummary = redactSummary(summary),
            status = status,
            verificationNote = verificationNote,
            timestamp = System.currentTimeMillis(),
            undoPayload = undoPayload,
            undoToken = undoToken
        )
        val appCtx = context?.applicationContext
        if (appCtx != null) {
            ioScope.launch {
                upsertEntry(appCtx, entry)
            }
        } else {
            _entries.value = (listOf(entry) + _entries.value).take(MAX_HISTORY)
        }
        return entry
    }

    /** Backwards-compatible helper preserved from Phase 1 */
    fun record(toolName: String, summary: String, undoToken: String? = null): ActionHistoryEntry =
        record(
            context = null,
            toolName = toolName,
            title = humanTitleForTool(toolName),
            summary = summary,
            status = ActionStatus.COMPLETED,
            undoToken = undoToken
        )

    suspend fun recordSuspending(
        context: Context,
        toolName: String,
        title: String,
        summary: String,
        status: ActionStatus = ActionStatus.COMPLETED,
        verificationNote: String = "",
        idempotencyKey: String = "",
        undoPayload: String? = null,
        undoToken: String? = null
    ): ActionHistoryEntry {
        val entry = ActionHistoryEntry(
            actionId = "act_${UUID.randomUUID()}",
            idempotencyKey = idempotencyKey,
            toolName = toolName,
            category = categoryForTool(toolName),
            title = title.ifBlank { humanTitleForTool(toolName) },
            redactedSummary = redactSummary(summary),
            status = status,
            verificationNote = verificationNote,
            timestamp = System.currentTimeMillis(),
            undoPayload = undoPayload,
            undoToken = undoToken
        )
        upsertEntry(context.applicationContext, entry)
        return entry
    }

    suspend fun updateStatus(
        context: Context,
        actionId: String,
        newStatus: ActionStatus,
        verificationNote: String? = null,
        newSummary: String? = null,
        undoPayload: String? = null,
        undoToken: String? = null
    ) {
        val appCtx = context.applicationContext
        ensureLoaded(appCtx)
        mutex.withLock {
            MemoryRepository.updateActionLogStatus(
                context = appCtx,
                actionId = actionId,
                newStatus = newStatus,
                verificationNote = verificationNote,
                newSummary = newSummary?.let(::redactSummary),
                undoPayload = undoPayload,
                undoToken = undoToken
            )
            _entries.value = MemoryRepository.getActionLogs(appCtx)
        }
    }

    suspend fun undoAction(context: Context, actionId: String): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        ensureLoaded(appCtx)
        val entry = _entries.value.firstOrNull { it.actionId == actionId }
            ?: return@withContext false to "Action entry not found."
        if (!entry.undoAvailable) {
            return@withContext false to "Undo is unavailable for this entry."
        }

        val payload = entry.undoPayload
        val token = entry.undoToken
        val resultMsg: String? = when {
            !payload.isNullOrBlank() -> {
                ContactEngine.undoMutation(appCtx, payload)
                    ?: SmsEngine.undoCategoryCorrection(appCtx, payload)
                    ?: FinanceEngine.undoTransactionCorrection(appCtx, payload)
                    ?: PrivacyEngine.undoPrivacyMutation(appCtx, payload)
                    ?: ScheduleEngine.undoScheduleSuspend(appCtx, payload)
                    ?: AudioEngine.undoNoteMutation(appCtx, payload)
                    ?: MemoryEngine.undoMemorySave(appCtx, payload)
            }
            !token.isNullOrBlank() -> OieAiAgentExecutor.executeUndo(appCtx, token)
            else -> null
        }

        if (resultMsg != null) {
            updateStatus(
                context = appCtx,
                actionId = actionId,
                newStatus = ActionStatus.UNDONE,
                verificationNote = "Undone: $resultMsg"
            )
            true to resultMsg
        } else {
            false to "Undo handler could not revert this action."
        }
    }

    suspend fun clearHistory(context: Context) {
        val appCtx = context.applicationContext
        mutex.withLock {
            MemoryRepository.clearActionLogs(appCtx)
            _entries.value = emptyList()
            loaded = true
        }
    }

    private suspend fun upsertEntry(appCtx: Context, entry: ActionHistoryEntry) {
        ensureLoaded(appCtx)
        mutex.withLock {
            MemoryRepository.upsertActionLog(appCtx, entry)
            _entries.value = MemoryRepository.getActionLogs(appCtx)
        }
    }

    private fun humanTitleForTool(toolName: String): String = when (toolName.lowercase(Locale.ROOT)) {
        "sms.send", "send_sms" -> "Send SMS"
        "sms.correct_category" -> "SMS Category Update"
        "call.place", "place_call" -> "Place Call"
        "contact.create" -> "Create Contact"
        "contact.edit" -> "Edit Contact"
        "contact.delete" -> "Delete Contact"
        "privacy.toggle_ghost", "toggle_ghost_mode" -> "Ghost Mode"
        "privacy.block_number", "block_number" -> "Caller Block"
        "toggle_setting" -> "Privacy Setting"
        "finance.correct_transaction" -> "Finance Correction"
        "schedule.fake_call", "schedule_fake_call" -> "Fake Call Timer"
        "schedule.sms" -> "Scheduled SMS"
        "save_note" -> "Saved Note"
        "memory.save", "save_memory" -> "Saved Memory"
        else -> "Assistant Action"
    }
}
