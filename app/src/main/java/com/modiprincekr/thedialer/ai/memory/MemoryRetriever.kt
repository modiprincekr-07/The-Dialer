package com.modiprincekr.thedialer.ai.memory

import android.content.Context
import com.modiprincekr.thedialer.ai.OfflineModelManager
import com.modiprincekr.thedialer.ai.security.PromptSanitizer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.exp

/**
 * Pluggable embedding interface (`memory_embeddings` table is schema-ready in Room).
 * Default implementation is a zero-RAM no-op so no secondary model crowds out Qwen2.5-1.5B on 8 GB RAM.
 */
interface SemanticEmbeddingProvider {
    suspend fun embed(text: String): FloatArray?
}

object NoOpSemanticEmbeddingProvider : SemanticEmbeddingProvider {
    override suspend fun embed(text: String): FloatArray? = null
}

data class RetrievedMemoryContext(
    val confirmedMemories: List<MemoryRecordEntity>,
    val unconfirmedInferences: List<MemoryRecordEntity>,
    val sessionSummaries: List<MemoryRecordEntity>,
    val matchedTurns: List<ConversationMessageEntity>,
    val usedFts5: Boolean
)

/**
 * Layer 4 Hybrid Memory Retriever:
 * 1. Exact SQL lookups (`normalizedKey`, relationship aliases, pinned prefs).
 * 2. FTS5 `bm25()` ranked search when supported by SQLite -> transparent fallback to Room `@Fts4 MATCH` + `LIKE`.
 * 3. Certainty separation: strictly isolates `CONFIRMED_FACT` from `UNCERTAIN_INFERENCE` / `ASSUMPTION`.
 */
object MemoryRetriever {

    @Volatile
    var embeddingProvider: SemanticEmbeddingProvider = NoOpSemanticEmbeddingProvider

    private val RECALL_STOPWORDS = setOf(
        "what", "did", "we", "you", "i", "decide", "last", "time", "about", "the", "a", "an", "my",
        "is", "are", "was", "were", "in", "on", "for", "of", "to", "me", "tell", "kya", "tha", "thi",
        "humne", "pichhli", "baar", "maine", "kaunsa", "use", "kar", "raha", "hoon", "hai", "batayi",
        "ke", "liye", "mein", "which", "using", "remember", "recall", "memory"
    )

    suspend fun retrieve(
        context: Context,
        rawQuery: String,
        limit: Int = 8
    ): RetrievedMemoryContext {
        val appCtx = context.applicationContext
        val db = MemoryRepository.ensureInitialized(appCtx)
        val memDao = db.memoryDao()
        val convDao = db.conversationDao()
        val writableDb = db.openHelper.writableDatabase

        val tokens = rawQuery.lowercase(Locale.ROOT)
            .split(Regex("[^a-z0-9\\u0900-\\u097F]+"))
            .filter { it.length >= 2 && it !in RECALL_STOPWORDS }
            .distinct()
            .take(8)

        // 1. Exact SQL key + alias matches + pinned high-value preferences
        val exactHits = LinkedHashMap<String, MemoryRecordEntity>()
        val allRecords = memDao.getAllMemories()
        allRecords.filter { it.isPinned }.take(4).forEach { exactHits[it.id] = it }

        for (tok in tokens) {
            val normTok = MemoryRepository.normalizeKey(tok)
            memDao.findByNormalizedKey(normTok).forEach { exactHits[it.id] = it }
            val relCanon = PersonalMemory.normalizeRelationshipSubject(appCtx, tok)
            if (!relCanon.equals(tok, ignoreCase = true)) {
                memDao.findByNormalizedKey(MemoryRepository.normalizeKey(relCanon))
                    .forEach { exactHits[it.id] = it }
            }
        }

        // 2. Full-Text Search (FTS5 bm25 first -> Room @Fts4 MATCH fallback -> LIKE token fallback)
        val searchQueryText = if (tokens.isNotEmpty()) tokens.joinToString(" ") else rawQuery
        val fts5Ids = Fts5SearchHelper.searchMemoryIdsBm25(writableDb, searchQueryText, limit = limit * 2)
        val usedFts5 = fts5Ids != null

        val ftsHits: List<MemoryRecordEntity> = if (fts5Ids != null && fts5Ids.isNotEmpty()) {
            val loaded = memDao.getByIds(fts5Ids).associateBy { it.id }
            fts5Ids.mapNotNull { loaded[it] }
        } else {
            val ftsExpr = Fts5SearchHelper.buildFtsMatchExpression(searchQueryText, useOr = true)
            val fts4 = if (ftsExpr != null) {
                runCatching { memDao.searchFts4(ftsExpr, limit = limit * 2) }.getOrDefault(emptyList())
            } else emptyList()

            if (fts4.isNotEmpty()) {
                fts4
            } else {
                // Token LIKE fallback for short/Hinglish/Khortha partial stems
                tokens.flatMap { tok ->
                    runCatching { memDao.searchLike(tok, limit = 8) }.getOrDefault(emptyList())
                }.distinctBy { it.id }
            }
        }

        // 3. Re-rank combined candidates by match quality + certainty + importance + recency
        val nowMs = System.currentTimeMillis()
        val ftsRankIndex = ftsHits.mapIndexed { idx, rec -> rec.id to idx }.toMap()
        val combined = (exactHits.values + ftsHits + allRecords.take(6))
            .distinctBy { it.id }
            .sortedByDescending { rec ->
                var score = rec.importanceScore.toDouble()
                if (rec.id in exactHits) score += 35.0
                if (rec.isPinned) score += 25.0
                ftsRankIndex[rec.id]?.let { rank -> score += (30.0 - rank * 2.5).coerceAtLeast(5.0) }
                when (rec.certainty) {
                    MemoryCertainty.CONFIRMED_FACT -> score += 24.0
                    MemoryCertainty.TEMPORARY_STATEMENT -> score += 6.0
                    MemoryCertainty.ASSUMPTION -> score -= 12.0
                    MemoryCertainty.UNCERTAIN_INFERENCE -> score -= 22.0
                }
                val ageDays = TimeUnit.MILLISECONDS.toDays((nowMs - rec.updatedAt).coerceAtLeast(0L)).toDouble()
                score += 18.0 * exp(-ageDays / 30.0)
                score
            }

        val sessionSummaries = combined
            .filter { it.category == MemoryCategory.LONG_TERM_CONVERSATION && it.certainty == MemoryCertainty.CONFIRMED_FACT }
            .take(3)
        val confirmedMemories = combined
            .filter {
                it.category != MemoryCategory.LONG_TERM_CONVERSATION &&
                    (it.certainty == MemoryCertainty.CONFIRMED_FACT || it.certainty == MemoryCertainty.TEMPORARY_STATEMENT)
            }
            .take(limit)
        val unconfirmedInferences = combined
            .filter { it.certainty == MemoryCertainty.UNCERTAIN_INFERENCE || it.certainty == MemoryCertainty.ASSUMPTION }
            .take(3)

        // Search past conversation turns (FTS5 -> FTS4 -> LIKE)
        val msgFts5Ids = Fts5SearchHelper.searchConversationMessageIdsBm25(writableDb, searchQueryText, limit = 6)
        val matchedTurns = if (!msgFts5Ids.isNullOrEmpty()) {
            val recent = convDao.getRecentMessages(ConversationMemory.getOrCreateActiveSessionId(appCtx), 120)
                .associateBy { it.id }
            msgFts5Ids.mapNotNull { recent[it] }
        } else {
            val expr = Fts5SearchHelper.buildFtsMatchExpression(searchQueryText, useOr = true)
            val fts4Msgs = if (expr != null) {
                runCatching { convDao.searchMessagesFts4(expr, limit = 6) }.getOrDefault(emptyList())
            } else emptyList()
            if (fts4Msgs.isNotEmpty()) {
                fts4Msgs
            } else if (tokens.isNotEmpty()) {
                tokens.take(2).flatMap { tok ->
                    runCatching { convDao.searchMessagesLike(tok, limit = 4) }.getOrDefault(emptyList())
                }.distinctBy { it.id }
            } else emptyList()
        }

        val accessedIds = (confirmedMemories + sessionSummaries).map { it.id }.distinct()
        if (accessedIds.isNotEmpty()) {
            runCatching { memDao.touchAccessed(accessedIds, nowMs) }
        }

        return RetrievedMemoryContext(
            confirmedMemories = confirmedMemories,
            unconfirmedInferences = unconfirmedInferences,
            sessionSummaries = sessionSummaries,
            matchedTurns = matchedTurns,
            usedFts5 = usedFts5
        )
    }

    /**
     * Builds compact grounded memory text for LLM prompts with explicit certainty boundaries.
     */
    suspend fun buildGroundedPromptContext(
        context: Context,
        query: String,
        maxItems: Int = 8
    ): String {
        val prefs = MemoryRepository.getPreferences(context)
        if (!prefs.memoryEnabled) return ""

        val res = retrieve(context, query, limit = maxItems)
        if (res.confirmedMemories.isEmpty() && res.sessionSummaries.isEmpty() && res.unconfirmedInferences.isEmpty()) {
            return ""
        }
        return buildString {
            if (res.confirmedMemories.isNotEmpty()) {
                append("Confirmed Facts: ")
                append(
                    res.confirmedMemories.joinToString("; ") {
                        "${PromptSanitizer.sanitizeInline(it.subject, 36)}: ${PromptSanitizer.sanitizeInline(it.content, 84)}"
                    }
                )
            }
            if (res.sessionSummaries.isNotEmpty() && prefs.rememberConversationSummaries) {
                if (isNotEmpty()) append(" | ")
                append("Prior Summary: ")
                append(
                    res.sessionSummaries.take(2).joinToString("; ") {
                        PromptSanitizer.sanitizeInline(it.content, 110)
                    }
                )
            }
            if (res.unconfirmedInferences.isNotEmpty()) {
                if (isNotEmpty()) append(" | ")
                append("Unconfirmed (do NOT state as fact): ")
                append(
                    res.unconfirmedInferences.take(2).joinToString("; ") {
                        "${PromptSanitizer.sanitizeInline(it.subject, 32)}: ${PromptSanitizer.sanitizeInline(it.content, 64)}"
                    }
                )
            }
        }
    }

    /**
     * Answers natural recall questions ("What did we decide last time...", "Which model am I using?").
     */
    suspend fun answerRecallQuery(
        context: Context,
        query: String,
        langTag: String
    ): String {
        val appCtx = context.applicationContext
        val qLower = query.lowercase(Locale.ROOT)
        val res = retrieve(appCtx, query, limit = 6)

        // Direct live model info if user asks which model is currently active
        val asksActiveModel = qLower.contains("which model") || qLower.contains("kaunsa model") ||
            qLower.contains("model use") || qLower.contains("active model")
        if (asksActiveModel) {
            OfflineModelManager.initialize(appCtx)
            val active = OfflineModelManager.resolvePreferredConversationalModel(appCtx)
            val activeStr = active?.let { "${it.first} (${it.second.name})" }
                ?: "Grounded deterministic engine (no local GGUF selected yet)"
            val savedModelMem = res.confirmedMemories.firstOrNull {
                it.normalizedKey.contains("model") || it.content.contains("qwen", ignoreCase = true) ||
                    it.content.contains("llama", ignoreCase = true) || it.content.contains("whisper", ignoreCase = true)
            }
            val savedNote = savedModelMem?.let { "\n• Saved preference: ${it.content}" }.orEmpty()
            return when (langTag) {
                "hi" -> "आप अभी इस मॉडल का उपयोग कर रहे हैं: $activeStr$savedNote"
                "hinglish" -> "Aap abhi ye model use kar rahe hain: $activeStr$savedNote"
                else -> "You are currently using: $activeStr$savedNote"
            }
        }

        val relevantRecords = (res.confirmedMemories + res.sessionSummaries)
            .filterNot { it.category == MemoryCategory.PREFERENCE && it.subject == "User Name" }
            .distinctBy { it.id }

        if (relevantRecords.isEmpty() && res.matchedTurns.isEmpty() && res.unconfirmedInferences.isEmpty()) {
            return when (langTag) {
                "hi" -> "मुझे इस बारे में कोई सेव की गई मेमोरी या पिछला निर्णय नहीं मिला। आप चाहें तो मुझे याद रखने के लिए बता सकते हैं।"
                "hinglish" -> "Mujhe is topic par koi saved memory ya pichhla decision nahi mila. Agar aap chahein toh bata dein, main save kar loonga."
                else -> "I couldn't find any stored memory or past decision about that yet. Tell me if you'd like me to remember it."
            }
        }

        val dateFmt = SimpleDateFormat("dd MMM", Locale.getDefault())
        return buildString {
            if (relevantRecords.isNotEmpty()) {
                val header = when (langTag) {
                    "hi" -> "यहाँ आपकी सेव की गई मेमोरी और पिछले निर्णय हैं:"
                    "hinglish" -> "Ye aapki saved memory aur pichhle decisions mile hain:"
                    else -> "Here is what I found in your saved memory:"
                }
                appendLine(header)
                relevantRecords.take(4).forEach { r ->
                    appendLine("• [${r.category.label}] ${r.subject}: ${r.content} (${dateFmt.format(Date(r.updatedAt))})")
                }
            } else if (res.matchedTurns.isNotEmpty()) {
                val header = when (langTag) {
                    "hi" -> "पिछली बातचीत से संबंधित नोट्स:"
                    "hinglish" -> "Pichhli chat se related messages mile:"
                    else -> "From your earlier conversation:"
                }
                appendLine(header)
                res.matchedTurns.take(3).forEach { m ->
                    val role = if (m.role == "user") "You" else "Oie Ai"
                    appendLine("• $role: ${PromptSanitizer.sanitizeInline(m.content, 110)}")
                }
            }
            if (res.unconfirmedInferences.isNotEmpty()) {
                appendLine("\nUnconfirmed note (please verify in Memory Controls):")
                res.unconfirmedInferences.take(2).forEach { u ->
                    appendLine("• ${u.subject}: ${u.content}")
                }
            }
        }.trim()
    }
}
