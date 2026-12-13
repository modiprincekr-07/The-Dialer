package com.modiprincekr.thedialer.ghost

import android.content.Context
import android.icu.util.ULocale
import android.text.format.DateFormat
import com.modiprincekr.thedialer.R
import com.modiprincekr.thedialer.ghost.data.Preset
import com.modiprincekr.thedialer.ghost.data.ScheduleEntry
import com.modiprincekr.thedialer.ghost.scheduling.ScheduleWindow
import java.text.DateFormatSymbols
import java.util.Calendar
import java.util.Date
import java.util.Locale
import android.icu.text.DateFormatSymbols as IcuDateFormatSymbols
import android.icu.util.Calendar as IcuCalendar

object GhostFormat {

    fun duration(context: Context, ms: Long): String {
        val totalMinutes = (ms / 60_000L).coerceAtLeast(0L)
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return when {
            hours >= 24 -> context.getString(R.string.ghost_duration_days_hours, hours / 24, hours % 24)
            hours > 0 -> context.getString(R.string.ghost_duration_hours_minutes, hours, minutes)
            totalMinutes > 0 -> context.getString(R.string.ghost_duration_minutes, minutes)
            else -> context.getString(R.string.ghost_duration_less_than_minute)
        }
    }

    fun elapsedClock(ms: Long): String {
        val totalSecs = (ms / 1000L).coerceAtLeast(0L)
        val hours = totalSecs / 3600L
        val mins = (totalSecs % 3600L) / 60L
        val secs = totalSecs % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
    }

    fun clock(context: Context, timeMs: Long): String = DateFormat.getTimeFormat(context).format(Date(timeMs))

    fun minuteOfDay(context: Context, minuteOfDay: Int): String {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, minuteOfDay / 60)
            set(Calendar.MINUTE, minuteOfDay % 60)
        }
        return clock(context, calendar.timeInMillis)
    }

    fun date(context: Context, timeMs: Long): String = DateFormat.getMediumDateFormat(context).format(Date(timeMs))

    fun window(context: Context, startMinute: Int, endMinute: Int): String =
        "${minuteOfDay(context, startMinute)} – ${minuteOfDay(context, endMinute)}"

    fun scheduleSummary(context: Context, entries: List<ScheduleEntry>, separator: String): String? {
        val active = entries.filter { it.enabled && it.isValid }
        return when (active.size) {
            0 -> null
            1 -> {
                val entry = active.single()
                val hours = window(context, entry.startMinute, entry.endMinute)
                if (entry.days and ScheduleWindow.ALL_DAYS == ScheduleWindow.ALL_DAYS) hours
                else hours + separator + scheduleDays(context, entry.days)
            }
            else -> context.resources.getQuantityString(R.plurals.ghost_schedule_windows, active.size, active.size)
        }
    }

    fun listSeparator(context: Context): String =
        if (context.resources.configuration.locales[0].language == "ar") "، " else ", "

    fun scheduleDays(context: Context, days: Int): String = when (days and ScheduleWindow.ALL_DAYS) {
        ScheduleWindow.ALL_DAYS -> context.getString(R.string.ghost_schedule_every_day)
        ScheduleWindow.WEEKDAYS -> context.getString(R.string.ghost_schedule_weekdays)
        ScheduleWindow.WEEKEND -> context.getString(R.string.ghost_schedule_weekends)
        else -> {
            val locale = context.resources.configuration.locales[0]
            val names = DateFormatSymbols.getInstance(locale).shortWeekdays
            ScheduleWindow.week(firstDayOfWeek(locale))
                .filter { days and ScheduleWindow.dayBit(it) != 0 }
                .joinToString(listSeparator(context)) { names[it] }
        }
    }

    fun firstDayOfWeek(locale: Locale): Int =
        IcuCalendar.getInstance(ULocale.addLikelySubtags(ULocale.forLocale(locale))).firstDayOfWeek

    fun weekdayShort(context: Context, timeMs: Long): String {
        val locale = context.resources.configuration.locales[0]
        val calendar = Calendar.getInstance().apply { timeInMillis = timeMs }
        return compactWeekdays(locale)[calendar.get(Calendar.DAY_OF_WEEK)]
    }

    fun compactWeekdays(locale: Locale): Array<String> {
        val short = DateFormatSymbols.getInstance(locale).shortWeekdays
        return if (locale.language == "ar" || short.any { it.length > COMPACT_WEEKDAY_MAX_CHARS }) {
            IcuDateFormatSymbols.getInstance(locale)
                .getWeekdays(IcuDateFormatSymbols.STANDALONE, IcuDateFormatSymbols.NARROW)
        } else {
            short
        }
    }

    fun presetTitle(context: Context, preset: Preset): String =
        if (preset.titleRes != 0) context.getString(preset.titleRes) else preset.title

    fun presetDescription(context: Context, preset: Preset): String =
        if (preset.descriptionRes != 0) context.getString(preset.descriptionRes) else preset.description

    private const val COMPACT_WEEKDAY_MAX_CHARS = 4
}
