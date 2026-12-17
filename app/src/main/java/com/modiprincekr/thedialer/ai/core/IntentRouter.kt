package com.modiprincekr.thedialer.ai.core

import com.modiprincekr.thedialer.ai.OieAiActionEngine
import java.util.Locale

data class RoutingDecision(
    val category: AiIntentCategory,
    val domains: Set<DataDomain>,
    val fastToolName: String? = null,
    val isCompoundQuery: Boolean = false
)

/**
 * Deterministic intent classifier & domain selector:
 * - Prevents greedy contact hijacks on greetings/questions.
 * - Detects compound multi-step requests cleanly for [TaskPlanner].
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

        // Action status follow-up questions ("sms kiya?", "bheja?", "bhai ko sms kiya?", "did you send it?", "status?")
        if (isActionStatusFollowUp(query, q)) {
            return RoutingDecision(
                category = AiIntentCategory.ACTION_STATUS_QUERY,
                domains = setOf(DataDomain.MEMORY),
                fastToolName = "action.status"
            )
        }

        val unquotedQ = stripQuotedSegments(q)

        // Compound / multi-step check ("A and B", "A aur B", "A or B", "A or mujhe...")
        if (looksLikeCompoundMultiStep(unquotedQ)) {
            return RoutingDecision(
                category = AiIntentCategory.COMPLEX_OR_OPEN_CHAT,
                domains = setOf(DataDomain.CALLS, DataDomain.CONTACTS, DataDomain.SMS, DataDomain.FINANCE),
                isCompoundQuery = true
            )
        }

        val isQuestion = unquotedQ.trimEnd().endsWith("?") ||
            unquotedQ.startsWith("when ") || unquotedQ.startsWith("how ") || unquotedQ.startsWith("what ") || unquotedQ.startsWith("who ") ||
            unquotedQ.contains("kab hai") || unquotedQ.contains("time is left") || unquotedQ.contains("how many days") || unquotedQ.contains("कब है")

        // Birthday lookup vs teaching
        if (unquotedQ.contains("birthday") || unquotedQ.contains("bday") || unquotedQ.contains("janamdin") || unquotedQ.contains("जन्मदिन")) {
            return if (isQuestion || unquotedQ.contains("upcoming") || unquotedQ.contains("left") || unquotedQ.contains("when")) {
                RoutingDecision(
                    category = AiIntentCategory.BIRTHDAY,
                    domains = setOf(DataDomain.MEMORY, DataDomain.CONTACTS),
                    fastToolName = "memory.query"
                )
            } else {
                RoutingDecision(
                    category = AiIntentCategory.MEMORY_TEACH,
                    domains = setOf(DataDomain.MEMORY),
                    fastToolName = "memory.save"
                )
            }
        }

        if (!isQuestion && looksLikeMemoryTeach(unquotedQ)) {
            return RoutingDecision(
                category = AiIntentCategory.MEMORY_TEACH,
                domains = setOf(DataDomain.MEMORY),
                fastToolName = "memory.save"
            )
        }

        detectDirectActionTool(unquotedQ)?.let { (tool, domains) ->
            return RoutingDecision(
                category = AiIntentCategory.DIRECT_ACTION,
                domains = domains,
                fastToolName = tool
            )
        }

        detectLookupTool(query, unquotedQ)?.let { (tool, domains) ->
            return RoutingDecision(
                category = AiIntentCategory.DATA_LOOKUP,
                domains = domains,
                fastToolName = tool
            )
        }

        val inferredDomains = linkedSetOf(DataDomain.MEMORY)
        if (q.contains("call") || q.contains("missed")) inferredDomains += DataDomain.CALLS
        if (q.contains("sms") || q.contains("message") || q.contains("unread")) inferredDomains += DataDomain.SMS
        if (q.contains("upi") || q.contains("spend") || q.contains("balance") || q.contains("recharge")) inferredDomains += DataDomain.FINANCE
        if (OieAiActionEngine.isExplicitContactSearchQuery(query)) inferredDomains += DataDomain.CONTACTS

        return RoutingDecision(
            category = AiIntentCategory.COMPLEX_OR_OPEN_CHAT,
            domains = inferredDomains
        )
    }

    private fun stripQuotedSegments(input: String): String =
        input.replace(Regex("""["'“”][^"'“”]{1,240}["'“”]"""), " ").replace(Regex("\\s+"), " ").trim()

    private fun isActionStatusFollowUp(raw: String, q: String): Boolean {
        val unquoted = stripQuotedSegments(q)
        val hasActiveSendVerb = Regex("""\b(?:kro|karo|bhejo|krdo|kardo|send\s+to|please\s+send)\b""").containsMatchIn(unquoted)
        if (hasActiveSendVerb) return false
        if (unquoted.contains("last sms") || unquoted.contains("last msg") || unquoted.contains("last message") ||
            unquoted.contains("kab aaya") || unquoted.contains("kbb aaya")
        ) {
            return false
        }
        return Regex(
            """\b(?:sms\s+(?:kiya|kia|bheja|sent|hua|huaa)|msg\s+(?:kiya|kia|bheja|sent)|message\s+(?:kiya|kia|bheja|sent)|(?:did\s+you\s+send|was\s+it\s+sent|is\s+it\s+sent)|(?:^|\s)bheja\??|(?:^|\s)status\??)\b"""
        ).containsMatchIn(unquoted) ||
            (raw.trim().endsWith("?") && (unquoted.contains("kiya") || unquoted.contains("kia") || unquoted.contains("bheja")) &&
                (unquoted.contains("sms") || unquoted.contains("msg") || unquoted.contains("message") || unquoted.contains("call")))
    }

    private fun looksLikeCompoundMultiStep(q: String): Boolean {
        val hasJoiner = q.contains(" and ") || q.contains(" aur ") || q.contains(" और ") ||
            q.contains(" or ") || q.contains(" also ")
        if (!hasJoiner) return false

        val hasSmsSendVerb = Regex(
            """\b(?:sms\s*(?:kro|karo|bhejo|krdo|kardo)|msg\s*(?:kro|karo|bhejo|krdo|kardo)|message\s*(?:kro|karo|bhejo|krdo|kardo)|text\s*(?:kro|karo)|send\s+(?:an?\s+)?(?:sms|msg|message))\b"""
        ).containsMatchIn(q)
        val hasLookupCue = q.contains("last") || q.contains("baat") || q.contains("talked") ||
            q.contains("call") || q.contains("kab") || q.contains("kbb") || q.contains("aaya") ||
            q.contains("history") || q.contains("balao") || q.contains("batao") || q.contains("btao") || q.contains("btado")
        if (hasSmsSendVerb && hasLookupCue) return true

        val hasMissed = q.contains("missed")
        val hasUpiOrFinance = q.contains("upi") || q.contains("spend") || q.contains("kharch") || q.contains("balance")
        if (hasMissed && hasUpiOrFinance) return true

        return false
    }

    private fun looksLikeMemoryTeach(q: String): Boolean {
        return q.startsWith("remember ") || q.startsWith("please remember") ||
            q.startsWith("don't forget") || q.startsWith("yaad rakhna") ||
            q.startsWith("call me ") || q.startsWith("my name is ") || q.startsWith("mera naam ") ||
            q.startsWith("we decided ") || q.startsWith("architecture decision:") ||
            q.startsWith("my active model is ") || q.startsWith("i am using model ") ||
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
            val isDataQuery = q.contains("missed") || q.contains("unread") || q.contains("summarize") ||
                q.contains("duplicate") || q.contains("recharge") || q.contains("transaction") ||
                q.contains("my reminder") || q.contains("upcoming") || q.contains("reminders dikhao")
            if (!isDataQuery && screenKeywords.any { q.contains(it) }) {
                return "open_screen" to emptySet()
            }
        }

        if ((q.contains("block") || q.contains("ब्लॉक") || q.contains("unblock") || q.contains("अनब्लॉक")) &&
            (q.contains("last caller") || q.contains("last call") || q.contains("recent") ||
                q.contains("aakhri") || q.contains("pichla") || q.contains("आखिरी"))
        ) {
            return "privacy.block_number" to setOf(DataDomain.CALLS)
        }

        val hasOnOff = q.contains("turn on") || q.contains("enable") || q.contains("activate") ||
            q.contains("start") || q.contains("on karo") || q.contains("chalu") || q.contains("चालू") ||
            q.contains("turn off") || q.contains("disable") || q.contains("deactivate") ||
            q.contains("stop") || q.contains("off karo") || q.contains("band karo") || q.contains("बंद")

        if ((q.contains("ghost mode") || q.contains("ghost")) && hasOnOff) {
            return "privacy.toggle_ghost" to emptySet()
        }
        if ((q.contains("silence unknown") || (q.contains("unknown") && (q.contains("silence") || q.contains("mute")))) && hasOnOff) {
            return "toggle_setting" to emptySet()
        }
        if ((q.contains("spam") || q.contains("auto-block") || q.contains("auto block")) && hasOnOff) {
            return "toggle_setting" to emptySet()
        }

        if (q.contains("create contact") || q.contains("add contact") || q.contains("save contact") || q.contains("new contact")) {
            return "contact.create" to setOf(DataDomain.CONTACTS)
        }
        if (q.contains("delete contact") || q.contains("remove contact")) {
            return "contact.delete" to setOf(DataDomain.CONTACTS)
        }

        if (q.contains("fake call") || q.contains("नकली कॉल")) {
            return "schedule.fake_call" to emptySet()
        }
        if ((q.contains("cancel") || q.contains("delete") || q.contains("remove") || q.contains("hatao")) &&
            (q.contains("reminder") || q.contains("task") || q.contains("schedule"))
        ) {
            return "schedule.cancel" to emptySet()
        }
        if ((q.contains("reschedule") || q.contains("move") || q.contains("change time") || q.contains("postpone")) &&
            (q.contains("reminder") || q.contains("task") || q.contains("schedule"))
        ) {
            return "schedule.update" to emptySet()
        }
        if ((q.contains("mark") || q.contains("complete") || q.contains("finish")) &&
            q.contains("reminder") && q.contains("done")
        ) {
            return "schedule.complete" to emptySet()
        }
        val isScheduledSmsCommand = Regex(
            """\b(?:sms\s+bhej\s+dena|msg\s+bhej\s+dena|message\s+bhej\s+dena|send\s+(?:an?\s+)?(?:sms|msg|message)\s+.+?(?:tomorrow|kal|parso|at\s+\d|subah|shaam|raat))\b"""
        ).containsMatchIn(q)
        val isNaturalScheduleCreate = isScheduledSmsCommand ||
            q.contains("remind") || q.contains("yaad") || q.contains("याद") ||
            Regex("""\b(?:set\s+(?:a\s+)?reminder|schedule\s+(?:a\s+)?(?:task|reminder|call|check))\b""").containsMatchIn(q) ||
            (Regex("""\b(?:kal|kl|parso|har\s+sunday|har\s+monday|every\s+sunday|every\s+day|baje|bje)\b""").containsMatchIn(q) &&
                (q.contains("call karne") || q.contains("check karne") || q.contains("uthne") || q.contains("reminder")))
        if (isNaturalScheduleCreate &&
            !q.contains("show my reminder") && !q.contains("upcoming reminder") && !q.contains("reminders dikhao")
        ) {
            return "schedule.create" to setOf(DataDomain.CONTACTS)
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
            return "call.place" to setOf(DataDomain.CONTACTS, DataDomain.CALLS)
        }

        val isSmsQuestionOrRead = q.contains("unread") || q.contains("summarize") || q.contains("upi") ||
            q.contains("bank") || q.contains("last sms") || q.contains("last msg") || q.contains("last message") ||
            q.contains("kab aaya") || q.contains("kbb aaya") ||
            Regex("""\b(?:kiya|kia|bheja)\b""").containsMatchIn(q)
        val hasSmsSendCommand = Regex(
            """\b(?:send\s+(?:an?\s+)?(?:sms|msg|message|text)|(?:sms|msg|message|text)\s+(?:kro|karo|bhejo|krdo|kardo|to\s+)|(?:ko\s+(?:sms|msg|message)))\b"""
        ).containsMatchIn(q) || q.contains("मैसेज भेजो")
        if (!isSmsQuestionOrRead && hasSmsSendCommand) {
            return "sms.send" to setOf(DataDomain.CONTACTS, DataDomain.CALLS)
        }

        if (!(q.contains("unread") || q.contains("summarize") || q.contains("upi") || q.contains("bank")) &&
            false
        ) {
            return null
        }

        return null
    }

    private fun detectLookupTool(query: String, q: String): Pair<String, Set<DataDomain>>? {
        if (q.contains("hidden contact")) {
            return "privacy.hidden_access_check" to emptySet()
        }
        if (q.contains("ghost status") || q.contains("privacy status") || q.contains("is ghost mode")) {
            return "privacy.status" to emptySet()
        }
        if (q.contains("duplicate") && q.contains("contact")) {
            return "contact.find_duplicates" to setOf(DataDomain.CONTACTS)
        }
        if (q.contains("merge") && q.contains("contact")) {
            return "contact.merge_preview" to setOf(DataDomain.CONTACTS)
        }
        if (q.contains("recharge") || q.contains("validity") || q.contains("plan expire")) {
            return "finance.recharge_history" to setOf(DataDomain.FINANCE)
        }
        if (q.contains("otp") && (q.contains("find") || q.contains("last") || q.contains("latest") || q.contains("show") || q.contains("batao"))) {
            return "sms.find_otp" to setOf(DataDomain.SMS)
        }
        if ((q.contains("last call") || q.contains("who called") || q.contains("recent call") ||
                q.contains("aakhri call") || q.contains("kiska") || q.contains("आखिरी कॉल") || q.contains("किसका")) &&
            !q.contains("missed") && !q.contains("मिस्ड") && !q.contains("history")
        ) {
            return "call.last" to setOf(DataDomain.CALLS)
        }
        if (q.contains("call history") || q.contains("calls with") || q.contains("calls from") ||
            q.contains("call log") || q.contains("ke saath calls") || q.contains("last time i talked") ||
            q.contains("kab baat")
        ) {
            return "call.history" to setOf(DataDomain.CALLS, DataDomain.CONTACTS)
        }
        if (q.contains("missed") || q.contains("chhoot") || q.contains("not picked") || q.contains("मिस्ड")) {
            return "call.missed" to setOf(DataDomain.CALLS)
        }
        if (q.contains("transaction") && (q.contains("list") || q.contains("show") || q.contains("recent") || q.contains("dikhao"))) {
            return "finance.transactions" to setOf(DataDomain.FINANCE)
        }
        if (q.contains("upi") || q.contains("spend") || q.contains("expense") || q.contains("kharch") ||
            q.contains("balance") || q.contains("paisa") || q.contains("money") || q.contains("passbook") ||
            q.contains("finance") || q.contains("खर्च") || q.contains("बैलेंस")
        ) {
            return "finance.summary" to setOf(DataDomain.FINANCE)
        }
        if (q.contains("last sms") || q.contains("last msg") || q.contains("last message") ||
            q.contains("sms kab") || q.contains("sms kbb") || q.contains("msg kab") || q.contains("msg kbb") ||
            q.contains("unread") || q.contains("summarize") || q.contains("अनपढ़े") || q.contains("समराइज़") ||
            ((q.contains("message") || q.contains("sms") || q.contains("मैसेज")) &&
                (q.contains("show") || q.contains("summary") || q.contains("dikhao") || q.contains("read") ||
                    q.contains("batao") || q.contains("balao") || q.contains("btao") || q.contains("btado")))
        ) {
            return "sms.conversation" to setOf(DataDomain.SMS, DataDomain.CONTACTS)
        }
        if (q.contains("scheduled") || q.contains("fake calls list") ||
            q.contains("my reminder") || q.contains("upcoming reminder") ||
            q.contains("reminders dikhao") || q.contains("what reminders")
        ) {
            return "schedule.list" to emptySet()
        }
        val isMemoryRecall = q.contains("what did we decide") || q.contains("kya decide kiya") ||
            q.contains("which model") || q.contains("kaunsa model") ||
            q.contains("kya requirement") || q.contains("what requirement") ||
            q.contains("what do you remember") || q.contains("do you remember") ||
            q.contains("pichhli baar") || q.contains("pichli baar") ||
            q.startsWith("recall ") || (q.contains("last time") && (q.contains("decide") || q.contains("discuss") || q.contains("told")))
        if (isMemoryRecall) {
            return "memory.recall" to setOf(DataDomain.MEMORY)
        }
        if (OieAiActionEngine.isExplicitContactSearchQuery(query)) {
            return "contact.search" to setOf(DataDomain.CONTACTS)
        }
        return null
    }
}
