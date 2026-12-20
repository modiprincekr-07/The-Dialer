package com.modiprincekr.thedialer.ai.memory

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.modiprincekr.thedialer.ai.audio.AsrEvalDao
import com.modiprincekr.thedialer.ai.audio.AsrEvalSampleEntity
import com.modiprincekr.thedialer.ai.audio.VocabularyCorrectionEntity
import com.modiprincekr.thedialer.ai.audio.VocabularyDao
import com.modiprincekr.thedialer.ai.scheduling.ScheduledTaskDao
import com.modiprincekr.thedialer.ai.scheduling.ScheduledTaskEntity
import com.modiprincekr.thedialer.kadi.KadiDao
import com.modiprincekr.thedialer.kadi.KadiEdgeEntity
import com.modiprincekr.thedialer.kadi.KadiNodeEntity

/**
 * Standalone Room Database for Oie Ai's 4-Layer Local-First Memory & Action Audit Log.
 *
 * Completely isolated from system Contacts/CallLog/SMS providers and `finance_ledger_prefs`.
 * Schema changes MUST bump [version] with explicit non-destructive `Migration(from, to)` objects.
 */
@Database(
    entities = [
        ConversationSessionEntity::class,
        ConversationMessageEntity::class,
        MemoryRecordEntity::class,
        MemoryRecordFts4::class,
        ConversationMessageFts4::class,
        OperationalTaskEntity::class,
        ActionLogEntity::class,
        MemoryEmbeddingEntity::class,
        ScheduledTaskEntity::class,
        VocabularyCorrectionEntity::class,
        AsrEvalSampleEntity::class,
        KadiNodeEntity::class,
        KadiEdgeEntity::class
    ],
    version = 4,
    exportSchema = true
)
@TypeConverters(AiTypeConverters::class)
abstract class AiDatabase : RoomDatabase() {

    abstract fun memoryDao(): MemoryDao
    abstract fun conversationDao(): ConversationDao
    abstract fun actionLogDao(): ActionLogDao
    abstract fun operationalTaskDao(): OperationalTaskDao
    abstract fun scheduledTaskDao(): ScheduledTaskDao
    abstract fun vocabularyDao(): VocabularyDao
    abstract fun asrEvalDao(): AsrEvalDao
    abstract fun kadiDao(): KadiDao

    companion object {
        private const val DB_NAME = "oie_ai_memory.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `scheduled_tasks` (
                        `taskId` TEXT NOT NULL,
                        `idempotencyKey` TEXT NOT NULL,
                        `taskType` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `originalRequest` TEXT NOT NULL,
                        `triggerAtMillis` INTEGER NOT NULL,
                        `timeZoneId` TEXT NOT NULL,
                        `recurrence` TEXT NOT NULL,
                        `recurrenceDaysCsv` TEXT NOT NULL,
                        `recurrenceIntervalDays` INTEGER NOT NULL,
                        `localHour` INTEGER NOT NULL,
                        `localMinute` INTEGER NOT NULL,
                        `targetContactId` TEXT,
                        `targetContactName` TEXT,
                        `targetPhoneNumber` TEXT,
                        `isHiddenTarget` INTEGER NOT NULL,
                        `actionPayloadJson` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `requiresExactAlarm` INTEGER NOT NULL,
                        `lastTriggeredAtMillis` INTEGER,
                        `triggerCount` INTEGER NOT NULL,
                        `linkedActionId` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`taskId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_scheduled_tasks_idempotencyKey` ON `scheduled_tasks` (`idempotencyKey`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_scheduled_tasks_triggerAtMillis` ON `scheduled_tasks` (`triggerAtMillis`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_scheduled_tasks_status` ON `scheduled_tasks` (`status`)"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `audio_vocabulary_corrections` (
                        `correctionId` TEXT NOT NULL,
                        `spokenPhrase` TEXT NOT NULL,
                        `normalizedSpoken` TEXT NOT NULL,
                        `correctedPhrase` TEXT NOT NULL,
                        `languageCode` TEXT NOT NULL,
                        `phoneticHint` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `isStarter` INTEGER NOT NULL,
                        `isEnabled` INTEGER NOT NULL,
                        `usageCount` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`correctionId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_audio_vocabulary_corrections_normalizedSpoken` ON `audio_vocabulary_corrections` (`normalizedSpoken`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_audio_vocabulary_corrections_languageCode_isEnabled` ON `audio_vocabulary_corrections` (`languageCode`, `isEnabled`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `audio_eval_samples` (
                        `sampleId` TEXT NOT NULL,
                        `languageCode` TEXT NOT NULL,
                        `backendUsed` TEXT NOT NULL,
                        `referenceText` TEXT NOT NULL,
                        `hypothesisText` TEXT NOT NULL,
                        `correctedText` TEXT NOT NULL,
                        `werPercent` REAL NOT NULL,
                        `cerPercent` REAL NOT NULL,
                        `confidence` REAL NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `transcribeMs` INTEGER NOT NULL,
                        `audioFilePath` TEXT,
                        `consentSavedAudio` INTEGER NOT NULL,
                        `notes` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`sampleId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_audio_eval_samples_languageCode_createdAt` ON `audio_eval_samples` (`languageCode`, `createdAt`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_audio_eval_samples_createdAt` ON `audio_eval_samples` (`createdAt`)"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `kadi_nodes` (
                        `nodeId` TEXT NOT NULL,
                        `isCenter` INTEGER NOT NULL,
                        `displayLabel` TEXT NOT NULL,
                        `relationLabel` TEXT NOT NULL,
                        `contextTag` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `accentColorHex` TEXT,
                        `contactId` TEXT,
                        `lookupKey` TEXT,
                        `phoneNumber` TEXT,
                        `photoUri` TEXT,
                        `dirX` REAL NOT NULL,
                        `dirY` REAL NOT NULL,
                        `dirZ` REAL NOT NULL,
                        `radialDistance` REAL NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`nodeId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_kadi_nodes_contactId` ON `kadi_nodes` (`contactId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_kadi_nodes_phoneNumber` ON `kadi_nodes` (`phoneNumber`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `kadi_edges` (
                        `edgeId` TEXT NOT NULL,
                        `fromNodeId` TEXT NOT NULL,
                        `toNodeId` TEXT NOT NULL,
                        `edgeRelation` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`edgeId`),
                        FOREIGN KEY(`fromNodeId`) REFERENCES `kadi_nodes`(`nodeId`) ON DELETE CASCADE,
                        FOREIGN KEY(`toNodeId`) REFERENCES `kadi_nodes`(`nodeId`) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_kadi_edges_fromNodeId` ON `kadi_edges` (`fromNodeId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_kadi_edges_toNodeId` ON `kadi_edges` (`toNodeId`)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_kadi_edges_fromNodeId_toNodeId` ON `kadi_edges` (`fromNodeId`, `toNodeId`)"
                )
            }
        }

        @Volatile
        private var instance: AiDatabase? = null

        fun getInstance(context: Context): AiDatabase {
            instance?.let { return it }
            return synchronized(this) {
                instance ?: buildDatabase(context.applicationContext).also { instance = it }
            }
        }

        private fun buildDatabase(appCtx: Context): AiDatabase {
            return Room.databaseBuilder(appCtx, AiDatabase::class.java, DB_NAME)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                .addCallback(object : Callback() {
                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        runCatching { db.setForeignKeyConstraintsEnabled(true) }
                        Fts5SearchHelper.onDatabaseOpen(db)
                    }
                })
                .build()
        }
    }
}
