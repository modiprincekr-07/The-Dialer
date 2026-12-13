package com.modiprincekr.thedialer.ghost.data

import android.os.Build
import java.util.Locale

/**
 * Picks the built-in preset that best matches this device from public build identifiers.
 */
object BuiltInPresetDetector {

    data class DeviceProfile(
        val manufacturer: String = "",
        val brand: String = "",
        val display: String = "",
        val fingerprint: String = "",
        val sdkInt: Int
    )

    private data class Signal(
        val presetId: String,
        val value: String,
        val weight: Int,
        val romName: Boolean,
        val pattern: Regex = Regex("(^|[^a-z0-9])${Regex.escape(value)}([^a-z0-9]|$)")
    )

    fun detectCurrentDevice(): String = detect(
        DeviceProfile(
            manufacturer = Build.MANUFACTURER.orEmpty(),
            brand = Build.BRAND.orEmpty(),
            display = Build.DISPLAY.orEmpty(),
            fingerprint = Build.FINGERPRINT.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT
        )
    )

    fun detect(profile: DeviceProfile): String {
        if (profile.sdkInt < FIRST_SDK_WITH_TELEPHONY_COMMANDS) {
            return if (profile.sdkInt >= FIRST_LEGACY_SDK) BuiltInPresets.ID_LEGACY else BuiltInPresets.DEFAULT_ID
        }

        val manufacturer = profile.manufacturer.normalized()
        val brand = profile.brand.normalized()
        val display = profile.display.normalized()
        val fingerprint = profile.fingerprint.normalized()

        val scores = mutableMapOf<String, Int>()
        SIGNALS.forEach { signal ->
            val weight = when {
                manufacturer == signal.value || brand == signal.value -> signal.weight
                !signal.romName -> 0
                signal.pattern.containsMatchIn(display) -> signal.weight - 10
                signal.pattern.containsMatchIn(fingerprint) -> signal.weight - 15
                else -> 0
            }
            if (weight > 0) scores[signal.presetId] = maxOf(scores[signal.presetId] ?: 0, weight)
        }

        val ranked = scores.entries.sortedByDescending { it.value }
        val best = ranked.firstOrNull()
        val second = ranked.getOrNull(1)
        return if (best != null && (second == null || best.value > second.value)) best.key else BuiltInPresets.DEFAULT_ID
    }

    private fun String.normalized(): String = lowercase(Locale.ROOT).trim()

    private fun company(presetId: String, name: String) = Signal(presetId, name, weight = 100, romName = false)

    private fun rom(presetId: String, name: String, weight: Int) = Signal(presetId, name, weight, romName = true)

    private const val FIRST_SDK_WITH_TELEPHONY_COMMANDS = 31
    private const val FIRST_LEGACY_SDK = 28

    private val SIGNALS = listOf(
        company(BuiltInPresets.ID_SAMSUNG_ONE_UI, "samsung"),
        company(BuiltInPresets.ID_XIAOMI_HYPEROS, "xiaomi"),
        company(BuiltInPresets.ID_XIAOMI_HYPEROS, "redmi"),
        company(BuiltInPresets.ID_XIAOMI_HYPEROS, "poco"),
        company(BuiltInPresets.ID_ONEPLUS, "oneplus"),
        company(BuiltInPresets.ID_ORIGINOS, "vivo"),
        company(BuiltInPresets.ID_ORIGINOS, "iqoo"),
        company(BuiltInPresets.ID_STOCK_PIXEL, "google"),
        company(BuiltInPresets.ID_STOCK_PIXEL, "motorola"),
        company(BuiltInPresets.ID_STOCK_PIXEL, "nothing"),
        rom(BuiltInPresets.ID_ONEPLUS, "coloros", 85),
        rom(BuiltInPresets.ID_ONEPLUS, "realme ui", 85),
        rom(BuiltInPresets.ID_ONEPLUS, "oxygenos", 85),
        rom(BuiltInPresets.ID_ONEPLUS, "oxygen os", 85),
        rom(BuiltInPresets.ID_ORIGINOS, "originos", 85),
        rom(BuiltInPresets.ID_ORIGINOS, "funtouch", 85),
        rom(BuiltInPresets.ID_XIAOMI_HYPEROS, "hyperos", 85),
        rom(BuiltInPresets.ID_XIAOMI_HYPEROS, "miui", 85),
        rom(BuiltInPresets.ID_SAMSUNG_ONE_UI, "one ui", 85),
        rom(BuiltInPresets.ID_SAMSUNG_ONE_UI, "oneui", 85),
        rom(BuiltInPresets.ID_STOCK_PIXEL, "pixel", 75),
        rom(BuiltInPresets.ID_STOCK_PIXEL, "aosp", 60),
        rom(BuiltInPresets.ID_STOCK_PIXEL, "stock android", 60)
    )
}
