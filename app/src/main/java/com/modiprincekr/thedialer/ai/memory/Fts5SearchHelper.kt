package com.modiprincekr.thedialer.ai.memory

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Runtime FTS5 capability detector + optional auxiliary full-text index helper.
 *
 * Room's compile-time entity validation requires FTS4 for universal SQLite compatibility.
 * This helper safely probes SQLite `fts5` at runtime inside `runCatching` and maintains auxiliary
 * `memory_fts5` / `conversation_fts5` virtual tables outside Room's schema validator so:
 * - Devices with SQLite FTS5 get ranked `bm25()` full-text search.
 * - Older OEM SQLite builds without FTS5 fall back transparently to Room `@Fts4` + `LIKE`.
 */
object Fts5SearchHelper {

    private const val MEM_FTS5 = "memory_fts5"
    private const val CONV_FTS5 = "conversation_fts5"

    private val _isFts5Active = MutableStateFlow(false)
    val isFts5Active: StateFlow<Boolean> = _isFts5Active.asStateFlow()

    @Volatile
    private var probed = false

    fun onDatabaseOpen(db: SupportSQLiteDatabase) {
        if (probed && !_isFts5Active.value) return
        val supported = runCatching {
            db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS _fts5_probe_tmp USING fts5(x)")
            db.execSQL("DROP TABLE IF EXISTS _fts5_probe_tmp")
            true
        }.getOrDefault(false)

        probed = true
        if (!supported) {
            _isFts5Active.value = false
            return
        }

        val tablesReady = runCatching {
            db.execSQL(
                """
                CREATE VIRTUAL TABLE IF NOT EXISTS $MEM_FTS5 USING fts5(
                    memory_id UNINDEXED,
                    category,
                    subject,
                    normalized_key,
                    content,
                    tokenize = 'unicode61 remove_diacritics 2'
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE VIRTUAL TABLE IF NOT EXISTS $CONV_FTS5 USING fts5(
                    message_id UNINDEXED,
                    session_id UNINDEXED,
                    content,
                    tokenize = 'unicode61 remove_diacritics 2'
                )
                """.trimIndent()
            )
            true
        }.getOrDefault(false)

        _isFts5Active.value = tablesReady
    }

    fun indexMemoryRecord(db: SupportSQLiteDatabase, record: MemoryRecordEntity) {
        if (!_isFts5Active.value) return
        runCatching {
            db.delete(MEM_FTS5, "memory_id = ?", arrayOf(record.id))
            val cv = ContentValues().apply {
                put("memory_id", record.id)
                put("category", record.category.name)
                put("subject", record.subject)
                put("normalized_key", record.normalizedKey)
                put("content", record.content)
            }
            db.insert(MEM_FTS5, SQLiteDatabase.CONFLICT_REPLACE, cv)
        }
    }

    fun deleteMemoryRecord(db: SupportSQLiteDatabase, id: String) {
        if (!_isFts5Active.value) return
        runCatching { db.delete(MEM_FTS5, "memory_id = ?", arrayOf(id)) }
    }

    fun clearAllMemories(db: SupportSQLiteDatabase) {
        if (!_isFts5Active.value) return
        runCatching { db.execSQL("DELETE FROM $MEM_FTS5") }
    }

    fun rebuildMemoryIndex(db: SupportSQLiteDatabase, allRecords: List<MemoryRecordEntity>) {
        if (!_isFts5Active.value) return
        runCatching {
            db.beginTransaction()
            try {
                db.execSQL("DELETE FROM $MEM_FTS5")
                allRecords.forEach { rec ->
                    val cv = ContentValues().apply {
                        put("memory_id", rec.id)
                        put("category", rec.category.name)
                        put("subject", rec.subject)
                        put("normalized_key", rec.normalizedKey)
                        put("content", rec.content)
                    }
                    db.insert(MEM_FTS5, SQLiteDatabase.CONFLICT_REPLACE, cv)
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    fun indexConversationMessage(db: SupportSQLiteDatabase, msgId: Long, sessionId: String, content: String) {
        if (!_isFts5Active.value || msgId <= 0L || content.isBlank()) return
        runCatching {
            val cv = ContentValues().apply {
                put("message_id", msgId.toString())
                put("session_id", sessionId)
                put("content", content)
            }
            db.insert(CONV_FTS5, SQLiteDatabase.CONFLICT_REPLACE, cv)
        }
    }

    fun clearConversationIndex(db: SupportSQLiteDatabase) {
        if (!_isFts5Active.value) return
        runCatching { db.execSQL("DELETE FROM $CONV_FTS5") }
    }

    /**
     * Ranked FTS5 BM25 memory search returning ordered `memory_id`s, or null if FTS5 is unavailable.
     */
    fun searchMemoryIdsBm25(db: SupportSQLiteDatabase, rawQuery: String, limit: Int = 20): List<String>? {
        if (!_isFts5Active.value) return null
        val matchExpr = buildFtsMatchExpression(rawQuery, useOr = true) ?: return emptyList()
        return runCatching {
            db.query(
                "SELECT memory_id FROM $MEM_FTS5 WHERE $MEM_FTS5 MATCH ? ORDER BY bm25($MEM_FTS5) LIMIT ?",
                arrayOf(matchExpr, limit.toString())
            ).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        cursor.getString(0)?.takeIf { it.isNotBlank() }?.let { add(it) }
                    }
                }
            }
        }.getOrNull()
    }

    fun searchConversationMessageIdsBm25(db: SupportSQLiteDatabase, rawQuery: String, limit: Int = 12): List<Long>? {
        if (!_isFts5Active.value) return null
        val matchExpr = buildFtsMatchExpression(rawQuery, useOr = true) ?: return emptyList()
        return runCatching {
            db.query(
                "SELECT message_id FROM $CONV_FTS5 WHERE $CONV_FTS5 MATCH ? ORDER BY bm25($CONV_FTS5) LIMIT ?",
                arrayOf(matchExpr, limit.toString())
            ).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        cursor.getString(0)?.toLongOrNull()?.let { add(it) }
                    }
                }
            }
        }.getOrNull()
    }

    fun buildFtsMatchExpression(rawQuery: String, useOr: Boolean = true): String? {
        val tokens = rawQuery.lowercase(Locale.ROOT)
            .split(Regex("[^a-z0-9\\u0900-\\u097F]+"))
            .map { it.trim() }
            .filter { it.length >= 2 }
            .distinct()
            .take(8)
        if (tokens.isEmpty()) return null
        val joiner = if (useOr) " OR " else " "
        return tokens.joinToString(joiner) { tok ->
            val safe = tok.replace("\"", "")
            "${safe}*"
        }
    }
}
