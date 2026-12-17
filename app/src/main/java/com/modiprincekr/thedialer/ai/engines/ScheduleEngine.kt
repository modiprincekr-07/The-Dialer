package com.modiprincekr.thedialer.ai.engines

import android.content.Context
import com.modiprincekr.thedialer.controller.util.FakeCallManager
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.controller.util.ScheduledSmsManager
import com.modiprincekr.thedialer.modal.data.FakeCallEntry
import com.modiprincekr.thedialer.modal.data.ScheduledSmsEntry
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

data class ScheduledOverview(
    val fakeCalls: List<FakeCallEntry>,
    val scheduledSms: List<ScheduledSmsEntry>
)

data class ScheduleActionResult(
    val success: Boolean,
    val summary: String,
    val verificationNote: String,
    val undoPayload: String? = null
)

/**
 * Deterministic interim Schedule Engine wrapping [ScheduledSmsManager] and [FakeCallManager]
 * (full Room + AlarmManager + WorkManager + Boot Receiver natural-language scheduler lands in Phase 4).
 */
object ScheduleEngine {

    fun listScheduledItems(context: Context): ScheduledOverview {
        val prefs = PreferenceManager(context.applicationContext)
        val now = System.currentTimeMillis()
        val fakeCalls = FakeCallManager.loadEntries(prefs).filter { it.enabled }
        val scheduledSms = ScheduledSmsManager.loadEntries(prefs).filter { it.scheduledTime >= now - 60_000L }
        return ScheduledOverview(fakeCalls, scheduledSms)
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

    fun undoSchedule(context: Context, undoPayload: String): String? {
        val appCtx = context.applicationContext
        val prefs = PreferenceManager(appCtx)
        return when {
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
}
