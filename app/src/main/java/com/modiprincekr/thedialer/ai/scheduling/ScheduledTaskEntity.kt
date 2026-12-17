package com.modiprincekr.thedialer.ai.scheduling

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class ScheduledTaskType(val label: String) {
    REMINDER("Reminder"),
    CALL_REMINDER("Call Reminder"),
    SMS_DRAFT_REMINDER("SMS Reminder"),
    FINANCE_CHECK("Finance Check"),
    SCHEDULED_SMS_CONFIRMED("Scheduled SMS"),
    FAKE_CALL_LINK("Fake Call"),
    CUSTOM_AUTOMATION("Automation")
}

enum class TaskRecurrence(val label: String) {
    NONE("One-time"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    WEEKDAYS("Weekdays"),
    INTERVAL_DAYS("Custom Interval")
}

enum class ScheduledTaskStatus(val label: String) {
    SCHEDULED("Scheduled"),
    PENDING_CONFIRMATION("Pending Confirmation"),
    TRIGGERED("Triggered"),
    SNOOZED("Snoozed"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled"),
    MISSED("Missed"),
    FAILED("Failed")
}

@Entity(
    tableName = "scheduled_tasks",
    indices = [
        Index(value = ["idempotencyKey"], unique = true),
        Index(value = ["triggerAtMillis"]),
        Index(value = ["status"])
    ]
)
data class ScheduledTaskEntity(
    @PrimaryKey val taskId: String,
    val idempotencyKey: String,
    val taskType: String,
    val title: String,
    val description: String,
    val originalRequest: String,
    val triggerAtMillis: Long,
    val timeZoneId: String,
    val recurrence: String,
    val recurrenceDaysCsv: String,
    val recurrenceIntervalDays: Int,
    val localHour: Int,
    val localMinute: Int,
    val targetContactId: String? = null,
    val targetContactName: String? = null,
    val targetPhoneNumber: String? = null,
    val isHiddenTarget: Boolean = false,
    val actionPayloadJson: String = "{}",
    val status: String = ScheduledTaskStatus.SCHEDULED.name,
    val requiresExactAlarm: Boolean = true,
    val lastTriggeredAtMillis: Long? = null,
    val triggerCount: Int = 0,
    val linkedActionId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun typeEnum(): ScheduledTaskType =
        runCatching { ScheduledTaskType.valueOf(taskType) }.getOrDefault(ScheduledTaskType.REMINDER)

    fun recurrenceEnum(): TaskRecurrence =
        runCatching { TaskRecurrence.valueOf(recurrence) }.getOrDefault(TaskRecurrence.NONE)

    fun statusEnum(): ScheduledTaskStatus =
        runCatching { ScheduledTaskStatus.valueOf(status) }.getOrDefault(ScheduledTaskStatus.SCHEDULED)
}
