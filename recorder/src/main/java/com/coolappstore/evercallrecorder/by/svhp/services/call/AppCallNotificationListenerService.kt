/*
 * ShizuCallRecorder: FOSS Call recording powered through ADB/Shizuku!
 *  Copyright (C) 2026-present kitsumed (Med)
 *  This software is licensed under the GNU General Public License v3 or later, with additional terms as permitted under Section 7.
 *  The full license text is available in the LICENSE file at the root of this project.
 *  This software is distributed WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 */

package com.coolappstore.evercallrecorder.by.svhp.services.call

import android.app.Notification
import android.app.Person
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import com.coolappstore.evercallrecorder.by.svhp.data.AppPreferences
import com.coolappstore.evercallrecorder.by.svhp.data.recordings.RecordingDirection
import com.coolappstore.evercallrecorder.by.svhp.data.recordings.RecordingMetadata
import com.coolappstore.evercallrecorder.by.svhp.services.recording.RecordingForegroundService
import com.coolappstore.evercallrecorder.by.svhp.utils.AppLogger
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Detects ongoing voice/video calls inside WhatsApp and Telegram, and drives [RecordingForegroundService]
 * the same way [PhoneStateReceiver]/[CallSessionManager] do for normal telephony calls.
 *
 * **Why a notification listener?** Unlike telephony calls, VoIP calls placed inside a third-party app never
 * raise [android.telephony.TelephonyManager.ACTION_PHONE_STATE_CHANGED]; Android has no public broadcast for
 * "a call is happening inside app X". The one reliable, system-documented signal every call app is expected
 * to expose is the *ongoing call notification* — the persistent notification shown for the whole duration of
 * the call, marked with [Notification.CATEGORY_CALL] (this is also the category Android 12+'s CallStyle API
 * requires). We watch for that notification appearing/disappearing for the packages in [AppCallTarget].
 *
 * **What gets recorded?** Once a call is detected, this service forwards to [RecordingForegroundService]
 * exactly like a normal call would, except the resulting [RecordingMetadata.sourceApp] is set. That flag makes
 * [com.coolappstore.evercallrecorder.by.svhp.services.recording.AudioRecordingEngine] capture with
 * [com.coolappstore.evercallrecorder.by.svhp.integrations.scrcpy.ScrcpyAudioSource.OUTPUT] instead of the
 * telephony-only VOICE_CALL source, relayed through the same privileged Shizuku/scrcpy-server pipeline. PLAYBACK
 * and MIC-class sources were tried first and both produced silent recordings: PLAYBACK hard-excludes audio
 * tagged `USAGE_VOICE_COMMUNICATION` (how these apps tag call audio); MIC-class sources compete with the app's
 * own concurrent microphone session and get silenced by Android's privacy protections. OUTPUT is a privileged,
 * CAPTURE_AUDIO_OUTPUT-gated system mix tap — the same permission class as VOICE_CALL — so it hits neither limit.
 *
 * **Requires the user to grant "Notification access"** to this app (Settings ➜ Notification access), the same
 * system permission any notification-reading app needs. See "Record calls from apps" in Settings, which links
 * to that screen when needed.
 */
class AppCallNotificationListenerService : NotificationListenerService() {

    companion object {
        private const val TAG = "SCR:AppCallNotifListener"
        private const val WHATSAPP_BUBBLE_SERVICE_CLASS =
            "com.modiprincekr.thedialer.controller.WhatsAppCallBubbleService"
        private const val ACTION_SHOW_WHATSAPP_BUBBLE =
            "com.modiprincekr.thedialer.ACTION_SHOW_WHATSAPP_BUBBLE"
        private const val ACTION_HIDE_WHATSAPP_BUBBLE =
            "com.modiprincekr.thedialer.ACTION_HIDE_WHATSAPP_BUBBLE"
        private const val EXTRA_CALL_TYPE_KEY = "android.callType"
        private const val EXTRA_CALL_PERSON_KEY = "android.callPerson"
        private const val EXTRA_CALL_IS_VIDEO_KEY = "android.callIsVideo"
        private const val EXTRA_TEMPLATE_KEY = "android.template"
        private const val CALL_TYPE_INCOMING = 1
        private const val CALL_TYPE_ONGOING = 2
        private val TIMER_TOKEN_REGEX = Regex("""\b\d{1,2}:\d{2}(?::\d{2})?\b""")

        fun requestRebindIfNeeded(context: Context) {
            try {
                val appContext = context.applicationContext
                val enabledPackages = NotificationManagerCompat.getEnabledListenerPackages(appContext)
                if (!enabledPackages.contains(appContext.packageName)) return
                NotificationListenerService.requestRebind(
                    ComponentName(appContext, AppCallNotificationListenerService::class.java)
                )
            } catch (e: Exception) {
                Log.e(TAG, "Failed to request NotificationListenerService rebind", e)
                AppLogger.e(TAG, "Failed to request NotificationListenerService rebind: ${e.message}", e)
            }
        }
    }

    private data class ActiveCallState(
        val target: AppCallTarget,
        val callerName: String,
        val isVideo: Boolean,
        val isOngoing: Boolean,
        val callType: Int,
        val normalizedStateText: String,
        val actionSignature: String,
        val recordingStarted: Boolean,
        val bubbleShown: Boolean
    )

    /**
     * Notification key → [ActiveCallState] for every call we are currently treating as active.
     *
     * Both WhatsApp and Telegram keep updating their ongoing-call notification every second (to tick the call
     * duration shown to the user), which re-triggers [onNotificationPosted] for the *same* notification key
     * many times over a single call. We strip timer tokens and deduplicate by key/state so timer ticks
     * ("00:01", "00:02", etc.) never re-trigger overlay creation, layout updates, or duplicate recordings.
     */
    private val activeCalls = ConcurrentHashMap<String, ActiveCallState>()

    override fun onListenerConnected() {
        super.onListenerConnected()
        AppLogger.d(TAG, "Notification listener connected. Scanning currently active notifications for in-progress calls...")
        // Covers the case where the listener (re)binds while a call is already ongoing (e.g. app update,
        // Shizuku/Settings churn, or the system rebinding us), so we don't miss the rest of that call.
        try {
            activeNotifications?.forEach(::handlePosted)
        } catch (e: Exception) {
            AppLogger.w(TAG, "Failed to scan existing notifications on connect: ${e.message}")
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        AppLogger.w(TAG, "Notification listener disconnected.")
        val hadBubble = activeCalls.values.any { it.target == AppCallTarget.WHATSAPP && it.bubbleShown }
        activeCalls.clear()
        if (hadBubble) {
            sendHideBubbleIntent()
        }
        requestRebindIfNeeded(applicationContext)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) = handlePosted(sbn)

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        cleanupEndedCall(sbn.key, reason = "notification removed")
    }

    private fun cleanupEndedCall(key: String, reason: String) {
        val state = activeCalls.remove(key) ?: return
        val target = state.target
        AppLogger.i(TAG, "${target.key} call notification ended ($reason, key=$key). Stopping recording session.")
        if (state.recordingStarted && !activeCalls.values.any { it.target == target && it.recordingStarted }) {
            sendServiceCommand(RecordingForegroundService.ACTION_STOP_RECORDING)
        }
        if (target == AppCallTarget.WHATSAPP && state.bubbleShown) {
            val anotherBubbleActive = activeCalls.values.any { it.target == AppCallTarget.WHATSAPP && it.bubbleShown }
            if (!anotherBubbleActive) {
                sendHideBubbleIntent()
            }
        }
    }

    // -- Private helpers

    private fun handlePosted(sbn: StatusBarNotification) {
        val target = AppCallTarget.fromPackageName(sbn.packageName) ?: return
        val notification = sbn.notification
        if (!looksLikeOngoingCallNotification(notification)) {
            cleanupEndedCall(sbn.key, reason = "updated to non-call notification")
            return
        }

        val preferences = AppPreferences(applicationContext)
        val recordingEnabled = isTargetEnabled(target)
        val bubbleEnabled = (target == AppCallTarget.WHATSAPP && preferences.isWhatsAppCallBubbleEnabled())

        if (!recordingEnabled && !bubbleEnabled) return

        val extras = notification.extras
        val rawTitle = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val rawText = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val rawSubText = extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()
        val personName = extractPersonName(extras)
        val extractedCaller = resolveCallerLabel(rawTitle, personName, rawSubText)

        val normalizedStateText = "$rawText $rawSubText"
            .replace(TIMER_TOKEN_REGEX, "")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .lowercase(Locale.ROOT)
        val isVideo = detectIsVideo(notification, rawTitle, rawText, rawSubText)
        val isOngoing = (notification.flags and (Notification.FLAG_ONGOING_EVENT or Notification.FLAG_NO_CLEAR)) != 0
        val callType = getCallType(extras)
        val actionSignature = notification.actions
            ?.mapNotNull { it.title?.toString()?.trim()?.lowercase(Locale.ROOT) }
            ?.sorted()
            ?.joinToString("|")
            .orEmpty()

        val existing = activeCalls[sbn.key]
        val resolvedCaller = extractedCaller ?: existing?.callerName ?: "WhatsApp Call"

        if (existing != null) {
            val sameCaller = resolvedCaller == existing.callerName || isGenericAppLabel(resolvedCaller)
            val sameState = sameCaller &&
                existing.isVideo == isVideo &&
                existing.isOngoing == isOngoing &&
                existing.callType == callType &&
                existing.normalizedStateText == normalizedStateText &&
                existing.actionSignature == actionSignature
            if (sameState) {
                // Pure timer tick ("00:01" -> "00:02") or redundant update: ignore completely.
                return
            }

            // Meaningful state update (e.g. incoming -> ongoing, voice -> video, or generic title -> caller name).
            val improvedCaller = if (!isGenericAppLabel(resolvedCaller)) resolvedCaller else existing.callerName
            val updated = existing.copy(
                callerName = improvedCaller,
                isVideo = isVideo,
                isOngoing = isOngoing,
                callType = callType,
                normalizedStateText = normalizedStateText,
                actionSignature = actionSignature
            )
            activeCalls[sbn.key] = updated

            if (bubbleEnabled && (!existing.bubbleShown || updated.callerName != existing.callerName || updated.isVideo != existing.isVideo)) {
                sendShowBubbleIntent(updated.callerName, updated.isVideo)
                activeCalls[sbn.key] = updated.copy(bubbleShown = true)
            }
            return
        }

        val metadata = buildMetadata(target, notification, extractedCaller)
        val newState = ActiveCallState(
            target = target,
            callerName = resolvedCaller,
            isVideo = isVideo,
            isOngoing = isOngoing,
            callType = callType,
            normalizedStateText = normalizedStateText,
            actionSignature = actionSignature,
            recordingStarted = recordingEnabled,
            bubbleShown = bubbleEnabled
        )
        if (activeCalls.putIfAbsent(sbn.key, newState) != null) return

        if (recordingEnabled) {
            AppLogger.i(TAG, "Detected active ${target.key} call (notification key=${sbn.key}, direction=${metadata.direction}, callType=$callType). Starting recording session.")
            sendServiceCommand(RecordingForegroundService.ACTION_START_RECORDING, metadata)
        }

        if (bubbleEnabled) {
            sendShowBubbleIntent(newState.callerName, newState.isVideo)
        }
    }

    private fun extractPersonName(extras: android.os.Bundle?): String? {
        if (extras == null) return null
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

    private fun resolveCallerLabel(rawTitle: String, personName: String?, rawSubText: String): String? {
        if (!personName.isNullOrBlank() && (rawTitle.isBlank() || isGenericAppLabel(rawTitle))) {
            return personName
        }
        if (rawTitle.isNotBlank()) return rawTitle
        if (!personName.isNullOrBlank()) return personName
        return rawSubText.takeIf { it.isNotBlank() }
    }

    private fun isGenericAppLabel(label: String): Boolean =
        label.equals("WhatsApp", ignoreCase = true) ||
            label.equals("WhatsApp Business", ignoreCase = true) ||
            label.equals("Telegram", ignoreCase = true)

    private fun getCallType(extras: android.os.Bundle?): Int {
        if (extras == null) return -1
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            extras.getInt(Notification.EXTRA_CALL_TYPE, -1)
        } else {
            extras.getInt(EXTRA_CALL_TYPE_KEY, -1)
        }
    }

    private fun sendShowBubbleIntent(callerName: String, isVideo: Boolean) {
        try {
            val showIntent = Intent(ACTION_SHOW_WHATSAPP_BUBBLE)
                .setClassName(packageName, WHATSAPP_BUBBLE_SERVICE_CLASS)
                .putExtra("caller_name", callerName)
                .putExtra("is_video", isVideo)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(showIntent)
            } else {
                startService(showIntent)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start WhatsAppCallBubbleService", e)
            AppLogger.e(TAG, "Failed to send show WhatsApp bubble intent: ${e.message}", e)
        }
    }

    private fun sendHideBubbleIntent() {
        try {
            val hideIntent = Intent(ACTION_HIDE_WHATSAPP_BUBBLE)
                .setClassName(packageName, WHATSAPP_BUBBLE_SERVICE_CLASS)
            startService(hideIntent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to hide WhatsAppCallBubbleService", e)
            AppLogger.e(TAG, "Failed to send hide WhatsApp bubble intent: ${e.message}", e)
        }
    }

    private fun detectIsVideo(
        notification: Notification,
        title: String,
        text: String,
        subText: String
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
        val ticker = notification.tickerText?.toString().orEmpty()
        val combined = "$title $text $subText $ticker".lowercase(Locale.ROOT)
        return combined.contains("video call") || combined.contains("video")
    }

    private fun isTargetEnabled(target: AppCallTarget): Boolean {
        val preferences = AppPreferences(applicationContext)
        if (!preferences.isCallRecordingEnabled()) return false
        return when (target) {
            AppCallTarget.WHATSAPP -> preferences.isRecordWhatsAppCallsEnabled()
            AppCallTarget.TELEGRAM -> preferences.isRecordTelegramCallsEnabled()
        }
    }

    /**
     * Decides whether [notification] represents an in-progress call rather than some other notification
     * from the same app (a new-message ping, a missed-call notice, an incoming-ringing alert that the user
     * hasn't answered yet, etc).
     *
     * We require both:
     *  - [Notification.CATEGORY_CALL]: the category every well-behaved call app sets on its in-call notification
     *    (mandatory for Android 12+'s CallStyle, and what WhatsApp/Telegram use on versions that support it).
     *  - [Notification.FLAG_ONGOING_EVENT]: sets it apart from a *missed*-call notification, which uses the same
     *    category but is dismissible and not ongoing.
     */
    private fun looksLikeOngoingCallNotification(notification: Notification): Boolean {
        val isOngoingCall = (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0
        val isGroupSummary = (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0
        if (isGroupSummary) return false

        val category = notification.category
        if (category == Notification.CATEGORY_MESSAGE ||
            category == Notification.CATEGORY_SOCIAL ||
            category == Notification.CATEGORY_EMAIL
        ) {
            return false
        }
        val isCallCategory = category == Notification.CATEGORY_CALL

        val extras = notification.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.lowercase(Locale.ROOT).orEmpty()
        val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.lowercase(Locale.ROOT).orEmpty()
        val subText = extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.lowercase(Locale.ROOT).orEmpty()
        val template = extras?.getString(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) Notification.EXTRA_TEMPLATE else EXTRA_TEMPLATE_KEY
        ).orEmpty()
        if (template.contains("MessagingStyle", ignoreCase = true) ||
            template.contains("InboxStyle", ignoreCase = true) ||
            template.contains("BigTextStyle", ignoreCase = true) ||
            template.contains("BigPictureStyle", ignoreCase = true)
        ) {
            return false
        }

        val actions = notification.actions.orEmpty()
        val hasMessageAction = actions.any { action ->
            val hasRemoteInput = action.remoteInputs?.isNotEmpty() == true
            val actionTitle = action.title?.toString()?.lowercase(Locale.ROOT).orEmpty()
            hasRemoteInput ||
                actionTitle.contains("reply") ||
                actionTitle.contains("mark as read") ||
                actionTitle.contains("mark read") ||
                actionTitle.contains("archive") ||
                actionTitle == "mute"
        }
        if (hasMessageAction) return false

        val callType = getCallType(extras)
        val hasCallStyleTemplate = template.contains("CallStyle", ignoreCase = true) ||
            callType == CALL_TYPE_INCOMING ||
            callType == CALL_TYPE_ONGOING

        val hasStrictCallAction = actions.any { action ->
            val actionTitle = action.title?.toString()?.lowercase(Locale.ROOT).orEmpty()
            actionTitle.contains("hang up") ||
                actionTitle.contains("decline") ||
                actionTitle.contains("answer") ||
                actionTitle.contains("end call") ||
                actionTitle.contains("speaker") ||
                actionTitle.contains("return to call")
        }

        val combinedText = "$title $text $subText"
        if (combinedText.contains("missed")) {
            return false
        }

        val hasCallNotificationText = extras?.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false) == true ||
            combinedText.contains("voice call") ||
            combinedText.contains("video call") ||
            combinedText.contains("ongoing call") ||
            combinedText.contains("incoming call") ||
            combinedText.contains("outgoing call") ||
            combinedText.contains("ringing")

        val audioMode = (getSystemService(Context.AUDIO_SERVICE) as? AudioManager)?.mode
        val isAudioInCallOrRinging = audioMode == AudioManager.MODE_IN_COMMUNICATION ||
            audioMode == AudioManager.MODE_IN_CALL ||
            audioMode == AudioManager.MODE_RINGTONE

        return (isCallCategory || hasCallStyleTemplate) &&
            isOngoingCall &&
            (hasStrictCallAction || hasCallNotificationText || isAudioInCallOrRinging)
    }

    /**
     * Builds the [RecordingMetadata] for a newly detected app call.
     *
     * There is no phone number for a VoIP call, so the notification's title (usually the contact's name, as
     * shown by the messaging app itself) is stored in [RecordingMetadata.rawPhoneNumber] purely so it still
     * flows through to filenames/fallbacks. [RecordingMetadata.sourceApp] is what actually drives the special
     * PLAYBACK-capture + filename-prefix handling.
     */
    private fun buildMetadata(
        target: AppCallTarget,
        notification: Notification,
        resolvedCaller: String?
    ): RecordingMetadata {
        val extras = notification.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim()
        val body = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()
        val callerLabel = resolvedCaller?.takeIf { it.isNotBlank() } ?: title?.takeIf { it.isNotBlank() }

        return RecordingMetadata(
            rawPhoneNumber = callerLabel,
            direction = guessDirection(body),
            isEnriched = true, // Skip phone-number enrichment entirely; callerLabel is not a real number.
            isCrossCountry = false,
            sourceApp = getString(target.displayNameResId)
        )
    }

    /**
     * Best-effort guess at call direction from the notification body text.
     *
     * By the time a VoIP call's *ongoing* notification appears, incoming and outgoing calls usually look
     * identical (Android exposes no reliable API for the original direction of a third-party app's VoIP call),
     * so this only catches the rare case where the notification text still hints at it. It defaults to
     * [RecordingDirection.INCOMING] when ambiguous — this only affects the direction label/icon shown for the
     * recording, never whether the call gets recorded.
     */
    private fun guessDirection(notificationText: String?): RecordingDirection {
        val lower = notificationText?.lowercase().orEmpty()
        return if (lower.contains("outgoing") || lower.contains("calling")) {
            RecordingDirection.OUTGOING
        } else {
            RecordingDirection.INCOMING
        }
    }

    /** Mirrors [CallSessionManager]'s service-command helper so both pipelines drive [RecordingForegroundService] identically. */
    private fun sendServiceCommand(action: String, metadata: RecordingMetadata? = null) {
        try {
            val intent = Intent(applicationContext, RecordingForegroundService::class.java).apply {
                this.action = action
                if (metadata != null) {
                    putExtra(RecordingMetadata.EXTRA_METADATA, metadata)
                }
            }
            if (action == RecordingForegroundService.ACTION_STOP_RECORDING) {
                applicationContext.startService(intent)
            } else {
                applicationContext.startForegroundService(intent)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to dispatch RecordingForegroundService action=$action", e)
            AppLogger.e(TAG, "Failed to dispatch RecordingForegroundService action=$action: ${e.message}", e)
        }
    }
}
