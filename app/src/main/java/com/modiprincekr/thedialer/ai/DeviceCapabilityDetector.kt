package com.modiprincekr.thedialer.ai

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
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
    val guardBlockReason: String? = null
)

/**
 * RAM-Adaptive Tier Engine & Battery/Thermal Guard for offline Cactus / tiny model inference.
 * Governs max concurrent models, warm-cache retention, idle unload timeouts, and safe fallback.
 */
@Keep
object DeviceCapabilityDetector {

    private const val BYTES_PER_GIB = 1024.0 * 1024.0 * 1024.0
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
            RamTier.MID_8GB -> 2
            RamTier.FLAGSHIP_12GB -> 4
        }
        val idleUnloadMs = when (tier) {
            RamTier.BUDGET_4GB -> 25_000L
            RamTier.MID_8GB -> 60_000L
            RamTier.FLAGSHIP_12GB -> 180_000L
        }
        val allowBg = tier != RamTier.BUDGET_4GB
        val allowChained = tier == RamTier.FLAGSHIP_12GB
        val recommendedIds = AiModelCatalog.recommendedForTier(tier).map { it.id }

        val isArm64 = Build.SUPPORTED_ABIS.any { it.equals("arm64-v8a", ignoreCase = true) }
        val batteryGuardEnabled = runCatching {
            PreferenceManager(appCtx).getBoolean(PreferenceManager.KEY_OFFLINE_AI_BATTERY_GUARD, true)
        }.getOrDefault(true)
        val blockReason = evaluateGuardBlockReason(appCtx, memInfo.lowMemory, batteryGuardEnabled)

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
            guardBlockReason = if (!isArm64) "Requires arm64-v8a ABI" else blockReason
        )
    }

    /**
     * Battery & Thermal Guard:
     * Returns `false` when battery < 15% (unless charging), Battery Saver (`isPowerSaveMode`)
     * is active, or system thermal throttling is severe/critical so callers fall back cleanly
     * to deterministic Tier-0 regex logic.
     */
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
        return evaluateGuardBlockReason(appCtx, memInfo.lowMemory, batteryGuardEnabled) == null
    }

    private fun evaluateGuardBlockReason(
        context: Context,
        isLowMemory: Boolean,
        enforceBatteryGuard: Boolean = true
    ): String? {
        if (isLowMemory) {
            return "System low-memory flag active"
        }

        val pm = runCatching {
            context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        }.getOrNull()

        if (pm != null) {
            if (enforceBatteryGuard && pm.isPowerSaveMode) {
                return "Battery Saver mode active"
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val thermal = runCatching { pm.currentThermalStatus }.getOrDefault(PowerManager.THERMAL_STATUS_NONE)
                if (thermal >= PowerManager.THERMAL_STATUS_SEVERE) {
                    return "Device thermal throttling active"
                }
            }
        }

        if (enforceBatteryGuard) {
            val batteryIntent = runCatching {
                context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            }.getOrNull()

            if (batteryIntent != null) {
                val status = batteryIntent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
                val level = batteryIntent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = batteryIntent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                if (!isCharging && level >= 0 && scale > 0) {
                    val pct = (level * 100) / scale
                    if (pct < MIN_BATTERY_PERCENT) {
                        return "Battery below $MIN_BATTERY_PERCENT% ($pct%) and not charging"
                    }
                }
            }
        }

        return null
    }
}
