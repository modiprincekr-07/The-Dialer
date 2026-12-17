package com.modiprincekr.thedialer.ai

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Telephony
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
import com.modiprincekr.thedialer.ai.security.HiddenContactGuard
import com.modiprincekr.thedialer.controller.sms.SmsEventBus
import com.modiprincekr.thedialer.controller.util.BlockedNumbersManager
import com.modiprincekr.thedialer.controller.util.FakeCallManager
import com.modiprincekr.thedialer.controller.util.NoteManager
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.controller.util.makeCall
import com.modiprincekr.thedialer.controller.util.startWhatsAppBusinessVideoCall
import com.modiprincekr.thedialer.controller.util.startWhatsAppBusinessVoiceCall
import com.modiprincekr.thedialer.controller.util.startWhatsAppVideoCall
import com.modiprincekr.thedialer.controller.util.startWhatsAppVoiceCall
import com.modiprincekr.thedialer.ghost.GhostEngine
import com.modiprincekr.thedialer.ghost.domain.TurnOutcome
import com.modiprincekr.thedialer.modal.data.Contact
import com.modiprincekr.thedialer.modal.data.FakeCallEntry
import com.modiprincekr.thedialer.modal.`interface`.ICallLogRepository
import com.modiprincekr.thedialer.modal.`interface`.IContactsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.context.GlobalContext
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class OieAgentCommandResult(
    val reply: String,
    val actions: List<OieSuggestedAction> = emptyList(),
    val pendingScreenRoute: String? = null,
    val pendingSmsThread: Triple<Long, String, String?>? = null
)

/**
 * Executes true in-app agentic commands inside The-Dialer in <150ms when requested in
 * English, Hindi, or Hinglish, returning localized confirmation + 1-tap Undo/Open chips.
 */
object OieAiAgentExecutor {

    const val ROUTE_FINANCE_PASSBOOK = "oie_nav_finance_passbook"
    const val ROUTE_OFFLINE_AI = "oie_nav_offline_ai"
    const val ROUTE_FAVOURITES = "oie_nav_favourites"
    const val ROUTE_BLOCKED_NUMBERS = "oie_nav_blocked_numbers"
    const val ROUTE_GHOST_MODE = "oie_nav_ghost_mode"
    const val ROUTE_GLOBAL_SPAM = "oie_nav_global_spam"
    const val ROUTE_NOTES = "oie_nav_notes"
    const val ROUTE_FAKE_CALL = "oie_nav_fake_call"
    const val ROUTE_RECENTS = "oie_nav_recents"
    const val ROUTE_CONTACTS = "oie_nav_contacts"
    const val ROUTE_MESSAGES = "oie_nav_messages"
    const val ROUTE_SETTINGS = "oie_nav_settings"

    private val undoHandlers = ConcurrentHashMap<String, suspend (Context) -> String>()

    private fun registerUndo(handler: suspend (Context) -> String): String {
        val token = "undo_${UUID.randomUUID()}"
        undoHandlers[token] = handler
        return token
    }

    suspend fun executeUndo(context: Context, undoToken: String): String {
        val handler = undoHandlers.remove(undoToken)
            ?: return "Nothing left to undo."
        return runCatching { handler(context.applicationContext) }
            .getOrElse { "Could not undo action: ${it.message ?: "error"}" }
    }

    suspend fun tryExecuteCommand(
        context: Context,
        rawQuery: String,
        langTag: String
    ): OieAgentCommandResult? = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val query = rawQuery.trim()
        val q = query.lowercase(Locale.ROOT)
        if (q.isBlank()) return@withContext null

        // 1. Navigate to any screen
        if (matchesNavigationIntent(q)) {
            resolveScreenNavigation(q, langTag)?.let { return@withContext it }
        }

        // 2. Toggle Dialer features & Block/Unblock
        tryExecuteFeatureOrBlockCommand(appCtx, query, q, langTag)?.let { return@withContext it }

        // 3. Schedule Fake Call
        if (q.contains("fake call") || q.contains("नकली कॉल")) {
            tryScheduleFakeCall(appCtx, query, q, langTag)?.let { return@withContext it }
        }

        // 4. Save Note
        if (matchesNoteCreationIntent(q)) {
            trySaveNote(appCtx, query, langTag)?.let { return@withContext it }
        }

        // 5. WhatsApp Call / Phone Call
        if (matchesCallCommand(q)) {
            tryPlaceCall(appCtx, query, q, langTag)?.let { return@withContext it }
        }

        // 6. Send or Open SMS
        if (matchesSmsCommand(q)) {
            trySendOrOpenSms(appCtx, query, q, langTag)?.let { return@withContext it }
        }

        null
    }

    fun executeNavigationOnly(query: String, langTag: String): OieAgentCommandResult? =
        resolveScreenNavigation(query.lowercase(Locale.ROOT), langTag)

    fun executeFakeCallOnly(appCtx: Context, query: String, langTag: String): OieAgentCommandResult =
        tryScheduleFakeCall(appCtx, query, query.lowercase(Locale.ROOT), langTag)
            ?: OieAgentCommandResult(reply = "Could not schedule fake call.")

    fun executeSaveNoteOnly(appCtx: Context, noteBody: String, langTag: String): OieAgentCommandResult? {
        val body = noteBody.trim()
        if (body.isBlank()) return null
        val noteName = "Oie Ai Note"
        val noteKey = (System.currentTimeMillis() / 1000L).toString()
        NoteManager.writeNote(appCtx, noteName, noteKey, body)

        val undoId = registerUndo { c ->
            NoteManager.deleteNote(c, noteName, noteKey)
            "Deleted saved note"
        }

        val reply = when (langTag) {
            "hi" -> "नोट सेव हो गया है: \"$body\""
            "hinglish" -> "Note save ho gaya hai: \"$body\""
            else -> "Saved note: \"$body\""
        }
        return OieAgentCommandResult(
            reply = reply,
            actions = listOf(
                OieSuggestedAction("Undo", OieActionType.UNDO_AGENT_ACTION, undoToken = undoId),
                OieSuggestedAction("Open Notes", OieActionType.OPEN_NOTES)
            )
        )
    }

    suspend fun executeBlockLastCallerOnly(
        appCtx: Context,
        wantsUnblock: Boolean,
        langTag: String
    ): OieAgentCommandResult {
        val prefs = PreferenceManager(appCtx)
        val hasLogPerm = ContextCompat.checkSelfPermission(
            appCtx, Manifest.permission.READ_CALL_LOG
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasLogPerm) {
            return OieAgentCommandResult(
                reply = when (langTag) {
                    "hi" -> "कॉल लॉग अनुमति के बिना आखिरी कॉलर को ब्लॉक नहीं किया जा सकता।"
                    "hinglish" -> "Call log permission ke bina last caller check nahi ho paaya."
                    else -> "Call log permission is required to identify the last caller."
                }
            )
        }
        val koin = runCatching { GlobalContext.getOrNull() }.getOrNull()
        val lastCalls = runCatching {
            koin?.getOrNull<ICallLogRepository>()?.getCallLogs(limit = 10).orEmpty()
        }.getOrDefault(emptyList())
        val lastCall = HiddenContactGuard.filterVisibleCallLogs(appCtx, lastCalls).firstOrNull()
        val num = lastCall?.number?.takeIf { it.isNotBlank() && !it.equals("Unknown", ignoreCase = true) }
            ?: return OieAgentCommandResult(
                reply = when (langTag) {
                    "hi" -> "ब्लॉक करने के लिए कोई वैध हालिया नंबर नहीं मिला।"
                    "hinglish" -> "Block karne ke liye koi valid recent number nahi mila."
                    else -> "No valid recent caller number was found to block."
                }
            )
        val label = lastCall.name?.takeIf { it.isNotBlank() } ?: num
        return if (wantsUnblock) {
            BlockedNumbersManager.unblock(appCtx, prefs, num)
            val undoId = registerUndo { c ->
                BlockedNumbersManager.block(c, PreferenceManager(c), num)
                "Re-blocked $label"
            }
            OieAgentCommandResult(
                reply = when (langTag) {
                    "hi" -> "$label ($num) को अनब्लॉक कर दिया गया है।"
                    "hinglish" -> "$label ($num) ko unblock kar diya hai."
                    else -> "Unblocked $label ($num)."
                },
                actions = listOf(
                    OieSuggestedAction("Undo", OieActionType.UNDO_AGENT_ACTION, undoToken = undoId),
                    OieSuggestedAction("Blocked List", OieActionType.NAVIGATE_SCREEN, screenRoute = ROUTE_BLOCKED_NUMBERS)
                )
            )
        } else {
            BlockedNumbersManager.block(appCtx, prefs, num)
            val undoId = registerUndo { c ->
                BlockedNumbersManager.unblock(c, PreferenceManager(c), num)
                "Unblocked $label"
            }
            OieAgentCommandResult(
                reply = when (langTag) {
                    "hi" -> "आखिरी कॉलर $label ($num) को ब्लॉक कर दिया गया है।"
                    "hinglish" -> "Last caller $label ($num) ko block kar diya hai."
                    else -> "Blocked last caller $label ($num)."
                },
                actions = listOf(
                    OieSuggestedAction("Undo", OieActionType.UNDO_AGENT_ACTION, undoToken = undoId),
                    OieSuggestedAction("Blocked List", OieActionType.NAVIGATE_SCREEN, screenRoute = ROUTE_BLOCKED_NUMBERS)
                )
            )
        }
    }

    suspend fun executeGhostModeOnly(
        appCtx: Context,
        turnOn: Boolean,
        langTag: String
    ): OieAgentCommandResult? {
        val ghostGraph = runCatching { GhostEngine.get(appCtx) }.getOrNull() ?: return null
        val prevOn = ghostGraph.state.isOn.value
        val outcome = if (turnOn) ghostGraph.controller.turnOn() else ghostGraph.controller.turnOff()
        val undoId = registerUndo { c ->
            val ctl = GhostEngine.get(c).controller
            if (prevOn) ctl.turnOn() else ctl.turnOff()
            if (prevOn) "Ghost Mode restored On" else "Ghost Mode restored Off"
        }
        val nowOn = ghostGraph.state.isOn.value
        val statusNote = if (turnOn && !nowOn) {
            when (outcome) {
                is TurnOutcome.Failure ->
                    " (${outcome.reason.name.lowercase(Locale.ROOT).replace('_', ' ')})"
                is TurnOutcome.Partial ->
                    " (partial — check Ghost Mode)"
                is TurnOutcome.Success -> ""
            }
        } else ""
        val reply = when (langTag) {
            "hi" -> if (turnOn) "घोस्ट मोड चालू करने का अनुरोध चलाया गया$statusNote।" else "घोस्ट मोड बंद कर दिया गया है।"
            "hinglish" -> if (turnOn) "Ghost Mode on kiya gaya$statusNote." else "Ghost Mode band kar diya hai."
            else -> if (turnOn) "Ghost Mode ${if (nowOn) "enabled" else "triggered"}$statusNote." else "Ghost Mode disabled."
        }
        return OieAgentCommandResult(
            reply = reply,
            actions = listOf(
                OieSuggestedAction("Undo", OieActionType.UNDO_AGENT_ACTION, undoToken = undoId),
                OieSuggestedAction("Open Ghost Mode", OieActionType.NAVIGATE_SCREEN, screenRoute = ROUTE_GHOST_MODE)
            )
        )
    }

    fun executeSettingToggleOnly(
        appCtx: Context,
        setting: String,
        turnOn: Boolean,
        langTag: String
    ): OieAgentCommandResult {
        val prefs = PreferenceManager(appCtx)
        return if (setting == "silence_unknown") {
            val prev = prefs.getBoolean(PreferenceManager.KEY_SILENCE_UNKNOWN, false)
            prefs.setBoolean(PreferenceManager.KEY_SILENCE_UNKNOWN, turnOn)
            val undoId = registerUndo { c ->
                PreferenceManager(c).setBoolean(PreferenceManager.KEY_SILENCE_UNKNOWN, prev)
                "Silence Unknown Callers restored to ${if (prev) "On" else "Off"}"
            }
            val reply = when (langTag) {
                "hi" -> if (turnOn) "अज्ञात कॉलर साइलेंस मोड चालू कर दिया गया है।" else "अज्ञात कॉलर साइलेंस मोड बंद कर दिया गया है।"
                "hinglish" -> if (turnOn) "Silence Unknown Callers ON kar diya hai." else "Silence Unknown Callers OFF kar diya hai."
                else -> if (turnOn) "Silence Unknown Callers is now enabled." else "Silence Unknown Callers is now disabled."
            }
            OieAgentCommandResult(
                reply = reply,
                actions = listOf(OieSuggestedAction("Undo", OieActionType.UNDO_AGENT_ACTION, undoToken = undoId))
            )
        } else {
            val prevEnabled = prefs.getBoolean(PreferenceManager.KEY_GLOBAL_SPAM_ENABLED, true)
            val prevMode = prefs.getString(PreferenceManager.KEY_GLOBAL_SPAM_ACTION_MODE, PreferenceManager.SPAM_ACTION_WARN)
                ?: PreferenceManager.SPAM_ACTION_WARN
            if (turnOn) {
                prefs.setBoolean(PreferenceManager.KEY_GLOBAL_SPAM_ENABLED, true)
                prefs.setString(PreferenceManager.KEY_GLOBAL_SPAM_ACTION_MODE, PreferenceManager.SPAM_ACTION_BLOCK)
            } else {
                prefs.setString(PreferenceManager.KEY_GLOBAL_SPAM_ACTION_MODE, PreferenceManager.SPAM_ACTION_WARN)
            }
            val undoId = registerUndo { c ->
                val p = PreferenceManager(c)
                p.setBoolean(PreferenceManager.KEY_GLOBAL_SPAM_ENABLED, prevEnabled)
                p.setString(PreferenceManager.KEY_GLOBAL_SPAM_ACTION_MODE, prevMode)
                "Restored Global Spam settings"
            }
            val reply = when (langTag) {
                "hi" -> if (turnOn) "ग्लोबल स्पैम ऑटो-ब्लॉक चालू कर दिया गया है।" else "ग्लोबल स्पैम ऑटो-ब्लॉक को केवल चेतावनी मोड पर सेट किया गया है।"
                "hinglish" -> if (turnOn) "Global Spam Auto-Block ON kar diya hai." else "Global Spam Auto-Block OFF (Warn mode) kar diya hai."
                else -> if (turnOn) "Global Spam Auto-Block is now enabled." else "Global Spam switched back to Warn & Label mode."
            }
            OieAgentCommandResult(
                reply = reply,
                actions = listOf(
                    OieSuggestedAction("Undo", OieActionType.UNDO_AGENT_ACTION, undoToken = undoId),
                    OieSuggestedAction("Spam Settings", OieActionType.NAVIGATE_SCREEN, screenRoute = ROUTE_GLOBAL_SPAM)
                )
            )
        }
    }

    fun executeConfirmedCall(
        appCtx: Context,
        phone: String,
        displayName: String,
        isWhatsApp: Boolean,
        isVideo: Boolean,
        langTag: String
    ): OieAgentCommandResult {
        if (isWhatsApp) {
            Handler(Looper.getMainLooper()).post {
                runCatching {
                    if (isVideo) {
                        startWhatsAppVideoCall(appCtx, phone) || startWhatsAppBusinessVideoCall(appCtx, phone)
                    } else {
                        startWhatsAppVoiceCall(appCtx, phone) || startWhatsAppBusinessVoiceCall(appCtx, phone)
                    }
                }
            }
            val kindLabel = if (isVideo) "WhatsApp video call" else "WhatsApp call"
            val reply = when (langTag) {
                "hi" -> "$displayName ($phone) को $kindLabel लगाया जा रहा है।"
                "hinglish" -> "$displayName ($phone) ko $kindLabel lagaya ja raha hai."
                else -> "Starting $kindLabel with $displayName ($phone)."
            }
            return OieAgentCommandResult(
                reply = reply,
                actions = listOf(
                    OieSuggestedAction("Dial Phone Instead", OieActionType.CALL_CONTACT, targetNumber = phone, title = displayName)
                )
            )
        }

        val hasCallPerm = ContextCompat.checkSelfPermission(appCtx, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
        Handler(Looper.getMainLooper()).post {
            runCatching {
                if (hasCallPerm) {
                    makeCall(appCtx, phone, null)
                } else {
                    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    appCtx.startActivity(dialIntent)
                }
            }
        }
        val reply = when (langTag) {
            "hi" -> "$displayName ($phone) को कॉल किया जा रहा है।"
            "hinglish" -> "$displayName ($phone) ko call lagaya ja raha hai."
            else -> if (hasCallPerm) "Calling $displayName ($phone)..." else "Opening dialer for $displayName ($phone)."
        }
        return OieAgentCommandResult(
            reply = reply,
            actions = listOf(
                OieSuggestedAction("Call $displayName", OieActionType.CALL_CONTACT, targetNumber = phone, title = displayName),
                OieSuggestedAction("SMS $displayName", OieActionType.OPEN_SMS_THREAD, address = phone, title = displayName)
            )
        )
    }

    fun executeConfirmedSms(
        appCtx: Context,
        phone: String,
        displayName: String,
        msgBody: String,
        langTag: String
    ): OieAgentCommandResult {
        val threadId = runCatching { Telephony.Threads.getOrCreateThreadId(appCtx, phone) }.getOrDefault(-1L)
        val hasSendPerm = ContextCompat.checkSelfPermission(appCtx, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED

        if (msgBody.isNotBlank() && hasSendPerm) {
            val sentOk = runCatching {
                val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    appCtx.getSystemService(SmsManager::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    SmsManager.getDefault()
                }
                smsManager?.sendTextMessage(phone, null, msgBody, null, null)
                val values = ContentValues().apply {
                    put(Telephony.Sms.ADDRESS, phone)
                    put(Telephony.Sms.BODY, msgBody)
                    put(Telephony.Sms.DATE, System.currentTimeMillis())
                    put(Telephony.Sms.READ, 1)
                    put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_SENT)
                    if (threadId > 0L) put(Telephony.Sms.THREAD_ID, threadId)
                }
                runCatching { appCtx.contentResolver.insert(Telephony.Sms.Sent.CONTENT_URI, values) }
                SmsEventBus.notifyNewSms(if (threadId > 0L) threadId else null)
                true
            }.getOrDefault(false)

            if (sentOk) {
                val reply = when (langTag) {
                    "hi" -> "$displayName को SMS भेजा गया: \"$msgBody\""
                    "hinglish" -> "$displayName ko SMS bhej diya gaya: \"$msgBody\""
                    else -> "Sent SMS to $displayName: \"$msgBody\""
                }
                return OieAgentCommandResult(
                    reply = reply,
                    actions = listOf(
                        OieSuggestedAction(
                            label = "Open Chat",
                            type = OieActionType.OPEN_SMS_THREAD,
                            threadId = threadId,
                            address = phone,
                            title = displayName
                        )
                    )
                )
            }
        }

        val reply = when (langTag) {
            "hi" -> "$displayName के साथ SMS चैट खोली जा रही है।"
            "hinglish" -> "$displayName ki SMS chat open kar raha hoon."
            else -> "Opening SMS conversation with $displayName."
        }
        return OieAgentCommandResult(
            reply = reply,
            actions = listOf(
                OieSuggestedAction(
                    label = "Open Chat",
                    type = OieActionType.OPEN_SMS_THREAD,
                    threadId = threadId,
                    address = phone,
                    title = displayName
                )
            ),
            pendingSmsThread = Triple(threadId, phone, displayName)
        )
    }

    private fun matchesNavigationIntent(q: String): Boolean {
        return q.contains("open ") || q.contains("go to ") || q.contains("show ") ||
            q.contains("kholo") || q.contains("dikhao") || q.contains("खोलो") || q.contains("दिखाओ")
    }

    private fun resolveScreenNavigation(q: String, langTag: String): OieAgentCommandResult? {
        val target: Pair<String, String> = when {
            q.contains("passbook") || q.contains("finance") ->
                ROUTE_FINANCE_PASSBOOK to "Finance Passbook"
            q.contains("offline ai") || q.contains("ai model") || q.contains("models") ->
                ROUTE_OFFLINE_AI to "Offline AI & Models"
            q.contains("favourite") || q.contains("favorite") || q.contains("fav") ->
                ROUTE_FAVOURITES to "Favourites"
            q.contains("blocked") || q.contains("blocklist") ->
                ROUTE_BLOCKED_NUMBERS to "Blocked Numbers"
            q.contains("ghost") ->
                ROUTE_GHOST_MODE to "Ghost Mode"
            q.contains("spam") ->
                ROUTE_GLOBAL_SPAM to "Global Spam Protection"
            q.contains("note") ->
                ROUTE_NOTES to "Notes"
            q.contains("fake call") ->
                ROUTE_FAKE_CALL to "Fake Call"
            q.contains("recent") || q.contains("call log") || q.contains("history") ->
                ROUTE_RECENTS to "Recents"
            q.contains("contact") ->
                ROUTE_CONTACTS to "Contacts"
            q.contains("sms") || q.contains("message") || q.contains("inbox") ->
                ROUTE_MESSAGES to "Messages"
            q.contains("setting") ->
                ROUTE_SETTINGS to "Settings"
            else -> return null
        }
        val (routeKey, label) = target
        val reply = when (langTag) {
            "hi" -> "$label खोल दिया गया है।"
            "hinglish" -> "$label open kar diya hai."
            else -> "Opened $label."
        }
        return OieAgentCommandResult(
            reply = reply,
            actions = listOf(
                OieSuggestedAction(
                    label = "Open $label",
                    type = OieActionType.NAVIGATE_SCREEN,
                    screenRoute = routeKey
                )
            ),
            pendingScreenRoute = routeKey
        )
    }

    private suspend fun tryExecuteFeatureOrBlockCommand(
        appCtx: Context,
        query: String,
        q: String,
        langTag: String
    ): OieAgentCommandResult? {
        val prefs = PreferenceManager(appCtx)

        // Block / Unblock last caller
        val wantsBlock = q.contains("block") || q.contains("ब्लॉक")
        val wantsUnblock = q.contains("unblock") || q.contains("अनब्लॉक")
        if ((wantsBlock || wantsUnblock) &&
            (q.contains("last caller") || q.contains("last call") || q.contains("recent") ||
                q.contains("aakhri") || q.contains("pichla") || q.contains("आखिरी"))
        ) {
            val hasLogPerm = ContextCompat.checkSelfPermission(
                appCtx, Manifest.permission.READ_CALL_LOG
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasLogPerm) {
                return OieAgentCommandResult(
                    reply = when (langTag) {
                        "hi" -> "कॉल लॉग अनुमति के बिना आखिरी कॉलर को ब्लॉक नहीं किया जा सकता।"
                        "hinglish" -> "Call log permission ke bina last caller check nahi ho paaya."
                        else -> "Call log permission is required to identify the last caller."
                    }
                )
            }
            val koin = runCatching { GlobalContext.getOrNull() }.getOrNull()
            val lastCall = runCatching {
                koin?.getOrNull<ICallLogRepository>()?.getCallLogs(limit = 1)?.firstOrNull()
            }.getOrNull()
            val num = lastCall?.number?.takeIf { it.isNotBlank() && !it.equals("Unknown", ignoreCase = true) }
                ?: return OieAgentCommandResult(
                    reply = when (langTag) {
                        "hi" -> "ब्लॉक करने के लिए कोई वैध हालिया नंबर नहीं मिला।"
                        "hinglish" -> "Block karne ke liye koi valid recent number nahi mila."
                        else -> "No valid recent caller number was found to block."
                    }
                )
            val label = lastCall.name?.takeIf { it.isNotBlank() } ?: num

            return if (wantsUnblock) {
                BlockedNumbersManager.unblock(appCtx, prefs, num)
                val undoId = registerUndo { c ->
                    BlockedNumbersManager.block(c, PreferenceManager(c), num)
                    "Re-blocked $label"
                }
                OieAgentCommandResult(
                    reply = when (langTag) {
                        "hi" -> "$label ($num) को अनब्लॉक कर दिया गया है।"
                        "hinglish" -> "$label ($num) ko unblock kar diya hai."
                        else -> "Unblocked $label ($num)."
                    },
                    actions = listOf(
                        OieSuggestedAction("Undo", OieActionType.UNDO_AGENT_ACTION, undoToken = undoId),
                        OieSuggestedAction("Blocked List", OieActionType.NAVIGATE_SCREEN, screenRoute = ROUTE_BLOCKED_NUMBERS)
                    )
                )
            } else {
                BlockedNumbersManager.block(appCtx, prefs, num)
                val undoId = registerUndo { c ->
                    BlockedNumbersManager.unblock(c, PreferenceManager(c), num)
                    "Unblocked $label"
                }
                OieAgentCommandResult(
                    reply = when (langTag) {
                        "hi" -> "आखिरी कॉलर $label ($num) को ब्लॉक कर दिया गया है।"
                        "hinglish" -> "Last caller $label ($num) ko block kar diya hai."
                        else -> "Blocked last caller $label ($num)."
                    },
                    actions = listOf(
                        OieSuggestedAction("Undo", OieActionType.UNDO_AGENT_ACTION, undoToken = undoId),
                        OieSuggestedAction("Blocked List", OieActionType.NAVIGATE_SCREEN, screenRoute = ROUTE_BLOCKED_NUMBERS)
                    )
                )
            }
        }

        val turnOn = q.contains("turn on") || q.contains("enable") || q.contains("activate") ||
            q.contains("start") || q.contains("on karo") || q.contains("chalu") || q.contains("चालू")
        val turnOff = q.contains("turn off") || q.contains("disable") || q.contains("deactivate") ||
            q.contains("stop") || q.contains("off karo") || q.contains("band karo") || q.contains("बंद")

        // Ghost Mode
        if (q.contains("ghost mode") || q.contains("ghost")) {
            if (!turnOn && !turnOff) return null
            val ghostGraph = runCatching { GhostEngine.get(appCtx) }.getOrNull()
                ?: return null
            val prevOn = ghostGraph.state.isOn.value
            val outcome = if (turnOn) ghostGraph.controller.turnOn() else ghostGraph.controller.turnOff()
            val undoId = registerUndo { c ->
                val ctl = GhostEngine.get(c).controller
                if (prevOn) ctl.turnOn() else ctl.turnOff()
                if (prevOn) "Ghost Mode restored On" else "Ghost Mode restored Off"
            }
            val nowOn = ghostGraph.state.isOn.value
            val statusNote = if (turnOn && !nowOn) {
                when (outcome) {
                    is TurnOutcome.Failure ->
                        " (${outcome.reason.name.lowercase(Locale.ROOT).replace('_', ' ')})"
                    is TurnOutcome.Partial ->
                        " (partial — check Ghost Mode)"
                    is TurnOutcome.Success -> ""
                }
            } else ""
            val reply = when (langTag) {
                "hi" -> if (turnOn) "घोस्ट मोड चालू करने का अनुरोध चलाया गया$statusNote।" else "घोस्ट मोड बंद कर दिया गया है।"
                "hinglish" -> if (turnOn) "Ghost Mode on kiya gaya$statusNote." else "Ghost Mode band kar diya hai."
                else -> if (turnOn) "Ghost Mode ${if (nowOn) "enabled" else "triggered"}$statusNote." else "Ghost Mode disabled."
            }
            return OieAgentCommandResult(
                reply = reply,
                actions = listOf(
                    OieSuggestedAction("Undo", OieActionType.UNDO_AGENT_ACTION, undoToken = undoId),
                    OieSuggestedAction("Open Ghost Mode", OieActionType.NAVIGATE_SCREEN, screenRoute = ROUTE_GHOST_MODE)
                )
            )
        }

        // Silence Unknown Callers
        if (q.contains("silence unknown") || (q.contains("unknown") && (q.contains("silence") || q.contains("mute")))) {
            if (!turnOn && !turnOff) return null
            val prev = prefs.getBoolean(PreferenceManager.KEY_SILENCE_UNKNOWN, false)
            val target = turnOn
            prefs.setBoolean(PreferenceManager.KEY_SILENCE_UNKNOWN, target)
            val undoId = registerUndo { c ->
                PreferenceManager(c).setBoolean(PreferenceManager.KEY_SILENCE_UNKNOWN, prev)
                "Silence Unknown Callers restored to ${if (prev) "On" else "Off"}"
            }
            val reply = when (langTag) {
                "hi" -> if (target) "अज्ञात कॉलर साइलेंस मोड चालू कर दिया गया है।" else "अज्ञात कॉलर साइलेंस मोड बंद कर दिया गया है।"
                "hinglish" -> if (target) "Silence Unknown Callers ON kar diya hai." else "Silence Unknown Callers OFF kar diya hai."
                else -> if (target) "Silence Unknown Callers is now enabled." else "Silence Unknown Callers is now disabled."
            }
            return OieAgentCommandResult(
                reply = reply,
                actions = listOf(
                    OieSuggestedAction("Undo", OieActionType.UNDO_AGENT_ACTION, undoToken = undoId)
                )
            )
        }

        // Global Spam Auto-Block
        if ((q.contains("spam") || q.contains("auto-block") || q.contains("auto block")) && (turnOn || turnOff)) {
            val prevEnabled = prefs.getBoolean(PreferenceManager.KEY_GLOBAL_SPAM_ENABLED, true)
            val prevMode = prefs.getString(PreferenceManager.KEY_GLOBAL_SPAM_ACTION_MODE, PreferenceManager.SPAM_ACTION_WARN)
                ?: PreferenceManager.SPAM_ACTION_WARN
            if (turnOn) {
                prefs.setBoolean(PreferenceManager.KEY_GLOBAL_SPAM_ENABLED, true)
                prefs.setString(PreferenceManager.KEY_GLOBAL_SPAM_ACTION_MODE, PreferenceManager.SPAM_ACTION_BLOCK)
            } else {
                prefs.setString(PreferenceManager.KEY_GLOBAL_SPAM_ACTION_MODE, PreferenceManager.SPAM_ACTION_WARN)
            }
            val undoId = registerUndo { c ->
                val p = PreferenceManager(c)
                p.setBoolean(PreferenceManager.KEY_GLOBAL_SPAM_ENABLED, prevEnabled)
                p.setString(PreferenceManager.KEY_GLOBAL_SPAM_ACTION_MODE, prevMode)
                "Restored Global Spam settings"
            }
            val reply = when (langTag) {
                "hi" -> if (turnOn) "ग्लोबल स्पैम ऑटो-ब्लॉक चालू कर दिया गया है।" else "ग्लोबल स्पैम ऑटो-ब्लॉक को केवल चेतावनी मोड पर सेट किया गया है।"
                "hinglish" -> if (turnOn) "Global Spam Auto-Block ON kar diya hai." else "Global Spam Auto-Block OFF (Warn mode) kar diya hai."
                else -> if (turnOn) "Global Spam Auto-Block is now enabled." else "Global Spam switched back to Warn & Label mode."
            }
            return OieAgentCommandResult(
                reply = reply,
                actions = listOf(
                    OieSuggestedAction("Undo", OieActionType.UNDO_AGENT_ACTION, undoToken = undoId),
                    OieSuggestedAction("Spam Settings", OieActionType.NAVIGATE_SCREEN, screenRoute = ROUTE_GLOBAL_SPAM)
                )
            )
        }

        return null
    }

    private fun tryScheduleFakeCall(
        appCtx: Context,
        query: String,
        q: String,
        langTag: String
    ): OieAgentCommandResult? {
        val delaySecsMatch = Regex("""in\s+(\d+)\s*(sec|secs|second|seconds|s)\b""", RegexOption.IGNORE_CASE).find(q)
        val delayMinsMatch = Regex("""(\d+)\s*(min|mins|minute|minutes|m)\b""", RegexOption.IGNORE_CASE).find(q)
        val delayMillis = when {
            delaySecsMatch != null -> (delaySecsMatch.groupValues[1].toLongOrNull() ?: 30L).coerceIn(5L, 3600L) * 1000L
            delayMinsMatch != null -> (delayMinsMatch.groupValues[1].toLongOrNull() ?: 2L).coerceIn(1L, 120L) * 60_000L
            else -> 60_000L
        }

        val nameFromEnglish = Regex(
            """fake call(?:\s+from)?\s+([A-Za-z0-9\u0900-\u097F ._-]+?)(?:\s+in\s+\d+|\s*$)""",
            RegexOption.IGNORE_CASE
        ).find(query)?.groupValues?.getOrNull(1)?.trim()
        val nameFromHindi = Regex(
            """([A-Za-z0-9\u0900-\u097F ._-]+?)\s+se\s+fake call""",
            RegexOption.IGNORE_CASE
        ).find(query)?.groupValues?.getOrNull(1)?.trim()

        val callerName = (nameFromEnglish ?: nameFromHindi)
            ?.replace(Regex("""^(from|a|the)\s+""", RegexOption.IGNORE_CASE), "")
            ?.trim()
            ?.takeIf { it.isNotBlank() } ?: "Boss"

        val triggerAt = System.currentTimeMillis() + delayMillis
        val cal = Calendar.getInstance().apply { timeInMillis = triggerAt }
        val entryId = UUID.randomUUID().toString()
        val entry = FakeCallEntry(
            id = entryId,
            displayName = callerName,
            phoneNumber = "",
            hour = cal.get(Calendar.HOUR_OF_DAY),
            minute = cal.get(Calendar.MINUTE),
            enabled = true,
            triggerAt = triggerAt,
            isTimerBased = true,
            timerDelayMillis = delayMillis
        )
        val prefs = PreferenceManager(appCtx)
        FakeCallManager.addEntry(appCtx, prefs, entry, triggerAt)

        val undoId = registerUndo { c ->
            FakeCallManager.removeEntry(c, PreferenceManager(c), entryId)
            "Cancelled fake call from $callerName"
        }

        val timeLabel = if (delayMillis < 60_000L) "${delayMillis / 1000L}s" else "${delayMillis / 60_000L} min"
        val reply = when (langTag) {
            "hi" -> "$callerName की नकली कॉल $timeLabel में सेट कर दी गई है।"
            "hinglish" -> "$callerName se fake call $timeLabel mein schedule kar di hai."
            else -> "Scheduled a fake call from $callerName in $timeLabel."
        }
        return OieAgentCommandResult(
            reply = reply,
            actions = listOf(
                OieSuggestedAction("Undo", OieActionType.UNDO_AGENT_ACTION, undoToken = undoId),
                OieSuggestedAction("Fake Calls", OieActionType.OPEN_FAKE_CALL)
            )
        )
    }

    private fun matchesNoteCreationIntent(q: String): Boolean {
        return q.startsWith("save note") || q.startsWith("create note") || q.startsWith("add note") ||
            q.startsWith("take a note") || q.contains("note save") || q.contains("note likh") ||
            q.startsWith("note:")
    }

    private fun trySaveNote(appCtx: Context, query: String, langTag: String): OieAgentCommandResult? {
        val body = query
            .replace(
                Regex("""^(?:save\s+a?\s*note|create\s+a?\s*note|add\s+a?\s*note|take\s+a?\s*note|note\s+save\s+karo|note\s+likho|note)\s*[:\-]?\s*""", RegexOption.IGNORE_CASE),
                ""
            )
            .trim()
        if (body.isBlank()) return null

        val noteName = "Oie Ai Note"
        val noteKey = (System.currentTimeMillis() / 1000L).toString()
        NoteManager.writeNote(appCtx, noteName, noteKey, body)

        val undoId = registerUndo { c ->
            NoteManager.deleteNote(c, noteName, noteKey)
            "Deleted saved note"
        }

        val reply = when (langTag) {
            "hi" -> "नोट सेव हो गया है: \"$body\""
            "hinglish" -> "Note save ho gaya hai: \"$body\""
            else -> "Saved note: \"$body\""
        }
        return OieAgentCommandResult(
            reply = reply,
            actions = listOf(
                OieSuggestedAction("Undo", OieActionType.UNDO_AGENT_ACTION, undoToken = undoId),
                OieSuggestedAction("Open Notes", OieActionType.OPEN_NOTES)
            )
        )
    }

    private fun matchesCallCommand(q: String): Boolean {
        if (q.contains("last call") || q.contains("missed") || q.contains("history") ||
            q.contains("kiska") || q.contains("fake call") || q.contains("who called")
        ) {
            return false
        }
        return q.startsWith("call ") || q.startsWith("dial ") ||
            q.contains("whatsapp call") || q.contains("whatsapp video call") ||
            q.contains("call lagao") || q.contains("call karo") || q.contains("फोन लगाओ") || q.contains("कॉल करो")
    }

    private suspend fun tryPlaceCall(
        appCtx: Context,
        query: String,
        q: String,
        langTag: String
    ): OieAgentCommandResult? {
        val isWhatsApp = q.contains("whatsapp") || q.contains("wa ")
        val isVideo = q.contains("video")

        val rawTarget = query
            .replace(Regex("""^(?:please\s+)?(?:whatsapp\s+(?:video|voice)?\s*call|video\s+call|call|dial)\s+(?:to\s+)?""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\b(?:ko\s+)?(?:whatsapp\s+(?:video\s+)?)?(?:call\s+lagao|call\s+karo|lagao|karo|फोन\s+लगाओ|कॉल\s+करो)\b""", RegexOption.IGNORE_CASE), "")
            .trim()
        if (rawTarget.isBlank()) return null

        val resolved = resolveRecipient(appCtx, rawTarget)
        val phone = resolved?.second
        val displayName = resolved?.first ?: rawTarget

        if (phone.isNullOrBlank()) {
            return OieAgentCommandResult(
                reply = when (langTag) {
                    "hi" -> "\"$rawTarget\" नाम का कोई कॉन्टैक्ट या नंबर नहीं मिला।"
                    "hinglish" -> "\"$rawTarget\" naam ka koi contact ya phone number nahi mila."
                    else -> "I couldn't find a saved contact or phone number for \"$rawTarget\"."
                }
            )
        }

        if (isWhatsApp) {
            var launched = false
            Handler(Looper.getMainLooper()).post {
                runCatching {
                    launched = if (isVideo) {
                        startWhatsAppVideoCall(appCtx, phone) || startWhatsAppBusinessVideoCall(appCtx, phone)
                    } else {
                        startWhatsAppVoiceCall(appCtx, phone) || startWhatsAppBusinessVoiceCall(appCtx, phone)
                    }
                }
            }
            val kindLabel = if (isVideo) "WhatsApp video call" else "WhatsApp call"
            val reply = when (langTag) {
                "hi" -> "$displayName ($phone) को $kindLabel लगाया जा रहा है।"
                "hinglish" -> "$displayName ($phone) ko $kindLabel lagaya ja raha hai."
                else -> "Starting $kindLabel with $displayName ($phone)."
            }
            return OieAgentCommandResult(
                reply = reply,
                actions = listOf(
                    OieSuggestedAction("Dial Phone Instead", OieActionType.CALL_CONTACT, targetNumber = phone, title = displayName)
                )
            )
        }

        val hasCallPerm = ContextCompat.checkSelfPermission(appCtx, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
        Handler(Looper.getMainLooper()).post {
            runCatching {
                if (hasCallPerm) {
                    makeCall(appCtx, phone, null)
                } else {
                    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    appCtx.startActivity(dialIntent)
                }
            }
        }
        val reply = when (langTag) {
            "hi" -> "$displayName ($phone) को कॉल किया जा रहा है।"
            "hinglish" -> "$displayName ($phone) ko call lagaya ja raha hai."
            else -> if (hasCallPerm) "Calling $displayName ($phone)..." else "Opening dialer for $displayName ($phone)."
        }
        return OieAgentCommandResult(
            reply = reply,
            actions = listOf(
                OieSuggestedAction("Call $displayName", OieActionType.CALL_CONTACT, targetNumber = phone, title = displayName),
                OieSuggestedAction("SMS $displayName", OieActionType.OPEN_SMS_THREAD, address = phone, title = displayName)
            )
        )
    }

    private fun matchesSmsCommand(q: String): Boolean {
        if (q.contains("unread") || q.contains("summarize") || q.contains("upi") || q.contains("bank")) return false
        return q.startsWith("send sms") || q.startsWith("send message") || q.startsWith("sms ") ||
            q.startsWith("text ") || q.startsWith("message ") ||
            q.contains("message bhejo") || q.contains("sms bhejo") || q.contains("मैसेज भेजो")
    }

    private suspend fun trySendOrOpenSms(
        appCtx: Context,
        query: String,
        q: String,
        langTag: String
    ): OieAgentCommandResult? {
        // Pattern 1: "Send SMS/message to <Name> saying <Body>"
        val englishMatch = Regex(
            """^(?:send\s+(?:an?\s+)?(?:sms|message|text)|message|text|sms)\s+(?:to\s+)?(.+?)(?:\s+(?:saying|that|with\s+text|message)\s+(.+))?$""",
            RegexOption.IGNORE_CASE
        ).find(query)

        // Pattern 2: "<Name> ko message/sms bhejo [Body]"
        val hinglishMatch = Regex(
            """^(.+?)\s+ko\s+(?:sms|message)\s+bhejo(?:\s+(?:ki|likho|saying)?\s*(.+))?$""",
            RegexOption.IGNORE_CASE
        ).find(query)

        val targetRaw = (hinglishMatch?.groupValues?.getOrNull(1) ?: englishMatch?.groupValues?.getOrNull(1))?.trim().orEmpty()
        val msgBody = (hinglishMatch?.groupValues?.getOrNull(2) ?: englishMatch?.groupValues?.getOrNull(2))?.trim().orEmpty()
        if (targetRaw.isBlank()) return null

        val resolved = resolveRecipient(appCtx, targetRaw)
        val phone = resolved?.second
        val displayName = resolved?.first ?: targetRaw

        if (phone.isNullOrBlank()) {
            return OieAgentCommandResult(
                reply = when (langTag) {
                    "hi" -> "\"$targetRaw\" के लिए कोई फोन नंबर नहीं मिला।"
                    "hinglish" -> "\"$targetRaw\" ke liye koi contact number nahi mila."
                    else -> "Could not find a phone number for \"$targetRaw\"."
                }
            )
        }

        val threadId = runCatching { Telephony.Threads.getOrCreateThreadId(appCtx, phone) }.getOrDefault(-1L)
        val hasSendPerm = ContextCompat.checkSelfPermission(appCtx, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED

        if (msgBody.isNotBlank() && hasSendPerm) {
            val sentOk = runCatching {
                val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    appCtx.getSystemService(SmsManager::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    SmsManager.getDefault()
                }
                smsManager?.sendTextMessage(phone, null, msgBody, null, null)
                val values = ContentValues().apply {
                    put(Telephony.Sms.ADDRESS, phone)
                    put(Telephony.Sms.BODY, msgBody)
                    put(Telephony.Sms.DATE, System.currentTimeMillis())
                    put(Telephony.Sms.READ, 1)
                    put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_SENT)
                    if (threadId > 0L) put(Telephony.Sms.THREAD_ID, threadId)
                }
                runCatching { appCtx.contentResolver.insert(Telephony.Sms.Sent.CONTENT_URI, values) }
                SmsEventBus.notifyNewSms(if (threadId > 0L) threadId else null)
                true
            }.getOrDefault(false)

            if (sentOk) {
                val reply = when (langTag) {
                    "hi" -> "$displayName को SMS भेजा गया: \"$msgBody\""
                    "hinglish" -> "$displayName ko SMS bhej diya gaya: \"$msgBody\""
                    else -> "Sent SMS to $displayName: \"$msgBody\""
                }
                return OieAgentCommandResult(
                    reply = reply,
                    actions = listOf(
                        OieSuggestedAction(
                            label = "Open Chat",
                            type = OieActionType.OPEN_SMS_THREAD,
                            threadId = threadId,
                            address = phone,
                            title = displayName
                        )
                    )
                )
            }
        }

        val reply = when (langTag) {
            "hi" -> "$displayName के साथ SMS चैट खोली जा रही है।"
            "hinglish" -> "$displayName ki SMS chat open kar raha hoon."
            else -> "Opening SMS conversation with $displayName."
        }
        return OieAgentCommandResult(
            reply = reply,
            actions = listOf(
                OieSuggestedAction(
                    label = "Open Chat",
                    type = OieActionType.OPEN_SMS_THREAD,
                    threadId = threadId,
                    address = phone,
                    title = displayName
                )
            ),
            pendingSmsThread = Triple(threadId, phone, displayName)
        )
    }

    private suspend fun resolveRecipient(appCtx: Context, rawTarget: String): Pair<String, String>? {
        val trimmed = rawTarget.trim()
        val digitsOnly = trimmed.filter { it.isDigit() || it == '+' }
        if (digitsOnly.count { it.isDigit() } >= 6 && trimmed.count { it.isLetter() } <= 1) {
            return trimmed to digitsOnly
        }
        val hasContacts = ContextCompat.checkSelfPermission(
            appCtx, Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (hasContacts) {
            val koin = runCatching { GlobalContext.getOrNull() }.getOrNull()
            val rawContacts: List<Contact> = runCatching {
                koin?.getOrNull<IContactsRepository>()?.getContacts().orEmpty()
            }.getOrDefault(emptyList())
            val contacts = HiddenContactGuard.filterVisibleContacts(appCtx, rawContacts)
            val qLower = trimmed.lowercase(Locale.ROOT)
            val best = contacts.firstOrNull { it.name.trim().equals(trimmed, ignoreCase = true) && it.phoneNumbers.isNotEmpty() }
                ?: contacts.firstOrNull { it.name.lowercase(Locale.ROOT).startsWith(qLower) && it.phoneNumbers.isNotEmpty() }
                ?: contacts.firstOrNull { it.name.lowercase(Locale.ROOT).contains(qLower) && it.phoneNumbers.isNotEmpty() }
            if (best != null) {
                return best.name to best.phoneNumbers.first()
            }
        }
        val hasCallLog = ContextCompat.checkSelfPermission(
            appCtx, Manifest.permission.READ_CALL_LOG
        ) == PackageManager.PERMISSION_GRANTED
        if (hasCallLog) {
            val koin = runCatching { GlobalContext.getOrNull() }.getOrNull()
            val rawLogs = runCatching {
                koin?.getOrNull<ICallLogRepository>()?.getCallLogs(limit = 50).orEmpty()
            }.getOrDefault(emptyList())
            val logs = HiddenContactGuard.filterVisibleCallLogs(appCtx, rawLogs)
            val qLower = trimmed.lowercase(Locale.ROOT)
            val matchedLog = logs.firstOrNull {
                !it.name.isNullOrBlank() && it.name.lowercase(Locale.ROOT).contains(qLower) && it.number.isNotBlank()
            }
            if (matchedLog != null) {
                return (matchedLog.name ?: matchedLog.number) to matchedLog.number
            }
        }
        return null
    }
}
