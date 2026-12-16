package com.modiprincekr.thedialer.controller.sms

import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.provider.Telephony
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat

/**
 * Handles the 1-tap "Copy OTP" notification action without opening the app.
 */
class OtpCopyReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_COPY_OTP = "com.modiprincekr.thedialer.SMS_COPY_OTP"
        const val EXTRA_OTP_CODE = "otp_code"
        const val EXTRA_NOTIFICATION_ID = "notification_id"
        const val EXTRA_THREAD_ID = "thread_id"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_COPY_OTP) return
        val otp = intent.getStringExtra(EXTRA_OTP_CODE)?.trim().orEmpty()
        val notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0)
        val threadId = intent.getLongExtra(EXTRA_THREAD_ID, -1L)

        if (otp.isNotEmpty()) {
            runCatching {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("OTP", otp))
            }
            Handler(Looper.getMainLooper()).post {
                runCatching {
                    Toast.makeText(context.applicationContext, "Copied OTP: $otp", Toast.LENGTH_SHORT).show()
                }
            }
        }

        if (notifId != 0) {
            runCatching { NotificationManagerCompat.from(context).cancel(notifId) }
        }

        if (threadId > 0L) {
            runCatching {
                val values = ContentValues().apply {
                    put(Telephony.Sms.READ, 1)
                    put(Telephony.Sms.SEEN, 1)
                }
                context.contentResolver.update(
                    Telephony.Sms.Inbox.CONTENT_URI,
                    values,
                    "${Telephony.Sms.THREAD_ID} = ? AND ${Telephony.Sms.READ} = 0",
                    arrayOf(threadId.toString())
                )
            }
        }
    }
}
