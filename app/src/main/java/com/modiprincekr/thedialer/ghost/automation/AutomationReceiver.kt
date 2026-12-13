package com.modiprincekr.thedialer.ghost.automation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.modiprincekr.thedialer.ghost.data.CommandLogEntry
import com.modiprincekr.thedialer.ghost.domain.GhostModeController
import com.modiprincekr.thedialer.ghost.ghostGraph
import kotlin.math.roundToLong

class AutomationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action?.takeIf { it in ACTIONS } ?: return
        val graph = context.ghostGraph
        val state = graph.state
        val nowMs = System.currentTimeMillis()
        if (!state.automationEnabled.value) {
            Log.w(TAG, "Ignored $action: automation is off in Ghost Mode")
            state.appendLog(note(nowMs, action, NOTE_DISABLED))
            return
        }
        val extras = intent.extras
        @Suppress("DEPRECATION")
        val timer = timer(nowMs) { name -> extras?.get(name) }
        val isTurnOn = action in TURN_ON_ACTIONS
        val isTurnOff = action in TURN_OFF_ACTIONS
        val turnsOn = isTurnOn || (action in TOGGLE_ACTIONS && !state.isOn.value)
        if (turnsOn && timer is Timer.Invalid) {
            Log.w(TAG, "Ignored $action: the ${timer.extra} extra is not a valid timer")
            state.appendLog(note(nowMs, action, NOTE_BAD_TIMER.format(timer.extra)))
            return
        }
        val offAtMs = (timer as? Timer.Set)?.offAtMs
        state.appendLog(note(nowMs, action, NOTE_RECEIVED))
        val pendingResult = goAsync()
        graph.actions.launch {
            try {
                when {
                    isTurnOn -> turnOnUntil(offAtMs)
                    isTurnOff -> turnOff()
                    else -> if (state.isOn.value) turnOff() else turnOnUntil(offAtMs)
                }
            } catch (error: Exception) {
                Log.e(TAG, "Handling $action failed", error)
            } finally {
                pendingResult.finish()
            }
        }
    }

    sealed interface Timer {
        data object None : Timer
        data class Set(val offAtMs: Long) : Timer
        data class Invalid(val extra: String) : Timer
    }

    companion object {
        private const val TAG = "GhostAutomation"
        const val ACTION_TURN_ON = "com.modiprincekr.thedialer.ghost.action.TURN_ON"
        const val ACTION_TURN_OFF = "com.modiprincekr.thedialer.ghost.action.TURN_OFF"
        const val ACTION_TOGGLE = "com.modiprincekr.thedialer.ghost.action.TOGGLE"
        private const val LEGACY_TURN_ON = "com.ghostmode.app.action.TURN_ON"
        private const val LEGACY_TURN_OFF = "com.ghostmode.app.action.TURN_OFF"
        private const val LEGACY_TOGGLE = "com.ghostmode.app.action.TOGGLE"

        const val EXTRA_MINUTES = "minutes"
        const val EXTRA_SECONDS = "seconds"
        const val EXTRA_UNTIL = "until"

        private val TURN_ON_ACTIONS = setOf(ACTION_TURN_ON, LEGACY_TURN_ON)
        private val TURN_OFF_ACTIONS = setOf(ACTION_TURN_OFF, LEGACY_TURN_OFF)
        private val TOGGLE_ACTIONS = setOf(ACTION_TOGGLE, LEGACY_TOGGLE)
        private val ACTIONS = TURN_ON_ACTIONS + TURN_OFF_ACTIONS + TOGGLE_ACTIONS
        private val TIMER_EXTRAS = listOf(EXTRA_UNTIL, EXTRA_SECONDS, EXTRA_MINUTES)

        const val NOTE_RECEIVED = "Request from an automation app."
        const val NOTE_DISABLED = "An automation app asked to change Ghost Mode, but automation is disabled."
        const val NOTE_BAD_TIMER = "Ignored a request from an automation app: %s must be between 1s and 7d."

        fun timer(nowMs: Long, extra: (String) -> Any?): Timer {
            val name = TIMER_EXTRAS.firstOrNull { extra(it) != null } ?: return Timer.None
            val value = number(extra(name)) ?: return Timer.Invalid(name)
            val durationMs = when (name) {
                EXTRA_UNTIL -> (if (value >= MS_TIMESTAMP_FROM) value else value * MILLIS_PER_SECOND).roundToLong() - nowMs
                EXTRA_SECONDS -> (value * MILLIS_PER_SECOND).roundToLong()
                else -> (value * MILLIS_PER_MINUTE).roundToLong()
            }
            return if (durationMs in MIN_TIMER_MS..MAX_TIMER_MS) Timer.Set(nowMs + durationMs) else Timer.Invalid(name)
        }

        private fun number(raw: Any?): Double? = when (raw) {
            is Number -> raw.toDouble()
            is String -> raw.trim().toDoubleOrNull()
            else -> null
        }?.takeIf { it.isFinite() }

        private fun note(nowMs: Long, action: String, text: String) =
            CommandLogEntry(nowMs, action, text, "", GhostModeController.EXIT_NOTE)

        private const val MILLIS_PER_SECOND = 1_000.0
        private const val MILLIS_PER_MINUTE = 60_000.0
        private const val MIN_TIMER_MS = 1_000L
        private const val MAX_TIMER_MS = 7 * 24 * 3_600_000L
        private const val MS_TIMESTAMP_FROM = 100_000_000_000.0
    }
}
