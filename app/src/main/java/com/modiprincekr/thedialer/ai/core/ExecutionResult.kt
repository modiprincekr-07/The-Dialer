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
    ACTION_STATUS_QUERY,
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

enum class ActionStatus(val label: String) {
    COMPLETED("Completed"),
    FAILED("Failed"),
    PENDING("Pending"),
    CANCELLED("Cancelled"),
    UNDONE("Undone")
}

enum class ActionCategory(val label: String) {
    CONTACTS("Contacts"),
    SMS("SMS"),
    CALLS("Calls"),
    FINANCE("Finance"),
    PRIVACY("Privacy"),
    SCHEDULE("Schedule"),
    MEMORY("Memory")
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
    val resolvedName: String? = null,
    val resolvedContactId: String? = null
)

data class PendingConfirmation(
    val id: String,
    val toolRequest: ToolCallRequest,
    val title: String,
    val summary: String,
    val riskLevel: RiskLevel,
    val targetDisplay: String,
    val idempotencyKey: String,
    val createdAt: Long = System.currentTimeMillis(),
    val remainingSteps: List<ToolCallRequest> = emptyList(),
    val priorSummaries: List<String> = emptyList(),
    val priorActions: List<OieSuggestedAction> = emptyList(),
    val historyActionId: String? = null
)

data class ActionHistoryEntry(
    val actionId: String,
    val idempotencyKey: String = "",
    val toolName: String,
    val category: ActionCategory = ActionCategory.PRIVACY,
    val title: String = "",
    val redactedSummary: String,
    val status: ActionStatus = ActionStatus.COMPLETED,
    val verificationNote: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val undoPayload: String? = null,
    val undoToken: String? = null
) {
    val id: String get() = actionId
    val summary: String get() = redactedSummary
    val executedAt: Long get() = timestamp
    val undoAvailable: Boolean
        get() = status == ActionStatus.COMPLETED && (!undoPayload.isNullOrBlank() || !undoToken.isNullOrBlank())
}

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
        val remainingSteps: List<ToolCallRequest> = emptyList(),
        val priorSummaries: List<String> = emptyList(),
        val priorActions: List<OieSuggestedAction> = emptyList(),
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
