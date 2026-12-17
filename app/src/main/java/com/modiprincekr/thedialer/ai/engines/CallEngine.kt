package com.modiprincekr.thedialer.ai.engines

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.CallLog
import com.modiprincekr.thedialer.ai.OieAiMemoryManager
import com.modiprincekr.thedialer.ai.core.PermissionManager
import com.modiprincekr.thedialer.ai.security.HiddenContactGuard
import com.modiprincekr.thedialer.controller.util.makeCall
import com.modiprincekr.thedialer.controller.util.numbersLikelyMatch
import com.modiprincekr.thedialer.controller.util.startWhatsAppBusinessVideoCall
import com.modiprincekr.thedialer.controller.util.startWhatsAppBusinessVoiceCall
import com.modiprincekr.thedialer.controller.util.startWhatsAppVideoCall
import com.modiprincekr.thedialer.controller.util.startWhatsAppVoiceCall
import com.modiprincekr.thedialer.modal.data.CallLogEntry
import com.modiprincekr.thedialer.modal.`interface`.ICallLogRepository
import org.koin.core.context.GlobalContext
import java.util.Calendar
import java.util.Locale

data class CallPlacementResult(
    val launched: Boolean,
    val usedDialerOnly: Boolean,
    val verificationNote: String,
    val replyText: String
)

/**
 * Deterministic Call Engine wrapping [ICallLogRepository], [makeCall], and WhatsApp calls.
 * Filters hidden contacts via [HiddenContactGuard], resolves relationship aliases in history
 * lookups, and surfaces VoWiFi / SIM slot / WhatsApp call metadata.
 */
object CallEngine {

    private fun repo(): ICallLogRepository? =
        runCatching { GlobalContext.getOrNull()?.getOrNull<ICallLogRepository>() }.getOrNull()

    fun getRecentCalls(context: Context, limit: Int = 60): List<CallLogEntry> {
        val appCtx = context.applicationContext
        if (!PermissionManager.hasCallLogPermission(appCtx)) return emptyList()
        val raw = runCatching { repo()?.getCallLogs(limit = limit).orEmpty() }.getOrDefault(emptyList())
        return HiddenContactGuard.filterVisibleCallLogs(appCtx, raw)
    }

    fun getLastCall(context: Context): CallLogEntry? =
        getRecentCalls(context, limit = 10).firstOrNull()

    fun getTodayMissedCalls(context: Context): List<CallLogEntry> {
        val todayStart = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        return getRecentCalls(context, limit = 80).filter {
            it.date >= todayStart && it.type == CallLog.Calls.MISSED_TYPE
        }
    }

    fun getCallHistoryWithTarget(
        context: Context,
        targetQuery: String?,
        resolvedNumber: String? = null,
        limit: Int = 10
    ): List<CallLogEntry> {
        val logs = getRecentCalls(context, limit = 100)
        if (resolvedNumber.isNullOrBlank() && targetQuery.isNullOrBlank()) return logs.take(limit)

        val appCtx = context.applicationContext
        val normAlias = targetQuery?.takeIf { it.isNotBlank() }?.let {
            OieAiMemoryManager.normalizeRelationshipSubject(appCtx, it)
        }
        val queryTokens = listOfNotNull(targetQuery?.trim(), normAlias)
            .map { it.lowercase(Locale.ROOT) }
            .filter { it.length >= 2 }
            .distinct()

        return logs.filter { entry ->
            val numberMatch = !resolvedNumber.isNullOrBlank() &&
                numbersLikelyMatch(entry.number, resolvedNumber)
            val nameLower = (entry.name ?: "").lowercase(Locale.ROOT)
            val queryMatch = queryTokens.any { tok ->
                nameLower.contains(tok) || entry.number.contains(tok, ignoreCase = true)
            }
            numberMatch || queryMatch
        }.take(limit)
    }

    fun placeCall(
        context: Context,
        phone: String,
        displayName: String,
        isWhatsApp: Boolean = false,
        isVideo: Boolean = false,
        langTag: String = "en"
    ): CallPlacementResult {
        val appCtx = context.applicationContext
        if (HiddenContactGuard.isContactNameOrNumberHidden(appCtx, displayName, phone)) {
            return CallPlacementResult(
                launched = false,
                usedDialerOnly = false,
                verificationNote = "Blocked by Contacts Hider privacy gate",
                replyText = "This contact is protected by Contacts Hider."
            )
        }

        if (isWhatsApp) {
            var started = false
            Handler(Looper.getMainLooper()).post {
                started = runCatching {
                    if (isVideo) {
                        startWhatsAppVideoCall(appCtx, phone) || startWhatsAppBusinessVideoCall(appCtx, phone)
                    } else {
                        startWhatsAppVoiceCall(appCtx, phone) || startWhatsAppBusinessVoiceCall(appCtx, phone)
                    }
                }.getOrDefault(false)
            }
            val kindLabel = if (isVideo) "WhatsApp video call" else "WhatsApp call"
            val reply = when (langTag) {
                "hi" -> "$displayName ($phone) को $kindLabel लगाया जा रहा है।"
                "hinglish" -> "$displayName ($phone) ko $kindLabel lagaya ja raha hai."
                else -> "Starting $kindLabel with $displayName ($phone)."
            }
            return CallPlacementResult(
                launched = true,
                usedDialerOnly = false,
                verificationNote = "Dispatched $kindLabel intent for $displayName",
                replyText = reply
            )
        }

        val hasCallPerm = PermissionManager.hasCallPhonePermission(appCtx)
        var launchOk = true
        Handler(Looper.getMainLooper()).post {
            launchOk = runCatching {
                if (hasCallPerm) {
                    makeCall(appCtx, phone, null)
                } else {
                    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    appCtx.startActivity(dialIntent)
                }
                true
            }.getOrDefault(false)
        }

        val reply = when (langTag) {
            "hi" -> "$displayName ($phone) को कॉल किया जा रहा है।"
            "hinglish" -> "$displayName ($phone) ko call lagaya ja raha hai."
            else -> if (hasCallPerm) "Calling $displayName ($phone)..." else "Opening dialer for $displayName ($phone)."
        }
        return CallPlacementResult(
            launched = launchOk,
            usedDialerOnly = !hasCallPerm,
            verificationNote = if (hasCallPerm) "Telecom call placed to $phone" else "Opened dialer screen (CALL_PHONE not granted)",
            replyText = reply
        )
    }

    fun formatTypeLabel(type: Int): String = when (type) {
        CallLog.Calls.INCOMING_TYPE -> "Incoming"
        CallLog.Calls.OUTGOING_TYPE -> "Outgoing"
        CallLog.Calls.MISSED_TYPE -> "Missed"
        CallLog.Calls.REJECTED_TYPE -> "Rejected"
        CallLog.Calls.BLOCKED_TYPE -> "Blocked"
        else -> "Call"
    }
}
