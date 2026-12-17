package com.modiprincekr.thedialer.ai.memory

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase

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
        MemoryEmbeddingEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(AiTypeConverters::class)
abstract class AiDatabase : RoomDatabase() {

    abstract fun memoryDao(): MemoryDao
    abstract fun conversationDao(): ConversationDao
    abstract fun actionLogDao(): ActionLogDao
    abstract fun operationalTaskDao(): OperationalTaskDao

    companion object {
        private const val DB_NAME = "oie_ai_memory.db"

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
