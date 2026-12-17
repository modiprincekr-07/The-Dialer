package com.modiprincekr.thedialer.ai.scheduling

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

data class TimeClarificationOption(
    val label: String,
    val triggerAtMillis: Long,
    val localHour: Int,
    val localMinute: Int
)

data class ParsedScheduleDraft(
    val taskType: ScheduledTaskType,
    val title: String,
    val description: String,
    val triggerAtMillis: Long?,
    val timeZoneId: String,
    val recurrence: TaskRecurrence,
    val recurrenceDaysCsv: String,
    val recurrenceIntervalDays: Int,
    val localHour: Int,
    val localMinute: Int,
    val targetHint: String?,
    val smsMessageBody: String?,
    val originalRequest: String
)

sealed interface ParsedScheduleResult {
    data class Success(val draft: ParsedScheduleDraft) : ParsedScheduleResult
    data class NeedsClarification(
        val question: String,
        val options: List<TimeClarificationOption>,
        val partialDraft: ParsedScheduleDraft
    ) : ParsedScheduleResult
    data class MissingTaskTitle(
        val question: String,
        val partialDraft: ParsedScheduleDraft
    ) : ParsedScheduleResult
}

/**
 * Deterministic natural-language date/time & recurrence parser for English, Hindi, and Hinglish.
 * Never silently guesses ambiguous times ("kal 7 baje" -> asks AM vs PM; date without time -> asks time).
 */
object NaturalLanguageTimeParser {

    private val WEEKDAY_MAP = mapOf(
        "monday" to DayOfWeek.MONDAY, "mon" to DayOfWeek.MONDAY, "somwar" to DayOfWeek.MONDAY, "somvaar" to DayOfWeek.MONDAY,
        "tuesday" to DayOfWeek.TUESDAY, "tue" to DayOfWeek.TUESDAY, "tues" to DayOfWeek.TUESDAY, "mangalwar" to DayOfWeek.TUESDAY, "mangalvaar" to DayOfWeek.TUESDAY,
        "wednesday" to DayOfWeek.WEDNESDAY, "wed" to DayOfWeek.WEDNESDAY, "budhwar" to DayOfWeek.WEDNESDAY, "budhvaar" to DayOfWeek.WEDNESDAY,
        "thursday" to DayOfWeek.THURSDAY, "thu" to DayOfWeek.THURSDAY, "thurs" to DayOfWeek.THURSDAY, "guruwar" to DayOfWeek.THURSDAY, "brihaspatiwar" to DayOfWeek.THURSDAY,
        "friday" to DayOfWeek.FRIDAY, "fri" to DayOfWeek.FRIDAY, "shukrawar" to DayOfWeek.FRIDAY, "shukravaar" to DayOfWeek.FRIDAY,
        "saturday" to DayOfWeek.SATURDAY, "sat" to DayOfWeek.SATURDAY, "shaniwar" to DayOfWeek.SATURDAY, "shanivaar" to DayOfWeek.SATURDAY,
        "sunday" to DayOfWeek.SUNDAY, "sun" to DayOfWeek.SUNDAY, "raviwar" to DayOfWeek.SUNDAY, "ravivaar" to DayOfWeek.SUNDAY, "itwar" to DayOfWeek.SUNDAY
    )

    private val MONTH_MAP = mapOf(
        "jan" to 1, "january" to 1, "feb" to 2, "february" to 2, "mar" to 3, "march" to 3,
        "apr" to 4, "april" to 4, "may" to 5, "jun" to 6, "june" to 6, "jul" to 7, "july" to 7,
        "aug" to 8, "august" to 8, "sep" to 9, "sept" to 9, "september" to 9,
        "oct" to 10, "october" to 10, "nov" to 11, "november" to 11, "dec" to 12, "december" to 12
    )

    private data class ParsedClock(
        val hour24: Int,
        val minute: Int,
        val isAmbiguousAmPm: Boolean,
        val ambiguousHour12: Int = 0
    )

    fun parse(
        rawQuery: String,
        langTag: String,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ParsedScheduleResult {
        val nowZdt = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        val q = rawQuery.trim()
        val lower = q.lowercase(Locale.ROOT)

        // 1. Detect relative offset ("in 20 minutes", "3 din baad", "in 2 hours")
        val relativeDurationMs = parseRelativeOffsetMillis(lower)
        if (relativeDurationMs != null) {
            val targetZdt = nowZdt.plusNanos(relativeDurationMs * 1_000_000L)
            val (taskType, targetHint, smsBody) = classifyTaskTypeAndTarget(q, lower)
            val cleanTitle = extractCleanTitle(q, taskType, targetHint)
            if (cleanTitle.isBlank()) {
                return ParsedScheduleResult.MissingTaskTitle(
                    question = missingTitlePrompt(langTag),
                    partialDraft = emptyDraft(q, zoneId, taskType, targetHint, smsBody)
                )
            }
            return ParsedScheduleResult.Success(
                ParsedScheduleDraft(
                    taskType = taskType,
                    title = cleanTitle,
                    description = q,
                    triggerAtMillis = targetZdt.toInstant().toEpochMilli(),
                    timeZoneId = zoneId.id,
                    recurrence = TaskRecurrence.NONE,
                    recurrenceDaysCsv = "",
                    recurrenceIntervalDays = 0,
                    localHour = targetZdt.hour,
                    localMinute = targetZdt.minute,
                    targetHint = targetHint,
                    smsMessageBody = smsBody,
                    originalRequest = q
                )
            )
        }

        // 2. Recurrence parsing
        val (recurrence, recurrenceDaysCsv, intervalDays) = parseRecurrence(lower)

        // 3. Date resolution
        val explicitDate = parseExplicitDate(lower, nowZdt, recurrenceDaysCsv)
        val hasExplicitDateCue = explicitDate != null || recurrence != TaskRecurrence.NONE

        // 4. Clock resolution
        val parsedClock = parseClockTime(lower)

        val (taskType, targetHint, smsBody) = classifyTaskTypeAndTarget(q, lower)
        val cleanTitle = extractCleanTitle(q, taskType, targetHint)
        if (cleanTitle.isBlank()) {
            return ParsedScheduleResult.MissingTaskTitle(
                question = missingTitlePrompt(langTag),
                partialDraft = emptyDraft(q, zoneId, taskType, targetHint, smsBody)
            )
        }

        val resolvedDate = explicitDate ?: nowZdt.toLocalDate()

        // Ambiguity Case A: Bare hour without AM/PM or Hindi period (e.g., "kal 7 baje")
        if (parsedClock != null && parsedClock.isAmbiguousAmPm) {
            val h12 = parsedClock.ambiguousHour12
            val min = parsedClock.minute
            val amHour = if (h12 == 12) 0 else h12
            val pmHour = if (h12 == 12) 12 else h12 + 12

            val amZdt = resolveCandidateDateTime(resolvedDate, amHour, min, zoneId, nowZdt, dateWasExplicit = explicitDate != null)
            val pmZdt = resolveCandidateDateTime(resolvedDate, pmHour, min, zoneId, nowZdt, dateWasExplicit = explicitDate != null)
            val fmt = DateTimeFormatter.ofPattern("EEE, d MMM • h:mm a", Locale.ENGLISH)

            val options = listOfNotNull(
                amZdt?.let {
                    TimeClarificationOption(
                        label = "${formatClock(amHour, min)} (${it.format(fmt)})",
                        triggerAtMillis = it.toInstant().toEpochMilli(),
                        localHour = amHour,
                        localMinute = min
                    )
                },
                pmZdt?.let {
                    TimeClarificationOption(
                        label = "${formatClock(pmHour, min)} (${it.format(fmt)})",
                        triggerAtMillis = it.toInstant().toEpochMilli(),
                        localHour = pmHour,
                        localMinute = min
                    )
                }
            )
            val question = when (langTag) {
                "hi" -> "क्या आपका मतलब ${formatClock(amHour, min)} (सुबह) है या ${formatClock(pmHour, min)} (शाम)?"
                "hinglish" -> "Aapka matlab ${formatClock(amHour, min)} (subah) hai ya ${formatClock(pmHour, min)} (shaam)?"
                else -> "Did you mean ${formatClock(amHour, min)} or ${formatClock(pmHour, min)}?"
            }
            return ParsedScheduleResult.NeedsClarification(
                question = question,
                options = options,
                partialDraft = ParsedScheduleDraft(
                    taskType = taskType,
                    title = cleanTitle,
                    description = q,
                    triggerAtMillis = null,
                    timeZoneId = zoneId.id,
                    recurrence = recurrence,
                    recurrenceDaysCsv = recurrenceDaysCsv,
                    recurrenceIntervalDays = intervalDays,
                    localHour = amHour,
                    localMinute = min,
                    targetHint = targetHint,
                    smsMessageBody = smsBody,
                    originalRequest = q
                )
            )
        }

        // Ambiguity Case B: Date or recurrence given WITHOUT any time (e.g. "parso yaad dilana", "Har Sunday ...")
        if (parsedClock == null) {
            val baseDate = resolvedDate
            val defaultSlots = listOf(8 to 0, 12 to 0, 18 to 0, 21 to 0)
            val options = defaultSlots.map { (h, m) ->
                var zdt = ZonedDateTime.of(baseDate, LocalTime.of(h, m), zoneId)
                if (!zdt.isAfter(nowZdt)) {
                    zdt = zdt.plusDays(1)
                }
                TimeClarificationOption(
                    label = formatClock(h, m),
                    triggerAtMillis = zdt.toInstant().toEpochMilli(),
                    localHour = h,
                    localMinute = m
                )
            }
            val dateLabel = if (hasExplicitDateCue) {
                baseDate.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH))
            } else {
                "today / tomorrow"
            }
            val question = when (langTag) {
                "hi" -> "\"$cleanTitle\" के लिए किस समय ($dateLabel) याद दिलाऊँ?"
                "hinglish" -> "\"$cleanTitle\" ke liye kis time ($dateLabel) remind karoon?"
                else -> "What time ($dateLabel) should I schedule \"$cleanTitle\"?"
            }
            return ParsedScheduleResult.NeedsClarification(
                question = question,
                options = options,
                partialDraft = ParsedScheduleDraft(
                    taskType = taskType,
                    title = cleanTitle,
                    description = q,
                    triggerAtMillis = null,
                    timeZoneId = zoneId.id,
                    recurrence = recurrence,
                    recurrenceDaysCsv = recurrenceDaysCsv,
                    recurrenceIntervalDays = intervalDays,
                    localHour = 9,
                    localMinute = 0,
                    targetHint = targetHint,
                    smsMessageBody = smsBody,
                    originalRequest = q
                )
            )
        }

        // Ambiguity Case C: Explicitly "today" / "aaj" + time that already passed
        val candidateZdt = ZonedDateTime.of(resolvedDate, LocalTime.of(parsedClock.hour24, parsedClock.minute), zoneId)
        val explicitlyToday = lower.contains("today") || lower.contains("aaj") || lower.contains("आज")
        if (explicitlyToday && !candidateZdt.isAfter(nowZdt) && recurrence == TaskRecurrence.NONE) {
            val tomorrowZdt = candidateZdt.plusDays(1)
            val in1HrZdt = nowZdt.plusHours(1)
            val timeStr = formatClock(parsedClock.hour24, parsedClock.minute)
            val question = when (langTag) {
                "hi" -> "आज $timeStr पहले ही बीत चुका है। क्या मैं इसे कल $timeStr के लिए सेट कर दूँ?"
                "hinglish" -> "Aaj $timeStr already nikal chuka hai. Kya kal $timeStr ke liye schedule kar doon?"
                else -> "$timeStr today has already passed. Schedule for tomorrow at $timeStr?"
            }
            return ParsedScheduleResult.NeedsClarification(
                question = question,
                options = listOf(
                    TimeClarificationOption(
                        label = "Tomorrow $timeStr",
                        triggerAtMillis = tomorrowZdt.toInstant().toEpochMilli(),
                        localHour = parsedClock.hour24,
                        localMinute = parsedClock.minute
                    ),
                    TimeClarificationOption(
                        label = "In 1 Hour (${formatClock(in1HrZdt.hour, in1HrZdt.minute)})",
                        triggerAtMillis = in1HrZdt.toInstant().toEpochMilli(),
                        localHour = in1HrZdt.hour,
                        localMinute = in1HrZdt.minute
                    )
                ),
                partialDraft = ParsedScheduleDraft(
                    taskType = taskType,
                    title = cleanTitle,
                    description = q,
                    triggerAtMillis = null,
                    timeZoneId = zoneId.id,
                    recurrence = TaskRecurrence.NONE,
                    recurrenceDaysCsv = "",
                    recurrenceIntervalDays = 0,
                    localHour = parsedClock.hour24,
                    localMinute = parsedClock.minute,
                    targetHint = targetHint,
                    smsMessageBody = smsBody,
                    originalRequest = q
                )
            )
        }

        val finalZdt = if (candidateZdt.isAfter(nowZdt)) {
            candidateZdt
        } else {
            when (recurrence) {
                TaskRecurrence.DAILY, TaskRecurrence.NONE -> candidateZdt.plusDays(1)
                TaskRecurrence.WEEKDAYS -> {
                    var next = candidateZdt.plusDays(1)
                    while (next.dayOfWeek == DayOfWeek.SATURDAY || next.dayOfWeek == DayOfWeek.SUNDAY) {
                        next = next.plusDays(1)
                    }
                    next
                }
                TaskRecurrence.WEEKLY -> candidateZdt.plusWeeks(1)
                TaskRecurrence.MONTHLY -> candidateZdt.plusMonths(1)
                TaskRecurrence.INTERVAL_DAYS -> candidateZdt.plusDays(intervalDays.coerceAtLeast(1).toLong())
            }
        }

        return ParsedScheduleResult.Success(
            ParsedScheduleDraft(
                taskType = taskType,
                title = cleanTitle,
                description = q,
                triggerAtMillis = finalZdt.toInstant().toEpochMilli(),
                timeZoneId = zoneId.id,
                recurrence = recurrence,
                recurrenceDaysCsv = recurrenceDaysCsv,
                recurrenceIntervalDays = intervalDays,
                localHour = parsedClock.hour24,
                localMinute = parsedClock.minute,
                targetHint = targetHint,
                smsMessageBody = smsBody,
                originalRequest = q
            )
        )
    }

    private fun parseRelativeOffsetMillis(lower: String): Long? {
        Regex("""\b(?:in\s+)?(\d{1,3})\s*(min|mins|minute|minutes|m|hr|hrs|hour|hours|h|day|days|week|weeks)\b""")
            .find(lower)?.let { m ->
                val value = m.groupValues[1].toLongOrNull() ?: return@let null
                if (lower.contains("in $value") || lower.contains("after $value") ||
                    m.groupValues[2].startsWith("min") || m.groupValues[2].startsWith("hr") || m.groupValues[2].startsWith("hour")
                ) {
                    val unitMs = when {
                        m.groupValues[2].startsWith("m") -> 60_000L
                        m.groupValues[2].startsWith("h") -> 3_600_000L
                        m.groupValues[2].startsWith("d") -> 86_400_000L
                        else -> 7 * 86_400_000L
                    }
                    return (value * unitMs).coerceAtLeast(15_000L)
                }
            }

        Regex("""\b(\d{1,3})\s*(min|mins|minute|minutes|ghante|ghanta|hrs|hour|din|dino|hafte|hafta|weeks?)\s+(?:baad|ke\s+baad|me|mein|later)\b""")
            .find(lower)?.let { m ->
                val value = m.groupValues[1].toLongOrNull() ?: return@let null
                val unit = m.groupValues[2]
                val unitMs = when {
                    unit.startsWith("min") -> 60_000L
                    unit.startsWith("ghant") || unit.startsWith("h") -> 3_600_000L
                    unit.startsWith("din") -> 86_400_000L
                    else -> 7 * 86_400_000L
                }
                return (value * unitMs).coerceAtLeast(15_000L)
            }
        return null
    }

    private fun parseRecurrence(lower: String): Triple<TaskRecurrence, String, Int> {
        Regex("""\b(?:every|har)\s+(\d{1,3})\s+(?:days?|din)\b""").find(lower)?.let { m ->
            val n = (m.groupValues[1].toIntOrNull() ?: 2).coerceIn(1, 365)
            return Triple(TaskRecurrence.INTERVAL_DAYS, "", n)
        }
        val matchedDays = WEEKDAY_MAP.entries
            .filter { (key, _) -> Regex("""\b${Regex.escape(key)}\b""").containsMatchIn(lower) }
            .map { it.value }
            .distinct()

        val hasEveryKeyword = lower.contains("every ") || lower.contains("har ") || lower.contains("हर ") ||
            lower.contains("weekly") || lower.contains("har hafte")
        if (hasEveryKeyword && matchedDays.isNotEmpty()) {
            return Triple(TaskRecurrence.WEEKLY, matchedDays.joinToString(",") { it.name }, 0)
        }
        if (lower.contains("weekdays") || lower.contains("mon-fri") || lower.contains("monday to friday")) {
            return Triple(TaskRecurrence.WEEKDAYS, "MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY", 0)
        }
        if (lower.contains("daily") || lower.contains("every day") || lower.contains("everyday") ||
            lower.contains("roz") || lower.contains("roj") || lower.contains("har din") || lower.contains("रोज़")
        ) {
            return Triple(TaskRecurrence.DAILY, "", 0)
        }
        if (lower.contains("weekly") || lower.contains("every week") || lower.contains("har hafte")) {
            return Triple(TaskRecurrence.WEEKLY, DayOfWeek.SUNDAY.name, 0)
        }
        if (lower.contains("monthly") || lower.contains("every month") || lower.contains("har mahine")) {
            return Triple(TaskRecurrence.MONTHLY, "", 0)
        }
        return Triple(TaskRecurrence.NONE, "", 0)
    }

    private fun parseExplicitDate(
        lower: String,
        nowZdt: ZonedDateTime,
        recurrenceDaysCsv: String
    ): LocalDate? {
        val today = nowZdt.toLocalDate()
        if (Regex("""\b(?:parso|parson|day after tomorrow)\b""").containsMatchIn(lower) || lower.contains("परसों")) {
            return today.plusDays(2)
        }
        if (Regex("""\b(?:tomorrow|kal|kl)\b""").containsMatchIn(lower) || lower.contains("कल")) {
            return today.plusDays(1)
        }
        if (Regex("""\b(?:today|aaj)\b""").containsMatchIn(lower) || lower.contains("आज")) {
            return today
        }

        // Weekday match
        val daysFromRecurrence = recurrenceDaysCsv.split(",").mapNotNull {
            runCatching { DayOfWeek.valueOf(it.trim()) }.getOrNull()
        }
        val weekday = daysFromRecurrence.firstOrNull() ?: WEEKDAY_MAP.entries
            .firstOrNull { (k, _) -> Regex("""\b${Regex.escape(k)}\b""").containsMatchIn(lower) }?.value
        if (weekday != null) {
            return if (today.dayOfWeek == weekday) today else today.with(TemporalAdjusters.next(weekday))
        }

        // "15 August" / "August 15"
        Regex("""\b(\d{1,2})(?:st|nd|rd|th)?\s+([a-z]+)\b""").findAll(lower).forEach { m ->
            val d = m.groupValues[1].toIntOrNull()
            val mon = MONTH_MAP[m.groupValues[2]]
            if (d != null && mon != null && d in 1..31) {
                var cand = runCatching { LocalDate.of(today.year, mon, d) }.getOrNull() ?: return@forEach
                if (cand.isBefore(today)) cand = cand.plusYears(1)
                return cand
            }
        }
        Regex("""\b([a-z]+)\s+(\d{1,2})(?:st|nd|rd|th)?\b""").findAll(lower).forEach { m ->
            val mon = MONTH_MAP[m.groupValues[1]]
            val d = m.groupValues[2].toIntOrNull()
            if (mon != null && d != null && d in 1..31) {
                var cand = runCatching { LocalDate.of(today.year, mon, d) }.getOrNull() ?: return@forEach
                if (cand.isBefore(today)) cand = cand.plusYears(1)
                return cand
            }
        }

        // dd/MM or dd-MM-yyyy
        Regex("""\b(\d{1,2})[/-](\d{1,2})(?:[/-](\d{2,4}))?\b""").find(lower)?.let { m ->
            val d = m.groupValues[1].toIntOrNull() ?: return@let
            val mon = m.groupValues[2].toIntOrNull() ?: return@let
            val yrRaw = m.groupValues[3].toIntOrNull()
            val yr = when {
                yrRaw == null -> today.year
                yrRaw < 100 -> 2000 + yrRaw
                else -> yrRaw
            }
            if (mon in 1..12 && d in 1..31) {
                var cand = runCatching { LocalDate.of(yr, mon, d) }.getOrNull() ?: return@let
                if (yrRaw == null && cand.isBefore(today)) cand = cand.plusYears(1)
                return cand
            }
        }
        return null
    }

    private fun parseClockTime(lower: String): ParsedClock? {
        if (Regex("""\bnoon\b|\bdopahar\b""").containsMatchIn(lower) && !Regex("""\d""").containsMatchIn(lower)) {
            return ParsedClock(12, 0, isAmbiguousAmPm = false)
        }
        if (Regex("""\bmidnight\b""").containsMatchIn(lower) && !Regex("""\d""").containsMatchIn(lower)) {
            return ParsedClock(0, 0, isAmbiguousAmPm = false)
        }

        val hasMorning = Regex("""\b(?:subah|savere|morning)\b""").containsMatchIn(lower) || lower.contains("सुबह")
        val hasAfternoon = Regex("""\b(?:dopahar|afternoon)\b""").containsMatchIn(lower) || lower.contains("दोपहर")
        val hasEveningOrNight = Regex("""\b(?:shaam|sham|raat|rat|evening|night)\b""").containsMatchIn(lower) ||
            lower.contains("शाम") || lower.contains("रात")

        // 1. Explicit AM / PM ("7 am", "7:30 pm", "11.15 am")
        Regex("""\b(\d{1,2})(?:[:.](\d{2}))?\s*(a\.?m\.?|p\.?m\.?)\b""", RegexOption.IGNORE_CASE).find(lower)?.let { m ->
            val h12 = m.groupValues[1].toIntOrNull() ?: return@let
            val min = (m.groupValues[2].toIntOrNull() ?: 0).coerceIn(0, 59)
            if (h12 in 1..12) {
                val isPm = m.groupValues[3].lowercase(Locale.ROOT).startsWith("p")
                val h24 = when {
                    isPm && h12 < 12 -> h12 + 12
                    !isPm && h12 == 12 -> 0
                    else -> h12
                }
                return ParsedClock(h24, min, isAmbiguousAmPm = false)
            }
        }

        // 2. Hindi period + baje/bje ("subah 7 baje", "shaam 6:30 baje", "raat 9 bje", or bare "7 baje")
        Regex("""\b(?:(subah|morning|dopahar|afternoon|shaam|sham|evening|raat|rat|night)\s+)?(\d{1,2})(?:[:.](\d{2}))?\s*(?:baje|bje|बजे|o'?clock)\b""")
            .find(lower)?.let { m ->
                val period = m.groupValues[1].lowercase(Locale.ROOT)
                val hRaw = m.groupValues[2].toIntOrNull() ?: return@let
                val min = (m.groupValues[3].toIntOrNull() ?: 0).coerceIn(0, 59)
                if (hRaw in 0..23) {
                    val usePm = period in setOf("dopahar", "afternoon", "shaam", "sham", "evening", "raat", "rat", "night") ||
                        (period.isBlank() && (hasAfternoon || hasEveningOrNight))
                    val useAm = period in setOf("subah", "morning") || (period.isBlank() && hasMorning)
                    return when {
                        hRaw > 12 -> ParsedClock(hRaw, min, isAmbiguousAmPm = false)
                        usePm -> ParsedClock(if (hRaw < 12) hRaw + 12 else 12, min, isAmbiguousAmPm = false)
                        useAm -> ParsedClock(if (hRaw == 12) 0 else hRaw, min, isAmbiguousAmPm = false)
                        else -> ParsedClock(hRaw, min, isAmbiguousAmPm = true, ambiguousHour12 = if (hRaw == 0) 12 else hRaw)
                    }
                }
            }

        // 3. 24-hour HH:mm ("19:30", "07:00")
        Regex("""\b([01]?\d|2[0-3]):([0-5]\d)\b""").find(lower)?.let { m ->
            val h = m.groupValues[1].toIntOrNull() ?: return@let
            val min = m.groupValues[2].toIntOrNull() ?: 0
            return when {
                h >= 13 || h == 0 -> ParsedClock(h, min, isAmbiguousAmPm = false)
                hasEveningOrNight || hasAfternoon -> ParsedClock(if (h < 12) h + 12 else 12, min, isAmbiguousAmPm = false)
                hasMorning -> ParsedClock(if (h == 12) 0 else h, min, isAmbiguousAmPm = false)
                else -> ParsedClock(h, min, isAmbiguousAmPm = true, ambiguousHour12 = h)
            }
        }

        // 4. "at 7" / "7 at night" / "subah 7"
        Regex("""\b(?:at|@)\s*(\d{1,2})\b""").find(lower)?.let { m ->
            val h = m.groupValues[1].toIntOrNull() ?: return@let
            if (h in 1..12) {
                return when {
                    hasMorning -> ParsedClock(if (h == 12) 0 else h, 0, isAmbiguousAmPm = false)
                    hasAfternoon || hasEveningOrNight -> ParsedClock(if (h < 12) h + 12 else 12, 0, isAmbiguousAmPm = false)
                    else -> ParsedClock(h, 0, isAmbiguousAmPm = true, ambiguousHour12 = h)
                }
            }
        }

        return null
    }

    private fun resolveCandidateDateTime(
        baseDate: LocalDate,
        hour: Int,
        minute: Int,
        zoneId: ZoneId,
        nowZdt: ZonedDateTime,
        dateWasExplicit: Boolean
    ): ZonedDateTime? {
        var zdt = ZonedDateTime.of(baseDate, LocalTime.of(hour, minute), zoneId)
        if (!zdt.isAfter(nowZdt)) {
            if (!dateWasExplicit) {
                zdt = zdt.plusDays(1)
            } else {
                return null
            }
        }
        return zdt
    }

    private fun classifyTaskTypeAndTarget(
        rawQuery: String,
        lower: String
    ): Triple<ScheduledTaskType, String?, String?> {
        val smsSendCmd = Regex(
            """\b(?:sms\s+bhej|msg\s+bhej|message\s+bhej|send\s+(?:an?\s+)?(?:sms|msg|message)\s+to|text\s+.+?\s+tomorrow)\b"""
        ).containsMatchIn(lower)
        if (smsSendCmd) {
            val quoted = Regex("""["“]([^"”]{1,220})["”]|'([^']{1,220})'""").find(rawQuery)
                ?.groupValues?.drop(1)?.firstOrNull { it.isNotBlank() }?.trim()
            val targetEn = Regex("""(?:to)\s+([A-Za-z0-9\u0900-\u097F ._()\-]+?)(?:\s+(?:saying|that|at|tomorrow|kal|aaj|parso|in|\d)|$)""", RegexOption.IGNORE_CASE)
                .find(rawQuery)?.groupValues?.getOrNull(1)?.trim()
            val targetHi = Regex("""([A-Za-z0-9\u0900-\u097F ._()\-]+?)\s+ko\s+(?:sms|msg|message)""", RegexOption.IGNORE_CASE)
                .find(rawQuery)?.groupValues?.getOrNull(1)?.trim()
                ?.replace(Regex("""^(?:kal|kl|aaj|parso|tomorrow|today)\s+""", RegexOption.IGNORE_CASE), "")
                ?.trim()
            val msgFallback = quoted ?: Regex("""(?:saying|ki|that|likh)\s+(.+)$""", RegexOption.IGNORE_CASE)
                .find(rawQuery)?.groupValues?.getOrNull(1)?.trim()
            return Triple(ScheduledTaskType.SCHEDULED_SMS_CONFIRMED, targetHi ?: targetEn, msgFallback)
        }

        val isCallReminder = Regex("""\b(?:call\s+karne|call\s+krne|ko\s+call|remind\s+me\s+to\s+call|call\s+back)\b""")
            .containsMatchIn(lower)
        if (isCallReminder) {
            val targetHi = Regex("""([A-Za-z0-9\u0900-\u097F ._()\-]+?)\s+ko\s+call""", RegexOption.IGNORE_CASE)
                .find(rawQuery)?.groupValues?.getOrNull(1)?.trim()
                ?.replace(Regex("""^(?:mujhe|kal|aaj|parso|din\s+baad|\d+\s+\w+\s+baad)\s+""", RegexOption.IGNORE_CASE), "")
                ?.replace(Regex("""^(?:mujhe\s+)""", RegexOption.IGNORE_CASE), "")
                ?.trim()
            val targetEn = Regex("""call(?:\s+back)?\s+([A-Za-z0-9\u0900-\u097F ._()\-]+?)(?:\s+(?:at|on|in|tomorrow|today|every|har)|\s*$)""", RegexOption.IGNORE_CASE)
                .find(rawQuery)?.groupValues?.getOrNull(1)?.trim()
            return Triple(ScheduledTaskType.CALL_REMINDER, (targetHi ?: targetEn)?.takeIf { it.length >= 2 }, null)
        }

        if (lower.contains("expense") || lower.contains("kharch") || lower.contains("upi") ||
            lower.contains("bill") || lower.contains("emi") || lower.contains("passbook") || lower.contains("finance")
        ) {
            return Triple(ScheduledTaskType.FINANCE_CHECK, null, null)
        }

        return Triple(ScheduledTaskType.REMINDER, null, null)
    }

    private fun extractCleanTitle(
        rawQuery: String,
        taskType: ScheduledTaskType,
        targetHint: String?
    ): String {
        var s = rawQuery.trim()
        // Remove quoted message if SMS task
        s = s.replace(Regex("""["“][^"”]{1,220}["”]|'[^']{1,220}'"""), " ")
        // Strip scheduling boilerplate & time phrases cleanly
        val strips = listOf(
            """\b(?:please|pls)\b""",
            """\b(?:remind\s+me\s+(?:to|about|for)?|set\s+(?:a\s+)?reminder\s*(?:to|for|about)?)\b""",
            """\b(?:mujhe|mujhko)\b""",
            """\b(?:yaad\s+dilana|yaad\s+dila\s+dena|yaad\s+dilao|remind\s+karna|remind\s+kro|remind\s+karo)\b""",
            """\b(?:aaj|today|kal|kl|tomorrow|parso|parson|day\s+after\s+tomorrow)\b""",
            """\b(?:har|every)\s+(?:day|din|week|hafte|month|mahine|\d+\s*(?:days?|din)|monday|mon|tuesday|tue|wednesday|wed|thursday|thu|friday|fri|saturday|sat|sunday|sun|somwar|mangalwar|budhwar|guruwar|shukrawar|shaniwar|raviwar)\b""",
            """\b(?:daily|weekly|monthly|weekdays|roz|roj)\b""",
            """\b(?:in\s+)?\d{1,3}\s*(?:min|mins|minute|minutes|hr|hrs|hour|hours|day|days|week|weeks|ghante|ghanta|din|dino|hafte|hafta)(?:\s+baad)?\b""",
            """\b(?:subah|dopahar|shaam|sham|raat|rat|morning|afternoon|evening|night)?\s*\d{1,2}(?:[:.]\d{2})?\s*(?:a\.?m\.?|p\.?m\.?|baje|bje|o'?clock)\b""",
            """\b(?:at|@)\s*\d{1,2}(?:[:.]\d{2})?\b""",
            """\b\d{1,2}[/-]\d{1,2}(?:[/-]\d{2,4})?\b""",
            """\b(?:ke\s+liye|karne\s+ki|karne\s+ke\s+liye|karne\s+ka)\b"""
        )
        for (pat in strips) {
            s = s.replace(Regex(pat, RegexOption.IGNORE_CASE), " ")
        }
        s = s.replace(Regex("\\s+"), " ").trim(' ', ',', '.', '-', ':', ';', '?', '!')

        if (taskType == ScheduledTaskType.CALL_REMINDER && !targetHint.isNullOrBlank()) {
            return "Call $targetHint"
        }
        if (taskType == ScheduledTaskType.SCHEDULED_SMS_CONFIRMED && !targetHint.isNullOrBlank()) {
            return "Scheduled SMS to $targetHint"
        }
        if (s.equals("uthne", ignoreCase = true) || s.equals("uthna", ignoreCase = true) || s.contains("uthn", ignoreCase = true)) {
            return "Wake up (Uthna)"
        }
        return s.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
    }

    private fun formatClock(hour: Int, minute: Int): String =
        LocalTime.of(hour, minute).format(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH))

    private fun missingTitlePrompt(langTag: String): String = when (langTag) {
        "hi" -> "मुझे किस बात के लिए रिमाइंडर सेट करना है?"
        "hinglish" -> "Kis kaam ke liye reminder set karna hai?"
        else -> "What should I remind you about?"
    }

    private fun emptyDraft(
        q: String,
        zoneId: ZoneId,
        taskType: ScheduledTaskType,
        targetHint: String?,
        smsBody: String?
    ) = ParsedScheduleDraft(
        taskType = taskType,
        title = "",
        description = q,
        triggerAtMillis = null,
        timeZoneId = zoneId.id,
        recurrence = TaskRecurrence.NONE,
        recurrenceDaysCsv = "",
        recurrenceIntervalDays = 0,
        localHour = 9,
        localMinute = 0,
        targetHint = targetHint,
        smsMessageBody = smsBody,
        originalRequest = q
    )
}
