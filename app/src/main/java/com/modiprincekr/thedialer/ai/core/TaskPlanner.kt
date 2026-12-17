package com.modiprincekr.thedialer.ai.core

import android.content.Context
import com.modiprincekr.thedialer.ai.engines.MemoryEngine
import com.modiprincekr.thedialer.ai.inference.InferenceSession
import com.modiprincekr.thedialer.ai.inference.ModelSelector
import com.modiprincekr.thedialer.ai.inference.PromptBuilder
import org.json.JSONObject
import java.util.Locale

sealed interface PlanOutcome {
    data class DeterministicTools(val requests: List<ToolCallRequest>) : PlanOutcome
    data class LlmToolPlan(
        val requests: List<ToolCallRequest>,
        val modelLabel: String,
        val directReply: String? = null
    ) : PlanOutcome
    data object ConversationalFallback : PlanOutcome
}

/**
 * Phase 2 Multi-Step Task Planner:
 * - Parses deterministic single-step and sequential/batched multi-step commands.
 * - Supports Qwen2.5 / Llama-3 structured JSON tool plans (`{"steps":[...]}` or `{"tool":...}`)
 *   via turn-scoped [InferenceSession] when a compatible model is loaded.
 */
object TaskPlanner {

    suspend fun plan(
        context: Context,
        rawQuery: String,
        decision: RoutingDecision,
        langTag: String
    ): PlanOutcome {
        val query = rawQuery.trim()
        val q = query.lowercase(Locale.ROOT)

        // 1. Compound multi-step deterministic routing
        if (decision.isCompoundQuery) {
            buildDeterministicMultiStep(query, q, langTag)?.let { steps ->
                return PlanOutcome.DeterministicTools(steps)
            }
        }

        // 2. Single-step fast deterministic routing
        val fastTool = decision.fastToolName
        if (fastTool != null) {
            val req = buildFastToolRequest(fastTool, query, q, langTag)
            if (req != null) {
                return PlanOutcome.DeterministicTools(listOf(req))
            }
        }

        if (decision.category == AiIntentCategory.GREETING) {
            return PlanOutcome.ConversationalFallback
        }

        // 3. LLM Multi-Step / Open-Ended Planner
        val appCtx = context.applicationContext
        val candidate = ModelSelector.selectConversationalModel(appCtx)
        if (candidate != null && ModelSelector.canRunNativeInference(appCtx, candidate)) {
            val subsetTools = ToolRegistry.toolsForIntent(decision.category, query)
            val toolsJson = ToolRegistry.buildCompactToolsJson(subsetTools)
            val memoryCtx = MemoryEngine.buildPromptContextSuspend(appCtx, query, maxItems = 6)
            val sysPrompt = PromptBuilder.buildPlannerSystemPrompt(toolsJson, memoryCtx)
            val stepInput = if (candidate.isCactusNativeContainer) {
                PromptBuilder.buildQwenChatMlInput(query)
            } else {
                query
            }

            val planRes = InferenceSession.runWarmStep(
                context = appCtx,
                candidate = candidate,
                systemPrompt = sysPrompt,
                toolsJson = toolsJson,
                userInput = stepInput,
                maxTokens = 96,
                timeoutMs = 7_500L,
                rawStructuredOutput = true
            )

            val rawPlan = planRes.getOrNull().orEmpty()
            parsePlannerJson(rawPlan, langTag)?.let { parsed ->
                return when (parsed) {
                    is ParsedPlan.DirectReply -> PlanOutcome.LlmToolPlan(
                        requests = emptyList(),
                        modelLabel = candidate.label,
                        directReply = parsed.text
                    )
                    is ParsedPlan.ToolSteps -> PlanOutcome.LlmToolPlan(
                        requests = parsed.requests,
                        modelLabel = candidate.label
                    )
                }
            }
        }

        return PlanOutcome.ConversationalFallback
    }

    private fun extractQuotedBody(query: String): String? {
        val m = Regex("""["“]([^"”]{1,240})["”]|'([^']{1,240})'""").find(query) ?: return null
        return m.groupValues.drop(1).firstOrNull { it.isNotBlank() }?.trim()
    }

    private fun stripQuoted(query: String): String =
        query.replace(Regex("""["“][^"”]{1,240}["”]|'[^']{1,240}'"""), " ").replace(Regex("\\s+"), " ").trim()

    private fun buildDeterministicMultiStep(
        query: String,
        q: String,
        langTag: String
    ): List<ToolCallRequest>? {
        val quotedBody = extractQuotedBody(query)
        val unquoted = stripQuoted(query)
        val uq = unquoted.lowercase(Locale.ROOT)

        val hasSmsSendVerb = Regex(
            """\b(?:sms\s*(?:kro|karo|bhejo|krdo|kardo)|msg\s*(?:kro|karo|bhejo|krdo|kardo)|message\s*(?:kro|karo|bhejo|krdo|kardo)|text\s*(?:kro|karo)|send\s+(?:an?\s+)?(?:sms|msg|message))\b"""
        ).containsMatchIn(uq)
        val asksLastSms = uq.contains("last sms") || uq.contains("last msg") || uq.contains("last message") ||
            uq.contains("sms kbb") || uq.contains("sms kab") || uq.contains("msg kbb") || uq.contains("msg kab")
        val asksLastCall = uq.contains("last call") || uq.contains("baat") || uq.contains("talked") ||
            (uq.contains("call") && (uq.contains("last") || uq.contains("kab") || uq.contains("kbb")))

        if (hasSmsSendVerb && (asksLastSms || asksLastCall)) {
            val targetFromHinglish = Regex(
                """^([A-Za-z0-9\u0900-\u097F ._()\-]+?)\s+ko\s+(?:sms|msg|message)\b""",
                RegexOption.IGNORE_CASE
            ).find(unquoted)?.groupValues?.getOrNull(1)?.trim()
            val targetFromEnglish = Regex(
                """(?:to|with)\s+([A-Za-z0-9\u0900-\u097F ._()\-]+?)(?:\s+(?:and|or|aur|saying|likho|that)\b|\s*$)""",
                RegexOption.IGNORE_CASE
            ).find(unquoted)?.groupValues?.getOrNull(1)?.trim()
            val target = (targetFromHinglish ?: targetFromEnglish)?.trim().orEmpty()
            val msgBody = quotedBody ?: Regex(
                """(?:saying|likho|that|ki)\s+(.+?)(?:\s+(?:and|or|aur)\s+|$)""",
                RegexOption.IGNORE_CASE
            ).find(unquoted)?.groupValues?.getOrNull(1)?.trim().orEmpty()

            if (target.isNotBlank()) {
                val readStep = if (asksLastSms) {
                    ToolCallRequest(
                        toolName = "sms.conversation",
                        args = mapOf("target" to target, "rawQuery" to query),
                        langTag = langTag
                    )
                } else {
                    ToolCallRequest(
                        toolName = "call.history",
                        args = mapOf("target" to target, "rawQuery" to query),
                        langTag = langTag
                    )
                }
                return listOf(
                    readStep,
                    ToolCallRequest(
                        toolName = "sms.send",
                        args = mapOf("target" to target, "message" to msgBody, "rawQuery" to query),
                        langTag = langTag
                    )
                )
            }
        }

        // Batched independent read: missed calls + UPI spend
        val hasMissed = uq.contains("missed")
        val hasFinance = uq.contains("upi") || uq.contains("spend") || uq.contains("kharch") || uq.contains("balance")
        if (hasMissed && hasFinance) {
            return listOf(
                ToolCallRequest("call.missed", mapOf("rawQuery" to query), langTag = langTag),
                ToolCallRequest("finance.summary", mapOf("rawQuery" to query), langTag = langTag)
            )
        }

        return null
    }

    private fun buildFastToolRequest(
        toolName: String,
        query: String,
        q: String,
        langTag: String
    ): ToolCallRequest? {
        val args = LinkedHashMap<String, String>()
        args["rawQuery"] = query

        when (toolName) {
            "call.place" -> {
                val isWhatsApp = q.contains("whatsapp") || q.contains("wa ")
                val isVideo = q.contains("video")
                val target = query
                    .replace(Regex("""^(?:please\s+)?(?:whatsapp\s+(?:video|voice)?\s*call|video\s+call|call|dial)\s+(?:to\s+)?""", RegexOption.IGNORE_CASE), "")
                    .replace(Regex("""\b(?:ko\s+)?(?:whatsapp\s+(?:video\s+)?)?(?:call\s+lagao|call\s+karo|lagao|karo|फोन\s+लगाओ|कॉल\s+करो)\b""", RegexOption.IGNORE_CASE), "")
                    .trim()
                if (target.isBlank()) return null
                args["target"] = target
                args["channel"] = if (isWhatsApp) "whatsapp" else "phone"
                args["video"] = isVideo.toString()
            }
            "sms.send" -> {
                val quotedBody = extractQuotedBody(query)
                val unquoted = stripQuoted(query)
                val englishMatch = Regex(
                    """^(?:send\s+(?:an?\s+)?(?:sms|msg|message|text)|message|msg|text|sms)\s+(?:to\s+)?(.+?)(?:\s+(?:saying|that|with\s+text|message)\s+(.+))?$""",
                    RegexOption.IGNORE_CASE
                ).find(unquoted)
                val hinglishMatch = Regex(
                    """^(.+?)\s+ko\s+(?:sms|msg|message)\s*(?:kro|karo|bhejo|krdo|kardo|bhej|likho)?(?:\s+(?:ki|likho|saying|that)?\s*(.+))?$""",
                    RegexOption.IGNORE_CASE
                ).find(unquoted)
                val target = (hinglishMatch?.groupValues?.getOrNull(1) ?: englishMatch?.groupValues?.getOrNull(1))?.trim().orEmpty()
                val msgBody = quotedBody ?: (hinglishMatch?.groupValues?.getOrNull(2) ?: englishMatch?.groupValues?.getOrNull(2))?.trim().orEmpty()
                if (target.isBlank()) return null
                args["target"] = target
                args["message"] = msgBody
            }
            "sms.conversation" -> {
                val targetFromEn = Regex("""(?:from|with|of|to)\s+([A-Za-z0-9\u0900-\u097F ._()\-]+?)(?:\s+(?:last|kab|kbb|\?|$))""", RegexOption.IGNORE_CASE)
                    .find(query)?.groupValues?.getOrNull(1)?.trim()
                val targetFromHi = Regex("""^([A-Za-z0-9\u0900-\u097F ._()\-]+?)\s+(?:ka|ki|ke|ko|se)\s+(?:last\s+)?(?:sms|msg|message)""", RegexOption.IGNORE_CASE)
                    .find(query)?.groupValues?.getOrNull(1)?.trim()
                val target = (targetFromHi ?: targetFromEn)?.takeIf {
                    it.isNotBlank() && it.lowercase(Locale.ROOT) !in setOf("unread", "all", "recent", "iska", "uska", "inka", "unka")
                }
                if (target != null) args["target"] = target
            }
            "action.status" -> {
                val target = Regex("""^([A-Za-z0-9\u0900-\u097F ._()\-]+?)\s+ko\s+(?:sms|msg|message)""", RegexOption.IGNORE_CASE)
                    .find(query)?.groupValues?.getOrNull(1)?.trim()
                if (!target.isNullOrBlank()) args["target"] = target
            }
            "call.history" -> {
                val target = Regex("""(?:with|to|from)\s+([A-Za-z0-9\u0900-\u097F ._-]+?)(?:\?|$)""", RegexOption.IGNORE_CASE)
                    .find(query)?.groupValues?.getOrNull(1)?.trim()
                    ?: Regex("""([A-Za-z0-9\u0900-\u097F ._-]+?)\s+se\s+(?:last|kab)""", RegexOption.IGNORE_CASE)
                        .find(query)?.groupValues?.getOrNull(1)?.trim()
                if (!target.isNullOrBlank()) args["target"] = target
            }
            "contact.create" -> {
                val m = Regex("""(?:create|add|save|new)\s+contact\s+([A-Za-z\u0900-\u097F ._-]+?)\s+([+\d\-\s]{6,20})""", RegexOption.IGNORE_CASE).find(query)
                if (m != null) {
                    args["name"] = m.groupValues[1].trim()
                    args["phone"] = m.groupValues[2].trim()
                }
            }
            "contact.delete" -> {
                val target = query.replace(Regex("""^(?:delete|remove)\s+contact\s+""", RegexOption.IGNORE_CASE), "").trim()
                args["target"] = target
            }
            "privacy.block_number" -> {
                val wantsUnblock = q.contains("unblock") || q.contains("अनब्लॉक")
                args["action"] = if (wantsUnblock) "unblock" else "block"
            }
            "privacy.toggle_ghost" -> {
                val turnOn = q.contains("turn on") || q.contains("enable") || q.contains("activate") ||
                    q.contains("start") || q.contains("on karo") || q.contains("chalu") || q.contains("चालू")
                args["enabled"] = turnOn.toString()
            }
            "toggle_setting" -> {
                val turnOn = q.contains("turn on") || q.contains("enable") || q.contains("activate") ||
                    q.contains("start") || q.contains("on karo") || q.contains("chalu") || q.contains("चालू")
                val setting = if (q.contains("silence") || q.contains("mute")) "silence_unknown" else "global_spam"
                args["setting"] = setting
                args["enabled"] = turnOn.toString()
            }
            "schedule.create" -> {
                args["rawQuery"] = query
            }
            "schedule.cancel", "schedule.complete", "schedule.update" -> {
                val clean = query
                    .replace(Regex("""\b(?:cancel|delete|remove|mark|done|complete|reschedule|reminder|task|schedule|the|my|please)\b""", RegexOption.IGNORE_CASE), " ")
                    .replace(Regex("\\s+"), " ")
                    .trim()
                if (clean.isNotBlank()) args["query"] = clean
            }
            "schedule.fake_call" -> {
                val delaySecs = Regex("""in\s+(\d+)\s*(sec|secs|second|seconds|s)\b""", RegexOption.IGNORE_CASE).find(q)
                val delayMins = Regex("""(\d+)\s*(min|mins|minute|minutes|m)\b""", RegexOption.IGNORE_CASE).find(q)
                val delayMs = when {
                    delaySecs != null -> (delaySecs.groupValues[1].toLongOrNull() ?: 30L).coerceIn(5L, 3600L) * 1000L
                    delayMins != null -> (delayMins.groupValues[1].toLongOrNull() ?: 2L).coerceIn(1L, 120L) * 60_000L
                    else -> 60_000L
                }
                val nameEn = Regex("""fake call(?:\s+from)?\s+([A-Za-z0-9\u0900-\u097F ._-]+?)(?:\s+in\s+\d+|\s*$)""", RegexOption.IGNORE_CASE)
                    .find(query)?.groupValues?.getOrNull(1)?.trim()
                val nameHi = Regex("""([A-Za-z0-9\u0900-\u097F ._-]+?)\s+se\s+fake call""", RegexOption.IGNORE_CASE)
                    .find(query)?.groupValues?.getOrNull(1)?.trim()
                args["caller"] = (nameEn ?: nameHi)?.replace(Regex("""^(from|a|the)\s+""", RegexOption.IGNORE_CASE), "")?.trim().orEmpty().ifBlank { "Boss" }
                args["delayMs"] = delayMs.toString()
            }
            "save_note" -> {
                val body = query.replace(
                    Regex("""^(?:save\s+a?\s*note|create\s+a?\s*note|add\s+a?\s*note|take\s+a?\s*note|note\s+save\s+karo|note\s+likho|note)\s*[:\-]?\s*""", RegexOption.IGNORE_CASE),
                    ""
                ).trim()
                args["body"] = body
            }
            "memory.recall" -> {
                args["query"] = query
            }
            "contact.search" -> {
                val stripped = query
                    .replace(Regex("""^(?:find|search|who\s+is)\s+""", RegexOption.IGNORE_CASE), "")
                    .replace(Regex("""\b(?:phone\s+number|mobile\s+number|number\s+of|ka\s+number|contact\s+(?:of|for)?)\b""", RegexOption.IGNORE_CASE), "")
                    .trim()
                args["query"] = stripped.ifBlank { query }
            }
        }

        return ToolCallRequest(
            toolName = toolName,
            args = args,
            langTag = langTag
        )
    }

    private sealed interface ParsedPlan {
        data class ToolSteps(val requests: List<ToolCallRequest>) : ParsedPlan
        data class DirectReply(val text: String) : ParsedPlan
    }

    private fun parsePlannerJson(raw: String, langTag: String): ParsedPlan? {
        if (raw.isBlank() || raw.startsWith("!ERR")) return null
        val cleaned = raw.replace("<tool_call>", "").replace("</tool_call>", "").trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        val obj = runCatching { JSONObject(cleaned.substring(start, end + 1)) }.getOrNull() ?: return null

        val direct = obj.optString("direct_reply", "").trim()
        if (direct.isNotBlank()) return ParsedPlan.DirectReply(direct)

        val stepsArr = obj.optJSONArray("steps")
        if (stepsArr != null && stepsArr.length() > 0) {
            val steps = mutableListOf<ToolCallRequest>()
            for (i in 0 until stepsArr.length()) {
                val item = stepsArr.optJSONObject(i) ?: continue
                parseSingleToolObject(item, langTag)?.let { steps.add(it) }
            }
            if (steps.isNotEmpty()) return ParsedPlan.ToolSteps(steps.take(4))
        }

        parseSingleToolObject(obj, langTag)?.let {
            return ParsedPlan.ToolSteps(listOf(it))
        }
        return null
    }

    private fun parseSingleToolObject(obj: JSONObject, langTag: String): ToolCallRequest? {
        val rawTool = obj.optString("tool", "").ifBlank { obj.optString("name", "") }.trim()
        val spec = ToolRegistry.find(rawTool) ?: return null
        val argsObj = obj.optJSONObject("args") ?: obj.optJSONObject("arguments") ?: JSONObject()
        val argsMap = LinkedHashMap<String, String>()
        val keys = argsObj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = argsObj.opt(k)?.toString().orEmpty()
            if (v.isNotBlank()) argsMap[k] = v
        }
        return ToolCallRequest(toolName = spec.name, args = argsMap, langTag = langTag)
    }
}
