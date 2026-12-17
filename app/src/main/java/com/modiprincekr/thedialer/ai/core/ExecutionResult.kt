package com.modiprincekr.thedialer.ai.core

import com.modiprincekr.thedialer.ai.OieSuggestedAction

enum class RiskLevel {
    READ,
    CONFIRM_MEDIUM,
    CONFIRM_HIGH
}

enum class AiIntentCategory {
    GREETING,
    MEMORY_TEACH,
    BIRTHDAY,
    DIRECT_ACTION,
    DATA_LOOKUP,
    COMPLEX_OR_OPEN_CHAT
}

enum class DataDomain {
    CALLS,
    CONTACTS,
    SMS,
    FINANCE,
    MEMORY
}

data class ToolCallRequest(
    val toolName: String,
    val args: Map<String, String> = emptyMap(),
    val idempotencyKey: String = "",
    val langTag: String = "en"
)

data class DisambiguationOption(
    val id: String,
    val displayTitle: String,
    val subtitle: String,
    val resolvedNumber: String? = null,
    val resolvedName: String? = null
)

data class PendingConfirmation(
    val id: String,
    val toolRequest: ToolCallRequest,
    val title: String,
    val summary: String,
    val riskLevel: RiskLevel,
    val targetDisplay: String,
    val idempotencyKey: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class ActionHistoryEntry(
    val id: String,
    val toolName: String,
    val summary: String,
    val undoToken: String? = null,
    val executedAt: Long = System.currentTimeMillis()
)

sealed interface ExecutionResult {
    data class Reply(
        val text: String,
        val actions: List<OieSuggestedAction> = emptyList(),
        val modelUsedLabel: String? = null,
        val ramReleasedImmediately: Boolean = false
    ) : ExecutionResult

    data class NeedsClarification(
        val prompt: String,
        val candidates: List<DisambiguationOption>,
        val baseRequest: ToolCallRequest,
        val modelUsedLabel: String? = "Clarification"
    ) : ExecutionResult

    data class NeedsConfirmation(
        val confirmation: PendingConfirmation,
        val modelUsedLabel: String? = "Confirmation Required"
    ) : ExecutionResult

    data class ActionExecuted(
        val text: String,
        val actions: List<OieSuggestedAction> = emptyList(),
        val historyEntry: ActionHistoryEntry? = null,
        val pendingScreenRoute: String? = null,
        val pendingSmsThread: Triple<Long, String, String?>? = null,
        val modelUsedLabel: String? = null,
        val ramReleasedImmediately: Boolean = false
    ) : ExecutionResult

    data class Denied(val reason: String) : ExecutionResult

    data class Error(val message: String) : ExecutionResult
}
