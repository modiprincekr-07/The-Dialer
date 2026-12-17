package com.modiprincekr.thedialer.ai.engines

import android.content.Context
import com.modiprincekr.thedialer.ai.OieAiActionEngine
import com.modiprincekr.thedialer.ai.core.PermissionManager
import com.modiprincekr.thedialer.ai.security.HiddenContactGuard
import com.modiprincekr.thedialer.ai.security.PromptSanitizer
import com.modiprincekr.thedialer.controller.util.normalizeNumberDigits
import com.modiprincekr.thedialer.controller.util.numbersLikelyMatch
import com.modiprincekr.thedialer.modal.data.Contact
import com.modiprincekr.thedialer.modal.data.ContactPhone
import com.modiprincekr.thedialer.modal.`interface`.IContactsRepository
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.koin.core.context.GlobalContext
import java.util.Locale
import kotlin.math.min

data class DuplicateContactGroup(
    val matchKey: String,
    val reason: String,
    val contacts: List<Contact>
)

data class MergePreview(
    val primary: Contact,
    val duplicates: List<Contact>,
    val mergedContact: Contact,
    val removedIds: List<String>
)

data class ContactMutationResult(
    val success: Boolean,
    val summary: String,
    val verificationNote: String,
    val affectedContact: Contact? = null,
    val undoSnapshotJson: String? = null
)

/**
 * Deterministic Contact Engine wrapping [IContactsRepository].
 * Enforces [HiddenContactGuard] on every read/write so hidden contacts never surface without auth,
 * supports partial/normalized/fuzzy search, duplicate detection, merge preview, and Undo snapshots.
 */
object ContactEngine {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private fun repo(): IContactsRepository? =
        runCatching { GlobalContext.getOrNull()?.getOrNull<IContactsRepository>() }.getOrNull()

    fun getVisibleContacts(context: Context): List<Contact> {
        val appCtx = context.applicationContext
        if (!PermissionManager.hasContactsPermission(appCtx)) return emptyList()
        val raw = runCatching { repo()?.getContacts().orEmpty() }.getOrDefault(emptyList())
        return HiddenContactGuard.filterVisibleContacts(appCtx, raw)
    }

    fun getVisibleContactById(context: Context, contactId: String): Contact? {
        val appCtx = context.applicationContext
        if (!PermissionManager.hasContactsPermission(appCtx) || contactId.isBlank()) return null
        if (contactId in HiddenContactGuard.hiddenContactIds(appCtx)) return null
        val contact = runCatching { repo()?.getContactById(contactId) }.getOrNull() ?: return null
        return HiddenContactGuard.filterVisibleContacts(appCtx, listOf(contact)).firstOrNull()
    }

    data class ParsedContactTarget(val primary: String, val hint: String?)

    fun parseTargetWithHint(raw: String): ParsedContactTarget {
        val cleaned = raw.trim().trim('"', '\'', '?', '!', ',', '.')
        val parenMatch = Regex("""^(.+?)\(([^()]{1,40})\)\s*$""").find(cleaned)
        if (parenMatch != null) {
            val p = parenMatch.groupValues[1].trim()
            val h = parenMatch.groupValues[2].trim()
            if (p.isNotBlank() && h.isNotBlank()) return ParsedContactTarget(p, h)
        }
        return ParsedContactTarget(cleaned, null)
    }

    /**
     * Searches visible contacts by partial name, normalized phone digits, parenthetical hints
     * (`Bhai(prem)`), or fuzzy spelling similarity (strictly guarded against Hinglish stopwords).
     * Never silently collapses multiple matching candidates into a single result.
     */
    fun search(context: Context, rawQuery: String, limit: Int = 8): List<Contact> {
        val parsed = parseTargetWithHint(rawQuery)
        val primary = parsed.primary.trim()
        val hint = parsed.hint?.trim()
        if (primary.isBlank() && hint.isNullOrBlank()) return emptyList()

        val pLower = primary.lowercase(Locale.ROOT)
        val hLower = hint?.lowercase(Locale.ROOT)
        // Guard against Hinglish/question stopwords ("kiya" -> "Kiran") matching via fuzzy Levenshtein
        if (hint == null && pLower in OieAiActionEngine.HINGLISH_AND_QUESTION_STOPWORDS) {
            val visible = getVisibleContacts(context)
            return visible.filter { it.name.trim().equals(primary, ignoreCase = true) }.take(limit)
        }

        val visible = getVisibleContacts(context)
        if (visible.isEmpty()) return emptyList()

        val primaryAliases = relationSynonyms(pLower)

        val scored = visible.mapNotNull { contact ->
            val nameLower = contact.name.trim().lowercase(Locale.ROOT)
            val primaryScore = if (pLower.isBlank() || pLower in OieAiActionEngine.HINGLISH_AND_QUESTION_STOPWORDS) {
                0
            } else {
                var best = scoreSingleTerm(contact, nameLower, primary, pLower, allowFuzzy = true)
                if (best == 0 && primaryAliases.isNotEmpty()) {
                    for (alias in primaryAliases) {
                        val s = scoreSingleTerm(contact, nameLower, alias, alias, allowFuzzy = false)
                        if (s > best) best = (s - 10).coerceAtLeast(50)
                    }
                }
                best
            }

            val hintScore = if (!hint.isNullOrBlank() && hLower != null && hLower !in OieAiActionEngine.HINGLISH_AND_QUESTION_STOPWORDS) {
                scoreSingleTerm(contact, nameLower, hint, hLower, allowFuzzy = true)
            } else 0

            val total = when {
                primaryScore > 0 && hintScore > 0 -> primaryScore + hintScore + 60 // Strong match on both "Bhai" and "prem"
                hintScore > 0 -> hintScore + 25 // Hint ("prem") prioritized over generic role ("Bhai")
                else -> primaryScore
            }
            if (total > 0) contact to total else null
        }

        return scored
            .sortedWith(compareByDescending<Pair<Contact, Int>> { it.second }.thenBy { it.first.name.lowercase(Locale.ROOT) })
            .take(limit)
            .map { it.first }
    }

    private fun scoreSingleTerm(
        contact: Contact,
        nameLower: String,
        term: String,
        tLower: String,
        allowFuzzy: Boolean
    ): Int {
        val qDigits = normalizeNumberDigits(term)
        val hasDigitsQuery = qDigits.length >= 4
        val phoneMatch = contact.phoneNumbers.any { num ->
            (hasDigitsQuery && numbersLikelyMatch(num, term)) ||
                num.contains(term, ignoreCase = true) ||
                (hasDigitsQuery && normalizeNumberDigits(num).contains(qDigits))
        }
        return when {
            nameLower == tLower -> 100
            nameLower.startsWith(tLower) -> 85
            phoneMatch -> 80
            nameLower.contains(tLower) -> 70
            allowFuzzy && tLower.length >= 3 && tLower !in OieAiActionEngine.HINGLISH_AND_QUESTION_STOPWORDS -> {
                val tokens = nameLower.split(Regex("\\s+")).filter { it.length >= 2 }
                val bestDist = tokens.minOfOrNull { tok -> levenshtein(tok, tLower) } ?: levenshtein(nameLower, tLower)
                val maxAllowed = if (tLower.length <= 4) 1 else 2
                if (bestDist <= maxAllowed) 55 - bestDist * 5 else 0
            }
            else -> 0
        }
    }

    private fun relationSynonyms(qLower: String): List<String> = when (qLower) {
        "bhai", "bro", "brother" -> listOf("bhai", "brother", "bro")
        "maa", "mom", "mother", "mummy" -> listOf("maa", "mom", "mother", "mummy")
        "papa", "dad", "father", "pita" -> listOf("papa", "dad", "father")
        "didi", "sis", "sister" -> listOf("didi", "sis", "sister")
        else -> emptyList()
    }

    fun findDuplicates(context: Context): List<DuplicateContactGroup> {
        val visible = getVisibleContacts(context)
        if (visible.size <= 1) return emptyList()

        val groups = mutableListOf<DuplicateContactGroup>()
        val byPhone = linkedMapOf<String, MutableList<Contact>>()
        visible.forEach { c ->
            c.phoneNumbers.forEach { num ->
                val tail = normalizeNumberDigits(num).takeLast(10)
                if (tail.length >= 7) {
                    byPhone.getOrPut(tail) { mutableListOf() }.add(c)
                }
            }
        }
        byPhone.forEach { (key, list) ->
            val unique = list.distinctBy { it.id }
            if (unique.size > 1) {
                groups.add(DuplicateContactGroup(key, "Shared phone ($key)", unique))
            }
        }

        val byName = visible
            .filter { it.name.trim().length >= 3 }
            .groupBy { it.name.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ") }
        byName.forEach { (key, list) ->
            if (list.size > 1 && groups.none { g -> g.contacts.map { it.id }.toSet() == list.map { it.id }.toSet() }) {
                groups.add(DuplicateContactGroup(key, "Identical name", list))
            }
        }
        return groups.take(15)
    }

    fun previewMerge(context: Context, queryOrId: String): MergePreview? {
        val duplicates = findDuplicates(context)
        val group = duplicates.firstOrNull { g ->
            g.contacts.any {
                it.id == queryOrId || it.name.contains(queryOrId, ignoreCase = true)
            }
        } ?: duplicates.firstOrNull() ?: return null

        val sorted = group.contacts.sortedByDescending {
            it.phoneNumbers.size + it.emails.size + (if (it.photoUri != null) 2 else 0)
        }
        val primary = sorted.first()
        val others = sorted.drop(1)
        val allPhones = (listOf(primary) + others).flatMap { it.phoneNumbers }.distinct()
        val allPhoneEntries = (listOf(primary) + others).flatMap { it.phones }.distinctBy { normalizeNumberDigits(it.number) }
        val allEmails = (listOf(primary) + others).flatMap { it.emails }.distinct()
        val allNotes = (listOf(primary) + others).mapNotNull { it.note?.takeIf { n -> n.isNotBlank() } }.distinct().joinToString(" | ")
        val merged = primary.copy(
            phoneNumbers = allPhones,
            phones = allPhoneEntries,
            emails = allEmails,
            note = allNotes.ifBlank { primary.note }
        )
        return MergePreview(primary, others, merged, others.map { it.id })
    }

    fun createContact(
        context: Context,
        name: String,
        phone: String,
        email: String? = null,
        note: String? = null
    ): ContactMutationResult {
        val r = repo() ?: return ContactMutationResult(false, "Contacts service unavailable.", "No repository")
        val cleanName = PromptSanitizer.sanitizeInline(name, 64)
        val cleanPhone = phone.trim()
        if (cleanName.isBlank() || cleanPhone.isBlank()) {
            return ContactMutationResult(false, "Contact name and phone number are both required.", "Invalid input")
        }
        val newContact = Contact(
            id = "",
            name = cleanName,
            phoneNumbers = listOf(cleanPhone),
            phones = listOf(ContactPhone(number = cleanPhone)),
            emails = listOfNotNull(email?.trim()?.takeIf { it.isNotBlank() }),
            note = note?.trim()?.takeIf { it.isNotBlank() }
        )
        val saved = runCatching {
            r.saveContact(contact = newContact)
            true
        }.getOrDefault(false)
        if (!saved) {
            return ContactMutationResult(false, "Failed to save contact $cleanName.", "Save exception")
        }
        val verified = runCatching { r.getContactByNumber(cleanPhone) }.getOrNull()
        val undoPayload = verified?.let {
            runCatching { "DELETE:${json.encodeToString(it)}" }.getOrNull()
        }
        val verifyNote = if (verified != null) "Verified in Contacts (#${verified.id})" else "Saved to Contacts provider"
        return ContactMutationResult(
            success = true,
            summary = "Saved contact $cleanName ($cleanPhone).",
            verificationNote = verifyNote,
            affectedContact = verified ?: newContact,
            undoSnapshotJson = undoPayload
        )
    }

    fun editContact(
        context: Context,
        contactId: String,
        newName: String? = null,
        newPhone: String? = null,
        newNote: String? = null
    ): ContactMutationResult {
        val appCtx = context.applicationContext
        val r = repo() ?: return ContactMutationResult(false, "Contacts service unavailable.", "No repository")
        val original = getVisibleContactById(appCtx, contactId)
            ?: return ContactMutationResult(false, "Contact not found or protected.", "Lookup failed")

        val updatedName = newName?.trim()?.takeIf { it.isNotBlank() } ?: original.name
        val updatedPhones = if (!newPhone.isNullOrBlank()) {
            listOf(newPhone.trim())
        } else {
            original.phoneNumbers
        }
        val updatedPhoneObjs = if (!newPhone.isNullOrBlank()) {
            listOf(ContactPhone(number = newPhone.trim()))
        } else {
            original.phones
        }
        val updated = original.copy(
            name = updatedName,
            phoneNumbers = updatedPhones,
            phones = updatedPhoneObjs,
            note = newNote?.trim() ?: original.note
        )
        val ok = runCatching {
            r.saveContact(contact = updated, updateAllAccounts = true, originalContact = original)
            true
        }.getOrDefault(false)
        if (!ok) {
            return ContactMutationResult(false, "Could not update ${original.name}.", "Save failed")
        }
        val reread = getVisibleContactById(appCtx, contactId)
        val verified = reread != null && reread.name.equals(updatedName, ignoreCase = true)
        val undoPayload = runCatching { "RESTORE:${json.encodeToString(original)}" }.getOrNull()
        return ContactMutationResult(
            success = true,
            summary = "Updated contact $updatedName.",
            verificationNote = if (verified) "Verified updated contact" else "Update applied",
            affectedContact = reread ?: updated,
            undoSnapshotJson = undoPayload
        )
    }

    fun deleteContact(context: Context, contactId: String): ContactMutationResult {
        val appCtx = context.applicationContext
        val r = repo() ?: return ContactMutationResult(false, "Contacts service unavailable.", "No repository")
        val original = getVisibleContactById(appCtx, contactId)
            ?: return ContactMutationResult(false, "Contact not found or protected.", "Lookup failed")

        val undoPayload = runCatching { "RECREATE:${json.encodeToString(original)}" }.getOrNull()
        val ok = runCatching {
            r.deleteContact(contactId)
            true
        }.getOrDefault(false)
        if (!ok) {
            return ContactMutationResult(false, "Failed to delete ${original.name}.", "Delete exception")
        }
        val stillPresent = runCatching { r.getContactById(contactId) != null }.getOrDefault(false)
        return ContactMutationResult(
            success = !stillPresent,
            summary = if (!stillPresent) "Deleted contact ${original.name}." else "Could not remove ${original.name}.",
            verificationNote = if (!stillPresent) "Verified removed from Contacts" else "Contact still present",
            affectedContact = original,
            undoSnapshotJson = if (!stillPresent) undoPayload else null
        )
    }

    fun undoMutation(context: Context, undoPayload: String): String? {
        val r = repo() ?: return null
        return when {
            undoPayload.startsWith("RECREATE:") -> {
                val c = runCatching { json.decodeFromString<Contact>(undoPayload.removePrefix("RECREATE:")) }.getOrNull()
                    ?: return null
                runCatching {
                    r.saveContact(contact = c.copy(id = ""))
                    "Restored deleted contact ${c.name}"
                }.getOrNull()
            }
            undoPayload.startsWith("RESTORE:") -> {
                val c = runCatching { json.decodeFromString<Contact>(undoPayload.removePrefix("RESTORE:")) }.getOrNull()
                    ?: return null
                val curr = getVisibleContactById(context, c.id)
                runCatching {
                    r.saveContact(contact = c, updateAllAccounts = true, originalContact = curr)
                    "Reverted changes to ${c.name}"
                }.getOrNull()
            }
            undoPayload.startsWith("DELETE:") -> {
                val c = runCatching { json.decodeFromString<Contact>(undoPayload.removePrefix("DELETE:")) }.getOrNull()
                    ?: return null
                runCatching {
                    r.deleteContact(c.id)
                    "Removed created contact ${c.name}"
                }.getOrNull()
            }
            else -> null
        }
    }

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)
        for (i in a.indices) {
            curr[0] = i + 1
            for (j in b.indices) {
                val cost = if (a[i] == b[j]) 0 else 1
                curr[j + 1] = min(min(curr[j] + 1, prev[j + 1] + 1), prev[j] + cost)
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[b.length]
    }
}
