package com.modiprincekr.thedialer.ghost.automation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.util.Log
import androidx.core.content.ContextCompat
import com.modiprincekr.thedialer.ghost.ghostGraph
import com.modiprincekr.thedialer.ghost.service.WorkProfileService

class WorkProfileReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in ACTIONS) return
        Log.d(TAG, "Received ${intent.action}")
        val graph = context.ghostGraph
        if (!graph.state.workProfileTriggerEnabled.value) return
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) WorkProfileService.update(context)
        val pendingResult = goAsync()
        graph.actions.launch {
            try {
                syncWithWorkProfile()
            } catch (error: Exception) {
                Log.e(TAG, "Handling ${intent.action} failed", error)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "GhostWorkProfile"

        fun register(context: Context): WorkProfileReceiver {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_MANAGED_PROFILE_AVAILABLE)
                addAction(Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE)
            }
            return WorkProfileReceiver().also {
                ContextCompat.registerReceiver(context, it, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            }
        }

        private val ACTIONS = setOf(
            Intent.ACTION_MANAGED_PROFILE_AVAILABLE,
            Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE,
            Intent.ACTION_BOOT_COMPLETED
        )
    }
}
