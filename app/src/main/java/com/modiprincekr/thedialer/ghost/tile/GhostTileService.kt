package com.modiprincekr.thedialer.ghost.tile

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.modiprincekr.thedialer.MainActivity
import com.modiprincekr.thedialer.R
import com.modiprincekr.thedialer.ghost.GhostEngine
import com.modiprincekr.thedialer.ghost.ghostGraph
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.withContext

class GhostTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var listeningJob: Job? = null

    override fun onStartListening() {
        super.onStartListening()
        val graph = ghostGraph
        listeningJob?.cancel()
        listeningJob = combine(graph.state.isOn, graph.shell.backend, graph.controller.isBusy, tapPending) { _, _, _, _ ->
            updateTile()
        }.launchIn(scope)
        graph.shizuku.refresh()
    }

    override fun onStopListening() {
        listeningJob?.cancel()
        listeningJob = null
        super.onStopListening()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onClick() {
        if (isSecure) unlockAndRun { toggle() } else toggle()
    }

    private fun toggle() {
        val graph = ghostGraph
        if (tapPending.value || graph.controller.isBusy.value) return
        tapPending.value = true
        val appContext = applicationContext
        graph.actions.launch {
            try {
                if (graph.shell.awaitReady(QUICK_READY_TIMEOUT_MS)) {
                    this.toggle()
                } else {
                    withContext(Dispatchers.Main) { this@GhostTileService.openApp() }
                }
            } finally {
                tapPending.value = false
                requestTileUpdate(appContext)
            }
        }
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun openApp() {
        val intent = Intent(this, MainActivity::class.java)
            .putExtra(GhostEngine.EXTRA_OPEN_GHOST_MODE, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startActivityAndCollapse(
                    PendingIntent.getActivity(this, REQUEST_OPEN_APP, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
                )
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(intent)
            }
        } catch (_: Exception) {
        }
    }

    private fun updateTile() {
        val tile = qsTile ?: return
        val graph = ghostGraph
        val isOn = graph.state.isOn.value
        val isBusy = graph.controller.isBusy.value || tapPending.value
        val hasBackend = graph.shell.backend.value != null
        tile.label = getString(R.string.ghost_tile_label)
        tile.icon = Icon.createWithResource(this, R.drawable.ic_ghost)
        val subtitle = getString(
            when {
                isBusy -> R.string.ghost_tile_subtitle_busy
                isOn -> R.string.ghost_tile_subtitle_on
                hasBackend -> R.string.ghost_tile_subtitle_off
                else -> R.string.ghost_tile_subtitle_setup
            }
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) tile.subtitle = subtitle
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) tile.stateDescription = subtitle
        tile.state = if (isOn) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }

    companion object {
        private const val REQUEST_OPEN_APP = 2905
        private const val QUICK_READY_TIMEOUT_MS = 3_000L

        private val tapPending = MutableStateFlow(false)

        fun requestTileUpdate(context: Context) {
            try {
                requestListeningState(context, ComponentName(context, GhostTileService::class.java))
            } catch (_: Exception) {
            }
        }
    }
}
