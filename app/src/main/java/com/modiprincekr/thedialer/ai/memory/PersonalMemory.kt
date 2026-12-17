package com.modiprincekr.thedialer.ai.memory

import android.content.Context
import com.modiprincekr.thedialer.ai.security.HiddenContactGuard
import com.modiprincekr.thedialer.ai.security.PromptSanitizer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Layer 2/3 Personal Memory Manager:
 * - Enforces candidate gating, certainty labeling (`CONFIRMED_FACT` vs `TEMPORARY_STATEMENT` vs
 *   `UNCERTAIN_INFERENCE`), and importance scoring (`0..100`).
 * - Hard-blocks OTPs, PINs, passwords, CVV/card numbers, raw bank SMS dumps, and hidden contacts.
 */
object PersonalMemory {

    private val SENSITIVE_PATTERN_REGEX = Regex(
        """\b(?:otp|one\s*time\s*password|verification\s*code|pin\s*(?:is|:|=)|atm\s*pin|upi\s*pin|password|passcode|cvv|cvc|secret\s*key|debited\s+(?:with|by|for)|credited\s+(?:with|to\s+your)|avl\.?\s*bal|available\s+balance)\b""",
        RegexOption.IGNORE_CASE
    )
    private val CARD_OR_OTP_DIGITS_REGEX = Regex("""\b\d{4}[\s-]?\d{4}[\s-]?\d{4}[\s-]?\d{4}\b""")
    private val TENTATIVE_HEDGE_REGEX = Regex(
        """\b(?:maybe|perhaps|might|probably|could\s+be|not\s+sure|shayad|ho\s+sakta|kal\s+dekhte)\b""",
        RegexOption.IGNORE_CASE
    )

    private val RELATIONSHIP_ALIASES = mapOf(
        "mother" to "Maa", "mom" to "Maa", "mum" to "Maa", "mummy" to "Maa", "mommy" to "Maa",
        "mata" to "Maa", "maa" to "Maa", "ma" to "Maa", "amma" to "Maa", "aai" to "Maa",
        "father" to "Papa", "dad" to "Papa", "daddy" to "Papa", "papa" to "Papa", "baba" to "Papa", "abba" to "Papa",
        "brother" to "Bhai", "bro" to "Bhai", "bhaiya" to "Bhai", "bhai" to "Bhai",
        "sister" to "Didi", "sis" to "Didi", "didi" to "Didi", "behen" to "Didi"
    )

    private val MONTH_NAMES = mapOf(
        "jan" to 0, "january" to 0,
        "feb" to 1, "february" to 1,
        "mar" to 2, "march" to 2,
        "apr" to 3, "april" to 3,
        "may" to 4,
        "jun" to 5, "june" to 5,
        "jul" to 6, "july" to 6,
        "aug" to 7, "august" to 7,
        "sep" to 8, "sept" to 8, "september" to 8,
        "oct" to 9, "october" to 9,
        "nov" to 10, "november" to 10,
        "dec" to 11, "december" to 11
    )

    fun isSafeToPersist(context: Context, text: String): Boolean {
        if (text.isBlank()) return false
        if (SENSITIVE_PATTERN_REGEX.containsMatchIn(text)) return false
        if (CARD_OR_OTP_DIGITS_REGEX.containsMatchIn(text)) return false
        if (HiddenContactGuard.isContactNameOrNumberHidden(context, displayName = text, phoneNumber = text)) {
            return false
        }
        return true
    }

    fun normalizeRelationshipSubject(context: Context?, rawSubject: String): String {
        val cleaned = rawSubject
            .trim()
            .removePrefix("my ")
            .removePrefix("meri ")
            .removePrefix("mere ")
            .removeSuffix("'s")
            .removeSuffix("’s")
            .trim()
        val lower = cleaned.lowercase(Locale.ROOT)
        RELATIONSHIP_ALIASES[lower]?.let { return it }

        val customRel = MemoryRepository.memories.value.firstOrNull {
            it.category == MemoryCategory.RELATIONSHIP &&
                it.subject.equals(cleaned, ignoreCase = true)
        }
        if (customRel != null && customRel.content.isNotBlank()) {
            return customRel.content
        }
        return cleaned.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString()
        }
    }

    /**
     * Evaluates a natural user chat turn for disciplined long-term memory extraction.
     * Never persists questions, casual chit-chat, tentative hedges, OTPs/PINs, or hidden contacts.
     */
    suspend fun evaluateAndLearnFromChat(
        context: Context,
        rawMessage: String,
        langTag: String,
        sessionId: String? = null
    ): String? {
        val appCtx = context.applicationContext
        val prefs = MemoryRepository.getPreferences(appCtx)
        if (!prefs.memoryEnabled) return null

        val msg = PromptSanitizer.sanitizeInline(rawMessage, maxChars = 320)
        if (msg.isBlank() || !isSafeToPersist(appCtx, msg)) return null
        val lower = msg.lowercase(Locale.ROOT)

        // Never treat questions or hedged guesses as permanent memory
        val looksLikeQuestion = msg.endsWith("?") ||
            lower.startsWith("when ") || lower.startsWith("how ") ||
            lower.startsWith("what ") || lower.startsWith("who ") || lower.startsWith("which ") ||
            lower.contains("kab hai") || lower.contains("kbb ") || lower.contains("time is left") ||
            lower.contains("how many days") || lower.contains("कब है")
        if (looksLikeQuestion) return null

        // Tentative statement check -> skip permanent learning
        if (TENTATIVE_HEDGE_REGEX.containsMatchIn(lower) && !lower.startsWith("remember")) {
            return null
        }

        // 1. Birthdays
        if (prefs.rememberPersonalFacts &&
            (lower.contains("birthday") || lower.contains("bday") || lower.contains("janamdin") || lower.contains("जन्मदिन"))
        ) {
            val md = parseMonthDayDisplay(msg)
            if (md != null) {
                val subj = extractBirthdaySubject(msg)
                val normSubj = normalizeRelationshipSubject(appCtx, subj)
                if (!HiddenContactGuard.isContactNameOrNumberHidden(appCtx, displayName = normSubj)) {
                    MemoryRepository.upsertMemory(
                        context = appCtx,
                        category = MemoryCategory.BIRTHDAY,
                        subject = normSubj,
                        content = md,
                        sourceType = MemorySourceType.USER_EXPLICIT,
                        certainty = MemoryCertainty.CONFIRMED_FACT,
                        importanceScore = 90,
                        sourceSessionId = sessionId,
                        isPinned = true
                    )
                    return when (langTag) {
                        "hi" -> "समझ गया! मैंने अपनी मेमोरी में सेव कर लिया है: $normSubj का जन्मदिन $md को है।"
                        "hinglish" -> "Got it! Maine memory mein save kar liya hai: $normSubj ka birthday $md ko hai."
                        else -> "Got it! I've saved that in my memory: $normSubj's birthday is on $md."
                    }
                }
            }
        }

        // 2. Preferences ("Call me ...", "My name is ...", "Always reply in ...")
        if (prefs.rememberPreferences) {
            val callMe = Regex(
                """^(?:please\s+)?(?:call\s+me|my\s+name\s+is|mera\s+naam)\s+([A-Za-z0-9\u0900-\u097F ._-]{2,32})""",
                RegexOption.IGNORE_CASE
            ).find(msg)
            if (callMe != null) {
                val userName = callMe.groupValues[1].replace(Regex("""\s+hai$""", RegexOption.IGNORE_CASE), "").trim()
                if (userName.isNotBlank()) {
                    MemoryRepository.upsertMemory(
                        context = appCtx,
                        category = MemoryCategory.PREFERENCE,
                        subject = "User Name",
                        content = userName,
                        sourceType = MemorySourceType.USER_EXPLICIT,
                        certainty = MemoryCertainty.CONFIRMED_FACT,
                        importanceScore = 95,
                        sourceSessionId = sessionId,
                        isPinned = true
                    )
                    return when (langTag) {
                        "hi" -> "समझ गया! मैंने याद रख लिया है कि आपका नाम $userName है।"
                        "hinglish" -> "Got it! Ab main aapko $userName bulaunga — memory mein save kar liya."
                        else -> "Got it! I've saved that in my memory and will call you $userName."
                    }
                }
            }

            if (lower.contains("reply in short") || lower.contains("short sentences") ||
                lower.contains("be concise") || lower.contains("always reply in ") ||
                lower.contains("speak in ")
            ) {
                MemoryRepository.upsertMemory(
                    context = appCtx,
                    category = MemoryCategory.PREFERENCE,
                    subject = "Reply Style",
                    content = msg,
                    sourceType = MemorySourceType.USER_EXPLICIT,
                    certainty = MemoryCertainty.CONFIRMED_FACT,
                    importanceScore = 90,
                    sourceSessionId = sessionId,
                    isPinned = true
                )
                return when (langTag) {
                    "hi" -> "समझ गया! मैंने आपकी बातचीत की पसंद को मेमोरी में सेव कर लिया है।"
                    "hinglish" -> "Got it! Maine aapki reply preference memory mein save kar li hai."
                    else -> "Got it! I've saved your reply preference in my memory."
                }
            }
        }

        // 3. Corrections / relationship aliases ("Remember X means Y")
        if (prefs.rememberPersonalFacts) {
            val meansMatch = Regex(
                """^(?:remember\s+|actually\s+|note\s+that\s+)?(.+?)\s+(?:means|refers\s+to|matlab)\s+(.+)$""",
                RegexOption.IGNORE_CASE
            ).find(msg)
            if (meansMatch != null) {
                val key = meansMatch.groupValues[1].trim()
                val value = meansMatch.groupValues[2].trim()
                if (key.length in 2..40 && value.isNotBlank() && isSafeToPersist(appCtx, "$key $value")) {
                    val isRel = RELATIONSHIP_ALIASES.containsKey(key.lowercase(Locale.ROOT)) ||
                        lower.contains("mother") || lower.contains("father") ||
                        lower.contains("brother") || lower.contains("sister")
                    val cat = if (isRel) MemoryCategory.RELATIONSHIP else MemoryCategory.PERSONAL
                    MemoryRepository.upsertMemory(
                        context = appCtx,
                        category = cat,
                        subject = key,
                        content = value,
                        sourceType = MemorySourceType.USER_CORRECTED,
                        certainty = MemoryCertainty.CONFIRMED_FACT,
                        importanceScore = 85,
                        sourceSessionId = sessionId,
                        isPinned = false
                    )
                    return when (langTag) {
                        "hi" -> "समझ गया! मैंने मेमोरी में सेव कर लिया है: \"$key\" का अर्थ \"$value\" है।"
                        "hinglish" -> "Got it! Maine memory mein save kar liya: \"$key\" matlab \"$value\"."
                        else -> "Got it! I've saved that in my memory: \"$key\" means \"$value\"."
                    }
                }
            }

            // 4. Explicit "Remember ..." facts & Project Decisions ("We decided ...", "My model is ...")
            val decisionMatch = Regex(
                """^(?:we\s+decided\s+(?:to\s+)?|architecture\s+decision\s*:\s*|for\s+contacts\s+(?:always\s+)?|my\s+active\s+model\s+is\s+|i\s+am\s+using\s+model\s+)(.+)$""",
                RegexOption.IGNORE_CASE
            ).find(msg)
            if (decisionMatch != null) {
                val subject = when {
                    lower.contains("model") -> "Model Choice"
                    lower.contains("contact") -> "Contacts Requirement"
                    else -> "Project Decision"
                }
                MemoryRepository.upsertMemory(
                    context = appCtx,
                    category = MemoryCategory.PROJECT_DECISION,
                    subject = subject,
                    content = msg,
                    sourceType = MemorySourceType.USER_EXPLICIT,
                    certainty = MemoryCertainty.CONFIRMED_FACT,
                    importanceScore = 82,
                    sourceSessionId = sessionId
                )
                return when (langTag) {
                    "hi" -> "समझ गया! मैंने यह निर्णय मेमोरी में सेव कर लिया है।"
                    "hinglish" -> "Got it! Maine ye decision memory mein save kar liya hai."
                    else -> "Got it! I've saved that decision in my memory."
                }
            }

            val rememberMatch = Regex(
                """^(?:please\s+)?(?:remember\s+(?:that\s+)?|don't\s+forget\s+(?:that\s+)?|yaad\s+rakhna\s+(?:ki\s+)?)(.+)$""",
                RegexOption.IGNORE_CASE
            ).find(msg)
            if (rememberMatch != null) {
                val factBody = rememberMatch.groupValues[1].trim()
                if (factBody.length >= 4 && isSafeToPersist(appCtx, factBody)) {
                    val parts = factBody.split(Regex("""\s+(?:is|are|hai|=)\s+""", RegexOption.IGNORE_CASE), limit = 2)
                    val subject = if (parts.size == 2) parts[0].trim().take(48) else "Personal Fact"
                    val content = if (parts.size == 2) parts[1].trim() else factBody
                    val isDecision = lower.contains("architecture") || lower.contains("room") ||
                        lower.contains("fts") || lower.contains("model") || lower.contains("requirement")
                    MemoryRepository.upsertMemory(
                        context = appCtx,
                        category = if (isDecision) MemoryCategory.PROJECT_DECISION else MemoryCategory.PERSONAL,
                        subject = subject,
                        content = content,
                        sourceType = MemorySourceType.USER_EXPLICIT,
                        certainty = MemoryCertainty.CONFIRMED_FACT,
                        importanceScore = 82,
                        sourceSessionId = sessionId
                    )
                    return when (langTag) {
                        "hi" -> "समझ गया! मैंने इसे अपनी मेमोरी में सेव कर लिया है।"
                        "hinglish" -> "Got it! Maine ye fact memory mein save kar liya hai."
                        else -> "Got it! I've saved that in my memory."
                    }
                }
            }
        }

        return null
    }

    private fun extractBirthdaySubject(msg: String): String {
        val m1 = Regex(
            """(?:for|of)?\s*([A-Za-z\u0900-\u097F]+(?:\s+[A-Za-z\u0900-\u097F]+)?)\s*(?:'s|’s|ka|ki)?\s*(?:birthday|bday|janamdin|जन्मदिन)""",
            RegexOption.IGNORE_CASE
        ).find(msg)?.groupValues?.getOrNull(1)?.trim()
        val m2 = Regex(
            """(?:birthday|bday|janamdin|जन्मदिन)\s+(?:of|for)\s+([A-Za-z\u0900-\u097F ._-]+?)(?:\s+is|\s+on|\s+\d|$)""",
            RegexOption.IGNORE_CASE
        ).find(msg)?.groupValues?.getOrNull(1)?.trim()
        return (m1 ?: m2).orEmpty()
            .replace(Regex("""^(?:my|meri|mere|for|of|the|a)\s+""", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { "My" }
    }

    private fun parseMonthDayDisplay(rawText: String): String? {
        val text = rawText.trim()
        var found: Pair<Int, Int>? = null
        Regex("""\b(\d{1,2})(?:st|nd|rd|th)?\s+([A-Za-z]+)\b""").findAll(text).forEach { m ->
            val day = m.groupValues[1].toIntOrNull()
            val monthIdx = MONTH_NAMES[m.groupValues[2].lowercase(Locale.ROOT)]
            if (day != null && monthIdx != null && day in 1..31) found = monthIdx to day
        }
        if (found == null) {
            Regex("""\b([A-Za-z]+)\s+(\d{1,2})(?:st|nd|rd|th)?\b""").findAll(text).forEach { m ->
                val monthIdx = MONTH_NAMES[m.groupValues[1].lowercase(Locale.ROOT)]
                val day = m.groupValues[2].toIntOrNull()
                if (monthIdx != null && day != null && day in 1..31) found = monthIdx to day
            }
        }
        val (mZero, d) = found ?: return null
        val cal = Calendar.getInstance().apply {
            set(Calendar.MONTH, mZero)
            set(Calendar.DAY_OF_MONTH, d)
        }
        return SimpleDateFormat("dd MMM", Locale.ENGLISH).format(cal.time)
    }
}
