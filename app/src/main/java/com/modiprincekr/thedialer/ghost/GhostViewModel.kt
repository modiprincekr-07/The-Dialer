package com.modiprincekr.thedialer.ghost

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.PowerManager
import android.telephony.TelephonyManager
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.modiprincekr.thedialer.BuildConfig
import com.modiprincekr.thedialer.R
import com.modiprincekr.thedialer.ghost.data.BuiltInPresets
import com.modiprincekr.thedialer.ghost.data.ImsUnbindPolicy
import com.modiprincekr.thedialer.ghost.data.Preset
import com.modiprincekr.thedialer.ghost.data.RestartHint
import com.modiprincekr.thedialer.ghost.data.ScheduleEntry
import com.modiprincekr.thedialer.ghost.data.SimSlotMode
import com.modiprincekr.thedialer.ghost.domain.DiagnosticsReport
import com.modiprincekr.thedialer.ghost.domain.FailureReason
import com.modiprincekr.thedialer.ghost.domain.TurnOutcome
import com.modiprincekr.thedialer.ghost.scheduling.ScheduleManager
import com.modiprincekr.thedialer.ghost.scheduling.TimerManager
import com.modiprincekr.thedialer.ghost.service.WorkProfileService
import com.modiprincekr.thedialer.ghost.system.SimCard
import com.modiprincekr.thedialer.ghost.system.SimCarriers
import com.modiprincekr.thedialer.ghost.system.WorkProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class GhostUiMessage(
    @param:StringRes val text: Int,
    val showLogAction: Boolean = false,
    val long: Boolean = showLogAction
)

enum class MobileDataStatus { ACTIVE, STANDBY_WIFI, SWITCHED_ON_WIFI, UNAVAILABLE }

internal fun mobileDataStatus(
    cellularActive: Boolean,
    cellularStandby: Boolean,
    onWifi: Boolean,
    dataSwitchedOn: Boolean
): MobileDataStatus = when {
    cellularActive -> MobileDataStatus.ACTIVE
    cellularStandby -> MobileDataStatus.STANDBY_WIFI
    onWifi && dataSwitchedOn -> MobileDataStatus.SWITCHED_ON_WIFI
    else -> MobileDataStatus.UNAVAILABLE
}

data class DiagnosticsUiState(
    val isRunning: Boolean = false,
    val report: DiagnosticsReport? = null,
    val mobileData: MobileDataStatus? = null,
    val failed: Boolean = false
)

data class GhostSystemStatus(
    val isBatteryExempt: Boolean = true,
    val canScheduleExact: Boolean = true,
    val hasWorkProfile: Boolean = false
)

private const val TILE_ALREADY_ADDED = 1
private const val TILE_ADDED = 2

class GhostViewModel(application: Application) : AndroidViewModel(application) {

    private val appCtx: Context = application.applicationContext ?: application
    private val graph = GhostEngine.get(appCtx)
    private val state = graph.state
    private val actions = graph.actions
    private val controller = graph.controller

    private val diagnosticsFlow = MutableStateFlow(DiagnosticsUiState())
    val diagnostics: StateFlow<DiagnosticsUiState> = diagnosticsFlow.asStateFlow()

    private val systemStatusFlow = MutableStateFlow(GhostSystemStatus())
    val systemStatus: StateFlow<GhostSystemStatus> = systemStatusFlow.asStateFlow()

    private val simCardsFlow = MutableStateFlow<List<SimCard>>(emptyList())
    val simCards: StateFlow<List<SimCard>> = simCardsFlow.asStateFlow()

    private val pendingImportFlow = MutableStateFlow<List<Preset>?>(null)
    val pendingImport: StateFlow<List<Preset>?> = pendingImportFlow.asStateFlow()

    private val messageChannel = Channel<GhostUiMessage>(Channel.BUFFERED)
    val messages = messageChannel.receiveAsFlow()

    val isOn = state.isOn
    val isOnSinceMs = state.isOnTimestampMs
    val isBusy = controller.isBusy
    val backend = graph.shell.backend
    val shizukuStatus = graph.shizuku.status
    val runsCommandsDirectly get() = graph.shizuku.runsCommandsDirectly
    val presets = graph.presets.presets
    val activePresetId = state.activePresetId
    val appliedSnapshot = state.appliedSnapshot
    val pendingRestoreCommands = state.pendingRestoreCommands
    val simSlotMode = state.simSlotMode
    val timerFireAtMs = state.timerFireAtMs
    val sessions = state.sessions
    val scheduleEnabled = state.scheduleEnabled
    val schedules = state.schedules
    val automationEnabled = state.automationEnabled
    val workProfileTriggerEnabled = state.workProfileTriggerEnabled
    val notificationEnabled = state.notificationEnabled
    val logEntries = state.logEntries

    val needsReapply: StateFlow<Boolean> = combine(state.isOn, state.appliedSnapshot) { _, _ ->
        controller.needsReapply()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, controller.needsReapply())

    val restartHint: StateFlow<RestartHint> = combine(state.isOn, state.restartAdvice) { _, _ ->
        controller.restartHint()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, controller.restartHint())

    val imsUnbindPolicy: StateFlow<ImsUnbindPolicy> = state.imsUnbindPolicy

    init {
        runCatching { controller.checkRebootWhileUnbound() }
    }

    fun answerRebootQuestion(restartedByUser: Boolean) = controller.answerRebootQuestion(restartedByUser)

    fun confirmCallsBlocked() = controller.confirmCallsBlocked()

    fun retryWithoutRestart() {
        controller.allowUnbindingAgain()
        reapply()
    }

    fun restartPhone() {
        val restarted = graph.scope.async { controller.restartPhone() }
        viewModelScope.launch {
            if (!restarted.await()) messageChannel.send(GhostUiMessage(R.string.ghost_message_restart_failed, showLogAction = true))
        }
    }

    fun onResume() {
        runCatching { graph.shizuku.refresh() }
        viewModelScope.launch { runCatching { graph.root.probeRoot() } }
        refreshSystemStatus()
        viewModelScope.launch {
            simCardsFlow.value = withContext(Dispatchers.IO) {
                runCatching { SimCarriers.read() }.getOrDefault(emptyList())
            }
        }
    }

    fun refreshSystemStatus() {
        runCatching {
            val power = appCtx.getSystemService(PowerManager::class.java)
            systemStatusFlow.value = GhostSystemStatus(
                isBatteryExempt = power?.isIgnoringBatteryOptimizations(appCtx.packageName) ?: true,
                canScheduleExact = ScheduleManager.canScheduleExact(appCtx),
                hasWorkProfile = WorkProfile.exists(appCtx)
            )
        }
    }

    fun onTileRequestResult(result: Int) {
        val text = when (result) {
            TILE_ADDED -> R.string.ghost_message_tile_added
            TILE_ALREADY_ADDED -> R.string.ghost_message_tile_already_added
            else -> R.string.ghost_message_tile_manual
        }
        viewModelScope.launch { messageChannel.send(GhostUiMessage(text, long = text == R.string.ghost_message_tile_manual)) }
    }

    fun openShizuku(): Boolean = graph.shizuku.openShizukuApp()

    fun downloadShizuku() = graph.shizuku.openShizukuDownload()

    fun requestShizukuPermission() = graph.shizuku.requestPermission()

    fun toggle() = launchAction { if (isOn.value) actions.turnOff() else actions.turnOn() }

    fun turnOn(timerMinutes: Int? = null) = launchAction { actions.turnOn(timerMinutes) }

    fun turnOff() = launchAction { actions.turnOff() }

    fun retryRestore() {
        val result = graph.scope.async { actions.retryRestore() }
        viewModelScope.launch {
            val outcome = result.await()
            val message = if (outcome is TurnOutcome.Partial) {
                GhostUiMessage(R.string.ghost_message_restore_retry_failed, showLogAction = true)
            } else {
                messageFor(outcome, wasOn = false)
            }
            message?.let { messageChannel.send(it) }
        }
    }

    fun dismissPendingRestore() = actions.dismissPendingRestore()

    fun reapply() = launchAction { actions.reapply() }

    private fun launchAction(block: suspend () -> TurnOutcome) {
        val wasOn = isOn.value
        val result = graph.scope.async { block() }
        viewModelScope.launch {
            messageFor(result.await(), wasOn)?.let { messageChannel.send(it) }
        }
    }

    private fun messageFor(outcome: TurnOutcome, wasOn: Boolean): GhostUiMessage? = when (outcome) {
        is TurnOutcome.Success -> null
        is TurnOutcome.Partial -> GhostUiMessage(
            when {
                wasOn -> R.string.ghost_message_partial_off
                outcome.volteForcedOn -> R.string.ghost_message_volte_forced
                outcome.imsStillActive -> R.string.ghost_message_ims_still_active
                else -> R.string.ghost_message_partial_on
            },
            showLogAction = true
        )
        is TurnOutcome.Failure -> when (outcome.reason) {
            FailureReason.BUSY -> GhostUiMessage(R.string.ghost_message_busy)
            FailureReason.NOT_READY -> GhostUiMessage(R.string.ghost_message_not_ready)
            FailureReason.NO_PRESET -> GhostUiMessage(R.string.ghost_message_no_preset)
            FailureReason.ALL_COMMANDS_FAILED -> GhostUiMessage(R.string.ghost_message_all_failed, showLogAction = true)
            FailureReason.PENDING_RESTORE -> GhostUiMessage(R.string.ghost_message_restore_pending, showLogAction = true)
        }
    }

    fun armTimerMinutes(minutes: Int) = actions.armTimerAt(System.currentTimeMillis() + minutes * 60_000L)

    fun armTimerUntilMorning() = actions.armTimerAt(TimerManager.morningBoundaryMs(System.currentTimeMillis()))

    fun cancelTimer() = actions.cancelTimer()

    fun selectPreset(presetId: String) {
        if (!controller.selectPreset(presetId)) {
            viewModelScope.launch { messageChannel.send(GhostUiMessage(R.string.ghost_message_preset_locked)) }
        }
    }

    fun setSimSlotMode(mode: SimSlotMode) {
        if (isOn.value) {
            viewModelScope.launch { messageChannel.send(GhostUiMessage(R.string.ghost_message_sim_locked)) }
            return
        }
        state.setSimSlotMode(mode)
    }

    fun saveSchedule(entry: ScheduleEntry) {
        state.saveSchedule(entry)
        ScheduleManager.update(getApplication())
    }

    fun deleteSchedule(id: Int) {
        state.deleteSchedule(id)
        ScheduleManager.update(getApplication())
    }

    fun setAutomationEnabled(enabled: Boolean) = state.setAutomationEnabled(enabled)

    fun setWorkProfileTriggerEnabled(enabled: Boolean) {
        state.setWorkProfileTriggerEnabled(enabled)
        WorkProfileService.update(getApplication())
        if (enabled) actions.launch { syncWithWorkProfile() }
    }

    fun setNotificationEnabled(enabled: Boolean) = state.setNotificationEnabled(enabled)

    fun savePreset(preset: Preset) {
        graph.presets.saveCustomPreset(preset)
    }

    fun deletePreset(presetId: String) {
        if (presetId == activePresetId.value && isOn.value) {
            viewModelScope.launch { messageChannel.send(GhostUiMessage(R.string.ghost_message_preset_locked)) }
            return
        }
        graph.presets.deleteCustomPreset(presetId)
        if (presetId == activePresetId.value) state.setActivePresetId(BuiltInPresets.DEFAULT_ID)
    }

    fun exportPresets(uri: Uri) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(graph.presets.exportCustomPresetsJson().toByteArray())
                    } != null
                }.getOrDefault(false)
            }
            messageChannel.send(GhostUiMessage(if (ok) R.string.ghost_message_export_done else R.string.ghost_message_export_failed))
        }
    }

    fun readImport(uri: Uri) {
        viewModelScope.launch {
            val json = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { stream ->
                        stream.readBytes().toString(Charsets.UTF_8)
                    }
                }.getOrNull()
            }
            val parsed = json?.let(graph.presets::parseImport)
            when {
                parsed == null -> messageChannel.send(GhostUiMessage(R.string.ghost_message_import_invalid))
                parsed.isEmpty() -> messageChannel.send(GhostUiMessage(R.string.ghost_message_import_empty))
                else -> pendingImportFlow.value = parsed
            }
        }
    }

    fun confirmImport() {
        val parsed = pendingImportFlow.value ?: return
        pendingImportFlow.value = null
        val added = graph.presets.importPresets(parsed)
        viewModelScope.launch {
            messageChannel.send(GhostUiMessage(if (added > 0) R.string.ghost_message_import_done else R.string.ghost_message_import_duplicates))
        }
    }

    fun cancelImport() {
        pendingImportFlow.value = null
    }

    fun runDiagnostics() {
        if (diagnosticsFlow.value.isRunning) return
        diagnosticsFlow.value = diagnosticsFlow.value.copy(isRunning = true, failed = false)
        viewModelScope.launch {
            val report = controller.runDiagnostics()
            diagnosticsFlow.value = DiagnosticsUiState(
                isRunning = false,
                report = report,
                mobileData = readMobileDataStatus(),
                failed = report == null
            )
        }
    }

    fun enablePackages(packages: List<String>) {
        val result = graph.scope.async { controller.enablePackages(packages) }
        viewModelScope.launch {
            val outcome = result.await()
            messageChannel.send(
                if (outcome is TurnOutcome.Failure) GhostUiMessage(R.string.ghost_message_all_failed, showLogAction = true)
                else GhostUiMessage(R.string.ghost_message_packages_enabled)
            )
            runDiagnostics()
        }
    }

    fun clearLog() = state.clearLog()

    fun logAsText(): String = (listOf(logHeader()) + logEntries.value.map { entry ->
        buildString {
            append("$ ").append(entry.command).append("  [exit ").append(entry.exitCode).append(']')
            if (entry.stdout.isNotBlank()) append('\n').append(entry.stdout.trimEnd())
            if (entry.stderr.isNotBlank()) append('\n').append(entry.stderr.trimEnd())
        }
    }).joinToString("\n\n")

    private fun logHeader(): String = listOf(
        "# The Dialer ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) — Ghost Mode",
        "# ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}, " +
            "Android ${android.os.Build.VERSION.RELEASE} (SDK ${android.os.Build.VERSION.SDK_INT})",
        "# Preset ${activePresetId.value}, SIM mode ${simSlotMode.value}, " +
            "mode ${if (isOn.value) "on" else "off"}, Shizuku ${shizukuStatus.value}" +
            (if (graph.shizuku.runsCommandsDirectly) " (direct)" else ""),
        "# Phone numbers, IMEI, IMSI, ICCID, IP and MAC addresses and emails are removed automatically."
    ).joinToString("\n")

    private fun readMobileDataStatus(): MobileDataStatus {
        val connectivity = appCtx.getSystemService(ConnectivityManager::class.java)
            ?: return MobileDataStatus.UNAVAILABLE
        val active = connectivity.activeNetwork?.let(connectivity::getNetworkCapabilities)
        val cellularActive = active?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true &&
            active.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        @Suppress("DEPRECATION")
        val cellularStandby = !cellularActive && connectivity.allNetworks.any { network ->
            connectivity.getNetworkCapabilities(network)?.let {
                it.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) &&
                    it.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            } == true
        }
        return mobileDataStatus(
            cellularActive = cellularActive,
            cellularStandby = cellularStandby,
            onWifi = active?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true,
            dataSwitchedOn = isMobileDataSwitchedOn()
        )
    }

    private fun isMobileDataSwitchedOn(): Boolean = try {
        appCtx.getSystemService(TelephonyManager::class.java)?.isDataEnabled == true
    } catch (_: Throwable) {
        false
    }
}
