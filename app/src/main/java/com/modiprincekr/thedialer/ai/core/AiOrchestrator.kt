package com.modiprincekr.thedialer.ai.core

import android.content.Context
import com.modiprincekr.thedialer.ai.OieAiActionEngine
import com.modiprincekr.thedialer.ai.OieSuggestedAction
import com.modiprincekr.thedialer.ai.engines.MemoryEngine
import com.modiprincekr.thedialer.ai.inference.InferenceSession
import com.modiprincekr.thedialer.ai.inference.ModelSelector
import com.modiprincekr.thedialer.ai.inference.PromptBuilder
import com.modiprincekr.thedialer.ai.memory.ConversationMemory
import com.modiprincekr.thedialer.ai.memory.MemoryCategory
import com.modiprincekr.thedialer.ai.memory.MemoryRepository
import com.modiprincekr.thedialer.ai.security.HiddenContactGuard

/**
 * Single unified orchestrator for Oie Ai supporting multi-step sequential & batched plans,
 * interactive ambiguity resolution, risk-gated confirmations, post-execution verification,
 * persistent Action History, and turn-scoped LLM warm execution.
 */
object AiOrchestrator {

    suspend fun handleUserQuery(
        context: Context,
        rawQuery: String,
        shortTermTurns: List<Pair<Boolean, String>> = emptyList(),
        onStreamToken: ((String) -> Unit)? = null
    ): ExecutionResult {
        val appCtx = context.applicationContext
        val query = rawQuery.trim()
        if (query.isBlank()) {
            return ExecutionResult.Error("Please enter a request.")
        }

        val langTag = OieAiActionEngine.resolveEffectiveLanguageTag(appCtx, query)
        MemoryEngine.initialize(appCtx)
        ActionHistoryStore.ensureLoaded(appCtx)
        ConversationMemory.recordTurn(
            context = appCtx,
            isUser = true,
            content = query,
            language = langTag
        )

        val decision = IntentRouter.route(query)
        val plan = TaskPlanner.plan(appCtx, query, decision, langTag)

        var llmUsedThisTurn = false
        var llmLabel: String? = null

        try {
            when (plan) {
                is PlanOutcome.DeterministicTools -> {
                    if (plan.requests.isNotEmpty()) {
                        val res = executeStepSequence(
                            appCtx = appCtx,
                            steps = plan.requests,
                            langTag = langTag,
                            modelLabel = null
                        )
                        persistOutcomeToConversation(appCtx, res, langTag)
                        return res
                    }
                }
                is PlanOutcome.LlmToolPlan -> {
                    llmUsedThisTurn = true
                    llmLabel = plan.modelLabel
                    if (!plan.directReply.isNullOrBlank()) {
                        val released = InferenceSession.finishTurn(appCtx)
                        val res = ExecutionResult.Reply(
                            text = plan.directReply,
                            modelUsedLabel = plan.modelLabel,
                            ramReleasedImmediately = released
                        )
                        persistOutcomeToConversation(appCtx, res, langTag)
                        return res
                    }
                    if (plan.requests.isNotEmpty()) {
                        val rawRes = executeStepSequence(
                            appCtx = appCtx,
                            steps = plan.requests,
                            langTag = langTag,
                            modelLabel = plan.modelLabel
                        )
                        val released = InferenceSession.finishTurn(appCtx)
                        val res = attachRamReleased(rawRes, released)
                        persistOutcomeToConversation(appCtx, res, langTag)
                        return res
                    }
                }
                is PlanOutcome.ConversationalFallback -> Unit
            }

            // Greetings & Open-Ended Conversational Response
            val isGreeting = decision.category == AiIntentCategory.GREETING
            val userNameMemory = MemoryRepository.memories.value
                .firstOrNull { it.category == MemoryCategory.PREFERENCE && it.subject.equals("User Name", ignoreCase = true) }
                ?.content

            val fallbackReply = if (isGreeting) {
                OieAiActionEngine.buildGreetingFallbackReply(langTag, userNameMemory)
            } else {
                when (langTag) {
                    "hi" -> "मैं आपकी मदद करने के लिए तैयार हूँ! आप मुझसे कॉल लॉग, UPI खर्च, रिचार्ज, जन्मदिन, या कोई ऐप एक्शन पूछ सकते हैं।"
                    "hinglish" -> "Main aapki madad ke liye ready hoon! Aap calls, UPI spend, recharge validity, birthdays ya koi bhi action pooch sakte hain."
                    else -> "I'm ready to help! Ask me about your calls, UPI spend, recharge history, birthdays, or ask me to take an action."
                }
            }

            val candidate = ModelSelector.selectConversationalModel(appCtx)
            if (candidate != null && ModelSelector.canRunNativeInference(appCtx, candidate)) {
                val memContext = MemoryEngine.buildPromptContextSuspend(appCtx, query, maxItems = 8)
                val sysPrompt = PromptBuilder.buildConversationalSystemPrompt(langTag, memContext)
                val dbTurns = if (shortTermTurns.isNotEmpty()) shortTermTurns else ConversationMemory.getRecentContextTurns(appCtx, 6)
                val (llmRes, released) = InferenceSession.completeFinalStep(
                    context = appCtx,
                    candidate = candidate,
                    systemPrompt = sysPrompt,
                    userInput = query,
                    shortTermTurns = dbTurns,
                    onToken = onStreamToken
                )
                val replyText = llmRes.getOrNull()?.takeIf { it.isNotBlank() }
                if (replyText != null) {
                    val res = ExecutionResult.Reply(
                        text = replyText,
                        modelUsedLabel = candidate.label,
                        ramReleasedImmediately = released
                    )
                    persistOutcomeToConversation(appCtx, res, langTag)
                    return res
                }
                val releasedAfterFail = if (llmUsedThisTurn) InferenceSession.finishTurn(appCtx) else released
                val res = ExecutionResult.Reply(
                    text = fallbackReply,
                    modelUsedLabel = if (isGreeting) "Friendly Assistant" else "Grounded Engine",
                    ramReleasedImmediately = releasedAfterFail
                )
                persistOutcomeToConversation(appCtx, res, langTag)
                return res
            }

            val releasedAtEnd = if (llmUsedThisTurn) InferenceSession.finishTurn(appCtx) else false
            val res = ExecutionResult.Reply(
                text = fallbackReply,
                modelUsedLabel = if (isGreeting) "Friendly Assistant" else llmLabel ?: "Grounded Engine",
                ramReleasedImmediately = releasedAtEnd
            )
            persistOutcomeToConversation(appCtx, res, langTag)
            return res
        } catch (_: Throwable) {
            if (llmUsedThisTurn) {
                runCatching { InferenceSession.finishTurn(appCtx) }
            }
            return ExecutionResult.Error("Something went wrong while handling that request.")
        }
    }

    suspend fun confirmPendingAction(context: Context, confirmationId: String): ExecutionResult {
        val appCtx = context.applicationContext
        val pending = ConfirmationManager.consumeForExecution(confirmationId)
            ?: return ExecutionResult.Denied("Confirmation expired or already executed.")

        val stepRes = ToolExecutor.execute(
            context = appCtx,
            request = pending.toolRequest,
            modelLabel = "Confirmed Action",
            existingPendingHistoryId = pending.historyActionId
        )

        val (stepText, stepActions, navRoute, smsThread) = extractSummaryAndMeta(stepRes)
        val combinedSummaries = pending.priorSummaries + listOfNotNull(stepText.takeIf { it.isNotBlank() })
        val combinedActions = (pending.priorActions + stepActions).distinctBy { "${it.type}_${it.label}" }

        if (pending.remainingSteps.isNotEmpty() && stepRes !is ExecutionResult.Denied) {
            val langTag = pending.toolRequest.langTag.ifBlank { OieAiActionEngine.resolveEffectiveLanguageTag(appCtx) }
            val nextRes = executeStepSequence(
                appCtx = appCtx,
                steps = pending.remainingSteps,
                langTag = langTag,
                modelLabel = "Multi-Step Executed",
                initialSummaries = combinedSummaries,
                initialActions = combinedActions
            )
            persistOutcomeToConversation(appCtx, nextRes, langTag)
            return nextRes
        }

        val finalText = combinedSummaries.joinToString("\n\n").ifBlank { stepText }
        val res = when (stepRes) {
            is ExecutionResult.ActionExecuted -> stepRes.copy(
                text = finalText,
                actions = combinedActions,
                pendingScreenRoute = navRoute,
                pendingSmsThread = smsThread
            )
            is ExecutionResult.Error -> ExecutionResult.Error(finalText)
            else -> ExecutionResult.Reply(text = finalText, actions = combinedActions, modelUsedLabel = "Confirmed")
        }
        val langTag = pending.toolRequest.langTag.ifBlank { OieAiActionEngine.resolveEffectiveLanguageTag(appCtx) }
        persistOutcomeToConversation(appCtx, res, langTag)
        return res
    }

    suspend fun cancelPendingAction(context: Context, confirmationId: String, langTag: String): ExecutionResult.Reply {
        val appCtx = context.applicationContext
        val removed = ConfirmationManager.cancel(confirmationId)
        removed?.historyActionId?.let { hid ->
            ActionHistoryStore.updateStatus(
                context = appCtx,
                actionId = hid,
                newStatus = ActionStatus.CANCELLED,
                verificationNote = "Cancelled by user before execution"
            )
        }
        val cancelNote = when (langTag) {
            "hi" -> "कार्रवाई रद्द कर दी गई।"
            "hinglish" -> "Action cancel kar diya gaya."
            else -> "Action cancelled."
        }
        val text = if (removed != null && removed.priorSummaries.isNotEmpty()) {
            (removed.priorSummaries + cancelNote).joinToString("\n\n")
        } else {
            cancelNote
        }
        return ExecutionResult.Reply(
            text = text,
            actions = removed?.priorActions.orEmpty(),
            modelUsedLabel = "Cancelled"
        )
    }

    suspend fun selectDisambiguationOption(
        context: Context,
        option: DisambiguationOption
    ): ExecutionResult {
        val appCtx = context.applicationContext
        val clarification = ConfirmationManager.pendingDisambiguation.value
            ?: return ExecutionResult.Denied("No active selection pending.")
        ConfirmationManager.clearDisambiguation()

        val isInternalMarker = option.resolvedContactId == "TIME_CLARIFY" ||
            option.resolvedContactId?.startsWith("TASK_SELECT:") == true
        if (!isInternalMarker &&
            HiddenContactGuard.isContactNameOrNumberHidden(appCtx, option.resolvedName, option.resolvedNumber)
        ) {
            return ExecutionResult.Denied("This contact is protected by Contacts Hider.")
        }

        val resolutionArgs = when {
            option.resolvedContactId == "TIME_CLARIFY" -> buildMap {
                option.resolvedNumber?.let { put("overrideTriggerMs", it) }
                option.resolvedName?.let { put("overrideHourMinute", it) }
            }
            option.resolvedContactId?.startsWith("TASK_SELECT:") == true -> buildMap {
                put("taskId", option.resolvedContactId.removePrefix("TASK_SELECT:"))
                option.resolvedName?.let { put("resolvedTitle", it) }
            }
            else -> buildMap {
                option.resolvedNumber?.let { put("resolvedNumber", it) }
                option.resolvedName?.let { put("resolvedName", it) }
                option.resolvedContactId?.let { put("resolvedContactId", it) }
            }
        }
        val resolvedFirst = clarification.baseRequest.copy(
            args = clarification.baseRequest.args + resolutionArgs,
            idempotencyKey = ""
        )
        // Propagate contact resolution into any subsequent steps for the same target
        val updatedRemaining = clarification.remainingSteps.map { step ->
            if (step.args["target"].equals(clarification.baseRequest.args["target"], ignoreCase = true)) {
                step.copy(args = step.args + resolutionArgs)
            } else {
                step
            }
        }
        val langTag = resolvedFirst.langTag.ifBlank { OieAiActionEngine.resolveEffectiveLanguageTag(appCtx) }
        val res = executeStepSequence(
            appCtx = appCtx,
            steps = listOf(resolvedFirst) + updatedRemaining,
            langTag = langTag,
            modelLabel = null,
            initialSummaries = clarification.priorSummaries,
            initialActions = clarification.priorActions
        )
        persistOutcomeToConversation(appCtx, res, langTag)
        return res
    }

    suspend fun undoAction(context: Context, undoTokenOrId: String): String {
        val appCtx = context.applicationContext
        ActionHistoryStore.ensureLoaded(appCtx)
        val byId = ActionHistoryStore.entries.value.firstOrNull {
            it.actionId == undoTokenOrId || it.undoToken == undoTokenOrId
        }
        if (byId != null && byId.undoAvailable) {
            return ActionHistoryStore.undoAction(appCtx, byId.actionId).second
        }
        return com.modiprincekr.thedialer.ai.OieAiAgentExecutor.executeUndo(appCtx, undoTokenOrId)
    }

    private suspend fun executeStepSequence(
        appCtx: Context,
        steps: List<ToolCallRequest>,
        langTag: String,
        modelLabel: String?,
        initialSummaries: List<String> = emptyList(),
        initialActions: List<OieSuggestedAction> = emptyList()
    ): ExecutionResult {
        val summaries = initialSummaries.toMutableList()
        val actions = initialActions.toMutableList()
        var lastExecuted: ExecutionResult.ActionExecuted? = null
        var anyFailed = false

        for ((idx, step) in steps.withIndex()) {
            val remaining = if (idx + 1 < steps.size) steps.subList(idx + 1, steps.size) else emptyList()
            when (val outcome = ActionValidator.validate(appCtx, step)) {
                is ValidationOutcome.Invalid -> {
                    anyFailed = true
                    summaries.add(outcome.reason)
                }
                is ValidationOutcome.Ambiguous -> {
                    val clarification = ExecutionResult.NeedsClarification(
                        prompt = outcome.prompt,
                        candidates = outcome.options,
                        baseRequest = outcome.baseRequest,
                        remainingSteps = remaining,
                        priorSummaries = summaries.toList(),
                        priorActions = actions.toList()
                    )
                    ConfirmationManager.setDisambiguation(clarification)
                    return clarification
                }
                is ValidationOutcome.Valid -> {
                    val spec = outcome.spec
                    val normReq = outcome.normalizedRequest
                    if (spec.riskLevel != RiskLevel.READ) {
                        val (title, confirmSummary, targetDisplay) = describeConfirmation(spec, normReq, langTag)
                        val pendingHist = ActionHistoryStore.recordSuspending(
                            context = appCtx,
                            toolName = spec.name,
                            title = title,
                            summary = confirmSummary,
                            status = ActionStatus.PENDING,
                            verificationNote = "Awaiting user confirmation",
                            idempotencyKey = normReq.idempotencyKey
                        )
                        val pending = ConfirmationManager.enqueueConfirmation(
                            request = normReq,
                            spec = spec,
                            title = title,
                            summary = confirmSummary,
                            targetDisplay = targetDisplay,
                            remainingSteps = remaining,
                            priorSummaries = summaries.toList(),
                            priorActions = actions.toList(),
                            historyActionId = pendingHist.actionId
                        )
                        return ExecutionResult.NeedsConfirmation(confirmation = pending)
                    } else {
                        val res = ToolExecutor.execute(appCtx, normReq, modelLabel = modelLabel)
                        when (res) {
                            is ExecutionResult.Reply -> {
                                summaries.add(res.text)
                                actions.addAll(res.actions)
                            }
                            is ExecutionResult.ActionExecuted -> {
                                lastExecuted = res
                                summaries.add(res.text)
                                actions.addAll(res.actions)
                            }
                            is ExecutionResult.Denied -> {
                                anyFailed = true
                                summaries.add(res.reason)
                            }
                            is ExecutionResult.Error -> {
                                anyFailed = true
                                summaries.add(res.message)
                            }
                            is ExecutionResult.NeedsClarification, is ExecutionResult.NeedsConfirmation -> Unit
                        }
                    }
                }
            }
        }

        val combinedText = summaries.filter { it.isNotBlank() }.distinct().joinToString("\n\n")
            .ifBlank { "Done." }
        val distinctActions = actions.distinctBy { "${it.type}_${it.label}" }

        return if (lastExecuted != null && !anyFailed) {
            lastExecuted.copy(
                text = combinedText,
                actions = distinctActions
            )
        } else {
            ExecutionResult.Reply(
                text = combinedText,
                actions = distinctActions,
                modelUsedLabel = modelLabel ?: if (steps.size > 1) "Multi-Step" else "Grounded Engine"
            )
        }
    }

    private suspend fun persistOutcomeToConversation(
        appCtx: Context,
        result: ExecutionResult,
        langTag: String
    ) {
        when (result) {
            is ExecutionResult.Reply -> {
                ConversationMemory.setPendingTaskHint(null)
                ConversationMemory.recordTurn(appCtx, false, result.text, langTag, result.modelUsedLabel)
            }
            is ExecutionResult.ActionExecuted -> {
                ConversationMemory.setPendingTaskHint(null)
                ConversationMemory.recordTurn(
                    appCtx,
                    false,
                    result.text,
                    langTag,
                    result.modelUsedLabel,
                    result.historyEntry?.actionId
                )
            }
            is ExecutionResult.NeedsClarification -> {
                ConversationMemory.setPendingTaskHint(result.prompt)
            }
            is ExecutionResult.NeedsConfirmation -> {
                ConversationMemory.setPendingTaskHint(result.confirmation.summary)
            }
            is ExecutionResult.Denied -> {
                ConversationMemory.recordTurn(appCtx, false, result.reason, langTag, "Blocked")
            }
            is ExecutionResult.Error -> {
                ConversationMemory.recordTurn(appCtx, false, result.message, langTag, "Notice")
            }
        }
    }

    private fun extractSummaryAndMeta(
        res: ExecutionResult
    ): Tuple4<String, List<OieSuggestedAction>, String?, Triple<Long, String, String?>?> = when (res) {
        is ExecutionResult.ActionExecuted -> Tuple4(res.text, res.actions, res.pendingScreenRoute, res.pendingSmsThread)
        is ExecutionResult.Reply -> Tuple4(res.text, res.actions, null, null)
        is ExecutionResult.Denied -> Tuple4(res.reason, emptyList(), null, null)
        is ExecutionResult.Error -> Tuple4(res.message, emptyList(), null, null)
        else -> Tuple4("", emptyList(), null, null)
    }

    private data class Tuple4<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    private fun attachRamReleased(res: ExecutionResult, released: Boolean): ExecutionResult = when (res) {
        is ExecutionResult.Reply -> res.copy(ramReleasedImmediately = released)
        is ExecutionResult.ActionExecuted -> res.copy(ramReleasedImmediately = released)
        else -> res
    }

    private fun describeConfirmation(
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
            "schedule.create" -> {
                val title = request.args["resolvedTitle"].orEmpty().ifBlank { "Reminder" }
                val triggerMs = request.args["resolvedTriggerMs"]?.toLongOrNull() ?: System.currentTimeMillis()
                val rec = request.args["resolvedRecurrence"].orEmpty()
                val timeFmt = java.text.SimpleDateFormat("EEE, MMM d • h:mm a", java.util.Locale.getDefault())
                    .format(java.util.Date(triggerMs))
                val recPart = if (rec.isNotBlank() && rec != "NONE") " ($rec)" else ""
                val isHidden = request.args["isHiddenTarget"] == "true"
                val safeTitle = if (isHidden) "Private Reminder" else title
                Triple(
                    if (spec.riskLevel == RiskLevel.CONFIRM_HIGH) "Confirm Scheduled Action" else "Confirm Reminder",
                    "Schedule \"$safeTitle\" for $timeFmt$recPart?",
                    safeTitle
                )
            }
            "schedule.cancel" -> {
                val title = request.args["resolvedTitle"].orEmpty().ifBlank { "Reminder" }
                Triple("Confirm Cancel Reminder", "Cancel scheduled reminder \"$title\"?", title)
            }
            "schedule.update" -> {
                val title = request.args["resolvedTitle"].orEmpty().ifBlank { "Reminder" }
                Triple("Confirm Reschedule", "Update time for \"$title\"?", title)
            }
            "sms.send", "schedule.sms" -> {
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
            "call.place" -> {
                val isWhatsApp = request.args["channel"].equals("whatsapp", ignoreCase = true)
                val isVideo = request.args["video"].equals("true", ignoreCase = true)
                val kind = when {
                    isWhatsApp && isVideo -> "WhatsApp Video Call"
                    isWhatsApp -> "WhatsApp Call"
                    else -> "Phone Call"
                }
                Triple("Confirm $kind", "Call $display via $kind?", display)
            }
            "contact.create" -> {
                val name = request.args["name"].orEmpty()
                val phone = request.args["phone"].orEmpty()
                Triple("Confirm Create Contact", "Save new contact \"$name\" ($phone)?", "$name • $phone")
            }
            "contact.edit" -> {
                Triple("Confirm Edit Contact", "Save changes to $display?", display)
            }
            "contact.delete" -> {
                Triple("Confirm Delete Contact", "Delete $display from Contacts (Undo backup saved)?", display)
            }
            "privacy.block_number" -> {
                val wantsUnblock = request.args["action"].equals("unblock", ignoreCase = true)
                val verb = if (wantsUnblock) "Unblock" else "Block"
                Triple("Confirm $verb Caller", "$verb ${display.ifBlank { "the most recent caller" }}?", display.ifBlank { "Last Caller" })
            }
            "privacy.toggle_ghost" -> {
                val on = request.args["enabled"].equals("true", ignoreCase = true)
                Triple("Confirm Ghost Mode", "${if (on) "Enable" else "Disable"} Ghost Mode?", "Ghost Mode")
            }
            else -> {
                val setting = request.args["setting"].orEmpty().replace('_', ' ')
                val on = request.args["enabled"].equals("true", ignoreCase = true)
                Triple("Confirm Setting Change", "${if (on) "Enable" else "Disable"} $setting?", setting)
            }
        }
    }
}
