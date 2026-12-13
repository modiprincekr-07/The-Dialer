package com.modiprincekr.thedialer.ghost.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.modiprincekr.thedialer.MainActivity
import com.modiprincekr.thedialer.R
import com.modiprincekr.thedialer.ghost.GhostEngine

object StatusNotificationManager {

    private const val CHANNEL_STATUS = "ghost_mode_status"
    private const val CHANNEL_ATTENTION = "ghost_mode_attention"
    private const val NOTIFICATION_ID = 29001
    private const val REQUEST_CONTENT = 2910
    private const val REQUEST_TURN_OFF = 2911
    private const val REQUEST_REAPPLY = 2912

    fun update(
        context: Context,
        isOn: Boolean,
        showStatus: Boolean,
        sinceMs: Long,
        needsReapply: Boolean,
        needsRestart: Boolean = false
    ) {
        val manager = NotificationManagerCompat.from(context)
        val attention = needsReapply || needsRestart
        if (!isOn || (!showStatus && !attention)) {
            manager.cancel(NOTIFICATION_ID)
            return
        }
        createChannels(context)

        val builder = NotificationCompat.Builder(context, if (attention) CHANNEL_ATTENTION else CHANNEL_STATUS)
            .setSmallIcon(R.drawable.ic_ghost)
            .setColor(ContextCompat.getColor(context, R.color.ghost_accent))
            .setContentIntent(contentIntent(context))
            .setOngoing(!attention)
            .setSilent(!attention)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(
                R.drawable.ic_ghost,
                context.getString(R.string.ghost_notification_action_turn_off),
                actionIntent(context, NotificationActionReceiver.ACTION_TURN_OFF, REQUEST_TURN_OFF)
            )

        if (needsReapply) {
            builder
                .setContentTitle(context.getString(R.string.ghost_notification_reapply_title))
                .setContentText(context.getString(R.string.ghost_notification_reapply_text))
                .setStyle(NotificationCompat.BigTextStyle().bigText(context.getString(R.string.ghost_notification_reapply_text)))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .addAction(
                    R.drawable.ic_ghost,
                    context.getString(R.string.ghost_action_reapply),
                    actionIntent(context, NotificationActionReceiver.ACTION_REAPPLY, REQUEST_REAPPLY)
                )
        } else if (needsRestart) {
            builder
                .setContentTitle(context.getString(R.string.ghost_notification_restart_title))
                .setContentText(context.getString(R.string.ghost_notification_restart_text))
                .setStyle(NotificationCompat.BigTextStyle().bigText(context.getString(R.string.ghost_notification_restart_text)))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        } else {
            builder
                .setContentTitle(context.getString(R.string.ghost_notification_title_on))
                .setContentText(context.getString(R.string.ghost_notification_text_on))
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setWhen(if (sinceMs > 0) sinceMs else System.currentTimeMillis())
                .setShowWhen(true)
                .setUsesChronometer(true)
        }

        try {
            manager.notify(NOTIFICATION_ID, builder.build())
        } catch (_: SecurityException) {
        }
    }

    private fun contentIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            REQUEST_CONTENT,
            Intent(context, MainActivity::class.java)
                .putExtra(GhostEngine.EXTRA_OPEN_GHOST_MODE, true)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

    private fun actionIntent(context: Context, action: String, requestCode: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, NotificationActionReceiver::class.java).setAction(action),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

    private fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_STATUS,
                context.getString(R.string.ghost_notification_channel_status),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.ghost_notification_channel_status_desc)
                setShowBadge(false)
            }
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ATTENTION,
                context.getString(R.string.ghost_notification_channel_attention),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.ghost_notification_channel_attention_desc)
            }
        )
    }
}
