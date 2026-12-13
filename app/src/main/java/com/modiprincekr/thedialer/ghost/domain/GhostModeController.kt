package com.modiprincekr.thedialer.ghost.domain

import com.modiprincekr.thedialer.ghost.data.AppliedSnapshot
import com.modiprincekr.thedialer.ghost.data.BuiltInPresets
import com.modiprincekr.thedialer.ghost.data.CommandLogEntry
import com.modiprincekr.thedialer.ghost.data.GhostStateRepository
import com.modiprincekr.thedialer.ghost.data.ImsUnbindPolicy
import com.modiprincekr.thedialer.ghost.data.Preset
import com.modiprincekr.thedialer.ghost.data.PresetRepository
import com.modiprincekr.thedialer.ghost.data.RestartAdvice
import com.modiprincekr.thedialer.ghost.data.RestartHint
import com.modiprincekr.thedialer.ghost.shell.CommandResult
import com.modiprincekr.thedialer.ghost.shell.ShellExecutor
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex

sealed interface TurnOutcome {
    val results: List<CommandResult>

    data class Success(override val results: List<CommandResult>) : TurnOutcome

    data class Partial(
        override val results: List<CommandResult>,
        val imsStillActive: Boolean = false,
        val volteForcedOn: Boolean = false
    ) : TurnOutcome

    data class Failure(
        val reason: FailureReason,
        override val results: List<CommandResult> = emptyList()
    ) : TurnOutcome
}

enum class FailureReason { BUSY, NOT_READY, NO_PRESET, ALL_COMMANDS_FAILED, PENDING_RESTORE }

data class SlotDiagnostics(
    val slot: Int,
    val networkMask: String?,
    val boundImsPackages: List<String>
) {
    val blocksLegacyVoice: Boolean? get() = networkMask?.let(NetworkMask::blocksLegacyVoice)
}

data class DiagnosticsReport(
    val slots: List<SlotDiagnostics>,
    val disabledImsPackages: List<String>
) {
    val callsLikelyBlocked: Boolean
        get() = slots.isNotEmpty() && slots.all { it.blocksLegacyVoice == true && it.boundImsPackages.isEmpty() }
}

class GhostModeController(
    private val shell: ShellExecutor,
    private val presets: PresetRepository,
    private val state: GhostStateRepository,
    private val bootCount: () -> Int = { AppliedSnapshot.BOOT_COUNT_UNKNOWN },
    private val activeSlots: () -> Set<Int>? = { null },
    private val clock: () -> Long = System::currentTimeMillis,
    private val readyTimeoutMs: Long = DEFAULT_READY_TIMEOUT_MS,
    private val volteSettleMs: Long = DEFAULT_VOLTE_SETTLE_MS
) {

    private val mutex = Mutex()
    private val busyFlow = MutableStateFlow(false)

    val isBusy: StateFlow<Boolean> = busyFlow.asStateFlow()

    suspend fun turnOn(): TurnOutcome = exclusive { applyOn() }

    suspend fun reapply(): TurnOutcome = exclusive { applyOn() }

    suspend fun turnOff(): TurnOutcome = exclusive { applyOff() }

    suspend fun retryRestore(): TurnOutcome = exclusive {
        val pending = state.pendingRestoreCommands.value
        if (pending.isEmpty()) return@exclusive TurnOutcome.Success(emptyList())
        val results = pending.map { execute(it) }
        val failed = pending.zip(results).filterNot { it.second.isSuccess }.map { it.first }
        state.setPendingRestoreCommands(failed)
        if (failed.isEmpty()) TurnOutcome.Success(results) else TurnOutcome.Partial(results)
    }

    fun dismissPendingRestore() {
        val pending = state.pendingRestoreCommands.value
        if (pending.isEmpty()) return
        state.setPendingRestoreCommands(emptyList())
        logNote(pending.joinToString("\n"), NOTE_RESTORE_DISMISSED)
    }

    suspend fun toggle(): TurnOutcome = if (state.isOn.value) turnOff() else turnOn()

    fun needsReapply(): Boolean {
        if (!state.isOn.value) return false
        val applied = state.appliedSnapshot.value?.bootCount ?: return false
        val current = bootCount()
        return applied != AppliedSnapshot.BOOT_COUNT_UNKNOWN &&
            current != AppliedSnapshot.BOOT_COUNT_UNKNOWN &&
            applied != current
    }

    fun restartHint(): RestartHint {
        if (!state.isOn.value) return RestartHint.NONE
        val advice = state.restartAdvice.value
        return if (advice.bootCount == bootCount()) advice.hint else RestartHint.NONE
    }

    suspend fun restartPhone(): Boolean {
        if (!shell.awaitReady(readyTimeoutMs)) return false
        state.setRestartRequestedAtBoot(bootCount())
        val result = execute(RESTART_COMMAND)
        if (!result.isSuccess) state.setRestartRequestedAtBoot(AppliedSnapshot.BOOT_COUNT_UNKNOWN)
        return result.isSuccess
    }

    fun checkRebootWhileUnbound() {
        val unboundAt = state.imsUnboundAtBoot()
        val current = bootCount()
        if (unboundAt == AppliedSnapshot.BOOT_COUNT_UNKNOWN || current == AppliedSnapshot.BOOT_COUNT_UNKNOWN) return
        if (current == unboundAt) return
        state.setImsUnboundAtBoot(AppliedSnapshot.BOOT_COUNT_UNKNOWN)
        if (state.restartRequestedAtBoot() == unboundAt) return
        if (state.imsUnbindPolicy.value != ImsUnbindPolicy.ALLOWED) return
        state.setImsUnbindPolicy(ImsUnbindPolicy.ASK)
        logNote(BuiltInPresets.UNBIND_CARRIER_IMS_COMMAND, NOTE_REBOOTED_WHILE_UNBOUND)
    }

    fun answerRebootQuestion(restartedByUser: Boolean) {
        val policy = when {
            restartedByUser -> ImsUnbindPolicy.ALLOWED
            state.unbindRetried() -> ImsUnbindPolicy.BLOCKED_FOR_GOOD
            else -> ImsUnbindPolicy.BLOCKED
        }
        state.setImsUnbindPolicy(policy)
        val note = when (policy) {
            ImsUnbindPolicy.ALLOWED -> NOTE_USER_RESTARTED
            ImsUnbindPolicy.BLOCKED_FOR_GOOD -> NOTE_IMS_UNBIND_BLOCKED_FOR_GOOD
            else -> NOTE_IMS_UNBIND_BLOCKED
        }
        logNote(BuiltInPresets.UNBIND_CARRIER_IMS_COMMAND, note)
    }

    fun confirmCallsBlocked() {
        state.setCallsConfirmedBlocked(true)
        val advice = state.restartAdvice.value
        if (advice.hint == RestartHint.CHECK_CALLS) state.setRestartAdvice(advice.copy(hint = RestartHint.NONE))
        logNote(BuiltInPresets.UNBIND_CARRIER_IMS_COMMAND, NOTE_CALLS_CONFIRMED)
    }

    fun allowUnbindingAgain() {
        if (state.imsUnbindPolicy.value != ImsUnbindPolicy.BLOCKED) return
        state.setUnbindRetried(true)
        state.setImsUnbindPolicy(ImsUnbindPolicy.ALLOWED)
        logNote(BuiltInPresets.UNBIND_CARRIER_IMS_COMMAND, NOTE_UNBIND_ALLOWED_AGAIN)
    }

    fun selectPreset(presetId: String): Boolean {
        if (state.isOn.value || presets.getPreset(presetId) == null) return false
        state.setActivePresetId(presetId)
        return true
    }

    suspend fun runDiagnostics(): DiagnosticsReport? {
        mutex.lock()
        busyFlow.value = true
        try {
            if (!shell.awaitReady(readyTimeoutMs)) return null
            val slots = state.appliedSnapshot.value?.slots ?: selectedSlots()
            val slotReports = slots.map { slot ->
                val maskResult = execute(forSlot(BuiltInPresets.MASK_CAPTURE_COMMAND, slot))
                SlotDiagnostics(
                    slot = slot,
                    networkMask = if (maskResult.isSuccess) NetworkMask.parse(maskResult.stdout) else null,
                    boundImsPackages = discoverImsPackages(listOf(slot))
                )
            }
            val disabled = listDisabledPackages().filter { IMS_PACKAGE.containsMatchIn(it) }
            DIAGNOSTICS_EXTRA_COMMANDS.forEach { execute(it) }
            return DiagnosticsReport(slotReports, disabled.sorted())
        } finally {
            busyFlow.value = false
            mutex.unlock()
        }
    }

    suspend fun enablePackages(packages: List<String>): TurnOutcome = exclusive {
        val results = packages.map { execute("pm enable $it") }
        outcomeOf(results, changed = results.any { it.isSuccess })
    }

    private suspend fun applyOn(): TurnOutcome {
        val pendingRestore = state.pendingRestoreCommands.value
        if (pendingRestore.isNotEmpty()) {
            logNote(pendingRestore.joinToString("\n"), NOTE_RESTORE_PENDING)
            return TurnOutcome.Failure(FailureReason.PENDING_RESTORE)
        }
        val wasOn = state.isOn.value
        val previous = state.appliedSnapshot.value ?: if (wasOn) legacySnapshot() else null
        val preset = (if (wasOn && previous != null) presets.getPreset(previous.presetId) else null)
            ?: resolveActivePreset()
            ?: return TurnOutcome.Failure(FailureReason.NO_PRESET)
        val slots = if (wasOn && previous != null) previous.slots else selectedSlots()

        captureNetworkMasks(preset, slots, freshCapture = !wasOn)

        val resolvedCommands = resolveImsPackages(expandSlots(preset.onCommands, slots), slots)
        val settingsOriginals = previous?.settingsOriginals.orEmpty().toMutableMap()
        if (!wasOn) captureSettings(resolvedCommands, settingsOriginals)
        val commands = resolvedCommands.map { matchPerModemFormat(it, settingsOriginals) }

        val alreadyDisabled = if (commands.any { PM_DISABLE.matches(it) }) listDisabledPackages() else emptySet()
        val disabledByUs = previous?.disabledPackages.orEmpty().toMutableSet()
        val targetedPackages = mutableSetOf<String>()
        val disabledPackages = mutableSetOf<String>()
        var anyPackageDisabled = false
        val results = commands.map { command ->
            execute(command).also { result ->
                val pkg = PM_DISABLE.matchEntire(command)?.groupValues?.get(1) ?: return@also
                targetedPackages += pkg
                val nowDisabled = result.isSuccess && result.stdout.contains(DISABLED_STATE_MARKER)
                if (nowDisabled || pkg in alreadyDisabled || pkg in disabledByUs) {
                    anyPackageDisabled = true
                    disabledPackages += pkg
                }
                if (nowDisabled && pkg !in alreadyDisabled) disabledByUs += pkg
            }
        }
        val imsStillActive = targetedPackages.isNotEmpty() && !anyPackageDisabled
        if (imsStillActive) logNote(targetedPackages.joinToString(), NOTE_IMS_NOT_DISABLED)
        val changed = results.any { it.isSuccess }
        if (changed) {
            state.markOn(
                AppliedSnapshot(
                    presetId = preset.id,
                    offCommands = preset.offCommands,
                    slots = slots,
                    settingsOriginals = settingsOriginals,
                    disabledPackages = disabledByUs.sorted(),
                    bootCount = bootCount(),
                    appliedAtMs = clock()
                )
            )
        }
        var volteForcedOn = isVolteForcedOn(commands)
        var unbound = false
        if (volteForcedOn && unbindCarrierImsService(slots)) {
            volteForcedOn = false
            unbound = true
        }
        val stoppedByRestart = (volteForcedOn || unbound) &&
            restartedSince(previous) && allStopped(disabledPackages)
        if (stoppedByRestart) {
            logNote(disabledPackages.sorted().joinToString(), NOTE_IMS_NOT_RUNNING)
            volteForcedOn = false
        }
        if (state.isOn.value) {
            val hint = when {
                volteForcedOn -> RestartHint.NEEDED
                unbound && !stoppedByRestart && !state.callsConfirmedBlocked() -> RestartHint.CHECK_CALLS
                else -> RestartHint.NONE
            }
            state.setRestartAdvice(RestartAdvice(hint, bootCount()))
        }
        val outcome = outcomeOf(results, changed)
        return if ((imsStillActive || volteForcedOn) && outcome !is TurnOutcome.Failure) {
            TurnOutcome.Partial(results, imsStillActive, volteForcedOn)
        } else {
            outcome
        }
    }

    private suspend fun unbindCarrierImsService(slots: List<Int>): Boolean {
        checkRebootWhileUnbound()
        when (state.imsUnbindPolicy.value) {
            ImsUnbindPolicy.ALLOWED -> Unit
            ImsUnbindPolicy.ASK -> {
                logNote(BuiltInPresets.UNBIND_CARRIER_IMS_COMMAND, NOTE_IMS_UNBIND_ASK)
                return false
            }
            ImsUnbindPolicy.BLOCKED -> {
                logNote(BuiltInPresets.UNBIND_CARRIER_IMS_COMMAND, NOTE_IMS_UNBIND_BLOCKED)
                return false
            }
            ImsUnbindPolicy.BLOCKED_FOR_GOOD -> {
                logNote(BuiltInPresets.UNBIND_CARRIER_IMS_COMMAND, NOTE_IMS_UNBIND_BLOCKED_FOR_GOOD)
                return false
            }
        }
        val states = slots.map { slot ->
            val carrier = firstLine(forSlot(BuiltInPresets.GET_IMS_SERVICE_CARRIER_COMMAND, slot))
            when {
                carrier == BuiltInPresets.NO_IMS_SERVICE -> true
                carrier != null && PACKAGE_NAME.matches(carrier) -> {
                    state.setImsUnboundAtBoot(bootCount())
                    val result = execute(forSlot(BuiltInPresets.UNBIND_CARRIER_IMS_COMMAND, slot))
                    result.isSuccess && result.stdout.trim() == "true"
                }
                firstLine(forSlot(BuiltInPresets.GET_IMS_SERVICE_DEVICE_COMMAND, slot)) == null -> null
                else -> false
            }
        }
        if (states.none { it == true }) state.setImsUnboundAtBoot(AppliedSnapshot.BOOT_COUNT_UNKNOWN)
        val unbound = states.any { it == true } && states.none { it == false }
        logNote(BuiltInPresets.UNBIND_CARRIER_IMS_COMMAND, if (unbound) NOTE_IMS_UNBOUND else NOTE_IMS_UNBIND_FAILED)
        return unbound
    }

    private fun restartedSince(previous: AppliedSnapshot?): Boolean {
        val appliedAt = previous?.bootCount ?: return false
        val current = bootCount()
        return appliedAt != AppliedSnapshot.BOOT_COUNT_UNKNOWN &&
            current != AppliedSnapshot.BOOT_COUNT_UNKNOWN &&
            appliedAt != current
    }

    private suspend fun allStopped(packages: Collection<String>): Boolean =
        packages.isNotEmpty() && packages.all { pkg ->
            val result = execute("pidof $pkg")
            result.exitCode == 1 && result.stdout.isBlank() && result.stderr.isBlank()
        }

    private suspend fun firstLine(command: String): String? =
        execute(command).stdout.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }

    private suspend fun isVolteForcedOn(commands: List<String>): Boolean {
        val switches = commands.mapNotNull { SETTINGS_PUT.matchEntire(it) }
            .filter { it.groupValues[2].startsWith(BuiltInPresets.SAMSUNG_VOLTE_SWITCH) }
        if (switches.isEmpty()) return false
        delay(volteSettleMs)
        val forced = switches.any { match ->
            val (namespace, key, expected) = match.destructured
            val result = execute("settings get $namespace $key")
            val actual = result.stdout.trim()
            result.isSuccess && actual.isNotEmpty() && actual != expected
        }
        if (forced) logNote(BuiltInPresets.SAMSUNG_VOLTE_SWITCH, NOTE_VOLTE_FORCED)
        return forced
    }

    private suspend fun captureNetworkMasks(preset: Preset, slots: List<Int>, freshCapture: Boolean) {
        val captureCommand = preset.networkMaskCaptureCommand ?: return
        for (slot in slots) {
            val saved = state.getSavedNetworkMask(slot)
            if (!freshCapture && saved != null) continue
            val result = execute(forSlot(captureCommand, slot))
            val captured = if (result.isSuccess) NetworkMask.parse(result.stdout) else null
            val mask = when {
                captured == null -> saved ?: NetworkMask.FALLBACK_ALL.also { logNote(forSlot(captureCommand, slot), NOTE_MASK_FALLBACK) }
                captured == NetworkMask.LTE_ONLY -> saved ?: NetworkMask.FALLBACK_ALL.also { logNote(forSlot(captureCommand, slot), NOTE_MASK_FALLBACK) }
                else -> captured
            }
            state.setSavedNetworkMask(slot, mask)
        }
    }

    private suspend fun captureSettings(commands: List<String>, originals: MutableMap<String, String?>) {
        for (command in commands) {
            val match = SETTINGS_PUT.matchEntire(command) ?: continue
            val (namespace, key) = match.destructured
            val id = "$namespace/$key"
            if (id in originals) continue
            val result = execute("settings get $namespace $key")
            if (!result.isSuccess) continue
            val value = result.stdout.trim().lineSequence().firstOrNull()?.trim().orEmpty()
            if (value.isEmpty()) continue
            if (value == SETTINGS_NULL && SAMSUNG_CALL_SWITCHES.containsMatchIn(key)) continue
            originals[id] = value.takeUnless { it == SETTINGS_NULL }
        }
    }

    private fun matchPerModemFormat(command: String, originals: Map<String, String?>): String {
        val match = SETTINGS_PUT.matchEntire(command) ?: return command
        val (namespace, key, value) = match.destructured
        val modems = originals["$namespace/$key"]?.split(',')?.size ?: return command
        if (modems < 2 || ',' in value) return command
        return "settings put $namespace $key ${List(modems) { value }.joinToString(",")}${match.groupValues[4]}"
    }

    private suspend fun resolveImsPackages(commands: List<String>, slots: List<Int>): List<String> {
        if (commands.none { it.contains(BuiltInPresets.IMS_PACKAGES_PLACEHOLDER) }) return commands
        val discovered = discoverImsPackages(slots)
        val explicit = commands.mapNotNull { PM_DISABLE.matchEntire(it)?.groupValues?.get(1) }.toSet()
        val packages = discovered.filterNot { it in explicit }
        return commands.flatMap { command ->
            if (!command.contains(BuiltInPresets.IMS_PACKAGES_PLACEHOLDER)) {
                listOf(command)
            } else {
                if (discovered.isEmpty()) logNote(command, NOTE_NO_IMS_PACKAGES)
                packages.map { command.replace(BuiltInPresets.IMS_PACKAGES_PLACEHOLDER, it) }
            }
        }
    }

    private suspend fun discoverImsPackages(slots: List<Int>): List<String> =
        slots.flatMap { slot ->
            listOf(BuiltInPresets.GET_IMS_SERVICE_DEVICE_COMMAND, BuiltInPresets.GET_IMS_SERVICE_CARRIER_COMMAND)
                .mapNotNull { base ->
                    val result = execute(forSlot(base, slot))
                    result.stdout.lineSequence().map { it.trim() }
                        .firstOrNull { PACKAGE_NAME.matches(it) }
                        ?.takeIf { result.isSuccess }
                }
        }.distinct()

    private suspend fun applyOff(): TurnOutcome {
        val snapshot = state.appliedSnapshot.value
            ?: legacySnapshot()
            ?: return TurnOutcome.Failure(FailureReason.NO_PRESET)

        checkRebootWhileUnbound()
        val restoreCommands = expandSlots(snapshot.offCommands, snapshot.slots)
        val reEnables = snapshot.disabledPackages
            .filter { pkg -> restoreCommands.none { PM_ENABLE.matchEntire(it)?.groupValues?.get(1) == pkg } }
            .map { pkg -> "pm enable $pkg" }

        val resolved = (reEnables + restoreCommands).map { resolveRestoreCommand(it, snapshot) }
        val results = resolved.map { execute(it) }
        val failed = resolved.zip(results).filterNot { it.second.isSuccess }.map { it.first }
        state.markOff(failed)
        state.setImsUnboundAtBoot(AppliedSnapshot.BOOT_COUNT_UNKNOWN)
        return if (failed.isEmpty()) TurnOutcome.Success(results) else TurnOutcome.Partial(results)
    }

    private suspend fun legacySnapshot(): AppliedSnapshot? {
        val preset = resolveActivePreset() ?: return null
        val explicit = preset.onCommands.mapNotNull { PM_DISABLE.matchEntire(it)?.groupValues?.get(1) }
        val discovered = if (preset.onCommands.any { it.contains(BuiltInPresets.IMS_PACKAGES_PLACEHOLDER) }) {
            listDisabledPackages().filter { IMS_PACKAGE.containsMatchIn(it) }
        } else {
            emptyList()
        }
        return AppliedSnapshot(
            presetId = preset.id,
            offCommands = preset.offCommands,
            slots = selectedSlots(),
            settingsOriginals = emptyMap(),
            disabledPackages = (explicit + discovered).distinct(),
            bootCount = AppliedSnapshot.BOOT_COUNT_UNKNOWN,
            appliedAtMs = 0L
        )
    }

    private fun resolveRestoreCommand(command: String, snapshot: AppliedSnapshot): String {
        SETTINGS_PUT.matchEntire(command)?.let { match ->
            val (namespace, key) = match.destructured
            val id = "$namespace/$key"
            if (id in snapshot.settingsOriginals) {
                val original = snapshot.settingsOriginals[id]
                return if (original == null) "settings delete $namespace $key" else "settings put $namespace $key $original"
            }
        }
        if (command.contains(BuiltInPresets.MASK_PLACEHOLDER)) {
            val slot = SLOT_ARGUMENT.find(command)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            val mask = state.getSavedNetworkMask(slot)
                ?: state.getSavedNetworkMask(0)
                ?: NetworkMask.FALLBACK_ALL.also { logNote(command, NOTE_MASK_FALLBACK) }
            return command.replace(BuiltInPresets.MASK_PLACEHOLDER, mask)
        }
        return command
    }

    private suspend fun exclusive(block: suspend () -> TurnOutcome): TurnOutcome {
        if (!mutex.tryLock()) return TurnOutcome.Failure(FailureReason.BUSY)
        busyFlow.value = true
        try {
            if (!shell.awaitReady(readyTimeoutMs)) return TurnOutcome.Failure(FailureReason.NOT_READY)
            return block()
        } finally {
            busyFlow.value = false
            mutex.unlock()
        }
    }

    private fun selectedSlots(): List<Int> {
        val selected = state.simSlotMode.value.slots
        val active = activeSlots() ?: return selected
        return selected.filter { it in active }.ifEmpty { selected }
    }

    private fun resolveActivePreset(): Preset? =
        presets.getPreset(state.activePresetId.value) ?: presets.getPreset(BuiltInPresets.DEFAULT_ID)

    private suspend fun listDisabledPackages(): Set<String> {
        val result = execute(LIST_DISABLED_PACKAGES_COMMAND) { output ->
            output.lineSequence().filter { IMS_PACKAGE.containsMatchIn(it) }.joinToString("\n")
        }
        if (!result.isSuccess) return emptySet()
        return result.stdout.lineSequence()
            .map { it.trim().removePrefix(PACKAGE_PREFIX) }
            .filter { PACKAGE_NAME.matches(it) }
            .toSet()
    }

    private suspend fun execute(command: String, loggedOutput: (String) -> String = { it }): CommandResult {
        val result = try {
            shell.execute(command)
        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (error: Exception) {
            CommandResult(command, "", error.message ?: error.javaClass.simpleName, EXIT_FAILURE)
        }
        state.appendLog(
            CommandLogEntry(clock(), result.command, loggedOutput(result.stdout), result.stderr, result.exitCode)
        )
        return result
    }

    private fun logNote(command: String, note: String) {
        state.appendLog(CommandLogEntry(clock(), command, note, "", EXIT_NOTE))
    }

    private fun outcomeOf(results: List<CommandResult>, changed: Boolean): TurnOutcome = when {
        !changed -> TurnOutcome.Failure(FailureReason.ALL_COMMANDS_FAILED, results)
        results.all { it.isSuccess } -> TurnOutcome.Success(results)
        else -> TurnOutcome.Partial(results)
    }

    companion object {
        const val DEFAULT_READY_TIMEOUT_MS = 6_000L
        const val DEFAULT_VOLTE_SETTLE_MS = 3_000L
        const val EXIT_NOTE = -2

        const val NOTE_MASK_FALLBACK =
            "Original network mask unavailable — the full set of standard network types will be restored."
        const val NOTE_NO_IMS_PACKAGES = "No bound IMS service found — nothing to disable."
        const val NOTE_VOLTE_FORCED = "The VoLTE switch was turned back on by the system: the carrier requires VoLTE."
        const val NOTE_IMS_NOT_RUNNING =
            "The IMS service is disabled and not running, so VoLTE can't carry calls. No restart needed."
        const val NOTE_IMS_UNBOUND =
            "Experimental: the IMS service was unbound from telephony instead, no restart needed."
        const val NOTE_IMS_UNBIND_FAILED =
            "The IMS service could not be unbound from telephony, so a restart is needed."
        const val NOTE_REBOOTED_WHILE_UNBOUND =
            "The phone restarted while the IMS service was unbound. Confirm whether you restarted it yourself."
        const val NOTE_IMS_UNBIND_ASK =
            "Waiting for confirmation about the last restart, so the IMS service stays bound."
        const val NOTE_RESTORE_PENDING =
            "Not turned on: some settings from the last turn-off still need restoring. Retry or dismiss them."
        const val NOTE_RESTORE_DISMISSED =
            "Dismissed the restore commands that failed. The settings they were meant to put back stay as they are."
        const val NOTE_IMS_UNBIND_BLOCKED =
            "IMS unbinding disabled after an unexpected restart; a restart is used instead."
        const val NOTE_IMS_UNBIND_BLOCKED_FOR_GOOD =
            "IMS unbinding permanently disabled after repeated unexpected restarts."
        const val NOTE_USER_RESTARTED =
            "Confirmed manual restart; Ghost Mode keeps unbinding the IMS service when the carrier forces VoLTE."
        const val NOTE_CALLS_CONFIRMED =
            "Confirmed calls do not come through with IMS unbound."
        const val NOTE_UNBIND_ALLOWED_AGAIN =
            "Re-enabled no-restart IMS unbinding."
        const val RESTART_COMMAND = "svc power reboot"
        const val NOTE_IMS_NOT_DISABLED =
            "None of these IMS packages could be disabled — calls over VoLTE / VoWiFi may still come through."

        private const val EXIT_FAILURE = -1
        private val IMS_PACKAGE = Regex("(^|[.:])ims", RegexOption.IGNORE_CASE)
        private const val SETTINGS_NULL = "null"
        private val SAMSUNG_CALL_SWITCHES =
            Regex("^(${BuiltInPresets.SAMSUNG_VOLTE_SWITCH}|${BuiltInPresets.SAMSUNG_VIDEO_SWITCH})")
        private const val PACKAGE_PREFIX = "package:"
        private const val DISABLED_STATE_MARKER = "disabled"
        private const val LIST_DISABLED_PACKAGES_COMMAND = "pm list packages -d --user 0"

        private val SLOT_MARKER = Regex("(?<=\\s)-s 0(?=\\s|$)")
        private val SLOT_PLACEHOLDER =
            Regex(Regex.escape(BuiltInPresets.SLOT_SUFFIX_PLACEHOLDER) + "|" + Regex.escape(BuiltInPresets.SLOT_NUMBER_PLACEHOLDER))
        private val SLOT_ARGUMENT = Regex("(?<=\\s)-s (\\d+)(?=\\s|$)")
        private val SETTINGS_PUT = Regex("^settings put (global|secure|system) (\\S+) (\\S+)(\\s*\\|\\|\\s*true)?\\s*$")
        private val PM_DISABLE = Regex("^pm disable-user(?: --user \\d+)? ([A-Za-z][\\w.]*)(?:\\s*\\|\\|\\s*true)?\\s*$")
        private val PM_ENABLE = Regex("^pm enable(?: --user \\d+)? ([A-Za-z][\\w.]*)(?:\\s*\\|\\|\\s*true)?\\s*$")
        private val PACKAGE_NAME = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+$")

        private val DIAGNOSTICS_EXTRA_COMMANDS = listOf(
            "for p in ro.product.model ro.build.version.release ro.build.version.sdk ro.build.version.oneui " +
                "ro.build.display.id ro.csc.sales_code gsm.sim.state gsm.network.type gsm.sim.operator.numeric " +
                "gsm.sim.operator.alpha gsm.operator.numeric sys.boot.reason persist.sys.boot.reason.history; " +
                "do echo \"\$p=\$(getprop \$p)\"; done",
            "pm list packages -s --user 0 | grep -i -E \"[.:]ims\"",
            "for p in ${BuiltInPresets.SAMSUNG_IMS_PACKAGE} ${BuiltInPresets.SAMSUNG_IMS_PACKAGE_NEW} " +
                "${BuiltInPresets.QUALCOMM_IMS_PACKAGE} ${BuiltInPresets.MEDIATEK_IMS_PACKAGE}; do " +
                "echo \"\$p: \$(pidof \$p || echo not running)\"; done",
            "dumpsys package ${BuiltInPresets.SAMSUNG_IMS_PACKAGE} | grep -E \"versionName=|pkgFlags=|enabled=\" || true",
            "dumpsys telephony.registry | grep -o -E \"mVoiceRegState=[^,]*|mDataRegState=[^,]*|nrState=[^,]*\" | sort -u",
            "dumpsys phone | grep -i -o -E \"ims[a-z_]*regist[a-z_]*[ ]?[=:][ ]?[a-z0-9_]+\" | sort -u",
            "dumpsys -l | grep -i ims",
            "settings list global | grep -i -E \"^[^=]*(volte|ims|preferred_network|hd_voice)[^=]*=\"",
            "settings list secure | grep -i -E \"^[^=]*(volte|ims)[^=]*=\"",
            "settings list system | grep -i -E \"^[^=]*(volte|ims|voicecall|videocall|wifi_call)[^=]*=\""
        )

        fun expandSlots(commands: List<String>, slots: List<Int>): List<String> =
            commands.flatMap { command ->
                if (SLOT_MARKER.containsMatchIn(command) || SLOT_PLACEHOLDER.containsMatchIn(command)) {
                    slots.map { slot -> forSlot(command, slot) }
                } else {
                    listOf(command)
                }
            }

        fun forSlot(command: String, slot: Int): String = command.replace(SLOT_MARKER, "-s $slot")
            .replace(BuiltInPresets.SLOT_SUFFIX_PLACEHOLDER, if (slot == 0) "" else "${slot + 1}")
            .replace(BuiltInPresets.SLOT_NUMBER_PLACEHOLDER, "${slot + 1}")
    }
}
