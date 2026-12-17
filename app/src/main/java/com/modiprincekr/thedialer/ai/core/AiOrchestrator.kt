package com.modiprincekr.thedialer.ai.core

import android.content.Context
import com.modiprincekr.thedialer.ai.MemoryCategory
import com.modiprincekr.thedialer.ai.OieAiActionEngine
import com.modiprincekr.thedialer.ai.OieAiAgentExecutor
import com.modiprincekr.thedialer.ai.OieAiMemoryManager
import com.modiprincekr.thedialer.ai.inference.InferenceSession
import com.modiprincekr.thedialer.ai.inference.ModelSelector
import com.modiprincekr.thedialer.ai.inference.PromptBuilder
import com.modiprincekr.thedialer.ai.security.HiddenContactGuard

/**
 * Single unified orchestrator for Oie Ai:
 * `IntentRouter -> TaskPlanner -> ActionValidator -> ConfirmationManager / ToolExecutor -> InferenceSession`
 *
 * Ensures:
 * - Zero greedy contact hijacks on greetings/questions.
 * - Contacts Hider entries remain hidden via [HiddenContactGuard].
 * - Ambiguous contacts trigger Disambiguation UI instead of guessing.
 * - Medium/high-risk mutations (`send_sms`, `place_call`, `toggle_ghost_mode`, `block_number`,
 *   `toggle_setting`) require explicit Confirmation Cards with idempotent execution.
 * - Turn-scoped warm LLM weights across multi-step plans, releasing RAM after the final reply
 *   when Auto-Free RAM is enabled.
 */
object AiOrchestrator {

    suspend fun handleUserQuery(
        context: Context,
        rawQuery: String,
        onStreamToken: ((String) -> Unit)? = null
    ): ExecutionResult {
        val appCtx = context.applicationContext
        val query = rawQuery.trim()
        if (query.isBlank()) {
            return ExecutionResult.Error("Empty prompt")
        }

        val langTag = OieAiActionEngine.resolveEffectiveLanguageTag(appCtx, query)
        OieAiMemoryManager.initialize(appCtx)

        val decision = IntentRouter.route(query)
        val plan = TaskPlanner.plan(appCtx, query, decision, langTag)

        var llmUsedThisTurn = false
        var llmLabel: String? = null

        try {
            when (plan) {
                is PlanOutcome.DeterministicTools -> {
                    val req = plan.requests.firstOrNull()
                    if (req != null) {
                        return validateAndDispatch(appCtx, req, langTag)
                    }
                }
                is PlanOutcome.LlmToolPlan -> {
                    llmUsedThisTurn = true
                    llmLabel = plan.modelLabel
                    if (!plan.directReply.isNullOrBlank()) {
                        val released = InferenceSession.finishTurn(appCtx)
                        return ExecutionResult.Reply(
                            text = plan.directReply,
                            modelUsedLabel = plan.modelLabel,
                            ramReleasedImmediately = released
                        )
                    }
                    val req = plan.requests.firstOrNull()
                    if (req != null) {
                        val execResult = validateAndDispatch(appCtx, req, langTag, modelLabel = plan.modelLabel)
                        val released = InferenceSession.finishTurn(appCtx)
                        return when (execResult) {
                            is ExecutionResult.Reply -> execResult.copy(ramReleasedImmediately = released)
                            is ExecutionResult.ActionExecuted -> execResult.copy(ramReleasedImmediately = released)
                            else -> execResult
                        }
                    }
                }
                is PlanOutcome.ConversationalFallback -> Unit
            }

            // Greetings & Open-Ended Chat -> Downloaded Conversational LLM (or friendly localized fallback)
            val isGreeting = decision.category == AiIntentCategory.GREETING
            val userNameMemory = OieAiMemoryManager.memories.value
                .firstOrNull { it.category == MemoryCategory.PREFERENCE && it.subject.equals("User Name", ignoreCase = true) }
                ?.value

            val fallbackReply = if (isGreeting) {
                OieAiActionEngine.buildGreetingFallbackReply(langTag, userNameMemory)
            } else {
                when (langTag) {
                    "hi" -> "मैं आपकी मदद करने के लिए तैयार हूँ! आप मुझसे कॉल लॉग, UPI खर्च, जन्मदिन, या कोई ऐप एक्शन पूछ सकते हैं।"
                    "hinglish" -> "Main aapki madad ke liye ready hoon! Aap calls, UPI spend, birthdays ya koi bhi action pooch sakte hain."
                    else -> "I'm ready to help! Ask me about your calls, UPI spend, birthdays, teach me things to remember, or ask me to take an action."
                }
            }

            val candidate = ModelSelector.selectConversationalModel(appCtx)
            if (candidate != null && ModelSelector.canRunNativeInference(appCtx, candidate)) {
                val memContext = OieAiMemoryManager.buildPromptMemoryContext(appCtx, query, maxItems = 8)
                val sysPrompt = PromptBuilder.buildConversationalSystemPrompt(langTag, memContext)
                val (llmRes, released) = InferenceSession.completeFinalStep(
                    context = appCtx,
                    candidate = candidate,
                    systemPrompt = sysPrompt,
                    userInput = query,
                    onToken = onStreamToken
                )
                val replyText = llmRes.getOrNull()?.takeIf { it.isNotBlank() }
                if (replyText != null) {
                    return ExecutionResult.Reply(
                        text = replyText,
                        modelUsedLabel = candidate.label,
                        ramReleasedImmediately = released
                    )
                }
                // Ensure weights/sessions are released cleanly on error too
                val releasedAfterFail = if (llmUsedThisTurn) InferenceSession.finishTurn(appCtx) else released
                return ExecutionResult.Reply(
                    text = fallbackReply,
                    modelUsedLabel = if (isGreeting) "Friendly Assistant" else "Grounded Engine",
                    ramReleasedImmediately = releasedAfterFail
                )
            }

            val releasedAtEnd = if (llmUsedThisTurn) InferenceSession.finishTurn(appCtx) else false
            return ExecutionResult.Reply(
                text = fallbackReply,
                modelUsedLabel = if (isGreeting) "Friendly Assistant" else llmLabel ?: "Grounded Engine",
                ramReleasedImmediately = releasedAtEnd
            )
        } catch (t: Throwable) {
            if (llmUsedThisTurn) {
                runCatching { InferenceSession.finishTurn(appCtx) }
            }
            return ExecutionResult.Error(t.message ?: "Unexpected orchestrator error")
        }
    }

    suspend fun confirmPendingAction(context: Context, confirmationId: String): ExecutionResult {
        val pending = ConfirmationManager.consumeForExecution(confirmationId)
            ?: return ExecutionResult.Denied("Confirmation expired or already executed.")
        return ToolExecutor.execute(context.applicationContext, pending.toolRequest, modelLabel = "Confirmed Action")
    }

    fun cancelPendingAction(confirmationId: String, langTag: String): ExecutionResult.Reply {
        ConfirmationManager.cancel(confirmationId)
        val msg = when (langTag) {
            "hi" -> "कार्य रद्द कर दिया गया।"
            "hinglish" -> "Action cancel kar diya gaya."
            else -> "Action cancelled."
        }
        return ExecutionResult.Reply(text = msg, modelUsedLabel = "Cancelled")
    }

    suspend fun selectDisambiguationOption(
        context: Context,
        option: DisambiguationOption
    ): ExecutionResult {
        val appCtx = context.applicationContext
        val clarification = ConfirmationManager.pendingDisambiguation.value
            ?: return ExecutionResult.Denied("No active selection pending.")
        ConfirmationManager.clearDisambiguation()

        if (HiddenContactGuard.isContactNameOrNumberHidden(appCtx, option.resolvedName, option.resolvedNumber)) {
            return ExecutionResult.Denied("This contact is protected by Contacts Hider.")
        }

        val updatedArgs = clarification.baseRequest.args + mapOf(
            "resolvedNumber" to (option.resolvedNumber ?: ""),
            "resolvedName" to (option.resolvedName ?: option.displayTitle)
        )
        val resolvedReq = clarification.baseRequest.copy(args = updatedArgs, idempotencyKey = "")
        val langTag = resolvedReq.langTag.ifBlank { OieAiActionEngine.resolveEffectiveLanguageTag(appCtx) }
        return validateAndDispatch(appCtx, resolvedReq, langTag)
    }

    suspend fun undoAction(context: Context, undoToken: String): String {
        return OieAiAgentExecutor.executeUndo(context.applicationContext, undoToken)
    }

    private suspend fun validateAndDispatch(
        appCtx: Context,
        request: ToolCallRequest,
        langTag: String,
        modelLabel: String? = null
    ): ExecutionResult {
        return when (val outcome = ActionValidator.validate(appCtx, request)) {
            is ValidationOutcome.Invalid -> ExecutionResult.Denied(outcome.reason)
            is ValidationOutcome.Ambiguous -> {
                val clarification = ExecutionResult.NeedsClarification(
                    prompt = outcome.prompt,
                    candidates = outcome.options,
                    baseRequest = outcome.baseRequest
                )
                ConfirmationManager.setDisambiguation(clarification)
                clarification
            }
            is ValidationOutcome.Valid -> {
                val spec = outcome.spec
                val normReq = outcome.normalizedRequest
                if (spec.riskLevel != RiskLevel.READ) {
                    val (title, summary, targetDisplay) = describeConfirmation(appCtx, spec, normReq, langTag)
                    val pending = ConfirmationManager.enqueueConfirmation(
                        request = normReq,
                        spec = spec,
                        title = title,
                        summary = summary,
                        targetDisplay = targetDisplay
                    )
                    ExecutionResult.NeedsConfirmation(confirmation = pending)
                } else {
                    ToolExecutor.execute(appCtx, normReq, modelLabel = modelLabel)
                }
            }
        }
    }

    private fun describeConfirmation(
        context: Context,
        spec: ToolSpec,
        request: ToolCallRequest,
        langTag: String
    ): Triple<String, String, String> {
        val targetName = request.args["resolvedName"]?.ifBlank { request.args["target"].orEmpty() }.orEmpty()
        val targetNum = request.args["resolvedNumber"].orEmpty()
        val display = listOfNotNull(targetName.takeIf { it.isNotBlank() }, targetNum.takeIf { it.isNotBlank() })
            .distinct()
            .joinToString(" • ")

        return when (spec.name) {
            "send_sms" -> {
                val msgBody = request.args["message"].orEmpty()
                val title = when (langTag) {
                    "hi" -> "SMS भेजने की पुष्टि करें"
                    "hinglish" -> "SMS bhejne ki confirmation"
                    else -> "Confirm SMS Action"
                }
                val summary = if (msgBody.isNotBlank()) {
                    "Send to $display: \"$msgBody\""
                } else {
                    "Open SMS thread with $display"
                }
                Triple(title, summary, display)
            }
            "place_call" -> {
                val isWhatsApp = request.args["channel"].equals("whatsapp", ignoreCase = true)
                val isVideo = request.args["video"].equals("true", ignoreCase = true)
                val kind = when {
                    isWhatsApp && isVideo -> "WhatsApp Video Call"
                    isWhatsApp -> "WhatsApp Call"
                    else -> "Phone Call"
                }
                Triple("Confirm $kind", "Call $display via $kind?", display)
            }
            "block_number" -> {
                val wantsUnblock = request.args["action"].equals("unblock", ignoreCase = true)
                val verb = if (wantsUnblock) "Unblock" else "Block"
                Triple("Confirm $verb Caller", "$verb the most recent caller number?", "Last Caller")
            }
            "toggle_ghost_mode" -> {
                val on = request.args["enabled"].equals("true", ignoreCase = true)
                val verb = if (on) "Enable" else "Disable"
                Triple("Confirm Ghost Mode", "$verb Ghost Mode network/SIM masking?", "Ghost Mode")
            }
            else -> {
                val setting = request.args["setting"].orEmpty().replace('_', ' ')
                val on = request.args["enabled"].equals("true", ignoreCase = true)
                Triple("Confirm Setting Change", "${if (on) "Enable" else "Disable"} $setting?", setting)
            }
        }
    }
}
