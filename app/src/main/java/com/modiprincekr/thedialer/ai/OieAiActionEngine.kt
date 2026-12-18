package com.modiprincekr.thedialer.ai

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.CalendarContract
import android.provider.CallLog
import android.provider.Telephony
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import com.modiprincekr.thedialer.ai.core.DataDomain
import com.modiprincekr.thedialer.ai.security.HiddenContactGuard
import com.modiprincekr.thedialer.ai.security.PromptSanitizer
import com.modiprincekr.thedialer.controller.util.FinanceLedgerRepository
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.controller.util.makeCall
import com.modiprincekr.thedialer.modal.data.CallLogEntry
import com.modiprincekr.thedialer.modal.data.Contact
import com.modiprincekr.thedialer.modal.data.SmsConversation
import com.modiprincekr.thedialer.modal.`interface`.ICallLogRepository
import com.modiprincekr.thedialer.modal.`interface`.IContactsRepository
import com.modiprincekr.thedialer.modal.`interface`.ISmsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.context.GlobalContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class OieLanguageChoice(
    val id: String,
    val chipLabel: String,
    val displayLabel: String
) {
    APP_AUTO("auto", "App Lang", "App Language (Auto)"),
    ENGLISH("en", "English", "English"),
    HINDI("hi", "हिन्दी", "हिन्दी (Hindi)"),
    HINGLISH("hinglish", "Hinglish", "Hinglish");

    companion object {
        fun fromId(id: String?): OieLanguageChoice =
            entries.firstOrNull { it.id == id } ?: APP_AUTO
    }
}

enum class OieActionType {
    CALL_CONTACT,
    OPEN_SMS_THREAD,
    OPEN_FINANCE,
    SET_REMINDER,
    NAVIGATE_SCREEN,
    UNDO_AGENT_ACTION,
    OPEN_NOTES,
    OPEN_FAKE_CALL
}

data class OieSuggestedAction(
    val label: String,
    val type: OieActionType,
    val targetNumber: String? = null,
    val threadId: Long? = null,
    val address: String? = null,
    val title: String? = null,
    val subtitle: String? = null,
    val timestampMillis: Long? = null,
    val screenRoute: String? = null,
    val undoToken: String? = null
)

data class OieGroundedContext(
    val lastCall: CallLogEntry?,
    val todayMissedCalls: List<CallLogEntry>,
    val recentCalls: List<CallLogEntry>,
    val matchedContacts: List<Contact>,
    val monthUpiSpend: Double,
    val monthCredits: Double,
    val monthTxCount: Int,
    val latestBalance: Double?,
    val unreadSmsThreads: List<SmsConversation>,
    val recentSmsThreads: List<SmsConversation>,
    val activeCards: List<SmartActionCard>,
    val hasCallLogPerm: Boolean,
    val hasContactsPerm: Boolean,
    val hasSmsPerm: Boolean
)

/**
 * Grounds Oie Ai in real on-device Dialer data (Call Logs, Contacts, SMS & Finance Passbook),
 * detects the active App Language, and produces localized human-friendly replies without hallucinating.
 */
object OieAiActionEngine {

    private val HINDI_SCRIPT_REGEX = Regex("""[\u0900-\u097F]""")
    private val HINGLISH_HINT_REGEX = Regex(
        """\b(kiska|kiski|aaj|kal|mahine|kitna|kharch|hua|dikhao|batao|karo|bhej|mera|meri|tha|the|hain|yaad)\b""",
        RegexOption.IGNORE_CASE
    )

    fun getLanguageChoice(context: Context): OieLanguageChoice {
        val raw = PreferenceManager(context.applicationContext)
            .getString(PreferenceManager.KEY_OIE_AI_LANGUAGE_CHOICE, OieLanguageChoice.APP_AUTO.id)
        return OieLanguageChoice.fromId(raw)
    }

    fun setLanguageChoice(context: Context, choice: OieLanguageChoice) {
        PreferenceManager(context.applicationContext)
            .setString(PreferenceManager.KEY_OIE_AI_LANGUAGE_CHOICE, choice.id)
    }

    /**
     * Resolves the effective UI & response language tag (`"en"`, `"hi"`, `"hinglish"`, `"ta"`, `"ar"`):
     * - Honors explicit Oie Ai language override if selected.
     * - Otherwise reads the app's configured Language (`PreferenceManager.getAppLanguage()` / `AppCompatDelegate`),
     *   falling back to `Locale.getDefault()` when `System default` is selected.
     */
    fun resolveEffectiveLanguageTag(context: Context, query: String? = null): String {
        val choice = getLanguageChoice(context)
        if (choice != OieLanguageChoice.APP_AUTO) return choice.id

        val appLangPref = PreferenceManager(context.applicationContext).getAppLanguage()
        val activeTag = if (appLangPref == PreferenceManager.LANGUAGE_SYSTEM || appLangPref.isBlank()) {
            val compatLang = runCatching {
                AppCompatDelegate.getApplicationLocales().get(0)?.language
            }.getOrNull()
            (compatLang ?: Locale.getDefault().language).lowercase(Locale.ROOT)
        } else {
            appLangPref.lowercase(Locale.ROOT)
        }

        val cleanPrefix = activeTag.substringBefore('-').substringBefore('_')
        val normalizedAppLang = when (cleanPrefix) {
            "hi", "bn", "mr", "ur", "ta", "te", "gu", "ml", "pa",
            "zh", "ja", "ko", "th", "vi",
            "ar", "fa", "tr", "he",
            "es", "pt", "fr", "de", "it", "ru", "nl", "id", "en" -> cleanPrefix
            "iw" -> "he"
            else -> "en"
        }

        // If user explicitly types a Hinglish/Devanagari prompt while App is English, reply in matching language
        if (!query.isNullOrBlank()) {
            if (HINDI_SCRIPT_REGEX.containsMatchIn(query)) return "hi"
            if (normalizedAppLang == "en" && HINGLISH_HINT_REGEX.containsMatchIn(query)) return "hinglish"
        }
        return normalizedAppLang
    }

    fun localizedGreetingAndPrompts(langTag: String): Triple<String, String, List<String>> = when (langTag) {
        "hi" -> Triple(
            "नमस्ते! मैं Oie Ai हूँ",
            "अपने कॉल लॉग, कॉन्टैक्ट्स, अनपढ़े SMS और महीने के UPI खर्च के बारे में हिन्दी में पूछें।",
            listOf(
                "आखिरी कॉल किसका था?",
                "इस महीने UPI से कितना खर्च हुआ?",
                "आज की मिस्ड कॉल दिखाओ",
                "अनपढ़े मैसेज समराइज़ करो"
            )
        )
        "hinglish" -> Triple(
            "Namaste! Main Oie Ai hoon",
            "Apne call logs, contacts, unread SMS aur monthly UPI kharch ke baare mein poochein.",
            listOf(
                "Last call kiska tha?",
                "Iss mahine UPI se kitna kharch hua?",
                "Aaj ke missed calls dikhao",
                "Summarize unread messages"
            )
        )
        "ta" -> Triple(
            "வணக்கம்! நான் Oie Ai",
            "அழைப்புகள், தொடர்புகள், படிக்காத SMS மற்றும் இந்த மாத UPI செலவு பற்றி கேளுங்கள்.",
            listOf(
                "Who was my last call?",
                "How much did I spend via UPI this month?",
                "Show missed calls today",
                "Summarize unread messages"
            )
        )
        "ar" -> Triple(
            "مرحباً! أنا Oie Ai",
            "اسأل عن سجل المكالمات وجهات الاتصال والرسائل غير المقروءة ومصاريف هذا الشهر.",
            listOf(
                "Who was my last call?",
                "How much did I spend via UPI this month?",
                "Show missed calls today",
                "Summarize unread messages"
            )
        )
        else -> Triple(
            "Hi! I'm Oie Ai",
            "Ask about your recent calls, contacts, unread SMS, or monthly UPI spend in plain English.",
            listOf(
                "Who was my last call?",
                "How much did I spend via UPI this month?",
                "Show missed calls today",
                "Summarize unread messages"
            )
        )
    }

    suspend fun gatherGroundedContext(context: Context, query: String): OieGroundedContext =
        gatherScopedContext(context, query, DataDomain.entries.toSet())

    /**
     * Queries ONLY the [DataDomain]s requested by [IntentRouter] / [ToolExecutor], preventing
     * unnecessary 800-row SMS scans or contact queries on greetings and unrelated turns, and
     * enforcing [HiddenContactGuard] across Contacts and Call Logs.
     */
    suspend fun gatherScopedContext(
        context: Context,
        query: String,
        domains: Set<DataDomain>
    ): OieGroundedContext =
        withContext(Dispatchers.IO) {
            val appCtx = context.applicationContext
            val koin = runCatching { GlobalContext.get() }.getOrNull()

            val hasCallLog = ContextCompat.checkSelfPermission(
                appCtx, Manifest.permission.READ_CALL_LOG
            ) == PackageManager.PERMISSION_GRANTED
            val hasContacts = ContextCompat.checkSelfPermission(
                appCtx, Manifest.permission.READ_CONTACTS
            ) == PackageManager.PERMISSION_GRANTED
            val hasSms = ContextCompat.checkSelfPermission(
                appCtx, Manifest.permission.READ_SMS
            ) == PackageManager.PERMISSION_GRANTED

            val needsCalls = DataDomain.CALLS in domains
            val rawRecentCalls = if (hasCallLog && needsCalls) {
                runCatching {
                    koin?.getOrNull<ICallLogRepository>()?.getCallLogs(limit = 60).orEmpty()
                }.getOrDefault(emptyList())
            } else {
                emptyList()
            }
            val recentCalls = HiddenContactGuard.filterVisibleCallLogs(appCtx, rawRecentCalls)

            val todayStartMs = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            val lastCall = recentCalls.firstOrNull()
            val todayMissed = recentCalls.filter {
                it.date >= todayStartMs && it.type == CallLog.Calls.MISSED_TYPE
            }

            val wantsContactLookup = DataDomain.CONTACTS in domains &&
                (isExplicitContactSearchQuery(query) || qLowerHasCallHistory(query))
            val tokens = if (wantsContactLookup) extractSearchTokens(query) else emptyList()
            val matchedContacts = if (hasContacts && tokens.isNotEmpty()) {
                val rawContacts = runCatching {
                    koin?.getOrNull<IContactsRepository>()?.getContacts().orEmpty()
                }.getOrDefault(emptyList())
                HiddenContactGuard.filterVisibleContacts(appCtx, rawContacts)
                    .filter { contact ->
                        val nameLower = contact.name.lowercase(Locale.ROOT)
                        tokens.any { tok -> nameLower.contains(tok) } ||
                            contact.phoneNumbers.any { num -> tokens.any { tok -> num.contains(tok) } }
                    }
                    .take(5)
            } else {
                emptyList()
            }

            val conversations = if (hasSms && DataDomain.SMS in domains) {
                runCatching {
                    koin?.getOrNull<ISmsRepository>()?.getConversations().orEmpty()
                }.getOrDefault(emptyList())
            } else {
                emptyList()
            }
            val unreadSms = conversations.filter { !it.isRead || it.unreadCount > 0 }

            var monthSpend = 0.0
            var monthCredit = 0.0
            var monthTxCount = 0
            if (hasSms && DataDomain.FINANCE in domains) {
                runCatching {
                    val monthStartMs = Calendar.getInstance().apply {
                        set(Calendar.DAY_OF_MONTH, 1)
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis

                    val projection = arrayOf(
                        Telephony.Sms._ID,
                        Telephony.Sms.ADDRESS,
                        Telephony.Sms.BODY,
                        Telephony.Sms.DATE
                    )
                    appCtx.contentResolver.query(
                        Telephony.Sms.CONTENT_URI,
                        projection,
                        "${Telephony.Sms.DATE} >= ?",
                        arrayOf(monthStartMs.toString()),
                        "${Telephony.Sms.DATE} DESC"
                    )?.use { cursor ->
                        val idCol = cursor.getColumnIndex(Telephony.Sms._ID)
                        val addrCol = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
                        val bodyCol = cursor.getColumnIndex(Telephony.Sms.BODY)
                        val dateCol = cursor.getColumnIndex(Telephony.Sms.DATE)
                        var scanned = 0
                        while (cursor.moveToNext() && scanned < 800) {
                            scanned++
                            val id = cursor.getLong(idCol)
                            val addr = cursor.getString(addrCol) ?: ""
                            val body = cursor.getString(bodyCol) ?: ""
                            val date = cursor.getLong(dateCol)
                            SmartSmsAiProcessor.parseFinancialSms(appCtx, addr, body, date, id)?.let { tx ->
                                monthTxCount++
                                if (tx.isDebit) monthSpend += tx.amount else monthCredit += tx.amount
                            }
                        }
                    }
                }
            }

            val latestBal = if (DataDomain.FINANCE in domains) {
                runCatching { FinanceLedgerRepository.initialize(appCtx) }
                val ledger = FinanceLedgerRepository.dailyLedgerState.value
                ledger.latestAvailableBalance ?: ledger.closingBalance.takeIf { it != 0.0 }
            } else {
                null
            }

            val smartCards = if (DataDomain.SMS in domains) {
                SmartSmsFlowEngine.initialize(appCtx)
                SmartSmsFlowEngine.activeCards.value
            } else {
                emptyList()
            }

            OieGroundedContext(
                lastCall = lastCall,
                todayMissedCalls = todayMissed,
                recentCalls = recentCalls.take(15),
                matchedContacts = matchedContacts,
                monthUpiSpend = monthSpend,
                monthCredits = monthCredit,
                monthTxCount = monthTxCount,
                latestBalance = latestBal,
                unreadSmsThreads = unreadSms,
                recentSmsThreads = conversations.take(12),
                activeCards = smartCards,
                hasCallLogPerm = hasCallLog,
                hasContactsPerm = hasContacts,
                hasSmsPerm = hasSms
            )
        }

    fun buildLlmGroundingSummary(ctx: OieGroundedContext): String = buildString {
        ctx.lastCall?.let { c ->
            appendLine("LAST_CALL: name=${c.name ?: "Unknown"}, number=${c.number}, type=${callTypeLabel(c.type)}, time=${formatTime(c.date)}, duration=${c.duration}s")
        } ?: appendLine("LAST_CALL: none (perm=${ctx.hasCallLogPerm})")
        appendLine("TODAY_MISSED_COUNT: ${ctx.todayMissedCalls.size}")
        ctx.todayMissedCalls.take(5).forEach { m ->
            appendLine("  MISSED: ${m.name ?: m.number} at ${formatTime(m.date)}")
        }
        appendLine("MONTH_FINANCE: debitSpend=INR ${FinanceLedgerRepository.formatBalance(ctx.monthUpiSpend)}, credits=INR ${FinanceLedgerRepository.formatBalance(ctx.monthCredits)}, txCount=${ctx.monthTxCount}, latestBal=${ctx.latestBalance?.let { FinanceLedgerRepository.formatBalance(it) } ?: "N/A"}")
        appendLine("UNREAD_SMS_THREADS: ${ctx.unreadSmsThreads.size}")
        ctx.unreadSmsThreads.take(5).forEach { s ->
            val sender = PromptSanitizer.sanitizeInline(s.contactName ?: s.address, 48)
            val bodyBlock = PromptSanitizer.wrapUntrustedBlock("SMS", s.snippet, 90)
            appendLine("  UNREAD: from=$sender (${s.unreadCount}): $bodyBlock")
        }
        if (ctx.matchedContacts.isNotEmpty()) {
            ctx.matchedContacts.forEach { contact ->
                val safeName = PromptSanitizer.sanitizeInline(contact.name, 48)
                appendLine("CONTACT_MATCH: $safeName -> ${contact.phoneNumbers.firstOrNull().orEmpty()}")
            }
        }
        if (ctx.activeCards.isNotEmpty()) {
            ctx.activeCards.take(3).forEach { card ->
                appendLine("SMART_CARD: ${card.type.label} | ${card.title} | ${card.subtitle}")
            }
        }
    }.trim()

    fun buildGroundedReplyAndActions(
        query: String,
        ctx: OieGroundedContext,
        langTag: String
    ): Pair<String, List<OieSuggestedAction>> {
        buildStructuredDataReplyIfMatched(query, ctx, langTag)?.let { return it }

        // 7. General snapshot grounded in live data
        val lastCallStr = ctx.lastCall?.let { "${it.name ?: it.number} (${callTypeLabel(it.type)})" } ?: "None"
        val reply = when (langTag) {
            "hi" -> "वर्तमान सारांश: आखिरी कॉल $lastCallStr, आज की मिस्ड कॉल ${ctx.todayMissedCalls.size}, अनपढ़े SMS ${ctx.unreadSmsThreads.size}, इस महीने का खर्च ₹${FinanceLedgerRepository.formatBalance(ctx.monthUpiSpend)}।"
            "hinglish" -> "Abhi ka snapshot: Last call $lastCallStr, aaj ke missed calls ${ctx.todayMissedCalls.size}, unread SMS ${ctx.unreadSmsThreads.size}, iss mahine spend ₹${FinanceLedgerRepository.formatBalance(ctx.monthUpiSpend)}."
            else -> "Quick overview: Last call was with $lastCallStr, ${ctx.todayMissedCalls.size} missed call(s) today, ${ctx.unreadSmsThreads.size} unread SMS thread(s), and ₹${FinanceLedgerRepository.formatBalance(ctx.monthUpiSpend)} spent this month."
        }
        return reply to emptyList()
    }

    /**
     * Fast tool-first structured lookup (<150ms): returns a direct natural-language reply
     * when the query targets calls, call history, missed calls, UPI/finance, SMS summary,
     * reminders, or contact details, avoiding unnecessary LLM latency.
     * Returns `null` for genuine open-ended conversational questions.
     */
    fun buildStructuredDataReplyIfMatched(
        query: String,
        ctx: OieGroundedContext,
        langTag: String
    ): Pair<String, List<OieSuggestedAction>>? {
        val q = query.lowercase(Locale.ROOT)

        // 1. Last call query
        if ((q.contains("last call") || q.contains("who called") || q.contains("recent call") ||
                q.contains("aakhri call") || q.contains("kiska") || q.contains("आखिरी कॉल") || q.contains("किसका")) &&
            !q.contains("missed") && !q.contains("मिस्ड") && !q.contains("history")
        ) {
            if (!ctx.hasCallLogPerm) {
                val msg = when (langTag) {
                    "hi" -> "कॉल लॉग अनुमति अभी नहीं मिली है, इसलिए आखिरी कॉल की जानकारी उपलब्ध नहीं है।"
                    "hinglish" -> "Call Log permission nahi mili hai, isliye recent call check nahi ho paayi."
                    "ar" -> "إذن سجل المكالمات غير ممنوح حاليًا، لذا لا يمكن التحقق من آخر مكالمة."
                    "ta" -> "அழைப்பு பதிவு அனுமதி வழங்கப்படாததால் கடைசி அழைப்பை பார்க்க முடியவில்லை."
                    else -> "Call log permission isn't granted yet, so I can't view your recent calls."
                }
                return msg to emptyList()
            }
            val last = ctx.lastCall ?: return when (langTag) {
                "hi" -> "आपके कॉल लॉग में अभी कोई हाल की कॉल नहीं मिली।"
                "hinglish" -> "Abhi aapke call log mein koi recent call nahi mili."
                "ar" -> "لا توجد مكالمات حديثة في سجل المكالمات."
                "ta" -> "உங்கள் அழைப்புப் பதிவில் சமீபத்திய அழைப்புகள் எதுவும் இல்லை."
                else -> "There are no recent calls recorded in your call log yet."
            } to emptyList()

            val who = last.name?.takeIf { it.isNotBlank() } ?: last.number.ifBlank { "Unknown" }
            val whenStr = formatTime(last.date)
            val kind = callTypeLabel(last.type)
            val durStr = formatDuration(last.duration)

            val reply = when (langTag) {
                "hi" -> "आपकी आखिरी कॉल $who (${last.number}) के साथ $kind थी — समय $whenStr ($durStr)।"
                "hinglish" -> "Aapki last call $who (${last.number}) ke saath $kind thi, $whenStr par ($durStr)."
                "ar" -> "كانت آخر مكالمة لك ($kind) مع $who (${last.number}) في $whenStr ($durStr)."
                "ta" -> "உங்கள் கடைசி அழைப்பு ($kind) $who (${last.number}) உடன் $whenStr மணிக்கு ($durStr)."
                else -> "Your last call was $kind with $who (${last.number}) at $whenStr ($durStr)."
            }
            val actions = buildList {
                if (last.number.isNotBlank()) {
                    add(OieSuggestedAction("Call $who", OieActionType.CALL_CONTACT, targetNumber = last.number, title = who))
                    add(OieSuggestedAction("Message $who", OieActionType.OPEN_SMS_THREAD, address = last.number, title = who))
                }
            }
            return reply to actions
        }

        // 2. Call history with a specific contact
        if ((q.contains("call history") || q.contains("calls with") || q.contains("calls from") ||
                q.contains("call log") || q.contains("ke saath calls")) && ctx.hasCallLogPerm
        ) {
            val tokens = extractSearchTokens(query)
            val contactCalls = if (tokens.isNotEmpty()) {
                ctx.recentCalls.filter { c ->
                    val nameLower = (c.name ?: "").lowercase(Locale.ROOT)
                    tokens.any { t -> nameLower.contains(t) || c.number.contains(t) }
                }
            } else {
                ctx.recentCalls
            }
            if (contactCalls.isNotEmpty()) {
                val top = contactCalls.first()
                val label = top.name?.takeIf { it.isNotBlank() } ?: top.number
                val lines = contactCalls.take(4).joinToString("\n") { c ->
                    "• ${callTypeLabel(c.type)} at ${formatTime(c.date)} (${formatDuration(c.duration)})"
                }
                val reply = when (langTag) {
                    "hi" -> "$label के साथ हाल की ${contactCalls.size} कॉल:\n$lines"
                    "hinglish" -> "$label ke saath ${contactCalls.size} recent calls mili hain:\n$lines"
                    else -> "Found ${contactCalls.size} recent call(s) with $label:\n$lines"
                }
                val actions = buildList {
                    if (top.number.isNotBlank()) {
                        add(OieSuggestedAction("Call $label", OieActionType.CALL_CONTACT, targetNumber = top.number, title = label))
                        add(OieSuggestedAction("SMS $label", OieActionType.OPEN_SMS_THREAD, address = top.number, title = label))
                    }
                }
                return reply to actions
            }
        }

        // 3. Missed calls today
        if (q.contains("missed") || q.contains("chhoot") || q.contains("not picked") || q.contains("मिस्ड")) {
            if (!ctx.hasCallLogPerm) {
                return when (langTag) {
                    "hi" -> "आज की मिस्ड कॉल देखने के लिए कॉल लॉग अनुमति आवश्यक है।"
                    "hinglish" -> "Missed calls dekhne ke liye Call Log permission chahiye."
                    else -> "Call log permission is needed to check today's missed calls."
                } to emptyList()
            }
            if (ctx.todayMissedCalls.isEmpty()) {
                return when (langTag) {
                    "hi" -> "आज आपकी कोई भी मिस्ड कॉल नहीं आई है।"
                    "hinglish" -> "Aaj aapki koi bhi missed call nahi aayi hai."
                    "ar" -> "ليس لديك أي مكالمات فائتة اليوم."
                    "ta" -> "இன்று உங்களுக்குத் தவறிய அழைப்புகள் எதுவும் இல்லை."
                    else -> "You have no missed calls today."
                } to emptyList()
            }
            val topList = ctx.todayMissedCalls.take(5).joinToString("\n") { m ->
                val who = m.name?.takeIf { it.isNotBlank() } ?: m.number
                "• $who (${formatShortHour(m.date)})"
            }
            val reply = when (langTag) {
                "hi" -> "आज आपको ${ctx.todayMissedCalls.size} मिस्ड कॉल आई हैं:\n$topList"
                "hinglish" -> "Aaj aapko ${ctx.todayMissedCalls.size} missed call(s) aayi hain:\n$topList"
                "ar" -> "لديك ${ctx.todayMissedCalls.size} مكالمات فائتة اليوم:\n$topList"
                "ta" -> "இன்று உங்களுக்கு ${ctx.todayMissedCalls.size} தவறிய அழைப்புகள் உள்ளன:\n$topList"
                else -> "You have ${ctx.todayMissedCalls.size} missed call(s) today:\n$topList"
            }
            val actions = ctx.todayMissedCalls
                .distinctBy { it.number }
                .take(2)
                .map { m ->
                    val label = m.name?.takeIf { it.isNotBlank() } ?: m.number
                    OieSuggestedAction("Call back $label", OieActionType.CALL_CONTACT, targetNumber = m.number, title = label)
                }
            return reply to actions
        }

        // 4. Monthly UPI / Finance expenditure & balance
        if (q.contains("upi") || q.contains("spend") || q.contains("expense") || q.contains("kharch") ||
            q.contains("balance") || q.contains("paisa") || q.contains("money") || q.contains("passbook") ||
            q.contains("finance") || q.contains("खर्च") || q.contains("बैलेंस")
        ) {
            if (!ctx.hasSmsPerm) {
                return when (langTag) {
                    "hi" -> "बैंक और UPI SMS पढ़ने के लिए SMS अनुमति आवश्यक है।"
                    "hinglish" -> "Bank aur UPI SMS padhne ke liye SMS permission zaroori hai."
                    else -> "SMS permission is required to calculate spending from bank and UPI alerts."
                } to emptyList()
            }
            val spendStr = FinanceLedgerRepository.formatBalance(ctx.monthUpiSpend)
            val creditStr = FinanceLedgerRepository.formatBalance(ctx.monthCredits)
            val balNoteEn = ctx.latestBalance?.let { " Your latest detected balance is ₹${FinanceLedgerRepository.formatBalance(it)}." } ?: ""
            val balNoteHi = ctx.latestBalance?.let { " आपका नवीनतम उपलब्ध बैलेंस ₹${FinanceLedgerRepository.formatBalance(it)} है।" } ?: ""

            val reply = if (ctx.monthTxCount == 0) {
                when (langTag) {
                    "hi" -> "इस महीने अभी तक कोई बैंक या UPI लेन-देन SMS नहीं मिला है।$balNoteHi"
                    "hinglish" -> "Iss mahine abhi tak koi bank ya UPI SMS detect nahi hua hai."
                    else -> "No bank or UPI transaction alerts were found for this month yet.$balNoteEn"
                }
            } else {
                when (langTag) {
                    "hi" -> "इस महीने (${ctx.monthTxCount} अलर्ट) में आपका कुल खर्च ₹$spendStr और कुल क्रेडिट ₹$creditStr रहा है।$balNoteHi"
                    "hinglish" -> "Iss mahine (${ctx.monthTxCount} alerts) total spend ₹$spendStr aur credit ₹$creditStr detect hua hai."
                    else -> "This month across ${ctx.monthTxCount} alerts, your total spend is ₹$spendStr and credits total ₹$creditStr.$balNoteEn"
                }
            }
            return reply to listOf(
                OieSuggestedAction("Open Finance Passbook", OieActionType.OPEN_FINANCE)
            )
        }

        // 5. Unread / Summarize messages
        if (q.contains("unread") || q.contains("message") || q.contains("sms") || q.contains("summarize") ||
            q.contains("मैसेज") || q.contains("समराइज़") || q.contains("अनपढ़े")
        ) {
            if (!ctx.hasSmsPerm) {
                return when (langTag) {
                    "hi" -> "मैसेज समराइज़ करने के लिए SMS अनुमति आवश्यक है।"
                    "hinglish" -> "Messages summarize karne ke liye SMS permission chahiye."
                    else -> "SMS permission is required to read and summarize your messages."
                } to emptyList()
            }
            if (ctx.unreadSmsThreads.isEmpty()) {
                val latestLine = ctx.recentSmsThreads.firstOrNull()?.let { latest ->
                    val sender = latest.contactName ?: latest.address
                    "\nLatest thread: $sender — \"${latest.snippet.take(80)}\""
                }.orEmpty()
                val reply = when (langTag) {
                    "hi" -> "अभी कोई अनपढ़ा मैसेज नहीं है।$latestLine"
                    "hinglish" -> "Abhi koi unread message nahi hai.$latestLine"
                    else -> "You have no unread messages right now.$latestLine"
                }
                return reply to emptyList()
            }
            val bullets = ctx.unreadSmsThreads.take(4).joinToString("\n") { s ->
                val sender = s.contactName ?: s.address
                "• $sender: ${s.snippet.replace('\n', ' ').take(90)}"
            }
            val reply = when (langTag) {
                "hi" -> "आपके पास ${ctx.unreadSmsThreads.size} अनपढ़े SMS थ्रेड हैं:\n$bullets"
                "hinglish" -> "Aapke paas ${ctx.unreadSmsThreads.size} unread SMS thread(s) hain:\n$bullets"
                else -> "You have ${ctx.unreadSmsThreads.size} unread SMS thread(s):\n$bullets"
            }
            val actions = ctx.unreadSmsThreads.take(2).map { s ->
                val label = s.contactName ?: s.address
                OieSuggestedAction(
                    label = "Open $label",
                    type = OieActionType.OPEN_SMS_THREAD,
                    threadId = s.threadId,
                    address = s.address,
                    title = s.contactName
                )
            }
            return reply to actions
        }

        // 6. Reminder creation intent
        if (q.contains("remind") || q.contains("yaad") || q.contains("याद")) {
            val cleanTitle = query
                .replace(Regex("""^(set\s+a?\s*reminder\s*(for|to)?|remind\s+me\s*(to)?)\s*""", RegexOption.IGNORE_CASE), "")
                .trim()
                .ifBlank { "Dialer Reminder" }
            val reply = when (langTag) {
                "hi" -> "\"$cleanTitle\" के लिए कैलेंडर रिमाइंडर तैयार है — नीचे बटन दबाएँ।"
                "hinglish" -> "\"$cleanTitle\" ke liye reminder ready hai — neeche button tap karein."
                else -> "Ready to create a calendar reminder for \"$cleanTitle\"."
            }
            return reply to listOf(
                OieSuggestedAction(
                    label = "Add Reminder",
                    type = OieActionType.SET_REMINDER,
                    title = cleanTitle,
                    subtitle = "Created via Oie Ai",
                    timestampMillis = System.currentTimeMillis() + TimeUnit.HOURS.toMillis(1)
                )
            )
        }

        // 7. Strict explicit contact / number search only (never hijack casual text)
        if (isExplicitContactSearchQuery(query) && ctx.matchedContacts.isNotEmpty()) {
            val top = ctx.matchedContacts.first()
            val phone = top.phoneNumbers.firstOrNull().orEmpty()
            val listText = ctx.matchedContacts.take(3).joinToString("\n") { c ->
                "• ${c.name} — ${c.phoneNumbers.firstOrNull() ?: "No number"}"
            }
            val reply = when (langTag) {
                "hi" -> "मिले हुए कॉन्टैक्ट्स:\n$listText"
                "hinglish" -> "Matched contacts:\n$listText"
                else -> "Here are the matching contacts:\n$listText"
            }
            val actions = buildList {
                if (phone.isNotBlank()) {
                    add(OieSuggestedAction("Call ${top.name}", OieActionType.CALL_CONTACT, targetNumber = phone, title = top.name))
                    add(OieSuggestedAction("SMS ${top.name}", OieActionType.OPEN_SMS_THREAD, address = phone, title = top.name))
                }
            }
            return reply to actions
        }

        return null
    }

    fun isExplicitContactSearchQuery(query: String): Boolean {
        val q = query.lowercase(Locale.ROOT).trim()
        return q.contains("number of") ||
            q.contains("phone number") ||
            q.contains("mobile number") ||
            q.contains("ka number") ||
            q.contains("contact") ||
            q.startsWith("find ") ||
            q.startsWith("search ") ||
            q.contains("who is ")
    }

    fun isGreetingOrSmallTalk(query: String): Boolean {
        val q = query.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9\\u0900-\\u097F\\s]"), " ").trim()
        if (q.isBlank()) return false
        if (q in setOf("i", "hi", "hlo", "hello", "hey", "namaste", "ok", "okay", "thanks", "thank you", "bye", "yo", "hii", "helo")) {
            return true
        }
        return q.startsWith("hi ") || q.startsWith("hlo ") || q.startsWith("hello ") || q.startsWith("hey ") ||
            q.contains("how are you") || q.contains("kaise ho") || q.contains("kya haal") ||
            q.contains("who are you") || q.contains("what can you do") ||
            q.contains("good morning") || q.contains("good afternoon") ||
            q.contains("good evening") || q.contains("good night") ||
            q.contains("thank you") || q.contains("thanks")
    }

    fun buildGreetingFallbackReply(langTag: String, userName: String? = null): String {
        val namePart = userName?.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()
        return when (langTag) {
            "hi" -> "नमस्ते$namePart! मैं Oie Ai हूँ और बिल्कुल ठीक हूँ। आप मुझसे कॉल लॉग, UPI खर्च, जन्मदिन की तारीख, या कोई भी कार्य करने को कह सकते हैं!"
            "hinglish" -> "Hey$namePart! Main Oie Ai hoon aur bilkul theek hoon! Aap mujhse calls, UPI spend, birthdays pooch sakte hain ya koi bhi action karne ko bol sakte hain."
            "ar" -> "مرحباً$namePart! أنا Oie Ai وأنا بخير. يمكنك سؤالي عن المكالمات أو المصاريف أو أعياد الميلاد."
            "ta" -> "வணக்கம்$namePart! நான் Oie Ai. உங்கள் அழைப்புகள், UPI செலவுகள் அல்லது பிறந்தநாள் விவரங்களை கேளுங்கள்!"
            else -> "Hey$namePart! I'm Oie Ai and I'm doing great! Ask me about your calls, UPI spend, birthdays, teach me things to remember, or ask me to call or message someone."
        }
    }

    private fun qLowerHasCallHistory(query: String): Boolean {
        val q = query.lowercase(Locale.ROOT)
        return q.contains("call history") || q.contains("calls with") || q.contains("calls from") ||
            q.contains("call log") || q.contains("ke saath calls")
    }

    fun executeAction(
        context: Context,
        action: OieSuggestedAction,
        onNavigateToSmsThread: (threadId: Long, address: String, title: String?) -> Unit,
        onOpenFinance: () -> Unit,
        onNavigateScreen: (String) -> Unit = {},
        onOpenNotes: () -> Unit = {},
        onOpenFakeCall: () -> Unit = {},
        onUndoResult: (String) -> Unit = {}
    ) {
        when (action.type) {
            OieActionType.CALL_CONTACT -> {
                val num = action.targetNumber.orEmpty()
                if (num.isNotBlank()) {
                    makeCall(context, num, null)
                } else {
                    Toast.makeText(context, "Phone number unavailable", Toast.LENGTH_SHORT).show()
                }
            }
            OieActionType.OPEN_SMS_THREAD -> {
                val addr = action.address.orEmpty()
                if (addr.isNotBlank() || (action.threadId ?: 0L) > 0L) {
                    onNavigateToSmsThread(action.threadId ?: 0L, addr, action.title)
                }
            }
            OieActionType.OPEN_FINANCE -> {
                onOpenFinance()
            }
            OieActionType.NAVIGATE_SCREEN -> {
                action.screenRoute?.let { onNavigateScreen(it) }
            }
            OieActionType.OPEN_NOTES -> {
                onOpenNotes()
            }
            OieActionType.OPEN_FAKE_CALL -> {
                onOpenFakeCall()
            }
            OieActionType.UNDO_AGENT_ACTION -> {
                // Handled by coroutine caller or toast fallback
                onUndoResult(action.undoToken.orEmpty())
            }
            OieActionType.SET_REMINDER -> {
                runCatching {
                    val startMs = action.timestampMillis ?: (System.currentTimeMillis() + TimeUnit.HOURS.toMillis(1))
                    val intent = Intent(Intent.ACTION_INSERT).apply {
                        data = CalendarContract.Events.CONTENT_URI
                        putExtra(CalendarContract.Events.TITLE, action.title ?: "Oie Ai Reminder")
                        putExtra(CalendarContract.Events.DESCRIPTION, action.subtitle ?: "Created by Oie Ai")
                        putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMs)
                        putExtra(CalendarContract.EXTRA_EVENT_END_TIME, startMs + TimeUnit.MINUTES.toMillis(30))
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                }.onFailure {
                    Toast.makeText(context, "No calendar app available", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val HINGLISH_AND_QUESTION_STOPWORDS: Set<String> = setOf(
        "i", "is", "are", "you", "how", "for", "the", "my", "me", "to", "a", "an", "in", "on", "of",
        "time", "left", "birthday", "bday", "ka", "ki", "ke", "ko", "hai", "he", "ho", "batao", "balao",
        "btao", "btado", "hello", "hlo", "hi", "hey", "namaste", "thanks", "thank", "bye", "ok", "okay",
        "am", "im", "were", "do", "does", "did", "it", "call", "calls", "history", "with", "from",
        "sms", "msg", "message", "text", "sim", "recharge", "number", "phone", "mobile", "contact",
        "contacts", "details", "last", "missed", "today", "month", "upi", "spend", "expense", "balance",
        "summarize", "unread", "show", "find", "search", "please", "pls", "kiska", "tha", "thi", "the",
        "aaj", "kiya", "kia", "kro", "karo", "kar", "bhejo", "bhej", "bheja", "kab", "kbb", "kya",
        "kyu", "kaise", "kitna", "kitne", "hua", "huaa", "uska", "usko", "uski", "mera", "mere", "meri",
        "aaya", "gaya", "diya", "nahi", "nhi", "aur", "or", "ya", "abhi", "dikhao", "se", "kharch",
        "iss", "mahine", "who", "what", "when", "where", "why", "was", "much", "via", "this", "that",
        "status", "mujhe", "mujhko", "unka", "unko", "krdo", "kardo"
    )

    private fun extractSearchTokens(query: String): List<String> {
        return query.lowercase(Locale.ROOT)
            .split(Regex("[^a-z0-9\\u0900-\\u097F]+"))
            .filter { it.length >= 3 && it !in HINGLISH_AND_QUESTION_STOPWORDS }
            .distinct()
    }

    private fun callTypeLabel(type: Int): String = when (type) {
        CallLog.Calls.INCOMING_TYPE -> "Incoming"
        CallLog.Calls.OUTGOING_TYPE -> "Outgoing"
        CallLog.Calls.MISSED_TYPE -> "Missed"
        CallLog.Calls.REJECTED_TYPE -> "Rejected"
        CallLog.Calls.BLOCKED_TYPE -> "Blocked"
        else -> "Call"
    }

    private fun formatTime(millis: Long): String =
        SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(millis))

    private fun formatShortHour(millis: Long): String =
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(millis))

    private fun formatDuration(sec: Long): String = when {
        sec <= 0L -> "0s"
        sec < 60L -> "${sec}s"
        else -> "${sec / 60L}m ${sec % 60L}s"
    }
}
