package com.modiprincekr.thedialer.ai.engines

import android.content.Context
import com.modiprincekr.thedialer.ai.scheduling.NaturalLanguageTimeParser
import com.modiprincekr.thedialer.ai.scheduling.ParsedScheduleDraft
import com.modiprincekr.thedialer.ai.scheduling.ParsedScheduleResult
import com.modiprincekr.thedialer.ai.scheduling.ScheduledTaskEntity
import com.modiprincekr.thedialer.ai.scheduling.ScheduledTaskRepository
import com.modiprincekr.thedialer.ai.scheduling.ScheduledTaskStatus
import com.modiprincekr.thedialer.ai.scheduling.TaskRecurrence
import com.modiprincekr.thedialer.ai.scheduling.TaskScheduler
import com.modiprincekr.thedialer.controller.util.FakeCallManager
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.controller.util.ScheduledSmsManager
import com.modiprincekr.thedialer.modal.data.FakeCallEntry
import com.modiprincekr.thedialer.modal.data.ScheduledSmsEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

data class ScheduledOverview(
    val fakeCalls: List<FakeCallEntry>,
    val scheduledSms: List<ScheduledSmsEntry>,
    val aiTasks: List<ScheduledTaskEntity> = emptyList()
)

data class ScheduleActionResult(
    val success: Boolean,
    val summary: String,
    val verificationNote: String,
    val undoPayload: String? = null,
    val taskId: String? = null
)

/**
 * Deterministic Schedule Engine wrapping [ScheduledTaskRepository], [NaturalLanguageTimeParser],
 * [TaskScheduler], [ScheduledSmsManager], and [FakeCallManager].
 */
object ScheduleEngine {

    fun parseNaturalSchedule(
        context: Context,
        rawQuery: String,
        langTag: String
    ): ParsedScheduleResult = NaturalLanguageTimeParser.parse(rawQuery, langTag)

    fun listScheduledItems(context: Context): ScheduledOverview {
        val appCtx = context.applicationContext
        val prefs = PreferenceManager(appCtx)
        val now = System.currentTimeMillis()
        val fakeCalls = FakeCallManager.loadEntries(prefs).filter { it.enabled }
        val scheduledSms = ScheduledSmsManager.loadEntries(prefs).filter { it.scheduledTime >= now - 60_000L }
        val aiTasks = ScheduledTaskRepository.tasks.value.filter {
            it.statusEnum() in setOf(
                ScheduledTaskStatus.SCHEDULED,
                ScheduledTaskStatus.SNOOZED,
                ScheduledTaskStatus.MISSED
            )
        }
        return ScheduledOverview(fakeCalls, scheduledSms, aiTasks)
    }

    suspend fun listUpcomingTasksSuspend(context: Context): ScheduledOverview {
        val appCtx = context.applicationContext
        val prefs = PreferenceManager(appCtx)
        val now = System.currentTimeMillis()
        val fakeCalls = FakeCallManager.loadEntries(prefs).filter { it.enabled }
        val scheduledSms = ScheduledSmsManager.loadEntries(prefs).filter { it.scheduledTime >= now - 60_000L }
        val aiTasks = ScheduledTaskRepository.getUpcomingTasks(appCtx, limit = 25)
        return ScheduledOverview(fakeCalls, scheduledSms, aiTasks)
    }

    suspend fun createAiScheduledTask(
        context: Context,
        draft: ParsedScheduleDraft,
        idempotencyKey: String,
        targetContactId: String? = null,
        targetContactName: String? = draft.targetHint,
        targetPhoneNumber: String? = null,
        langTag: String = "en"
    ): ScheduleActionResult {
        val appCtx = context.applicationContext
        val (task, alarmSet) = ScheduledTaskRepository.createAndScheduleTask(
            context = appCtx,
            draft = draft,
            idempotencyKey = idempotencyKey,
            targetContactId = targetContactId,
            targetContactName = targetContactName,
            targetPhoneNumber = targetPhoneNumber
        )
        val timeTxt = SimpleDateFormat("EEE, MMM d • h:mm a", Locale.getDefault()).format(Date(task.triggerAtMillis))
        val recSuffix = if (task.recurrenceEnum() != TaskRecurrence.NONE) " (${task.recurrenceEnum().label})" else ""
        val exactNote = if (TaskScheduler.canScheduleExactAlarms(appCtx)) {
            "Exact AlarmManager + Room task saved"
        } else {
            "Inexact alarm set (enable Exact Alarms for second-level timing)"
        }
        val titleForMsg = if (task.isHiddenTarget) "Private Reminder" else task.title
        val summary = when (langTag) {
            "hi" -> "\"$titleForMsg\" के लिए रिमाइंडर सेट हो गया: $timeTxt$recSuffix।"
            "hinglish" -> "\"$titleForMsg\" ke liye reminder set ho gaya: $timeTxt$recSuffix."
            else -> "Scheduled \"$titleForMsg\" for $timeTxt$recSuffix."
        }
        return ScheduleActionResult(
            success = alarmSet,
            summary = summary,
            verificationNote = exactNote,
            undoPayload = "CANCEL_AI_TASK:${task.taskId}",
            taskId = task.taskId
        )
    }

    suspend fun cancelAiTask(context: Context, taskId: String, langTag: String = "en"): ScheduleActionResult {
        val cancelled = ScheduledTaskRepository.cancelTask(context.applicationContext, taskId)
            ?: return ScheduleActionResult(false, "Scheduled reminder not found.", "Task missing")
        val titleTxt = if (cancelled.isHiddenTarget) "Private Reminder" else cancelled.title
        val summary = when (langTag) {
            "hi" -> "\"$titleTxt\" रिमाइंडर रद्द कर दिया गया।"
            "hinglish" -> "\"$titleTxt\" reminder cancel kar diya gaya."
            else -> "Cancelled reminder \"$titleTxt\"."
        }
        return ScheduleActionResult(
            success = true,
            summary = summary,
            verificationNote = "Cancelled alarm & updated Room task",
            undoPayload = "RESTORE_AI_TASK:${cancelled.taskId}",
            taskId = cancelled.taskId
        )
    }

    suspend fun completeAiTask(context: Context, taskId: String, langTag: String = "en"): ScheduleActionResult {
        val done = ScheduledTaskRepository.completeTask(context.applicationContext, taskId)
            ?: return ScheduleActionResult(false, "Scheduled reminder not found.", "Task missing")
        val titleTxt = if (done.isHiddenTarget) "Private Reminder" else done.title
        val summary = when (langTag) {
            "hi" -> "\"$titleTxt\" को पूर्ण चिह्नित किया गया।"
            "hinglish" -> "\"$titleTxt\" done mark kar diya gaya."
            else -> "Marked \"$titleTxt\" as completed."
        }
        return ScheduleActionResult(
            success = true,
            summary = summary,
            verificationNote = "Completed Room task",
            taskId = done.taskId
        )
    }

    suspend fun updateAiTaskTime(
        context: Context,
        taskId: String,
        newTriggerAtMillis: Long,
        newHour: Int,
        newMinute: Int,
        langTag: String = "en"
    ): ScheduleActionResult {
        val appCtx = context.applicationContext
        ScheduledTaskRepository.ensureInitialized(appCtx)
        val existing = ScheduledTaskRepository.tasks.value.firstOrNull { it.taskId == taskId }
            ?: return ScheduleActionResult(false, "Scheduled reminder not found.", "Task missing")
        val updated = existing.copy(
            triggerAtMillis = newTriggerAtMillis,
            localHour = newHour,
            localMinute = newMinute,
            status = ScheduledTaskStatus.SCHEDULED.name
        )
        val ok = ScheduledTaskRepository.updateTask(appCtx, updated)
        val timeTxt = SimpleDateFormat("EEE, MMM d • h:mm a", Locale.getDefault()).format(Date(newTriggerAtMillis))
        val titleTxt = if (existing.isHiddenTarget) "Private Reminder" else existing.title
        val summary = when (langTag) {
            "hi" -> "\"$titleTxt\" का समय बदलकर $timeTxt कर दिया गया।"
            "hinglish" -> "\"$titleTxt\" ka time update karke $timeTxt kar diya gaya."
            else -> "Rescheduled \"$titleTxt\" to $timeTxt."
        }
        return ScheduleActionResult(
            success = ok,
            summary = summary,
            verificationNote = "Rescheduled AlarmManager + Room task",
            taskId = existing.taskId
        )
    }

    fun scheduleFakeCall(
        context: Context,
        callerName: String,
        delayMillis: Long
    ): ScheduleActionResult {
        val appCtx = context.applicationContext
        val prefs = PreferenceManager(appCtx)
        val cleanCaller = callerName.trim().ifBlank { "Boss" }
        val safeDelay = delayMillis.coerceIn(5_000L, 120 * 60_000L)
        val triggerAt = System.currentTimeMillis() + safeDelay
        val cal = Calendar.getInstance().apply { timeInMillis = triggerAt }
        val entryId = "fc_${UUID.randomUUID()}"

        val entry = FakeCallEntry(
            id = entryId,
            displayName = cleanCaller,
            phoneNumber = "",
            hour = cal.get(Calendar.HOUR_OF_DAY),
            minute = cal.get(Calendar.MINUTE),
            enabled = true,
            triggerAt = triggerAt,
            isTimerBased = true,
            timerDelayMillis = safeDelay
        )
        FakeCallManager.addEntry(appCtx, prefs, entry, triggerAt)

        val verified = FakeCallManager.findEntry(prefs, entryId) != null
        val timeLabel = if (safeDelay < 60_000L) "${safeDelay / 1000L}s" else "${safeDelay / 60_000L} min"
        return ScheduleActionResult(
            success = verified,
            summary = "Scheduled fake call from $cleanCaller in $timeLabel.",
            verificationNote = if (verified) "Verified alarm entry saved" else "Alarm registration uncertain",
            undoPayload = "CANCEL_FAKE_CALL:$entryId"
        )
    }

    fun scheduleSms(
        context: Context,
        threadId: Long,
        address: String,
        displayName: String,
        body: String,
        scheduledTimeMs: Long,
        subId: Int? = null
    ): ScheduleActionResult {
        val appCtx = context.applicationContext
        val prefs = PreferenceManager(appCtx)
        val id = "ss_${UUID.randomUUID()}"
        val entry = ScheduledSmsEntry(
            id = id,
            threadId = threadId,
            address = address,
            body = body,
            subId = subId,
            scheduledTime = scheduledTimeMs
        )
        ScheduledSmsManager.addEntry(appCtx, prefs, entry)
        val verified = ScheduledSmsManager.findEntry(prefs, id) != null
        val timeTxt = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(scheduledTimeMs))
        return ScheduleActionResult(
            success = verified,
            summary = "Scheduled SMS to $displayName for $timeTxt.",
            verificationNote = if (verified) "Verified AlarmManager entry #$id" else "Schedule entry check failed",
            undoPayload = "CANCEL_SCHED_SMS:$id"
        )
    }

    suspend fun undoScheduleSuspend(context: Context, undoPayload: String): String? {
        val appCtx = context.applicationContext
        val prefs = PreferenceManager(appCtx)
        return when {
            undoPayload.startsWith("CANCEL_AI_TASK:") -> {
                val id = undoPayload.removePrefix("CANCEL_AI_TASK:")
                ScheduledTaskRepository.cancelTask(appCtx, id)
                "Cancelled scheduled reminder"
            }
            undoPayload.startsWith("RESTORE_AI_TASK:") -> {
                val id = undoPayload.removePrefix("RESTORE_AI_TASK:")
                ScheduledTaskRepository.restoreCancelledTask(appCtx, id)
                "Restored scheduled reminder"
            }
            undoPayload.startsWith("CANCEL_FAKE_CALL:") -> {
                val id = undoPayload.removePrefix("CANCEL_FAKE_CALL:")
                FakeCallManager.removeEntry(appCtx, prefs, id)
                "Cancelled scheduled fake call"
            }
            undoPayload.startsWith("CANCEL_SCHED_SMS:") -> {
                val id = undoPayload.removePrefix("CANCEL_SCHED_SMS:")
                ScheduledSmsManager.removeEntry(appCtx, prefs, id)
                "Cancelled scheduled SMS"
            }
            else -> null
        }
    }

    fun undoSchedule(context: Context, undoPayload: String): String? =
        runBlocking(Dispatchers.IO) { undoScheduleSuspend(context, undoPayload) }
}
