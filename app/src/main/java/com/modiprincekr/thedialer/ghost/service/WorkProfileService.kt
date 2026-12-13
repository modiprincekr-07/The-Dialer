package com.modiprincekr.thedialer.ghost.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.modiprincekr.thedialer.MainActivity
import com.modiprincekr.thedialer.R
import com.modiprincekr.thedialer.ghost.GhostEngine
import com.modiprincekr.thedialer.ghost.automation.WorkProfileReceiver
import com.modiprincekr.thedialer.ghost.ghostGraph
import com.modiprincekr.thedialer.ghost.system.WorkProfile

class WorkProfileService : Service() {

    private var receiver: WorkProfileReceiver? = null

    override fun onCreate() {
        super.onCreate()
        receiver = WorkProfileReceiver.register(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannel(this)
        try {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification(this),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } catch (error: IllegalStateException) {
            Log.w(TAG, "Could not move the work profile service to the foreground", error)
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        receiver?.let(::unregisterReceiver)
        receiver = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val TAG = "GhostWorkProfile"
        const val CHANNEL_ID = "ghost_mode_work_profile"
        private const val NOTIFICATION_ID = 29002
        private const val REQUEST_CONTENT = 2920

        fun update(context: Context) {
            val appContext = context.applicationContext
            val wanted = appContext.ghostGraph.state.workProfileTriggerEnabled.value && WorkProfile.exists(appContext)
            val intent = Intent(appContext, WorkProfileService::class.java)
            try {
                if (wanted) ContextCompat.startForegroundService(appContext, intent) else appContext.stopService(intent)
            } catch (error: IllegalStateException) {
                Log.w(TAG, "Could not start the work profile service from the background", error)
            }
        }

        private fun notification(context: Context): Notification =
            NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_ghost)
                .setColor(ContextCompat.getColor(context, R.color.ghost_accent))
                .setContentTitle(context.getString(R.string.ghost_notification_work_profile_title))
                .setContentText(context.getString(R.string.ghost_notification_work_profile_text))
                .setContentIntent(
                    PendingIntent.getActivity(
                        context,
                        REQUEST_CONTENT,
                        Intent(context, MainActivity::class.java)
                            .putExtra(GhostEngine.EXTRA_OPEN_GHOST_MODE, true)
                            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                    )
                )
                .setOngoing(true)
                .setSilent(true)
                .setPriority(NotificationCompat.PRIORITY_MIN)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .build()

        private fun createChannel(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.ghost_notification_channel_work_profile),
                    NotificationManager.IMPORTANCE_MIN
                ).apply {
                    description = context.getString(R.string.ghost_notification_channel_work_profile_desc)
                    setShowBadge(false)
                }
            )
        }
    }
}
