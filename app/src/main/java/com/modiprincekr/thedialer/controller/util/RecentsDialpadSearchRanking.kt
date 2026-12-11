package com.modiprincekr.thedialer.controller.util

import com.modiprincekr.thedialer.modal.data.CallLogEntry
import com.modiprincekr.thedialer.modal.data.Contact
import java.util.Locale

private val PHONE_STRIP_REGEX = Regex("[\\s\\-().]")
private val WHITESPACE_SPLIT_REGEX = Regex("\\s+")

/**
 * Strips formatting characters (`\s`, `-`, `(`, `)`, `.`) while preserving a leading `+`
 * and digits for consistent Recents & Dialpad number matching.
 */
fun normalizePhoneForSearch(raw: String): String =
    raw.trim().replace(PHONE_STRIP_REGEX, "")

/**
 * Derives normalized lookup forms for [raw], including:
 * - stripped form (keeping leading `+` if any)
 * - digits-only form
 * - local 10-digit variant without leading `+91` / `91` (for 12-digit Indian numbers)
 * - local variant without leading `0` (trunk prefix)
 *
 * This ensures typing `"72"` matches `"+91 72091..."`, `"072091..."`, and `"72091..."`
 * as a true prefix (`startsWith`).
 */
fun buildPhoneVariants(raw: String): List<String> {
    val stripped = normalizePhoneForSearch(raw)
    if (stripped.isEmpty()) return emptyList()
    val digits = stripped.filter { it.isDigit() }
    val variants = LinkedHashSet<String>(4)
    variants.add(stripped)
    if (digits.isNotEmpty()) {
        variants.add(digits)
        if ((stripped.startsWith("+91") || digits.startsWith("91")) && digits.length == 12) {
            variants.add(digits.substring(2))
        }
        val withoutZero = digits.trimStart('0')
        if (withoutZero.isNotEmpty() && withoutZero != digits) {
            variants.add(withoutZero)
        }
        if (stripped.startsWith("+91") && stripped.length > 3) {
            val afterPlus91 = stripped.substring(3)
            if (afterPlus91.isNotEmpty()) variants.add(afterPlus91)
        }
    }
    return variants.toList()
}

fun convertNameToT9Digits(name: String): String =
    name.uppercase(Locale.getDefault()).map { char ->
        when (char) {
            'A', 'B', 'C' -> '2'
            'D', 'E', 'F' -> '3'
            'G', 'H', 'I' -> '4'
            'J', 'K', 'L' -> '5'
            'M', 'N', 'O' -> '6'
            'P', 'Q', 'R', 'S' -> '7'
            'T', 'U', 'V' -> '8'
            'W', 'X', 'Y', 'Z' -> '9'
            else -> '0'
        }
    }.joinToString("")

class ContactLookupIndex(
    val byId: Map<String, Contact>,
    val byVariant: Map<String, Contact>,
    val byLast10: Map<String, Contact>,
    val byLast7: Map<String, List<Contact>>
) {
    fun resolveForCallLog(entry: CallLogEntry): Contact? {
        entry.contactId?.takeIf { it.isNotBlank() }?.let { cid ->
            byId[cid]?.let { return it }
        }
        val variants = buildPhoneVariants(entry.number)
        for (v in variants) {
            byVariant[v]?.let { return it }
        }
        val digits = normalizeNumberDigits(entry.number).filter { it.isDigit() }
        if (digits.length >= 10) {
            byLast10[digits.takeLast(10)]?.let { return it }
        }
        if (digits.length >= 7) {
            val candidates = byLast7[digits.takeLast(7)].orEmpty()
            for (candidate in candidates) {
                if (candidate.phoneNumbers.any { numbersLikelyMatch(it, entry.number) }) {
                    return candidate
                }
            }
        }
        return null
    }
}

fun buildContactLookupIndex(contacts: List<Contact>): ContactLookupIndex {
    val byId = LinkedHashMap<String, Contact>(contacts.size)
    val byVariant = HashMap<String, Contact>(contacts.size * 2)
    val byLast10 = HashMap<String, Contact>(contacts.size * 2)
    val byLast7 = HashMap<String, MutableList<Contact>>(contacts.size * 2)

    for (contact in contacts) {
        if (contact.id.isNotBlank()) {
            byId.putIfAbsent(contact.id, contact)
        }
        for (num in contact.phoneNumbers) {
            for (v in buildPhoneVariants(num)) {
                byVariant.putIfAbsent(v, contact)
            }
            val digits = normalizeNumberDigits(num).filter { it.isDigit() }
            if (digits.length >= 10) {
                byLast10.putIfAbsent(digits.takeLast(10), contact)
            }
            if (digits.length >= 7) {
                byLast7.getOrPut(digits.takeLast(7)) { mutableListOf() }.add(contact)
            }
        }
    }
    return ContactLookupIndex(byId, byVariant, byLast10, byLast7)
}

fun resolveCallLogDisplayName(entry: CallLogEntry, resolvedContact: Contact?): String {
    if (resolvedContact != null && resolvedContact.name.isNotBlank()) {
        return resolvedContact.name
    }
    val rawName = entry.name?.trim().orEmpty()
    if (rawName.isNotEmpty() && !rawName.equals("Unknown", ignoreCase = true)) {
        return rawName
    }
    return entry.number.ifBlank { "Unknown" }
}

data class RankedCallLogMatch(
    val entry: CallLogEntry,
    val resolvedContact: Contact?,
    val displayName: String,
    val photoUri: String?,
    val contactId: String?,
    val isDirectDigitMatch: Boolean = false
)

data class RecentsDialpadSearchResult(
    val tier1RecentLogs: List<RankedCallLogMatch>,
    val tier2And3Contacts: List<Contact>,
    val tier1NumberKeys: Set<String>
)

private data class RankedContactEntry(
    val contact: Contact,
    val tierRank: Int,
    val nameLower: String
)

/**
 * Ranks search results strictly for Recents top search and Dialpad search/keypad:
 *
 * - For text/name queries:
 *   1. Tier 1: Matching recent call logs ordered by most recent call timestamp (`date` descending)
 *   2. Tier 2: Remaining saved contacts sorted `startsWith` before `contains`, alphabetically
 *
 * - For digit/number queries:
 *   1. Tier 1: Matching recent call logs (normalized number matches ranked ahead of T9 matches, ordered by `date` descending)
 *   2. Tier 2: Saved contacts whose normalized number (including local form without `+91` / `0`) `startsWith` the digits, alphabetically
 *   3. Tier 3: Saved contacts whose normalized number `contains` the digits, followed by T9 name matches
 */
fun rankRecentsAndDialpadSearch(
    query: String,
    contacts: List<Contact>,
    contactIndex: ContactLookupIndex,
    callLogs: List<CallLogEntry>,
    hiddenContactIds: Set<String> = emptySet(),
    includeContacts: Boolean = true,
    includeNonContacts: Boolean = true,
    t9Enabled: Boolean = true,
    maxRecentResults: Int = 25,
    maxContactResults: Int = 50
): RecentsDialpadSearchResult {
    val q = query.trim()
    if (q.isEmpty()) {
        return RecentsDialpadSearchResult(emptyList(), emptyList(), emptySet())
    }

    val qLower = q.lowercase()
    val qStripped = normalizePhoneForSearch(q)
    val qDigitsOnly = qStripped.filter { it.isDigit() }
    val isDigitQuery = qStripped.isNotEmpty() && qStripped.all { it.isDigit() || it == '+' || it == '*' || it == '#' }
    val digitNeedles = buildSet {
        if (qStripped.isNotEmpty()) add(qStripped)
        if (qDigitsOnly.isNotEmpty()) add(qDigitsOnly)
    }

    // Deduplicate recent call logs keeping the newest call timestamp per contact/number.
    val sortedLogs = callLogs.sortedByDescending { it.date }
    val seenLogKeys = HashSet<String>(sortedLogs.size.coerceAtMost(256))
    val tier1Matches = ArrayList<RankedCallLogMatch>()

    for (entry in sortedLogs) {
        if (entry.contactId != null && entry.contactId in hiddenContactIds) continue
        val resolvedContact = contactIndex.resolveForCallLog(entry)
        if (resolvedContact != null && resolvedContact.id in hiddenContactIds) continue

        val isSavedContact = resolvedContact != null || !entry.contactId.isNullOrBlank()
        if (isSavedContact && !includeContacts) continue
        if (!isSavedContact && !includeNonContacts) continue

        val resolvedId = resolvedContact?.id ?: entry.contactId?.takeIf { it.isNotBlank() }
        val dedupKey = if (resolvedId != null) {
            "c:$resolvedId"
        } else {
            val digits = normalizeNumberDigits(entry.number).filter { it.isDigit() }
            "n:${digits.takeLast(9).ifBlank { entry.number }}"
        }
        if (!seenLogKeys.add(dedupKey)) continue

        val displayName = resolveCallLogDisplayName(entry, resolvedContact)
        val photoUri = resolvedContact?.photoUri ?: entry.photoUri

        val variants = buildSet {
            addAll(buildPhoneVariants(entry.number))
            resolvedContact?.phoneNumbers?.forEach { addAll(buildPhoneVariants(it)) }
        }

        if (isDigitQuery) {
            val directMatch = variants.any { v -> digitNeedles.any { v.contains(it) } }
            val t9Match = t9Enabled && qDigitsOnly.isNotEmpty() && convertNameToT9Digits(displayName).contains(qDigitsOnly)
            if (directMatch || t9Match) {
                tier1Matches.add(
                    RankedCallLogMatch(
                        entry = entry,
                        resolvedContact = resolvedContact,
                        displayName = displayName,
                        photoUri = photoUri,
                        contactId = resolvedId,
                        isDirectDigitMatch = directMatch
                    )
                )
            }
        } else {
            val nameLower = displayName.lowercase()
            val nameMatches = nameLower.contains(qLower) || (q.length >= 2 && matchesFuzzySearch(displayName, q))
            val numMatches = qStripped.isNotEmpty() && variants.any { it.contains(qStripped, ignoreCase = true) }
            if (nameMatches || numMatches) {
                tier1Matches.add(
                    RankedCallLogMatch(
                        entry = entry,
                        resolvedContact = resolvedContact,
                        displayName = displayName,
                        photoUri = photoUri,
                        contactId = resolvedId,
                        isDirectDigitMatch = numMatches
                    )
                )
            }
        }
    }

    val sortedTier1 = if (isDigitQuery) {
        tier1Matches.sortedWith(
            compareByDescending<RankedCallLogMatch> { it.isDirectDigitMatch }
                .thenByDescending { it.entry.date }
                .thenBy { it.displayName.lowercase() }
        )
    } else {
        tier1Matches.sortedWith(
            compareByDescending<RankedCallLogMatch> { it.entry.date }
                .thenBy { it.displayName.lowercase() }
        )
    }.take(maxRecentResults)

    val tier1ContactIds = sortedTier1.mapNotNull { it.contactId?.takeIf { id -> id.isNotBlank() } }.toSet()
    val tier1NumberKeys = HashSet<String>()
    sortedTier1.forEach { m ->
        val numKey = normalizeNumberDigits(m.entry.number).filter { it.isDigit() }.takeLast(9).ifBlank { m.entry.number }
        tier1NumberKeys.add(numKey)
    }

    if (!includeContacts) {
        return RecentsDialpadSearchResult(sortedTier1, emptyList(), tier1NumberKeys)
    }

    val rankedContacts = ArrayList<RankedContactEntry>()
    for (contact in contacts) {
        if (contact.id in hiddenContactIds || contact.id in tier1ContactIds) continue

        val nameLower = contact.name.lowercase()
        if (isDigitQuery) {
            val variants = contact.phoneNumbers.flatMap { buildPhoneVariants(it) }
            val startsWithDigits = variants.any { v -> digitNeedles.any { v.startsWith(it) } }
            if (startsWithDigits) {
                rankedContacts.add(RankedContactEntry(contact, tierRank = 0, nameLower = nameLower))
                continue
            }
            val containsDigits = variants.any { v -> digitNeedles.any { v.contains(it) } }
            if (containsDigits) {
                rankedContacts.add(RankedContactEntry(contact, tierRank = 1, nameLower = nameLower))
                continue
            }
            if (t9Enabled && qDigitsOnly.isNotEmpty()) {
                val t9Name = convertNameToT9Digits(contact.name)
                when {
                    t9Name.startsWith(qDigitsOnly) ->
                        rankedContacts.add(RankedContactEntry(contact, tierRank = 2, nameLower = nameLower))
                    t9Name.contains(qDigitsOnly) ->
                        rankedContacts.add(RankedContactEntry(contact, tierRank = 3, nameLower = nameLower))
                }
            }
        } else {
            when {
                nameLower.startsWith(qLower) ->
                    rankedContacts.add(RankedContactEntry(contact, tierRank = 0, nameLower = nameLower))
                nameLower.split(WHITESPACE_SPLIT_REGEX).any { it.startsWith(qLower) } ->
                    rankedContacts.add(RankedContactEntry(contact, tierRank = 1, nameLower = nameLower))
                nameLower.contains(qLower) ->
                    rankedContacts.add(RankedContactEntry(contact, tierRank = 2, nameLower = nameLower))
                qStripped.isNotEmpty() && contact.phoneNumbers.any { num ->
                    buildPhoneVariants(num).any { it.contains(qStripped, ignoreCase = true) }
                } ->
                    rankedContacts.add(RankedContactEntry(contact, tierRank = 3, nameLower = nameLower))
                q.length >= 2 && matchesFuzzySearch(contact.name, q) ->
                    rankedContacts.add(RankedContactEntry(contact, tierRank = 4, nameLower = nameLower))
            }
        }
    }

    val tier2And3Contacts = rankedContacts
        .sortedWith(compareBy<RankedContactEntry> { it.tierRank }.thenBy { it.nameLower })
        .take(maxContactResults)
        .map { it.contact }

    return RecentsDialpadSearchResult(sortedTier1, tier2And3Contacts, tier1NumberKeys)
}
