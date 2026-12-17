package com.modiprincekr.thedialer.ai.memory

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memory_records ORDER BY isPinned DESC, importanceScore DESC, updatedAt DESC")
    fun observeAllMemories(): Flow<List<MemoryRecordEntity>>

    @Query("SELECT * FROM memory_records ORDER BY isPinned DESC, importanceScore DESC, updatedAt DESC")
    suspend fun getAllMemories(): List<MemoryRecordEntity>

    @Query("SELECT COUNT(*) FROM memory_records")
    suspend fun countMemories(): Int

    @Query("SELECT * FROM memory_records WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MemoryRecordEntity?

    @Query("SELECT * FROM memory_records WHERE category = :category AND normalizedKey = :normalizedKey LIMIT 1")
    suspend fun findByCategoryAndKey(category: MemoryCategory, normalizedKey: String): MemoryRecordEntity?

    @Query("SELECT * FROM memory_records WHERE normalizedKey = :normalizedKey ORDER BY importanceScore DESC, updatedAt DESC")
    suspend fun findByNormalizedKey(normalizedKey: String): List<MemoryRecordEntity>

    @Query("SELECT * FROM memory_records WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<String>): List<MemoryRecordEntity>

    @Query(
        """
        SELECT * FROM memory_records
        WHERE rowid IN (
            SELECT rowid FROM memory_records_fts WHERE memory_records_fts MATCH :ftsQuery
        )
        ORDER BY isPinned DESC, importanceScore DESC, updatedAt DESC
        LIMIT :limit
        """
    )
    suspend fun searchFts4(ftsQuery: String, limit: Int = 25): List<MemoryRecordEntity>

    @Query(
        """
        SELECT * FROM memory_records
        WHERE subject LIKE '%' || :token || '%'
           OR content LIKE '%' || :token || '%'
           OR normalizedKey LIKE '%' || :token || '%'
        ORDER BY isPinned DESC, importanceScore DESC, updatedAt DESC
        LIMIT :limit
        """
    )
    suspend fun searchLike(token: String, limit: Int = 25): List<MemoryRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: MemoryRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(records: List<MemoryRecordEntity>)

    @Update
    suspend fun update(record: MemoryRecordEntity)

    @Query("UPDATE memory_records SET lastAccessedAt = :accessedAt WHERE id IN (:ids)")
    suspend fun touchAccessed(ids: List<String>, accessedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM memory_records WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM memory_records")
    suspend fun deleteAll()
}

@Dao
interface ConversationDao {
    @Query("SELECT * FROM conversation_sessions WHERE isActive = 1 ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getActiveSession(): ConversationSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: ConversationSessionEntity)

    @Query("UPDATE conversation_sessions SET isActive = 0, updatedAt = :now WHERE isActive = 1")
    suspend fun deactivateAllSessions(now: Long = System.currentTimeMillis())

    @Query("SELECT * FROM conversation_messages WHERE sessionId = :sessionId ORDER BY timestamp ASC, id ASC")
    fun observeMessagesForSession(sessionId: String): Flow<List<ConversationMessageEntity>>

    @Query("SELECT * FROM conversation_messages WHERE sessionId = :sessionId ORDER BY timestamp DESC, id DESC LIMIT :limit")
    suspend fun getRecentMessages(sessionId: String, limit: Int): List<ConversationMessageEntity>

    @Query("SELECT * FROM conversation_messages WHERE sessionId = :sessionId AND isSummarized = 0 ORDER BY timestamp ASC, id ASC")
    suspend fun getUnsummarizedMessages(sessionId: String): List<ConversationMessageEntity>

    @Query("SELECT COUNT(*) FROM conversation_messages WHERE sessionId = :sessionId AND isSummarized = 0")
    suspend fun countUnsummarized(sessionId: String): Int

    @Query("UPDATE conversation_messages SET isSummarized = 1 WHERE id IN (:ids)")
    suspend fun markSummarized(ids: List<Long>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(msg: ConversationMessageEntity): Long

    @Query(
        """
        SELECT * FROM conversation_messages
        WHERE rowid IN (
            SELECT rowid FROM conversation_messages_fts WHERE conversation_messages_fts MATCH :ftsQuery
        )
        ORDER BY timestamp DESC
        LIMIT :limit
        """
    )
    suspend fun searchMessagesFts4(ftsQuery: String, limit: Int = 15): List<ConversationMessageEntity>

    @Query(
        """
        SELECT * FROM conversation_messages
        WHERE content LIKE '%' || :token || '%'
        ORDER BY timestamp DESC
        LIMIT :limit
        """
    )
    suspend fun searchMessagesLike(token: String, limit: Int = 15): List<ConversationMessageEntity>

    @Query("DELETE FROM conversation_messages")
    suspend fun deleteAllMessages()

    @Query("DELETE FROM conversation_sessions")
    suspend fun deleteAllSessions()
}

@Dao
interface ActionLogDao {
    @Query("SELECT * FROM action_logs ORDER BY timestamp DESC LIMIT :limit")
    fun observeAll(limit: Int = 200): Flow<List<ActionLogEntity>>

    @Query("SELECT * FROM action_logs ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getAll(limit: Int = 200): List<ActionLogEntity>

    @Query("SELECT * FROM action_logs WHERE actionId = :actionId LIMIT 1")
    suspend fun getById(actionId: String): ActionLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: ActionLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<ActionLogEntity>)

    @Query("DELETE FROM action_logs")
    suspend fun clearAll()
}

@Dao
interface OperationalTaskDao {
    @Query("SELECT * FROM operational_tasks ORDER BY updatedAt DESC LIMIT :limit")
    fun observeTasks(limit: Int = 100): Flow<List<OperationalTaskEntity>>

    @Query("SELECT * FROM operational_tasks WHERE status = :status ORDER BY dueAtMillis ASC, updatedAt DESC")
    suspend fun getByStatus(status: String): List<OperationalTaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: OperationalTaskEntity)

    @Query("UPDATE operational_tasks SET status = :status, updatedAt = :updatedAt WHERE taskId = :taskId")
    suspend fun updateStatus(taskId: String, status: String, updatedAt: Long = System.currentTimeMillis())
}
