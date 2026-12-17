package com.modiprincekr.thedialer.ai.core

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

data class ToolSpec(
    val name: String,
    val description: String,
    val riskLevel: RiskLevel,
    val argKeys: List<String>,
    val categories: Set<AiIntentCategory>
)

/**
 * Authoritative registry of deterministic Oie Ai tools with explicit risk gates and
 * dynamic per-intent subset filtering (`toolsForIntent`) so on-device LLM prompts stay compact.
 */
object ToolRegistry {

    val allTools: List<ToolSpec> = listOf(
        ToolSpec(
            name = "get_last_call",
            description = "Get details of the most recent call log entry.",
            riskLevel = RiskLevel.READ,
            argKeys = emptyList(),
            categories = setOf(AiIntentCategory.DATA_LOOKUP, AiIntentCategory.COMPLEX_OR_OPEN_CHAT)
        ),
        ToolSpec(
            name = "get_call_history",
            description = "Get recent call history optionally filtered by contact name or number.",
            riskLevel = RiskLevel.READ,
            argKeys = listOf("target"),
            categories = setOf(AiIntentCategory.DATA_LOOKUP)
        ),
        ToolSpec(
            name = "get_missed_calls",
            description = "List missed calls received today.",
            riskLevel = RiskLevel.READ,
            argKeys = emptyList(),
            categories = setOf(AiIntentCategory.DATA_LOOKUP)
        ),
        ToolSpec(
            name = "lookup_contact",
            description = "Search saved contacts by name or phone number.",
            riskLevel = RiskLevel.READ,
            argKeys = listOf("query"),
            categories = setOf(AiIntentCategory.DATA_LOOKUP)
        ),
        ToolSpec(
            name = "get_finance_summary",
            description = "Get monthly UPI/bank spend, credits, and latest balance.",
            riskLevel = RiskLevel.READ,
            argKeys = emptyList(),
            categories = setOf(AiIntentCategory.DATA_LOOKUP, AiIntentCategory.COMPLEX_OR_OPEN_CHAT)
        ),
        ToolSpec(
            name = "summarize_unread_sms",
            description = "Summarize unread SMS threads.",
            riskLevel = RiskLevel.READ,
            argKeys = emptyList(),
            categories = setOf(AiIntentCategory.DATA_LOOKUP, AiIntentCategory.COMPLEX_OR_OPEN_CHAT)
        ),
        ToolSpec(
            name = "get_birthday_countdown",
            description = "Get birthday countdown from memory or contacts events.",
            riskLevel = RiskLevel.READ,
            argKeys = listOf("subject"),
            categories = setOf(AiIntentCategory.BIRTHDAY, AiIntentCategory.DATA_LOOKUP)
        ),
        ToolSpec(
            name = "save_memory",
            description = "Save a personal fact, birthday, or preference.",
            riskLevel = RiskLevel.READ,
            argKeys = listOf("category", "subject", "value"),
            categories = setOf(AiIntentCategory.MEMORY_TEACH)
        ),
        ToolSpec(
            name = "place_call",
            description = "Call a contact or phone number (phone or WhatsApp).",
            riskLevel = RiskLevel.CONFIRM_MEDIUM,
            argKeys = listOf("target", "channel", "video"),
            categories = setOf(AiIntentCategory.DIRECT_ACTION, AiIntentCategory.COMPLEX_OR_OPEN_CHAT)
        ),
        ToolSpec(
            name = "send_sms",
            description = "Send an SMS message or open an SMS thread with a contact.",
            riskLevel = RiskLevel.CONFIRM_HIGH,
            argKeys = listOf("target", "message"),
            categories = setOf(AiIntentCategory.DIRECT_ACTION, AiIntentCategory.COMPLEX_OR_OPEN_CHAT)
        ),
        ToolSpec(
            name = "block_number",
            description = "Block or unblock the last caller number.",
            riskLevel = RiskLevel.CONFIRM_MEDIUM,
            argKeys = listOf("action", "target"),
            categories = setOf(AiIntentCategory.DIRECT_ACTION)
        ),
        ToolSpec(
            name = "toggle_ghost_mode",
            description = "Turn Ghost Mode ON or OFF.",
            riskLevel = RiskLevel.CONFIRM_HIGH,
            argKeys = listOf("enabled"),
            categories = setOf(AiIntentCategory.DIRECT_ACTION)
        ),
        ToolSpec(
            name = "toggle_setting",
            description = "Toggle silence unknown callers or spam auto-block.",
            riskLevel = RiskLevel.CONFIRM_MEDIUM,
            argKeys = listOf("setting", "enabled"),
            categories = setOf(AiIntentCategory.DIRECT_ACTION)
        ),
        ToolSpec(
            name = "schedule_fake_call",
            description = "Schedule an incoming fake call timer.",
            riskLevel = RiskLevel.READ,
            argKeys = listOf("caller", "delayMs"),
            categories = setOf(AiIntentCategory.DIRECT_ACTION)
        ),
        ToolSpec(
            name = "save_note",
            description = "Save a local note inside The Dialer.",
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
            name = "open_screen",
            description = "Navigate to an in-app screen.",
            riskLevel = RiskLevel.READ,
            argKeys = listOf("route"),
            categories = setOf(AiIntentCategory.DIRECT_ACTION)
        )
    )

    private val byName: Map<String, ToolSpec> = allTools.associateBy { it.name }

    fun find(name: String): ToolSpec? = byName[name.trim().lowercase(Locale.ROOT)]

    fun toolsForIntent(category: AiIntentCategory, query: String): List<ToolSpec> {
        val q = query.lowercase(Locale.ROOT)
        val filtered = allTools.filter { spec ->
            category in spec.categories || when {
                q.contains("call") && spec.name in setOf("get_last_call", "place_call", "get_missed_calls") -> true
                (q.contains("sms") || q.contains("message")) && spec.name in setOf("send_sms", "summarize_unread_sms") -> true
                (q.contains("upi") || q.contains("spend") || q.contains("balance")) && spec.name == "get_finance_summary" -> true
                else -> false
            }
        }
        return filtered.distinctBy { it.name }.take(4)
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
