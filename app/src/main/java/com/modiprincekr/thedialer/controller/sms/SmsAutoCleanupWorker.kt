package com.modiprincekr.thedialer.controller.sms

import android.content.Context
import android.net.Uri
import android.provider.Telephony
import androidx.work.Configuration
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.modiprincekr.thedialer.ai.SmartSmsAiProcessor
import com.modiprincekr.thedialer.controller.util.DefaultSmsManager
import com.modiprincekr.thedialer.controller.util.FinanceSmsParser
import com.modiprincekr.thedialer.controller.util.GlobalSpamEngine
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.controller.util.SmsBinRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * Periodic worker that safely expires old OTPs (`24h` / `7d`) and Promotional SMS (`7d` / `30d`).
 * Only deletes/bins system SMS rows when The Dialer holds the Default SMS role, never runs
 * during process startup via WorkManagerInitializer, and safely excludes starred messages and contacts.
 */
class SmsAutoCleanupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        executeCleanup(applicationContext)
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "smart_sms_auto_cleanup"
        private const val HOUR_MS = 60L * 60L * 1000L
        private const val DAY_MS = 24L * HOUR_MS

        private fun getWorkManagerSafely(context: Context): WorkManager? = runCatching {
            val appCtx = context.applicationContext
            if (!WorkManager.isInitialized()) {
                WorkManager.initialize(appCtx, Configuration.Builder().build())
            }
            WorkManager.getInstance(appCtx)
        }.getOrNull()

        fun ensureScheduled(context: Context) {
            runCatching {
                val prefs = PreferenceManager(context.applicationContext)
                val otpRule = prefs.getString(PreferenceManager.KEY_SMS_AUTO_DELETE_OTP, "off") ?: "off"
                val promoRule = prefs.getString(PreferenceManager.KEY_SMS_AUTO_DELETE_PROMO, "off") ?: "off"
                val wm = getWorkManagerSafely(context) ?: return@runCatching

                if (otpRule == "off" && promoRule == "off") {
                    wm.cancelUniqueWork(WORK_NAME)
                    return@runCatching
                }

                val req = PeriodicWorkRequestBuilder<SmsAutoCleanupWorker>(12, TimeUnit.HOURS).build()
                wm.enqueueUniquePeriodicWork(
                    WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    req
                )
            }
        }

        suspend fun executeCleanup(context: Context): Int = withContext(Dispatchers.IO) {
            val appCtx = context.applicationContext
            if (!DefaultSmsManager.isDefaultSms(appCtx)) return@withContext 0

            val prefs = PreferenceManager(appCtx)
            val otpRule = prefs.getString(PreferenceManager.KEY_SMS_AUTO_DELETE_OTP, "off") ?: "off"
            val promoRule = prefs.getString(PreferenceManager.KEY_SMS_AUTO_DELETE_PROMO, "off") ?: "off"

            val otpMaxAgeMs = when (otpRule) {
                "24h" -> 24L * HOUR_MS
                "7d" -> 7L * DAY_MS
                else -> -1L
            }
            val promoMaxAgeMs = when (promoRule) {
                "7d" -> 7L * DAY_MS
                "30d" -> 30L * DAY_MS
                else -> -1L
            }

            if (otpMaxAgeMs <= 0L && promoMaxAgeMs <= 0L) return@withContext 0

            val now = System.currentTimeMillis()
            val starredIds = runCatching { prefs.getStarredSmsMessages().toSet() }.getOrDefault(emptySet())
            val moveToBin = prefs.getBoolean(PreferenceManager.KEY_SMS_MOVE_TO_TRASH, true)
            val toDeleteIds = ArrayList<Long>()
            val binnedThreads = HashSet<Long>()
            val contactCache = HashMap<String, Boolean>()

            runCatching {
                appCtx.contentResolver.query(
                    Telephony.Sms.Inbox.CONTENT_URI,
                    arrayOf(
                        Telephony.Sms._ID,
                        Telephony.Sms.THREAD_ID,
                        Telephony.Sms.ADDRESS,
                        Telephony.Sms.BODY,
                        Telephony.Sms.DATE
                    ),
                    null,
                    null,
                    "${Telephony.Sms.DATE} ASC"
                )?.use { cursor ->
                    val idIdx = cursor.getColumnIndex(Telephony.Sms._ID)
                    val threadIdx = cursor.getColumnIndex(Telephony.Sms.THREAD_ID)
                    val addrIdx = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
                    val bodyIdx = cursor.getColumnIndex(Telephony.Sms.BODY)
                    val dateIdx = cursor.getColumnIndex(Telephony.Sms.DATE)

                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idIdx)
                        if (starredIds.contains(id)) continue

                        val threadId = cursor.getLong(threadIdx)
                        val addr = cursor.getString(addrIdx) ?: ""
                        val body = cursor.getString(bodyIdx) ?: ""
                        val date = cursor.getLong(dateIdx)
                        if (date <= 0L || body.isBlank()) continue

                        val isSavedContact = contactCache.getOrPut(addr) {
                            addr.isNotBlank() && GlobalSpamEngine.isNumberInContacts(appCtx, addr)
                        }
                        if (isSavedContact) continue

                        val ageMs = now - date
                        val isOtp = otpMaxAgeMs > 0L &&
                            ageMs >= otpMaxAgeMs &&
                            SmartSmsAiProcessor.extractOtpCode(body) != null
                        val isPromo = !isOtp &&
                            promoMaxAgeMs > 0L &&
                            ageMs >= promoMaxAgeMs &&
                            !FinanceSmsParser.isFinancialSms(body, addr) &&
                            SmartSmsAiProcessor.isPromotionalSms(addr, body)

                        if (isOtp || isPromo) {
                            if (moveToBin && threadId > 0L && binnedThreads.add(threadId)) {
                                runCatching {
                                    SmsBinRepository.moveToBin(
                                        context = appCtx,
                                        threadId = threadId,
                                        address = addr,
                                        snippet = body,
                                        date = date
                                    )
                                }
                            } else {
                                toDeleteIds.add(id)
                            }
                        }
                    }
                }
            }

            var cleanedCount = binnedThreads.size
            for (smsId in toDeleteIds) {
                runCatching {
                    val deleted = appCtx.contentResolver.delete(
                        Telephony.Sms.CONTENT_URI,
                        "${Telephony.Sms._ID} = ?",
                        arrayOf(smsId.toString())
                    )
                    if (deleted > 0) cleanedCount += deleted
                }
            }

            if (cleanedCount > 0) {
                runCatching {
                    appCtx.contentResolver.notifyChange(Telephony.Sms.CONTENT_URI, null)
                    appCtx.contentResolver.notifyChange(Telephony.Sms.Inbox.CONTENT_URI, null)
                    appCtx.contentResolver.notifyChange(Uri.parse("content://mms-sms/conversations"), null)
                }
                SmsEventBus.notifyNewSms(null)
            }

            cleanedCount
        }
    }
}
