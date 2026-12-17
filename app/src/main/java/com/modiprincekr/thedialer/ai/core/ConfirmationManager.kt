package com.modiprincekr.thedialer.ai.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Collections
import java.util.UUID

/**
 * Manages explicit user confirmation for `CONFIRM_MEDIUM` and `CONFIRM_HIGH` actions
 * (`place_call`, `send_sms`, `block_number`, `toggle_ghost_mode`, `toggle_setting`)
 * and guarantees idempotent execution so tapping Confirm twice never double-sends or double-dials.
 */
object ConfirmationManager {

    private const val MAX_SEEN_KEYS = 200

    private val _pendingConfirmation = MutableStateFlow<PendingConfirmation?>(null)
    val pendingConfirmation: StateFlow<PendingConfirmation?> = _pendingConfirmation.asStateFlow()

    private val _pendingDisambiguation = MutableStateFlow<ExecutionResult.NeedsClarification?>(null)
    val pendingDisambiguation: StateFlow<ExecutionResult.NeedsClarification?> = _pendingDisambiguation.asStateFlow()

    private val activeConfirmations = LinkedHashMap<String, PendingConfirmation>()
    private val executedIdempotencyKeys: MutableSet<String> = Collections.synchronizedSet(LinkedHashSet())
    private val lock = Any()

    fun enqueueConfirmation(
        request: ToolCallRequest,
        spec: ToolSpec,
        title: String,
        summary: String,
        targetDisplay: String
    ): PendingConfirmation {
        val normalized = ActionValidator.ensureIdempotencyKey(request)
        val confirmation = PendingConfirmation(
            id = "conf_${UUID.randomUUID()}",
            toolRequest = normalized,
            title = title,
            summary = summary,
            riskLevel = spec.riskLevel,
            targetDisplay = targetDisplay,
            idempotencyKey = normalized.idempotencyKey
        )
        synchronized(lock) {
            activeConfirmations[confirmation.id] = confirmation
            _pendingConfirmation.value = confirmation
            _pendingDisambiguation.value = null
        }
        return confirmation
    }

    fun setDisambiguation(clarification: ExecutionResult.NeedsClarification) {
        synchronized(lock) {
            _pendingDisambiguation.value = clarification
        }
    }

    fun clearDisambiguation() {
        synchronized(lock) {
            _pendingDisambiguation.value = null
        }
    }

    fun consumeForExecution(confirmationId: String): PendingConfirmation? {
        synchronized(lock) {
            val item = activeConfirmations.remove(confirmationId) ?: return null
            if (_pendingConfirmation.value?.id == confirmationId) {
                _pendingConfirmation.value = activeConfirmations.values.lastOrNull()
            }
            if (!executedIdempotencyKeys.add(item.idempotencyKey)) {
                return null
            }
            if (executedIdempotencyKeys.size > MAX_SEEN_KEYS) {
                val iter = executedIdempotencyKeys.iterator()
                if (iter.hasNext()) {
                    iter.next()
                    iter.remove()
                }
            }
            return item
        }
    }

    fun cancel(confirmationId: String): PendingConfirmation? {
        synchronized(lock) {
            val removed = activeConfirmations.remove(confirmationId)
            if (_pendingConfirmation.value?.id == confirmationId) {
                _pendingConfirmation.value = activeConfirmations.values.lastOrNull()
            }
            return removed
        }
    }

    fun clearAll() {
        synchronized(lock) {
            activeConfirmations.clear()
            _pendingConfirmation.value = null
            _pendingDisambiguation.value = null
        }
    }
}
