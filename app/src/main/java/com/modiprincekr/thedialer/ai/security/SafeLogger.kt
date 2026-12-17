package com.modiprincekr.thedialer.ai.security

import android.util.Log
import com.modiprincekr.thedialer.BuildConfig

/**
 * Privacy-preserving logger for sensitive paths (telephony, SMS, OTPs, Contacts Hider, AI, Finance).
 *
 * - Suppresses `d`/`i`/`v` noise in release builds (`!BuildConfig.DEBUG`).
 * - Redacts phone numbers, URIs, email addresses, and OTP/PIN codes from all log strings.
 */
object SafeLogger {

    private val TEL_URI_REGEX = Regex("""\b(?:sips?|tel):[^\s,;>"]+""", RegexOption.IGNORE_CASE)
    private val EMAIL_REGEX = Regex("""[\w.+-]+@[\w-]+(?:\.[\w-]+)+""")
    private val LONG_DIGITS_REGEX = Regex("""\+?\d[\d\s()-]{5,}\d""")
    private val SECRET_CODE_REGEX = Regex(
        """(?i)\b(otp|pin|password|pattern|cvv|passcode)\s*[:=]\s*[^\s,;]+"""
    )

    fun sanitizeMessage(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return raw
            .replace(TEL_URI_REGEX, "tel:<redacted>")
            .replace(EMAIL_REGEX, "<email>")
            .replace(SECRET_CODE_REGEX) { mr -> "${mr.groupValues[1]}=<redacted>" }
            .replace(LONG_DIGITS_REGEX) { mr -> maskPhone(mr.value) }
            .take(280)
    }

    fun maskPhone(phone: String?): String {
        if (phone.isNullOrBlank()) return "<empty>"
        val digits = phone.filter { it.isDigit() }
        return if (digits.length <= 4) "***" else "***${digits.takeLast(4)}"
    }

    fun d(tag: String, message: String) {
        if (BuildConfig.DEBUG) {
            Log.d(tag, sanitizeMessage(message))
        }
    }

    fun i(tag: String, message: String) {
        if (BuildConfig.DEBUG) {
            Log.i(tag, sanitizeMessage(message))
        }
    }

    fun w(tag: String, message: String, throwable: Throwable? = null) {
        if (throwable != null && BuildConfig.DEBUG) {
            Log.w(tag, sanitizeMessage(message), throwable)
        } else {
            Log.w(tag, sanitizeMessage(message))
        }
    }

    fun e(tag: String, message: String, throwable: Throwable? = null) {
        if (throwable != null && BuildConfig.DEBUG) {
            Log.e(tag, sanitizeMessage(message), throwable)
        } else {
            Log.e(tag, sanitizeMessage(message))
        }
    }
}
