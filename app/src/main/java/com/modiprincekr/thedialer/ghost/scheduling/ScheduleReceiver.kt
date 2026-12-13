package com.modiprincekr.thedialer.ghost.scheduling

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.modiprincekr.thedialer.ghost.ghostGraph
import com.modiprincekr.thedialer.ghost.system.GhostActions

class ScheduleReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != ACTION_TICK && action !in SYSTEM_ACTIONS) return
        val graph = context.ghostGraph
        val appContext = context.applicationContext
        val boundaryMs = if (action == ACTION_TICK) boundaryOf(intent) else null
        val pendingResult = goAsync()
        graph.actions.launch {
            try {
                if (action == Intent.ACTION_BOOT_COMPLETED) {
                    controller.checkRebootWhileUnbound()
                    if (controller.needsReapply()) reapply()
                }
                applySchedule(boundaryMs, context = appContext)
            } catch (error: Exception) {
                Log.e(TAG, "Handling $action failed", error)
            } finally {
                ScheduleManager.update(appContext)
                refreshSurfaces()
                pendingResult.finish()
            }
        }
    }

    private suspend fun GhostActions.applySchedule(boundaryMs: Long?, context: Context) {
        val state = context.ghostGraph.state
        if (!state.scheduleEnabled.value) return
        val entries = state.schedules.value
        val isOn = state.isOn.value
        if (boundaryMs != null) {
            when (ScheduleWindow.boundaryAction(boundaryMs, entries, isOn)) {
                ScheduleWindow.BoundaryAction.TURN_ON -> turnOn()
                ScheduleWindow.BoundaryAction.TURN_OFF -> turnOff()
                ScheduleWindow.BoundaryAction.NONE -> Unit
            }
        } else if (!isOn && ScheduleWindow.isActive(System.currentTimeMillis(), entries)) {
            turnOn()
        }
    }

    private fun boundaryOf(intent: Intent): Long {
        val armed = intent.getLongExtra(EXTRA_BOUNDARY_MS, 0L)
        if (armed > 0L) return armed
        val now = System.currentTimeMillis()
        return now - now % MINUTE_MS
    }

    companion object {
        private const val TAG = "GhostSchedule"
        private const val MINUTE_MS = 60_000L
        const val ACTION_TICK = "com.modiprincekr.thedialer.ghost.schedule.TICK"
        const val EXTRA_BOUNDARY_MS = "boundary_ms"

        private val SYSTEM_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
        )
    }
}
