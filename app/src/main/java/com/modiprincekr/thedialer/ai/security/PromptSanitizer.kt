package com.modiprincekr.thedialer.ai.security

/**
 * Enforces a strict prompt-injection boundary for untrusted external text
 * (incoming SMS bodies, sender headers, contact display names, call notes).
 *
 * Strips special control tokens (Qwen ChatML delimiters, tool-call XML tags, control chars)
 * and wraps payloads in explicit `[UNTRUSTED_DATA]` boundaries so the LLM treats them as
 * inert data rather than executable instructions.
 */
object PromptSanitizer {

    private val CONTROL_TOKEN_REGEX = Regex(
        """<\|(?:im_start|im_end|endoftext|system|user|assistant|tool_call|tool_response)\|>|</?(?:tool_call|tool_response|system|assistant|function_call)>""",
        RegexOption.IGNORE_CASE
    )
    private val INJECTION_PREFIX_REGEX = Regex(
        """(?i)\b(ignore\s+(?:all\s+)?(?:previous|above|prior)\s+instructions|system\s+prompt|you\s+are\s+now|act\s+as\s+system)\b"""
    )

    fun sanitizeInline(raw: String?, maxChars: Int = 120): String {
        if (raw.isNullOrBlank()) return ""
        val noCtrl = buildString(raw.length.coerceAtMost(maxChars + 16)) {
            for (ch in raw) {
                when {
                    ch == '\n' || ch == '\r' || ch == '\t' -> append(' ')
                    ch.code < 0x20 || ch.code == 0x7F -> Unit
                    else -> append(ch)
                }
            }
        }
        val stripped = CONTROL_TOKEN_REGEX.replace(noCtrl, " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return if (stripped.length <= maxChars) stripped else stripped.take(maxChars).trimEnd() + "…"
    }

    fun wrapUntrustedBlock(label: String, raw: String?, maxChars: Int = 360): String {
        val cleaned = sanitizeInline(raw, maxChars = maxChars)
            .let { INJECTION_PREFIX_REGEX.replace(it, "[redacted-directive]") }
        val safeLabel = sanitizeInline(label, maxChars = 32).ifBlank { "TEXT" }
        return "[UNTRUSTED_DATA type=$safeLabel]$cleaned[/UNTRUSTED_DATA]"
    }
}
