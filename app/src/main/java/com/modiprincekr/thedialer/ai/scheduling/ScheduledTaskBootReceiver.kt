package com.modiprincekr.thedialer.ai.scheduling

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.modiprincekr.thedialer.MainActivity
import com.modiprincekr.thedialer.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Recovers Oie Ai scheduled alarms cleanly after device reboot, app update, time/timezone changes,
 * and exact-alarm permission changes. Marks stale non-recurring tasks as MISSED and posts at most
 * ONE gentle summary notification instead of blasting stale alarms.
 */
class ScheduledTaskBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val allowedActions = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
        )
        if (action !in allowedActions) return

        val appCtx = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val report = TaskScheduler.rescheduleAllActive(appCtx)
                TaskSyncWorker.ensurePeriodicScheduled(appCtx)
                if (report.newlyMissedTasks.isNotEmpty()) {
                    postMissedSummaryNotification(appCtx, report.newlyMissedTasks)
                }
            } catch (_: Throwable) {
                // Keep boot receiver resilient
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun postMissedSummaryNotification(context: Context, missed: List<ScheduledTaskEntity>) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ScheduledTaskReceiver.ensureChannel(context)
        val hasHidden = missed.any { it.isHiddenTarget }
        val count = missed.size
        val summaryText = if (hasHidden || count > 1) {
            "You have $count reminder${if (count == 1) "" else "s"} that passed while the device was off or delayed."
        } else {
            missed.first().title
        }

        val pi = PendingIntent.getActivity(
            context,
            9482,
            Intent(context, MainActivity::class.java).apply {
                action = "com.modiprincekr.thedialer.OPEN_OIE_SCHEDULED_TASKS"
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, ScheduledTaskReceiver.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_reminder)
            .setContentTitle("Missed Reminder${if (count == 1) "" else "s"} ($count)")
            .setContentText(summaryText)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setGroup(ScheduledTaskReceiver.GROUP_REMINDERS)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(if (hasHidden) NotificationCompat.VISIBILITY_PRIVATE else NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(9482, notif)
        }
    }
}
