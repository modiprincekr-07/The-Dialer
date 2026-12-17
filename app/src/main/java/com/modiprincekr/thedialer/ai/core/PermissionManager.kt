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

    fun hasSmsReadPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED

    fun hasSmsSendPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED

    fun hasCallPhonePermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED

    fun hasRecordAudioPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    fun checkToolRequirement(context: Context, toolName: String): String? = when (toolName) {
        "get_last_call", "get_call_history", "get_missed_calls" ->
            if (hasCallLogPermission(context)) null else "Call log permission is required."
        "lookup_contact" ->
            if (hasContactsPermission(context)) null else "Contacts permission is required."
        "get_finance_summary", "summarize_unread_sms" ->
            if (hasSmsReadPermission(context)) null else "SMS permission is required."
        "block_number" ->
            if (hasCallLogPermission(context)) null else "Call log permission is required to identify the caller."
        else -> null
    }

    fun canAccessHiddenContacts(): Boolean = HiddenContactGuard.isHiddenAccessUnlocked()
}
