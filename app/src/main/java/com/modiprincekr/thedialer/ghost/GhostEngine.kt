package com.modiprincekr.thedialer.ghost

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.telephony.TelephonyManager
import com.modiprincekr.thedialer.ghost.data.AppliedSnapshot
import com.modiprincekr.thedialer.ghost.data.BuiltInPresetDetector
import com.modiprincekr.thedialer.ghost.data.GhostStateRepository
import com.modiprincekr.thedialer.ghost.data.PresetRepository
import com.modiprincekr.thedialer.ghost.data.SharedPreferencesStore
import com.modiprincekr.thedialer.ghost.domain.GhostModeController
import com.modiprincekr.thedialer.ghost.scheduling.ScheduleManager
import com.modiprincekr.thedialer.ghost.service.WorkProfileService
import com.modiprincekr.thedialer.ghost.shell.AutoShellExecutor
import com.modiprincekr.thedialer.ghost.shell.RootShellExecutor
import com.modiprincekr.thedialer.ghost.shell.ShizukuManager
import com.modiprincekr.thedialer.ghost.system.GhostActions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn

/**
 * Process-wide Ghost Mode object graph shared across UI, Quick Settings tile,
 * ongoing notification, alarms, schedules, and automation receivers.
 */
class GhostGraph(context: Context) {

    private val appContext = context.applicationContext ?: context

    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val state = GhostStateRepository(
        SharedPreferencesStore(appContext.getSharedPreferences(GhostStateRepository.PREFS_NAME, Context.MODE_PRIVATE))
    )

    init {
        runCatching {
            state.selectDetectedPresetOnFreshInstall(isFreshInstall(), BuiltInPresetDetector::detectCurrentDevice)
        }
    }

    val presets = PresetRepository(
        SharedPreferencesStore(appContext.getSharedPreferences(PresetRepository.PREFS_NAME, Context.MODE_PRIVATE))
    )

    val root = RootShellExecutor()

    val shizuku = ShizukuManager(appContext).also { it.start() }

    val shell = AutoShellExecutor(root, shizuku, scope)

    val controller = GhostModeController(
        shell = shell,
        presets = presets,
        state = state,
        bootCount = { readBootCount() },
        activeSlots = { readActiveSlots() }
    )

    val actions = GhostActions(appContext, controller, state, scope)

    private fun readActiveSlots(): Set<Int>? {
        val telephony = appContext.getSystemService(TelephonyManager::class.java) ?: return null
        val slotCount = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            telephony.activeModemCount
        } else {
            @Suppress("DEPRECATION")
            telephony.phoneCount
        }
        return try {
            (0 until slotCount).filter { telephony.getSimState(it) == TelephonyManager.SIM_STATE_READY }.toSet()
        } catch (_: RuntimeException) {
            null
        }
    }

    private fun isFreshInstall(): Boolean = try {
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.packageManager.getPackageInfo(appContext.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            appContext.packageManager.getPackageInfo(appContext.packageName, 0)
        }
        info.firstInstallTime == info.lastUpdateTime
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    private fun readBootCount(): Int =
        Settings.Global.getInt(appContext.contentResolver, Settings.Global.BOOT_COUNT, AppliedSnapshot.BOOT_COUNT_UNKNOWN)
}

object GhostEngine {
    const val EXTRA_OPEN_GHOST_MODE = "com.modiprincekr.thedialer.OPEN_GHOST_MODE"

    @Volatile
    private var graph: GhostGraph? = null

    fun get(context: Context): GhostGraph =
        graph ?: synchronized(this) {
            graph ?: GhostGraph(context.applicationContext ?: context).also { graph = it }
        }

    fun init(context: Context) {
        val g = get(context)
        try {
            ScheduleManager.update(context)
            WorkProfileService.update(context)
        } catch (_: Throwable) {
        }
        combine(
            g.state.isOn,
            g.state.notificationEnabled,
            g.state.appliedSnapshot
        ) { _, _, _ -> g.actions.refreshSurfaces() }
            .launchIn(g.scope)
    }
}

val Context.ghostGraph: GhostGraph
    get() = GhostEngine.get(this)
