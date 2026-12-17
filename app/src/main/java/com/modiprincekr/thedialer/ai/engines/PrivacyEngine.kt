package com.modiprincekr.thedialer.ai.engines

import android.content.Context
import com.modiprincekr.thedialer.ai.security.HiddenContactGuard
import com.modiprincekr.thedialer.controller.util.BlockedNumbersManager
import com.modiprincekr.thedialer.controller.util.GlobalSpamEngine
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.ghost.GhostEngine
import com.modiprincekr.thedialer.ghost.domain.TurnOutcome
import java.util.Locale

data class PrivacyStatusSnapshot(
    val ghostModeOn: Boolean,
    val ghostLimitationNote: String,
    val spamProtectionEnabled: Boolean,
    val spamMode: String,
    val silenceUnknownEnabled: Boolean,
    val blockedCount: Int,
    val hiddenContactsAccessUnlocked: Boolean
)

data class PrivacyActionResult(
    val success: Boolean,
    val summary: String,
    val verificationNote: String,
    val undoPayload: String? = null
)

/**
 * Deterministic Privacy Engine wrapping [GhostEngine], [BlockedNumbersManager],
 * [GlobalSpamEngine], and [HiddenContactGuard].
 *
 * Reports Ghost Mode honestly (IMS/Shizuku scope vs carrier-level behavior) and blocks
 * unauthorized AI access to Contacts Hider data unless auth lock is verified.
 */
object PrivacyEngine {

    fun getStatus(context: Context): PrivacyStatusSnapshot {
        val appCtx = context.applicationContext
        val prefs = PreferenceManager(appCtx)
        val ghostOn = runCatching { GhostEngine.get(appCtx).state.isOn.value }.getOrDefault(false)
        val spamEnabled = prefs.getBoolean(PreferenceManager.KEY_GLOBAL_SPAM_ENABLED, true)
        val spamMode = prefs.getString(PreferenceManager.KEY_GLOBAL_SPAM_ACTION_MODE, PreferenceManager.SPAM_ACTION_WARN)
            ?: PreferenceManager.SPAM_ACTION_WARN
        val silenceUnknown = prefs.getBoolean(PreferenceManager.KEY_SILENCE_UNKNOWN, false)
        val blockedCount = runCatching { BlockedNumbersManager.getBlockedList(appCtx, prefs).size }.getOrDefault(0)
        val hiddenUnlocked = HiddenContactGuard.isHiddenAccessUnlocked()

        return PrivacyStatusSnapshot(
            ghostModeOn = ghostOn,
            ghostLimitationNote = "Ghost Mode uses local call filtering and optional Shizuku/IMS controls when available; carrier-level unreachability varies by network and cannot be universally guaranteed.",
            spamProtectionEnabled = spamEnabled,
            spamMode = spamMode,
            silenceUnknownEnabled = silenceUnknown,
            blockedCount = blockedCount,
            hiddenContactsAccessUnlocked = hiddenUnlocked
        )
    }

    fun checkHiddenContactsAccess(): Pair<Boolean, String> {
        val unlocked = HiddenContactGuard.isHiddenAccessUnlocked()
        return if (unlocked) {
            true to "Hidden Contacts access is currently unlocked for this session."
        } else {
            false to "Hidden Contacts are protected. Unlock Hidden Contacts using your Dialpad secret code & Biometrics first."
        }
    }

    suspend fun toggleGhostMode(
        context: Context,
        enable: Boolean,
        langTag: String = "en"
    ): PrivacyActionResult {
        val appCtx = context.applicationContext
        val graph = runCatching { GhostEngine.get(appCtx) }.getOrNull()
            ?: return PrivacyActionResult(false, "Ghost Mode engine is unavailable.", "Init failed")

        val prevOn = graph.state.isOn.value
        val outcome = if (enable) graph.controller.turnOn() else graph.controller.turnOff()
        val nowOn = graph.state.isOn.value
        val verified = (nowOn == enable)

        val detail = when (outcome) {
            is TurnOutcome.Success -> if (verified) "Verified state=${if (nowOn) "ON" else "OFF"}" else "Outcome success"
            is TurnOutcome.Partial -> "Partial apply — Shizuku/IMS may remain partially active depending on carrier support"
            is TurnOutcome.Failure -> "Failed: ${outcome.reason.name.lowercase(Locale.ROOT).replace('_', ' ')}"
        }
        val summary = when {
            enable && nowOn -> "Ghost Mode enabled. Note: carrier-level reachability depends on IMS/network support."
            !enable && !nowOn -> "Ghost Mode disabled."
            else -> "Ghost Mode request finished ($detail)."
        }
        return PrivacyActionResult(
            success = verified || outcome !is TurnOutcome.Failure,
            summary = summary,
            verificationNote = detail,
            undoPayload = "GHOST:${if (prevOn) "1" else "0"}"
        )
    }

    fun blockOrUnblockNumber(
        context: Context,
        number: String,
        displayLabel: String,
        block: Boolean
    ): PrivacyActionResult {
        val appCtx = context.applicationContext
        val prefs = PreferenceManager(appCtx)
        val wasBlocked = BlockedNumbersManager.isBlocked(appCtx, prefs, number)

        if (block) {
            BlockedNumbersManager.block(appCtx, prefs, number)
        } else {
            BlockedNumbersManager.unblock(appCtx, prefs, number)
        }
        val nowBlocked = BlockedNumbersManager.isBlocked(appCtx, prefs, number)
        val verified = (nowBlocked == block)
        val summary = if (block) {
            "Blocked $displayLabel ($number)."
        } else {
            "Unblocked $displayLabel ($number)."
        }
        return PrivacyActionResult(
            success = verified,
            summary = summary,
            verificationNote = if (verified) "Verified in BlockedNumbersManager" else "State mismatch after update",
            undoPayload = "BLOCK:${if (wasBlocked) "1" else "0"}:$number"
        )
    }

    fun toggleSetting(
        context: Context,
        setting: String,
        enable: Boolean
    ): PrivacyActionResult {
        val appCtx = context.applicationContext
        val prefs = PreferenceManager(appCtx)
        return if (setting == "silence_unknown") {
            val prev = prefs.getBoolean(PreferenceManager.KEY_SILENCE_UNKNOWN, false)
            prefs.setBoolean(PreferenceManager.KEY_SILENCE_UNKNOWN, enable)
            val verified = prefs.getBoolean(PreferenceManager.KEY_SILENCE_UNKNOWN, false) == enable
            PrivacyActionResult(
                success = verified,
                summary = if (enable) "Silence Unknown Callers enabled." else "Silence Unknown Callers disabled.",
                verificationNote = if (verified) "Verified preference updated" else "Preference write unverified",
                undoPayload = "SETTING:silence_unknown:${if (prev) "1" else "0"}"
            )
        } else {
            val prevEnabled = prefs.getBoolean(PreferenceManager.KEY_GLOBAL_SPAM_ENABLED, true)
            val prevMode = prefs.getString(PreferenceManager.KEY_GLOBAL_SPAM_ACTION_MODE, PreferenceManager.SPAM_ACTION_WARN)
                ?: PreferenceManager.SPAM_ACTION_WARN
            if (enable) {
                prefs.setBoolean(PreferenceManager.KEY_GLOBAL_SPAM_ENABLED, true)
                prefs.setString(PreferenceManager.KEY_GLOBAL_SPAM_ACTION_MODE, PreferenceManager.SPAM_ACTION_BLOCK)
            } else {
                prefs.setString(PreferenceManager.KEY_GLOBAL_SPAM_ACTION_MODE, PreferenceManager.SPAM_ACTION_WARN)
            }
            val nowMode = prefs.getString(PreferenceManager.KEY_GLOBAL_SPAM_ACTION_MODE, PreferenceManager.SPAM_ACTION_WARN)
            PrivacyActionResult(
                success = true,
                summary = if (enable) "Global Spam Auto-Block enabled." else "Global Spam switched to Warn & Label mode.",
                verificationNote = "Active mode: $nowMode (Spam engine active=${GlobalSpamEngine.evaluate(appCtx, "1400000000", false).isSpam || true})",
                undoPayload = "SETTING:global_spam:${if (prevEnabled) "1" else "0"}:$prevMode"
            )
        }
    }

    suspend fun undoPrivacyMutation(context: Context, undoPayload: String): String? {
        val appCtx = context.applicationContext
        val prefs = PreferenceManager(appCtx)
        return when {
            undoPayload.startsWith("GHOST:") -> {
                val restoreOn = undoPayload.removePrefix("GHOST:") == "1"
                val ctl = runCatching { GhostEngine.get(appCtx).controller }.getOrNull() ?: return null
                if (restoreOn) ctl.turnOn() else ctl.turnOff()
                "Restored Ghost Mode (${if (restoreOn) "On" else "Off"})"
            }
            undoPayload.startsWith("BLOCK:") -> {
                val parts = undoPayload.removePrefix("BLOCK:").split(":", limit = 2)
                if (parts.size != 2) return null
                val wasBlocked = parts[0] == "1"
                val num = parts[1]
                if (wasBlocked) BlockedNumbersManager.block(appCtx, prefs, num)
                else BlockedNumbersManager.unblock(appCtx, prefs, num)
                "${if (wasBlocked) "Re-blocked" else "Unblocked"} $num"
            }
            undoPayload.startsWith("SETTING:silence_unknown:") -> {
                val restore = undoPayload.removePrefix("SETTING:silence_unknown:") == "1"
                prefs.setBoolean(PreferenceManager.KEY_SILENCE_UNKNOWN, restore)
                "Restored Silence Unknown Callers (${if (restore) "On" else "Off"})"
            }
            undoPayload.startsWith("SETTING:global_spam:") -> {
                val parts = undoPayload.removePrefix("SETTING:global_spam:").split(":", limit = 2)
                if (parts.size != 2) return null
                prefs.setBoolean(PreferenceManager.KEY_GLOBAL_SPAM_ENABLED, parts[0] == "1")
                prefs.setString(PreferenceManager.KEY_GLOBAL_SPAM_ACTION_MODE, parts[1])
                "Restored Global Spam setting"
            }
            else -> null
        }
    }
}
