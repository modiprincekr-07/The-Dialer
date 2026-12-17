package com.modiprincekr.thedialer.ai.core

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

data class ToolSpec(
    val name: String,
    val description: String,
    val riskLevel: RiskLevel,
    val argKeys: List<String>,
    val categories: Set<AiIntentCategory>,
    val aliases: List<String> = emptyList()
)

/**
 * Authoritative Phase 2 registry mapping canonical dotted engine tools + Phase 1 aliases
 * with explicit risk gates and compact per-intent subset selection (`toolsForIntent`).
 */
object ToolRegistry {

    val allTools: List<ToolSpec> = listOf(
        // Contacts Engine
        ToolSpec(
            name = "contact.search",
            description = "Search visible contacts by partial name, phone, or fuzzy spelling.",
            riskLevel = RiskLevel.READ,
            argKeys = listOf("query"),
            categories = setOf(AiIntentCategory.DATA_LOOKUP, AiIntentCategory.COMPLEX_OR_OPEN_CHAT),
            aliases = listOf("lookup_contact")
        ),
        ToolSpec(
            name = "contact.find_duplicates",
            description = "Detect duplicate visible contacts by phone or name.",
            riskLevel = RiskLevel.READ,
            argKeys = emptyList(),
            categories = setOf(AiIntentCategory.DATA_LOOKUP)
        ),
        ToolSpec(
            name = "contact.merge_preview",
            description = "Preview merging duplicate contacts non-destructively.",
            riskLevel = RiskLevel.READ,
            argKeys = listOf("query"),
            categories = setOf(AiIntentCategory.DATA_LOOKUP)
        ),
        ToolSpec(
            name = "contact.create",
            description = "Create a new saved contact.",
            riskLevel = RiskLevel.CONFIRM_MEDIUM,
            argKeys = listOf("name", "phone", "email"),
            categories = setOf(AiIntentCategory.DIRECT_ACTION)
        ),
        ToolSpec(
            name = "contact.edit",
            description = "Edit an existing visible contact's name, phone, or note.",
            riskLevel = RiskLevel.CONFIRM_MEDIUM,
            argKeys = listOf("target", "newName", "newPhone", "newNote"),
            categories = setOf(AiIntentCategory.DIRECT_ACTION)
        ),
        ToolSpec(
            name = "contact.delete",
            description = "Delete a visible contact (with Undo backup snapshot).",
            riskLevel = RiskLevel.CONFIRM_HIGH,
            argKeys = listOf("target"),
            categories = setOf(AiIntentCategory.DIRECT_ACTION)
        ),

        // SMS Engine
        ToolSpec(
            name = "sms.search",
            description = "Search visible SMS conversations by sender or text.",
            riskLevel = RiskLevel.READ,
            argKeys = listOf("query"),
            categories = setOf(AiIntentCategory.DATA_LOOKUP)
        ),
        ToolSpec(
            name = "sms.find_otp",
            description = "Find the latest verification OTP SMS.",
            riskLevel = RiskLevel.READ,
            argKeys = listOf("sender"),
            categories = setOf(AiIntentCategory.DATA_LOOKUP)
        ),
        ToolSpec(
            name = "sms.conversation",
            description = "Summarize unread SMS threads or view recent conversation snippets.",
            riskLevel = RiskLevel.READ,
            argKeys = listOf("target"),
            categories = setOf(AiIntentCategory.DATA_LOOKUP, AiIntentCategory.COMPLEX_OR_OPEN_CHAT),
            aliases = listOf("summarize_unread_sms")
        ),
        ToolSpec(
            name = "sms.correct_category",
            description = "Correct an SMS thread's inbox category tab.",
            riskLevel = RiskLevel.CONFIRM_MEDIUM,
            argKeys = listOf("target", "category"),
            categories = setOf(AiIntentCategory.DIRECT_ACTION)
        ),
        ToolSpec(
            name = "sms.send",
            description = "Send an SMS message (with SIM slot & confirmation gate) or open chat.",
            riskLevel = RiskLevel.CONFIRM_HIGH,
            argKeys = listOf("target", "message", "simSlot"),
            categories = setOf(AiIntentCategory.DIRECT_ACTION, AiIntentCategory.COMPLEX_OR_OPEN_CHAT),
            aliases = listOf("send_sms")
        ),

        // Call Engine
        ToolSpec(
            name = "call.last",
            description = "Get details of the most recent visible call.",
            riskLevel = RiskLevel.READ,
            argKeys = emptyList(),
            categories = setOf(AiIntentCategory.DATA_LOOKUP, AiIntentCategory.COMPLEX_OR_OPEN_CHAT),
            aliases = listOf("get_last_call")
        ),
        ToolSpec(
            name = "call.history",
            description = "Get recent call history with a specific contact or alias.",
            riskLevel = RiskLevel.READ,
            argKeys = listOf("target"),
            categories = setOf(AiIntentCategory.DATA_LOOKUP, AiIntentCategory.COMPLEX_OR_OPEN_CHAT),
            aliases = listOf("get_call_history")
        ),
        ToolSpec(
            name = "call.missed",
            description = "List today's visible missed calls.",
            riskLevel = RiskLevel.READ,
            argKeys = emptyList(),
            categories = setOf(AiIntentCategory.DATA_LOOKUP),
            aliases = listOf("get_missed_calls")
        ),
        ToolSpec(
            name = "call.place",
            description = "Place a phone or WhatsApp call to a contact or number.",
            riskLevel = RiskLevel.CONFIRM_MEDIUM,
            argKeys = listOf("target", "channel", "video"),
            categories = setOf(AiIntentCategory.DIRECT_ACTION, AiIntentCategory.COMPLEX_OR_OPEN_CHAT),
            aliases = listOf("place_call")
        ),

        // Finance Engine
        ToolSpec(
            name = "finance.summary",
            description = "Get monthly recorded UPI/bank debits, credits, and app-calculated ledger info.",
            riskLevel = RiskLevel.READ,
            argKeys = emptyList(),
            categories = setOf(AiIntentCategory.DATA_LOOKUP, AiIntentCategory.COMPLEX_OR_OPEN_CHAT),
            aliases = listOf("get_finance_summary")
        ),
        ToolSpec(
            name = "finance.transactions",
            description = "List recent recorded UPI/bank transactions.",
            riskLevel = RiskLevel.READ,
            argKeys = listOf("query"),
            categories = setOf(AiIntentCategory.DATA_LOOKUP)
        ),
        ToolSpec(
            name = "finance.recharge_history",
            description = "Check recent telecom recharges and explicit stored validity.",
            riskLevel = RiskLevel.READ,
            argKeys = emptyList(),
            categories = setOf(AiIntentCategory.DATA_LOOKUP, AiIntentCategory.COMPLEX_OR_OPEN_CHAT)
        ),
        ToolSpec(
            name = "finance.correct_transaction",
            description = "Correct category or amount on a recorded transaction.",
            riskLevel = RiskLevel.CONFIRM_MEDIUM,
            argKeys = listOf("txId", "category", "amount"),
            categories = setOf(AiIntentCategory.DIRECT_ACTION)
        ),

        // Privacy Engine
        ToolSpec(
            name = "privacy.status",
            description = "Check Ghost Mode, Spam protection, Blocked count, and Hidden Contacts lock status.",
            riskLevel = RiskLevel.READ,
            argKeys = emptyList(),
            categories = setOf(AiIntentCategory.DATA_LOOKUP)
        ),
        ToolSpec(
            name = "privacy.hidden_access_check",
            description = "Verify whether Hidden Contacts are unlocked for AI access.",
            riskLevel = RiskLevel.READ,
            argKeys = emptyList(),
            categories = setOf(AiIntentCategory.DATA_LOOKUP, AiIntentCategory.DIRECT_ACTION)
        ),
        ToolSpec(
            name = "privacy.toggle_ghost",
            description = "Enable or disable Ghost Mode.",
            riskLevel = RiskLevel.CONFIRM_HIGH,
            argKeys = listOf("enabled"),
            categories = setOf(AiIntentCategory.DIRECT_ACTION),
            aliases = listOf("toggle_ghost_mode")
        ),
        ToolSpec(
            name = "privacy.block_number",
            description = "Block or unblock the last caller or specified number.",
            riskLevel = RiskLevel.CONFIRM_MEDIUM,
            argKeys = listOf("action", "target"),
            categories = setOf(AiIntentCategory.DIRECT_ACTION),
            aliases = listOf("block_number")
        ),
        ToolSpec(
            name = "toggle_setting",
            description = "Toggle Silence Unknown Callers or Global Spam Auto-Block.",
            riskLevel = RiskLevel.CONFIRM_MEDIUM,
            argKeys = listOf("setting", "enabled"),
            categories = setOf(AiIntentCategory.DIRECT_ACTION)
        ),

        // Schedule / Audio / Memory / Navigation
        ToolSpec(
            name = "schedule.create",
            description = "Schedule a persistent natural-language reminder, recurring check, call reminder, or confirmed SMS reminder.",
            riskLevel = RiskLevel.CONFIRM_MEDIUM,
            argKeys = listOf("rawQuery", "overrideTriggerMs", "overrideHour", "overrideMinute", "target"),
            categories = setOf(AiIntentCategory.DIRECT_ACTION, AiIntentCategory.COMPLEX_OR_OPEN_CHAT)
        ),
        ToolSpec(
            name = "schedule.update",
            description = "Update or reschedule an active reminder or task.",
            riskLevel = RiskLevel.CONFIRM_MEDIUM,
            argKeys = listOf("taskId", "query", "rawQuery"),
            categories = setOf(AiIntentCategory.DIRECT_ACTION)
        ),
        ToolSpec(
            name = "schedule.cancel",
            description = "Cancel an active scheduled reminder or task (supports Undo).",
            riskLevel = RiskLevel.CONFIRM_MEDIUM,
            argKeys = listOf("taskId", "query"),
            categories = setOf(AiIntentCategory.DIRECT_ACTION)
        ),
        ToolSpec(
            name = "schedule.complete",
            description = "Mark a scheduled reminder as completed.",
            riskLevel = RiskLevel.READ,
            argKeys = listOf("taskId", "query"),
            categories = setOf(AiIntentCategory.DIRECT_ACTION, AiIntentCategory.DATA_LOOKUP)
        ),
        ToolSpec(
            name = "schedule.fake_call",
            description = "Schedule a fake call timer.",
            riskLevel = RiskLevel.READ,
            argKeys = listOf("caller", "delayMs"),
            categories = setOf(AiIntentCategory.DIRECT_ACTION),
            aliases = listOf("schedule_fake_call")
        ),
        ToolSpec(
            name = "schedule.sms",
            description = "Schedule a future SMS message.",
            riskLevel = RiskLevel.CONFIRM_HIGH,
            argKeys = listOf("target", "message", "delayMs"),
            categories = setOf(AiIntentCategory.DIRECT_ACTION)
        ),
        ToolSpec(
            name = "schedule.list",
            description = "List upcoming scheduled SMS messages and fake calls.",
            riskLevel = RiskLevel.READ,
            argKeys = emptyList(),
            categories = setOf(AiIntentCategory.DATA_LOOKUP)
        ),
        ToolSpec(
            name = "memory.query",
            description = "Look up birthday countdowns or saved personal memories.",
            riskLevel = RiskLevel.READ,
            argKeys = listOf("subject"),
            categories = setOf(AiIntentCategory.BIRTHDAY, AiIntentCategory.DATA_LOOKUP),
            aliases = listOf("get_birthday_countdown")
        ),
        ToolSpec(
            name = "memory.recall",
            description = "Recall saved project decisions, user requirements, active model info, or past chat summaries.",
            riskLevel = RiskLevel.READ,
            argKeys = listOf("query"),
            categories = setOf(AiIntentCategory.DATA_LOOKUP, AiIntentCategory.COMPLEX_OR_OPEN_CHAT)
        ),
        ToolSpec(
            name = "memory.save",
            description = "Save a birthday, relationship, fact, or preference to memory.",
            riskLevel = RiskLevel.READ,
            argKeys = listOf("category", "subject", "value"),
            categories = setOf(AiIntentCategory.MEMORY_TEACH),
            aliases = listOf("save_memory")
        ),
        ToolSpec(
            name = "save_note",
            description = "Save a note inside The Dialer.",
            riskLevel = RiskLevel.READ,
            argKeys = listOf("body"),
            categories = setOf(AiIntentCategory.DIRECT_ACTION)
        ),
        ToolSpec(
            name = "create_reminder",
            description = "Prepare a calendar reminder action.",
            riskLevel = RiskLevel.READ,
            argKeys = listOf("title"),
            categories = setOf(AiIntentCategory.DIRECT_ACTION, AiIntentCategory.DATA_LOOKUP)
        ),
        ToolSpec(
            name = "action.status",
            description = "Check whether a recent/pending SMS, call, or agent action was sent, pending confirmation, or cancelled.",
            riskLevel = RiskLevel.READ,
            argKeys = listOf("target"),
            categories = setOf(AiIntentCategory.ACTION_STATUS_QUERY, AiIntentCategory.DATA_LOOKUP)
        ),
        ToolSpec(
            name = "open_screen",
            description = "Navigate to an in-app screen.",
            riskLevel = RiskLevel.READ,
            argKeys = listOf("route"),
            categories = setOf(AiIntentCategory.DIRECT_ACTION)
        )
    )

    private val lookupMap: Map<String, ToolSpec> = buildMap {
        allTools.forEach { spec ->
            put(spec.name.lowercase(Locale.ROOT), spec)
            spec.aliases.forEach { alias -> put(alias.lowercase(Locale.ROOT), spec) }
        }
    }

    fun find(name: String): ToolSpec? = lookupMap[name.trim().lowercase(Locale.ROOT)]

    fun toolsForIntent(category: AiIntentCategory, query: String): List<ToolSpec> {
        val q = query.lowercase(Locale.ROOT)
        val matched = allTools.filter { spec ->
            when {
                q.contains("recharge") || q.contains("validity") || q.contains("expire") ->
                    spec.name in setOf("finance.recharge_history", "finance.summary")
                q.contains("duplicate") || q.contains("merge") ->
                    spec.name in setOf("contact.find_duplicates", "contact.merge_preview")
                q.contains("otp") ->
                    spec.name in setOf("sms.find_otp", "sms.search")
                q.contains("ghost") || q.contains("privacy") || q.contains("hidden") || q.contains("block") ->
                    spec.name in setOf("privacy.status", "privacy.toggle_ghost", "privacy.block_number", "privacy.hidden_access_check")
                q.contains("upi") || q.contains("spend") || q.contains("balance") || q.contains("transaction") ->
                    spec.name in setOf("finance.summary", "finance.transactions")
                q.contains("call") && (q.contains("sms") || q.contains("message")) ->
                    spec.name in setOf("contact.search", "call.history", "sms.send")
                q.contains("remind") || q.contains("schedule") || q.contains("yaad") ||
                    q.contains("alarm") || q.contains("baje") || q.contains("subah") || q.contains("parso") ->
                    spec.name in setOf("schedule.create", "schedule.list", "schedule.cancel", "schedule.complete")
                q.contains("call") ->
                    spec.name in setOf("call.last", "call.history", "call.missed", "call.place")
                q.contains("sms") || q.contains("message") ->
                    spec.name in setOf("sms.conversation", "sms.search", "sms.send", "contact.search")
                else -> category in spec.categories
            }
        }
        return matched.distinctBy { it.name }.take(4)
    }

    fun buildCompactToolsJson(tools: List<ToolSpec>): String {
        val arr = JSONArray()
        tools.forEach { t ->
            arr.put(JSONObject().apply {
                put("name", t.name)
                put("desc", t.description)
                put("args", JSONArray(t.argKeys))
            })
        }
        return arr.toString()
    }
}
