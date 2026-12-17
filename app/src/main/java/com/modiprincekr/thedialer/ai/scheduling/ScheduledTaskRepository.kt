package com.modiprincekr.thedialer.ai.scheduling

import android.content.Context
import com.modiprincekr.thedialer.ai.core.ActionStatus
import com.modiprincekr.thedialer.ai.memory.AiDatabase
import com.modiprincekr.thedialer.ai.memory.MemoryRepository
import com.modiprincekr.thedialer.ai.memory.OperationalTaskEntity
import com.modiprincekr.thedialer.ai.security.HiddenContactGuard
import com.modiprincekr.thedialer.ai.security.PromptSanitizer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Coordinates [ScheduledTaskDao], [TaskScheduler], [TaskSyncWorker], and `operational_tasks`
 * sync with idempotency protection and Contacts Hider privacy flagging.
 */
object ScheduledTaskRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val initMutex = Mutex()

    @Volatile
    private var initialized = false

    private val _tasks = MutableStateFlow<List<ScheduledTaskEntity>>(emptyList())
    val tasks: StateFlow<List<ScheduledTaskEntity>> = _tasks.asStateFlow()

    private val _canScheduleExact = MutableStateFlow(true)
    val canScheduleExact: StateFlow<Boolean> = _canScheduleExact.asStateFlow()

    private val _batteryOptIgnored = MutableStateFlow(true)
    val batteryOptIgnored: StateFlow<Boolean> = _batteryOptIgnored.asStateFlow()

    fun initializeAsync(context: Context) {
        val appCtx = context.applicationContext
        refreshSystemHealth(appCtx)
        if (initialized) return
        scope.launch {
            ensureInitialized(appCtx)
        }
    }

    fun refreshSystemHealth(context: Context) {
        val appCtx = context.applicationContext
        _canScheduleExact.value = TaskScheduler.canScheduleExactAlarms(appCtx)
        _batteryOptIgnored.value = TaskScheduler.isIgnoringBatteryOptimizations(appCtx)
    }

    suspend fun ensureInitialized(context: Context): AiDatabase {
        val appCtx = context.applicationContext
        val db = MemoryRepository.ensureInitialized(appCtx)
        refreshSystemHealth(appCtx)
        if (initialized) return db

        initMutex.withLock {
            if (initialized) return db
            _tasks.value = db.scheduledTaskDao().getAll(200)
            TaskSyncWorker.ensurePeriodicScheduled(appCtx)
            scope.launch {
                db.scheduledTaskDao().observeAll().collect { _tasks.value = it }
            }
            initialized = true
        }
        return db
    }

    suspend fun createAndScheduleTask(
        context: Context,
        draft: ParsedScheduleDraft,
        idempotencyKey: String,
        targetContactId: String? = null,
        targetContactName: String? = draft.targetHint,
        targetPhoneNumber: String? = null,
        linkedActionId: String? = null
    ): Pair<ScheduledTaskEntity, Boolean> {
        val appCtx = context.applicationContext
        val db = ensureInitialized(appCtx)
        val dao = db.scheduledTaskDao()

        val safeKey = idempotencyKey.trim().ifBlank { "sched_${UUID.randomUUID()}" }
        dao.getByIdempotencyKey(safeKey)?.let { existing ->
            return existing to true
        }

        val isHidden = HiddenContactGuard.isContactNameOrNumberHidden(
            context = appCtx,
            displayName = targetContactName ?: draft.targetHint,
            phoneNumber = targetPhoneNumber
        )

        val safeTitle = if (isHidden) {
            "Private Reminder"
        } else {
            PromptSanitizer.sanitizeInline(draft.title, 100).ifBlank { "Reminder" }
        }
        val safeDesc = if (isHidden) {
            "Protected contact reminder"
        } else {
            PromptSanitizer.sanitizeInline(draft.description, 260)
        }

        val payloadJson = JSONObject().apply {
            draft.smsMessageBody?.takeIf { it.isNotBlank() }?.let {
                put("smsBody", PromptSanitizer.sanitizeInline(it, 320))
            }
            targetPhoneNumber?.takeIf { it.isNotBlank() }?.let { put("phone", it) }
        }.toString()

        val now = System.currentTimeMillis()
        val triggerAt = draft.triggerAtMillis ?: (now + TimeUnit.HOURS.toMillis(1))
        val entity = ScheduledTaskEntity(
            taskId = "task_${UUID.randomUUID()}",
            idempotencyKey = safeKey,
            taskType = draft.taskType.name,
            title = safeTitle,
            description = safeDesc,
            originalRequest = PromptSanitizer.sanitizeInline(draft.originalRequest, 260),
            triggerAtMillis = triggerAt,
            timeZoneId = draft.timeZoneId,
            recurrence = draft.recurrence.name,
            recurrenceDaysCsv = draft.recurrenceDaysCsv,
            recurrenceIntervalDays = draft.recurrenceIntervalDays,
            localHour = draft.localHour,
            localMinute = draft.localMinute,
            targetContactId = targetContactId,
            targetContactName = targetContactName,
            targetPhoneNumber = targetPhoneNumber,
            isHiddenTarget = isHidden,
            actionPayloadJson = payloadJson,
            status = ScheduledTaskStatus.SCHEDULED.name,
            requiresExactAlarm = true,
            linkedActionId = linkedActionId,
            createdAt = now,
            updatedAt = now
        )

        dao.upsert(entity)
        val alarmSet = TaskScheduler.scheduleAlarm(appCtx, entity)
        syncOperationalMirror(appCtx, entity)
        _tasks.value = dao.getAll(200)
        return entity to alarmSet
    }

    suspend fun updateTask(context: Context, updated: ScheduledTaskEntity): Boolean {
        val appCtx = context.applicationContext
        val db = ensureInitialized(appCtx)
        val dao = db.scheduledTaskDao()
        TaskScheduler.cancelAlarm(appCtx, updated.taskId)
        val refreshed = updated.copy(updatedAt = System.currentTimeMillis())
        dao.upsert(refreshed)
        val ok = if (refreshed.statusEnum() in setOf(ScheduledTaskStatus.SCHEDULED, ScheduledTaskStatus.SNOOZED)) {
            TaskScheduler.scheduleAlarm(appCtx, refreshed)
        } else {
            true
        }
        syncOperationalMirror(appCtx, refreshed)
        _tasks.value = dao.getAll(200)
        return ok
    }

    suspend fun snoozeTask(context: Context, taskId: String, minutes: Int = 10): ScheduledTaskEntity? {
        val appCtx = context.applicationContext
        val db = ensureInitialized(appCtx)
        val dao = db.scheduledTaskDao()
        val task = dao.getTaskById(taskId) ?: return null
        TaskScheduler.cancelAlarm(appCtx, taskId)
        val now = System.currentTimeMillis()
        val nextAt = now + TimeUnit.MINUTES.toMillis(minutes.toLong().coerceIn(1L, 1440L))
        val snoozed = task.copy(
            triggerAtMillis = nextAt,
            status = ScheduledTaskStatus.SNOOZED.name,
            updatedAt = now
        )
        dao.upsert(snoozed)
        TaskScheduler.scheduleAlarm(appCtx, snoozed)
        syncOperationalMirror(appCtx, snoozed)
        _tasks.value = dao.getAll(200)
        return snoozed
    }

    suspend fun completeTask(context: Context, taskId: String): ScheduledTaskEntity? {
        val appCtx = context.applicationContext
        val db = ensureInitialized(appCtx)
        val dao = db.scheduledTaskDao()
        val task = dao.getTaskById(taskId) ?: return null
        TaskScheduler.cancelAlarm(appCtx, taskId)
        val completed = task.copy(
            status = ScheduledTaskStatus.COMPLETED.name,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsert(completed)
        syncOperationalMirror(appCtx, completed)
        _tasks.value = dao.getAll(200)
        return completed
    }

    suspend fun cancelTask(context: Context, taskId: String): ScheduledTaskEntity? {
        val appCtx = context.applicationContext
        val db = ensureInitialized(appCtx)
        val dao = db.scheduledTaskDao()
        val task = dao.getTaskById(taskId) ?: return null
        TaskScheduler.cancelAlarm(appCtx, taskId)
        val cancelled = task.copy(
            status = ScheduledTaskStatus.CANCELLED.name,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsert(cancelled)
        syncOperationalMirror(appCtx, cancelled)
        _tasks.value = dao.getAll(200)
        return cancelled
    }

    suspend fun restoreCancelledTask(context: Context, taskId: String): ScheduledTaskEntity? {
        val appCtx = context.applicationContext
        val db = ensureInitialized(appCtx)
        val dao = db.scheduledTaskDao()
        val task = dao.getTaskById(taskId) ?: return null
        val now = System.currentTimeMillis()
        val restoredTrigger = if (task.triggerAtMillis > now + 10_000L) {
            task.triggerAtMillis
        } else {
            TaskScheduler.computeNextOccurrence(task, now) ?: (now + TimeUnit.MINUTES.toMillis(5))
        }
        val restored = task.copy(
            triggerAtMillis = restoredTrigger,
            status = ScheduledTaskStatus.SCHEDULED.name,
            updatedAt = now
        )
        dao.upsert(restored)
        TaskScheduler.scheduleAlarm(appCtx, restored)
        syncOperationalMirror(appCtx, restored)
        _tasks.value = dao.getAll(200)
        return restored
    }

    suspend fun deleteTask(context: Context, taskId: String) {
        val appCtx = context.applicationContext
        val db = ensureInitialized(appCtx)
        TaskScheduler.cancelAlarm(appCtx, taskId)
        db.scheduledTaskDao().deleteById(taskId)
        _tasks.value = db.scheduledTaskDao().getAll(200)
    }

    suspend fun getUpcomingTasks(context: Context, limit: Int = 20): List<ScheduledTaskEntity> {
        val db = ensureInitialized(context)
        return db.scheduledTaskDao().getAll(100)
            .filter {
                it.statusEnum() in setOf(
                    ScheduledTaskStatus.SCHEDULED,
                    ScheduledTaskStatus.SNOOZED,
                    ScheduledTaskStatus.MISSED,
                    ScheduledTaskStatus.PENDING_CONFIRMATION
                )
            }
            .take(limit)
    }

    private suspend fun syncOperationalMirror(appCtx: Context, task: ScheduledTaskEntity) {
        runCatching {
            MemoryRepository.saveOperationalTask(
                appCtx,
                OperationalTaskEntity(
                    taskId = task.taskId,
                    taskType = task.taskType,
                    title = task.title,
                    originalRequest = task.originalRequest,
                    normalizedPayload = task.actionPayloadJson,
                    status = when (task.statusEnum()) {
                        ScheduledTaskStatus.COMPLETED -> ActionStatus.COMPLETED.name
                        ScheduledTaskStatus.CANCELLED -> ActionStatus.CANCELLED.name
                        ScheduledTaskStatus.FAILED -> ActionStatus.FAILED.name
                        else -> ActionStatus.PENDING.name
                    },
                    linkedActionId = task.linkedActionId,
                    createdAt = task.createdAt,
                    updatedAt = task.updatedAt,
                    dueAtMillis = task.triggerAtMillis
                )
            )
        }
    }
}
