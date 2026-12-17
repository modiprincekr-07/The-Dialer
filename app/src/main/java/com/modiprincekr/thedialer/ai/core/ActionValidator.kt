package com.modiprincekr.thedialer.ai.core

import android.content.Context
import com.modiprincekr.thedialer.ai.security.HiddenContactGuard
import com.modiprincekr.thedialer.modal.data.Contact
import com.modiprincekr.thedialer.modal.`interface`.ICallLogRepository
import com.modiprincekr.thedialer.modal.`interface`.IContactsRepository
import org.koin.core.context.GlobalContext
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
 * [HiddenContactGuard], target ambiguity (returning multiple candidate options rather than
 * guessing `.firstOrNull()`), and generates deterministic idempotency keys.
 */
object ActionValidator {

    fun validate(context: Context, request: ToolCallRequest): ValidationOutcome {
        val appCtx = context.applicationContext
        val spec = ToolRegistry.find(request.toolName)
            ?: return ValidationOutcome.Invalid("Unknown tool: ${request.toolName}")

        PermissionManager.checkToolRequirement(appCtx, spec.name)?.let { permError ->
            return ValidationOutcome.Invalid(permError)
        }

        return when (spec.name) {
            "place_call" -> validateTargetAction(appCtx, spec, request, actionLabel = "call")
            "send_sms" -> validateSendSms(appCtx, spec, request)
            "lookup_contact" -> validateContactLookup(appCtx, spec, request)
            "toggle_ghost_mode" -> {
                val enabled = request.args["enabled"]
                if (enabled != "true" && enabled != "false") {
                    return ValidationOutcome.Invalid("Specify whether to turn Ghost Mode ON or OFF.")
                }
                ValidationOutcome.Valid(spec, ensureIdempotencyKey(request))
            }
            "save_note" -> {
                val body = request.args["body"].orEmpty().trim()
                if (body.isBlank()) {
                    return ValidationOutcome.Invalid("Note content cannot be empty.")
                }
                ValidationOutcome.Valid(spec, ensureIdempotencyKey(request))
            }
            else -> ValidationOutcome.Valid(spec, ensureIdempotencyKey(request))
        }
    }

    private fun validateContactLookup(
        context: Context,
        spec: ToolSpec,
        request: ToolCallRequest
    ): ValidationOutcome {
        val q = request.args["query"].orEmpty().trim()
        if (q.length < 2) {
            return ValidationOutcome.Invalid("Please provide at least 2 characters for contact lookup.")
        }
        return ValidationOutcome.Valid(spec, ensureIdempotencyKey(request))
    }

    private fun validateSendSms(
        context: Context,
        spec: ToolSpec,
        request: ToolCallRequest
    ): ValidationOutcome {
        val preselectedPhone = request.args["resolvedNumber"].orEmpty().trim()
        if (preselectedPhone.isNotBlank()) {
            return ValidationOutcome.Valid(spec, ensureIdempotencyKey(request))
        }
        val target = request.args["target"].orEmpty().trim()
        if (target.isBlank()) {
            return ValidationOutcome.Invalid("Who should receive this message?")
        }
        return validateTargetAction(context, spec, request, actionLabel = "message")
    }

    private fun validateTargetAction(
        context: Context,
        spec: ToolSpec,
        request: ToolCallRequest,
        actionLabel: String
    ): ValidationOutcome {
        val resolvedPhoneArg = request.args["resolvedNumber"].orEmpty().trim()
        if (resolvedPhoneArg.isNotBlank()) {
            if (HiddenContactGuard.isContactNameOrNumberHidden(context, phoneNumber = resolvedPhoneArg)) {
                return ValidationOutcome.Invalid("This contact is protected by Contacts Hider.")
            }
            return ValidationOutcome.Valid(spec, ensureIdempotencyKey(request))
        }

        val rawTarget = request.args["target"].orEmpty().trim()
        if (rawTarget.isBlank()) {
            return ValidationOutcome.Invalid("Please specify a contact name or phone number to $actionLabel.")
        }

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

        val candidates = findVisibleCandidateContacts(context, rawTarget)
        if (candidates.isEmpty()) {
            // Fall back to visible call log name/number matches
            val callCandidate = findVisibleCallLogCandidate(context, rawTarget)
            if (callCandidate != null) {
                val enriched = request.copy(
                    args = request.args + mapOf(
                        "resolvedNumber" to callCandidate.first,
                        "resolvedName" to callCandidate.second
                    )
                )
                return ValidationOutcome.Valid(spec, ensureIdempotencyKey(enriched))
            }
            return ValidationOutcome.Invalid(
                when (request.langTag) {
                    "hi" -> "\"$rawTarget\" नाम का कोई दृश्य कॉन्टैक्ट या नंबर नहीं मिला।"
                    "hinglish" -> "\"$rawTarget\" naam ka koi visible contact ya phone number nahi mila."
                    else -> "I couldn't find a visible saved contact or number for \"$rawTarget\"."
                }
            )
        }

        // Exact unique match wins without bothering the user
        val exactMatches = candidates.filter { it.name.trim().equals(rawTarget, ignoreCase = true) }
        val chosenList = if (exactMatches.size == 1) exactMatches else candidates

        if (chosenList.size == 1) {
            val single = chosenList.first()
            val phones = single.phoneNumbers.filter { it.isNotBlank() }.distinct()
            if (phones.size == 1) {
                val enriched = request.copy(
                    args = request.args + mapOf(
                        "resolvedNumber" to phones.first(),
                        "resolvedName" to single.name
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
                        resolvedName = single.name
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

        val options = chosenList
            .filter { it.phoneNumbers.isNotEmpty() }
            .take(4)
            .map { contact ->
                val num = contact.phoneNumbers.first()
                DisambiguationOption(
                    id = contact.id,
                    displayTitle = contact.name,
                    subtitle = num,
                    resolvedNumber = num,
                    resolvedName = contact.name
                )
            }
        if (options.isEmpty()) {
            return ValidationOutcome.Invalid("Matching contacts do not have saved phone numbers.")
        }
        val prompt = when (request.langTag) {
            "hi" -> "\"$rawTarget\" नाम से कई कॉन्टैक्ट मिले — आप किसे चुनना चाहते हैं?"
            "hinglish" -> "\"$rawTarget\" naam ke multiple contacts mile hain — kiske liye $actionLabel karein?"
            else -> "Multiple contacts match \"$rawTarget\". Which one did you mean?"
        }
        return ValidationOutcome.Ambiguous(spec, prompt, options, request)
    }

    private fun findVisibleCandidateContacts(context: Context, query: String): List<Contact> {
        if (!PermissionManager.hasContactsPermission(context)) return emptyList()
        val koin = runCatching { GlobalContext.getOrNull() }.getOrNull()
        val all = runCatching {
            koin?.getOrNull<IContactsRepository>()?.getContacts().orEmpty()
        }.getOrDefault(emptyList())
        val visible = HiddenContactGuard.filterVisibleContacts(context, all)
        val qLower = query.lowercase(Locale.ROOT)
        val starts = visible.filter { it.name.lowercase(Locale.ROOT).startsWith(qLower) && it.phoneNumbers.isNotEmpty() }
        val contains = visible.filter {
            !it.name.lowercase(Locale.ROOT).startsWith(qLower) &&
                it.name.lowercase(Locale.ROOT).contains(qLower) &&
                it.phoneNumbers.isNotEmpty()
        }
        return (starts + contains).take(6)
    }

    private fun findVisibleCallLogCandidate(context: Context, query: String): Pair<String, String>? {
        if (!PermissionManager.hasCallLogPermission(context)) return null
        val koin = runCatching { GlobalContext.getOrNull() }.getOrNull()
        val logs = runCatching {
            koin?.getOrNull<ICallLogRepository>()?.getCallLogs(limit = 40).orEmpty()
        }.getOrDefault(emptyList())
        val visibleLogs = HiddenContactGuard.filterVisibleCallLogs(context, logs)
        val qLower = query.lowercase(Locale.ROOT)
        val hit = visibleLogs.firstOrNull {
            !it.name.isNullOrBlank() &&
                it.name.lowercase(Locale.ROOT).contains(qLower) &&
                it.number.isNotBlank() &&
                !HiddenContactGuard.isContactNameOrNumberHidden(context, it.name, it.number)
        } ?: return null
        return hit.number to (hit.name ?: hit.number)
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
