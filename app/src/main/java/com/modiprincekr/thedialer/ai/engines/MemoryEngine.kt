package com.modiprincekr.thedialer.ai.engines

import android.content.Context
import com.modiprincekr.thedialer.ai.LearnedMemoryItem
import com.modiprincekr.thedialer.ai.MemoryCategory
import com.modiprincekr.thedialer.ai.OieAiMemoryManager
import com.modiprincekr.thedialer.ai.memory.MemoryCertainty
import com.modiprincekr.thedialer.ai.memory.MemoryRepository
import com.modiprincekr.thedialer.ai.memory.MemoryRetriever
import com.modiprincekr.thedialer.ai.memory.MemorySourceType
import com.modiprincekr.thedialer.ai.memory.PersonalMemory
import kotlinx.coroutines.runBlocking
import com.modiprincekr.thedialer.ai.memory.MemoryCategory as RoomMemoryCategory

/**
 * Deterministic Memory Engine delegating cleanly to the Phase 3 Room + FTS5/FTS4 layer
 * ([MemoryRepository], [PersonalMemory], [MemoryRetriever]) while keeping [OieAiMemoryManager]
 * compatibility intact and enforcing [HiddenContactGuard] on birthday/contact queries.
 */
object MemoryEngine {

    fun initialize(context: Context) {
        OieAiMemoryManager.initialize(context.applicationContext)
    }

    fun listMemories(context: Context): List<LearnedMemoryItem> {
        initialize(context)
        return OieAiMemoryManager.memories.value
    }

    fun learnFromChat(context: Context, message: String, langTag: String): String? =
        OieAiMemoryManager.tryLearnFromMessage(context.applicationContext, message, langTag)

    suspend fun learnFromChatSuspend(
        context: Context,
        message: String,
        langTag: String,
        sessionId: String? = null
    ): String? {
        initialize(context)
        return PersonalMemory.evaluateAndLearnFromChat(context.applicationContext, message, langTag, sessionId)
    }

    fun saveExplicit(
        context: Context,
        category: MemoryCategory,
        subject: String,
        value: String
    ): Pair<LearnedMemoryItem, String> {
        val item = OieAiMemoryManager.addOrUpdateMemory(context.applicationContext, category, subject, value)
        return item to "MEM_DEL:${item.id}"
    }

    suspend fun saveRoomRecord(
        context: Context,
        category: RoomMemoryCategory,
        subject: String,
        content: String,
        certainty: MemoryCertainty = MemoryCertainty.CONFIRMED_FACT,
        sourceType: MemorySourceType = MemorySourceType.USER_EXPLICIT
    ): Pair<String, String> {
        val entity = MemoryRepository.upsertMemory(
            context = context.applicationContext,
            category = category,
            subject = subject,
            content = content,
            sourceType = sourceType,
            certainty = certainty,
            importanceScore = 85
        )
        return entity.id to "MEM_DEL:${entity.id}"
    }

    fun undoMemorySave(context: Context, undoPayload: String): String? {
        if (!undoPayload.startsWith("MEM_DEL:")) return null
        val id = undoPayload.removePrefix("MEM_DEL:")
        OieAiMemoryManager.deleteMemory(context.applicationContext, id)
        return "Removed learned memory item"
    }

    fun answerBirthdayQuery(context: Context, query: String, langTag: String): String? =
        OieAiMemoryManager.answerBirthdayQueryIfMatched(context.applicationContext, query, langTag)

    suspend fun answerRecallQuery(context: Context, query: String, langTag: String): String {
        initialize(context)
        return MemoryRetriever.answerRecallQuery(context.applicationContext, query, langTag)
    }

    fun buildPromptContext(context: Context, query: String, maxItems: Int = 8): String {
        initialize(context)
        return runBlocking {
            MemoryRetriever.buildGroundedPromptContext(context.applicationContext, query, maxItems)
        }
    }

    suspend fun buildPromptContextSuspend(context: Context, query: String, maxItems: Int = 8): String {
        initialize(context)
        return MemoryRetriever.buildGroundedPromptContext(context.applicationContext, query, maxItems)
    }
}
