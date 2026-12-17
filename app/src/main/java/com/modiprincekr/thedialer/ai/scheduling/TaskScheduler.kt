package com.modiprincekr.thedialer.ai.scheduling

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.AlarmManagerCompat
import com.modiprincekr.thedialer.ai.memory.AiDatabase
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

data class RescheduleReport(
    val rescheduledCount: Int,
    val newlyMissedTasks: List<ScheduledTaskEntity>
)

/**
 * AlarmManager + TimeZone-safe recurrence scheduler for Oie Ai persistent scheduled tasks.
 *
 * - Uses `AlarmManagerCompat.setExactAndAllowWhileIdle` when `canScheduleExactAlarms()` is true,
 *   gracefully falling back to `setAndAllowWhileIdle` if revoked (never crashes with SecurityException).
 * - Preserves intended wall-clock `localHour`/`localMinute` in `task.timeZoneId` across DST shifts.
 */
object TaskScheduler {

    const val ACTION_TRIGGER_TASK = "com.modiprincekr.thedialer.ai.ACTION_TRIGGER_SCHEDULED_TASK"
    const val EXTRA_TASK_ID = "extra_task_id"
    const val EXTRA_EXPECTED_TRIGGER_MS = "extra_expected_trigger_ms"

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return runCatching {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            am?.canScheduleExactAlarms() == true
        }.getOrDefault(false)
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val appCtx = context.applicationContext
        return runCatching {
            val pm = appCtx.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.isIgnoringBatteryOptimizations(appCtx.packageName) == true
        }.getOrDefault(true)
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        runCatching {
            val intent = Intent(
                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    fun openBatteryOptimizationSettings(context: Context) {
        runCatching {
            val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    fun scheduleAlarm(context: Context, task: ScheduledTaskEntity): Boolean {
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        val status = task.statusEnum()
        if (status != ScheduledTaskStatus.SCHEDULED && status != ScheduledTaskStatus.SNOOZED) {
            return false
        }
        val pi = buildTriggerPendingIntent(appCtx, task.taskId, task.triggerAtMillis)
        val canExact = canScheduleExactAlarms(appCtx)

        return runCatching {
            if (task.requiresExactAlarm && canExact) {
                AlarmManagerCompat.setExactAndAllowWhileIdle(
                    am,
                    AlarmManager.RTC_WAKEUP,
                    task.triggerAtMillis,
                    pi
                )
            } else {
                AlarmManagerCompat.setAndAllowWhileIdle(
                    am,
                    AlarmManager.RTC_WAKEUP,
                    task.triggerAtMillis,
                    pi
                )
            }
            true
        }.getOrElse {
            runCatching {
                am.set(AlarmManager.RTC_WAKEUP, task.triggerAtMillis, pi)
                true
            }.getOrDefault(false)
        }
    }

    fun cancelAlarm(context: Context, taskId: String) {
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        runCatching {
            am.cancel(buildTriggerPendingIntent(appCtx, taskId, 0L))
        }
    }

    fun computeNextOccurrence(task: ScheduledTaskEntity, fromMillis: Long = System.currentTimeMillis()): Long? {
        val rec = task.recurrenceEnum()
        if (rec == TaskRecurrence.NONE) return null

        val zone = runCatching { ZoneId.of(task.timeZoneId) }.getOrElse { ZoneId.systemDefault() }
        val anchor = Instant.ofEpochMilli(maxOf(fromMillis, task.triggerAtMillis)).atZone(zone)
        val base = Instant.ofEpochMilli(task.triggerAtMillis).atZone(zone)
            .withHour(task.localHour.coerceIn(0, 23))
            .withMinute(task.localMinute.coerceIn(0, 59))
            .withSecond(0)
            .withNano(0)

        var next = base
        val targetDays = task.recurrenceDaysCsv
            .split(",")
            .mapNotNull { runCatching { DayOfWeek.valueOf(it.trim()) }.getOrNull() }
            .toSet()

        var guard = 0
        while (!next.isAfter(anchor) && guard < 400) {
            guard++
            next = when (rec) {
                TaskRecurrence.DAILY -> next.plusDays(1)
                TaskRecurrence.WEEKDAYS -> {
                    var cand = next.plusDays(1)
                    while (cand.dayOfWeek == DayOfWeek.SATURDAY || cand.dayOfWeek == DayOfWeek.SUNDAY) {
                        cand = cand.plusDays(1)
                    }
                    cand
                }
                TaskRecurrence.WEEKLY -> {
                    if (targetDays.isEmpty()) {
                        next.plusWeeks(1)
                    } else {
                        var cand = next.plusDays(1)
                        while (cand.dayOfWeek !in targetDays) {
                            cand = cand.plusDays(1)
                        }
                        cand
                    }
                }
                TaskRecurrence.MONTHLY -> next.plusMonths(1)
                TaskRecurrence.INTERVAL_DAYS -> next.plusDays(task.recurrenceIntervalDays.coerceAtLeast(1).toLong())
                TaskRecurrence.NONE -> return null
            }
            next = next.with(LocalTime.of(task.localHour.coerceIn(0, 23), task.localMinute.coerceIn(0, 59)))
        }
        return next.toInstant().toEpochMilli()
    }

    suspend fun rescheduleAllActive(context: Context): RescheduleReport {
        val appCtx = context.applicationContext
        val dao = AiDatabase.getInstance(appCtx).scheduledTaskDao()
        val active = dao.getAllScheduledOrSnoozed()
        val now = System.currentTimeMillis()
        val staleThresholdMs = TimeUnit.MINUTES.toMillis(30)

        var rescheduled = 0
        val missedList = ArrayList<ScheduledTaskEntity>()

        for (task in active) {
            if (task.triggerAtMillis > now - 60_000L) {
                if (scheduleAlarm(appCtx, task)) rescheduled++
            } else if (task.recurrenceEnum() != TaskRecurrence.NONE) {
                val nextAt = computeNextOccurrence(task, now)
                if (nextAt != null) {
                    val updated = task.copy(triggerAtMillis = nextAt, updatedAt = now)
                    dao.upsert(updated)
                    if (scheduleAlarm(appCtx, updated)) rescheduled++
                }
            } else if (now - task.triggerAtMillis > staleThresholdMs) {
                dao.updateStatus(task.taskId, ScheduledTaskStatus.MISSED.name, now)
                missedList.add(task.copy(status = ScheduledTaskStatus.MISSED.name))
            } else {
                // Recent (< 30 min overdue): schedule shortly so reminder surfaces cleanly
                val updated = task.copy(triggerAtMillis = now + 5_000L, updatedAt = now)
                dao.upsert(updated)
                if (scheduleAlarm(appCtx, updated)) rescheduled++
            }
        }
        return RescheduleReport(rescheduled, missedList)
    }

    private fun buildTriggerPendingIntent(
        context: Context,
        taskId: String,
        expectedTriggerMillis: Long
    ): PendingIntent {
        val intent = Intent(context, ScheduledTaskReceiver::class.java).apply {
            action = ACTION_TRIGGER_TASK
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_EXPECTED_TRIGGER_MS, expectedTriggerMillis)
            addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
        }
        val reqCode = (taskId.hashCode() and 0x7FFFFFFF).coerceAtLeast(1000)
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
