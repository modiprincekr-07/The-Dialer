package com.modiprincekr.thedialer.ai.scheduling

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.modiprincekr.thedialer.MainActivity
import com.modiprincekr.thedialer.R
import com.modiprincekr.thedialer.ai.memory.AiDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONObject

/**
 * Fires Oie Ai scheduled task alarms and handles interactive notification actions
 * (`Mark Done`, `Snooze 10m`), enforcing zero-duplicate atomic claims and hidden-contact redaction.
 */
class ScheduledTaskReceiver : BroadcastReceiver() {

    companion object {
        const val CHANNEL_ID = "oie_ai_reminders"
        const val GROUP_REMINDERS = "com.modiprincekr.thedialer.GROUP_REMINDERS"
        const val ACTION_MARK_DONE = "com.modiprincekr.thedialer.ai.ACTION_TASK_MARK_DONE"
        const val ACTION_SNOOZE_10M = "com.modiprincekr.thedialer.ai.ACTION_TASK_SNOOZE_10M"
        private const val EXTRA_NOTIF_ID = "extra_notif_id"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
                if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        "Oie Ai Reminders & Schedules",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "Scheduled reminders, follow-up alerts, and recurring Oie Ai tasks"
                        enableVibration(true)
                    }
                    nm.createNotificationChannel(channel)
                }
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val taskId = intent.getStringExtra(TaskScheduler.EXTRA_TASK_ID) ?: return
        val appCtx = context.applicationContext
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (action) {
                    ACTION_MARK_DONE -> {
                        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, 0)
                        if (notifId != 0) {
                            runCatching { NotificationManagerCompat.from(appCtx).cancel(notifId) }
                        }
                        ScheduledTaskRepository.completeTask(appCtx, taskId)
                    }
                    ACTION_SNOOZE_10M -> {
                        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, 0)
                        if (notifId != 0) {
                            runCatching { NotificationManagerCompat.from(appCtx).cancel(notifId) }
                        }
                        ScheduledTaskRepository.snoozeTask(appCtx, taskId, minutes = 10)
                    }
                    TaskScheduler.ACTION_TRIGGER_TASK -> {
                        val expectedTrigger = intent.getLongExtra(TaskScheduler.EXTRA_EXPECTED_TRIGGER_MS, 0L)
                        handleAlarmTrigger(appCtx, taskId, expectedTrigger)
                    }
                }
            } catch (_: Throwable) {
                // Never crash broadcast process
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handleAlarmTrigger(
        appCtx: Context,
        taskId: String,
        expectedTrigger: Long
    ) {
        val db = AiDatabase.getInstance(appCtx)
        val dao = db.scheduledTaskDao()
        val task = dao.getTaskById(taskId) ?: return
        val now = System.currentTimeMillis()
        val rec = task.recurrenceEnum()

        val nextStatus = if (rec == TaskRecurrence.NONE) {
            ScheduledTaskStatus.TRIGGERED.name
        } else {
            ScheduledTaskStatus.SCHEDULED.name
        }

        // Atomic duplicate prevention guard
        val targetTrigger = if (expectedTrigger > 0L) expectedTrigger else task.triggerAtMillis
        val claimed = dao.markTriggeredIfNotAlready(
            taskId = taskId,
            expectedTriggerMillis = targetTrigger,
            newStatus = nextStatus,
            nowMillis = now
        )
        if (claimed <= 0) return

        // Post reminder notification respecting hidden-contact privacy
        postTaskNotification(appCtx, task)

        // Advance recurring task to next future occurrence in its anchored timezone
        if (rec != TaskRecurrence.NONE) {
            val nextAt = TaskScheduler.computeNextOccurrence(task, now + 1000L)
            if (nextAt != null) {
                val updated = task.copy(
                    triggerAtMillis = nextAt,
                    status = ScheduledTaskStatus.SCHEDULED.name,
                    lastTriggeredAtMillis = now,
                    triggerCount = task.triggerCount + 1,
                    updatedAt = now
                )
                dao.upsert(updated)
                TaskScheduler.scheduleAlarm(appCtx, updated)
            }
        }
    }

    private fun postTaskNotification(context: Context, task: ScheduledTaskEntity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        ensureChannel(context)
        val notifId = (task.taskId.hashCode() and 0x7FFFFFFF).coerceAtLeast(2000)

        val contentIntent = PendingIntent.getActivity(
            context,
            notifId,
            Intent(context, MainActivity::class.java).apply {
                action = "com.modiprincekr.thedialer.OPEN_OIE_SCHEDULED_TASKS"
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val donePi = PendingIntent.getBroadcast(
            context,
            notifId + 1,
            Intent(context, ScheduledTaskReceiver::class.java).apply {
                action = ACTION_MARK_DONE
                putExtra(TaskScheduler.EXTRA_TASK_ID, task.taskId)
                putExtra(EXTRA_NOTIF_ID, notifId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozePi = PendingIntent.getBroadcast(
            context,
            notifId + 2,
            Intent(context, ScheduledTaskReceiver::class.java).apply {
                action = ACTION_SNOOZE_10M
                putExtra(TaskScheduler.EXTRA_TASK_ID, task.taskId)
                putExtra(EXTRA_NOTIF_ID, notifId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val displayTitle = if (task.isHiddenTarget) "Private Reminder" else task.title
        val displayBody = if (task.isHiddenTarget) {
            "You have a scheduled private reminder."
        } else {
            task.description.takeIf { it.isNotBlank() && it != task.title }
                ?: task.typeEnum().label
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_reminder)
            .setContentTitle(displayTitle)
            .setContentText(displayBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(displayBody))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setGroup(GROUP_REMINDERS)
            .setVisibility(
                if (task.isHiddenTarget) NotificationCompat.VISIBILITY_PRIVATE
                else NotificationCompat.VISIBILITY_PUBLIC
            )
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .addAction(R.drawable.ic_notif_mark_read, "Mark Done", donePi)
            .addAction(R.drawable.ic_notif_reminder, "Snooze 10m", snoozePi)

        // Safe optional quick actions ONLY for non-hidden tasks (never silently dial or auto-send!)
        if (!task.isHiddenTarget) {
            val phone = task.targetPhoneNumber?.takeIf { it.isNotBlank() }
            val type = task.typeEnum()
            if (type == ScheduledTaskType.CALL_REMINDER && phone != null) {
                val dialPi = PendingIntent.getActivity(
                    context,
                    notifId + 3,
                    Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phone, null)).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.addAction(R.drawable.ic_notif_call_default, "Call", dialPi)
            } else if ((type == ScheduledTaskType.SCHEDULED_SMS_CONFIRMED || type == ScheduledTaskType.SMS_DRAFT_REMINDER) && phone != null) {
                val smsBody = runCatching {
                    JSONObject(task.actionPayloadJson).optString("smsBody", "")
                }.getOrDefault("")
                val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$phone")).apply {
                    putExtra("sms_address", phone)
                    if (smsBody.isNotBlank()) putExtra("sms_body", smsBody)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                val smsPi = PendingIntent.getActivity(
                    context,
                    notifId + 4,
                    smsIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.addAction(R.drawable.ic_notif_reply, "Review & Send SMS", smsPi)
            }
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
        }
    }
}
