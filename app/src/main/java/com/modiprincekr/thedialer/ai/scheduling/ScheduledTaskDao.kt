package com.modiprincekr.thedialer.ai.scheduling

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduledTaskDao {

    @Query("SELECT * FROM scheduled_tasks ORDER BY triggerAtMillis ASC, updatedAt DESC")
    fun observeAll(): Flow<List<ScheduledTaskEntity>>

    @Query("SELECT * FROM scheduled_tasks WHERE status IN ('SCHEDULED', 'SNOOZED', 'PENDING_CONFIRMATION') ORDER BY triggerAtMillis ASC")
    fun observeActive(): Flow<List<ScheduledTaskEntity>>

    @Query("SELECT * FROM scheduled_tasks WHERE status IN ('SCHEDULED', 'SNOOZED') ORDER BY triggerAtMillis ASC")
    suspend fun getAllScheduledOrSnoozed(): List<ScheduledTaskEntity>

    @Query("SELECT * FROM scheduled_tasks WHERE status IN ('SCHEDULED', 'SNOOZED') AND triggerAtMillis <= :cutoffMillis ORDER BY triggerAtMillis ASC")
    suspend fun getDueTasks(cutoffMillis: Long): List<ScheduledTaskEntity>

    @Query("SELECT * FROM scheduled_tasks ORDER BY triggerAtMillis ASC LIMIT :limit")
    suspend fun getAll(limit: Int = 200): List<ScheduledTaskEntity>

    @Query("SELECT * FROM scheduled_tasks WHERE taskId = :taskId LIMIT 1")
    suspend fun getTaskById(taskId: String): ScheduledTaskEntity?

    @Query("SELECT * FROM scheduled_tasks WHERE idempotencyKey = :key LIMIT 1")
    suspend fun getByIdempotencyKey(key: String): ScheduledTaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: ScheduledTaskEntity)

    @Update
    suspend fun update(task: ScheduledTaskEntity)

    /**
     * Atomically claims an alarm execution ONLY if it is still `SCHEDULED` or `SNOOZED`
     * matching [expectedTriggerMillis] so duplicate broadcast/worker deliveries never double-fire.
     */
    @Query(
        """
        UPDATE scheduled_tasks
        SET status = :newStatus,
            lastTriggeredAtMillis = :nowMillis,
            triggerCount = triggerCount + 1,
            updatedAt = :nowMillis
        WHERE taskId = :taskId
          AND status IN ('SCHEDULED', 'SNOOZED')
          AND triggerAtMillis = :expectedTriggerMillis
        """
    )
    suspend fun markTriggeredIfNotAlready(
        taskId: String,
        expectedTriggerMillis: Long,
        newStatus: String,
        nowMillis: Long
    ): Int

    @Query("UPDATE scheduled_tasks SET status = :status, updatedAt = :updatedAt WHERE taskId = :taskId")
    suspend fun updateStatus(taskId: String, status: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM scheduled_tasks WHERE taskId = :taskId")
    suspend fun deleteById(taskId: String)

    @Query("DELETE FROM scheduled_tasks WHERE status IN ('COMPLETED', 'CANCELLED') AND updatedAt < :olderThanMillis")
    suspend fun pruneOldCompletedOrCancelled(olderThanMillis: Long): Int
}
