package com.modiprincekr.thedialer.ai.engines

import android.content.Context
import com.modiprincekr.thedialer.ai.LearnedMemoryItem
import com.modiprincekr.thedialer.ai.MemoryCategory
import com.modiprincekr.thedialer.ai.OieAiMemoryManager

/**
 * Deterministic Memory Engine wrapping [OieAiMemoryManager] with [HiddenContactGuard] enforcement
 * on birthday/contact queries (Room + FTS5 4-layer memory lands in Phase 3).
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

    fun saveExplicit(
        context: Context,
        category: MemoryCategory,
        subject: String,
        value: String
    ): Pair<LearnedMemoryItem, String> {
        val item = OieAiMemoryManager.addOrUpdateMemory(context.applicationContext, category, subject, value)
        return item to "MEM_DEL:${item.id}"
    }

    fun undoMemorySave(context: Context, undoPayload: String): String? {
        if (!undoPayload.startsWith("MEM_DEL:")) return null
        val id = undoPayload.removePrefix("MEM_DEL:")
        OieAiMemoryManager.deleteMemory(context.applicationContext, id)
        return "Removed learned memory item"
    }

    fun answerBirthdayQuery(context: Context, query: String, langTag: String): String? =
        OieAiMemoryManager.answerBirthdayQueryIfMatched(context.applicationContext, query, langTag)

    fun buildPromptContext(context: Context, query: String, maxItems: Int = 8): String =
        OieAiMemoryManager.buildPromptMemoryContext(context.applicationContext, query, maxItems)
}
