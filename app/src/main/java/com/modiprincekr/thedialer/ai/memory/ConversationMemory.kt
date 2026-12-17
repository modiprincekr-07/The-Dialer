package com.modiprincekr.thedialer.ai.memory

import android.content.Context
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
import java.util.UUID

/**
 * Layer 1 Short-Term Session Context:
 * - Persists Oie Ai chat turns into Room `conversation_messages` so chats survive app restarts.
 * - Indexes turns into `Fts5SearchHelper` (`conversation_fts5`) alongside Room `@Fts4`.
 * - Tracks temporary unfinished-task / clarification state in memory for natural follow-ups.
 * - Clearing conversation wipes ONLY chat sessions/messages, leaving long-term `memory_records` intact.
 */
object ConversationMemory {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()

    @Volatile
    private var activeSessionId: String? = null

    private val _pendingTaskHint = MutableStateFlow<String?>(null)
    val pendingTaskHint: StateFlow<String?> = _pendingTaskHint.asStateFlow()

    fun setPendingTaskHint(hint: String?) {
        _pendingTaskHint.value = hint?.takeIf { it.isNotBlank() }
    }

    suspend fun getOrCreateActiveSessionId(context: Context): String {
        activeSessionId?.let { return it }
        val db = MemoryRepository.ensureInitialized(context)
        return mutex.withLock {
            activeSessionId?.let { return it }
            val existing = db.conversationDao().getActiveSession()
            val sid = if (existing != null) {
                existing.sessionId
            } else {
                val created = ConversationSessionEntity(
                    sessionId = "session_${UUID.randomUUID()}",
                    title = "Oie Ai Chat",
                    isActive = true
                )
                db.conversationDao().upsertSession(created)
                created.sessionId
            }
            activeSessionId = sid
            sid
        }
    }

    suspend fun loadMessagesSnapshot(context: Context, limit: Int = 80): List<ConversationMessageEntity> {
        val db = MemoryRepository.ensureInitialized(context)
        val sid = getOrCreateActiveSessionId(context)
        return db.conversationDao().getRecentMessages(sid, limit).asReversed()
    }

    suspend fun getRecentContextTurns(context: Context, limit: Int = 6): List<Pair<Boolean, String>> {
        val msgs = loadMessagesSnapshot(context, limit = limit)
        return msgs
            .filter { it.role == "user" || it.role == "assistant" }
            .takeLast(limit)
            .map { (it.role == "user") to it.content }
    }

    suspend fun recordTurn(
        context: Context,
        isUser: Boolean,
        content: String,
        language: String = "en",
        modelUsed: String? = null,
        linkedActionId: String? = null
    ) {
        val appCtx = context.applicationContext
        val cleanContent = content.trim()
        if (cleanContent.isBlank()) return

        val db = MemoryRepository.ensureInitialized(appCtx)
        val sid = getOrCreateActiveSessionId(appCtx)
        val now = System.currentTimeMillis()
        val entity = ConversationMessageEntity(
            sessionId = sid,
            role = if (isUser) "user" else "assistant",
            content = cleanContent,
            language = language,
            modelUsed = modelUsed,
            linkedActionId = linkedActionId,
            isSummarized = false,
            timestamp = now
        )
        val insertedId = db.conversationDao().insertMessage(entity)
        val session = db.conversationDao().getActiveSession()
        if (session != null) {
            val newTitle = if (isUser && session.title == "Oie Ai Chat") {
                PromptSanitizer.sanitizeInline(cleanContent, 42)
            } else {
                session.title
            }
            db.conversationDao().upsertSession(session.copy(title = newTitle, updatedAt = now))
        }
        Fts5SearchHelper.indexConversationMessage(
            db.openHelper.writableDatabase,
            insertedId,
            sid,
            cleanContent
        )

        // Trigger background compaction when >= 12 unsummarized turns accumulate
        val unsummarizedCount = db.conversationDao().countUnsummarized(sid)
        if (unsummarizedCount >= 12) {
            scope.launch {
                MemorySummarizer.compactOldTurnsIfNeeded(appCtx, sid)
            }
        }
    }

    /**
     * Clears active chat conversation messages & sessions WITHOUT deleting long-term `memory_records`.
     */
    suspend fun clearConversationHistory(context: Context) {
        val appCtx = context.applicationContext
        val db = MemoryRepository.ensureInitialized(appCtx)
        mutex.withLock {
            db.conversationDao().deleteAllMessages()
            db.conversationDao().deleteAllSessions()
            Fts5SearchHelper.clearConversationIndex(db.openHelper.writableDatabase)
            val fresh = ConversationSessionEntity(
                sessionId = "session_${UUID.randomUUID()}",
                title = "Oie Ai Chat",
                isActive = true
            )
            db.conversationDao().upsertSession(fresh)
            activeSessionId = fresh.sessionId
            _pendingTaskHint.value = null
        }
    }
}
