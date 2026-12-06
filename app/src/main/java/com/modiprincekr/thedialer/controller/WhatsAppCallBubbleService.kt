package com.modiprincekr.thedialer.controller

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.graphics.RectF
import android.media.AudioManager
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.coolappstore.everdialer.by.svhp.feature.AppFeatures
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.view.theme.Rivo4Theme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

class WhatsAppCallBubbleService : Service() {

    companion object {
        const val ACTION_SHOW_WHATSAPP_BUBBLE = "com.modiprincekr.thedialer.ACTION_SHOW_WHATSAPP_BUBBLE"
        const val ACTION_TEST_SHOW_WHATSAPP_BUBBLE = "com.modiprincekr.thedialer.ACTION_TEST_SHOW_WHATSAPP_BUBBLE"
        const val ACTION_HIDE_WHATSAPP_BUBBLE = "com.modiprincekr.thedialer.ACTION_HIDE_WHATSAPP_BUBBLE"
        const val ACTION_START_VIDEO_RECORDING = "com.modiprincekr.thedialer.ACTION_START_VIDEO_RECORDING"
        const val ACTION_STOP_VIDEO_RECORDING = "com.modiprincekr.thedialer.ACTION_STOP_VIDEO_RECORDING"
        const val ACTION_VIDEO_PERMISSION_DENIED = "com.modiprincekr.thedialer.ACTION_VIDEO_PERMISSION_DENIED"

        const val EXTRA_CALLER_NAME = "caller_name"
        const val EXTRA_IS_VIDEO = "is_video"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"

        private const val TAG = "WhatsAppCallBubble"
        private const val CHANNEL_ID = "wa_call_bubble_channel"
        private const val NOTIF_ID = 9182
        private const val DEFAULT_CALLER_LABEL = "WhatsApp Call"
    }

    private lateinit var wm: WindowManager
    private var bubbleContainer: DraggableBubbleContainer? = null
    private var composeView: ComposeView? = null
    private var overlayLifecycleOwner: ServiceLifecycleOwner? = null
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private val callerNameState = mutableStateOf(DEFAULT_CALLER_LABEL)
    private val isVideoCallState = mutableStateOf(false)
    private val isExpandedState = mutableStateOf(false)
    private val isVoiceRecordingState = mutableStateOf(false)
    private val isVideoRecordingState = mutableStateOf(false)
    private val elapsedSecondsState = mutableIntStateOf(0)
    private var isTestMode = false

    private var timerJob: Job? = null
    private var audioPollerJob: Job? = null
    private var videoSessionJob: Job? = null
    private var lastForegroundProjectionMode: Boolean? = null

    // Video recording components
    private var activeMediaProjection: MediaProjection? = null
    private var videoRecorder: WhatsAppVideoAudioRecorder? = null
    private var currentVideoOutput: VideoRecordingOutput? = null

    // Plain non-Compose bounds updated only on layout changes for zero-recomposition drag hit-testing.
    private val dragHandleBounds = RectF()

    @SuppressLint("RtlHardcoded")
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
        gravity = Gravity.TOP or Gravity.LEFT
        x = 24
        y = 360
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
        ensureForegroundService(includeMediaProjection = false)

        serviceScope.launch {
            AppFeatures.isCurrentlyRecordingFlow().collect { active ->
                if (isVoiceRecordingState.value != active) {
                    isVoiceRecordingState.value = active
                    updateTimerState()
                }
            }
        }
    }

    private fun ensureForegroundService(includeMediaProjection: Boolean = isVideoRecordingState.value) {
        if (lastForegroundProjectionMode == includeMediaProjection) return
        try {
            val notif = buildForegroundNotification()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val hasMicPerm = ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                val hasSpecialUsePerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    ContextCompat.checkSelfPermission(
                        this,
                        "android.permission.FOREGROUND_SERVICE_SPECIAL_USE"
                    ) == PackageManager.PERMISSION_GRANTED
                } else {
                    false
                }

                if (includeMediaProjection) {
                    val projectionOnly = ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                    val withMic = if (hasMicPerm) {
                        projectionOnly or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                    } else {
                        projectionOnly
                    }
                    try {
                        startForeground(NOTIF_ID, notif, withMic)
                    } catch (e: SecurityException) {
                        Log.e(TAG, "Mic foreground start failed, retrying mediaProjection only", e)
                        startForeground(NOTIF_ID, notif, projectionOnly)
                    }
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    if (hasSpecialUsePerm) {
                        startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
                    } else {
                        Log.w(TAG, "FOREGROUND_SERVICE_SPECIAL_USE not granted; calling startForeground without explicit type")
                        startForeground(NOTIF_ID, notif)
                    }
                } else {
                    startForeground(NOTIF_ID, notif, 0)
                }
            } else {
                startForeground(NOTIF_ID, notif)
            }
            lastForegroundProjectionMode = includeMediaProjection
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start foreground state (includeMediaProjection=$includeMediaProjection)", e)
        }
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
            .setContentText(if (isVideoRecordingState.value) "Recording WhatsApp video call" else "Call recording bubble active")
            .setSmallIcon(android.R.drawable.ic_menu_call)
            .setOngoing(true)
            .build()
    }

    private fun currentScreenSize(): Pair<Int, Int> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = wm.currentWindowMetrics.bounds
            if (bounds.width() > 0 && bounds.height() > 0) {
                return Pair(bounds.width(), bounds.height())
            }
        }
        val dm = resources.displayMetrics
        return Pair(dm.widthPixels, dm.heightPixels)
    }

    private fun getSavedPosition(): Pair<Int, Int> {
        val prefs = PreferenceManager(this)
        val (screenW, screenH) = currentScreenSize()
        val rawX = prefs.getInt(PreferenceManager.KEY_WA_CALL_BUBBLE_POS_X, 24)
        val rawY = prefs.getInt(PreferenceManager.KEY_WA_CALL_BUBBLE_POS_Y, 360)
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

            ACTION_VIDEO_PERMISSION_DENIED -> {
                Toast.makeText(
                    this,
                    "Screen capture permission denied — tap Voice to record audio only",
                    Toast.LENGTH_LONG
                ).show()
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
                    ensureForegroundService(includeMediaProjection = true)
                    startVideoRecordingInternal(resultCode, data)
                } else {
                    Toast.makeText(this, "Unable to start screen recording", Toast.LENGTH_SHORT).show()
                }
            }

            ACTION_STOP_VIDEO_RECORDING -> {
                stopVideoRecordingAsync()
            }

            ACTION_SHOW_WHATSAPP_BUBBLE, ACTION_TEST_SHOW_WHATSAPP_BUBBLE -> {
                val newTestMode = (action == ACTION_TEST_SHOW_WHATSAPP_BUBBLE)
                isTestMode = newTestMode

                val caller = intent?.getStringExtra(EXTRA_CALLER_NAME)?.trim()
                if (!caller.isNullOrBlank()) {
                    val isGeneric = caller.equals(DEFAULT_CALLER_LABEL, ignoreCase = true) ||
                        caller.equals("WhatsApp", ignoreCase = true)
                    val curIsGeneric = callerNameState.value.equals(DEFAULT_CALLER_LABEL, ignoreCase = true) ||
                        callerNameState.value.equals("WhatsApp", ignoreCase = true)
                    if ((!isGeneric || curIsGeneric) && caller != callerNameState.value) {
                        callerNameState.value = caller
                    }
                }
                if (intent?.hasExtra(EXTRA_IS_VIDEO) == true) {
                    val videoFlag = intent.getBooleanExtra(EXTRA_IS_VIDEO, false)
                    if (isVideoCallState.value != videoFlag) {
                        isVideoCallState.value = videoFlag
                    }
                }

                if (isTestMode) {
                    audioPollerJob?.cancel()
                    audioPollerJob = null
                }

                val existingContainer = bubbleContainer
                if (existingContainer != null) {
                    // Bubble already active — deduplicate without recreating view or thrashing layout.
                    if (!isTestMode && audioPollerJob?.isActive != true) {
                        startAudioManagerObservation()
                    }
                    return START_STICKY
                }

                ensureForegroundService(includeMediaProjection = isVideoRecordingState.value)
                if (!Settings.canDrawOverlays(this)) {
                    Log.w(TAG, "SYSTEM_ALERT_WINDOW not granted; cannot display WhatsApp bubble")
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    return START_NOT_STICKY
                }
                createBubble()
            }
        }
        return START_STICKY
    }

    private fun createBubble() {
        if (bubbleContainer != null) return

        val (savedX, savedY) = getSavedPosition()
        bubbleParams.x = savedX
        bubbleParams.y = savedY
        dragHandleBounds.setEmpty()

        val sessionOwner = ServiceLifecycleOwner().also { it.onCreate() }
        overlayLifecycleOwner = sessionOwner

        val container = DraggableBubbleContainer(this).apply {
            setViewTreeLifecycleOwner(sessionOwner)
            setViewTreeSavedStateRegistryOwner(sessionOwner)
            setViewTreeViewModelStoreOwner(sessionOwner)
        }
        val cv = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setViewTreeLifecycleOwner(sessionOwner)
            setViewTreeSavedStateRegistryOwner(sessionOwner)
            setViewTreeViewModelStoreOwner(sessionOwner)
        }

        container.addView(
            cv,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        )
        composeView = cv
        bubbleContainer = container

        try {
            wm.addView(container, bubbleParams)
        } catch (e: Exception) {
            Log.e(TAG, "WindowManager.addView failed for WhatsApp call bubble overlay", e)
            removeBubbleView()
            stopSelf()
            return
        }

        try {
            cv.setContent {
                Rivo4Theme(prefs = remember { PreferenceManager(this@WhatsAppCallBubbleService) }) {
                    WhatsAppBubbleContent(
                        isExpanded = isExpandedState.value,
                        isVoiceRecording = isVoiceRecordingState.value,
                        isVideoRecording = isVideoRecordingState.value,
                        elapsedSecondsState = elapsedSecondsState,
                        onDragHandleBoundsChanged = { rect ->
                            dragHandleBounds.set(rect)
                        },
                        onToggleExpand = {
                            isExpandedState.value = !isExpandedState.value
                        },
                        onStartVoiceRecord = { startVoiceRecording() },
                        onStartVideoRecord = { startVideoRecordPromptOrReuse() },
                        onStopRecording = {
                            if (isVideoRecordingState.value) {
                                stopVideoRecordingAsync()
                            }
                            if (isVoiceRecordingState.value) {
                                stopVoiceRecording()
                            }
                        },
                        onDismiss = { cleanupAndStop() }
                    )
                }
            }
            if (!isTestMode) {
                startAudioManagerObservation()
            }
        } catch (e: Exception) {
            Log.e(TAG, "ComposeView initialization failed for WhatsApp call bubble overlay", e)
            removeBubbleView()
            stopSelf()
        }
    }

    private fun removeBubbleView() {
        val container = bubbleContainer
        val cv = composeView
        if (container != null) {
            runCatching { wm.removeViewImmediate(container) }
                .onFailure { immediateErr ->
                    Log.w(TAG, "removeViewImmediate failed, attempting removeView", immediateErr)
                    runCatching { wm.removeView(container) }
                        .onFailure { removeErr ->
                            Log.e(TAG, "Failed to remove WhatsApp bubble overlay view", removeErr)
                        }
                }
        }
        overlayLifecycleOwner?.onDestroy()
        overlayLifecycleOwner = null

        if (cv != null) {
            runCatching { cv.disposeComposition() }
                .onFailure { Log.e(TAG, "Failed to dispose WhatsApp bubble ComposeView", it) }
            runCatching { cv.setViewTreeLifecycleOwner(null) }
            runCatching { cv.setViewTreeSavedStateRegistryOwner(null) }
            runCatching { cv.setViewTreeViewModelStoreOwner(null) }
        }
        if (container != null) {
            runCatching { container.removeAllViews() }
            runCatching { container.setViewTreeLifecycleOwner(null) }
            runCatching { container.setViewTreeSavedStateRegistryOwner(null) }
            runCatching { container.setViewTreeViewModelStoreOwner(null) }
        }
        composeView = null
        bubbleContainer = null
        dragHandleBounds.setEmpty()
    }

    private fun updateTimerState() {
        val isRecording = isVoiceRecordingState.value || isVideoRecordingState.value
        if (isRecording && timerJob == null) {
            elapsedSecondsState.intValue = 0
            timerJob = serviceScope.launch {
                while (isActive) {
                    delay(1000L)
                    elapsedSecondsState.intValue += 1
                }
            }
        } else if (!isRecording) {
            timerJob?.cancel()
            timerJob = null
            elapsedSecondsState.intValue = 0
        }
    }

    private fun startVoiceRecording() {
        val label = callerNameState.value.takeIf { it.isNotBlank() && it != "Test WhatsApp Call" } ?: "WhatsApp_Call"
        AppFeatures.startVoiceRecording(this, label)
        Toast.makeText(this, "Recording WhatsApp voice call...", Toast.LENGTH_SHORT).show()
    }

    private fun stopVoiceRecording() {
        AppFeatures.stopVoiceRecording(this)
        Toast.makeText(this, "Saved recording to Call Recordings", Toast.LENGTH_LONG).show()
    }

    private fun startVideoRecordPromptOrReuse() {
        if (isVideoRecordingState.value || videoSessionJob?.isActive == true) return
        val cachedProjection = activeMediaProjection
        if (cachedProjection != null) {
            ensureForegroundService(includeMediaProjection = true)
            startVideoRecordingWithProjection(cachedProjection)
            return
        }
        val promptIntent = Intent(this, WhatsAppVideoRecordPromptActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            startActivity(promptIntent)
        } catch (e: Exception) {
            Toast.makeText(this, "Cannot request screen recording: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun startVideoRecordingInternal(resultCode: Int, data: Intent) {
        if (isVideoRecordingState.value || videoSessionJob?.isActive == true) return
        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
        val projection = try {
            mpm?.getMediaProjection(resultCode, data)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to obtain MediaProjection from activity result", e)
            null
        }
        if (projection == null) {
            Toast.makeText(this, "Failed to obtain screen capture session", Toast.LENGTH_LONG).show()
            ensureForegroundService(includeMediaProjection = false)
            return
        }
        activeMediaProjection = projection
        startVideoRecordingWithProjection(projection)
    }

    private fun startVideoRecordingWithProjection(projection: MediaProjection) {
        if (isVideoRecordingState.value || videoSessionJob?.isActive == true) return

        videoSessionJob = serviceScope.launch {
            try {
                // Stop any active voice-only recording first so Shizuku's PCM capture pipe is free.
                if (isVoiceRecordingState.value || AppFeatures.isCurrentlyRecordingFlow().value) {
                    AppFeatures.stopVoiceRecording(this@WhatsAppCallBubbleService)
                    withTimeoutOrNull(800L) {
                        AppFeatures.isCurrentlyRecordingFlow().first { !it }
                    }
                    delay(120L)
                }

                val label = callerNameState.value.takeIf { it.isNotBlank() && it != "Test WhatsApp Call" } ?: "WhatsApp_Video"
                val setupResult = withContext(Dispatchers.IO) {
                    val output = AppFeatures.createVideoRecordingOutput(this@WhatsAppCallBubbleService, label)
                        ?: return@withContext null
                    val shizukuStream = AppFeatures.startShizukuVoipPcmStream(this@WhatsAppCallBubbleService, 48000)
                    val recorder = WhatsAppVideoAudioRecorder(
                        context = this@WhatsAppCallBubbleService,
                        mediaProjection = projection,
                        output = output,
                        shizukuStream = shizukuStream,
                        onStatusMessage = { msg ->
                            serviceScope.launch {
                                Toast.makeText(this@WhatsAppCallBubbleService, msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        onProjectionStopped = {
                            serviceScope.launch {
                                stopVideoRecordingAsync()
                            }
                        }
                    )
                    if (recorder.start()) {
                        Triple(output, recorder, shizukuStream != null)
                    } else {
                        recorder.stop()
                        AppFeatures.deleteVideoRecordingOutput(this@WhatsAppCallBubbleService, output)
                        null
                    }
                }

                if (setupResult == null) {
                    runCatching { projection.stop() }
                    if (activeMediaProjection === projection) activeMediaProjection = null
                    isVideoRecordingState.value = false
                    updateTimerState()
                    ensureForegroundService(includeMediaProjection = false)
                    Toast.makeText(
                        this@WhatsAppCallBubbleService,
                        "Failed to start video recording",
                        Toast.LENGTH_LONG
                    ).show()
                    return@launch
                }

                val (output, recorder, usedShizuku) = setupResult
                currentVideoOutput = output
                videoRecorder = recorder
                isVideoRecordingState.value = true
                lastForegroundProjectionMode = null
                ensureForegroundService(includeMediaProjection = true)
                updateTimerState()

                if (usedShizuku) {
                    Toast.makeText(
                        this@WhatsAppCallBubbleService,
                        "Recording WhatsApp Video + Two-Way Audio...",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                runCatching { projection.stop() }
                if (activeMediaProjection === projection) activeMediaProjection = null
                isVideoRecordingState.value = false
                updateTimerState()
                ensureForegroundService(includeMediaProjection = false)
                Toast.makeText(
                    this@WhatsAppCallBubbleService,
                    "Video recording error: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun stopVideoRecordingAsync() {
        val recorder = videoRecorder
        val output = currentVideoOutput
        val projection = activeMediaProjection
        if (recorder == null && output == null && projection == null && !isVideoRecordingState.value) return

        videoRecorder = null
        currentVideoOutput = null
        activeMediaProjection = null
        isVideoRecordingState.value = false
        updateTimerState()

        serviceScope.launch {
            val saved = withContext(Dispatchers.IO) {
                finalizeVideoRecordingBlocking(recorder, output, projection)
            }
            ensureForegroundService(includeMediaProjection = false)
            if (saved && output != null) {
                AppFeatures.notifyPostVideoRecording(this@WhatsAppCallBubbleService, output, callerNameState.value)
                Toast.makeText(
                    this@WhatsAppCallBubbleService,
                    "Saved video call recording to Call Recordings",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun stopVideoRecordingBlocking() {
        val recorder = videoRecorder
        val output = currentVideoOutput
        val projection = activeMediaProjection
        if (recorder == null && output == null && projection == null && !isVideoRecordingState.value) return

        videoRecorder = null
        currentVideoOutput = null
        activeMediaProjection = null
        isVideoRecordingState.value = false
        updateTimerState()

        val saved = runBlocking(Dispatchers.IO) {
            finalizeVideoRecordingBlocking(recorder, output, projection)
        }
        if (saved && output != null) {
            AppFeatures.notifyPostVideoRecording(this, output, callerNameState.value)
        }
    }

    private fun finalizeVideoRecordingBlocking(
        recorder: WhatsAppVideoAudioRecorder?,
        output: VideoRecordingOutput?,
        projection: MediaProjection?
    ): Boolean {
        runCatching { recorder?.stop() }
        runCatching { projection?.stop() }
        runCatching { output?.descriptor?.close() }

        val hasFrames = recorder?.hasWrittenSamples == true
        if (!hasFrames && output != null) {
            AppFeatures.deleteVideoRecordingOutput(this, output)
            return false
        }
        return output != null && hasFrames
    }

    private fun startAudioManagerObservation() {
        audioPollerJob?.cancel()
        audioPollerJob = serviceScope.launch(Dispatchers.Default) {
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return@launch
            var seenInCommunication = false
            var normalModeCount = 0
            while (isActive) {
                delay(2000L)
                val mode = audioManager.mode
                if (mode == AudioManager.MODE_IN_COMMUNICATION || mode == AudioManager.MODE_IN_CALL) {
                    seenInCommunication = true
                    normalModeCount = 0
                } else if (mode == AudioManager.MODE_RINGTONE) {
                    // Incoming/outgoing ringtone — never treat ringing as call ended.
                    normalModeCount = 0
                } else {
                    normalModeCount++
                    val threshold = if (seenInCommunication) 2 else 15
                    if (normalModeCount >= threshold && !isVideoRecordingState.value && !isVoiceRecordingState.value) {
                        withContext(Dispatchers.Main) {
                            cleanupAndStop()
                        }
                        break
                    }
                }
            }
        }
    }

    private fun cleanupAndStop() {
        audioPollerJob?.cancel()
        audioPollerJob = null
        timerJob?.cancel()
        timerJob = null
        videoSessionJob?.cancel()
        videoSessionJob = null

        stopVideoRecordingBlocking()
        removeBubbleView()
        lastForegroundProjectionMode = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        cleanupAndStop()
        serviceScope.cancel()
        super.onDestroy()
    }

    /**
     * Native touch-intercepting container that drives [WindowManager.updateViewLayout]
     * directly from raw screen coordinates without triggering Jetpack Compose recomposition.
     */
    private inner class DraggableBubbleContainer(context: Context) : FrameLayout(context) {
        private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
        private var trackingDragCandidate = false
        private var isDragging = false
        private var downRawX = 0f
        private var downRawY = 0f
        private var startParamX = 0
        private var startParamY = 0

        override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    val inHandle = dragHandleBounds.isEmpty || dragHandleBounds.contains(ev.x, ev.y)
                    trackingDragCandidate = inHandle
                    isDragging = false
                    downRawX = ev.rawX
                    downRawY = ev.rawY
                    startParamX = bubbleParams.x
                    startParamY = bubbleParams.y
                    return false
                }
                MotionEvent.ACTION_MOVE -> {
                    if (!trackingDragCandidate) return false
                    if (!isDragging && hypot(ev.rawX - downRawX, ev.rawY - downRawY) > touchSlop) {
                        isDragging = true
                        return true
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    trackingDragCandidate = false
                    isDragging = false
                }
            }
            return false
        }

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(ev: MotionEvent): Boolean {
            if (!isDragging) return super.onTouchEvent(ev)
            when (ev.actionMasked) {
                MotionEvent.ACTION_MOVE -> {
                    val (screenW, screenH) = currentScreenSize()
                    val viewW = width.coerceAtLeast(1)
                    val viewH = height.coerceAtLeast(1)
                    val maxX = (screenW - viewW).coerceAtLeast(0)
                    val maxY = (screenH - viewH).coerceAtLeast(0)

                    val newX = (startParamX + (ev.rawX - downRawX).roundToInt()).coerceIn(0, maxX)
                    val newY = (startParamY + (ev.rawY - downRawY).roundToInt()).coerceIn(0, maxY)
                    if (newX != bubbleParams.x || newY != bubbleParams.y) {
                        bubbleParams.x = newX
                        bubbleParams.y = newY
                        try {
                            wm.updateViewLayout(this, bubbleParams)
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to update WhatsApp bubble WindowManager layout", e)
                        }
                    }
                    return true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    isDragging = false
                    trackingDragCandidate = false
                    savePosition(bubbleParams.x, bubbleParams.y)
                    return true
                }
            }
            return super.onTouchEvent(ev)
        }
    }

    @Composable
    private fun WhatsAppBubbleContent(
        isExpanded: Boolean,
        isVoiceRecording: Boolean,
        isVideoRecording: Boolean,
        elapsedSecondsState: State<Int>,
        onDragHandleBoundsChanged: (RectF) -> Unit,
        onToggleExpand: () -> Unit,
        onStartVoiceRecord: () -> Unit,
        onStartVideoRecord: () -> Unit,
        onStopRecording: () -> Unit,
        onDismiss: () -> Unit
    ) {
        val isRecording = isVoiceRecording || isVideoRecording
        val waGreen = Color(0xFF25D366)
        val waDarkGreen = Color(0xFF075E54)
        val recordRed = Color(0xFFE53935)
        val haptic = LocalHapticFeedback.current

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.wrapContentSize()
        ) {
            // Lightweight hardware-accelerated 56.dp circular handle (no blur, no shadow, no infinite anim).
            Surface(
                shape = CircleShape,
                color = if (isRecording) recordRed else waGreen,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                border = BorderStroke(
                    width = 1.5.dp,
                    color = Color.White.copy(alpha = if (isRecording) 0.85f else 0.55f)
                ),
                modifier = Modifier
                    .size(56.dp)
                    .onGloballyPositioned { coords ->
                        val b = coords.boundsInRoot()
                        onDragHandleBoundsChanged(RectF(b.left, b.top, b.right, b.bottom))
                    }
                    .clip(CircleShape)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (isRecording) {
                            onStopRecording()
                        } else {
                            onToggleExpand()
                        }
                    }
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    if (isRecording) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = "Stop Recording",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            BubbleTimerText(elapsedSecondsState)
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = "WhatsApp Call Bubble",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            // Expandable action pill (toggles cleanly without frame-by-frame WindowManager resizing).
            if (isExpanded && !isRecording) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    border = BorderStroke(1.dp, waGreen.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onStartVoiceRecord()
                                onToggleExpand()
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            tonalElevation = 0.dp,
                            shadowElevation = 0.dp,
                            modifier = Modifier.height(36.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = "Record Voice",
                                    tint = waDarkGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    "Voice",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onStartVideoRecord()
                                onToggleExpand()
                            },
                            shape = CircleShape,
                            color = waGreen,
                            tonalElevation = 0.dp,
                            shadowElevation = 0.dp,
                            modifier = Modifier.height(36.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Videocam,
                                    contentDescription = "Record Video and Audio",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    "Video + Audio",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onDismiss()
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            tonalElevation = 0.dp,
                            shadowElevation = 0.dp,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close Bubble",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun BubbleTimerText(elapsedSecondsState: State<Int>) {
        val elapsed = elapsedSecondsState.value
        val minutes = elapsed / 60
        val seconds = elapsed % 60
        Text(
            text = String.format(Locale.US, "%02d:%02d", minutes, seconds),
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}
