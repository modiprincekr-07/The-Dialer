package com.modiprincekr.thedialer.ai.core

import android.content.Context
import com.modiprincekr.thedialer.ai.OieActionType
import com.modiprincekr.thedialer.ai.OieAiActionEngine
import com.modiprincekr.thedialer.ai.OieAiAgentExecutor
import com.modiprincekr.thedialer.ai.OieSuggestedAction
import com.modiprincekr.thedialer.ai.engines.AudioEngine
import com.modiprincekr.thedialer.ai.engines.CallEngine
import com.modiprincekr.thedialer.ai.engines.ContactEngine
import com.modiprincekr.thedialer.ai.engines.FinanceEngine
import com.modiprincekr.thedialer.ai.engines.MemoryEngine
import com.modiprincekr.thedialer.ai.engines.PrivacyEngine
import com.modiprincekr.thedialer.ai.engines.ScheduleEngine
import com.modiprincekr.thedialer.ai.engines.SmsEngine
import com.modiprincekr.thedialer.ai.scheduling.NaturalLanguageTimeParser
import com.modiprincekr.thedialer.ai.scheduling.ParsedScheduleResult
import com.modiprincekr.thedialer.ai.scheduling.ScheduledTaskRepository
import com.modiprincekr.thedialer.ai.scheduling.TaskRecurrence
import com.modiprincekr.thedialer.controller.util.FinanceLedgerRepository
import com.modiprincekr.thedialer.modal.data.SmsFilterTab
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Deterministic dispatcher routing every validated tool strictly to the 8 `ai.engines` modules.
 * Records all state mutations + post-execution verification notes into [ActionHistoryStore].
 */
object ToolExecutor {

    suspend fun execute(
        context: Context,
        request: ToolCallRequest,
        modelLabel: String? = null,
        existingPendingHistoryId: String? = null
    ): ExecutionResult {
        val appCtx = context.applicationContext
        val spec = ToolRegistry.find(request.toolName)
            ?: return ExecutionResult.Error("Action unavailable.")
        val rawQuery = request.args["rawQuery"].orEmpty()
        val langTag = request.langTag.ifBlank {
            OieAiActionEngine.resolveEffectiveLanguageTag(appCtx, rawQuery)
        }

        return when (spec.name) {
            "memory.save" -> {
                val learned = MemoryEngine.learnFromChatSuspend(appCtx, rawQuery, langTag)
                if (learned != null) {
                    val hist = ActionHistoryStore.recordSuspending(
                        context = appCtx,
                        toolName = spec.name,
                        title = "Saved Memory",
                        summary = learned,
                        status = ActionStatus.COMPLETED,
                        verificationNote = "Persisted to Room AI database",
                        idempotencyKey = request.idempotencyKey
                    )
                    ExecutionResult.ActionExecuted(
                        text = learned,
                        historyEntry = hist,
                        modelUsedLabel = "Memory Saved"
                    )
                } else {
                    ExecutionResult.Denied("Could not extract a memory statement to save.")
                }
            }

            "memory.query" -> {
                val targetQuery = rawQuery.ifBlank {
                    request.args["subject"].orEmpty().let { "$it birthday" }
                }
                val reply = MemoryEngine.answerBirthdayQuery(appCtx, targetQuery, langTag)
                    ?: "No matching saved memory or birthday was found."
                ExecutionResult.Reply(text = reply, modelUsedLabel = "Memory & Events")
            }

            "memory.recall" -> {
                val targetQuery = rawQuery.ifBlank { request.args["query"].orEmpty() }
                val reply = MemoryEngine.answerRecallQuery(appCtx, targetQuery, langTag)
                ExecutionResult.Reply(text = reply, modelUsedLabel = "Long-Term Memory")
            }

            "contact.search" -> {
                val q = request.args["query"].orEmpty().ifBlank { rawQuery }
                val hits = ContactEngine.search(appCtx, q, limit = 5)
                if (hits.isEmpty()) {
                    return ExecutionResult.Reply(
                        text = "No matching visible contacts found for \"$q\".",
                        modelUsedLabel = modelLabel ?: "Contacts"
                    )
                }
                val lines = hits.take(4).joinToString("\n") { c ->
                    "• ${c.name} — ${c.phoneNumbers.firstOrNull() ?: "No number"}"
                }
                val top = hits.first()
                val phone = top.phoneNumbers.firstOrNull().orEmpty()
                val actions = buildList {
                    if (phone.isNotBlank()) {
                        add(OieSuggestedAction("Call ${top.name}", OieActionType.CALL_CONTACT, targetNumber = phone, title = top.name))
                        add(OieSuggestedAction("SMS ${top.name}", OieActionType.OPEN_SMS_THREAD, address = phone, title = top.name))
                    }
                }
                ExecutionResult.Reply(
                    text = "Matching contacts:\n$lines",
                    actions = actions,
                    modelUsedLabel = modelLabel ?: "Contacts"
                )
            }

            "contact.find_duplicates" -> {
                val dups = ContactEngine.findDuplicates(appCtx)
                val reply = if (dups.isEmpty()) {
                    "No duplicate contacts were found in your visible phonebook."
                } else {
                    val lines = dups.take(4).joinToString("\n") { g ->
                        "• ${g.contacts.joinToString(" / ") { it.name }} (${g.reason})"
                    }
                    "Found ${dups.size} potential duplicate contact group(s):\n$lines"
                }
                ExecutionResult.Reply(text = reply, modelUsedLabel = "Contacts")
            }

            "contact.merge_preview" -> {
                val preview = ContactEngine.previewMerge(appCtx, request.args["query"].orEmpty())
                val reply = if (preview == null) {
                    "No duplicate contacts are available to merge right now."
                } else {
                    "Merge preview (non-destructive):\n• Primary: ${preview.primary.name}\n• Merging: ${preview.duplicates.joinToString { it.name }}\n• Combined numbers: ${preview.mergedContact.phoneNumbers.joinToString()}"
                }
                ExecutionResult.Reply(text = reply, modelUsedLabel = "Contacts")
            }

            "contact.create" -> {
                val res = ContactEngine.createContact(
                    context = appCtx,
                    name = request.args["name"].orEmpty(),
                    phone = request.args["phone"].orEmpty(),
                    email = request.args["email"]
                )
                recordAndReturnMutation(appCtx, spec.name, "Create Contact", res.summary, res.success, res.verificationNote, request.idempotencyKey, res.undoSnapshotJson, existingPendingHistoryId)
            }

            "contact.edit" -> {
                val res = ContactEngine.editContact(
                    context = appCtx,
                    contactId = request.args["resolvedContactId"].orEmpty(),
                    newName = request.args["newName"],
                    newPhone = request.args["newPhone"],
                    newNote = request.args["newNote"]
                )
                recordAndReturnMutation(appCtx, spec.name, "Edit Contact", res.summary, res.success, res.verificationNote, request.idempotencyKey, res.undoSnapshotJson, existingPendingHistoryId)
            }

            "contact.delete" -> {
                val res = ContactEngine.deleteContact(appCtx, request.args["resolvedContactId"].orEmpty())
                recordAndReturnMutation(appCtx, spec.name, "Delete Contact", res.summary, res.success, res.verificationNote, request.idempotencyKey, res.undoSnapshotJson, existingPendingHistoryId)
            }

            "call.last" -> {
                val last = CallEngine.getLastCall(appCtx)
                if (last == null) {
                    return ExecutionResult.Reply(
                        text = when (langTag) {
                            "hi" -> "आपके कॉल लॉग में अभी कोई हाल की कॉल नहीं मिली।"
                            "hinglish" -> "Abhi aapke call log mein koi recent call nahi mili."
                            else -> "There are no recent visible calls recorded yet."
                        },
                        modelUsedLabel = "Calls"
                    )
                }
                val who = last.name?.takeIf { it.isNotBlank() } ?: last.number.ifBlank { "Unknown" }
                val timeStr = formatTime(last.date)
                val kind = buildString {
                    append(CallEngine.formatTypeLabel(last.type))
                    if (last.isWhatsApp) append(" WhatsApp")
                    if (last.isWifiCall) append(" (Wi-Fi)")
                }
                val durStr = formatDuration(last.duration)
                val reply = when (langTag) {
                    "hi" -> "आपकी आखिरी कॉल $who (${last.number}) के साथ $kind थी — समय $timeStr ($durStr)।"
                    "hinglish" -> "Aapki last call $who (${last.number}) ke saath $kind thi, $timeStr par ($durStr)."
                    else -> "Your last call was $kind with $who (${last.number}) at $timeStr ($durStr)."
                }
                val actions = buildList {
                    if (last.number.isNotBlank()) {
                        add(OieSuggestedAction("Call $who", OieActionType.CALL_CONTACT, targetNumber = last.number, title = who))
                        add(OieSuggestedAction("Message $who", OieActionType.OPEN_SMS_THREAD, address = last.number, title = who))
                    }
                }
                ExecutionResult.Reply(text = reply, actions = actions, modelUsedLabel = "Calls")
            }

            "call.history" -> {
                val target = request.args["resolvedName"]?.ifBlank { request.args["target"] } ?: request.args["target"]
                val number = request.args["resolvedNumber"]
                val history = CallEngine.getCallHistoryWithTarget(appCtx, target, number, limit = 5)
                if (history.isEmpty()) {
                    val label = target ?: "that contact"
                    return ExecutionResult.Reply(
                        text = when (langTag) {
                            "hi" -> "$label के साथ हाल में कोई कॉल इतिहास नहीं मिला।"
                            "hinglish" -> "$label ke saath koi recent call history nahi mili."
                            else -> "No recent call history was found with $label."
                        },
                        modelUsedLabel = "Calls"
                    )
                }
                val top = history.first()
                val label = top.name?.takeIf { it.isNotBlank() } ?: target ?: top.number
                val lines = history.take(3).joinToString("\n") { c ->
                    "• ${CallEngine.formatTypeLabel(c.type)}${if (c.isWifiCall) " (Wi-Fi)" else ""} at ${formatTime(c.date)} (${formatDuration(c.duration)})"
                }
                val reply = when (langTag) {
                    "hi" -> "$label के साथ आखिरी कॉल:\n$lines"
                    "hinglish" -> "$label ke saath recent calls:\n$lines"
                    else -> "Recent calls with $label:\n$lines"
                }
                val actions = buildList {
                    if (top.number.isNotBlank()) {
                        add(OieSuggestedAction("Call $label", OieActionType.CALL_CONTACT, targetNumber = top.number, title = label))
                        add(OieSuggestedAction("SMS $label", OieActionType.OPEN_SMS_THREAD, address = top.number, title = label))
                    }
                }
                ExecutionResult.Reply(text = reply, actions = actions, modelUsedLabel = "Calls")
            }

            "call.missed" -> {
                val missed = CallEngine.getTodayMissedCalls(appCtx)
                if (missed.isEmpty()) {
                    return ExecutionResult.Reply(
                        text = when (langTag) {
                            "hi" -> "आज आपकी कोई भी मिस्ड कॉल नहीं आई है।"
                            "hinglish" -> "Aaj aapki koi bhi missed call nahi aayi hai."
                            else -> "You have no missed calls today."
                        },
                        modelUsedLabel = "Calls"
                    )
                }
                val listStr = missed.take(5).joinToString("\n") { m ->
                    val who = m.name?.takeIf { it.isNotBlank() } ?: m.number
                    "• $who (${SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(m.date))})"
                }
                val actions = missed.distinctBy { it.number }.take(2).map { m ->
                    val label = m.name?.takeIf { it.isNotBlank() } ?: m.number
                    OieSuggestedAction("Call back $label", OieActionType.CALL_CONTACT, targetNumber = m.number, title = label)
                }
                ExecutionResult.Reply(
                    text = "Today's missed calls (${missed.size}):\n$listStr",
                    actions = actions,
                    modelUsedLabel = "Calls"
                )
            }

            "call.place" -> {
                val phone = request.args["resolvedNumber"].orEmpty()
                val name = request.args["resolvedName"].orEmpty().ifBlank { phone }
                val isWa = request.args["channel"].equals("whatsapp", ignoreCase = true)
                val isVideo = request.args["video"].equals("true", ignoreCase = true)
                val res = CallEngine.placeCall(appCtx, phone, name, isWa, isVideo, langTag)
                val actions = buildList {
                    if (isWa) {
                        add(OieSuggestedAction("Dial Phone Instead", OieActionType.CALL_CONTACT, targetNumber = phone, title = name))
                    } else {
                        add(OieSuggestedAction("SMS $name", OieActionType.OPEN_SMS_THREAD, address = phone, title = name))
                    }
                }
                recordAndReturnMutation(
                    appCtx, spec.name, "Call $name", res.replyText, res.launched, res.verificationNote,
                    request.idempotencyKey, null, existingPendingHistoryId, actions
                )
            }

            "sms.search" -> {
                val q = request.args["query"].orEmpty().ifBlank { rawQuery }
                val hits = SmsEngine.searchMessages(appCtx, q, limit = 5)
                val reply = if (hits.isEmpty()) {
                    "No matching visible SMS conversations found for \"$q\"."
                } else {
                    "Matching SMS threads:\n" + hits.take(4).joinToString("\n") { c ->
                        "• ${c.contactName ?: c.address}: ${c.snippet.replace('\n', ' ').take(75)}"
                    }
                }
                ExecutionResult.Reply(text = reply, modelUsedLabel = "Messages")
            }

            "sms.find_otp" -> {
                val otp = SmsEngine.findLatestOtp(appCtx, request.args["sender"])
                val reply = if (otp == null) {
                    "No recent verification OTP SMS was found."
                } else {
                    "Latest OTP from ${otp.sender} (${formatTime(otp.timestamp)}): ${otp.code}"
                }
                ExecutionResult.Reply(text = reply, modelUsedLabel = "Messages • OTP")
            }

            "sms.conversation" -> {
                val target = request.args["resolvedName"]?.ifBlank { request.args["target"] } ?: request.args["target"]
                val number = request.args["resolvedNumber"]
                if (!target.isNullOrBlank() || !number.isNullOrBlank()) {
                    val latestSms = SmsEngine.getLatestSmsForContact(appCtx, target, number)
                    val label = target?.takeIf { it.isNotBlank() } ?: number.orEmpty()
                    if (latestSms == null) {
                        return ExecutionResult.Reply(
                            text = when (langTag) {
                                "hi" -> "$label के साथ कोई SMS इतिहास नहीं मिला।"
                                "hinglish" -> "$label ke saath koi SMS thread nahi mila."
                                else -> "No SMS conversation was found with $label."
                            },
                            modelUsedLabel = "Messages"
                        )
                    }
                    val dirLabel = if (latestSms.isIncoming) "received from" else "sent to"
                    val timeStr = formatTime(latestSms.timestamp)
                    val reply = when (langTag) {
                        "hi" -> "${latestSms.displayName} से आखिरी SMS $timeStr पर ${if (latestSms.isIncoming) "आया" else "भेजा गया"} था: \"${latestSms.sanitizedSnippet}\""
                        "hinglish" -> "${latestSms.displayName} ka last SMS $timeStr par ${if (latestSms.isIncoming) "aaya" else "bheja gaya"} tha: \"${latestSms.sanitizedSnippet}\""
                        else -> "Last SMS $dirLabel ${latestSms.displayName} was at $timeStr: \"${latestSms.sanitizedSnippet}\""
                    }
                    return ExecutionResult.Reply(
                        text = reply,
                        actions = listOf(
                            OieSuggestedAction(
                                label = "Open Chat",
                                type = OieActionType.OPEN_SMS_THREAD,
                                threadId = latestSms.threadId,
                                address = latestSms.address,
                                title = latestSms.displayName
                            )
                        ),
                        modelUsedLabel = "Messages"
                    )
                }

                val unread = SmsEngine.getUnreadThreads(appCtx)
                if (unread.isEmpty()) {
                    val latest = SmsEngine.getVisibleConversations(appCtx).firstOrNull()
                    val extra = latest?.let { "\nLatest thread: ${it.contactName ?: it.address} — \"${it.snippet.take(75)}\"" }.orEmpty()
                    return ExecutionResult.Reply(text = "You have no unread messages right now.$extra", modelUsedLabel = "Messages")
                }
                val bullets = unread.take(4).joinToString("\n") { s ->
                    "• ${s.contactName ?: s.address}: ${s.snippet.replace('\n', ' ').take(90)}"
                }
                val actions = unread.take(2).map { s ->
                    OieSuggestedAction(
                        label = "Open ${s.contactName ?: s.address}",
                        type = OieActionType.OPEN_SMS_THREAD,
                        threadId = s.threadId,
                        address = s.address,
                        title = s.contactName
                    )
                }
                ExecutionResult.Reply(
                    text = "You have ${unread.size} unread SMS thread(s):\n$bullets",
                    actions = actions,
                    modelUsedLabel = "Messages"
                )
            }

            "sms.correct_category" -> {
                val tid = request.args["threadId"]?.toLongOrNull() ?: 0L
                val addr = request.args["address"].orEmpty()
                val cat = SmsFilterTab.fromId(request.args["category"].orEmpty())
                val (ok, undo) = SmsEngine.correctCategory(appCtx, tid, addr, cat)
                recordAndReturnMutation(
                    appCtx, spec.name, "SMS Category -> ${cat.displayName}",
                    if (ok) "Updated SMS category to ${cat.displayName}." else "Could not update category.",
                    ok, if (ok) "Saved category override" else "Invalid thread ID",
                    request.idempotencyKey, undo, existingPendingHistoryId
                )
            }

            "sms.send" -> {
                val phone = request.args["resolvedNumber"].orEmpty()
                val name = request.args["resolvedName"].orEmpty().ifBlank { phone }
                val msgBody = request.args["message"].orEmpty()
                val subId = SmsEngine.resolvePreferredSimSubId(appCtx, request.args["simSlot"])
                val res = SmsEngine.sendSms(appCtx, phone, name, msgBody, subId, request.idempotencyKey, langTag)
                val openAction = listOf(
                    OieSuggestedAction("Open Chat", OieActionType.OPEN_SMS_THREAD, threadId = res.threadId, address = phone, title = name)
                )
                recordAndReturnMutation(
                    appCtx, spec.name, "SMS to $name", res.replyText, res.success, res.verificationNote,
                    request.idempotencyKey, null, existingPendingHistoryId, openAction,
                    pendingSmsThread = if (res.openedThreadOnly) Triple(res.threadId, phone, name) else null
                )
            }

            "finance.summary" -> {
                val summary = FinanceEngine.getMonthlySummary(appCtx)
                val debits = FinanceLedgerRepository.formatBalance(summary.recordedDebits)
                val credits = FinanceLedgerRepository.formatBalance(summary.recordedCredits)
                val calcNote = summary.appCalculatedBalance?.let {
                    "\n• App-calculated passbook balance (not a live bank query): ₹${FinanceLedgerRepository.formatBalance(it)}"
                }.orEmpty()
                val smsHint = summary.smsAvailableBalanceHint?.let {
                    "\n• Last SMS available-balance note: ₹${FinanceLedgerRepository.formatBalance(it)}"
                }.orEmpty()
                val reply = if (summary.transactionCount == 0) {
                    "No recorded bank/UPI SMS transactions were detected this month.$calcNote$smsHint"
                } else {
                    "Recorded transactions this month (${summary.transactionCount} alerts):\n• Debits: ₹$debits\n• Credits: ₹$credits$calcNote$smsHint"
                }
                ExecutionResult.Reply(
                    text = reply,
                    actions = listOf(OieSuggestedAction("Open Finance Passbook", OieActionType.OPEN_FINANCE)),
                    modelUsedLabel = "Finance Passbook"
                )
            }

            "finance.transactions" -> {
                val txs = FinanceEngine.getMonthlyTransactions(appCtx, request.args["query"])
                val reply = if (txs.isEmpty()) {
                    "No matching recorded transactions found this month."
                } else {
                    "Recent recorded transactions:\n" + txs.take(5).joinToString("\n") { tx ->
                        val sign = if (tx.isDebit) "-" else "+"
                        val m = tx.merchantOrNote.ifBlank { tx.accountLabel }
                        "• $sign₹${FinanceLedgerRepository.formatBalance(tx.amount)} $m (${tx.spendCategory ?: "Other"}, ${formatTime(tx.timestamp)})"
                    }
                }
                ExecutionResult.Reply(
                    text = reply,
                    actions = listOf(OieSuggestedAction("Open Finance Passbook", OieActionType.OPEN_FINANCE)),
                    modelUsedLabel = "Finance Passbook"
                )
            }

            "finance.recharge_history" -> {
                val recharges = FinanceEngine.getRechargeHistory(appCtx)
                val reply = if (recharges.isEmpty()) {
                    "No telecom/DTH recharge confirmation SMS records were found in the last 90 days."
                } else {
                    val latest = recharges.first()
                    val amtTxt = latest.amount?.let { "₹${FinanceLedgerRepository.formatBalance(it)}" } ?: "Amount not specified"
                    val dateTxt = formatTime(latest.timestamp)
                    val benefitTxt = latest.benefitSummary?.let { " · $it" }.orEmpty()
                    val txnTxt = latest.referenceId?.let { " · Txn $it" }.orEmpty()
                    val listSuffix = if (recharges.size > 1) {
                        "\n\nEarlier (${recharges.size - 1} more): " + recharges.drop(1).take(3).joinToString("; ") { r ->
                            "${r.operatorName} ${r.amount?.let { "₹${FinanceLedgerRepository.formatBalance(it)}" } ?: ""} (${SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(r.timestamp))})"
                        }
                    } else ""
                    "Last recharge: ${latest.operatorName} ($amtTxt$benefitTxt$txnTxt) on $dateTxt.\n• Validity: ${latest.validityStatusText}$listSuffix"
                }
                ExecutionResult.Reply(text = reply, modelUsedLabel = "Recharge Records")
            }

            "finance.correct_transaction" -> {
                val txId = request.args["txId"].orEmpty()
                val cat = request.args["category"]
                val amt = request.args["amount"]?.toDoubleOrNull()
                val (ok, undo) = FinanceEngine.correctTransaction(appCtx, txId, cat, amt)
                recordAndReturnMutation(
                    appCtx, spec.name, "Correct Finance Entry",
                    if (ok) "Updated transaction categorization." else "Transaction entry could not be updated.",
                    ok, if (ok) "Saved to Finance correction log" else "Invalid tx ID",
                    request.idempotencyKey, undo, existingPendingHistoryId
                )
            }

            "privacy.status" -> {
                val status = PrivacyEngine.getStatus(appCtx)
                val reply = buildString {
                    appendLine("Privacy Status:")
                    appendLine("• Ghost Mode: ${if (status.ghostModeOn) "ON" else "OFF"}")
                    appendLine("• Global Spam Protection: ${if (status.spamProtectionEnabled) "ON (${status.spamMode})" else "OFF"}")
                    appendLine("• Silence Unknown Callers: ${if (status.silenceUnknownEnabled) "ON" else "OFF"}")
                    appendLine("• Blocked Numbers: ${status.blockedCount}")
                    appendLine("• Hidden Contacts AI Lock: ${if (status.hiddenContactsAccessUnlocked) "Unlocked" else "Locked"}")
                    append(status.ghostLimitationNote)
                }.trim()
                ExecutionResult.Reply(
                    text = reply,
                    actions = listOf(OieSuggestedAction("Open Ghost Mode", OieActionType.NAVIGATE_SCREEN, screenRoute = OieAiAgentExecutor.ROUTE_GHOST_MODE)),
                    modelUsedLabel = "Privacy"
                )
            }

            "privacy.hidden_access_check" -> {
                val (unlocked, msg) = PrivacyEngine.checkHiddenContactsAccess()
                ExecutionResult.Reply(text = msg, modelUsedLabel = if (unlocked) "Privacy Unlocked" else "Privacy Guard")
            }

            "privacy.toggle_ghost" -> {
                val enable = request.args["enabled"].equals("true", ignoreCase = true)
                val res = PrivacyEngine.toggleGhostMode(appCtx, enable, langTag)
                recordAndReturnMutation(
                    appCtx, spec.name, "Ghost Mode", res.summary, res.success, res.verificationNote,
                    request.idempotencyKey, res.undoPayload, existingPendingHistoryId,
                    listOf(OieSuggestedAction("Open Ghost Mode", OieActionType.NAVIGATE_SCREEN, screenRoute = OieAiAgentExecutor.ROUTE_GHOST_MODE))
                )
            }

            "privacy.block_number" -> {
                val wantsUnblock = request.args["action"].equals("unblock", ignoreCase = true)
                val explicitNum = request.args["resolvedNumber"]?.takeIf { it.isNotBlank() }
                val (num, label) = if (explicitNum != null) {
                    explicitNum to (request.args["resolvedName"] ?: explicitNum)
                } else {
                    val last = CallEngine.getLastCall(appCtx)
                    val n = last?.number?.takeIf { it.isNotBlank() && !it.equals("Unknown", ignoreCase = true) }
                        ?: return ExecutionResult.Denied("No valid recent caller number was found.")
                    n to (last.name?.takeIf { it.isNotBlank() } ?: n)
                }
                val res = PrivacyEngine.blockOrUnblockNumber(appCtx, num, label, block = !wantsUnblock)
                recordAndReturnMutation(
                    appCtx, spec.name, if (wantsUnblock) "Unblock $label" else "Block $label",
                    res.summary, res.success, res.verificationNote, request.idempotencyKey, res.undoPayload, existingPendingHistoryId,
                    listOf(OieSuggestedAction("Blocked List", OieActionType.NAVIGATE_SCREEN, screenRoute = OieAiAgentExecutor.ROUTE_BLOCKED_NUMBERS))
                )
            }

            "toggle_setting" -> {
                val setting = request.args["setting"].orEmpty()
                val enable = request.args["enabled"].equals("true", ignoreCase = true)
                val res = PrivacyEngine.toggleSetting(appCtx, setting, enable)
                recordAndReturnMutation(
                    appCtx, spec.name, "Privacy Setting", res.summary, res.success, res.verificationNote,
                    request.idempotencyKey, res.undoPayload, existingPendingHistoryId
                )
            }

            "schedule.create" -> {
                val parsed = ScheduleEngine.parseNaturalSchedule(appCtx, rawQuery, langTag)
                val overrideTriggerMs = request.args["overrideTriggerMs"]?.toLongOrNull()
                val overrideHm = request.args["overrideHourMinute"].orEmpty().split(":")
                val draft = when (parsed) {
                    is ParsedScheduleResult.Success -> parsed.draft
                    is ParsedScheduleResult.NeedsClarification -> parsed.partialDraft.copy(
                        triggerAtMillis = overrideTriggerMs ?: parsed.partialDraft.triggerAtMillis,
                        localHour = overrideHm.getOrNull(0)?.toIntOrNull() ?: parsed.partialDraft.localHour,
                        localMinute = overrideHm.getOrNull(1)?.toIntOrNull() ?: parsed.partialDraft.localMinute
                    )
                    is ParsedScheduleResult.MissingTaskTitle -> {
                        return ExecutionResult.Error(parsed.question)
                    }
                }
                val res = ScheduleEngine.createAiScheduledTask(
                    context = appCtx,
                    draft = draft,
                    idempotencyKey = request.idempotencyKey,
                    targetContactId = request.args["resolvedContactId"]?.takeUnless { it == "TIME_CLARIFY" },
                    targetContactName = request.args["resolvedName"] ?: draft.targetHint,
                    targetPhoneNumber = request.args["resolvedNumber"],
                    langTag = langTag
                )
                recordAndReturnMutation(
                    appCtx, spec.name, draft.title.ifBlank { "Scheduled Reminder" }, res.summary, res.success, res.verificationNote,
                    request.idempotencyKey, res.undoPayload, existingPendingHistoryId,
                    actions = listOf(
                        OieSuggestedAction(
                            label = "View Scheduled Tasks",
                            type = OieActionType.NAVIGATE_SCREEN,
                            screenRoute = "oie_scheduled_tasks"
                        )
                    )
                )
            }

            "schedule.cancel" -> {
                val taskId = request.args["taskId"].orEmpty()
                val res = ScheduleEngine.cancelAiTask(appCtx, taskId, langTag)
                recordAndReturnMutation(
                    appCtx, spec.name, "Cancel Reminder", res.summary, res.success, res.verificationNote,
                    request.idempotencyKey, res.undoPayload, existingPendingHistoryId
                )
            }

            "schedule.complete" -> {
                val taskId = request.args["taskId"].orEmpty()
                val res = ScheduleEngine.completeAiTask(appCtx, taskId, langTag)
                recordAndReturnMutation(
                    appCtx, spec.name, "Complete Reminder", res.summary, res.success, res.verificationNote,
                    request.idempotencyKey, null, existingPendingHistoryId
                )
            }

            "schedule.update" -> {
                val taskId = request.args["taskId"].orEmpty()
                val parsed = NaturalLanguageTimeParser.parse(rawQuery, langTag)
                val nextMs = when (parsed) {
                    is ParsedScheduleResult.Success -> parsed.draft.triggerAtMillis
                    is ParsedScheduleResult.NeedsClarification -> parsed.options.firstOrNull()?.triggerAtMillis
                    is ParsedScheduleResult.MissingTaskTitle -> null
                }
                if (nextMs == null) {
                    return ExecutionResult.Error("Please specify the new date or time for that reminder.")
                }
                val h = if (parsed is ParsedScheduleResult.Success) parsed.draft.localHour else 9
                val m = if (parsed is ParsedScheduleResult.Success) parsed.draft.localMinute else 0
                val res = ScheduleEngine.updateAiTaskTime(appCtx, taskId, nextMs, h, m, langTag)
                recordAndReturnMutation(
                    appCtx, spec.name, "Reschedule Reminder", res.summary, res.success, res.verificationNote,
                    request.idempotencyKey, null, existingPendingHistoryId
                )
            }

            "schedule.fake_call" -> {
                val caller = request.args["caller"].orEmpty().ifBlank { "Boss" }
                val delayMs = request.args["delayMs"]?.toLongOrNull() ?: 60_000L
                val res = ScheduleEngine.scheduleFakeCall(appCtx, caller, delayMs)
                recordAndReturnMutation(
                    appCtx, spec.name, "Fake Call ($caller)", res.summary, res.success, res.verificationNote,
                    request.idempotencyKey, res.undoPayload, existingPendingHistoryId,
                    listOf(OieSuggestedAction("Fake Calls", OieActionType.OPEN_FAKE_CALL))
                )
            }

            "schedule.sms" -> {
                val phone = request.args["resolvedNumber"].orEmpty()
                val name = request.args["resolvedName"].orEmpty().ifBlank { phone }
                val body = request.args["message"].orEmpty()
                val delayMs = request.args["delayMs"]?.toLongOrNull() ?: 600_000L
                val tid = runCatching { android.provider.Telephony.Threads.getOrCreateThreadId(appCtx, phone) }.getOrDefault(-1L)
                val res = ScheduleEngine.scheduleSms(appCtx, tid, phone, name, body, System.currentTimeMillis() + delayMs)
                recordAndReturnMutation(
                    appCtx, spec.name, "Schedule SMS ($name)", res.summary, res.success, res.verificationNote,
                    request.idempotencyKey, res.undoPayload, existingPendingHistoryId
                )
            }

            "schedule.list" -> {
                val ov = ScheduleEngine.listUpcomingTasksSuspend(appCtx)
                val lines = buildList {
                    ov.aiTasks.forEach { t ->
                        val titleTxt = if (t.isHiddenTarget) "Private Reminder" else t.title
                        val recTxt = if (t.recurrenceEnum() != TaskRecurrence.NONE) " • ${t.recurrenceEnum().label}" else ""
                        add("• $titleTxt — ${formatTime(t.triggerAtMillis)}$recTxt (${t.statusEnum().label})")
                    }
                    ov.fakeCalls.forEach { add("• Fake Call: ${it.displayName} (${"%02d:%02d".format(it.hour, it.minute)})") }
                    ov.scheduledSms.forEach { add("• Legacy Scheduled SMS to ${it.address} at ${formatTime(it.scheduledTime)}") }
                }
                val reply = if (lines.isEmpty()) {
                    "No upcoming reminders, fake calls, or scheduled SMS entries."
                } else {
                    "Upcoming Schedules (${lines.size}):\n" + lines.joinToString("\n")
                }
                ExecutionResult.Reply(
                    text = reply,
                    actions = listOf(
                        OieSuggestedAction(
                            label = "Manage Schedules",
                            type = OieActionType.NAVIGATE_SCREEN,
                            screenRoute = "oie_scheduled_tasks"
                        )
                    ),
                    modelUsedLabel = "Schedule"
                )
            }

            "save_note" -> {
                val res = AudioEngine.saveNote(appCtx, request.args["body"].orEmpty())
                recordAndReturnMutation(
                    appCtx, spec.name, "Save Note", res.summary, res.success, res.verificationNote,
                    request.idempotencyKey, res.undoPayload, existingPendingHistoryId,
                    listOf(OieSuggestedAction("Open Notes", OieActionType.OPEN_NOTES))
                )
            }

            "create_reminder" -> {
                val cleanTitle = rawQuery
                    .replace(Regex("""^(set\s+a?\s*reminder\s*(for|to)?|remind\s+me\s*(to)?)\s*""", RegexOption.IGNORE_CASE), "")
                    .trim().ifBlank { request.args["title"].orEmpty().ifBlank { "Dialer Reminder" } }
                ExecutionResult.Reply(
                    text = "Ready to create a calendar reminder for \"$cleanTitle\".",
                    actions = listOf(
                        OieSuggestedAction(
                            label = "Add Reminder",
                            type = OieActionType.SET_REMINDER,
                            title = cleanTitle,
                            subtitle = "Created via Oie Ai",
                            timestampMillis = System.currentTimeMillis() + TimeUnit.HOURS.toMillis(1)
                        )
                    ),
                    modelUsedLabel = "Schedule"
                )
            }

            "action.status" -> {
                ActionHistoryStore.ensureLoaded(appCtx)
                val targetFilter = request.args["target"]?.trim()?.takeIf { it.isNotBlank() }
                val pending = ConfirmationManager.pendingConfirmation.value
                if (pending != null && (targetFilter == null ||
                        pending.targetDisplay.contains(targetFilter, ignoreCase = true) ||
                        pending.summary.contains(targetFilter, ignoreCase = true))
                ) {
                    val reply = when (langTag) {
                        "hi" -> "अभी कोई SMS नहीं भेजा गया है — \"${pending.title}\" (${pending.summary}) के लिए आपका कन्फ़र्मेशन कार्ड इंतज़ार कर रहा है।"
                        "hinglish" -> "Abhi SMS nahi bheja gaya hai — \"${pending.title}\" (${pending.summary}) ke liye confirmation card approval ka wait kar raha hai."
                        else -> "Nothing has been sent yet — a confirmation card for \"${pending.title}\" (${pending.summary}) is waiting for your approval above."
                    }
                    return ExecutionResult.Reply(text = reply, modelUsedLabel = "Action Status")
                }

                val smsEntries = ActionHistoryStore.entries.value.filter { entry ->
                    entry.toolName == "sms.send" || entry.toolName == "schedule.sms"
                }
                val matchedEntry = if (targetFilter != null) {
                    smsEntries.firstOrNull {
                        it.title.contains(targetFilter, ignoreCase = true) ||
                            it.redactedSummary.contains(targetFilter, ignoreCase = true)
                    }
                } else {
                    smsEntries.firstOrNull()
                }
                val reply = when {
                    matchedEntry == null -> when (langTag) {
                        "hi" -> "कोई SMS नहीं भेजा गया था — पिछला अनुरोध निष्पादित नहीं हुआ।"
                        "hinglish" -> "Abhi tak koi SMS nahi bheja gaya hai — pichli request execute nahi hui."
                        else -> "No SMS was sent yet — your previous request didn't execute."
                    }
                    matchedEntry.status == ActionStatus.COMPLETED -> {
                        val t = formatTime(matchedEntry.timestamp)
                        when (langTag) {
                            "hi" -> "हाँ — ${matchedEntry.title} को $t पर पूरा किया गया (${matchedEntry.verificationNote})."
                            "hinglish" -> "Haan — ${matchedEntry.title} $t par send ho gaya (${matchedEntry.verificationNote})."
                            else -> "Yes — ${matchedEntry.title} was sent at $t (${matchedEntry.verificationNote})."
                        }
                    }
                    matchedEntry.status == ActionStatus.PENDING -> when (langTag) {
                        "hi" -> "${matchedEntry.title} अभी आपकी पुष्टि का इंतज़ार कर रहा है — अभी भेजा नहीं गया।"
                        "hinglish" -> "${matchedEntry.title} abhi confirmation ka wait kar raha hai — send nahi hua hai."
                        else -> "${matchedEntry.title} is still pending confirmation and was not sent yet."
                    }
                    matchedEntry.status == ActionStatus.CANCELLED -> when (langTag) {
                        "hi" -> "नहीं — ${matchedEntry.title} रद्द कर दिया गया था और भेजा नहीं गया।"
                        "hinglish" -> "Nahi — ${matchedEntry.title} cancel kar diya gaya tha, send nahi hua."
                        else -> "No — ${matchedEntry.title} was cancelled before sending."
                    }
                    else -> when (langTag) {
                        "hi" -> "नहीं — ${matchedEntry.title} सफल नहीं हुआ (${matchedEntry.verificationNote})."
                        "hinglish" -> "Nahi — ${matchedEntry.title} send nahi ho paaya (${matchedEntry.verificationNote})."
                        else -> "No — ${matchedEntry.title} did not succeed (${matchedEntry.verificationNote})."
                    }
                }
                ExecutionResult.Reply(text = reply, modelUsedLabel = "Action Status")
            }

            "open_screen" -> {
                val res = OieAiAgentExecutor.executeNavigationOnly(
                    rawQuery.ifBlank { "open ${request.args["route"].orEmpty()}" }, langTag
                )
                if (res != null) {
                    ExecutionResult.ActionExecuted(
                        text = res.reply,
                        actions = res.actions,
                        pendingScreenRoute = res.pendingScreenRoute,
                        modelUsedLabel = "Navigation"
                    )
                } else {
                    ExecutionResult.Error("Could not find that destination screen.")
                }
            }

            else -> ExecutionResult.Error("Unsupported request.")
        }
    }

    private suspend fun recordAndReturnMutation(
        appCtx: Context,
        toolName: String,
        title: String,
        summary: String,
        success: Boolean,
        verificationNote: String,
        idempotencyKey: String,
        undoPayload: String?,
        existingPendingHistoryId: String?,
        actions: List<OieSuggestedAction> = emptyList(),
        pendingSmsThread: Triple<Long, String, String?>? = null
    ): ExecutionResult {
        val status = if (success) ActionStatus.COMPLETED else ActionStatus.FAILED
        val hist = if (!existingPendingHistoryId.isNullOrBlank()) {
            ActionHistoryStore.updateStatus(
                context = appCtx,
                actionId = existingPendingHistoryId,
                newStatus = status,
                verificationNote = verificationNote,
                newSummary = summary,
                undoPayload = undoPayload
            )
            ActionHistoryStore.entries.value.firstOrNull { it.actionId == existingPendingHistoryId }
        } else {
            ActionHistoryStore.recordSuspending(
                context = appCtx,
                toolName = toolName,
                title = title,
                summary = summary,
                status = status,
                verificationNote = verificationNote,
                idempotencyKey = idempotencyKey,
                undoPayload = undoPayload
            )
        }
        return if (success) {
            ExecutionResult.ActionExecuted(
                text = summary,
                actions = actions,
                historyEntry = hist,
                pendingSmsThread = pendingSmsThread,
                modelUsedLabel = "Verified"
            )
        } else {
            ExecutionResult.Error("$summary ($verificationNote)")
        }
    }

    private fun formatTime(millis: Long): String =
        SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(millis))

    private fun formatDuration(sec: Long): String = when {
        sec <= 0L -> "0s"
        sec < 60L -> "${sec}s"
        else -> "${sec / 60L}m ${sec % 60L}s"
    }
}
