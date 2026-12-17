package com.modiprincekr.thedialer.ai.memory

import android.content.Context
import android.content.SharedPreferences
import androidx.room.withTransaction
import com.modiprincekr.thedialer.ai.core.ActionCategory
import com.modiprincekr.thedialer.ai.core.ActionHistoryEntry
import com.modiprincekr.thedialer.ai.core.ActionStatus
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
import org.json.JSONArray
import java.io.File
import java.util.Locale
import java.util.UUID

data class MemoryPreferences(
    val memoryEnabled: Boolean = true,
    val rememberPersonalFacts: Boolean = true,
    val rememberConversationSummaries: Boolean = true,
    val rememberPreferences: Boolean = true
)

/**
 * Thread-safe repository backing Oie Ai's 4-layer Room + FTS5/FTS4 memory system.
 *
 * Performs idempotent one-time JSON migration (`oie_ai_memory.json` & `oie_ai_action_history.json`)
 * inside a Room transaction, renaming originals to `.migrated.bak` only after commit.
 */
object MemoryRepository {

    private const val PREFS_NAME = "oie_ai_memory_prefs"
    private const val KEY_MEMORY_ENABLED = "memory_enabled"
    private const val KEY_PERSONAL_FACTS = "remember_personal_facts"
    private const val KEY_CONV_SUMMARIES = "remember_conversation_summaries"
    private const val KEY_PREFERENCES = "remember_preferences"
    private const val KEY_JSON_MIGRATED = "legacy_json_migrated_v1"

    private const val LEGACY_MEMORY_FILE = "oie_ai_memory.json"
    private const val LEGACY_HISTORY_FILE = "oie_ai_action_history.json"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val initMutex = Mutex()

    @Volatile
    private var initialized = false

    private val _preferences = MutableStateFlow(MemoryPreferences())
    val preferences: StateFlow<MemoryPreferences> = _preferences.asStateFlow()

    private val _memories = MutableStateFlow<List<MemoryRecordEntity>>(emptyList())
    val memories: StateFlow<List<MemoryRecordEntity>> = _memories.asStateFlow()

    private val _actionLogs = MutableStateFlow<List<ActionLogEntity>>(emptyList())
    val actionLogs: StateFlow<List<ActionLogEntity>> = _actionLogs.asStateFlow()

    private val _migrationDone = MutableStateFlow(false)
    val migrationDone: StateFlow<Boolean> = _migrationDone.asStateFlow()

    val isFts5Active: StateFlow<Boolean> = Fts5SearchHelper.isFts5Active

    fun getPreferences(context: Context): MemoryPreferences {
        val sp = prefs(context.applicationContext)
        return MemoryPreferences(
            memoryEnabled = sp.getBoolean(KEY_MEMORY_ENABLED, true),
            rememberPersonalFacts = sp.getBoolean(KEY_PERSONAL_FACTS, true),
            rememberConversationSummaries = sp.getBoolean(KEY_CONV_SUMMARIES, true),
            rememberPreferences = sp.getBoolean(KEY_PREFERENCES, true)
        ).also { _preferences.value = it }
    }

    fun updatePreferences(context: Context, transform: (MemoryPreferences) -> MemoryPreferences): MemoryPreferences {
        val appCtx = context.applicationContext
        val updated = transform(getPreferences(appCtx))
        prefs(appCtx).edit()
            .putBoolean(KEY_MEMORY_ENABLED, updated.memoryEnabled)
            .putBoolean(KEY_PERSONAL_FACTS, updated.rememberPersonalFacts)
            .putBoolean(KEY_CONV_SUMMARIES, updated.rememberConversationSummaries)
            .putBoolean(KEY_PREFERENCES, updated.rememberPreferences)
            .apply()
        _preferences.value = updated
        return updated
    }

    fun initializeAsync(context: Context) {
        if (initialized) return
        val appCtx = context.applicationContext
        getPreferences(appCtx)
        scope.launch {
            ensureInitialized(appCtx)
        }
    }

    suspend fun ensureInitialized(context: Context): AiDatabase {
        val appCtx = context.applicationContext
        val db = AiDatabase.getInstance(appCtx)
        if (initialized) return db

        initMutex.withLock {
            if (initialized) return db
            getPreferences(appCtx)
            migrateLegacyJsonIfNeeded(appCtx, db)
            _memories.value = db.memoryDao().getAllMemories()
            _actionLogs.value = db.actionLogDao().getAll(200)

            // Ensure FTS5 index matches Room records on open
            Fts5SearchHelper.rebuildMemoryIndex(
                db.openHelper.writableDatabase,
                _memories.value
            )

            // Keep reactive StateFlows synced with Room DAOs
            scope.launch {
                db.memoryDao().observeAllMemories().collect { _memories.value = it }
            }
            scope.launch {
                db.actionLogDao().observeAll(200).collect { _actionLogs.value = it }
            }
            initialized = true
        }
        return db
    }

    private suspend fun migrateLegacyJsonIfNeeded(appCtx: Context, db: AiDatabase) {
        val sp = prefs(appCtx)
        val memFile = File(appCtx.filesDir, LEGACY_MEMORY_FILE)
        val histFile = File(appCtx.filesDir, LEGACY_HISTORY_FILE)

        if (sp.getBoolean(KEY_JSON_MIGRATED, false) && !memFile.exists() && !histFile.exists()) {
            // Safely purge stale .migrated.bak backups only after confirming Room DB is accessible.
            val dbHealthy = runCatching {
                db.memoryDao().getAllMemories()
                true
            }.getOrDefault(false)
            if (dbHealthy) {
                File(appCtx.filesDir, "$LEGACY_MEMORY_FILE.migrated.bak").takeIf { it.exists() }?.let {
                    runCatching { it.delete() }
                }
                File(appCtx.filesDir, "$LEGACY_HISTORY_FILE.migrated.bak").takeIf { it.exists() }?.let {
                    runCatching { it.delete() }
                }
            }
            _migrationDone.value = true
            return
        }

        val migratedMemories = parseLegacyMemoryJson(memFile)
        val migratedActions = parseLegacyActionHistoryJson(histFile)

        db.withTransaction {
            if (migratedMemories.isNotEmpty()) {
                val existing = db.memoryDao().getAllMemories()
                val existingIds = existing.mapTo(HashSet()) { it.id }
                val existingKeys = existing.mapTo(HashSet()) { "${it.category.name}:${it.normalizedKey}" }
                val toInsert = migratedMemories.filter {
                    it.id !in existingIds && "${it.category.name}:${it.normalizedKey}" !in existingKeys
                }
                if (toInsert.isNotEmpty()) {
                    db.memoryDao().upsertAll(toInsert)
                }
            }
            if (migratedActions.isNotEmpty()) {
                val existingIds = db.actionLogDao().getAll(500).mapTo(HashSet()) { it.actionId }
                val toInsert = migratedActions.filter { it.actionId !in existingIds }
                if (toInsert.isNotEmpty()) {
                    db.actionLogDao().upsertAll(toInsert)
                }
            }
            if (db.conversationDao().getActiveSession() == null) {
                db.conversationDao().upsertSession(
                    ConversationSessionEntity(
                        sessionId = "session_${UUID.randomUUID()}",
                        title = "Oie Ai Chat",
                        isActive = true
                    )
                )
            }
        }

        // Rename originals ONLY after Room transaction commits cleanly
        if (memFile.exists()) {
            val bak = File(appCtx.filesDir, "$LEGACY_MEMORY_FILE.migrated.bak")
            if (!memFile.renameTo(bak)) {
                runCatching { memFile.copyTo(bak, overwrite = true); memFile.delete() }
            }
        }
        if (histFile.exists()) {
            val bak = File(appCtx.filesDir, "$LEGACY_HISTORY_FILE.migrated.bak")
            if (!histFile.renameTo(bak)) {
                runCatching { histFile.copyTo(bak, overwrite = true); histFile.delete() }
            }
        }

        sp.edit().putBoolean(KEY_JSON_MIGRATED, true).apply()
        _migrationDone.value = true
    }

    private fun parseLegacyMemoryJson(file: File): List<MemoryRecordEntity> {
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val subject = PromptSanitizer.sanitizeInline(obj.optString("subject"), 80)
                    val value = PromptSanitizer.sanitizeInline(obj.optString("value"), 260)
                    if (subject.isBlank() || value.isBlank()) continue
                    val legacyCat = obj.optString("category", "FACT").uppercase(Locale.ROOT)
                    val mappedCat = when (legacyCat) {
                        "BIRTHDAY" -> MemoryCategory.BIRTHDAY
                        "RELATIONSHIP" -> MemoryCategory.RELATIONSHIP
                        "PREFERENCE" -> MemoryCategory.PREFERENCE
                        else -> MemoryCategory.PERSONAL
                    }
                    val ts = obj.optLong("timestamp", System.currentTimeMillis())
                    val id = obj.optString("id").ifBlank { "mem_mig_$i" }
                    add(
                        MemoryRecordEntity(
                            id = id,
                            category = mappedCat,
                            subject = subject,
                            normalizedKey = normalizeKey(subject),
                            content = value,
                            sourceType = if (legacyCat == "CORRECTION") MemorySourceType.USER_CORRECTED else MemorySourceType.USER_EXPLICIT,
                            certainty = MemoryCertainty.CONFIRMED_FACT,
                            importanceScore = 80,
                            isPinned = mappedCat == MemoryCategory.PREFERENCE,
                            createdAt = ts,
                            updatedAt = ts,
                            lastAccessedAt = ts
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun parseLegacyActionHistoryJson(file: File): List<ActionLogEntity> {
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            val seenKeys = HashSet<String>()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val actionId = obj.optString("actionId").ifBlank { continue }
                    val toolName = obj.optString("toolName")
                    val rawKey = obj.optString("idempotencyKey").trim()
                    val safeKey = if (rawKey.isNotBlank() && seenKeys.add(rawKey)) rawKey else "idem_$actionId"
                    seenKeys.add(safeKey)
                    add(
                        ActionLogEntity(
                            actionId = actionId,
                            idempotencyKey = safeKey,
                            toolName = toolName,
                            category = obj.optString("category").ifBlank { ActionCategory.PRIVACY.name },
                            title = obj.optString("title").ifBlank { toolName },
                            redactedSummary = obj.optString("redactedSummary"),
                            status = obj.optString("status").ifBlank { ActionStatus.COMPLETED.name },
                            verificationNote = obj.optString("verificationNote"),
                            undoPayload = obj.optString("undoPayload").takeIf { it.isNotBlank() },
                            undoToken = obj.optString("undoToken").takeIf { it.isNotBlank() },
                            timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun upsertMemory(
        context: Context,
        category: MemoryCategory,
        subject: String,
        content: String,
        sourceType: MemorySourceType = MemorySourceType.USER_EXPLICIT,
        certainty: MemoryCertainty = MemoryCertainty.CONFIRMED_FACT,
        importanceScore: Int = 75,
        sourceSessionId: String? = null,
        isPinned: Boolean = category == MemoryCategory.PREFERENCE,
        isUserEdited: Boolean = false
    ): MemoryRecordEntity {
        val db = ensureInitialized(context)
        val cleanSubject = PromptSanitizer.sanitizeInline(subject, 80).ifBlank { "Note" }
        val cleanContent = PromptSanitizer.sanitizeInline(content, 400)
        val normKey = normalizeKey(cleanSubject)
        val now = System.currentTimeMillis()

        val existing = db.memoryDao().findByCategoryAndKey(category, normKey)
        val entity = if (existing != null) {
            existing.copy(
                subject = cleanSubject,
                content = cleanContent,
                sourceType = sourceType,
                sourceSessionId = sourceSessionId ?: existing.sourceSessionId,
                certainty = certainty,
                importanceScore = maxOf(existing.importanceScore, importanceScore.coerceIn(0, 100)),
                isPinned = existing.isPinned || isPinned,
                isUserEdited = existing.isUserEdited || isUserEdited,
                updatedAt = now,
                lastAccessedAt = now
            )
        } else {
            MemoryRecordEntity(
                id = "mem_${UUID.randomUUID()}",
                category = category,
                subject = cleanSubject,
                normalizedKey = normKey,
                content = cleanContent,
                sourceType = sourceType,
                sourceSessionId = sourceSessionId,
                certainty = certainty,
                importanceScore = importanceScore.coerceIn(0, 100),
                isPinned = isPinned,
                isUserEdited = isUserEdited,
                createdAt = now,
                updatedAt = now,
                lastAccessedAt = now
            )
        }
        db.memoryDao().upsert(entity)
        Fts5SearchHelper.indexMemoryRecord(db.openHelper.writableDatabase, entity)
        _memories.value = db.memoryDao().getAllMemories()
        return entity
    }

    suspend fun confirmMemory(context: Context, memoryId: String): MemoryRecordEntity? {
        val db = ensureInitialized(context)
        val current = db.memoryDao().getById(memoryId) ?: return null
        val updated = current.copy(
            certainty = MemoryCertainty.CONFIRMED_FACT,
            sourceType = MemorySourceType.USER_CORRECTED,
            importanceScore = maxOf(current.importanceScore, 80),
            updatedAt = System.currentTimeMillis()
        )
        db.memoryDao().update(updated)
        Fts5SearchHelper.indexMemoryRecord(db.openHelper.writableDatabase, updated)
        _memories.value = db.memoryDao().getAllMemories()
        return updated
    }

    suspend fun editMemory(
        context: Context,
        memoryId: String,
        newCategory: MemoryCategory,
        newSubject: String,
        newContent: String
    ): MemoryRecordEntity? {
        val db = ensureInitialized(context)
        val current = db.memoryDao().getById(memoryId) ?: return null
        val cleanSubj = PromptSanitizer.sanitizeInline(newSubject, 80).ifBlank { current.subject }
        val cleanBody = PromptSanitizer.sanitizeInline(newContent, 400).ifBlank { current.content }
        val updated = current.copy(
            category = newCategory,
            subject = cleanSubj,
            normalizedKey = normalizeKey(cleanSubj),
            content = cleanBody,
            certainty = MemoryCertainty.CONFIRMED_FACT,
            sourceType = MemorySourceType.USER_CORRECTED,
            isUserEdited = true,
            updatedAt = System.currentTimeMillis()
        )
        db.memoryDao().update(updated)
        Fts5SearchHelper.indexMemoryRecord(db.openHelper.writableDatabase, updated)
        _memories.value = db.memoryDao().getAllMemories()
        return updated
    }

    suspend fun deleteMemory(context: Context, memoryId: String) {
        val db = ensureInitialized(context)
        db.memoryDao().deleteById(memoryId)
        Fts5SearchHelper.deleteMemoryRecord(db.openHelper.writableDatabase, memoryId)
        _memories.value = db.memoryDao().getAllMemories()
    }

    suspend fun upsertActionLog(context: Context, entry: ActionHistoryEntry) {
        val db = ensureInitialized(context)
        val safeKey = entry.idempotencyKey.trim().ifBlank { "idem_${entry.actionId}" }
        val entity = ActionLogEntity(
            actionId = entry.actionId,
            idempotencyKey = safeKey,
            toolName = entry.toolName,
            category = entry.category.name,
            title = entry.title,
            redactedSummary = entry.redactedSummary,
            status = entry.status.name,
            verificationNote = entry.verificationNote,
            undoPayload = entry.undoPayload,
            undoToken = entry.undoToken,
            timestamp = entry.timestamp
        )
        db.actionLogDao().upsert(entity)
        _actionLogs.value = db.actionLogDao().getAll(200)
    }

    suspend fun getActionLogs(context: Context): List<ActionHistoryEntry> {
        val db = ensureInitialized(context)
        return db.actionLogDao().getAll(200).map { it.toHistoryEntry() }
    }

    suspend fun updateActionLogStatus(
        context: Context,
        actionId: String,
        newStatus: ActionStatus,
        verificationNote: String? = null,
        newSummary: String? = null,
        undoPayload: String? = null,
        undoToken: String? = null
    ) {
        val db = ensureInitialized(context)
        val existing = db.actionLogDao().getById(actionId) ?: return
        db.actionLogDao().upsert(
            existing.copy(
                status = newStatus.name,
                verificationNote = verificationNote ?: existing.verificationNote,
                redactedSummary = newSummary ?: existing.redactedSummary,
                undoPayload = undoPayload ?: existing.undoPayload,
                undoToken = undoToken ?: existing.undoToken,
                timestamp = System.currentTimeMillis()
            )
        )
        _actionLogs.value = db.actionLogDao().getAll(200)
    }

    suspend fun clearActionLogs(context: Context) {
        val db = ensureInitialized(context)
        db.actionLogDao().clearAll()
        _actionLogs.value = emptyList()
    }

    suspend fun saveOperationalTask(context: Context, task: OperationalTaskEntity) {
        val db = ensureInitialized(context)
        db.operationalTaskDao().upsert(task)
    }

    fun normalizeKey(raw: String): String =
        raw.trim()
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9\\u0900-\\u097F]+"), "_")
            .trim('_')
            .ifBlank { "note" }

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}

fun ActionLogEntity.toHistoryEntry(): ActionHistoryEntry = ActionHistoryEntry(
    actionId = actionId,
    idempotencyKey = idempotencyKey,
    toolName = toolName,
    category = runCatching { ActionCategory.valueOf(category) }.getOrDefault(ActionCategory.PRIVACY),
    title = title,
    redactedSummary = redactedSummary,
    status = runCatching { ActionStatus.valueOf(status) }.getOrDefault(ActionStatus.COMPLETED),
    verificationNote = verificationNote,
    timestamp = timestamp,
    undoPayload = undoPayload,
    undoToken = undoToken
)
