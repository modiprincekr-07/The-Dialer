package com.modiprincekr.thedialer.ai.core

import com.modiprincekr.thedialer.ai.OieAiActionEngine
import java.util.Locale

data class RoutingDecision(
    val category: AiIntentCategory,
    val domains: Set<DataDomain>,
    val fastToolName: String? = null
)

/**
 * Deterministic intent classifier & domain selector:
 * - Prevents greedy substring contact search hijacks on greetings or open questions.
 * - Ensures [OieAiActionEngine] reads ONLY the ContentProvider domains required by the query
 *   (no unconditional 800-row SMS scans or full contact dumps on unrelated chat turns).
 */
object IntentRouter {

    fun route(rawQuery: String): RoutingDecision {
        val query = rawQuery.trim()
        val q = query.lowercase(Locale.ROOT)

        if (OieAiActionEngine.isGreetingOrSmallTalk(query)) {
            return RoutingDecision(
                category = AiIntentCategory.GREETING,
                domains = setOf(DataDomain.MEMORY)
            )
        }

        val isQuestion = query.endsWith("?") ||
            q.startsWith("when ") || q.startsWith("how ") || q.startsWith("what ") || q.startsWith("who ") ||
            q.contains("kab hai") || q.contains("time is left") || q.contains("how many days") || q.contains("कब है")

        // Birthday lookup vs Birthday/Fact teaching
        if (q.contains("birthday") || q.contains("bday") || q.contains("janamdin") || q.contains("जन्मदिन")) {
            return if (isQuestion || q.contains("upcoming") || q.contains("left") || q.contains("when")) {
                RoutingDecision(
                    category = AiIntentCategory.BIRTHDAY,
                    domains = setOf(DataDomain.MEMORY, DataDomain.CONTACTS),
                    fastToolName = "get_birthday_countdown"
                )
            } else {
                RoutingDecision(
                    category = AiIntentCategory.MEMORY_TEACH,
                    domains = setOf(DataDomain.MEMORY),
                    fastToolName = "save_memory"
                )
            }
        }

        if (!isQuestion && looksLikeMemoryTeach(q)) {
            return RoutingDecision(
                category = AiIntentCategory.MEMORY_TEACH,
                domains = setOf(DataDomain.MEMORY),
                fastToolName = "save_memory"
            )
        }

        // Direct in-app commands (Action Executor)
        detectDirectActionTool(q)?.let { (tool, domains) ->
            return RoutingDecision(
                category = AiIntentCategory.DIRECT_ACTION,
                domains = domains,
                fastToolName = tool
            )
        }

        // Structured device data lookups
        detectLookupTool(query, q)?.let { (tool, domains) ->
            return RoutingDecision(
                category = AiIntentCategory.DATA_LOOKUP,
                domains = domains,
                fastToolName = tool
            )
        }

        // General open-ended conversation or complex multi-step request
        val inferredDomains = linkedSetOf(DataDomain.MEMORY)
        if (q.contains("call") || q.contains("missed")) inferredDomains += DataDomain.CALLS
        if (q.contains("sms") || q.contains("message") || q.contains("unread")) inferredDomains += DataDomain.SMS
        if (q.contains("upi") || q.contains("spend") || q.contains("balance") || q.contains("bank")) inferredDomains += DataDomain.FINANCE
        if (OieAiActionEngine.isExplicitContactSearchQuery(query)) inferredDomains += DataDomain.CONTACTS

        return RoutingDecision(
            category = AiIntentCategory.COMPLEX_OR_OPEN_CHAT,
            domains = inferredDomains
        )
    }

    private fun looksLikeMemoryTeach(q: String): Boolean {
        return q.startsWith("remember ") || q.startsWith("please remember") ||
            q.startsWith("don't forget") || q.startsWith("yaad rakhna") ||
            q.startsWith("call me ") || q.startsWith("my name is ") || q.startsWith("mera naam ") ||
            q.contains(" means ") || q.contains(" refers to ") || q.contains(" matlab ") ||
            q.contains("reply in short") || q.contains("short sentences") || q.contains("always reply in ")
    }

    private fun detectDirectActionTool(q: String): Pair<String, Set<DataDomain>>? {
        if (q.contains("open ") || q.contains("go to ") || q.contains("show ") ||
            q.contains("kholo") || q.contains("dikhao") || q.contains("खोलो") || q.contains("दिखाओ")
        ) {
            val screenKeywords = listOf(
                "passbook", "finance", "offline ai", "ai model", "models", "favourite", "favorite",
                "fav", "blocked", "blocklist", "ghost", "spam", "note", "fake call", "recent",
                "call log", "history", "contact", "sms", "message", "inbox", "setting"
            )
            // Keep "show missed calls" / "dikhao missed calls" as DATA_LOOKUP rather than navigation unless screen is named
            val isMissedCallQuery = q.contains("missed")
            val isUnreadSummaryQuery = q.contains("unread") || q.contains("summarize")
            if (!isMissedCallQuery && !isUnreadSummaryQuery && screenKeywords.any { q.contains(it) }) {
                return "open_screen" to emptySet()
            }
        }

        if ((q.contains("block") || q.contains("ब्लॉक") || q.contains("unblock") || q.contains("अनब्लॉक")) &&
            (q.contains("last caller") || q.contains("last call") || q.contains("recent") ||
                q.contains("aakhri") || q.contains("pichla") || q.contains("आखिरी"))
        ) {
            return "block_number" to setOf(DataDomain.CALLS)
        }

        val hasOnOff = q.contains("turn on") || q.contains("enable") || q.contains("activate") ||
            q.contains("start") || q.contains("on karo") || q.contains("chalu") || q.contains("चालू") ||
            q.contains("turn off") || q.contains("disable") || q.contains("deactivate") ||
            q.contains("stop") || q.contains("off karo") || q.contains("band karo") || q.contains("बंद")

        if ((q.contains("ghost mode") || q.contains("ghost")) && hasOnOff) {
            return "toggle_ghost_mode" to emptySet()
        }
        if ((q.contains("silence unknown") || (q.contains("unknown") && (q.contains("silence") || q.contains("mute")))) && hasOnOff) {
            return "toggle_setting" to emptySet()
        }
        if ((q.contains("spam") || q.contains("auto-block") || q.contains("auto block")) && hasOnOff) {
            return "toggle_setting" to emptySet()
        }

        if (q.contains("fake call") || q.contains("नकली कॉल")) {
            return "schedule_fake_call" to emptySet()
        }
        if (q.startsWith("save note") || q.startsWith("create note") || q.startsWith("add note") ||
            q.startsWith("take a note") || q.contains("note save") || q.contains("note likh") ||
            q.startsWith("note:")
        ) {
            return "save_note" to emptySet()
        }

        if (!(q.contains("last call") || q.contains("missed") || q.contains("history") ||
                q.contains("kiska") || q.contains("fake call") || q.contains("who called")) &&
            (q.startsWith("call ") || q.startsWith("dial ") ||
                q.contains("whatsapp call") || q.contains("whatsapp video call") ||
                q.contains("call lagao") || q.contains("call karo") ||
                q.contains("फोन लगाओ") || q.contains("कॉल करो"))
        ) {
            return "place_call" to setOf(DataDomain.CONTACTS, DataDomain.CALLS)
        }

        if (!(q.contains("unread") || q.contains("summarize") || q.contains("upi") || q.contains("bank")) &&
            (q.startsWith("send sms") || q.startsWith("send message") || q.startsWith("sms ") ||
                q.startsWith("text ") || q.startsWith("message ") ||
                q.contains("message bhejo") || q.contains("sms bhejo") || q.contains("मैसेज भेजो"))
        ) {
            return "send_sms" to setOf(DataDomain.CONTACTS, DataDomain.CALLS)
        }

        if (q.contains("remind") || q.contains("yaad") || q.contains("याद")) {
            return "create_reminder" to emptySet()
        }

        return null
    }

    private fun detectLookupTool(query: String, q: String): Pair<String, Set<DataDomain>>? {
        if ((q.contains("last call") || q.contains("who called") || q.contains("recent call") ||
                q.contains("aakhri call") || q.contains("kiska") || q.contains("आखिरी कॉल") || q.contains("किसका")) &&
            !q.contains("missed") && !q.contains("मिस्ड") && !q.contains("history")
        ) {
            return "get_last_call" to setOf(DataDomain.CALLS)
        }
        if (q.contains("call history") || q.contains("calls with") || q.contains("calls from") ||
            q.contains("call log") || q.contains("ke saath calls")
        ) {
            return "get_call_history" to setOf(DataDomain.CALLS)
        }
        if (q.contains("missed") || q.contains("chhoot") || q.contains("not picked") || q.contains("मिस्ड")) {
            return "get_missed_calls" to setOf(DataDomain.CALLS)
        }
        if (q.contains("upi") || q.contains("spend") || q.contains("expense") || q.contains("kharch") ||
            q.contains("balance") || q.contains("paisa") || q.contains("money") || q.contains("passbook") ||
            q.contains("finance") || q.contains("खर्च") || q.contains("बैलेंस")
        ) {
            return "get_finance_summary" to setOf(DataDomain.FINANCE)
        }
        if (q.contains("unread") || q.contains("summarize") || q.contains("अनपढ़े") || q.contains("समराइज़") ||
            ((q.contains("message") || q.contains("sms") || q.contains("मैसेज")) &&
                (q.contains("show") || q.contains("summary") || q.contains("dikhao") || q.contains("read")))
        ) {
            return "summarize_unread_sms" to setOf(DataDomain.SMS)
        }
        if (OieAiActionEngine.isExplicitContactSearchQuery(query)) {
            return "lookup_contact" to setOf(DataDomain.CONTACTS)
        }
        return null
    }
}
