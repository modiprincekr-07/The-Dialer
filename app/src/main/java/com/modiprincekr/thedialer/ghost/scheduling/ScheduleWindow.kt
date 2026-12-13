package com.modiprincekr.thedialer.ghost.scheduling

import com.modiprincekr.thedialer.ghost.data.ScheduleEntry
import java.util.Calendar

object ScheduleWindow {

    const val MINUTES_PER_DAY = 24 * 60

    fun contains(minuteOfDay: Int, startMinute: Int, endMinute: Int): Boolean = when {
        startMinute == endMinute -> false
        startMinute < endMinute -> minuteOfDay in startMinute until endMinute
        else -> minuteOfDay >= startMinute || minuteOfDay < endMinute
    }

    fun nextOccurrenceMs(nowMs: Long, minuteOfDay: Int): Long {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, minuteOfDay / 60)
            set(Calendar.MINUTE, minuteOfDay % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (calendar.timeInMillis <= nowMs) calendar.add(Calendar.DAY_OF_YEAR, 1)
        return calendar.timeInMillis
    }

    fun durationMinutes(startMinute: Int, endMinute: Int): Int =
        ((endMinute - startMinute) % MINUTES_PER_DAY + MINUTES_PER_DAY) % MINUTES_PER_DAY

    const val ALL_DAYS = 0b1111111
    const val WEEKDAYS = 0b0011111
    const val WEEKEND = 0b1100000

    fun dayBit(calendarDayOfWeek: Int): Int = 1 shl ((calendarDayOfWeek + 5) % 7)

    fun week(firstDayOfWeek: Int): List<Int> = (0 until 7).map { (firstDayOfWeek - 1 + it) % 7 + 1 }

    fun isActive(nowMs: Long, startMinute: Int, endMinute: Int, days: Int): Boolean {
        if (startMinute == endMinute || days and ALL_DAYS == 0) return false
        val calendar = Calendar.getInstance().apply { timeInMillis = nowMs }
        val minute = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
        val today = days and dayBit(calendar.get(Calendar.DAY_OF_WEEK)) != 0
        calendar.add(Calendar.DAY_OF_YEAR, -1)
        val yesterday = days and dayBit(calendar.get(Calendar.DAY_OF_WEEK)) != 0
        return if (startMinute < endMinute) {
            today && minute in startMinute until endMinute
        } else {
            (today && minute >= startMinute) || (yesterday && minute < endMinute)
        }
    }

    fun nextBoundaryMs(nowMs: Long, startMinute: Int, endMinute: Int, days: Int): Long? {
        if (startMinute == endMinute || days and ALL_DAYS == 0) return null
        var best: Long? = null
        for (offset in -1..7) {
            val day = Calendar.getInstance().apply {
                timeInMillis = nowMs
                add(Calendar.DAY_OF_YEAR, offset)
            }
            if (days and dayBit(day.get(Calendar.DAY_OF_WEEK)) == 0) continue
            val startMs = atMinute(day, startMinute)
            if (endMinute < startMinute) day.add(Calendar.DAY_OF_YEAR, 1)
            val endMs = atMinute(day, endMinute)
            for (candidate in longArrayOf(startMs, endMs)) {
                if (candidate > nowMs && (best == null || candidate < best)) best = candidate
            }
        }
        return best
    }

    fun isActive(nowMs: Long, entries: List<ScheduleEntry>): Boolean =
        entries.any { it.enabled && it.isActiveAt(nowMs) }

    fun nextBoundaryMs(nowMs: Long, entries: List<ScheduleEntry>): Long? =
        entries.filter { it.enabled }
            .mapNotNull { nextBoundaryMs(nowMs, it.startMinute, it.endMinute, it.days) }
            .minOrNull()

    enum class BoundaryAction { TURN_ON, TURN_OFF, NONE }

    fun boundaryAction(boundaryMs: Long, entries: List<ScheduleEntry>, isOn: Boolean): BoundaryAction {
        val enabled = entries.filter { it.enabled }
        val before = boundaryMs - MINUTE_MS
        val starts = enabled.any { it.isActiveAt(boundaryMs) && !it.isActiveAt(before) }
        val ends = enabled.any { !it.isActiveAt(boundaryMs) && it.isActiveAt(before) }
        return when {
            starts -> if (isOn) BoundaryAction.NONE else BoundaryAction.TURN_ON
            ends && isOn && !isActive(boundaryMs, enabled) -> BoundaryAction.TURN_OFF
            else -> BoundaryAction.NONE
        }
    }

    private fun ScheduleEntry.isActiveAt(timeMs: Long): Boolean = isActive(timeMs, startMinute, endMinute, days)

    private const val MINUTE_MS = 60_000L

    private fun atMinute(day: Calendar, minuteOfDay: Int): Long = (day.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, minuteOfDay / 60)
        set(Calendar.MINUTE, minuteOfDay % 60)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}
