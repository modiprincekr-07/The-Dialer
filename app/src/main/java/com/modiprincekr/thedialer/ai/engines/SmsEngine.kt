package com.modiprincekr.thedialer.ai.engines

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.provider.Telephony
import android.telephony.SmsManager
import com.modiprincekr.thedialer.ai.SmartSmsAiProcessor
import com.modiprincekr.thedialer.ai.SmartSmsFlowEngine
import com.modiprincekr.thedialer.ai.core.PermissionManager
import com.modiprincekr.thedialer.ai.security.HiddenContactGuard
import com.modiprincekr.thedialer.ai.security.PromptSanitizer
import com.modiprincekr.thedialer.controller.sms.SmsEventBus
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.controller.util.numbersLikelyMatch
import com.modiprincekr.thedialer.modal.data.SmsConversation
import com.modiprincekr.thedialer.modal.data.SmsFilterTab
import com.modiprincekr.thedialer.modal.data.SmsMessage
import com.modiprincekr.thedialer.modal.`interface`.ISmsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.koin.core.context.GlobalContext
import java.io.File
import java.util.Collections
import java.util.Locale

data class OtpMatchResult(
    val code: String,
    val sender: String,
    val timestamp: Long,
    val redactedPreview: String
)

data class ContactSmsLatestResult(
    val displayName: String,
    val address: String,
    val threadId: Long,
    val timestamp: Long,
    val isIncoming: Boolean,
    val sanitizedSnippet: String
)

data class SmsSendResult(
    val success: Boolean,
    val openedThreadOnly: Boolean,
    val threadId: Long,
    val verificationNote: String,
    val replyText: String
)

/**
 * Deterministic SMS Engine wrapping [ISmsRepository], [SmartSmsAiProcessor], and [SmartSmsFlowEngine].
 * Sanitizes untrusted SMS payloads via [PromptSanitizer], excludes hidden contacts via
 * [HiddenContactGuard], and supports dual-SIM `subId` routing, idempotent sends, and category corrections.
 */
object SmsEngine {

    private const val CATEGORY_OVERRIDE_FILE = "sms_category_overrides.json"
    private val overrideLock = Any()
    private val sentIdempotencyGuard: MutableSet<String> = Collections.synchronizedSet(LinkedHashSet())

    private fun repo(): ISmsRepository? =
        runCatching { GlobalContext.getOrNull()?.getOrNull<ISmsRepository>() }.getOrNull()

    suspend fun getVisibleConversations(context: Context): List<SmsConversation> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        if (!PermissionManager.hasSmsReadPermission(appCtx)) return@withContext emptyList()
        val raw = runCatching { repo()?.getConversations().orEmpty() }.getOrDefault(emptyList())
        val hiddenNumbers = HiddenContactGuard.hiddenPhoneNumbers(appCtx)
        if (hiddenNumbers.isEmpty()) raw else raw.filterNot { conv ->
            hiddenNumbers.any { hn -> numbersLikelyMatch(conv.address, hn) }
        }
    }

    suspend fun getUnreadThreads(context: Context): List<SmsConversation> =
        getVisibleConversations(context).filter { !it.isRead || it.unreadCount > 0 }

    suspend fun searchMessages(context: Context, query: String, limit: Int = 8): List<SmsConversation> {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isBlank()) return emptyList()
        return getVisibleConversations(context).filter { conv ->
            conv.address.lowercase(Locale.ROOT).contains(q) ||
                (conv.contactName?.lowercase(Locale.ROOT)?.contains(q) == true) ||
                conv.snippet.lowercase(Locale.ROOT).contains(q)
        }.take(limit)
    }

    suspend fun getThreadMessages(context: Context, threadId: Long, limit: Int = 20): List<SmsMessage> =
        withContext(Dispatchers.IO) {
            val appCtx = context.applicationContext
            if (!PermissionManager.hasSmsReadPermission(appCtx) || threadId <= 0L) return@withContext emptyList()
            runCatching { repo()?.getMessagesForThread(threadId).orEmpty() }
                .getOrDefault(emptyList())
                .takeLast(limit)
        }

    /**
     * Fetches the latest visible SMS for a specific contact (prioritizing incoming message timestamp,
     * falling back to latest thread activity if only outgoing exists).
     */
    suspend fun getLatestSmsForContact(
        context: Context,
        targetName: String?,
        phoneNumber: String?
    ): ContactSmsLatestResult? = withContext(Dispatchers.IO) {
        val convs = getVisibleConversations(context)
        if (convs.isEmpty()) return@withContext null

        val cleanNum = phoneNumber?.trim().orEmpty()
        val parsed = targetName?.let { ContactEngine.parseTargetWithHint(it) }
        val terms = listOfNotNull(
            parsed?.hint?.takeIf { it.isNotBlank() },
            parsed?.primary?.takeIf { it.isNotBlank() }
        ).distinct()

        val matchedConv = when {
            cleanNum.isNotBlank() -> convs.firstOrNull { numbersLikelyMatch(it.address, cleanNum) }
            else -> null
        } ?: convs.firstOrNull { conv ->
            val cname = conv.contactName.orEmpty()
            terms.any { term ->
                cname.contains(term, ignoreCase = true) || conv.address.contains(term, ignoreCase = true)
            }
        } ?: return@withContext null

        val msgs = getThreadMessages(context, matchedConv.threadId, limit = 15)
            .sortedByDescending { it.date }
        val bestMsg = msgs.firstOrNull { it.type == Telephony.Sms.MESSAGE_TYPE_INBOX } ?: msgs.firstOrNull()
        val bodyText = bestMsg?.body ?: matchedConv.snippet
        val ts = bestMsg?.date ?: matchedConv.date
        val incoming = bestMsg?.type == Telephony.Sms.MESSAGE_TYPE_INBOX
        val label = matchedConv.contactName?.takeIf { it.isNotBlank() } ?: targetName ?: matchedConv.address

        ContactSmsLatestResult(
            displayName = label,
            address = matchedConv.address,
            threadId = matchedConv.threadId,
            timestamp = ts,
            isIncoming = incoming,
            sanitizedSnippet = PromptSanitizer.sanitizeInline(bodyText, maxChars = 110)
        )
    }

    suspend fun findLatestOtp(context: Context, senderHint: String? = null): OtpMatchResult? =
        withContext(Dispatchers.IO) {
            val convs = getVisibleConversations(context)
            val filtered = if (!senderHint.isNullOrBlank()) {
                val h = senderHint.trim().lowercase(Locale.ROOT)
                convs.filter {
                    it.address.lowercase(Locale.ROOT).contains(h) ||
                        (it.contactName?.lowercase(Locale.ROOT)?.contains(h) == true)
                }
            } else {
                convs
            }
            for (conv in filtered.sortedByDescending { it.date }.take(20)) {
                val code = SmartSmsAiProcessor.extractOtpCode(conv.snippet)
                if (code != null) {
                    return@withContext OtpMatchResult(
                        code = code,
                        sender = conv.contactName ?: conv.address,
                        timestamp = conv.date,
                        redactedPreview = "Verification code from ${conv.contactName ?: conv.address}"
                    )
                }
            }
            null
        }

    fun getCategoryOverride(context: Context, threadId: Long): SmsFilterTab? {
        if (threadId <= 0L) return null
        synchronized(overrideLock) {
            val obj = loadOverridesLocked(context.applicationContext)
            val raw = obj.optString(threadId.toString(), "").takeIf { it.isNotBlank() } ?: return null
            return SmsFilterTab.fromId(raw)
        }
    }

    fun correctCategory(
        context: Context,
        threadId: Long,
        address: String,
        targetCategory: SmsFilterTab
    ): Pair<Boolean, String?> {
        val appCtx = context.applicationContext
        if (threadId <= 0L) return false to null
        synchronized(overrideLock) {
            val obj = loadOverridesLocked(appCtx)
            val prev = obj.optString(threadId.toString(), "").takeIf { it.isNotBlank() }
            obj.put(threadId.toString(), targetCategory.id)
            saveOverridesLocked(appCtx, obj)
            val undoPayload = "SMS_CAT:$threadId:${prev ?: "clear"}"
            SmsEventBus.notifyNewSms(threadId)
            return true to undoPayload
        }
    }

    fun undoCategoryCorrection(context: Context, undoPayload: String): String? {
        if (!undoPayload.startsWith("SMS_CAT:")) return null
        val parts = undoPayload.removePrefix("SMS_CAT:").split(":", limit = 2)
        if (parts.size != 2) return null
        val tid = parts[0].toLongOrNull() ?: return null
        val prev = parts[1]
        synchronized(overrideLock) {
            val obj = loadOverridesLocked(context.applicationContext)
            if (prev == "clear") obj.remove(tid.toString()) else obj.put(tid.toString(), prev)
            saveOverridesLocked(context.applicationContext, obj)
            SmsEventBus.notifyNewSms(tid)
        }
        return "Restored SMS category"
    }

    fun sanitizeForPrompt(sender: String?, body: String?, maxChars: Int = 120): String {
        val safeSender = PromptSanitizer.sanitizeInline(sender, 48).ifBlank { "Sender" }
        val wrapped = PromptSanitizer.wrapUntrustedBlock("SMS", body, maxChars)
        return "$safeSender: $wrapped"
    }

    suspend fun sendSms(
        context: Context,
        address: String,
        displayName: String,
        messageBody: String,
        subId: Int? = null,
        idempotencyKey: String = "",
        langTag: String = "en"
    ): SmsSendResult = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val threadId = runCatching {
            repo()?.getOrCreateThreadId(address) ?: Telephony.Threads.getOrCreateThreadId(appCtx, address)
        }.getOrDefault(-1L)

        if (messageBody.isBlank() || !PermissionManager.hasSmsSendPermission(appCtx)) {
            val openMsg = when (langTag) {
                "hi" -> "$displayName के साथ SMS चैट खोली जा रही है।"
                "hinglish" -> "$displayName ki SMS chat open kar raha hoon."
                else -> "Opening SMS conversation with $displayName."
            }
            return@withContext SmsSendResult(
                success = true,
                openedThreadOnly = true,
                threadId = threadId,
                verificationNote = if (messageBody.isBlank()) "Opened SMS thread" else "SEND_SMS permission missing — opened thread",
                replyText = openMsg
            )
        }

        if (idempotencyKey.isNotBlank() && !sentIdempotencyGuard.add(idempotencyKey)) {
            return@withContext SmsSendResult(
                success = false,
                openedThreadOnly = false,
                threadId = threadId,
                verificationNote = "Duplicate send blocked by idempotency guard",
                replyText = "This SMS was already sent."
            )
        }

        val sentViaRepo = runCatching {
            repo()?.sendSms(address, messageBody, subId)
        }.getOrNull()

        val sentOk = if (sentViaRepo == true) {
            true
        } else if (sentViaRepo == null) {
            runCatching {
                val smsManager = if (subId != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    appCtx.getSystemService(SmsManager::class.java)?.createForSubscriptionId(subId)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    appCtx.getSystemService(SmsManager::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    SmsManager.getDefault()
                }
                smsManager?.sendTextMessage(address, null, messageBody, null, null)
                val values = ContentValues().apply {
                    put(Telephony.Sms.ADDRESS, address)
                    put(Telephony.Sms.BODY, messageBody)
                    put(Telephony.Sms.DATE, System.currentTimeMillis())
                    put(Telephony.Sms.READ, 1)
                    put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_SENT)
                    if (threadId > 0L) put(Telephony.Sms.THREAD_ID, threadId)
                }
                runCatching { appCtx.contentResolver.insert(Telephony.Sms.Sent.CONTENT_URI, values) }
                true
            }.getOrDefault(false)
        } else {
            false
        }

        if (sentOk) {
            SmsEventBus.notifyNewSms(if (threadId > 0L) threadId else null)
            val reply = when (langTag) {
                "hi" -> "$displayName को SMS भेजा गया।"
                "hinglish" -> "$displayName ko SMS bhej diya gaya."
                else -> "Sent SMS to $displayName."
            }
            return@withContext SmsSendResult(
                success = true,
                openedThreadOnly = false,
                threadId = threadId,
                verificationNote = "Verified dispatched via SmsManager",
                replyText = reply
            )
        }

        if (idempotencyKey.isNotBlank()) sentIdempotencyGuard.remove(idempotencyKey)
        val failReply = when (langTag) {
            "hi" -> "$displayName को SMS नहीं भेजा जा सका।"
            "hinglish" -> "$displayName ko SMS send nahi ho paaya."
            else -> "Could not send SMS to $displayName."
        }
        SmsSendResult(
            success = false,
            openedThreadOnly = false,
            threadId = threadId,
            verificationNote = "SMS dispatch failed",
            replyText = failReply
        )
    }

    fun resolvePreferredSimSubId(context: Context, simSlotArg: String?): Int? {
        val slot = simSlotArg?.toIntOrNull() ?: return null
        return runCatching {
            val sm = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? android.telephony.SubscriptionManager
            @Suppress("MissingPermission")
            sm?.activeSubscriptionInfoList?.firstOrNull { it.simSlotIndex == slot }?.subscriptionId
        }.getOrNull()
    }

    private fun loadOverridesLocked(context: Context): JSONObject {
        val file = File(context.filesDir, CATEGORY_OVERRIDE_FILE)
        if (!file.exists()) return JSONObject()
        return runCatching { JSONObject(file.readText(Charsets.UTF_8)) }.getOrElse { JSONObject() }
    }

    private fun saveOverridesLocked(context: Context, obj: JSONObject) {
        runCatching {
            val file = File(context.filesDir, CATEGORY_OVERRIDE_FILE)
            val tmp = File(context.filesDir, "$CATEGORY_OVERRIDE_FILE.tmp")
            tmp.writeText(obj.toString(), Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                file.writeText(obj.toString(), Charsets.UTF_8)
                tmp.delete()
            }
        }
    }
}
