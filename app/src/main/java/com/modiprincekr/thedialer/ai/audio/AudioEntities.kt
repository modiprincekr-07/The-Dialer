package com.modiprincekr.thedialer.ai.audio

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Local user/starter correction dictionary entry for speech-to-text post-processing.
 * Stored exclusively in the standalone Oie Ai Room DB (`oie_ai_memory.db`).
 */
@Entity(
    tableName = "audio_vocabulary_corrections",
    indices = [
        Index(value = ["normalizedSpoken"]),
        Index(value = ["languageCode", "isEnabled"])
    ]
)
data class VocabularyCorrectionEntity(
    @PrimaryKey val correctionId: String,
    val spokenPhrase: String,
    val normalizedSpoken: String,
    val correctedPhrase: String,
    val languageCode: String,
    val phoneticHint: String = "",
    val category: String = "CUSTOM",
    val isStarter: Boolean = false,
    val isEnabled: Boolean = true,
    val usageCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Consented local ASR benchmark sample for tracking WER / CER across English,
 * Hindi, Hinglish, and Khortha on real device hardware.
 */
@Entity(
    tableName = "audio_eval_samples",
    indices = [
        Index(value = ["languageCode", "createdAt"]),
        Index(value = ["createdAt"])
    ]
)
data class AsrEvalSampleEntity(
    @PrimaryKey val sampleId: String,
    val languageCode: String,
    val backendUsed: String,
    val referenceText: String,
    val hypothesisText: String,
    val correctedText: String,
    val werPercent: Float,
    val cerPercent: Float,
    val confidence: Float,
    val durationMs: Long,
    val transcribeMs: Long,
    val audioFilePath: String? = null,
    val consentSavedAudio: Boolean = false,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
