package com.modiprincekr.thedialer.controller

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.AudioManager
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Environment
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.coolappstore.everdialer.by.svhp.feature.AppFeatures
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.view.theme.Rivo4Theme
import kotlinx.coroutines.*
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class WhatsAppCallBubbleService : Service() {

    companion object {
        const val ACTION_SHOW_WHATSAPP_BUBBLE = "com.modiprincekr.thedialer.ACTION_SHOW_WHATSAPP_BUBBLE"
        const val ACTION_HIDE_WHATSAPP_BUBBLE = "com.modiprincekr.thedialer.ACTION_HIDE_WHATSAPP_BUBBLE"
        const val ACTION_START_VIDEO_RECORDING = "com.modiprincekr.thedialer.ACTION_START_VIDEO_RECORDING"
        const val ACTION_STOP_VIDEO_RECORDING = "com.modiprincekr.thedialer.ACTION_STOP_VIDEO_RECORDING"

        const val EXTRA_CALLER_NAME = "caller_name"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"

        private const val CHANNEL_ID = "wa_call_bubble_channel"
        private const val NOTIF_ID = 9182
    }

    private lateinit var wm: WindowManager
    private var bubbleView: ComposeView? = null
    private val lifecycleOwner = ServiceLifecycleOwner()
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private val callerNameState = mutableStateOf("WhatsApp Call")
    private val isExpandedState = mutableStateOf(false)
    private val isVoiceRecordingState = mutableStateOf(false)
    private val isVideoRecordingState = mutableStateOf(false)
    private val elapsedSecondsState = mutableStateOf(0)

    private var timerJob: Job? = null

    // Video recording components
    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var mediaRecorder: MediaRecorder? = null
    private var currentVideoFile: File? = null

    private val bubbleParams = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = 24
        y = 360
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        lifecycleOwner.onCreate()
        createNotificationChannel()
        ensureForegroundService()

        // Observe voice recording state from AppFeatures
        scope.launch {
            AppFeatures.isCurrentlyRecordingFlow().collect { active ->
                isVoiceRecordingState.value = active
                updateTimerState()
            }
        }
    }

    private fun ensureForegroundService() {
        try {
            val notif = buildForegroundNotification()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    if (isVideoRecordingState.value) {
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE or
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION or
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                    } else {
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                    }
                } else {
                    if (isVideoRecordingState.value) {
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION or
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                    } else {
                        0
                    }
                }
                startForeground(NOTIF_ID, notif, type)
            } else {
                startForeground(NOTIF_ID, notif)
            }
        } catch (_: Exception) {}
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "WhatsApp Call Assistant",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows floating recording bubble during WhatsApp calls"
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    private fun buildForegroundNotification(): Notification {
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        return builder
            .setContentTitle("WhatsApp Call Assistant")
            .setContentText("Call recording bubble active")
            .setSmallIcon(android.R.drawable.ic_menu_call)
            .setOngoing(true)
            .build()
    }

    private fun getSavedPosition(): Pair<Int, Int> {
        val prefs = PreferenceManager(this)
        val displayMetrics = resources.displayMetrics
        val screenW = displayMetrics.widthPixels
        val screenH = displayMetrics.heightPixels

        val defaultX = 24
        val defaultY = 360

        val rawX = prefs.getInt(PreferenceManager.KEY_WA_CALL_BUBBLE_POS_X, defaultX)
        val rawY = prefs.getInt(PreferenceManager.KEY_WA_CALL_BUBBLE_POS_Y, defaultY)

        val clampedX = rawX.coerceIn(0, (screenW - 120).coerceAtLeast(0))
        val clampedY = rawY.coerceIn(0, (screenH - 120).coerceAtLeast(0))
        return Pair(clampedX, clampedY)
    }

    private fun savePosition(x: Int, y: Int) {
        val prefs = PreferenceManager(this)
        prefs.setInt(PreferenceManager.KEY_WA_CALL_BUBBLE_POS_X, x)
        prefs.setInt(PreferenceManager.KEY_WA_CALL_BUBBLE_POS_Y, y)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_SHOW_WHATSAPP_BUBBLE
        when (action) {
            ACTION_HIDE_WHATSAPP_BUBBLE -> {
                cleanupAndStop()
                return START_NOT_STICKY
            }
            ACTION_START_VIDEO_RECORDING -> {
                val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, 0) ?: 0
                val data = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent?.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent?.getParcelableExtra(EXTRA_RESULT_DATA)
                }
                if (resultCode != 0 && data != null) {
                    startVideoRecordingInternal(resultCode, data)
                }
            }
            ACTION_STOP_VIDEO_RECORDING -> {
                stopVideoRecordingInternal()
            }
            ACTION_SHOW_WHATSAPP_BUBBLE -> {
                ensureForegroundService()
                val caller = intent?.getStringExtra(EXTRA_CALLER_NAME)
                if (!caller.isNullOrBlank()) {
                    callerNameState.value = caller
                }
                if (bubbleView == null) {
                    if (Settings.canDrawOverlays(this)) {
                        createBubble()
                    } else {
                        stopSelf()
                        return START_NOT_STICKY
                    }
                }
            }
        }
        return START_STICKY
    }

    private fun createBubble() {
        val (savedX, savedY) = getSavedPosition()
        bubbleParams.x = savedX
        bubbleParams.y = savedY

        val cv = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setContent {
                Rivo4Theme {
                    WhatsAppBubbleContent(
                        callerName = callerNameState.value,
                        isExpanded = isExpandedState.value,
                        isVoiceRecording = isVoiceRecordingState.value,
                        isVideoRecording = isVideoRecordingState.value,
                        elapsedSeconds = elapsedSecondsState.value,
                        onToggleExpand = { isExpandedState.value = !isExpandedState.value },
                        onStartVoiceRecord = { startVoiceRecording() },
                        onStartVideoRecord = { startVideoRecordPrompt() },
                        onStopRecording = {
                            if (isVideoRecordingState.value) {
                                stopVideoRecordingInternal()
                            }
                            if (isVoiceRecordingState.value) {
                                stopVoiceRecording()
                            }
                        },
                        onDismiss = { cleanupAndStop() }
                    )
                }
            }
        }
        bubbleView = cv
        try {
            wm.addView(cv, bubbleParams)
            startAudioManagerObservation()
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private fun updateTimerState() {
        val isRecording = isVoiceRecordingState.value || isVideoRecordingState.value
        if (isRecording && timerJob == null) {
            elapsedSecondsState.value = 0
            timerJob = scope.launch {
                while (isActive) {
                    delay(1000)
                    elapsedSecondsState.value += 1
                }
            }
        } else if (!isRecording) {
            timerJob?.cancel()
            timerJob = null
            elapsedSecondsState.value = 0
        }
    }

    private fun startVoiceRecording() {
        AppFeatures.startVoiceRecording(this, callerNameState.value)
        Toast.makeText(this, "Recording WhatsApp voice call...", Toast.LENGTH_SHORT).show()
    }

    private fun stopVoiceRecording() {
        AppFeatures.stopVoiceRecording(this)
        Toast.makeText(this, "Voice call recording saved", Toast.LENGTH_SHORT).show()
    }

    private fun startVideoRecordPrompt() {
        val promptIntent = Intent(this, WhatsAppVideoRecordPromptActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(promptIntent)
    }

    private fun startVideoRecordingInternal(resultCode: Int, data: Intent) {
        if (isVideoRecordingState.value) return
        try {
            val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager ?: return
            mediaProjection = mpm.getMediaProjection(resultCode, data)
            ensureForegroundService()

            val displayMetrics = resources.displayMetrics
            val width = (displayMetrics.widthPixels / 2) * 2
            val height = (displayMetrics.heightPixels / 2) * 2
            val dpi = displayMetrics.densityDpi

            val outputDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "TheDialer").apply {
                if (!exists()) mkdirs()
            }
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val cleanName = callerNameState.value.replace(Regex("[^a-zA-Z0-9_]"), "_").take(20)
            val videoFile = File(outputDir, "WA_${cleanName}_$timeStamp.mp4")
            currentVideoFile = videoFile

            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(this)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            try {
                recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            } catch (_: Exception) {}

            recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setOutputFile(videoFile.absolutePath)
            recorder.setVideoSize(width, height)
            recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
            try {
                recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            } catch (_: Exception) {}
            recorder.setVideoEncodingBitRate(6_000_000)
            recorder.setVideoFrameRate(30)
            recorder.prepare()

            virtualDisplay = mediaProjection?.createVirtualDisplay(
                "WhatsAppScreenRecording",
                width, height, dpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                recorder.surface, null, null
            )

            recorder.start()
            mediaRecorder = recorder
            isVideoRecordingState.value = true
            updateTimerState()
            Toast.makeText(this, "Recording WhatsApp video + audio...", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Failed to start video recording: ${e.message}", Toast.LENGTH_LONG).show()
            stopVideoRecordingInternal()
        }
    }

    private fun stopVideoRecordingInternal() {
        if (!isVideoRecordingState.value && mediaRecorder == null) return
        try {
            mediaRecorder?.stop()
        } catch (_: Exception) {}
        try {
            mediaRecorder?.reset()
            mediaRecorder?.release()
        } catch (_: Exception) {}
        mediaRecorder = null

        try {
            virtualDisplay?.release()
        } catch (_: Exception) {}
        virtualDisplay = null

        try {
            mediaProjection?.stop()
        } catch (_: Exception) {}
        mediaProjection = null

        isVideoRecordingState.value = false
        updateTimerState()
        ensureForegroundService()

        val savedPath = currentVideoFile?.absolutePath
        if (savedPath != null) {
            Toast.makeText(this, "Video saved: $savedPath", Toast.LENGTH_LONG).show()
        }
        currentVideoFile = null
    }

    private var audioPollerJob: Job? = null

    private fun startAudioManagerObservation() {
        audioPollerJob?.cancel()
        audioPollerJob = scope.launch(Dispatchers.Default) {
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return@launch
            var normalModeCount = 0
            while (isActive) {
                delay(2000)
                val mode = audioManager.mode
                if (mode != AudioManager.MODE_IN_COMMUNICATION && mode != AudioManager.MODE_IN_CALL) {
                    normalModeCount++
                    if (normalModeCount >= 2 && !isVideoRecordingState.value && !isVoiceRecordingState.value) {
                        withContext(Dispatchers.Main) {
                            cleanupAndStop()
                        }
                        break
                    }
                } else {
                    normalModeCount = 0
                }
            }
        }
    }

    private fun cleanupAndStop() {
        audioPollerJob?.cancel()
        audioPollerJob = null
        if (isVideoRecordingState.value) {
            stopVideoRecordingInternal()
        }
        timerJob?.cancel()
        timerJob = null
        if (bubbleView != null) {
            try {
                wm.removeView(bubbleView)
            } catch (_: Exception) {}
            bubbleView = null
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        cleanupAndStop()
        lifecycleOwner.onDestroy()
        scope.cancel()
        super.onDestroy()
    }

    @Composable
    private fun WhatsAppBubbleContent(
        callerName: String,
        isExpanded: Boolean,
        isVoiceRecording: Boolean,
        isVideoRecording: Boolean,
        elapsedSeconds: Int,
        onToggleExpand: () -> Unit,
        onStartVoiceRecord: () -> Unit,
        onStartVideoRecord: () -> Unit,
        onStopRecording: () -> Unit,
        onDismiss: () -> Unit
    ) {
        val isRecording = isVoiceRecording || isVideoRecording
        val waGreen = Color(0xFF25D366)
        val waDarkGreen = Color(0xFF075E54)

        // Pulsing record dot
        val pulseTransition = rememberInfiniteTransition(label = "pulse")
        val pulseScale by pulseTransition.animateFloat(
            initialValue = 0.85f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dotPulse"
        )

        val minutes = elapsedSeconds / 60
        val seconds = elapsedSeconds % 60
        val timerString = String.format(Locale.US, "%02d:%02d", minutes, seconds)

        Box(
            modifier = Modifier
                .wrapContentSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var dragged = false
                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            val delta = change.position - change.previousPosition
                            if (!dragged && (change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                                dragged = true
                            }
                            if (dragged) {
                                change.consume()
                                bubbleParams.x = (bubbleParams.x + delta.x.toInt()).coerceAtLeast(0)
                                bubbleParams.y = (bubbleParams.y + delta.y.toInt()).coerceAtLeast(0)
                                savePosition(bubbleParams.x, bubbleParams.y)
                                try {
                                    bubbleView?.let { wm.updateViewLayout(it, bubbleParams) }
                                } catch (_: Exception) {}
                            }
                            if (!change.pressed) break
                        } while (true)
                    }
                }
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.95f),
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
                border = androidx.compose.foundation.BorderStroke(1.dp, waGreen.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header Row: Bubble Icon + Text + Expand/Collapse
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onToggleExpand() }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        // WhatsApp Icon Badge
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(waGreen),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isRecording) Icons.Rounded.Videocam else Icons.Rounded.Call,
                                contentDescription = "WhatsApp Call",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        if (isRecording) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .graphicsLayer(scaleX = pulseScale, scaleY = pulseScale)
                                    .clip(CircleShape)
                                    .background(Color.Red)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = timerString,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        } else {
                            Text(
                                text = callerName.take(14),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // Dismiss button
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // Expanded Actions Panel
                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = callerName,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            if (isRecording) {
                                Button(
                                    onClick = onStopRecording,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.error,
                                        contentColor = MaterialTheme.colorScheme.onError
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Stop,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Stop Recording", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Voice Call Record Button
                                    FilledTonalButton(
                                        onClick = {
                                            onStartVoiceRecord()
                                            onToggleExpand()
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Mic,
                                            contentDescription = null,
                                            tint = waDarkGreen,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Voice", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }

                                    // Video + Audio Record Button
                                    Button(
                                        onClick = {
                                            onStartVideoRecord()
                                            onToggleExpand()
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = waGreen,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(16.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Videocam,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Video+Audio", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
