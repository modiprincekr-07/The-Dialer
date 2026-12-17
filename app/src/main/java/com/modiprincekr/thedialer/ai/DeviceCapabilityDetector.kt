package com.modiprincekr.thedialer.ai

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.os.StatFs
import androidx.annotation.Keep
import com.modiprincekr.thedialer.controller.util.PreferenceManager

@Keep
data class DeviceAiProfile(
    val totalRamGb: Double,
    val availableRamGb: Double,
    val tier: RamTier,
    val tierLabel: String,
    val recommendedModelIds: List<String>,
    val maxConcurrentModels: Int,
    val idleUnloadMs: Long,
    val allowBackgroundClassification: Boolean,
    val allowChainedFlows: Boolean,
    val isArm64Abi: Boolean,
    val canRunInferenceNow: Boolean,
    val guardBlockReason: String? = null,
    val cpuCores: Int = 4,
    val freeStorageMb: Long = 0L,
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val isPowerSave: Boolean = false,
    val thermalLevel: Int = 0,
    val thermalLabel: String = "Normal"
)

/**
 * RAM-Adaptive Tier Engine & Battery/Thermal/Storage Guard for offline LLM & STT inference.
 * Governs max concurrent models, KV-cache budgets, warm-cache retention, and safe fallback.
 */
@Keep
object DeviceCapabilityDetector {

    private const val BYTES_PER_GIB = 1024.0 * 1024.0 * 1024.0
    private const val BYTES_PER_MIB = 1024L * 1024L
    private const val BUDGET_4GB_THRESHOLD_GB = 4.6
    private const val MID_8GB_THRESHOLD_GB = 9.5
    private const val MIN_BATTERY_PERCENT = 15

    fun detect(context: Context): DeviceAiProfile {
        val appCtx = context.applicationContext
        val memInfo = ActivityManager.MemoryInfo()
        runCatching {
            val am = appCtx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            am?.getMemoryInfo(memInfo)
        }

        val totalGb = (memInfo.totalMem / BYTES_PER_GIB).coerceAtLeast(0.0)
        val availGb = (memInfo.availMem / BYTES_PER_GIB).coerceAtLeast(0.0)

        val tier = when {
            totalGb <= BUDGET_4GB_THRESHOLD_GB -> RamTier.BUDGET_4GB
            totalGb <= MID_8GB_THRESHOLD_GB -> RamTier.MID_8GB
            else -> RamTier.FLAGSHIP_12GB
        }

        val maxConcurrent = when (tier) {
            RamTier.BUDGET_4GB -> 1
            RamTier.MID_8GB -> 1 // Enforce single-heavy-model concurrency on 6–8 GB devices to avoid OOM
            RamTier.FLAGSHIP_12GB -> 2
        }
        val idleUnloadMs = when (tier) {
            RamTier.BUDGET_4GB -> 25_000L
            RamTier.MID_8GB -> 60_000L
            RamTier.FLAGSHIP_12GB -> 180_000L
        }
        val allowBg = tier != RamTier.BUDGET_4GB
        val allowChained = tier == RamTier.FLAGSHIP_12GB
        val recommendedIds = AiModelCatalog.recommendedForTier(tier).map { it.id }

        val cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val freeStorageMb = runCatching {
            val stat = StatFs(appCtx.filesDir.absolutePath)
            (stat.availableBytes / BYTES_PER_MIB).coerceAtLeast(0L)
        }.getOrDefault(0L)

        val isArm64 = Build.SUPPORTED_ABIS.any { it.equals("arm64-v8a", ignoreCase = true) }
        val batteryGuardEnabled = runCatching {
            PreferenceManager(appCtx).getBoolean(PreferenceManager.KEY_OFFLINE_AI_BATTERY_GUARD, true)
        }.getOrDefault(true)

        val sysSnapshot = readSystemSnapshot(appCtx)
        val blockReason = evaluateGuardBlockReason(
            isLowMemory = memInfo.lowMemory,
            enforceBatteryGuard = batteryGuardEnabled,
            snapshot = sysSnapshot
        )

        return DeviceAiProfile(
            totalRamGb = totalGb,
            availableRamGb = availGb,
            tier = tier,
            tierLabel = tier.label,
            recommendedModelIds = recommendedIds,
            maxConcurrentModels = maxConcurrent,
            idleUnloadMs = idleUnloadMs,
            allowBackgroundClassification = allowBg,
            allowChainedFlows = allowChained,
            isArm64Abi = isArm64,
            canRunInferenceNow = isArm64 && blockReason == null,
            guardBlockReason = if (!isArm64) "Requires arm64-v8a ABI" else blockReason,
            cpuCores = cpuCores,
            freeStorageMb = freeStorageMb,
            batteryPercent = sysSnapshot.batteryPercent,
            isCharging = sysSnapshot.isCharging,
            isPowerSave = sysSnapshot.isPowerSave,
            thermalLevel = sysSnapshot.thermalLevel,
            thermalLabel = sysSnapshot.thermalLabel
        )
    }

    fun availableRamMb(context: Context): Long {
        val memInfo = ActivityManager.MemoryInfo()
        runCatching {
            val am = context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            am?.getMemoryInfo(memInfo)
        }
        return (memInfo.availMem / BYTES_PER_MIB).coerceAtLeast(0L)
    }

    fun canRunAiInference(context: Context): Boolean {
        val appCtx = context.applicationContext
        val memInfo = ActivityManager.MemoryInfo()
        runCatching {
            val am = appCtx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            am?.getMemoryInfo(memInfo)
        }
        val batteryGuardEnabled = runCatching {
            PreferenceManager(appCtx).getBoolean(PreferenceManager.KEY_OFFLINE_AI_BATTERY_GUARD, true)
        }.getOrDefault(true)
        return evaluateGuardBlockReason(
            isLowMemory = memInfo.lowMemory,
            enforceBatteryGuard = batteryGuardEnabled,
            snapshot = readSystemSnapshot(appCtx)
        ) == null
    }

    private data class SystemSnapshot(
        val batteryPercent: Int,
        val isCharging: Boolean,
        val isPowerSave: Boolean,
        val thermalLevel: Int,
        val thermalLabel: String
    )

    private fun readSystemSnapshot(context: Context): SystemSnapshot {
        val pm = runCatching {
            context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        }.getOrNull()
        val isPowerSave = pm?.isPowerSaveMode == true
        val thermal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && pm != null) {
            runCatching { pm.currentThermalStatus }.getOrDefault(PowerManager.THERMAL_STATUS_NONE)
        } else {
            0
        }
        val thermalLabel = when {
            Build.VERSION.SDK_INT < Build.VERSION_CODES.Q -> "Normal"
            thermal >= PowerManager.THERMAL_STATUS_CRITICAL -> "Critical"
            thermal >= PowerManager.THERMAL_STATUS_SEVERE -> "Severe"
            thermal >= PowerManager.THERMAL_STATUS_MODERATE -> "Moderate"
            thermal >= PowerManager.THERMAL_STATUS_LIGHT -> "Warm"
            else -> "Normal"
        }

        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        var pct = 100
        var charging = false
        if (batteryIntent != null) {
            val status = batteryIntent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            val level = batteryIntent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = batteryIntent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            if (level >= 0 && scale > 0) {
                pct = ((level * 100) / scale).coerceIn(0, 100)
            }
        }
        return SystemSnapshot(pct, charging, isPowerSave, thermal, thermalLabel)
    }

    private fun evaluateGuardBlockReason(
        isLowMemory: Boolean,
        enforceBatteryGuard: Boolean,
        snapshot: SystemSnapshot
    ): String? {
        if (isLowMemory) return "System low-memory flag active"
        if (enforceBatteryGuard && snapshot.isPowerSave) return "Battery Saver mode active"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && snapshot.thermalLevel >= PowerManager.THERMAL_STATUS_SEVERE) {
            return "Device thermal throttling (${snapshot.thermalLabel})"
        }
        if (enforceBatteryGuard && !snapshot.isCharging && snapshot.batteryPercent < MIN_BATTERY_PERCENT) {
            return "Battery below $MIN_BATTERY_PERCENT% (${snapshot.batteryPercent}%) and not charging"
        }
        return null
    }
}
