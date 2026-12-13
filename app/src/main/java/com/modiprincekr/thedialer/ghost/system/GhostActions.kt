package com.modiprincekr.thedialer.ghost.system

import android.content.Context
import com.modiprincekr.thedialer.ghost.data.GhostStateRepository
import com.modiprincekr.thedialer.ghost.data.RestartHint
import com.modiprincekr.thedialer.ghost.domain.GhostModeController
import com.modiprincekr.thedialer.ghost.domain.TurnOutcome
import com.modiprincekr.thedialer.ghost.domain.WorkProfileTrigger
import com.modiprincekr.thedialer.ghost.scheduling.TimerManager
import com.modiprincekr.thedialer.ghost.service.StatusNotificationManager
import com.modiprincekr.thedialer.ghost.tile.GhostTileService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class GhostActions(
    private val context: Context,
    val controller: GhostModeController,
    private val state: GhostStateRepository,
    private val scope: CoroutineScope
) {

    suspend fun turnOn(timerMinutes: Int? = null): TurnOutcome =
        turnOnUntil(timerMinutes?.let { System.currentTimeMillis() + it * MILLIS_PER_MINUTE })

    suspend fun turnOnUntil(offAtMs: Long?): TurnOutcome {
        val outcome = if (state.isOn.value) controller.reapply() else controller.turnOn()
        if (offAtMs != null && state.isOn.value) armTimerAt(offAtMs)
        refreshSurfaces()
        return outcome
    }

    suspend fun turnOff(): TurnOutcome {
        val outcome = controller.turnOff()
        if (!state.isOn.value) TimerManager.cancel(context)
        refreshSurfaces()
        return outcome
    }

    suspend fun syncWithWorkProfile() {
        if (!state.workProfileTriggerEnabled.value) return
        val paused = WorkProfile.isPaused(context)
        when (WorkProfileTrigger.action(paused, state.isOn.value, state.workProfileOwnsMode.value)) {
            WorkProfileTrigger.Action.TURN_ON -> {
                turnOn()
                if (state.isOn.value) state.setWorkProfileOwnsMode(true)
            }
            WorkProfileTrigger.Action.TURN_OFF -> turnOff()
            WorkProfileTrigger.Action.NONE -> Unit
        }
    }

    suspend fun toggle(): TurnOutcome = if (state.isOn.value) turnOff() else turnOn()

    suspend fun retryRestore(): TurnOutcome {
        val outcome = controller.retryRestore()
        refreshSurfaces()
        return outcome
    }

    fun dismissPendingRestore() {
        controller.dismissPendingRestore()
        refreshSurfaces()
    }

    suspend fun reapply(): TurnOutcome {
        val outcome = controller.reapply()
        refreshSurfaces()
        return outcome
    }

    fun launch(block: suspend GhostActions.() -> Unit): Job = scope.launch { block() }

    fun armTimerAt(fireAtMs: Long) {
        state.setTimerFireAtMs(fireAtMs)
        TimerManager.schedule(context, fireAtMs)
    }

    fun cancelTimer() {
        TimerManager.cancel(context)
        state.clearTimer()
    }

    fun refreshSurfaces() {
        val isOn = state.isOn.value
        GhostTileService.requestTileUpdate(context)
        StatusNotificationManager.update(
            context = context,
            isOn = isOn,
            showStatus = state.notificationEnabled.value,
            sinceMs = state.isOnTimestampMs.value,
            needsReapply = controller.needsReapply(),
            needsRestart = controller.restartHint() == RestartHint.NEEDED
        )
    }

    private companion object {
        const val MILLIS_PER_MINUTE = 60_000L
    }
}
