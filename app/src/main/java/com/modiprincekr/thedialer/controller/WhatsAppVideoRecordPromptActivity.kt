package com.modiprincekr.thedialer.controller

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

/**
 * Transparent activity that requests MediaProjection permission from the user
 * and forwards the grant token to [WhatsAppCallBubbleService].
 */
class WhatsAppVideoRecordPromptActivity : ComponentActivity() {

    private val captureLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val serviceIntent = Intent(this, WhatsAppCallBubbleService::class.java).apply {
                action = WhatsAppCallBubbleService.ACTION_START_VIDEO_RECORDING
                putExtra(WhatsAppCallBubbleService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(WhatsAppCallBubbleService.EXTRA_RESULT_DATA, result.data)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }
        }
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
        if (mpm == null) {
            finish()
            return
        }
        try {
            captureLauncher.launch(mpm.createScreenCaptureIntent())
        } catch (_: Exception) {
            finish()
        }
    }
}
