package com.modiprincekr.thedialer.controller

import android.net.Uri
import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import androidx.annotation.RequiresApi
import com.modiprincekr.thedialer.controller.util.BlockedNumbersManager
import com.modiprincekr.thedialer.controller.util.GlobalSpamEngine
import com.modiprincekr.thedialer.controller.util.MissedCallDurationStore
import com.modiprincekr.thedialer.controller.util.PreferenceManager

/**
 * Android CallScreeningService integrating Rivo's local BlockedNumbersManager
 * and the 3-layer GlobalSpamEngine before the ring begins.
 */
@RequiresApi(Build.VERSION_CODES.N)
class RivoCallScreeningService : CallScreeningService() {

    override fun onScreenCall(callDetails: Call.Details) {
        val handle = callDetails.handle?.schemeSpecificPart
            ?.let { Uri.decode(it) }
            .orEmpty()

        val directionIncoming = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            callDetails.callDirection == Call.Details.DIRECTION_INCOMING
        } else {
            true
        }

        if (!directionIncoming) {
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }

        val prefs = PreferenceManager(applicationContext)

        if (handle.isBlank() && prefs.getBoolean(PreferenceManager.KEY_SILENCE_UNKNOWN, false)) {
            respondToCall(
                callDetails,
                CallResponse.Builder()
                    .setDisallowCall(true)
                    .setRejectCall(true)
                    .setSkipNotification(true)
                    .build()
            )
            return
        }

        if (handle.isNotBlank() && BlockedNumbersManager.isBlocked(this, prefs, handle)) {
            val callDate = callDetails.creationTimeMillis.takeIf { it > 0 } ?: System.currentTimeMillis()
            MissedCallDurationStore.saveDuration(this, handle, callDate, 1L)
            MissedCallDurationStore.updateProviderBlockedCall(this, handle, 1L, callDate)
            respondToCall(
                callDetails,
                CallResponse.Builder()
                    .setDisallowCall(true)
                    .setRejectCall(true)
                    .setSkipNotification(true)
                    .build()
            )
            return
        }

        val eval = runCatching { GlobalSpamEngine.evaluate(this, handle) }.getOrNull()
        if (eval != null && eval.isSpam && eval.shouldBlock) {
            runCatching {
                val callDate = callDetails.creationTimeMillis.takeIf { it > 0 } ?: System.currentTimeMillis()
                MissedCallDurationStore.saveDuration(this, handle, callDate, 1L)
                MissedCallDurationStore.updateProviderBlockedCall(this, handle, 1L, callDate)
            }
            respondToCall(
                callDetails,
                CallResponse.Builder()
                    .setDisallowCall(true)
                    .setRejectCall(true)
                    .setSkipNotification(true)
                    .build()
            )
            return
        }

        // In WARN mode or clean calls: allow call through; WARN badge was cached by evaluate()
        respondToCall(callDetails, CallResponse.Builder().build())
    }
}
