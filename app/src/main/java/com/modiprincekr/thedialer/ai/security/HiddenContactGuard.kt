package com.modiprincekr.thedialer.ai.security

import android.content.Context
import android.os.SystemClock
import com.modiprincekr.thedialer.controller.util.ContactsHiderManager
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.controller.util.numbersLikelyMatch
import com.modiprincekr.thedialer.modal.data.CallLogEntry
import com.modiprincekr.thedialer.modal.data.Contact

/**
 * Ensures Contacts Hider entries (both contact IDs and backed-up hidden numbers) are
 * never surfaced through AI queries, birthday lookups, or voice/text dialing tools unless
 * the caller explicitly unlocks a short-lived authenticated session.
 */
object HiddenContactGuard {

    @Volatile
    private var authenticatedUntilElapsedMs: Long = 0L

    fun isHiddenAccessUnlocked(): Boolean =
        SystemClock.elapsedRealtime() < authenticatedUntilElapsedMs

    fun grantTemporaryUnlock(durationMs: Long = 120_000L) {
        authenticatedUntilElapsedMs = SystemClock.elapsedRealtime() + durationMs.coerceIn(10_000L, 600_000L)
    }

    fun lockHiddenAccess() {
        authenticatedUntilElapsedMs = 0L
    }

    fun hiddenContactIds(context: Context): Set<String> {
        if (isHiddenAccessUnlocked()) return emptySet()
        val prefs = PreferenceManager(context.applicationContext)
        return ContactsHiderManager.getHiddenIds(prefs)
    }

    fun hiddenPhoneNumbers(context: Context): Set<String> {
        if (isHiddenAccessUnlocked()) return emptySet()
        val prefs = PreferenceManager(context.applicationContext)
        val hiddenIds = ContactsHiderManager.getHiddenIds(prefs)
        val backedUp = ContactsHiderManager.getBackedUpContacts(prefs)
        val out = LinkedHashSet<String>()
        backedUp.values.forEach { contact ->
            out.addAll(contact.phoneNumbers.filter { it.isNotBlank() })
        }
        if (hiddenIds.isNotEmpty()) {
            backedUp.filterKeys { it in hiddenIds }.values.forEach { contact ->
                out.addAll(contact.phoneNumbers.filter { it.isNotBlank() })
            }
        }
        return out
    }

    fun filterVisibleContacts(context: Context, contacts: List<Contact>): List<Contact> {
        if (isHiddenAccessUnlocked()) return contacts
        val hiddenIds = hiddenContactIds(context)
        val hiddenPhones = hiddenPhoneNumbers(context)
        if (hiddenIds.isEmpty() && hiddenPhones.isEmpty()) return contacts
        return contacts.filterNot { contact ->
            (hiddenIds.isNotEmpty() && contact.id in hiddenIds) ||
                (hiddenPhones.isNotEmpty() && contact.phoneNumbers.any { p ->
                    hiddenPhones.any { hp -> numbersLikelyMatch(p, hp) }
                })
        }
    }

    fun filterVisibleCallLogs(context: Context, logs: List<CallLogEntry>, visibleContacts: List<Contact>? = null): List<CallLogEntry> {
        if (isHiddenAccessUnlocked()) return logs
        val hiddenIds = hiddenContactIds(context)
        val hiddenPhones = hiddenPhoneNumbers(context).toMutableSet()
        if (visibleContacts == null && hiddenIds.isNotEmpty()) {
            // Note: CallLogRepository already filters hiddenIds; add backed-up hidden phones as defense-in-depth
        }
        if (hiddenPhones.isEmpty()) return logs
        return logs.filterNot { entry ->
            entry.number.isNotBlank() && hiddenPhones.any { hp -> numbersLikelyMatch(entry.number, hp) }
        }
    }

    fun isContactNameOrNumberHidden(
        context: Context,
        displayName: String? = null,
        phoneNumber: String? = null
    ): Boolean {
        if (isHiddenAccessUnlocked()) return false
        val prefs = PreferenceManager(context.applicationContext)
        val backedUp = ContactsHiderManager.getBackedUpContacts(prefs)
        if (backedUp.isEmpty()) return false
        if (!phoneNumber.isNullOrBlank()) {
            val matchedPhone = backedUp.values.any { c ->
                c.phoneNumbers.any { numbersLikelyMatch(it, phoneNumber) }
            }
            if (matchedPhone) return true
        }
        if (!displayName.isNullOrBlank()) {
            val matchedName = backedUp.values.any { c ->
                c.name.equals(displayName.trim(), ignoreCase = true)
            }
            if (matchedName) return true
        }
        return false
    }
}
