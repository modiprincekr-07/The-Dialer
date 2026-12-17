package com.modiprincekr.thedialer.ai.core

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.modiprincekr.thedialer.ai.security.HiddenContactGuard

/**
 * Centralized runtime permission & privacy-gate checks for Oie Ai tool executions.
 */
object PermissionManager {

    fun hasCallLogPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED

    fun hasContactsPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    fun hasContactsWritePermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED

    fun hasSmsReadPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED

    fun hasSmsSendPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED

    fun hasCallPhonePermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED

    fun hasRecordAudioPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    fun checkToolRequirement(context: Context, canonicalToolName: String): String? = when (canonicalToolName) {
        "call.last", "call.history", "call.missed", "privacy.block_number" ->
            if (hasCallLogPermission(context)) null else "Call log permission is required."
        "contact.search", "contact.find_duplicates", "contact.merge_preview" ->
            if (hasContactsPermission(context)) null else "Contacts read permission is required."
        "contact.create", "contact.edit", "contact.delete" ->
            if (hasContactsPermission(context) && hasContactsWritePermission(context)) null
            else "Contacts read & write permission is required."
        "finance.summary", "finance.transactions", "finance.recharge_history",
        "sms.search", "sms.find_otp", "sms.conversation" ->
            if (hasSmsReadPermission(context)) null else "SMS permission is required."
        else -> null
    }

    fun canAccessHiddenContacts(): Boolean = HiddenContactGuard.isHiddenAccessUnlocked()
}
