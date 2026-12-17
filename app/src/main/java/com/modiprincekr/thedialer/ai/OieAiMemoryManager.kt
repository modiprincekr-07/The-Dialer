package com.modiprincekr.thedialer.ai

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.modiprincekr.thedialer.ai.memory.MemoryCertainty
import com.modiprincekr.thedialer.ai.memory.MemoryRecordEntity
import com.modiprincekr.thedialer.ai.memory.MemoryRepository
import com.modiprincekr.thedialer.ai.memory.MemoryRetriever
import com.modiprincekr.thedialer.ai.memory.MemorySourceType
import com.modiprincekr.thedialer.ai.memory.PersonalMemory
import com.modiprincekr.thedialer.ai.security.HiddenContactGuard
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import com.modiprincekr.thedialer.ai.memory.MemoryCategory as RoomMemoryCategory

enum class MemoryCategory(val label: String) {
    BIRTHDAY("Birthday"),
    RELATIONSHIP("Relationship"),
    PREFERENCE("Preference"),
    FACT("Fact"),
    CORRECTION("Correction")
}

data class LearnedMemoryItem(
    val id: String,
    val category: MemoryCategory,
    val subject: String,
    val value: String,
    val timestamp: Long = System.currentTimeMillis()
)

private data class MonthDay(val monthZeroBased: Int, val day: Int) {
    fun formatDisplay(): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, day)
        }
        return SimpleDateFormat("dd MMM", Locale.ENGLISH).format(cal.time)
    }
}

/**
 * Persistent continuous-learning memory for Oie Ai (`filesDir/oie_ai_memory.json`)
 * plus Relationship Normalization and Birthday Countdown Lookup (Learned Memory + Contacts Events).
 */
object OieAiMemoryManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var initialized = false

    private val _memories = MutableStateFlow<List<LearnedMemoryItem>>(emptyList())
    val memories: StateFlow<List<LearnedMemoryItem>> = _memories.asStateFlow()

    private val RELATIONSHIP_ALIASES = mapOf(
        "mother" to "Maa",
        "mom" to "Maa",
        "mum" to "Maa",
        "mummy" to "Maa",
        "mommy" to "Maa",
        "mata" to "Maa",
        "maa" to "Maa",
        "ma" to "Maa",
        "amma" to "Maa",
        "aai" to "Maa",
        "father" to "Papa",
        "dad" to "Papa",
        "daddy" to "Papa",
        "papa" to "Papa",
        "baba" to "Papa",
        "abba" to "Papa",
        "brother" to "Bhai",
        "bro" to "Bhai",
        "bhaiya" to "Bhai",
        "bhai" to "Bhai",
        "sister" to "Didi",
        "sis" to "Didi",
        "didi" to "Didi",
        "behen" to "Didi"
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

    fun initialize(context: Context) {
        if (initialized) return
        val appCtx = context.applicationContext
        synchronized(this) {
            if (initialized) return
            initialized = true
            MemoryRepository.initializeAsync(appCtx)
            scope.launch {
                MemoryRepository.ensureInitialized(appCtx)
                MemoryRepository.memories.collect { roomList ->
                    _memories.value = roomList
                        .filter { it.category != RoomMemoryCategory.LONG_TERM_CONVERSATION }
                        .map { it.toLegacyItem() }
                }
            }
        }
    }

    private fun MemoryRecordEntity.toLegacyItem(): LearnedMemoryItem {
        val cat = when (category) {
            RoomMemoryCategory.BIRTHDAY -> MemoryCategory.BIRTHDAY
            RoomMemoryCategory.RELATIONSHIP -> MemoryCategory.RELATIONSHIP
            RoomMemoryCategory.PREFERENCE -> MemoryCategory.PREFERENCE
            RoomMemoryCategory.PERSONAL,
            RoomMemoryCategory.PROJECT_DECISION,
            RoomMemoryCategory.LONG_TERM_CONVERSATION,
            RoomMemoryCategory.OPERATIONAL -> {
                if (sourceType == MemorySourceType.USER_CORRECTED) MemoryCategory.CORRECTION
                else MemoryCategory.FACT
            }
        }
        return LearnedMemoryItem(
            id = id,
            category = cat,
            subject = subject,
            value = content,
            timestamp = updatedAt
        )
    }

    private fun MemoryCategory.toRoomCategory(): RoomMemoryCategory = when (this) {
        MemoryCategory.BIRTHDAY -> RoomMemoryCategory.BIRTHDAY
        MemoryCategory.RELATIONSHIP -> RoomMemoryCategory.RELATIONSHIP
        MemoryCategory.PREFERENCE -> RoomMemoryCategory.PREFERENCE
        MemoryCategory.FACT, MemoryCategory.CORRECTION -> RoomMemoryCategory.PERSONAL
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

        if (context != null) {
            initialize(context)
            val customRel = _memories.value.firstOrNull {
                it.category == MemoryCategory.RELATIONSHIP &&
                    it.subject.equals(cleaned, ignoreCase = true)
            }
            if (customRel != null && customRel.value.isNotBlank()) {
                return customRel.value
            }
        }
        return cleaned.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString()
        }
    }

    fun addOrUpdateMemory(
        context: Context,
        category: MemoryCategory,
        subject: String,
        value: String
    ): LearnedMemoryItem {
        val appCtx = context.applicationContext
        initialize(appCtx)
        val normSubject = if (category == MemoryCategory.BIRTHDAY) {
            normalizeRelationshipSubject(appCtx, subject)
        } else {
            subject.trim()
        }.ifBlank { "Note" }
        val cleanValue = value.trim()

        val item = LearnedMemoryItem(
            id = "mem_${UUID.randomUUID()}",
            category = category,
            subject = normSubject,
            value = cleanValue,
            timestamp = System.currentTimeMillis()
        )
        // Optimistic UI update + durable Room persistence
        val updated = (_memories.value.filterNot {
            it.category == category && it.subject.equals(normSubject, ignoreCase = true)
        } + item).sortedByDescending { it.timestamp }
        _memories.value = updated

        scope.launch {
            MemoryRepository.upsertMemory(
                context = appCtx,
                category = category.toRoomCategory(),
                subject = normSubject,
                content = cleanValue,
                sourceType = if (category == MemoryCategory.CORRECTION) MemorySourceType.USER_CORRECTED else MemorySourceType.USER_EXPLICIT,
                certainty = MemoryCertainty.CONFIRMED_FACT,
                importanceScore = 85
            )
        }
        return item
    }

    fun deleteMemory(context: Context, id: String) {
        val appCtx = context.applicationContext
        initialize(appCtx)
        _memories.value = _memories.value.filterNot { it.id == id }
        scope.launch {
            MemoryRepository.deleteMemory(appCtx, id)
        }
    }

    /**
     * Automatically learns facts, birthdays, relationships, preferences, and corrections
     * from natural chat messages without requiring special commands.
     */
    fun tryLearnFromMessage(
        context: Context,
        rawMessage: String,
        langTag: String
    ): String? {
        val appCtx = context.applicationContext
        initialize(appCtx)
        val result = kotlinx.coroutines.runBlocking(Dispatchers.IO) {
            PersonalMemory.evaluateAndLearnFromChat(appCtx, rawMessage, langTag)
        }
        return result
    }

    suspend fun tryLearnFromMessageSuspend(
        context: Context,
        rawMessage: String,
        langTag: String,
        sessionId: String? = null
    ): String? {
        initialize(context.applicationContext)
        return PersonalMemory.evaluateAndLearnFromChat(context.applicationContext, rawMessage, langTag, sessionId)
    }

    /**
     * Resolves birthday questions ("How much time is left for mother's birthday?", "Bhai birthday kab hai?",
     * "upcoming birthdays") from Learned Memory + Android Contacts Birthday Events.
     */
    fun answerBirthdayQueryIfMatched(
        context: Context,
        query: String,
        langTag: String
    ): String? {
        val q = query.lowercase(Locale.ROOT)
        if (!q.contains("birthday") && !q.contains("bday") &&
            !q.contains("janamdin") && !q.contains("जन्मदिन")
        ) {
            return null
        }

        val appCtx = context.applicationContext
        initialize(appCtx)

        val entries = mutableListOf<Triple<String, MonthDay, String>>() // label, monthDay, source

        // 1. Learned Memory birthdays
        _memories.value
            .filter { it.category == MemoryCategory.BIRTHDAY }
            .forEach { mem ->
                parseMonthDay(mem.value)?.let { md ->
                    entries.add(Triple(mem.subject, md, "Memory"))
                }
            }

        // 2. Android Contacts Birthday Events (strictly filtered by HiddenContactGuard)
        if (ContextCompat.checkSelfPermission(appCtx, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
            runCatching {
                val hiddenIds = HiddenContactGuard.hiddenContactIds(appCtx)
                val projection = arrayOf(
                    ContactsContract.Data.CONTACT_ID,
                    ContactsContract.Contacts.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Event.START_DATE
                )
                val selection =
                    "${ContactsContract.Data.MIMETYPE} = ? AND ${ContactsContract.CommonDataKinds.Event.TYPE} = ?"
                val selectionArgs = arrayOf(
                    ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE,
                    ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY.toString()
                )
                appCtx.contentResolver.query(
                    ContactsContract.Data.CONTENT_URI,
                    projection,
                    selection,
                    selectionArgs,
                    null
                )?.use { cursor ->
                    val cidIdx = cursor.getColumnIndex(ContactsContract.Data.CONTACT_ID)
                    val nameIdx = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
                    val dateIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Event.START_DATE)
                    while (cursor.moveToNext()) {
                        val contactId = if (cidIdx >= 0) cursor.getString(cidIdx)?.trim().orEmpty() else ""
                        val name = cursor.getString(nameIdx)?.trim().orEmpty()
                        val rawDate = cursor.getString(dateIdx)?.trim().orEmpty()
                        if (contactId.isNotEmpty() && contactId in hiddenIds) continue
                        if (name.isNotBlank() && HiddenContactGuard.isContactNameOrNumberHidden(appCtx, displayName = name)) continue
                        if (name.isNotBlank() && rawDate.isNotBlank()) {
                            parseMonthDay(rawDate)?.let { md ->
                                if (entries.none { it.first.equals(name, ignoreCase = true) }) {
                                    entries.add(Triple(name, md, "Contacts"))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Check if query asks generally for "upcoming birthdays"
        if (q.contains("upcoming") || q.contains("all birthday") || q.contains("aane wale")) {
            if (entries.isEmpty()) {
                return when (langTag) {
                    "hi" -> "अभी मेमोरी या कॉन्टैक्ट्स में कोई जन्मदिन सेव नहीं है। बस तारीख लिखकर बताएं (जैसे 'Maa's birthday is 22 July') और मैं याद रख लूँगा!"
                    "hinglish" -> "Abhi memory ya contacts mein koi birthday save nahi hai. Bas bata dein (e.g. 'Maa's birthday is 22 July') aur main yaad rakh loonga!"
                    else -> "I don't have any birthdays saved yet — just tell me a date (e.g. \"Maa's birthday is 22 July\") and I'll remember it!"
                }
            }
            val sorted = entries
                .map { (name, md, _) -> Triple(name, md, daysUntilNext(md)) }
                .sortedBy { it.third }
                .take(5)
            val lines = sorted.joinToString("\n") { (name, md, days) ->
                val whenStr = when (days) {
                    0 -> "Today!"
                    1 -> "Tomorrow!"
                    else -> "in $days days"
                }
                "• $name — ${md.formatDisplay()} ($whenStr)"
            }
            return when (langTag) {
                "hi" -> "आने वाले जन्मदिन:\n$lines"
                "hinglish" -> "Upcoming birthdays:\n$lines"
                else -> "Upcoming birthdays:\n$lines"
            }
        }

        // Extract target person from birthday query ("mother's birthday", "Maa ka birthday", "my birthday")
        val targetSubject = extractBirthdayQueryTarget(appCtx, query)

        val matched = if (targetSubject != null) {
            val targetLower = targetSubject.lowercase(Locale.ROOT)
            entries.firstOrNull { it.first.equals(targetSubject, ignoreCase = true) }
                ?: entries.firstOrNull {
                    it.first.lowercase(Locale.ROOT).contains(targetLower) ||
                        targetLower.contains(it.first.lowercase(Locale.ROOT))
                }
        } else {
            entries.minByOrNull { daysUntilNext(it.second) }
        }

        if (matched == null) {
            val whoLabel = targetSubject ?: "that"
            return when (langTag) {
                "hi" -> "मेरे पास अभी $whoLabel का जन्मदिन सेव नहीं है — बस तारीख बता दें (जैसे 'Maa's birthday is 22 July') और मैं याद रख लूँगा!"
                "hinglish" -> "Mere paas abhi $whoLabel ka birthday save nahi hai — bas date bata dein (jaise 'Maa's birthday is 22 July') aur main yaad rakh loonga!"
                else -> "I don't have $whoLabel's birthday saved yet — just tell me the date (e.g. \"Maa's birthday is 22 July\") and I'll remember it!"
            }
        }

        val (personName, md, _) = matched
        val daysLeft = daysUntilNext(md)
        val dateText = md.formatDisplay()
        return when (daysLeft) {
            0 -> when (langTag) {
                "hi" -> "आज $personName का जन्मदिन है ($dateText)!"
                "hinglish" -> "Aaj $personName ka birthday hai ($dateText)!"
                else -> "Today is $personName's birthday ($dateText)!"
            }
            1 -> when (langTag) {
                "hi" -> "$personName का जन्मदिन कल है ($dateText — 1 दिन बाकी)!"
                "hinglish" -> "$personName ka birthday kal hai ($dateText — Tomorrow)!"
                else -> "$personName's birthday is tomorrow ($dateText)!"
            }
            else -> when (langTag) {
                "hi" -> "$personName के जन्मदिन ($dateText) में अभी $daysLeft दिन बाकी हैं।"
                "hinglish" -> "$personName ke birthday ($dateText) mein $daysLeft days baaki hain."
                else -> "There are $daysLeft days left until $personName's birthday (on $dateText)."
            }
        }
    }

    /**
     * Returns up to [maxItems] relevant learned memories formatted concisely (<80 tokens)
     * for LLM prompt grounding.
     */
    fun buildPromptMemoryContext(context: Context, query: String, maxItems: Int = 8): String {
        val appCtx = context.applicationContext
        initialize(appCtx)
        return kotlinx.coroutines.runBlocking(Dispatchers.IO) {
            MemoryRetriever.buildGroundedPromptContext(appCtx, query, maxItems)
        }
    }

    suspend fun buildPromptMemoryContextSuspend(context: Context, query: String, maxItems: Int = 8): String {
        val appCtx = context.applicationContext
        initialize(appCtx)
        return MemoryRetriever.buildGroundedPromptContext(appCtx, query, maxItems)
    }

    private fun unusedLegacyHelperPlaceholder() {
        // Legacy JSON load/save superseded by Room AiDatabase + MemoryRepository migration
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
        val candidate = (m1 ?: m2).orEmpty()
            .replace(Regex("""^(?:my|meri|mere|for|of|the|a)\s+""", RegexOption.IGNORE_CASE), "")
            .trim()
        return candidate.ifBlank { "My" }
    }

    private fun extractBirthdayQueryTarget(context: Context, query: String): String? {
        val lower = query.lowercase(Locale.ROOT)
        // Check explicit relationship keywords first (mother, mom, dad, bro, maa, papa, bhai...)
        for ((alias, canonical) in RELATIONSHIP_ALIASES) {
            if (Regex("""\b${Regex.escape(alias)}\b""").containsMatchIn(lower)) {
                return canonical
            }
        }
        val m1 = Regex(
            """([A-Za-z\u0900-\u097F]+(?:\s+[A-Za-z\u0900-\u097F]+)?)\s*(?:'s|’s|ka|ki)?\s*(?:birthday|bday|janamdin|जन्मदिन)""",
            RegexOption.IGNORE_CASE
        ).find(query)?.groupValues?.getOrNull(1)?.trim()
        val m2 = Regex(
            """(?:birthday|bday|janamdin|जन्मदिन)\s+(?:of|for)\s+([A-Za-z\u0900-\u097F]+)""",
            RegexOption.IGNORE_CASE
        ).find(query)?.groupValues?.getOrNull(1)?.trim()

        val stopWords = setOf(
            "my", "the", "a", "an", "for", "of", "is", "are", "when", "how",
            "much", "time", "left", "until", "till", "to", "next", "upcoming", "whose"
        )
        val raw = (m1 ?: m2).orEmpty()
            .split(Regex("\\s+"))
            .filter { it.lowercase(Locale.ROOT) !in stopWords && it.length >= 2 }
            .joinToString(" ")
            .trim()
        if (raw.isBlank()) return null
        return normalizeRelationshipSubject(context, raw)
    }

    private fun parseMonthDay(rawText: String): MonthDay? {
        val text = rawText.trim()

        // --MM-DD or yyyy-MM-dd
        Regex("""(?:^|[^\d])(?:\d{4}|--)?-(\d{1,2})-(\d{1,2})(?:$|[^\d])""").find(text)?.let { m ->
            val month = m.groupValues[1].toIntOrNull()
            val day = m.groupValues[2].toIntOrNull()
            if (month != null && day != null && month in 1..12 && day in 1..31) {
                return MonthDay(month - 1, day)
            }
        }

        // 15 August / 15th Aug / 15 Aug
        Regex("""\b(\d{1,2})(?:st|nd|rd|th)?\s+([A-Za-z]+)\b""").findAll(text).forEach { m ->
            val day = m.groupValues[1].toIntOrNull()
            val monthIdx = MONTH_NAMES[m.groupValues[2].lowercase(Locale.ROOT)]
            if (day != null && monthIdx != null && day in 1..31) {
                return MonthDay(monthIdx, day)
            }
        }

        // August 15 / Aug 15th
        Regex("""\b([A-Za-z]+)\s+(\d{1,2})(?:st|nd|rd|th)?\b""").findAll(text).forEach { m ->
            val monthIdx = MONTH_NAMES[m.groupValues[1].lowercase(Locale.ROOT)]
            val day = m.groupValues[2].toIntOrNull()
            if (monthIdx != null && day != null && day in 1..31) {
                return MonthDay(monthIdx, day)
            }
        }

        // dd/MM or dd-MM (or dd/MM/yyyy)
        Regex("""\b(\d{1,2})[/\-](\d{1,2})(?:[/\-]\d{2,4})?\b""").find(text)?.let { m ->
            val a = m.groupValues[1].toIntOrNull() ?: return@let
            val b = m.groupValues[2].toIntOrNull() ?: return@let
            if (b in 1..12 && a in 1..31) return MonthDay(b - 1, a)
            if (a in 1..12 && b in 1..31) return MonthDay(a - 1, b)
        }

        return null
    }

    private fun daysUntilNext(md: MonthDay): Int {
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val next = Calendar.getInstance().apply {
            timeInMillis = today.timeInMillis
            set(Calendar.MONTH, md.monthZeroBased)
            val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
            set(Calendar.DAY_OF_MONTH, md.day.coerceAtMost(maxDay))
        }
        if (next.before(today)) {
            next.add(Calendar.YEAR, 1)
            val maxDay = next.getActualMaximum(Calendar.DAY_OF_MONTH)
            next.set(Calendar.DAY_OF_MONTH, md.day.coerceAtMost(maxDay))
        }
        val diffMs = next.timeInMillis - today.timeInMillis
        return TimeUnit.MILLISECONDS.toDays(diffMs).toInt().coerceAtLeast(0)
    }

    private fun legacyDiskRemoved(): List<LearnedMemoryItem> = emptyList()
}
