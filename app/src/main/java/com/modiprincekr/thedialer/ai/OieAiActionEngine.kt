package com.modiprincekr.thedialer.ai

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.CalendarContract
import android.provider.CallLog
import android.provider.Telephony
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.modiprincekr.thedialer.controller.util.FinanceLedgerRepository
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

enum class OieActionType {
    CALL_CONTACT,
    OPEN_SMS_THREAD,
    OPEN_FINANCE,
    SET_REMINDER
}

data class OieSuggestedAction(
    val label: String,
    val type: OieActionType,
    val targetNumber: String? = null,
    val threadId: Long? = null,
    val address: String? = null,
    val title: String? = null,
    val subtitle: String? = null,
    val timestampMillis: Long? = null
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
 * Grounds Oie Ai in real on-device Dialer data (Call Logs, Contacts, SMS & Finance Passbook)
 * and executes verified app actions without hallucinating records.
 */
object OieAiActionEngine {

    private val HINDI_SCRIPT_REGEX = Regex("""[\u0900-\u097F]""")
    private val HINGLISH_HINT_REGEX = Regex(
        """\b(kiska|kiski|aaj|kal|mahine|kitna|kharch|hua|dikhao|batao|karo|bhej|mera|meri|tha|the|hai|hain|se|ka|ki|ke|ko|naam)\b""",
        RegexOption.IGNORE_CASE
    )

    suspend fun gatherGroundedContext(context: Context, query: String): OieGroundedContext =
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

            val recentCalls = if (hasCallLog) {
                runCatching {
                    koin?.getOrNull<ICallLogRepository>()?.getCallLogs(limit = 60).orEmpty()
                }.getOrDefault(emptyList())
            } else {
                emptyList()
            }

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

            val allContacts = if (hasContacts) {
                runCatching {
                    koin?.getOrNull<IContactsRepository>()?.getContacts().orEmpty()
                }.getOrDefault(emptyList())
            } else {
                emptyList()
            }

            val tokens = extractSearchTokens(query)
            val matchedContacts = if (tokens.isEmpty()) {
                emptyList()
            } else {
                allContacts.filter { contact ->
                    val nameLower = contact.name.lowercase(Locale.ROOT)
                    tokens.any { tok -> nameLower.contains(tok) } ||
                        contact.phoneNumbers.any { num -> tokens.any { tok -> num.contains(tok) } }
                }.take(5)
            }

            val conversations = if (hasSms) {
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
            if (hasSms) {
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

            runCatching { FinanceLedgerRepository.initialize(appCtx) }
            val ledger = FinanceLedgerRepository.dailyLedgerState.value
            val latestBal = ledger.latestAvailableBalance ?: ledger.closingBalance.takeIf { it != 0.0 }

            SmartSmsFlowEngine.initialize(appCtx)
            val smartCards = SmartSmsFlowEngine.activeCards.value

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
            appendLine("  UNREAD: from=${s.contactName ?: s.address} (${s.unreadCount}): ${s.snippet.take(90)}")
        }
        if (ctx.matchedContacts.isNotEmpty()) {
            ctx.matchedContacts.forEach { contact ->
                appendLine("CONTACT_MATCH: ${contact.name} -> ${contact.phoneNumbers.firstOrNull().orEmpty()}")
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
        ctx: OieGroundedContext
    ): Pair<String, List<OieSuggestedAction>> {
        val q = query.lowercase(Locale.ROOT)
        val isHinglishOrHindi = HINDI_SCRIPT_REGEX.containsMatchIn(query) || HINGLISH_HINT_REGEX.containsMatchIn(query)

        // 1. Last call query
        if ((q.contains("last call") || q.contains("aakhri call") || q.contains("kiska tha") ||
                q.contains("who called") || q.contains("recent call")) && !q.contains("missed")
        ) {
            if (!ctx.hasCallLogPerm) {
                return (if (isHinglishOrHindi) "Call Log permission nahi mili hai, isliye recent call check nahi ho paayi." else "Call log permission is not granted yet.") to emptyList()
            }
            val last = ctx.lastCall
                ?: return (if (isHinglishOrHindi) "Abhi koi call log record nahi mila." else "No recent calls found in your call log.") to emptyList()
            val who = last.name?.takeIf { it.isNotBlank() } ?: last.number.ifBlank { "Unknown" }
            val whenStr = formatTime(last.date)
            val kind = callTypeLabel(last.type)
            val reply = if (isHinglishOrHindi) {
                "Last call **$who** (${last.number}) ka tha — **$kind**, $whenStr par (${formatDuration(last.duration)})."
            } else {
                "Your last call was **$kind** with **$who** (${last.number}) at $whenStr (${formatDuration(last.duration)})."
            }
            val actions = buildList {
                if (last.number.isNotBlank()) {
                    add(OieSuggestedAction("Call $who", OieActionType.CALL_CONTACT, targetNumber = last.number, title = who))
                    add(OieSuggestedAction("Message $who", OieActionType.OPEN_SMS_THREAD, address = last.number, title = who))
                }
            }
            return reply to actions
        }

        // 2. Missed calls today
        if (q.contains("missed") || q.contains("chhoot") || q.contains("not picked")) {
            if (!ctx.hasCallLogPerm) {
                return (if (isHinglishOrHindi) "Missed calls dekhne ke liye Call Log permission chahiye." else "Call log permission is needed to check missed calls.") to emptyList()
            }
            if (ctx.todayMissedCalls.isEmpty()) {
                return (if (isHinglishOrHindi) "Aaj aapka koi bhi missed call nahi hai." else "You have 0 missed calls today.") to emptyList()
            }
            val topList = ctx.todayMissedCalls.take(5).joinToString("\n") { m ->
                val who = m.name?.takeIf { it.isNotBlank() } ?: m.number
                "• $who (${formatShortHour(m.date)})"
            }
            val reply = if (isHinglishOrHindi) {
                "Aaj **${ctx.todayMissedCalls.size} missed call(s)** aaye hain:\n$topList"
            } else {
                "You have **${ctx.todayMissedCalls.size} missed call(s)** today:\n$topList"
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

        // 3. Monthly UPI / Finance expenditure
        if (q.contains("upi") || q.contains("kharch") || q.contains("spend") || q.contains("expense") ||
            q.contains("balance") || q.contains("paisa") || q.contains("money") || q.contains("passbook") || q.contains("finance")
        ) {
            if (!ctx.hasSmsPerm) {
                return (if (isHinglishOrHindi) "Bank/UPI SMS padhne ke liye SMS permission zaroori hai." else "SMS permission is required to read bank/UPI transaction alerts.") to emptyList()
            }
            val spendStr = FinanceLedgerRepository.formatBalance(ctx.monthUpiSpend)
            val creditStr = FinanceLedgerRepository.formatBalance(ctx.monthCredits)
            val balNote = ctx.latestBalance?.let { " Latest available balance: ₹${FinanceLedgerRepository.formatBalance(it)}." } ?: ""
            val reply = if (ctx.monthTxCount == 0) {
                if (isHinglishOrHindi) {
                    "Iss mahine abhi tak koi bank/UPI debit SMS detect nahi hua hai.$balNote"
                } else {
                    "No bank or UPI transaction alerts were detected this month yet.$balNote"
                }
            } else if (isHinglishOrHindi) {
                "Iss mahine (${ctx.monthTxCount} alerts) total spend **₹$spendStr** aur total credit **₹$creditStr** detect hua hai.$balNote"
            } else {
                "This month across ${ctx.monthTxCount} alerts: total debit spend is **₹$spendStr** and credits total **₹$creditStr**.$balNote"
            }
            return reply to listOf(
                OieSuggestedAction("Open Finance Passbook", OieActionType.OPEN_FINANCE)
            )
        }

        // 4. Unread / Summarize messages
        if (q.contains("unread") || q.contains("message") || q.contains("sms") || q.contains("summarize")) {
            if (!ctx.hasSmsPerm) {
                return (if (isHinglishOrHindi) "Messages summarize karne ke liye SMS permission chahiye." else "SMS permission is required to read messages.") to emptyList()
            }
            if (ctx.unreadSmsThreads.isEmpty()) {
                val recentNote = ctx.recentSmsThreads.firstOrNull()?.let { latest ->
                    val sender = latest.contactName ?: latest.address
                    "\nLatest chat: **$sender** — \"${latest.snippet.take(80)}\""
                }.orEmpty()
                val reply = if (isHinglishOrHindi) {
                    "Abhi koi unread message nahi hai.$recentNote"
                } else {
                    "You have 0 unread SMS threads right now.$recentNote"
                }
                return reply to emptyList()
            }
            val bullets = ctx.unreadSmsThreads.take(4).joinToString("\n") { s ->
                val sender = s.contactName ?: s.address
                "• **$sender**: ${s.snippet.replace('\n', ' ').take(90)}"
            }
            val reply = if (isHinglishOrHindi) {
                "Aapke paas **${ctx.unreadSmsThreads.size} unread thread(s)** hain:\n$bullets"
            } else {
                "Here are your **${ctx.unreadSmsThreads.size} unread SMS thread(s)**:\n$bullets"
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

        // 5. Reminder creation intent
        if (q.contains("remind") || q.contains("yaad")) {
            val cleanTitle = query
                .replace(Regex("""^(set\s+a?\s*reminder\s*(for|to)?|remind\s+me\s*(to)?)\s*""", RegexOption.IGNORE_CASE), "")
                .trim()
                .ifBlank { "Dialer Reminder" }
            val reply = if (isHinglishOrHindi) {
                "**$cleanTitle** ke liye calendar reminder ready hai — neeche button tap karein."
            } else {
                "Ready to add a calendar reminder for **$cleanTitle**."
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

        // 6. Contact / direct call match
        if (ctx.matchedContacts.isNotEmpty()) {
            val top = ctx.matchedContacts.first()
            val phone = top.phoneNumbers.firstOrNull().orEmpty()
            val listText = ctx.matchedContacts.take(3).joinToString("\n") { c ->
                "• **${c.name}** — ${c.phoneNumbers.firstOrNull() ?: "No number"}"
            }
            val reply = if (isHinglishOrHindi) {
                "Matched contact(s):\n$listText"
            } else {
                "Found matching contact(s):\n$listText"
            }
            val actions = buildList {
                if (phone.isNotBlank()) {
                    add(OieSuggestedAction("Call ${top.name}", OieActionType.CALL_CONTACT, targetNumber = phone, title = top.name))
                    add(OieSuggestedAction("SMS ${top.name}", OieActionType.OPEN_SMS_THREAD, address = phone, title = top.name))
                }
            }
            return reply to actions
        }

        // 7. General overview fallback using real state
        val summaryBits = buildList {
            ctx.lastCall?.let { add("Last call: ${it.name ?: it.number} (${callTypeLabel(it.type)})") }
            add("Today's missed calls: ${ctx.todayMissedCalls.size}")
            add("Unread SMS threads: ${ctx.unreadSmsThreads.size}")
            if (ctx.monthTxCount > 0) add("Month spend: ₹${FinanceLedgerRepository.formatBalance(ctx.monthUpiSpend)}")
        }.joinToString(" · ")

        val reply = if (isHinglishOrHindi) {
            "Abhi ka snapshot: $summaryBits.\nAap pooch sakte hain: *\"Last call kiska tha?\"*, *\"Aaj ke missed calls\"*, *\"Iss mahine UPI kharch\"*, ya kisi contact ko call/message karne ke liye kahen."
        } else {
            "Current overview: $summaryBits.\nTry asking: *\"Who called last?\"*, *\"Show missed calls today\"*, *\"This month UPI spend\"*, or *\"Summarize unread messages\"*."
        }
        return reply to emptyList()
    }

    fun executeAction(
        context: Context,
        action: OieSuggestedAction,
        onNavigateToSmsThread: (threadId: Long, address: String, title: String?) -> Unit,
        onOpenFinance: () -> Unit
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

    private fun extractSearchTokens(query: String): List<String> {
        val stopWords = setOf(
            "call", "sms", "message", "number", "phone", "last", "missed", "today", "month",
            "upi", "spend", "expense", "balance", "summarize", "unread", "show", "find",
            "kiska", "tha", "aaj", "ke", "ka", "ki", "ko", "karo", "batao", "dikhao", "se",
            "kitna", "kharch", "hua", "iss", "mahine", "who", "what", "when", "me", "the", "a"
        )
        return query.lowercase(Locale.ROOT)
            .split(Regex("[^a-z0-9\\u0900-\\u097F]+"))
            .filter { it.length >= 2 && it !in stopWords }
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
