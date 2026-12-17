package com.modiprincekr.thedialer.ai

import com.modiprincekr.thedialer.ai.scheduling.NaturalLanguageTimeParser
import com.modiprincekr.thedialer.ai.scheduling.ParsedScheduleResult
import com.modiprincekr.thedialer.ai.scheduling.TaskRecurrence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class NaturalLanguageTimeParserTest {

    private val zone = ZoneId.of("Asia/Kolkata")
    private val anchorNowMs = ZonedDateTime.of(2026, 12, 17, 10, 0, 0, 0, zone)
        .toInstant()
        .toEpochMilli()

    @Test
    fun parsesKalSubahMorningExplicitly() {
        val res = NaturalLanguageTimeParser.parse(
            rawQuery = "kal subah 7 baje Maa ko call karne ka reminder",
            langTag = "hi",
            nowMillis = anchorNowMs,
            zoneId = zone
        )
        assertTrue(res is ParsedScheduleResult.Success)
        val draft = (res as ParsedScheduleResult.Success).draft
        assertEquals(7, draft.localHour)
        assertEquals(0, draft.localMinute)
        assertNotNull(draft.triggerAtMillis)
        assertTrue(draft.triggerAtMillis!! > anchorNowMs)
    }

    @Test
    fun parsesWeeklyRecurrenceAndRelativeDays() {
        val weekly = NaturalLanguageTimeParser.parse(
            rawQuery = "har Sunday 9 am Mom call",
            langTag = "hinglish",
            nowMillis = anchorNowMs,
            zoneId = zone
        )
        assertTrue(weekly is ParsedScheduleResult.Success)
        assertEquals(TaskRecurrence.WEEKLY, (weekly as ParsedScheduleResult.Success).draft.recurrence)

        val relative = NaturalLanguageTimeParser.parse(
            rawQuery = "3 din baad recharge check",
            langTag = "hinglish",
            nowMillis = anchorNowMs,
            zoneId = zone
        )
        assertTrue(relative is ParsedScheduleResult.Success)
        val diffDays = ((relative as ParsedScheduleResult.Success).draft.triggerAtMillis!! - anchorNowMs) / (24L * 3600L * 1000L)
        assertTrue(diffDays in 2..4)
    }

    @Test
    fun bareAmbiguousTimeRequiresClarificationInsteadOfGuessing() {
        val ambiguous = NaturalLanguageTimeParser.parse(
            rawQuery = "kal 7 baje doctor reminder",
            langTag = "hinglish",
            nowMillis = anchorNowMs,
            zoneId = zone
        )
        assertTrue(ambiguous is ParsedScheduleResult.NeedsClarification)
        val options = (ambiguous as ParsedScheduleResult.NeedsClarification).options
        assertTrue(options.size >= 2)
    }
}
