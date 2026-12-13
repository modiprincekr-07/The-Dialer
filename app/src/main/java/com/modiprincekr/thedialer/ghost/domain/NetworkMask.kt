package com.modiprincekr.thedialer.ghost.domain

object NetworkMask {

    const val LTE_ONLY = "01000001000000000000"
    const val FALLBACK_ALL = "11001111101111111111"

    private const val MASK_LENGTH = 20
    private val BINARY_PATTERN = Regex("(?<![0-9])[01]{16,32}(?![0-9])")

    private val NETWORK_TYPE_BY_NAME: Map<String, Int> = mapOf(
        "GPRS" to 1,
        "EDGE" to 2,
        "UMTS" to 3,
        "CDMA" to 4,
        "CDMA - EvDo rev. 0" to 5,
        "CDMA - EvDo rev. A" to 6,
        "CDMA - 1xRTT" to 7,
        "HSDPA" to 8,
        "HSUPA" to 9,
        "HSPA" to 10,
        "iDEN" to 11,
        "CDMA - EvDo rev. B" to 12,
        "LTE" to 13,
        "CDMA - eHRPD" to 14,
        "HSPA+" to 15,
        "GSM" to 16,
        "TD_SCDMA" to 17,
        "IWLAN" to 18,
        "LTE_CA" to 19,
        "NR" to 20
    ).mapKeys { (name, _) -> name.lowercase() }

    private val LEGACY_TYPES = setOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 14, 15, 16, 17)

    fun parse(output: String): String? {
        BINARY_PATTERN.findAll(output).lastOrNull()?.let { return it.value }
        val types = output.lineSequence()
            .flatMap { line -> line.split('|', ',').asSequence() }
            .mapNotNull { token -> NETWORK_TYPE_BY_NAME[token.trim().lowercase()] }
            .toSet()
        return if (types.isEmpty()) null else fromTypes(types)
    }

    fun fromTypes(types: Set<Int>): String {
        val value = types.fold(0L) { acc, type -> acc or (1L shl (type - 1)) }
        return java.lang.Long.toBinaryString(value).padStart(MASK_LENGTH, '0')
    }

    fun toTypes(mask: String): Set<Int> {
        val value = mask.toLongOrNull(radix = 2) ?: return emptySet()
        return (1..63).filter { type -> value and (1L shl (type - 1)) != 0L }.toSet()
    }

    fun blocksLegacyVoice(mask: String): Boolean {
        val types = toTypes(mask)
        return types.isNotEmpty() && types.none { it in LEGACY_TYPES }
    }
}
