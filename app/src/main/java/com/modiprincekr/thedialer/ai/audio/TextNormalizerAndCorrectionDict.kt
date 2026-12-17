package com.modiprincekr.thedialer.ai.audio

import android.content.Context
import com.modiprincekr.thedialer.ai.memory.AiDatabase
import com.modiprincekr.thedialer.ai.security.HiddenContactGuard
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import java.util.Locale
import java.util.UUID

/**
 * Normalizes raw ASR output, suppresses Whisper silence/subtitle hallucinations,
 * and applies Room-stored custom + starter Hinglish/Khortha correction rules.
 *
 * Notice: Starter rules are strictly heuristic/common-confusion starters labeled cleanly
 * (`isStarter = true`, `"Hinglish/Khortha starter"`), never claimed as authoritative Khortha NLP.
 */
object TextNormalizerAndCorrectionDict {

    private val HALLUCINATION_EXACT = setOf(
        "thank you.",
        "thank you",
        "thank you for watching.",
        "thank you for watching!",
        "thanks for watching.",
        "thanks for watching!",
        "subscribe to my channel",
        "please subscribe",
        "subtitles by the amara.org community",
        "amara.org",
        "you",
        "bye.",
        "..."
    )

    private val BRACKETED_NOISE_REGEX = Regex("""\[(?:music|applause|laughter|silence|blank_audio|noise|inaudible)\]|<(?:music|silence)>|\((?:music|laughter)\)""", RegexOption.IGNORE_CASE)
    private val REPEATED_SHORT_WORD_REGEX = Regex("""\b(\p{L}{1,8})(?:\s+\1){4,}\b""", RegexOption.IGNORE_CASE)

    private val STARTER_RULES: List<StarterSeed> = listOf(
        StarterSeed("khortha_hamar", "hum ar", "hamar", "khortha", "KHORTHA", "humar / hamar"),
        StarterSeed("khortha_tohar", "toh ar", "tohar", "khortha", "KHORTHA", "tohar (your)"),
        StarterSeed("khortha_kahe", "ka he", "kahe", "khortha", "KHORTHA", "why / kahe"),
        StarterSeed("khortha_ketna", "kitna", "ketna", "khortha", "KHORTHA", "how much (regional)"),
        StarterSeed("khortha_kekar", "kikar", "kekar", "khortha", "KHORTHA", "whose / kekar"),
        StarterSeed("khortha_aaj", "aaaj", "aaj", "khortha", "KHORTHA", "today"),
        StarterSeed("khortha_bhat", "baat", "bhat", "khortha", "KHORTHA", "bhat / rice context"),
        StarterSeed("khortha_jaib", "jaibai", "jaibo", "khortha", "KHORTHA", "will go"),
        StarterSeed("khortha_awaz", "awaj", "awaz", "hinglish", "HINGLISH", "voice"),
        StarterSeed("hinglish_upi", "up i", "UPI", "hinglish", "FINANCE", "Unified Payments Interface"),
        StarterSeed("hinglish_oie", "oye ai", "Oie Ai", "hinglish", "CUSTOM", "assistant wake phrase"),
        StarterSeed("hinglish_paise", "paisa bhejo", "paise bhejo", "hinglish", "FINANCE", "send money"),
        StarterSeed("hinglish_karke", "kar ke", "karke", "hinglish", "HINGLISH", "common split")
    )

    private data class StarterSeed(
        val id: String,
        val spoken: String,
        val corrected: String,
        val langCode: String,
        val category: String,
        val hint: String
    )

    data class NormalizationOutput(
        val cleanedText: String,
        val hallucinationFiltered: Boolean,
        val correctionsApplied: List<String>
    )

    fun normalizePhraseKey(text: String): String =
        text.trim()
            .lowercase(Locale.ROOT)
            .replace(Regex("""[.,!?;:'"`~]+"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()

    suspend fun ensureStarterEntriesSeeded(context: Context) {
        val dao = AiDatabase.getInstance(context.applicationContext).vocabularyDao()
        if (dao.countStarters() > 0) return
        val now = System.currentTimeMillis()
        val entities = STARTER_RULES.map { seed ->
            VocabularyCorrectionEntity(
                correctionId = seed.id,
                spokenPhrase = seed.spoken,
                normalizedSpoken = normalizePhraseKey(seed.spoken),
                correctedPhrase = seed.corrected,
                languageCode = seed.langCode,
                phoneticHint = seed.hint,
                category = seed.category,
                isStarter = true,
                isEnabled = false, // Opt-in safe starters until enabled or matching active language
                usageCount = 0,
                createdAt = now,
                updatedAt = now
            )
        }
        dao.insertAllIgnore(entities)
    }

    fun observeVocabulary(context: Context): Flow<List<VocabularyCorrectionEntity>> = flow {
        runCatching { ensureStarterEntriesSeeded(context.applicationContext) }
        emitAll(AiDatabase.getInstance(context.applicationContext).vocabularyDao().observeAll())
    }

    suspend fun saveCorrection(
        context: Context,
        spokenPhrase: String,
        correctedPhrase: String,
        languageCode: String,
        phoneticHint: String = "",
        category: String = "CUSTOM",
        existingId: String? = null
    ): Result<VocabularyCorrectionEntity> {
        val cleanSpoken = spokenPhrase.trim()
        val cleanCorrected = correctedPhrase.trim()
        if (cleanSpoken.isBlank() || cleanCorrected.isBlank()) {
            return Result.failure(IllegalArgumentException("Both spoken misrecognition and corrected phrase are required"))
        }
        val normKey = normalizePhraseKey(cleanSpoken)
        val dao = AiDatabase.getInstance(context.applicationContext).vocabularyDao()
        val now = System.currentTimeMillis()
        val existing = if (existingId == null) dao.findByNormalizedSpoken(normKey) else null
        val entity = VocabularyCorrectionEntity(
            correctionId = existingId ?: existing?.correctionId ?: "voc_${UUID.randomUUID().toString().take(8)}",
            spokenPhrase = cleanSpoken,
            normalizedSpoken = normKey,
            correctedPhrase = cleanCorrected,
            languageCode = languageCode.ifBlank { "all" },
            phoneticHint = phoneticHint.trim(),
            category = category.ifBlank { "CUSTOM" },
            isStarter = existing?.isStarter ?: false,
            isEnabled = true,
            usageCount = existing?.usageCount ?: 0,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        dao.upsert(entity)
        return Result.success(entity)
    }

    suspend fun setEnabled(context: Context, item: VocabularyCorrectionEntity, enabled: Boolean) {
        AiDatabase.getInstance(context.applicationContext).vocabularyDao().upsert(
            item.copy(isEnabled = enabled, updatedAt = System.currentTimeMillis())
        )
    }

    suspend fun deleteCorrection(context: Context, id: String) {
        AiDatabase.getInstance(context.applicationContext).vocabularyDao().deleteById(id)
    }

    suspend fun clearUserCorrections(context: Context): Int =
        AiDatabase.getInstance(context.applicationContext).vocabularyDao().deleteAllUserCustom()

    suspend fun normalizeAndCorrect(
        context: Context,
        rawText: String,
        language: TargetSpeechLanguage,
        noSpeechProb: Float = 0f,
        confidence: Float = 0.7f
    ): NormalizationOutput {
        val appCtx = context.applicationContext
        runCatching { ensureStarterEntriesSeeded(appCtx) }
        val dao = AiDatabase.getInstance(appCtx).vocabularyDao()
        val rules = runCatching { dao.getAllEnabled() }.getOrDefault(emptyList())
            .filterNot { HiddenContactGuard.isContactNameOrNumberHidden(appCtx, displayName = it.correctedPhrase) }

        val appliedIds = ArrayList<String>()
        val result = normalizeAndApplyRulesPure(
            rawText = rawText,
            language = language,
            rules = rules,
            noSpeechProb = noSpeechProb,
            confidence = confidence,
            onRuleMatched = { appliedIds.add(it.correctionId) }
        )
        val now = System.currentTimeMillis()
        for (id in appliedIds) {
            runCatching { dao.incrementUsage(id, now) }
        }
        return result
    }

    /**
     * Pure Kotlin normalizer + hallucination filter + correction rule engine
     * (invoked at runtime by [normalizeAndCorrect] and directly in JVM unit tests).
     */
    fun normalizeAndApplyRulesPure(
        rawText: String,
        language: TargetSpeechLanguage,
        rules: List<VocabularyCorrectionEntity>,
        noSpeechProb: Float = 0f,
        confidence: Float = 0.7f,
        onRuleMatched: ((VocabularyCorrectionEntity) -> Unit)? = null
    ): NormalizationOutput {
        val cleanedRaw = BRACKETED_NOISE_REGEX.replace(rawText, " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

        if (cleanedRaw.isBlank()) {
            return NormalizationOutput("", hallucinationFiltered = false, correctionsApplied = emptyList())
        }

        // Filter classic Whisper silence hallucinations & decoding loops.
        val lowered = cleanedRaw.lowercase(Locale.ROOT)
        val isKnownHallucination = lowered in HALLUCINATION_EXACT ||
            (noSpeechProb >= 0.78f && cleanedRaw.length <= 36) ||
            REPEATED_SHORT_WORD_REGEX.containsMatchIn(cleanedRaw)

        if (isKnownHallucination && (confidence < 0.58f || noSpeechProb >= 0.65f || lowered in HALLUCINATION_EXACT)) {
            return NormalizationOutput("", hallucinationFiltered = true, correctionsApplied = emptyList())
        }

        // Deduplicate looping tails like "hello hello hello" -> "hello".
        var working = REPEATED_SHORT_WORD_REGEX.replace(cleanedRaw) { mr -> mr.groupValues[1] }
            .replace(Regex("""\s+([,.!?])"""), "$1")
            .trim()

        val applied = ArrayList<String>()
        for (rule in rules.filter { it.isEnabled }.sortedByDescending { it.spokenPhrase.length }) {
            val matchesLanguage = rule.languageCode.equals("all", ignoreCase = true) ||
                rule.languageCode.equals(language.code, ignoreCase = true) ||
                (language == TargetSpeechLanguage.AUTO_HINGLISH && rule.languageCode in setOf("hinglish", "hi", "khortha"))
            if (!matchesLanguage) continue
            val targetPhrase = rule.spokenPhrase.trim()
            if (targetPhrase.isBlank()) continue

            val pattern = Regex(
                "(?<!\\p{L})${Regex.escape(targetPhrase)}(?!\\p{L})",
                RegexOption.IGNORE_CASE
            )
            if (pattern.containsMatchIn(working)) {
                working = pattern.replace(working, Regex.escapeReplacement(rule.correctedPhrase))
                applied.add("${rule.spokenPhrase} → ${rule.correctedPhrase}")
                onRuleMatched?.invoke(rule)
            }
        }

        return NormalizationOutput(
            cleanedText = working.replace(Regex("""\s+"""), " ").trim(),
            hallucinationFiltered = false,
            correctionsApplied = applied
        )
    }
}
