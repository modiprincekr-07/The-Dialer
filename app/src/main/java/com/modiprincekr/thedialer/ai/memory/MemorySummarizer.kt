package com.modiprincekr.thedialer.ai.memory

import android.content.Context
import androidx.room.withTransaction
import com.modiprincekr.thedialer.ai.DeviceCapabilityDetector
import com.modiprincekr.thedialer.ai.inference.InferenceSession
import com.modiprincekr.thedialer.ai.inference.ModelSelector
import com.modiprincekr.thedialer.ai.security.PromptSanitizer
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Locale

/**
 * Compacts older unsummarized conversation turns (>= 12 in a session) into concise, searchable
 * `LONG_TERM_CONVERSATION` / `PROJECT_DECISION` records inside Room without stalling active replies.
 */
object MemorySummarizer {

    private const val COMPACT_THRESHOLD = 12
    private const val KEEP_RECENT_TURNS = 6
    private val compactMutex = Mutex()

    private val DECISION_CUES = Regex(
        """\b(?:decided|decision|use\s+room|fts5|fts4|architecture|requirement|always|never\s+guess|confirmed|plan|model\s+is|using\s+qwen)\b""",
        RegexOption.IGNORE_CASE
    )

    suspend fun compactOldTurnsIfNeeded(context: Context, sessionId: String) {
        val appCtx = context.applicationContext
        val prefs = MemoryRepository.getPreferences(appCtx)
        if (!prefs.memoryEnabled || !prefs.rememberConversationSummaries) return

        compactMutex.withLock {
            val db = MemoryRepository.ensureInitialized(appCtx)
            val convDao = db.conversationDao()
            val unsummarized = convDao.getUnsummarizedMessages(sessionId)
            if (unsummarized.size < COMPACT_THRESHOLD) return

            val toCompact = unsummarized.dropLast(KEEP_RECENT_TURNS)
            if (toCompact.isEmpty()) return

            // 1. Fast zero-RAM deterministic summary (<50ms)
            val keyPoints = ArrayList<String>()
            val decisionPoints = ArrayList<String>()

            for (msg in toCompact) {
                val clean = PromptSanitizer.sanitizeInline(msg.content, 130)
                if (clean.length < 8 || !PersonalMemory.isSafeToPersist(appCtx, clean)) continue
                if (msg.role == "user" && DECISION_CUES.containsMatchIn(clean)) {
                    decisionPoints.add(clean)
                } else if (msg.role == "user") {
                    keyPoints.add(clean)
                }
            }

            // 2. Optional bounded local LLM compaction ONLY if safe & idle (never blocks user chat)
            val deterministicSummary = buildDeterministicSummary(keyPoints, decisionPoints)
            val finalSummary = tryOptionalLlmCompaction(appCtx, toCompact, deterministicSummary)
                ?: deterministicSummary

            val ids = toCompact.map { it.id }
            db.withTransaction {
                convDao.markSummarized(ids)
                val session = convDao.getActiveSession()
                if (session != null && session.sessionId == sessionId) {
                    convDao.upsertSession(
                        session.copy(
                            summary = finalSummary.take(360),
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
            }

            if (finalSummary.isNotBlank()) {
                MemoryRepository.upsertMemory(
                    context = appCtx,
                    category = MemoryCategory.LONG_TERM_CONVERSATION,
                    subject = "Chat Summary (${toCompact.size} turns)",
                    content = finalSummary,
                    sourceType = MemorySourceType.CONVERSATION_SUMMARY,
                    certainty = MemoryCertainty.CONFIRMED_FACT,
                    importanceScore = 70,
                    sourceSessionId = sessionId,
                    isPinned = false
                )
            }

            decisionPoints.take(2).forEach { dec ->
                MemoryRepository.upsertMemory(
                    context = appCtx,
                    category = MemoryCategory.PROJECT_DECISION,
                    subject = "Session Decision",
                    content = dec,
                    sourceType = MemorySourceType.CONVERSATION_SUMMARY,
                    certainty = MemoryCertainty.UNCERTAIN_INFERENCE,
                    importanceScore = 62,
                    sourceSessionId = sessionId,
                    isPinned = false
                )
            }
        }
    }

    private fun buildDeterministicSummary(
        userTopics: List<String>,
        decisions: List<String>
    ): String = buildString {
        if (decisions.isNotEmpty()) {
            append("Decisions: ")
            append(decisions.take(3).joinToString("; "))
        }
        if (userTopics.isNotEmpty()) {
            if (isNotEmpty()) append(" | ")
            append("Discussed: ")
            append(userTopics.distinctBy { it.lowercase(Locale.ROOT) }.take(4).joinToString("; "))
        }
    }.trim().take(360)

    private suspend fun tryOptionalLlmCompaction(
        appCtx: Context,
        messages: List<ConversationMessageEntity>,
        fallback: String
    ): String? {
        if (fallback.isBlank()) return null
        if (!DeviceCapabilityDetector.canRunAiInference(appCtx)) return null
        val candidate = ModelSelector.selectConversationalModel(appCtx) ?: return null
        if (!ModelSelector.canRunNativeInference(appCtx, candidate)) return null

        val transcript = messages.takeLast(8).joinToString("\n") { m ->
            val role = if (m.role == "user") "U" else "A"
            "$role: ${PromptSanitizer.sanitizeInline(m.content, 85)}"
        }
        val res = InferenceSession.runWarmStep(
            context = appCtx,
            candidate = candidate,
            systemPrompt = "Summarize the key user requirements, decisions, and topics in 1-2 plain factual sentences. Do not invent anything.",
            toolsJson = null,
            userInput = transcript,
            maxTokens = 72,
            timeoutMs = 5_000L,
            rawStructuredOutput = false
        )
        InferenceSession.finishTurn(appCtx)
        return res.getOrNull()?.trim()?.takeIf { it.length in 16..340 }
    }
}
