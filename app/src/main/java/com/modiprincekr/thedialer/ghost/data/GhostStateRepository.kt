package com.modiprincekr.thedialer.ghost.data

import com.modiprincekr.thedialer.ghost.scheduling.ScheduleWindow
import com.modiprincekr.thedialer.ghost.support.LogSanitizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

data class CommandLogEntry(
    val timestampMs: Long,
    val command: String,
    val stdout: String,
    val stderr: String,
    val exitCode: Int
) {
    val isSuccess: Boolean get() = exitCode == 0
}

data class GhostSession(
    val startMs: Long,
    val endMs: Long
) {
    val isOpen: Boolean get() = endMs == SESSION_END_OPEN

    companion object {
        const val SESSION_END_OPEN = 0L
    }
}

/**
 * Single source of truth for persisted Ghost Mode state across UI, Quick Settings tile,
 * schedules, timers, notifications, and receivers.
 */
class GhostStateRepository(
    private val store: KeyValueStore,
    private val clock: () -> Long = System::currentTimeMillis
) {

    private val isOnFlow = MutableStateFlow(store.getBoolean(KEY_IS_ON, false))
    private val isOnTimestampFlow = MutableStateFlow(store.getLong(KEY_IS_ON_TIMESTAMP, NONE))
    private val savedMaskSlot0Flow = MutableStateFlow(store.getString(KEY_SAVED_MASK))
    private val savedMaskSlot1Flow = MutableStateFlow(store.getString(KEY_SAVED_MASK_SLOT_1))
    private val simSlotModeFlow = MutableStateFlow(SimSlotMode.fromStorage(store.getString(KEY_SIM_SLOT_MODE)))
    private val activePresetIdFlow = MutableStateFlow(store.getString(KEY_ACTIVE_PRESET_ID) ?: BuiltInPresets.DEFAULT_ID)
    private val notificationEnabledFlow = MutableStateFlow(store.getBoolean(KEY_NOTIFICATION_ENABLED, false))
    private val schedulesFlow = MutableStateFlow(loadSchedules())
    private val scheduleEnabledFlow = MutableStateFlow(hasActiveWindow(schedulesFlow.value))
    private val automationEnabledFlow = MutableStateFlow(store.getBoolean(KEY_AUTOMATION_ENABLED, false))
    private val workProfileTriggerEnabledFlow = MutableStateFlow(store.getBoolean(KEY_WORK_PROFILE_TRIGGER_ENABLED, false))
    private val workProfileOwnsModeFlow = MutableStateFlow(store.getBoolean(KEY_WORK_PROFILE_OWNS_MODE, false))
    private val timerFireAtFlow = MutableStateFlow(store.getLong(KEY_TIMER_FIRE_AT, NONE))
    private val appliedSnapshotFlow = MutableStateFlow(AppliedSnapshot.fromJson(store.getString(KEY_APPLIED_SNAPSHOT)))
    private val pendingRestoreCommandsFlow = MutableStateFlow(loadPendingRestoreCommands())
    private val sessionsFlow = MutableStateFlow(loadSessions())
    private val logEntriesFlow = MutableStateFlow<List<CommandLogEntry>>(emptyList())
    private val imsUnbindPolicyFlow = MutableStateFlow(loadImsUnbindPolicy())
    private val restartAdviceFlow = MutableStateFlow(
        RestartAdvice(
            RestartHint.fromStorage(store.getString(KEY_RESTART_HINT)),
            store.getInt(KEY_RESTART_HINT_BOOT, AppliedSnapshot.BOOT_COUNT_UNKNOWN)
        )
    )
    private val sessionsLock = Any()

    val isOn: StateFlow<Boolean> = isOnFlow.asStateFlow()
    val isOnTimestampMs: StateFlow<Long> = isOnTimestampFlow.asStateFlow()
    val simSlotMode: StateFlow<SimSlotMode> = simSlotModeFlow.asStateFlow()
    val activePresetId: StateFlow<String> = activePresetIdFlow.asStateFlow()
    val notificationEnabled: StateFlow<Boolean> = notificationEnabledFlow.asStateFlow()
    val schedules: StateFlow<List<ScheduleEntry>> = schedulesFlow.asStateFlow()
    val scheduleEnabled: StateFlow<Boolean> = scheduleEnabledFlow.asStateFlow()
    val automationEnabled: StateFlow<Boolean> = automationEnabledFlow.asStateFlow()
    val workProfileTriggerEnabled: StateFlow<Boolean> = workProfileTriggerEnabledFlow.asStateFlow()
    val workProfileOwnsMode: StateFlow<Boolean> = workProfileOwnsModeFlow.asStateFlow()
    val timerFireAtMs: StateFlow<Long> = timerFireAtFlow.asStateFlow()
    val imsUnbindPolicy: StateFlow<ImsUnbindPolicy> = imsUnbindPolicyFlow.asStateFlow()
    val restartAdvice: StateFlow<RestartAdvice> = restartAdviceFlow.asStateFlow()
    val appliedSnapshot: StateFlow<AppliedSnapshot?> = appliedSnapshotFlow.asStateFlow()
    val pendingRestoreCommands: StateFlow<List<String>> = pendingRestoreCommandsFlow.asStateFlow()
    val sessions: StateFlow<List<GhostSession>> = sessionsFlow.asStateFlow()
    val logEntries: StateFlow<List<CommandLogEntry>> = logEntriesFlow.asStateFlow()

    fun markOn(snapshot: AppliedSnapshot) {
        val wasOn = isOnFlow.value
        val timestampMs = if (wasOn && isOnTimestampFlow.value != NONE) isOnTimestampFlow.value else clock()
        isOnFlow.value = true
        isOnTimestampFlow.value = timestampMs
        appliedSnapshotFlow.value = snapshot
        store.edit {
            putBoolean(KEY_IS_ON, true)
            putLong(KEY_IS_ON_TIMESTAMP, timestampMs)
            putString(KEY_APPLIED_SNAPSHOT, snapshot.toJson())
        }
        if (!wasOn) openSession(timestampMs)
    }

    fun markOff(pendingRestoreCommands: List<String> = emptyList()) {
        isOnFlow.value = false
        isOnTimestampFlow.value = NONE
        appliedSnapshotFlow.value = null
        pendingRestoreCommandsFlow.value = pendingRestoreCommands
        timerFireAtFlow.value = NONE
        restartAdviceFlow.value = RestartAdvice.NONE
        workProfileOwnsModeFlow.value = false
        store.edit {
            putBoolean(KEY_IS_ON, false)
            remove(KEY_WORK_PROFILE_OWNS_MODE)
            putLong(KEY_IS_ON_TIMESTAMP, NONE)
            remove(KEY_APPLIED_SNAPSHOT)
            putPendingRestoreCommands(pendingRestoreCommands)
            putLong(KEY_TIMER_FIRE_AT, NONE)
            remove(KEY_RESTART_HINT)
            remove(KEY_RESTART_HINT_BOOT)
        }
        closeOpenSessions()
    }

    fun setPendingRestoreCommands(commands: List<String>) {
        pendingRestoreCommandsFlow.value = commands
        store.edit { putPendingRestoreCommands(commands) }
    }

    private fun KeyValueStore.Editor.putPendingRestoreCommands(commands: List<String>) {
        if (commands.isEmpty()) {
            remove(KEY_PENDING_RESTORE_COMMANDS)
        } else {
            putString(KEY_PENDING_RESTORE_COMMANDS, JSONArray(commands).toString())
        }
    }

    private fun loadPendingRestoreCommands(): List<String> {
        val json = store.getString(KEY_PENDING_RESTORE_COMMANDS) ?: return emptyList()
        return try {
            val array = JSONArray(json)
            List(array.length()) { array.getString(it) }
        } catch (_: JSONException) {
            emptyList()
        }
    }

    fun getSavedNetworkMask(slot: Int): String? =
        if (slot == 1) savedMaskSlot1Flow.value else savedMaskSlot0Flow.value

    fun setSavedNetworkMask(slot: Int, mask: String?) {
        if (slot == 1) {
            savedMaskSlot1Flow.value = mask
            store.edit { putString(KEY_SAVED_MASK_SLOT_1, mask) }
        } else {
            savedMaskSlot0Flow.value = mask
            store.edit {
                putString(KEY_SAVED_MASK, mask)
                putLong(KEY_SAVED_MASK_TS, if (mask == null) NONE else clock())
            }
        }
    }

    fun setSimSlotMode(mode: SimSlotMode) {
        simSlotModeFlow.value = mode
        store.edit { putString(KEY_SIM_SLOT_MODE, mode.name) }
    }

    fun selectDetectedPresetOnFreshInstall(isFreshInstall: Boolean, detect: () -> String) {
        if (!isFreshInstall || isOnFlow.value || store.getString(KEY_ACTIVE_PRESET_ID) != null) return
        setActivePresetId(detect())
    }

    fun setActivePresetId(presetId: String) {
        activePresetIdFlow.value = presetId
        store.edit { putString(KEY_ACTIVE_PRESET_ID, presetId) }
    }

    fun setNotificationEnabled(value: Boolean) {
        notificationEnabledFlow.value = value
        store.edit { putBoolean(KEY_NOTIFICATION_ENABLED, value) }
    }

    fun saveSchedule(entry: ScheduleEntry): ScheduleEntry {
        val current = schedulesFlow.value
        val saved = if (entry.id == ScheduleEntry.NEW_ID) {
            entry.copy(id = (current.maxOfOrNull { it.id } ?: 0) + 1)
        } else {
            entry
        }
        val updated = if (current.any { it.id == saved.id }) {
            current.map { if (it.id == saved.id) saved else it }
        } else {
            current + saved
        }
        writeSchedules(updated)
        return saved
    }

    fun deleteSchedule(id: Int) {
        writeSchedules(schedulesFlow.value.filterNot { it.id == id })
    }

    fun setAutomationEnabled(enabled: Boolean) {
        automationEnabledFlow.value = enabled
        store.edit { putBoolean(KEY_AUTOMATION_ENABLED, enabled) }
    }

    fun setWorkProfileTriggerEnabled(enabled: Boolean) {
        workProfileTriggerEnabledFlow.value = enabled
        store.edit { putBoolean(KEY_WORK_PROFILE_TRIGGER_ENABLED, enabled) }
    }

    fun setWorkProfileOwnsMode(owns: Boolean) {
        workProfileOwnsModeFlow.value = owns
        store.edit { putBoolean(KEY_WORK_PROFILE_OWNS_MODE, owns) }
    }

    private fun writeSchedules(entries: List<ScheduleEntry>) {
        schedulesFlow.value = entries
        scheduleEnabledFlow.value = hasActiveWindow(entries)
        store.edit { putString(KEY_SCHEDULES, ScheduleEntry.toJson(entries)) }
    }

    private fun hasActiveWindow(entries: List<ScheduleEntry>): Boolean = entries.any { it.enabled && it.isValid }

    private fun loadSchedules(): List<ScheduleEntry> {
        ScheduleEntry.fromJson(store.getString(KEY_SCHEDULES))?.let { return it }
        val legacyStart = store.getInt(KEY_SCHEDULE_START_MINUTE, LEGACY_NOT_SET)
        val legacyEnd = store.getInt(KEY_SCHEDULE_END_MINUTE, LEGACY_NOT_SET)
        if (legacyStart == LEGACY_NOT_SET || legacyEnd == LEGACY_NOT_SET) return emptyList()
        return listOf(
            ScheduleEntry(
                id = 1,
                startMinute = legacyStart,
                endMinute = legacyEnd,
                days = store.getInt(KEY_SCHEDULE_DAYS, ScheduleWindow.ALL_DAYS),
                enabled = store.getBoolean(KEY_SCHEDULE_ENABLED, false)
            )
        )
    }

    fun imsUnboundAtBoot(): Int = store.getInt(KEY_IMS_UNBOUND_AT_BOOT, AppliedSnapshot.BOOT_COUNT_UNKNOWN)

    fun setImsUnboundAtBoot(bootCount: Int) {
        store.edit { putInt(KEY_IMS_UNBOUND_AT_BOOT, bootCount) }
    }

    fun setImsUnbindPolicy(policy: ImsUnbindPolicy) {
        imsUnbindPolicyFlow.value = policy
        store.edit {
            putString(KEY_IMS_UNBIND_POLICY, policy.name)
            remove(KEY_IMS_UNBIND_BLOCKED_LEGACY)
        }
    }

    private fun loadImsUnbindPolicy(): ImsUnbindPolicy =
        ImsUnbindPolicy.fromStorage(store.getString(KEY_IMS_UNBIND_POLICY))
            ?: if (store.getBoolean(KEY_IMS_UNBIND_BLOCKED_LEGACY, false)) ImsUnbindPolicy.ASK else ImsUnbindPolicy.ALLOWED

    fun restartRequestedAtBoot(): Int = store.getInt(KEY_RESTART_REQUESTED_AT_BOOT, AppliedSnapshot.BOOT_COUNT_UNKNOWN)

    fun setRestartRequestedAtBoot(bootCount: Int) {
        store.edit { putInt(KEY_RESTART_REQUESTED_AT_BOOT, bootCount) }
    }

    fun setRestartAdvice(advice: RestartAdvice) {
        restartAdviceFlow.value = advice
        store.edit {
            putString(KEY_RESTART_HINT, advice.hint.name)
            putInt(KEY_RESTART_HINT_BOOT, advice.bootCount)
        }
    }

    fun callsConfirmedBlocked(): Boolean = store.getBoolean(KEY_CALLS_CONFIRMED_BLOCKED, false)

    fun setCallsConfirmedBlocked(confirmed: Boolean) {
        store.edit { putBoolean(KEY_CALLS_CONFIRMED_BLOCKED, confirmed) }
    }

    fun unbindRetried(): Boolean = store.getBoolean(KEY_UNBIND_RETRIED, false)

    fun setUnbindRetried(retried: Boolean) {
        store.edit { putBoolean(KEY_UNBIND_RETRIED, retried) }
    }

    fun setTimerFireAtMs(valueMs: Long) {
        timerFireAtFlow.value = valueMs
        store.edit { putLong(KEY_TIMER_FIRE_AT, valueMs) }
    }

    fun clearTimer() = setTimerFireAtMs(NONE)

    fun appendLog(entry: CommandLogEntry) {
        val clean = entry.copy(
            command = LogSanitizer.sanitize(entry.command),
            stdout = LogSanitizer.sanitize(entry.stdout),
            stderr = LogSanitizer.sanitize(entry.stderr)
        )
        logEntriesFlow.update { current -> (current + clean).takeLast(LOG_CAPACITY) }
    }

    fun clearLog() {
        logEntriesFlow.value = emptyList()
    }

    private fun openSession(startMs: Long) {
        if (sessionsFlow.value.any { it.isOpen }) return
        updateSessions { it + GhostSession(startMs, GhostSession.SESSION_END_OPEN) }
    }

    private fun closeOpenSessions() {
        val nowMs = clock()
        updateSessions { sessions ->
            sessions.map { session -> if (session.isOpen) session.copy(endMs = nowMs) else session }
        }
    }

    private fun updateSessions(transform: (List<GhostSession>) -> List<GhostSession>) {
        synchronized(sessionsLock) {
            val updated = transform(sessionsFlow.value).takeLast(SESSION_CAPACITY)
            sessionsFlow.value = updated
            store.edit { putString(KEY_SESSIONS, sessionsToJson(updated)) }
        }
    }

    private fun loadSessions(): List<GhostSession> {
        val json = store.getString(KEY_SESSIONS) ?: return emptyList()
        return try {
            val array = JSONArray(json)
            List(array.length()) { index ->
                val item = array.getJSONObject(index)
                GhostSession(item.getLong(KEY_START_MS), item.getLong(KEY_END_MS))
            }
        } catch (_: JSONException) {
            emptyList()
        }
    }

    private fun sessionsToJson(sessions: List<GhostSession>): String {
        val array = JSONArray()
        sessions.forEach { session ->
            array.put(JSONObject().put(KEY_START_MS, session.startMs).put(KEY_END_MS, session.endMs))
        }
        return array.toString()
    }

    companion object {
        const val LOG_CAPACITY = 300
        const val PREFS_NAME = "ghost_state"
        const val NONE = 0L

        private const val KEY_IS_ON = "is_on"
        private const val KEY_IS_ON_TIMESTAMP = "is_on_timestamp"
        private const val KEY_NOTIFICATION_ENABLED = "notification_enabled"
        private const val KEY_SAVED_MASK = "saved_mask"
        private const val KEY_SAVED_MASK_SLOT_1 = "saved_mask_slot_1"
        private const val KEY_SAVED_MASK_TS = "saved_mask_ts"
        private const val KEY_SIM_SLOT_MODE = "sim_slot_mode"
        private const val KEY_ACTIVE_PRESET_ID = "active_preset_id"
        private const val KEY_SESSIONS = "sessions"
        private const val KEY_START_MS = "startMs"
        private const val KEY_END_MS = "endMs"
        private const val KEY_SCHEDULE_ENABLED = "schedule_enabled"
        private const val KEY_SCHEDULE_START_MINUTE = "schedule_start_minute"
        private const val KEY_SCHEDULE_END_MINUTE = "schedule_end_minute"
        private const val KEY_SCHEDULE_DAYS = "schedule_days"
        private const val KEY_SCHEDULES = "schedules"
        private const val KEY_AUTOMATION_ENABLED = "automation_enabled"
        private const val KEY_WORK_PROFILE_TRIGGER_ENABLED = "work_profile_trigger_enabled"
        private const val KEY_WORK_PROFILE_OWNS_MODE = "work_profile_owns_mode"
        private const val LEGACY_NOT_SET = -1
        private const val KEY_IMS_UNBOUND_AT_BOOT = "ims_unbound_at_boot"
        private const val KEY_IMS_UNBIND_BLOCKED_LEGACY = "ims_unbind_blocked"
        private const val KEY_IMS_UNBIND_POLICY = "ims_unbind_policy"
        private const val KEY_RESTART_REQUESTED_AT_BOOT = "restart_requested_at_boot"
        private const val KEY_RESTART_HINT = "restart_hint"
        private const val KEY_RESTART_HINT_BOOT = "restart_hint_boot"
        private const val KEY_CALLS_CONFIRMED_BLOCKED = "calls_confirmed_blocked"
        private const val KEY_UNBIND_RETRIED = "ims_unbind_retried"
        private const val KEY_TIMER_FIRE_AT = "timer_fire_at"
        private const val KEY_APPLIED_SNAPSHOT = "applied_snapshot"
        private const val KEY_PENDING_RESTORE_COMMANDS = "pending_restore_commands"

        private const val SESSION_CAPACITY = 500
    }
}
