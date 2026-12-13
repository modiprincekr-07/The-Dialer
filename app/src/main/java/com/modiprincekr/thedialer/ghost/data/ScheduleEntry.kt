package com.modiprincekr.thedialer.ghost.data

import com.modiprincekr.thedialer.ghost.scheduling.ScheduleWindow
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

data class ScheduleEntry(
    val id: Int,
    val startMinute: Int,
    val endMinute: Int,
    val days: Int = ScheduleWindow.ALL_DAYS,
    val enabled: Boolean = true
) {
    val isValid: Boolean get() = startMinute != endMinute && days and ScheduleWindow.ALL_DAYS != 0

    companion object {
        const val NEW_ID = 0

        private const val KEY_ID = "id"
        private const val KEY_START = "start"
        private const val KEY_END = "end"
        private const val KEY_DAYS = "days"
        private const val KEY_ENABLED = "enabled"

        fun toJson(entries: List<ScheduleEntry>): String = JSONArray().apply {
            entries.forEach { entry ->
                put(
                    JSONObject()
                        .put(KEY_ID, entry.id)
                        .put(KEY_START, entry.startMinute)
                        .put(KEY_END, entry.endMinute)
                        .put(KEY_DAYS, entry.days)
                        .put(KEY_ENABLED, entry.enabled)
                )
            }
        }.toString()

        fun fromJson(json: String?): List<ScheduleEntry>? {
            if (json.isNullOrBlank()) return null
            return try {
                val array = JSONArray(json)
                (0 until array.length()).map { index ->
                    val item = array.getJSONObject(index)
                    ScheduleEntry(
                        id = item.getInt(KEY_ID),
                        startMinute = item.getInt(KEY_START).coerceIn(0, ScheduleWindow.MINUTES_PER_DAY - 1),
                        endMinute = item.getInt(KEY_END).coerceIn(0, ScheduleWindow.MINUTES_PER_DAY - 1),
                        days = item.optInt(KEY_DAYS, ScheduleWindow.ALL_DAYS),
                        enabled = item.optBoolean(KEY_ENABLED, true)
                    )
                }
            } catch (_: JSONException) {
                null
            }
        }
    }
}
