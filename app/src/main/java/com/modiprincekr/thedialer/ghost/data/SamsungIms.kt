package com.modiprincekr.thedialer.ghost.data

enum class ImsUnbindPolicy {
    ALLOWED,
    ASK,
    BLOCKED,
    BLOCKED_FOR_GOOD;

    companion object {
        fun fromStorage(value: String?): ImsUnbindPolicy? = entries.firstOrNull { it.name == value }
    }
}

enum class RestartHint {
    NONE,
    NEEDED,
    CHECK_CALLS;

    companion object {
        fun fromStorage(value: String?): RestartHint = entries.firstOrNull { it.name == value } ?: NONE
    }
}

data class RestartAdvice(val hint: RestartHint, val bootCount: Int) {
    companion object {
        val NONE = RestartAdvice(RestartHint.NONE, AppliedSnapshot.BOOT_COUNT_UNKNOWN)
    }
}
