package com.modiprincekr.thedialer.controller

import android.app.Notification
import android.app.Person
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.CallLog
import android.provider.ContactsContract
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.controller.util.WHATSAPP_PACKAGES
import com.modiprincekr.thedialer.controller.util.WhatsAppCallRepository
import com.modiprincekr.thedialer.modal.data.CallParticipant
import com.modiprincekr.thedialer.modal.data.WhatsAppCallRecord
import com.modiprincekr.thedialer.modal.data.formatGroupParticipantNames
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class WhatsAppCallListenerService : NotificationListenerService() {

    private data class CallSession(
        val key: String,
        val callerName: String,
        val isVideo: Boolean,
        val sourcePackage: String,
        val startTime: Long,
        var connectedTime: Long? = null,
        var callType: Int = CallLog.Calls.INCOMING_TYPE,
        var isMissed: Boolean = false,
        var participantNames: List<String> = emptyList()
    )

    private data class ContactInfo(
        val contactId: String?,
        val displayName: String,
        val phoneNumber: String?,
        val photoUri: String?
    )

    private data class NotificationSignature(
        val callerName: String,
        val isOngoing: Boolean,
        val callType: Int,
        val isVideo: Boolean,
        val isMissed: Boolean,
        val normalizedStateText: String,
        val actionSignature: String
    )

    companion object {
        private const val TAG = "WhatsAppCallListener"
        private const val EXTRA_CALL_TYPE_KEY = "android.callType"
        private const val EXTRA_CALL_PERSON_KEY = "android.callPerson"
        private const val EXTRA_CALL_IS_VIDEO_KEY = "android.callIsVideo"
        private const val CALL_TYPE_INCOMING = 1
        private const val CALL_TYPE_ONGOING = 2

        private val activeSessions = ConcurrentHashMap<String, CallSession>()
        private val activeBubbleCalls = ConcurrentHashMap<String, Pair<String, Boolean>>()
        private val lastNotificationSignatures = ConcurrentHashMap<String, NotificationSignature>()
        private val TIMER_TOKEN_REGEX = Regex("""\b\d{1,2}:\d{2}(?::\d{2})?\b""")

        fun requestRebindIfNeeded(context: Context) {
            try {
                val appContext = context.applicationContext
                val enabledPackages = NotificationManagerCompat.getEnabledListenerPackages(appContext)
                if (!enabledPackages.contains(appContext.packageName)) return
                requestRebind(ComponentName(appContext, WhatsAppCallListenerService::class.java))
            } catch (e: Exception) {
                Log.e(TAG, "Failed to request rebind for WhatsAppCallListenerService", e)
            }
        }
    }

    private fun stripTimerTokens(vararg parts: String): String {
        return parts.joinToString(" ")
            .replace(TIMER_TOKEN_REGEX, "")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .lowercase(Locale.ROOT)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        try {
            activeNotifications?.forEach { onNotificationPosted(it) }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to scan active notifications on listener connect", e)
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        lastNotificationSignatures.clear()
        if (activeBubbleCalls.isNotEmpty()) {
            activeBubbleCalls.clear()
            sendHideBubbleIntent()
        }
        requestRebindIfNeeded(applicationContext)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        val pkg = sbn.packageName ?: return
        if (pkg !in WHATSAPP_PACKAGES) return

        val prefs = PreferenceManager(applicationContext)
        val showWhatsAppCalls = prefs.getBoolean(PreferenceManager.KEY_SHOW_WHATSAPP_CALLS, false)
        val bubbleEnabled = prefs.isWhatsAppCallBubbleEnabled()
        if (!showWhatsAppCalls && !bubbleEnabled) return

        val notification = sbn.notification ?: return
        if (!isCallNotification(notification)) return

        val extras = notification.extras ?: return
        val rawTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim() ?: ""
        val rawText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim() ?: ""
        val rawSubText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim() ?: ""
        val personName = extractPersonName(extras)

        val actions = notification.actions ?: emptyArray()
        val actionTitles = actions.mapNotNull { it.title?.toString()?.trim()?.lowercase(Locale.ROOT) }
        val actionSignature = actionTitles.sorted().joinToString("|")

        val isMissed = isMissedCall(notification, rawTitle, rawText, actionTitles)
        val extractedParticipants = extractParticipantNames(extras, rawTitle, rawText, personName, rawSubText)
        val rawCallerName = extractCallerName(rawTitle, rawText, personName, rawSubText)
        val callerName = if (!isMissed) rawCallerName.ifBlank { "WhatsApp Call" } else rawCallerName
        if (callerName.isBlank()) return

        val isVideo = detectIsVideo(notification, rawTitle, rawText, rawSubText, notification.tickerText?.toString())
        val callType = getCallType(extras)
        val hasAnswerAction = actionTitles.any { it.contains("answer") }
        val isOngoing = !isMissed &&
            (sbn.isOngoing || (notification.flags and Notification.FLAG_ONGOING_EVENT != 0) || callType == CALL_TYPE_ONGOING) &&
            !hasAnswerAction

        val signature = NotificationSignature(
            callerName = callerName,
            isOngoing = isOngoing,
            callType = callType,
            isVideo = isVideo,
            isMissed = isMissed,
            normalizedStateText = stripTimerTokens(rawText, rawSubText),
            actionSignature = actionSignature
        )
        // Ignore ongoing call timer ticks ("00:01", "00:02", ...) and identical re-posts.
        if (lastNotificationSignatures[sbn.key] == signature) {
            return
        }
        lastNotificationSignatures[sbn.key] = signature

        if (isMissed) {
            if (activeBubbleCalls.remove(sbn.key) != null && activeBubbleCalls.isEmpty()) {
                sendHideBubbleIntent()
            }
            if (showWhatsAppCalls) {
                // Missed call detected
                val resolvedParticipants = resolveParticipantList(extractedParticipants)
                val primaryContact = resolveContact(this, callerName)
                val finalDisplayName = if (resolvedParticipants.size >= 2) {
                    formatGroupParticipantNames(resolvedParticipants)
                } else {
                    primaryContact.displayName.ifBlank { callerName }
                }
                val record = WhatsAppCallRecord(
                    callerName = finalDisplayName,
                    phoneNumber = primaryContact.phoneNumber,
                    timestamp = if (sbn.postTime > 0L) sbn.postTime else System.currentTimeMillis(),
                    durationSeconds = 0L,
                    callType = CallLog.Calls.MISSED_TYPE,
                    isVideo = isVideo,
                    sourcePackage = pkg,
                    photoUri = primaryContact.photoUri,
                    contactId = primaryContact.contactId,
                    participants = resolvedParticipants
                )
                WhatsAppCallRepository.addCallRecord(this, record)
            }
            activeSessions.remove(sbn.key)
            activeSessions.remove(callerName)
            lastNotificationSignatures.remove(sbn.key)
            return
        }

        if (bubbleEnabled) {
            val newBubblePair = callerName to isVideo
            val previousPair = activeBubbleCalls.put(sbn.key, newBubblePair)
            if (previousPair != newBubblePair) {
                sendShowBubbleIntent(callerName, isVideo)
            }
        }

        if (!showWhatsAppCalls) return

        // Check if ongoing / active call
        val existing = activeSessions[sbn.key] ?: activeSessions[callerName]
        if (isOngoing) {
            val now = System.currentTimeMillis()
            if (existing != null) {
                if (existing.connectedTime == null) {
                    existing.connectedTime = now
                }
                if (extractedParticipants.size > existing.participantNames.size) {
                    existing.participantNames = extractedParticipants
                }
            } else {
                val session = CallSession(
                    key = sbn.key,
                    callerName = callerName,
                    isVideo = isVideo,
                    sourcePackage = pkg,
                    startTime = if (sbn.postTime > 0L) sbn.postTime else now,
                    connectedTime = now,
                    callType = CallLog.Calls.INCOMING_TYPE,
                    participantNames = extractedParticipants
                )
                activeSessions[sbn.key] = session
                activeSessions[callerName] = session
            }
        } else {
            // Ringing / incoming call
            val now = System.currentTimeMillis()
            val session = CallSession(
                key = sbn.key,
                callerName = callerName,
                isVideo = isVideo,
                sourcePackage = pkg,
                startTime = if (sbn.postTime > 0L) sbn.postTime else now,
                connectedTime = null,
                callType = CallLog.Calls.INCOMING_TYPE,
                participantNames = extractedParticipants
            )
            activeSessions[sbn.key] = session
            activeSessions[callerName] = session
        }

        // Prune stale sessions older than 4 hours
        pruneStaleSessions()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        if (sbn == null) return

        val pkg = sbn.packageName ?: return
        if (pkg !in WHATSAPP_PACKAGES) return

        lastNotificationSignatures.remove(sbn.key)
        if (activeBubbleCalls.remove(sbn.key) != null && activeBubbleCalls.isEmpty()) {
            sendHideBubbleIntent()
        }

        val prefs = PreferenceManager(applicationContext)
        if (!prefs.getBoolean(PreferenceManager.KEY_SHOW_WHATSAPP_CALLS, false)) return

        val session = activeSessions.remove(sbn.key) ?: run {
            // Check if any session has matching key
            val entry = activeSessions.entries.firstOrNull { it.value.key == sbn.key }
            if (entry != null) {
                activeSessions.remove(entry.key)
                entry.value
            } else null
        } ?: return

        activeSessions.remove(session.callerName)

        if (!session.isMissed) {
            val now = System.currentTimeMillis()
            val durationSeconds = if (session.connectedTime != null) {
                ((now - session.connectedTime!!) / 1000L).coerceAtLeast(1L)
            } else {
                0L
            }

            val finalType = if (durationSeconds > 0L) {
                session.callType
            } else {
                CallLog.Calls.MISSED_TYPE
            }

            val resolvedParticipants = resolveParticipantList(session.participantNames)
            val contact = resolveContact(this, session.callerName)
            val finalCallerName = if (resolvedParticipants.size >= 2) {
                formatGroupParticipantNames(resolvedParticipants)
            } else {
                contact.displayName.ifBlank { session.callerName }
            }
            val record = WhatsAppCallRecord(
                callerName = finalCallerName,
                phoneNumber = contact.phoneNumber,
                timestamp = session.startTime,
                durationSeconds = durationSeconds,
                callType = finalType,
                isVideo = session.isVideo,
                sourcePackage = session.sourcePackage,
                photoUri = contact.photoUri,
                contactId = contact.contactId,
                participants = resolvedParticipants
            )
            WhatsAppCallRepository.addCallRecord(this, record)
        }
    }

    private fun sendShowBubbleIntent(callerName: String, isVideo: Boolean) {
        try {
            val intent = Intent(WhatsAppCallBubbleService.ACTION_SHOW_WHATSAPP_BUBBLE).apply {
                setClass(this@WhatsAppCallListenerService, WhatsAppCallBubbleService::class.java)
                putExtra(WhatsAppCallBubbleService.EXTRA_CALLER_NAME, callerName)
                putExtra(WhatsAppCallBubbleService.EXTRA_IS_VIDEO, isVideo)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start WhatsAppCallBubbleService", e)
        }
    }

    private fun sendHideBubbleIntent() {
        try {
            val intent = Intent(WhatsAppCallBubbleService.ACTION_HIDE_WHATSAPP_BUBBLE).apply {
                setClass(this@WhatsAppCallListenerService, WhatsAppCallBubbleService::class.java)
            }
            startService(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stop WhatsAppCallBubbleService", e)
        }
    }

    private fun getCallType(extras: Bundle?): Int {
        if (extras == null) return -1
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            extras.getInt(Notification.EXTRA_CALL_TYPE, -1)
        } else {
            extras.getInt(EXTRA_CALL_TYPE_KEY, -1)
        }
    }

    private fun extractPersonName(extras: Bundle?): String? {
        if (extras == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        val key = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Notification.EXTRA_CALL_PERSON
        } else {
            EXTRA_CALL_PERSON_KEY
        }
        val person = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                extras.getParcelable(key, Person::class.java)
            } else {
                @Suppress("DEPRECATION")
                extras.getParcelable<Person>(key)
            }
        } catch (_: Exception) {
            null
        }
        return person?.name?.toString()?.trim()?.takeIf { it.isNotBlank() }
    }

    private fun isCallNotification(notification: Notification): Boolean {
        val category = notification.category
        if (category == Notification.CATEGORY_CALL || category == "missed_call") {
            return true
        }

        // Check CallStyle template / extras (Android 12+)
        val extras = notification.extras
        val template = extras?.getString(Notification.EXTRA_TEMPLATE) ?: ""
        val callType = getCallType(extras)
        if (template.contains("CallStyle", ignoreCase = true) ||
            callType == CALL_TYPE_INCOMING ||
            callType == CALL_TYPE_ONGOING
        ) {
            return true
        }

        // Strictly ignore chat / messaging style notifications
        if (category == Notification.CATEGORY_MESSAGE ||
            extras?.containsKey("android.messagingStyleUser") == true ||
            extras?.containsKey(Notification.EXTRA_CONVERSATION_TITLE) == true
        ) {
            return false
        }

        // Check actions for call-specific action words
        val actions = notification.actions
        if (actions != null && actions.isNotEmpty()) {
            val titles = actions.mapNotNull { it.title?.toString()?.lowercase(Locale.ROOT) }
            val hasCallAction = titles.any {
                it.contains("answer") || it.contains("decline") ||
                    it.contains("call back") || it.contains("end call") ||
                    it.contains("reject") || it.contains("hang up") ||
                    it.contains("mute") || it.contains("speaker")
            }
            if (hasCallAction) return true
        }

        // Check text for missed call indicators
        val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.lowercase(Locale.ROOT) ?: ""
        if (text.contains("missed voice call") || text.contains("missed video call") || text.contains("missed call")) {
            return true
        }

        return false
    }

    private fun extractParticipantNames(
        extras: Bundle?,
        title: String,
        text: String,
        personName: String?,
        subText: String
    ): List<String> {
        val collected = LinkedHashSet<String>()
        if (extras != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                @Suppress("DEPRECATION")
                val people = extras.getParcelableArrayList<Person>(Notification.EXTRA_PEOPLE_LIST)
                people?.forEach { person ->
                    val name = person.name?.toString()?.trim()
                    if (!name.isNullOrBlank() &&
                        !name.equals("You", ignoreCase = true) &&
                        !name.equals("WhatsApp", ignoreCase = true)
                    ) {
                        collected.add(name)
                    }
                }
            } catch (_: Exception) {}
        }
        val candidates = listOfNotNull(title, personName, subText, text)
        for (raw in candidates) {
            val trimmed = raw.trim()
            if (trimmed.isBlank()) continue
            val lower = trimmed.lowercase(Locale.ROOT)
            if (lower.equals("whatsapp") || lower.equals("whatsapp business") ||
                lower.contains("incoming") || lower.contains("ongoing") ||
                lower.contains("ringing") || lower.contains("dialing") ||
                lower.contains("voice call") || lower.contains("video call")
            ) {
                continue
            }
            if (trimmed.contains(",") || trimmed.contains("&") || trimmed.contains(" and ", ignoreCase = true)) {
                trimmed.split(Regex("""\s*(?:,|&|\band\b)\s*""", RegexOption.IGNORE_CASE))
                    .map { it.trim() }
                    .filter { part ->
                        part.isNotBlank() &&
                            !part.equals("You", ignoreCase = true) &&
                            !part.matches(Regex("""^\d+\s+others?$""", RegexOption.IGNORE_CASE)) &&
                            !part.matches(Regex("""^\+\d+\s+more$""", RegexOption.IGNORE_CASE))
                    }
                    .forEach { collected.add(it) }
            }
        }
        return collected.toList()
    }

    private fun resolveParticipantList(rawNames: List<String>): List<CallParticipant> {
        if (rawNames.isEmpty()) return emptyList()
        return rawNames.distinct().map { rawName ->
            val info = resolveContact(this, rawName)
            CallParticipant(
                displayName = info.displayName.ifBlank { rawName },
                phoneNumber = info.phoneNumber,
                photoUri = info.photoUri
            )
        }
    }

    private fun extractCallerName(
        title: String,
        text: String,
        personName: String?,
        subText: String
    ): String {
        val isGenericTitle = title.equals("WhatsApp", ignoreCase = true) ||
            title.equals("WhatsApp Business", ignoreCase = true)
        return when {
            !personName.isNullOrBlank() && (title.isBlank() || isGenericTitle) -> personName
            title.isNotBlank() && !isGenericTitle -> title
            !personName.isNullOrBlank() -> personName
            text.isNotBlank() && !text.contains("call", ignoreCase = true) -> text
            subText.isNotBlank() && !subText.contains("call", ignoreCase = true) -> subText
            else -> title.ifBlank { text.ifBlank { "" } }
        }
    }

    private fun detectIsVideo(
        notification: Notification,
        title: String,
        text: String,
        subText: String,
        ticker: String?
    ): Boolean {
        val extras = notification.extras
        if (extras != null) {
            val videoExtra = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                extras.getBoolean(Notification.EXTRA_CALL_IS_VIDEO, false)
            } else {
                extras.getBoolean(EXTRA_CALL_IS_VIDEO_KEY, false)
            }
            if (videoExtra) return true
        }
        val combined = "$title $text $subText ${ticker ?: ""}".lowercase(Locale.ROOT)
        return combined.contains("video call") || combined.contains("video")
    }

    private fun isMissedCall(
        notification: Notification,
        title: String,
        text: String,
        actionTitles: List<String>
    ): Boolean {
        if (notification.category == "missed_call") return true
        val combined = "$title $text".lowercase()
        if (combined.contains("missed call") || combined.contains("missed voice call") || combined.contains("missed video call") || combined.contains("missed")) {
            return true
        }
        if (actionTitles.any { it.contains("call back") } && actionTitles.none { it.contains("decline") || it.contains("answer") }) {
            return true
        }
        return false
    }

    private fun resolveContact(context: Context, caller: String): ContactInfo {
        if (androidx.core.content.ContextCompat.checkSelfPermission(
                context, android.Manifest.permission.READ_CONTACTS
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            val cleanDigits = caller.takeIf { it.any { c -> c.isDigit() } }
            return ContactInfo(null, caller, cleanDigits, null)
        }

        try {
            // 1. Try matching by display name
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                    ContactsContract.CommonDataKinds.Phone.PHOTO_URI
                ),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} = ?",
                arrayOf(caller),
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val contactId = cursor.getString(0)
                    val name = cursor.getString(1) ?: caller
                    val number = cursor.getString(2)
                    val photo = cursor.getString(3)
                    return ContactInfo(contactId, name, number, photo)
                }
            }

            // 2. If caller is a phone number, search via PhoneLookup
            val digits = caller.filter { it.isDigit() }
            if (digits.length >= 7) {
                val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(caller))
                context.contentResolver.query(
                    uri,
                    arrayOf(
                        ContactsContract.PhoneLookup._ID,
                        ContactsContract.PhoneLookup.DISPLAY_NAME,
                        ContactsContract.PhoneLookup.NUMBER,
                        ContactsContract.PhoneLookup.PHOTO_URI
                    ),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val contactId = cursor.getString(0)
                        val name = cursor.getString(1) ?: caller
                        val number = cursor.getString(2) ?: caller
                        val photo = cursor.getString(3)
                        return ContactInfo(contactId, name, number, photo)
                    }
                }
            }
        } catch (_: Exception) {}

        val cleanDigits = caller.takeIf { it.any { c -> c.isDigit() } }
        return ContactInfo(null, caller, cleanDigits, null)
    }

    private fun pruneStaleSessions() {
        val cutoff = System.currentTimeMillis() - 4 * 60 * 60 * 1000L
        val iterator = activeSessions.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (entry.value.startTime < cutoff) {
                iterator.remove()
            }
        }
    }
}
