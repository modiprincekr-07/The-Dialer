package com.modiprincekr.thedialer.controller.util

import android.content.Context
import android.telephony.TelephonyManager
import java.util.Locale

data class CountryPresetSpec(
    val iso: String,
    val name: String,
    val callingCode: String,
    val shortDescription: String,
    val nationalPrefixes: List<String>,
    val stripTrunkDigit: String? = null,
    val isDefaultPresetCard: Boolean = true
)

data class ResolvedCountry(
    val iso: String,
    val name: String,
    val callingCode: String,
    val isAutoDetected: Boolean
)

/**
 * Layer 1 & Layer 3 Country-Code Heuristics, Wangiri 1-Ring Scam Guard,
 * and Foreign Caller Guard — 100% offline with zero network telemetry.
 */
object CountrySpamHeuristics {

    private const val WANGIRI_PREFS_NAME = "rivo_spam_wangiri"
    private const val WANGIRI_TTL_MS = 7L * 24L * 60L * 60L * 1000L // 7 days

    val COUNTRY_SPECS: List<CountryPresetSpec> = listOf(
        CountryPresetSpec(
            iso = "IN",
            name = "India (TRAI)",
            callingCode = "91",
            shortDescription = "TRAI telemarketing prefixes 140, 160",
            nationalPrefixes = listOf("140", "160"),
            stripTrunkDigit = null,
            isDefaultPresetCard = true
        ),
        CountryPresetSpec(
            iso = "FR",
            name = "France (ARCEP)",
            callingCode = "33",
            shortDescription = "ARCEP commercial ranges 0162–0949",
            nationalPrefixes = listOf(
                "0162", "0163", "0270", "0271", "0377", "0378",
                "0424", "0425", "0568", "0569", "0948", "0949"
            ),
            stripTrunkDigit = "0",
            isDefaultPresetCard = true
        ),
        CountryPresetSpec(
            iso = "US",
            name = "USA (Robocall/FTC)",
            callingCode = "1",
            shortDescription = "Premium 900 & synthetic 555-01xx ranges",
            nationalPrefixes = listOf("900", "55501"),
            stripTrunkDigit = null,
            isDefaultPresetCard = true
        ),
        CountryPresetSpec(
            iso = "JP",
            name = "Japan (Telemarketing)",
            callingCode = "81",
            shortDescription = "Prefixes 0120, 0800, 050",
            nationalPrefixes = listOf("0120", "0800", "050"),
            stripTrunkDigit = "0",
            isDefaultPresetCard = true
        ),
        CountryPresetSpec(
            iso = "PT",
            name = "Portugal (707/808)",
            callingCode = "351",
            shortDescription = "Commercial shared-cost 707, 760, 808",
            nationalPrefixes = listOf("707", "760", "808"),
            stripTrunkDigit = null,
            isDefaultPresetCard = true
        ),
        CountryPresetSpec(
            iso = "RU",
            name = "Russia (+7 800)",
            callingCode = "7",
            shortDescription = "Toll-free mass calling 8800, +7800",
            nationalPrefixes = listOf("8800"),
            stripTrunkDigit = "8",
            isDefaultPresetCard = true
        ),
        CountryPresetSpec(
            iso = "DE",
            name = "Germany",
            callingCode = "49",
            shortDescription = "Premium & service ranges 0900, 0137, 0180",
            nationalPrefixes = listOf("0900", "0137", "0180"),
            stripTrunkDigit = "0",
            isDefaultPresetCard = false
        ),
        CountryPresetSpec(
            iso = "GB",
            name = "United Kingdom",
            callingCode = "44",
            shortDescription = "Service/premium ranges 084, 087, 090, 091",
            nationalPrefixes = listOf("084", "087", "090", "091"),
            stripTrunkDigit = "0",
            isDefaultPresetCard = false
        ),
        CountryPresetSpec(
            iso = "BR",
            name = "Brazil (0303)",
            callingCode = "55",
            shortDescription = "Anatel active telemarketing 0303",
            nationalPrefixes = listOf("0303"),
            stripTrunkDigit = "0",
            isDefaultPresetCard = false
        )
    )

    val PRESET_CARD_SPECS: List<CountryPresetSpec> = COUNTRY_SPECS.filter { it.isDefaultPresetCard }

    private val SPEC_BY_ISO: Map<String, CountryPresetSpec> = COUNTRY_SPECS.associateBy { it.iso }

    private val CALLING_CODE_TO_COUNTRY: Map<String, String> = mapOf(
        "1" to "US/CA",
        "7" to "RU/KZ",
        "20" to "EG",
        "27" to "ZA",
        "30" to "GR",
        "31" to "NL",
        "32" to "BE",
        "33" to "FR",
        "34" to "ES",
        "36" to "HU",
        "39" to "IT",
        "40" to "RO",
        "41" to "CH",
        "43" to "AT",
        "44" to "GB",
        "45" to "DK",
        "46" to "SE",
        "47" to "NO",
        "48" to "PL",
        "49" to "DE",
        "51" to "PE",
        "52" to "MX",
        "54" to "AR",
        "55" to "BR",
        "56" to "CL",
        "57" to "CO",
        "60" to "MY",
        "61" to "AU",
        "62" to "ID",
        "63" to "PH",
        "64" to "NZ",
        "65" to "SG",
        "66" to "TH",
        "81" to "JP",
        "82" to "KR",
        "84" to "VN",
        "86" to "CN",
        "90" to "TR",
        "91" to "IN",
        "92" to "PK",
        "93" to "AF",
        "94" to "LK",
        "95" to "MM",
        "98" to "IR",
        "212" to "MA",
        "213" to "DZ",
        "216" to "TN",
        "234" to "NG",
        "254" to "KE",
        "351" to "PT",
        "353" to "IE",
        "358" to "FI",
        "380" to "UA",
        "420" to "CZ",
        "852" to "HK",
        "880" to "BD",
        "886" to "TW",
        "966" to "SA",
        "971" to "AE",
        "972" to "IL"
    )

    private val ISO_TO_CALLING_CODE: Map<String, String> = buildMap {
        put("IN", "91")
        put("FR", "33")
        put("US", "1")
        put("CA", "1")
        put("JP", "81")
        put("PT", "351")
        put("RU", "7")
        put("DE", "49")
        put("GB", "44")
        put("UK", "44")
        put("BR", "55")
        put("AU", "61")
        put("IT", "39")
        put("ES", "34")
        put("NL", "31")
        put("CN", "86")
        put("KR", "82")
        put("AE", "971")
        put("SA", "966")
        put("PK", "92")
        put("BD", "880")
        put("SG", "65")
        put("ID", "62")
        put("MY", "60")
        put("MX", "52")
    }

    private val SORTED_CALLING_CODES: List<String> =
        CALLING_CODE_TO_COUNTRY.keys.sortedByDescending { it.length }

    fun detectSimCountryIso(context: Context): String {
        val tm = try {
            context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        } catch (_: Throwable) {
            null
        }
        val simIso = try { tm?.simCountryIso?.trim()?.uppercase(Locale.ROOT) } catch (_: Throwable) { null }
        if (!simIso.isNullOrBlank() && simIso.length == 2) return simIso

        val netIso = try { tm?.networkCountryIso?.trim()?.uppercase(Locale.ROOT) } catch (_: Throwable) { null }
        if (!netIso.isNullOrBlank() && netIso.length == 2) return netIso

        val localeIso = Locale.getDefault().country.trim().uppercase(Locale.ROOT)
        if (localeIso.length == 2) return localeIso

        return "US"
    }

    fun resolveActiveCountry(context: Context, prefs: PreferenceManager): ResolvedCountry {
        val overrideIso = prefs.getString(PreferenceManager.KEY_SPAM_COUNTRY_OVERRIDE, "")
            ?.trim()
            ?.uppercase(Locale.ROOT)
            .orEmpty()
        val isAuto = overrideIso.length != 2
        val iso = if (!isAuto) overrideIso else detectSimCountryIso(context)
        val spec = SPEC_BY_ISO[iso]
        val displayName = spec?.name?.substringBefore(" (")
            ?: Locale("", iso).getDisplayCountry(Locale.ENGLISH).ifBlank { iso }
        val callingCode = spec?.callingCode ?: ISO_TO_CALLING_CODE[iso] ?: ""
        return ResolvedCountry(
            iso = iso,
            name = displayName,
            callingCode = callingCode,
            isAutoDetected = isAuto
        )
    }

    fun selectableCountries(): List<Pair<String, String>> = listOf(
        "" to "Auto (SIM / Network)",
        "IN" to "India (IN)",
        "FR" to "France (FR)",
        "US" to "United States (US)",
        "JP" to "Japan (JP)",
        "PT" to "Portugal (PT)",
        "RU" to "Russia (RU)",
        "DE" to "Germany (DE)",
        "GB" to "United Kingdom (GB)",
        "BR" to "Brazil (BR)"
    )

    fun normalizePhone(raw: String): String {
        val cleaned = raw.trim()
            .replace(Regex("[\\s\\-()\\.\\u200B\\u00A0]+"), "")
        if (cleaned.isEmpty()) return ""
        return if (cleaned.startsWith("00") && cleaned.length > 5) {
            "+" + cleaned.substring(2)
        } else {
            cleaned
        }
    }

    fun getEnabledPresets(prefs: PreferenceManager, activeIso: String): Set<String> {
        val stored = prefs.getString(PreferenceManager.KEY_SPAM_ENABLED_PRESETS, null)
        if (stored == null) {
            // Sensible default: protect active country plus the 6 primary global presets in Warn mode.
            return PRESET_CARD_SPECS.map { it.iso }.toSet() + activeIso
        }
        if (stored.isBlank()) return emptySet()
        return stored.split(",")
            .map { it.trim().uppercase(Locale.ROOT) }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    fun setPresetEnabled(prefs: PreferenceManager, iso: String, enabled: Boolean, activeIso: String) {
        val current = getEnabledPresets(prefs, activeIso).toMutableSet()
        val upper = iso.uppercase(Locale.ROOT)
        if (enabled) current.add(upper) else current.remove(upper)
        prefs.setString(PreferenceManager.KEY_SPAM_ENABLED_PRESETS, current.sorted().joinToString(","))
    }

    /**
     * Checks both national and E.164 international formats for a country spec and any
     * synced remote prefixes for that ISO. Returns human-readable reason if matched.
     */
    fun matchCountryPrefixes(
        normalizedNumber: String,
        iso: String,
        extraPrefixes: List<String> = emptyList()
    ): String? {
        if (normalizedNumber.isBlank()) return null
        val spec = SPEC_BY_ISO[iso] ?: return null
        val allPrefixes = (spec.nationalPrefixes + extraPrefixes).distinct()
        val digitsOnly = normalizedNumber.filter { it.isDigit() }
        if (digitsOnly.length < 4) return null

        val hasPlus = normalizedNumber.startsWith("+")
        val code = spec.callingCode

        for (rawPrefix in allPrefixes) {
            val prefixClean = rawPrefix.trim()
            if (prefixClean.isEmpty()) continue

            if (prefixClean.startsWith("+")) {
                val targetDigits = prefixClean.drop(1)
                if (hasPlus && normalizedNumber.drop(1).startsWith(targetDigits)) {
                    return "${spec.name} ($prefixClean)"
                }
                if (!hasPlus && digitsOnly.startsWith(targetDigits)) {
                    return "${spec.name} ($prefixClean)"
                }
                continue
            }

            // Special guard for US/NANP short prefixes so 55501/900 never match mid-number digits.
            if (iso == "US") {
                val nanpSubscriber = when {
                    hasPlus && normalizedNumber.startsWith("+1") && digitsOnly.length >= 11 -> digitsOnly.substring(1)
                    !hasPlus && digitsOnly.startsWith("1") && digitsOnly.length == 11 -> digitsOnly.substring(1)
                    !hasPlus && digitsOnly.length == 10 -> digitsOnly
                    else -> ""
                }
                if (nanpSubscriber.length == 10) {
                    if (prefixClean == "900" && nanpSubscriber.startsWith("900")) {
                        return "${spec.name} 900"
                    }
                    if (prefixClean == "55501" && nanpSubscriber.substring(3).startsWith("55501")) {
                        return "${spec.name} 555-01xx"
                    }
                }
                continue
            }

            // 1. E.164 match: +<callingCode><prefix> or +<callingCode><prefixWithoutTrunk>
            val trunk = spec.stripTrunkDigit
            val withoutTrunk = if (!trunk.isNullOrEmpty() && prefixClean.startsWith(trunk)) {
                prefixClean.substring(trunk.length)
            } else {
                prefixClean
            }

            val e164Matches = (hasPlus && (
                normalizedNumber.startsWith("+$code$prefixClean") ||
                    normalizedNumber.startsWith("+$code$withoutTrunk")
                )) || (!hasPlus && digitsOnly.length > code.length + withoutTrunk.length + 3 && (
                digitsOnly.startsWith("$code$prefixClean") ||
                    digitsOnly.startsWith("$code$withoutTrunk")
                ))

            if (e164Matches) {
                return "${spec.name} $prefixClean"
            }

            // 2. National match: dialled directly without country calling code (e.g., 140..., 0162..., 0120...)
            if (!hasPlus && digitsOnly.startsWith(prefixClean)) {
                return "${spec.name} $prefixClean"
            }
        }
        return null
    }

    fun matchForeignCaller(normalizedNumber: String, activeCountry: ResolvedCountry): String? {
        if (!normalizedNumber.startsWith("+") || activeCountry.callingCode.isBlank()) return null
        val afterPlus = normalizedNumber.drop(1)
        val matchedCode = SORTED_CALLING_CODES.firstOrNull { afterPlus.startsWith(it) } ?: return null
        if (matchedCode == activeCountry.callingCode) return null
        val countryLabel = CALLING_CODE_TO_COUNTRY[matchedCode]
        return if (countryLabel != null) {
            "Foreign Caller (+$matchedCode • $countryLabel)"
        } else {
            "Foreign Caller (+$matchedCode)"
        }
    }

    private fun wangiriKey(number: String): String {
        val digits = number.filter { it.isDigit() }
        return if (digits.length >= 10) digits.takeLast(10) else digits
    }

    fun recordShortMissedCall(context: Context, number: String, ringDurationSec: Long) {
        if (ringDurationSec !in 0L..2L) return
        val key = wangiriKey(number)
        if (key.length < 5) return
        try {
            val sp = context.getSharedPreferences(WANGIRI_PREFS_NAME, Context.MODE_PRIVATE)
            val now = System.currentTimeMillis()
            val editor = sp.edit()
            // Prune stale entries opportunistically
            for ((k, v) in sp.all) {
                val ts = v as? Long ?: continue
                if (now - ts > WANGIRI_TTL_MS) editor.remove(k)
            }
            editor.putLong(key, now).apply()
        } catch (_: Throwable) {}
    }

    fun isWangiriRepeat(context: Context, number: String): Boolean {
        val key = wangiriKey(number)
        if (key.length < 5) return false
        return try {
            val sp = context.getSharedPreferences(WANGIRI_PREFS_NAME, Context.MODE_PRIVATE)
            val ts = sp.getLong(key, 0L)
            ts > 0L && (System.currentTimeMillis() - ts) <= WANGIRI_TTL_MS
        } catch (_: Throwable) {
            false
        }
    }
}
