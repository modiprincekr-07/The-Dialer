package com.modiprincekr.thedialer.ai.audio

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VocabularyDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: VocabularyCorrectionEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<VocabularyCorrectionEntity>)

    @Query("SELECT * FROM audio_vocabulary_corrections ORDER BY isStarter ASC, usageCount DESC, updatedAt DESC")
    fun observeAll(): Flow<List<VocabularyCorrectionEntity>>

    @Query("SELECT * FROM audio_vocabulary_corrections WHERE isEnabled = 1 ORDER BY LENGTH(normalizedSpoken) DESC")
    suspend fun getAllEnabled(): List<VocabularyCorrectionEntity>

    @Query("SELECT COUNT(*) FROM audio_vocabulary_corrections WHERE isStarter = 1")
    suspend fun countStarters(): Int

    @Query("SELECT * FROM audio_vocabulary_corrections WHERE normalizedSpoken = :normalized LIMIT 1")
    suspend fun findByNormalizedSpoken(normalized: String): VocabularyCorrectionEntity?

    @Query("UPDATE audio_vocabulary_corrections SET usageCount = usageCount + 1, updatedAt = :now WHERE correctionId = :id")
    suspend fun incrementUsage(id: String, now: Long)

    @Query("DELETE FROM audio_vocabulary_corrections WHERE correctionId = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM audio_vocabulary_corrections WHERE isStarter = 0")
    suspend fun deleteAllUserCustom(): Int
}

@Dao
interface AsrEvalDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(sample: AsrEvalSampleEntity)

    @Query("SELECT * FROM audio_eval_samples ORDER BY createdAt DESC LIMIT :limit")
    fun observeRecent(limit: Int = 100): Flow<List<AsrEvalSampleEntity>>

    @Query("SELECT * FROM audio_eval_samples ORDER BY createdAt DESC")
    suspend fun getAll(): List<AsrEvalSampleEntity>

    @Query("SELECT * FROM audio_eval_samples WHERE sampleId = :id LIMIT 1")
    suspend fun getById(id: String): AsrEvalSampleEntity?

    @Query("DELETE FROM audio_eval_samples WHERE sampleId = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM audio_eval_samples")
    suspend fun deleteAll()
}
