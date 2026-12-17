package com.modiprincekr.thedialer.ai.core

import android.content.Context
import com.modiprincekr.thedialer.ai.OieAiMemoryManager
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
 * Produces validated execution plans for Oie Ai:
 * - Zero-latency deterministic parsing for clear single/direct intents.
 * - Qwen2.5 structured JSON tool planning via [InferenceSession] (turn-scoped warm model)
 *   for complex or open-ended requests when a compatible `.cact` LLM is downloaded.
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

        // 1. Deterministic plan for explicit tool routes
        val fastTool = decision.fastToolName
        if (fastTool != null) {
            val req = buildFastToolRequest(fastTool, query, q, langTag)
            if (req != null) {
                return PlanOutcome.DeterministicTools(listOf(req))
            }
        }

        // 2. Greeting -> go straight to conversational response path
        if (decision.category == AiIntentCategory.GREETING) {
            return PlanOutcome.ConversationalFallback
        }

        // 3. Complex/Open-Ended turn -> try LLM planner ONLY if native runtime + compatible model ready
        val appCtx = context.applicationContext
        val candidate = ModelSelector.selectConversationalModel(appCtx)
        if (candidate != null && ModelSelector.canRunNativeInference(appCtx, candidate)) {
            val subsetTools = ToolRegistry.toolsForIntent(decision.category, query)
            val toolsJson = ToolRegistry.buildCompactToolsJson(subsetTools)
            val memoryCtx = OieAiMemoryManager.buildPromptMemoryContext(appCtx, query, maxItems = 6)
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
                maxTokens = 72,
                timeoutMs = 7_000L,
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
                    is ParsedPlan.ToolCall -> PlanOutcome.LlmToolPlan(
                        requests = listOf(parsed.request),
                        modelLabel = candidate.label
                    )
                }
            }
        }

        return PlanOutcome.ConversationalFallback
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
            "place_call" -> {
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
            "send_sms" -> {
                val englishMatch = Regex(
                    """^(?:send\s+(?:an?\s+)?(?:sms|message|text)|message|text|sms)\s+(?:to\s+)?(.+?)(?:\s+(?:saying|that|with\s+text|message)\s+(.+))?$""",
                    RegexOption.IGNORE_CASE
                ).find(query)
                val hinglishMatch = Regex(
                    """^(.+?)\s+ko\s+(?:sms|message)\s+bhejo(?:\s+(?:ki|likho|saying)?\s*(.+))?$""",
                    RegexOption.IGNORE_CASE
                ).find(query)
                val target = (hinglishMatch?.groupValues?.getOrNull(1) ?: englishMatch?.groupValues?.getOrNull(1))?.trim().orEmpty()
                val msgBody = (hinglishMatch?.groupValues?.getOrNull(2) ?: englishMatch?.groupValues?.getOrNull(2))?.trim().orEmpty()
                if (target.isBlank()) return null
                args["target"] = target
                args["message"] = msgBody
            }
            "block_number" -> {
                val wantsUnblock = q.contains("unblock") || q.contains("अनब्लॉक")
                args["action"] = if (wantsUnblock) "unblock" else "block"
            }
            "toggle_ghost_mode" -> {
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
            "save_note" -> {
                val body = query.replace(
                    Regex("""^(?:save\s+a?\s*note|create\s+a?\s*note|add\s+a?\s*note|take\s+a?\s*note|note\s+save\s+karo|note\s+likho|note)\s*[:\-]?\s*""", RegexOption.IGNORE_CASE),
                    ""
                ).trim()
                args["body"] = body
            }
            "lookup_contact" -> {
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
        data class ToolCall(val request: ToolCallRequest) : ParsedPlan
        data class DirectReply(val text: String) : ParsedPlan
    }

    private fun parsePlannerJson(raw: String, langTag: String): ParsedPlan? {
        if (raw.isBlank() || raw.startsWith("!ERR")) return null
        val cleaned = raw
            .replace("<tool_call>", "")
            .replace("</tool_call>", "")
            .trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        val obj = runCatching { JSONObject(cleaned.substring(start, end + 1)) }.getOrNull() ?: return null

        val direct = obj.optString("direct_reply", "").trim()
        if (direct.isNotBlank()) return ParsedPlan.DirectReply(direct)

        val toolName = obj.optString("tool", "").ifBlank { obj.optString("name", "") }.trim()
        if (toolName.isNotBlank() && ToolRegistry.find(toolName) != null) {
            val argsObj = obj.optJSONObject("args") ?: obj.optJSONObject("arguments") ?: JSONObject()
            val argsMap = LinkedHashMap<String, String>()
            val keys = argsObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = argsObj.opt(k)?.toString().orEmpty()
                if (v.isNotBlank()) argsMap[k] = v
            }
            return ParsedPlan.ToolCall(
                ToolCallRequest(
                    toolName = toolName,
                    args = argsMap,
                    langTag = langTag
                )
            )
        }
        return null
    }
}
