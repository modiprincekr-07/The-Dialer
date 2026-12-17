package com.modiprincekr.thedialer.ai.core

import android.content.Context
import com.modiprincekr.thedialer.ai.OieAiActionEngine
import com.modiprincekr.thedialer.ai.engines.CallEngine
import com.modiprincekr.thedialer.ai.engines.ContactEngine
import com.modiprincekr.thedialer.ai.engines.ScheduleEngine
import com.modiprincekr.thedialer.ai.scheduling.ParsedScheduleResult
import com.modiprincekr.thedialer.ai.scheduling.ScheduledTaskRepository
import com.modiprincekr.thedialer.ai.scheduling.ScheduledTaskStatus
import com.modiprincekr.thedialer.ai.scheduling.ScheduledTaskType
import com.modiprincekr.thedialer.ai.security.HiddenContactGuard
import java.security.MessageDigest
import java.util.Locale

sealed interface ValidationOutcome {
    data class Valid(
        val spec: ToolSpec,
        val normalizedRequest: ToolCallRequest
    ) : ValidationOutcome

    data class Ambiguous(
        val spec: ToolSpec,
        val prompt: String,
        val options: List<DisambiguationOption>,
        val baseRequest: ToolCallRequest
    ) : ValidationOutcome

    data class Invalid(val reason: String) : ValidationOutcome
}

/**
 * Validates every [ToolCallRequest] against [ToolRegistry], runtime permissions,
 * [HiddenContactGuard], and multi-candidate ambiguity using [ContactEngine] + [CallEngine].
 */
object ActionValidator {

    fun validate(context: Context, request: ToolCallRequest): ValidationOutcome {
        val appCtx = context.applicationContext
        val spec = ToolRegistry.find(request.toolName)
            ?: return ValidationOutcome.Invalid("Requested action is unavailable.")

        val canonicalRequest = request.copy(toolName = spec.name)

        PermissionManager.checkToolRequirement(appCtx, spec.name)?.let { permError ->
            return ValidationOutcome.Invalid(permError)
        }

        // Block unauthorized natural-language probes targeting hidden contacts (except internal TIME_CLARIFY markers)
        val resolvedIdHint = canonicalRequest.args["resolvedContactId"].orEmpty()
        val targetArg = canonicalRequest.args["target"].orEmpty().ifBlank { canonicalRequest.args["query"].orEmpty() }
        if (resolvedIdHint != "TIME_CLARIFY" &&
            canonicalRequest.toolName != "schedule.create" &&
            targetArg.isNotBlank() &&
            HiddenContactGuard.isContactNameOrNumberHidden(appCtx, displayName = targetArg, phoneNumber = targetArg)
        ) {
            return ValidationOutcome.Invalid(
                "This contact is protected by Contacts Hider. Unlock Hidden Contacts first to access it."
            )
        }

        return when (spec.name) {
            "schedule.create" -> validateScheduleCreate(appCtx, spec, canonicalRequest)
            "schedule.cancel", "schedule.complete", "schedule.update" -> validateScheduleLookup(appCtx, spec, canonicalRequest)
            "call.place" -> validateTargetAction(appCtx, spec, canonicalRequest, actionLabel = "call", allowNoNumber = false)
            "sms.send", "schedule.sms" -> validateTargetAction(appCtx, spec, canonicalRequest, actionLabel = "message", allowNoNumber = false)
            "contact.edit", "contact.delete" -> validateTargetAction(appCtx, spec, canonicalRequest, actionLabel = "update", allowNoNumber = true)
            "call.history", "sms.conversation" -> {
                // Disambiguate when a contact target was provided and multiple contacts match
                val target = canonicalRequest.args["target"].orEmpty().trim()
                if (target.isBlank() || canonicalRequest.args["resolvedNumber"].orEmpty().isNotBlank()) {
                    ValidationOutcome.Valid(spec, ensureIdempotencyKey(canonicalRequest))
                } else {
                    val parsed = ContactEngine.parseTargetWithHint(target)
                    val candidates = ContactEngine.search(appCtx, target, limit = 5)
                    val exact = candidates.filter { c ->
                        c.name.trim().equals(parsed.primary, ignoreCase = true) ||
                            (!parsed.hint.isNullOrBlank() && c.name.trim().equals(parsed.hint, ignoreCase = true)) ||
                            (!parsed.hint.isNullOrBlank() &&
                                c.name.contains(parsed.primary, ignoreCase = true) &&
                                c.name.contains(parsed.hint, ignoreCase = true))
                    }
                    val effective = if (exact.size == 1) exact else candidates
                    if (effective.size > 1) {
                        val options = effective.take(4).map { c ->
                            val num = c.phoneNumbers.firstOrNull().orEmpty()
                            DisambiguationOption(
                                id = c.id,
                                displayTitle = c.name,
                                subtitle = num.ifBlank { "Saved contact" },
                                resolvedNumber = num.takeIf { it.isNotBlank() },
                                resolvedName = c.name,
                                resolvedContactId = c.id
                            )
                        }
                        ValidationOutcome.Ambiguous(
                            spec = spec,
                            prompt = "Multiple contacts match \"$target\". Which one do you mean?",
                            options = options,
                            baseRequest = canonicalRequest
                        )
                    } else if (effective.size == 1) {
                        val c = effective.first()
                        val enriched = canonicalRequest.copy(
                            args = canonicalRequest.args + mapOf(
                                "resolvedName" to c.name,
                                "resolvedNumber" to c.phoneNumbers.firstOrNull().orEmpty(),
                                "resolvedContactId" to c.id
                            )
                        )
                        ValidationOutcome.Valid(spec, ensureIdempotencyKey(enriched))
                    } else {
                        ValidationOutcome.Valid(spec, ensureIdempotencyKey(canonicalRequest))
                    }
                }
            }
            "contact.create" -> {
                val name = canonicalRequest.args["name"].orEmpty().trim()
                val phone = canonicalRequest.args["phone"].orEmpty().trim()
                if (name.isBlank() || phone.isBlank()) {
                    return ValidationOutcome.Invalid("Please provide both a contact name and phone number.")
                }
                ValidationOutcome.Valid(spec, ensureIdempotencyKey(canonicalRequest))
            }
            "contact.search" -> {
                val rawQ = canonicalRequest.args["query"].orEmpty().trim()
                val meaningfulTokens = rawQ.lowercase(Locale.ROOT)
                    .split(Regex("[^a-z0-9\\u0900-\\u097F]+"))
                    .filter { it.length >= 2 && it !in OieAiActionEngine.HINGLISH_AND_QUESTION_STOPWORDS }
                if (meaningfulTokens.isEmpty()) {
                    return ValidationOutcome.Invalid(
                        "Please specify a contact name or phone number to look up."
                    )
                }
                val cleanQuery = meaningfulTokens.joinToString(" ")
                ValidationOutcome.Valid(spec, ensureIdempotencyKey(canonicalRequest.copy(args = canonicalRequest.args + ("query" to cleanQuery))))
            }
            "privacy.toggle_ghost" -> {
                val enabled = canonicalRequest.args["enabled"]
                if (enabled != "true" && enabled != "false") {
                    return ValidationOutcome.Invalid("Specify whether to turn Ghost Mode ON or OFF.")
                }
                ValidationOutcome.Valid(spec, ensureIdempotencyKey(canonicalRequest))
            }
            "save_note" -> {
                if (canonicalRequest.args["body"].orEmpty().isBlank()) {
                    return ValidationOutcome.Invalid("Note content cannot be empty.")
                }
                ValidationOutcome.Valid(spec, ensureIdempotencyKey(canonicalRequest))
            }
            else -> ValidationOutcome.Valid(spec, ensureIdempotencyKey(canonicalRequest))
        }
    }

    private fun validateScheduleCreate(
        context: Context,
        spec: ToolSpec,
        request: ToolCallRequest
    ): ValidationOutcome {
        val rawQuery = request.args["rawQuery"].orEmpty().trim()
        if (rawQuery.isBlank()) {
            return ValidationOutcome.Invalid("Please tell me what and when to remind you.")
        }

        val overrideTriggerMs = request.args["overrideTriggerMs"]?.toLongOrNull()
        val parsed = ScheduleEngine.parseNaturalSchedule(context, rawQuery, request.langTag)

        val draft = when (parsed) {
            is ParsedScheduleResult.MissingTaskTitle -> return ValidationOutcome.Invalid(parsed.question)
            is ParsedScheduleResult.NeedsClarification -> {
                if (overrideTriggerMs != null) {
                    val hm = request.args["overrideHourMinute"].orEmpty().split(":")
                    val h = hm.getOrNull(0)?.toIntOrNull() ?: parsed.partialDraft.localHour
                    val m = hm.getOrNull(1)?.toIntOrNull() ?: parsed.partialDraft.localMinute
                    parsed.partialDraft.copy(
                        triggerAtMillis = overrideTriggerMs,
                        localHour = h,
                        localMinute = m
                    )
                } else {
                    val options = parsed.options.map { opt ->
                        DisambiguationOption(
                            id = "time_${opt.triggerAtMillis}",
                            displayTitle = opt.label,
                            subtitle = parsed.partialDraft.title,
                            resolvedNumber = opt.triggerAtMillis.toString(),
                            resolvedName = "${opt.localHour}:${opt.localMinute}",
                            resolvedContactId = "TIME_CLARIFY"
                        )
                    }
                    return ValidationOutcome.Ambiguous(
                        spec = spec,
                        prompt = parsed.question,
                        options = options,
                        baseRequest = request
                    )
                }
            }
            is ParsedScheduleResult.Success -> parsed.draft
        }

        val updatedArgs = LinkedHashMap(request.args).apply {
            put("resolvedTitle", draft.title)
            put("resolvedTaskType", draft.taskType.name)
            put("resolvedTriggerMs", (overrideTriggerMs ?: draft.triggerAtMillis ?: System.currentTimeMillis()).toString())
            put("resolvedRecurrence", draft.recurrence.name)
        }

        // If external contact target exists (Call/SMS reminder) and contact isn't resolved yet, resolve via ContactEngine
        val targetHint = draft.targetHint
        if (!targetHint.isNullOrBlank() && updatedArgs["resolvedNumber"].isNullOrBlank() && updatedArgs["resolvedContactId"].isNullOrBlank()) {
            val isHidden = HiddenContactGuard.isContactNameOrNumberHidden(context, displayName = targetHint, phoneNumber = targetHint)
            if (isHidden) {
                // Allow privacy-safe "Private Reminder" without surfacing hidden details in chat/lockscreen
                updatedArgs["resolvedName"] = targetHint
                updatedArgs["isHiddenTarget"] = "true"
            } else {
                val candidates = ContactEngine.search(context, targetHint, limit = 5)
                    .filter { it.phoneNumbers.isNotEmpty() }
                if (candidates.size > 1) {
                    val options = candidates.take(4).map { c ->
                        val num = c.phoneNumbers.firstOrNull().orEmpty()
                        DisambiguationOption(
                            id = c.id,
                            displayTitle = c.name,
                            subtitle = num,
                            resolvedNumber = num,
                            resolvedName = c.name,
                            resolvedContactId = c.id
                        )
                    }
                    return ValidationOutcome.Ambiguous(
                        spec = spec,
                        prompt = "Multiple contacts match \"$targetHint\". Which one should this reminder link to?",
                        options = options,
                        baseRequest = request.copy(args = updatedArgs)
                    )
                } else if (candidates.size == 1) {
                    val c = candidates.first()
                    updatedArgs["resolvedName"] = c.name
                    updatedArgs["resolvedNumber"] = c.phoneNumbers.firstOrNull().orEmpty()
                    updatedArgs["resolvedContactId"] = c.id
                }
            }
        }

        val escalatedRisk = if (draft.taskType == ScheduledTaskType.CALL_REMINDER ||
            draft.taskType == ScheduledTaskType.SCHEDULED_SMS_CONFIRMED
        ) RiskLevel.CONFIRM_HIGH else spec.riskLevel

        return ValidationOutcome.Valid(
            spec = spec.copy(riskLevel = escalatedRisk),
            normalizedRequest = ensureIdempotencyKey(request.copy(args = updatedArgs))
        )
    }

    private fun validateScheduleLookup(
        context: Context,
        spec: ToolSpec,
        request: ToolCallRequest
    ): ValidationOutcome {
        val explicitId = request.args["taskId"].orEmpty().trim()
        if (explicitId.isNotBlank()) {
            return ValidationOutcome.Valid(spec, ensureIdempotencyKey(request))
        }
        val active = ScheduledTaskRepository.tasks.value.filter {
            it.statusEnum() in setOf(
                ScheduledTaskStatus.SCHEDULED,
                ScheduledTaskStatus.SNOOZED,
                ScheduledTaskStatus.MISSED
            )
        }
        if (active.isEmpty()) {
            return ValidationOutcome.Invalid("You have no active scheduled reminders right now.")
        }
        val q = request.args["query"].orEmpty().lowercase(Locale.ROOT).trim()
        val matched = if (q.isBlank()) active else active.filter {
            it.title.lowercase(Locale.ROOT).contains(q) ||
                (it.targetContactName?.lowercase(Locale.ROOT)?.contains(q) == true)
        }
        val pool = if (matched.isNotEmpty()) matched else active
        if (pool.size == 1) {
            return ValidationOutcome.Valid(
                spec = spec,
                normalizedRequest = ensureIdempotencyKey(
                    request.copy(args = request.args + mapOf("taskId" to pool.first().taskId, "resolvedTitle" to pool.first().title))
                )
            )
        }
        val options = pool.take(4).map { t ->
            DisambiguationOption(
                id = t.taskId,
                displayTitle = if (t.isHiddenTarget) "Private Reminder" else t.title,
                subtitle = t.recurrenceEnum().label,
                resolvedName = t.title,
                resolvedContactId = "TASK_SELECT:${t.taskId}"
            )
        }
        return ValidationOutcome.Ambiguous(
            spec = spec,
            prompt = "Which reminder do you want to ${spec.name.removePrefix("schedule.")}?",
            options = options,
            baseRequest = request
        )
    }

    private fun validateTargetAction(
        context: Context,
        spec: ToolSpec,
        request: ToolCallRequest,
        actionLabel: String,
        allowNoNumber: Boolean
    ): ValidationOutcome {
        val resolvedId = request.args["resolvedContactId"].orEmpty().trim()
        val resolvedPhoneArg = request.args["resolvedNumber"].orEmpty().trim()
        if ((allowNoNumber && resolvedId.isNotBlank()) || resolvedPhoneArg.isNotBlank()) {
            if (HiddenContactGuard.isContactNameOrNumberHidden(context, phoneNumber = resolvedPhoneArg)) {
                return ValidationOutcome.Invalid("This contact is protected by Contacts Hider.")
            }
            return ValidationOutcome.Valid(spec, ensureIdempotencyKey(request))
        }

        val rawTarget = request.args["target"].orEmpty().trim()
        if (rawTarget.isBlank() || rawTarget.lowercase(Locale.ROOT) in OieAiActionEngine.HINGLISH_AND_QUESTION_STOPWORDS) {
            return ValidationOutcome.Invalid("Please specify who you would like to $actionLabel.")
        }

        val parsedTarget = ContactEngine.parseTargetWithHint(rawTarget)

        val digitsOnly = rawTarget.filter { it.isDigit() || it == '+' }
        if (digitsOnly.count { it.isDigit() } >= 6 && rawTarget.count { it.isLetter() } <= 1) {
            if (HiddenContactGuard.isContactNameOrNumberHidden(context, phoneNumber = digitsOnly)) {
                return ValidationOutcome.Invalid("This number is protected by Contacts Hider.")
            }
            val enriched = request.copy(
                args = request.args + mapOf("resolvedNumber" to digitsOnly, "resolvedName" to rawTarget)
            )
            return ValidationOutcome.Valid(spec, ensureIdempotencyKey(enriched))
        }

        val candidates = ContactEngine.search(context, rawTarget, limit = 6)
            .filter { allowNoNumber || it.phoneNumbers.isNotEmpty() }

        if (candidates.isEmpty()) {
            if (!allowNoNumber) {
                val logs = CallEngine.getCallHistoryWithTarget(context, rawTarget, limit = 1)
                val logHit = logs.firstOrNull { it.number.isNotBlank() }
                if (logHit != null) {
                    val enriched = request.copy(
                        args = request.args + mapOf(
                            "resolvedNumber" to logHit.number,
                            "resolvedName" to (logHit.name ?: logHit.number)
                        )
                    )
                    return ValidationOutcome.Valid(spec, ensureIdempotencyKey(enriched))
                }
            }
            return ValidationOutcome.Invalid(
                when (request.langTag) {
                    "hi" -> "\"$rawTarget\" नाम का कोई कॉन्टैक्ट या नंबर नहीं मिला।"
                    "hinglish" -> "\"$rawTarget\" naam ka koi contact ya phone number nahi mila."
                    else -> "I couldn't find a visible saved contact or phone number for \"$rawTarget\"."
                }
            )
        }

        val exactMatches = candidates.filter { c ->
            c.name.trim().equals(parsedTarget.primary, ignoreCase = true) ||
                (!parsedTarget.hint.isNullOrBlank() && c.name.trim().equals(parsedTarget.hint, ignoreCase = true)) ||
                (!parsedTarget.hint.isNullOrBlank() &&
                    c.name.contains(parsedTarget.primary, ignoreCase = true) &&
                    c.name.contains(parsedTarget.hint, ignoreCase = true))
        }
        val chosenList = if (exactMatches.size == 1) exactMatches else candidates

        if (chosenList.size == 1) {
            val single = chosenList.first()
            val phones = single.phoneNumbers.filter { it.isNotBlank() }.distinct()
            if (allowNoNumber || phones.size == 1) {
                val enriched = request.copy(
                    args = request.args + mapOf(
                        "resolvedNumber" to phones.firstOrNull().orEmpty(),
                        "resolvedName" to single.name,
                        "resolvedContactId" to single.id
                    )
                )
                return ValidationOutcome.Valid(spec, ensureIdempotencyKey(enriched))
            }
            if (phones.size > 1) {
                val options = phones.take(4).mapIndexed { idx, num ->
                    DisambiguationOption(
                        id = "${single.id}_$idx",
                        displayTitle = single.name,
                        subtitle = num,
                        resolvedNumber = num,
                        resolvedName = single.name,
                        resolvedContactId = single.id
                    )
                }
                val prompt = when (request.langTag) {
                    "hi" -> "${single.name} के एक से अधिक नंबर हैं — किस पर $actionLabel करना है?"
                    "hinglish" -> "${single.name} ke multiple numbers hain — kaunsa select karein?"
                    else -> "${single.name} has multiple numbers. Which one would you like to $actionLabel?"
                }
                return ValidationOutcome.Ambiguous(spec, prompt, options, request)
            }
            return ValidationOutcome.Invalid("${single.name} has no saved phone number.")
        }

        val options = chosenList.take(4).map { contact ->
            val num = contact.phoneNumbers.firstOrNull().orEmpty()
            DisambiguationOption(
                id = contact.id,
                displayTitle = contact.name,
                subtitle = num.ifBlank { "No phone" },
                resolvedNumber = num.takeIf { it.isNotBlank() },
                resolvedName = contact.name,
                resolvedContactId = contact.id
            )
        }
        val prompt = when (request.langTag) {
            "hi" -> "\"$rawTarget\" नाम से कई कॉन्टैक्ट मिले — आप किसे चुनना चाहते हैं?"
            "hinglish" -> "\"$rawTarget\" naam ke multiple contacts mile hain — kiske liye $actionLabel karein?"
            else -> "Multiple contacts match \"$rawTarget\". Which one did you mean?"
        }
        return ValidationOutcome.Ambiguous(spec, prompt, options, request)
    }

    fun ensureIdempotencyKey(request: ToolCallRequest): ToolCallRequest {
        if (request.idempotencyKey.isNotBlank()) return request
        val minuteBucket = System.currentTimeMillis() / 30_000L
        val sortedArgs = request.args.entries.sortedBy { it.key }.joinToString("&") { "${it.key}=${it.value}" }
        val raw = "${request.toolName}:$sortedArgs:$minuteBucket"
        val hash = runCatching {
            MessageDigest.getInstance("SHA-256")
                .digest(raw.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
                .take(16)
        }.getOrElse { raw.hashCode().toString(16) }
        return request.copy(idempotencyKey = "${request.toolName}_$hash")
    }
}
