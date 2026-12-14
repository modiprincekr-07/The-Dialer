package com.modiprincekr.thedialer.view.screen

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import com.modiprincekr.thedialer.controller.util.UiSoundEvent
import com.modiprincekr.thedialer.view.components.PagerScrollSound
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.coolappstore.everdialer.by.svhp.feature.AppFeatures
import com.modiprincekr.thedialer.controller.util.DefaultDialerManager
import com.modiprincekr.thedialer.controller.util.DefaultSmsManager
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.view.screen.settings.DEFAULT_CONTACTS_APP_ICON_KEY
import com.modiprincekr.thedialer.view.screen.settings.DEFAULT_SMS_APP_ICON_KEY
import com.modiprincekr.thedialer.view.screen.settings.normalizeContactsAppIconKey
import com.modiprincekr.thedialer.view.screen.settings.normalizeSmsAppIconKey
import com.modiprincekr.thedialer.view.screen.settings.updateContactsLauncherAlias
import com.modiprincekr.thedialer.view.screen.settings.updateSmsLauncherAliasFull
import com.modiprincekr.thedialer.view.theme.AppLook
import com.modiprincekr.thedialer.view.theme.SettingsTransitionStyle
import com.modiprincekr.thedialer.view.theme.settingsMotionBlur
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

private const val ONBOARDING_PAGE_COUNT = 7

private enum class SetupChoiceState {
    UNSET,
    ALLOWED,
    SKIPPED
}

private data class MinimalPalette(
    val canvas: Color,
    val ink: Color,
    val mutedInk: Color,
    val hairline: Color,
    val accent: Color,
    val onAccent: Color
)

// ─── True Hardware Mechanical Haptic Engine ───────────────────────────────────

private class MechanicalHaptics(
    private val view: View,
    context: Context
) {
    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    private fun vibrateHardware(effect: VibrationEffect) {
        runCatching {
            val vib = vibrator ?: return
            if (!vib.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_HARDWARE_FEEDBACK)
                    .build()
                vib.vibrate(effect, attrs)
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(effect)
            }
        }
    }

    @Suppress("DEPRECATION")
    fun tick() {
        runCatching {
            view.performHapticFeedback(
                HapticFeedbackConstants.CLOCK_TICK,
                HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING
            )
        }
        vibrateHardware(VibrationEffect.createOneShot(14L, 240))
    }

    @Suppress("DEPRECATION")
    fun clunk() {
        runCatching {
            val hfc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.CONFIRM
            } else {
                HapticFeedbackConstants.LONG_PRESS
            }
            view.performHapticFeedback(hfc, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING)
        }
        vibrateHardware(
            VibrationEffect.createWaveform(
                longArrayOf(0L, 24L, 28L, 38L),
                intArrayOf(0, 255, 0, 255),
                -1
            )
        )
    }

    @Suppress("DEPRECATION")
    fun tap() {
        runCatching {
            view.performHapticFeedback(
                HapticFeedbackConstants.KEYBOARD_TAP,
                HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING
            )
        }
        vibrateHardware(VibrationEffect.createOneShot(16L, 230))
    }
}

@Composable
private fun rememberMechanicalHaptics(): MechanicalHaptics {
    val view = LocalView.current
    val context = LocalContext.current
    return remember(view, context) { MechanicalHaptics(view, context) }
}

@Destination<RootGraph>(style = SettingsTransitionStyle::class)
@Composable
fun OnboardingGuideScreen(navigator: DestinationsNavigator) {
    OnboardingSetupScreen(
        isReplay = true,
        modifier = Modifier.settingsMotionBlur(),
        onComplete = { navigator.navigateUp() }
    )
}

@Composable
fun OnboardingSetupScreen(
    isReplay: Boolean = false,
    modifier: Modifier = Modifier,
    onComplete: () -> Unit
) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val pagerState = rememberPagerState(pageCount = { ONBOARDING_PAGE_COUNT })
    val settingsVer by prefs.settingsChanged.collectAsState()
    val haptics = rememberMechanicalHaptics()
    val density = LocalDensity.current
    val viewConfig = LocalViewConfiguration.current

    val isDark = ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5
    val palette = MinimalPalette(
        canvas = if (isDark) Color(0xFF0A0A0A) else Color(0xFFFAFAFA),
        ink = if (isDark) Color(0xFFF4F4F4) else Color(0xFF121212),
        mutedInk = (if (isDark) Color(0xFFF4F4F4) else Color(0xFF121212)).copy(alpha = 0.56f),
        hairline = (if (isDark) Color(0xFFF4F4F4) else Color(0xFF121212)).copy(alpha = 0.10f),
        accent = MaterialTheme.colorScheme.primary,
        onAccent = MaterialTheme.colorScheme.onPrimary
    )

    // Hoisted interaction progress (0f..1f) from active lever (Pages 1-6) or slider (Page 7)
    var interactionProgress by remember { mutableFloatStateOf(0f) }

    // Container & Page 1 hero measurement for dead-center hairline gear alignment
    var rootOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    var page1HeroCenterInRoot by remember { mutableStateOf(Offset.Zero) }

    // Permission states (Page 4)
    var callLogsAllowed by remember { mutableStateOf(hasCallLogPermissions(context)) }
    var contactsAllowed by remember { mutableStateOf(hasContactsPermissions(context)) }
    var notificationsAllowed by remember { mutableStateOf(hasNotificationPermission(context)) }
    var phoneStateAllowed by remember { mutableStateOf(hasPhonePermissions(context)) }

    var callLogsChoice by remember { mutableStateOf(if (callLogsAllowed) SetupChoiceState.ALLOWED else SetupChoiceState.UNSET) }
    var contactsChoice by remember { mutableStateOf(if (contactsAllowed) SetupChoiceState.ALLOWED else SetupChoiceState.UNSET) }
    var notificationsChoice by remember { mutableStateOf(if (notificationsAllowed) SetupChoiceState.ALLOWED else SetupChoiceState.UNSET) }
    var phoneChoice by remember { mutableStateOf(if (phoneStateAllowed) SetupChoiceState.ALLOWED else SetupChoiceState.UNSET) }

    // Default Role, SMS & Contacts App Drawer states (Page 6)
    var isDefaultDialer by remember { mutableStateOf(DefaultDialerManager.isDefaultDialer(context)) }
    var isDefaultSms by remember { mutableStateOf(DefaultSmsManager.isDefaultSms(context)) }
    var smsSkipped by remember { mutableStateOf(false) }

    val smsLauncherIconEnabled = remember(settingsVer) {
        prefs.isSmsLauncherIconEnabled()
    }
    val smsAppName = remember(settingsVer) {
        prefs.getString(PreferenceManager.KEY_SMS_LAUNCHER_APP_NAME, "The SMS") ?: "The SMS"
    }
    val smsAppIcon = remember(settingsVer) {
        normalizeSmsAppIconKey(
            prefs.getString(PreferenceManager.KEY_SMS_SELECTED_APP_ICON, DEFAULT_SMS_APP_ICON_KEY)
        )
    }

    val contactsLauncherIconEnabled = remember(settingsVer) {
        prefs.isContactsLauncherIconEnabled()
    }
    val contactsAppName = remember(settingsVer) {
        prefs.getString(PreferenceManager.KEY_CONTACTS_LAUNCHER_APP_NAME, "Contacts") ?: "Contacts"
    }
    val contactsAppIcon = remember(settingsVer) {
        normalizeContactsAppIconKey(
            prefs.getString(
                PreferenceManager.KEY_CONTACTS_LAUNCHER_SELECTED_APP_ICON,
                DEFAULT_CONTACTS_APP_ICON_KEY
            )
        )
    }

    // Call Recording & Shizuku states (Page 7)
    var recordAudioAllowed by remember { mutableStateOf(hasRecordAudioPermission(context)) }
    var callRecordingChoice by remember {
        mutableStateOf(
            if (recordAudioAllowed && (!AppFeatures.isCallRecorderAvailable || AppFeatures.isCallRecordingEnabled(context))) {
                SetupChoiceState.ALLOWED
            } else {
                SetupChoiceState.UNSET
            }
        )
    }
    var isShizukuInstalled by remember { mutableStateOf(AppFeatures.isShizukuInstalled(context)) }
    var isShizukuRunning by remember { mutableStateOf(AppFeatures.isShizukuRunning()) }
    var hasShizukuPerm by remember { mutableStateOf(AppFeatures.hasShizukuPermission(context)) }
    var shizukuChoice by remember {
        mutableStateOf(if (hasShizukuPerm) SetupChoiceState.ALLOWED else SetupChoiceState.UNSET)
    }
    var shizukuHelperMessage by remember { mutableStateOf<String?>(null) }

    fun refreshSystemStates() {
        callLogsAllowed = hasCallLogPermissions(context)
        if (callLogsAllowed) callLogsChoice = SetupChoiceState.ALLOWED
        contactsAllowed = hasContactsPermissions(context)
        if (contactsAllowed) contactsChoice = SetupChoiceState.ALLOWED
        notificationsAllowed = hasNotificationPermission(context)
        if (notificationsAllowed) notificationsChoice = SetupChoiceState.ALLOWED
        phoneStateAllowed = hasPhonePermissions(context)
        if (phoneStateAllowed) phoneChoice = SetupChoiceState.ALLOWED

        isDefaultDialer = DefaultDialerManager.isDefaultDialer(context)
        isDefaultSms = DefaultSmsManager.isDefaultSms(context)
        if (isDefaultSms) smsSkipped = false

        recordAudioAllowed = hasRecordAudioPermission(context)
        isShizukuInstalled = AppFeatures.isShizukuInstalled(context)
        isShizukuRunning = AppFeatures.isShizukuRunning()
        hasShizukuPerm = AppFeatures.hasShizukuPermission(context)
        if (hasShizukuPerm) {
            shizukuChoice = SetupChoiceState.ALLOWED
            shizukuHelperMessage = null
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshSystemStates()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Immediate Shizuku permission callback listener (active on github flavor via Shizuku.addRequestPermissionResultListener)
    DisposableEffect(Unit) {
        val unregister = AppFeatures.observeShizukuPermissionResult { granted ->
            isShizukuRunning = AppFeatures.isShizukuRunning()
            hasShizukuPerm = granted || AppFeatures.hasShizukuPermission(context)
            if (hasShizukuPerm) {
                shizukuChoice = SetupChoiceState.ALLOWED
                shizukuHelperMessage = null
            } else {
                shizukuChoice = SetupChoiceState.SKIPPED
                shizukuHelperMessage = "Shizuku permission was denied."
            }
        }
        onDispose { unregister() }
    }

    LaunchedEffect(pagerState.currentPage) {
        interactionProgress = 0f
    }

    // Launchers
    val callLogLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = hasCallLogPermissions(context) || result.values.all { it }
        callLogsAllowed = granted
        callLogsChoice = if (granted) SetupChoiceState.ALLOWED else SetupChoiceState.SKIPPED
    }

    val contactsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = hasContactsPermissions(context) || result.values.all { it }
        contactsAllowed = granted
        contactsChoice = if (granted) SetupChoiceState.ALLOWED else SetupChoiceState.SKIPPED
    }

    val notificationsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val ok = hasNotificationPermission(context) || granted
        notificationsAllowed = ok
        notificationsChoice = if (ok) SetupChoiceState.ALLOWED else SetupChoiceState.SKIPPED
    }

    val phoneLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = hasPhonePermissions(context) || result.values.all { it }
        phoneStateAllowed = granted
        phoneChoice = if (granted) SetupChoiceState.ALLOWED else SetupChoiceState.SKIPPED
    }

    val dialerRoleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        isDefaultDialer = DefaultDialerManager.isDefaultDialer(context)
    }

    val smsRoleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        isDefaultSms = DefaultSmsManager.isDefaultSms(context)
        if (isDefaultSms) smsSkipped = false
    }

    val recordAudioLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val ok = hasRecordAudioPermission(context) || granted
        recordAudioAllowed = ok
        if (ok) {
            AppFeatures.setCallRecordingEnabled(context, true)
            callRecordingChoice = SetupChoiceState.ALLOWED
        } else {
            AppFeatures.setCallRecordingEnabled(context, false)
            callRecordingChoice = SetupChoiceState.SKIPPED
        }
    }

    BackHandler(enabled = pagerState.currentPage > 0) {
        scope.launch {
            pagerState.animateScrollToPage(pagerState.currentPage - 1)
        }
    }

    val finishOnboarding: () -> Unit = {
        prefs.setCompletedSetup(true)
        onComplete()
    }

    val page1HeroCenterLocal = remember(page1HeroCenterInRoot, rootOriginInRoot) {
        if (page1HeroCenterInRoot == Offset.Zero) Offset.Zero
        else page1HeroCenterInRoot - rootOriginInRoot
    }

    val backSwipeThresholdPx = remember(density) { with(density) { 64.dp.toPx() } }
    val touchSlopPx = viewConfig.touchSlop

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas)
            .onGloballyPositioned { coords ->
                rootOriginInRoot = coords.positionInRoot()
                rootSize = coords.size
            }
            // Directional swipe lock: ONLY left-to-right swipe goes back; right-to-left swipe is disabled
            .pointerInput(pagerState) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    if (pagerState.currentPage <= 0) return@awaitEachGesture

                    var totalDragX = 0f
                    var totalDragY = 0f
                    var triggeredBack = false
                    var trackingHorizontal = false

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                            ?: break
                        if (!change.pressed || triggeredBack) break

                        val dx = change.position.x - change.previousPosition.x
                        val dy = change.position.y - change.previousPosition.y
                        totalDragX += dx
                        totalDragY += dy

                        if (!trackingHorizontal) {
                            if (abs(totalDragY) > touchSlopPx && abs(totalDragY) >= abs(totalDragX)) {
                                // Vertical scroll gesture — let child scroll container handle it
                                break
                            }
                            if (totalDragX > touchSlopPx && totalDragX > abs(totalDragY) * 1.25f) {
                                trackingHorizontal = true
                            }
                        }

                        if (trackingHorizontal) {
                            change.consume()
                            if (totalDragX > backSwipeThresholdPx && pagerState.currentPage > 0) {
                                triggeredBack = true
                                haptics.tap()
                                val target = (pagerState.currentPage - 1).coerceAtLeast(0)
                                scope.launch {
                                    pagerState.animateScrollToPage(target)
                                }
                                break
                            }
                        }
                    }
                }
            }
    ) {
        MinimalHairlineExpressiveGear(
            currentPage = pagerState.currentPage,
            interactionProgress = interactionProgress,
            rootSize = rootSize,
            page1HeroCenterLocal = page1HeroCenterLocal,
            inkColor = palette.ink
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Ultra-minimal top bar: 1..7 pill dots (and Close icon when replayed from Settings -> About)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.align(Alignment.CenterStart),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(ONBOARDING_PAGE_COUNT) { index ->
                        val isActive = pagerState.currentPage == index
                        val dotWidth by animateDpAsState(
                            targetValue = if (isActive) 22.dp else 6.dp,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "dotWidth_$index"
                        )
                        val dotColor by animateColorAsState(
                            targetValue = if (isActive) palette.accent else palette.ink.copy(alpha = 0.22f),
                            animationSpec = tween(200),
                            label = "dotColor_$index"
                        )
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(dotWidth)
                                .clip(RoundedCornerShape(50))
                                .background(dotColor)
                                .clickable(enabled = index <= pagerState.currentPage) {
                                    haptics.tap()
                                    scope.launch { pagerState.animateScrollToPage(index) }
                                }
                        )
                    }
                }

                if (isReplay) {
                    IconButton(
                        onClick = {
                            haptics.tap()
                            onComplete()
                        },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close setup guide",
                            tint = palette.mutedInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Main Horizontal Pager (userScrollEnabled = false so right-to-left forward swipe is blocked)
            PagerScrollSound(pagerState, UiSoundEvent.CAROUSEL_SWIPE)
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = false,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { pageIndex ->
                when (pageIndex) {
                    0 -> IntroShowcasePage(
                        palette = palette,
                        onHeroCenterPositioned = { centerInRoot ->
                            page1HeroCenterInRoot = centerInRoot
                        }
                    )
                    1 -> VisualCraftPage(
                        palette = palette,
                        isActive = pagerState.currentPage == 1,
                        prefs = prefs,
                        haptics = haptics
                    )
                    2 -> CommunicationHubPage(palette = palette)
                    3 -> EssentialPermissionsPage(
                        palette = palette,
                        haptics = haptics,
                        callLogsChoice = callLogsChoice,
                        contactsChoice = contactsChoice,
                        notificationsChoice = notificationsChoice,
                        phoneChoice = phoneChoice,
                        onAllowCallLogs = {
                            if (hasCallLogPermissions(context)) {
                                callLogsAllowed = true
                                callLogsChoice = SetupChoiceState.ALLOWED
                            } else {
                                callLogLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.READ_CALL_LOG,
                                        Manifest.permission.WRITE_CALL_LOG
                                    )
                                )
                            }
                        },
                        onDenyCallLogs = { callLogsChoice = SetupChoiceState.SKIPPED },
                        onAllowContacts = {
                            if (hasContactsPermissions(context)) {
                                contactsAllowed = true
                                contactsChoice = SetupChoiceState.ALLOWED
                            } else {
                                contactsLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.READ_CONTACTS,
                                        Manifest.permission.WRITE_CONTACTS,
                                        Manifest.permission.GET_ACCOUNTS
                                    )
                                )
                            }
                        },
                        onDenyContacts = { contactsChoice = SetupChoiceState.SKIPPED },
                        onAllowNotifications = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                if (hasNotificationPermission(context)) {
                                    notificationsAllowed = true
                                    notificationsChoice = SetupChoiceState.ALLOWED
                                } else {
                                    notificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            } else {
                                notificationsAllowed = true
                                notificationsChoice = SetupChoiceState.ALLOWED
                            }
                        },
                        onDenyNotifications = {
                            notificationsChoice = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                                SetupChoiceState.ALLOWED
                            } else {
                                SetupChoiceState.SKIPPED
                            }
                        },
                        onAllowPhone = {
                            if (hasPhonePermissions(context)) {
                                phoneStateAllowed = true
                                phoneChoice = SetupChoiceState.ALLOWED
                            } else {
                                phoneLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.CALL_PHONE,
                                        Manifest.permission.READ_PHONE_STATE,
                                        Manifest.permission.ANSWER_PHONE_CALLS
                                    )
                                )
                            }
                        },
                        onDenyPhone = { phoneChoice = SetupChoiceState.SKIPPED }
                    )
                    4 -> RestrictedSettingsPage(
                        palette = palette,
                        haptics = haptics,
                        onOpenAppInfo = {
                            runCatching {
                                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.fromParts("package", context.packageName, null)
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            }
                        }
                    )
                    5 -> DefaultRolesPage(
                        palette = palette,
                        haptics = haptics,
                        isDefaultDialer = isDefaultDialer,
                        isDefaultSms = isDefaultSms,
                        smsSkipped = smsSkipped,
                        smsLauncherIconEnabled = smsLauncherIconEnabled,
                        contactsLauncherIconEnabled = contactsLauncherIconEnabled,
                        onSetDefaultPhone = {
                            DefaultDialerManager.requestDefaultDialer(dialerRoleLauncher, context)
                        },
                        onSetDefaultSms = {
                            smsSkipped = false
                            DefaultSmsManager.requestDefaultSms(smsRoleLauncher, context)
                        },
                        onSkipSms = {
                            smsSkipped = true
                        },
                        onToggleSmsLauncherIcon = { enabled ->
                            val normalizedIcon = normalizeSmsAppIconKey(smsAppIcon)
                            if (enabled && prefs.getString(PreferenceManager.KEY_SMS_SELECTED_APP_ICON, null) != normalizedIcon) {
                                prefs.setString(PreferenceManager.KEY_SMS_SELECTED_APP_ICON, normalizedIcon)
                            }
                            prefs.setSmsLauncherIconEnabled(enabled)
                            updateSmsLauncherAliasFull(context, enabled, smsAppName, normalizedIcon)
                        },
                        onToggleContactsLauncherIcon = { enabled ->
                            val normalizedIcon = normalizeContactsAppIconKey(contactsAppIcon)
                            if (enabled && prefs.getString(PreferenceManager.KEY_CONTACTS_LAUNCHER_SELECTED_APP_ICON, null) != normalizedIcon) {
                                prefs.setString(PreferenceManager.KEY_CONTACTS_LAUNCHER_SELECTED_APP_ICON, normalizedIcon)
                            }
                            prefs.setContactsLauncherIconEnabled(enabled)
                            updateContactsLauncherAlias(context, enabled, contactsAppName, normalizedIcon)
                        }
                    )
                    6 -> CallRecordingShizukuPage(
                        palette = palette,
                        haptics = haptics,
                        callRecordingChoice = callRecordingChoice,
                        shizukuChoice = shizukuChoice,
                        isShizukuInstalled = isShizukuInstalled,
                        isShizukuRunning = isShizukuRunning,
                        hasShizukuPermission = hasShizukuPerm,
                        shizukuHelperMessage = shizukuHelperMessage,
                        onAllowCallRecording = {
                            if (hasRecordAudioPermission(context)) {
                                recordAudioAllowed = true
                                AppFeatures.setCallRecordingEnabled(context, true)
                                callRecordingChoice = SetupChoiceState.ALLOWED
                            } else {
                                recordAudioLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        onDenyCallRecording = {
                            AppFeatures.setCallRecordingEnabled(context, false)
                            callRecordingChoice = SetupChoiceState.SKIPPED
                        },
                        onAllowShizuku = {
                            isShizukuInstalled = AppFeatures.isShizukuInstalled(context)
                            isShizukuRunning = AppFeatures.isShizukuRunning()
                            hasShizukuPerm = AppFeatures.hasShizukuPermission(context)
                            when {
                                hasShizukuPerm -> {
                                    shizukuChoice = SetupChoiceState.ALLOWED
                                    shizukuHelperMessage = null
                                }
                                isShizukuRunning -> {
                                    shizukuHelperMessage = "Confirm authorization in the Shizuku prompt."
                                    AppFeatures.requestShizukuPermission(context)
                                }
                                isShizukuInstalled -> {
                                    shizukuHelperMessage = "Start the Shizuku service first, then tap Allow."
                                }
                                else -> {
                                    shizukuHelperMessage = "Shizuku is not installed on this device."
                                }
                            }
                        },
                        onDenyShizuku = {
                            shizukuHelperMessage = null
                            shizukuChoice = SetupChoiceState.SKIPPED
                        },
                        onOpenShizuku = {
                            AppFeatures.openShizukuApp(context)
                        },
                        onSliderProgressChanged = { progress ->
                            interactionProgress = progress
                        },
                        onComplete = finishOnboarding
                    )
                }
            }
        }

        // Standardized bottom-right Rectangular TactilePullLever (76.dp x 256.dp) across Pages 1-6
        AnimatedVisibility(
            visible = pagerState.currentPage < ONBOARDING_PAGE_COUNT - 1,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(150)),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                TactilePullLever(
                    palette = palette,
                    haptics = haptics,
                    onProgressChanged = { progress ->
                        interactionProgress = progress
                    },
                    onTriggered = {
                        val nextPage = (pagerState.currentPage + 1).coerceAtMost(ONBOARDING_PAGE_COUNT - 1)
                        scope.launch {
                            pagerState.animateScrollToPage(nextPage)
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = 18.dp)
                )
            }
        }
    }
}

// ─── Minimal Architectural Hairline Expressive Gear (1.5.dp Stroke Only) ────────

@Composable
private fun MinimalHairlineExpressiveGear(
    currentPage: Int,
    interactionProgress: Float,
    rootSize: IntSize,
    page1HeroCenterLocal: Offset,
    inkColor: Color
) {
    val infinite = rememberInfiniteTransition(label = "minimalHairlineGear")
    val continuousAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(42000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gearContinuousAngle"
    )

    val w = rootSize.width.toFloat()
    val h = rootSize.height.toFloat()

    val page1Fallback = Offset(w * 0.5f, h * 0.34f)
    val page1Center = if (page1HeroCenterLocal != Offset.Zero) page1HeroCenterLocal else page1Fallback

    val targetCenter = if (w <= 0f || h <= 0f) {
        Offset.Zero
    } else {
        when (currentPage) {
            0 -> page1Center
            1, 2 -> Offset(w * 0.5f, h * 0.31f)
            else -> Offset(w * 0.78f, h * 0.24f)
        }
    }

    val animatedCenter by animateOffsetAsState(
        targetValue = targetCenter,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "hairlineGearCenter"
    )

    val minDim = min(w, h)
    val targetRadius = if (minDim <= 0f) {
        0f
    } else when (currentPage) {
        0 -> minDim * 0.39f
        1, 2 -> minDim * 0.38f
        else -> minDim * 0.43f
    }

    val animatedRadius by animateFloatAsState(
        targetValue = targetRadius,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "hairlineGearRadius"
    )

    val rotation = continuousAngle + interactionProgress * 120f

    Canvas(modifier = Modifier.fillMaxSize()) {
        if (w <= 0f || h <= 0f || animatedRadius <= 8f) return@Canvas
        val center = if (animatedCenter == Offset.Zero) targetCenter else animatedCenter
        val outerR = animatedRadius
        val innerHoleR = outerR * 0.38f
        val strokeWidthPx = 1.5.dp.toPx()

        val gearContour = buildPrecisionGearContour(
            cx = center.x,
            cy = center.y,
            outerRadius = outerR,
            teeth = 12
        )

        rotate(degrees = rotation, pivot = center) {
            drawPath(
                path = gearContour,
                color = inkColor.copy(alpha = 0.09f),
                style = Stroke(width = strokeWidthPx)
            )
            drawCircle(
                color = inkColor.copy(alpha = 0.08f),
                radius = innerHoleR,
                center = center,
                style = Stroke(width = strokeWidthPx)
            )
            drawCircle(
                color = inkColor.copy(alpha = 0.055f),
                radius = outerR * 0.52f,
                center = center,
                style = Stroke(width = strokeWidthPx)
            )
        }
    }
}

private fun buildPrecisionGearContour(
    cx: Float,
    cy: Float,
    outerRadius: Float,
    teeth: Int
): Path {
    val path = Path()
    val baseRadius = outerRadius * 0.84f
    val toothAmplitude = outerRadius * 0.135f
    val tanhNorm = tanh(2.8)
    val steps = 360

    for (i in 0..steps) {
        val angle = (i.toDouble() / steps) * (2.0 * PI)
        val cogWave = (tanh(2.8 * cos(teeth * angle)) / tanhNorm).toFloat()
        val r = baseRadius + toothAmplitude * cogWave
        val x = cx + r * cos(angle).toFloat()
        val y = cy + r * sin(angle).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

// ─── Architectural Rectangular Tactile Pull Lever (76.dp × 256.dp, Pages 1–6) ─

@Composable
private fun TactilePullLever(
    palette: MinimalPalette,
    haptics: MechanicalHaptics,
    onProgressChanged: (Float) -> Unit,
    onTriggered: () -> Unit,
    modifier: Modifier = Modifier
) {
    val triggerScope = rememberCoroutineScope()
    val density = LocalDensity.current

    val currentOnTriggered by rememberUpdatedState(onTriggered)
    val currentOnProgressChanged by rememberUpdatedState(onProgressChanged)

    val trackWidth = 76.dp
    val trackHeight = 256.dp
    val innerPad = 8.dp
    val handleWidth = 60.dp
    val handleHeight = 56.dp
    val trackShape = RoundedCornerShape(14.dp)
    val handleShape = RoundedCornerShape(10.dp)
    val maxTravelPx = remember(density) {
        with(density) { (trackHeight - handleHeight - innerPad * 2).toPx().coerceAtLeast(1f) }
    }

    val offsetY = remember { Animatable(0f) }
    var isTriggering by remember { mutableStateOf(false) }

    LaunchedEffect(offsetY.value, maxTravelPx) {
        currentOnProgressChanged((offsetY.value / maxTravelPx).coerceIn(0f, 1f))
    }

    fun fireTriggerWithSpringBack() {
        if (isTriggering) return
        isTriggering = true
        triggerScope.launch {
            try {
                offsetY.animateTo(
                    targetValue = maxTravelPx,
                    animationSpec = spring(stiffness = Spring.StiffnessHigh)
                )
                haptics.clunk()
                currentOnTriggered()
                offsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            } finally {
                if (offsetY.value > 0.5f) {
                    offsetY.snapTo(0f)
                }
                isTriggering = false
            }
        }
    }

    Box(
        modifier = modifier
            .width(trackWidth)
            .height(trackHeight)
            .clip(trackShape)
            .background(palette.ink.copy(alpha = 0.045f))
            .border(1.dp, palette.ink.copy(alpha = 0.22f), trackShape)
            .pointerInput(maxTravelPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (isTriggering) return@awaitEachGesture
                    down.consume()

                    var totalDrag = 0f
                    var accumulatedAbsDy = 0f
                    var lastDetent = 0
                    var fired = false

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                                ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            val dy = change.position.y - change.previousPosition.y
                            accumulatedAbsDy += abs(dy)
                            totalDrag = (totalDrag + dy).coerceIn(0f, maxTravelPx)
                            triggerScope.launch { offsetY.snapTo(totalDrag) }

                            val progress = (totalDrag / maxTravelPx).coerceIn(0f, 1f)
                            val detent = (progress * 10f).toInt().coerceIn(0, 10)
                            if (detent != lastDetent) {
                                lastDetent = detent
                                haptics.tick()
                            }

                            change.consume()

                            if (progress >= 0.82f && !fired) {
                                fired = true
                                break
                            }
                        }
                    } finally {
                        val progress = (totalDrag / maxTravelPx).coerceIn(0f, 1f)
                        val wasTap = accumulatedAbsDy < 8f
                        if (fired || wasTap || progress >= 0.72f) {
                            fireTriggerWithSpringBack()
                        } else {
                            triggerScope.launch {
                                offsetY.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                        }
                    }
                }
            }
    ) {
        // Precision minimalist rectangular track rail + horizontal ratchet tick marks (10% steps)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerX = size.width / 2f
            val topMargin = 34.dp.toPx()
            val bottomMargin = 34.dp.toPx()
            val span = (size.height - topMargin - bottomMargin).coerceAtLeast(1f)
            val currentProgress = (offsetY.value / maxTravelPx).coerceIn(0f, 1f)

            drawLine(
                color = palette.ink.copy(alpha = 0.14f),
                start = Offset(centerX, topMargin),
                end = Offset(centerX, size.height - bottomMargin),
                strokeWidth = 1.dp.toPx()
            )

            val tickCount = 11 // Every 10%
            for (i in 0 until tickCount) {
                val frac = i.toFloat() / (tickCount - 1)
                val y = topMargin + frac * span
                val lit = currentProgress >= frac - 0.03f
                val tickColor = if (lit) palette.accent else palette.ink.copy(alpha = 0.28f)
                val tickStroke = if (lit) 1.8.dp.toPx() else 1.dp.toPx()
                val isMajor = i % 2 == 0
                val innerInset = if (isMajor) 22.dp.toPx() else 18.dp.toPx()

                drawLine(
                    color = tickColor,
                    start = Offset(10.dp.toPx(), y),
                    end = Offset(innerInset, y),
                    strokeWidth = tickStroke
                )
                drawLine(
                    color = tickColor,
                    start = Offset(size.width - innerInset, y),
                    end = Offset(size.width - 10.dp.toPx(), y),
                    strokeWidth = tickStroke
                )
                drawLine(
                    color = tickColor,
                    start = Offset(centerX - 3.dp.toPx(), y),
                    end = Offset(centerX + 3.dp.toPx(), y),
                    strokeWidth = tickStroke
                )
            }
        }

        // Bold architectural rectangular thumb (60.dp x 56.dp, RoundedCornerShape(10.dp))
        Box(
            modifier = Modifier
                .padding(top = innerPad)
                .align(Alignment.TopCenter)
                .offset { IntOffset(0, offsetY.value.roundToInt()) }
                .size(width = handleWidth, height = handleHeight)
                .clip(handleShape)
                .background(palette.accent),
            contentAlignment = Alignment.Center
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(3.5.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(1.5.dp)
                            .background(palette.onAccent.copy(alpha = 0.65f))
                    )
                }
                Spacer(Modifier.height(1.dp))
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Pull lever down",
                    tint = palette.onAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// ─── Blockit-Inspired Tactile Slide-to-Start Pill (Page 7) ────────────────────

@Composable
private fun TactileSlideToStartPill(
    palette: MinimalPalette,
    haptics: MechanicalHaptics,
    onProgressChanged: (Float) -> Unit,
    onCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val currentOnProgressChanged by rememberUpdatedState(onProgressChanged)
    val currentOnCompleted by rememberUpdatedState(onCompleted)

    val trackHeight = 62.dp
    val handleSize = 50.dp
    val padPx = with(density) { 6.dp.toPx() }
    val handleSizePx = with(density) { handleSize.toPx() }

    var trackWidthPx by remember { mutableIntStateOf(0) }
    val maxTravelPx = (trackWidthPx.toFloat() - handleSizePx - padPx * 2f).coerceAtLeast(1f)
    val offsetX = remember { Animatable(0f) }
    var isDone by remember { mutableStateOf(false) }

    val progress = (offsetX.value / maxTravelPx).coerceIn(0f, 1f)

    LaunchedEffect(offsetX.value, maxTravelPx) {
        currentOnProgressChanged((offsetX.value / maxTravelPx).coerceIn(0f, 1f))
    }

    Box(
        modifier = modifier
            .height(trackHeight)
            .clip(RoundedCornerShape(31.dp))
            .background(palette.ink.copy(alpha = 0.04f))
            .border(1.dp, palette.ink.copy(alpha = 0.18f), RoundedCornerShape(31.dp))
            .onSizeChanged { trackWidthPx = it.width }
            .pointerInput(maxTravelPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (isDone) return@awaitEachGesture
                    down.consume()

                    var dragX = offsetX.value
                    var lastTick = 0
                    var moved = false

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                                ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            val dx = change.position.x - change.previousPosition.x
                            if (abs(dx) > 1f) moved = true
                            dragX = (dragX + dx).coerceIn(0f, maxTravelPx)
                            scope.launch { offsetX.snapTo(dragX) }

                            val p = (dragX / maxTravelPx).coerceIn(0f, 1f)
                            val tick = (p * 10f).toInt().coerceIn(0, 10)
                            if (tick != lastTick) {
                                lastTick = tick
                                haptics.tick()
                            }
                            change.consume()

                            if (p >= 0.82f) break
                        }
                    } finally {
                        val p = (dragX / maxTravelPx).coerceIn(0f, 1f)
                        if (p >= 0.82f && !isDone) {
                            isDone = true
                            scope.launch {
                                offsetX.animateTo(
                                    targetValue = maxTravelPx,
                                    animationSpec = spring(stiffness = Spring.StiffnessMedium)
                                )
                                haptics.clunk()
                                currentOnCompleted()
                            }
                        } else if (!isDone) {
                            scope.launch {
                                if (!moved && offsetX.value < 4f) {
                                    haptics.tap()
                                    offsetX.animateTo(
                                        targetValue = maxTravelPx * 0.14f,
                                        animationSpec = spring(stiffness = Spring.StiffnessMedium)
                                    )
                                }
                                offsetX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                        }
                    }
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth((0.14f + progress * 0.86f).coerceIn(0f, 1f))
                .background(palette.accent.copy(alpha = 0.16f * progress))
        )

        Text(
            text = "SLIDE TO START",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.8.sp,
            color = palette.ink.copy(alpha = (0.78f - progress * 1.3f).coerceIn(0f, 0.78f)),
            modifier = Modifier.align(Alignment.Center)
        )

        Box(
            modifier = Modifier
                .padding(start = 6.dp)
                .align(Alignment.CenterStart)
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .size(handleSize)
                .clip(RoundedCornerShape(14.dp))
                .background(palette.accent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Slide to start",
                tint = palette.onAccent,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// ─── Page 1: Showcase ─────────────────────────────────────────────────────────

@Composable
private fun IntroShowcasePage(
    palette: MinimalPalette,
    onHeroCenterPositioned: (Offset) -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "page1Hero")
    val cookieRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(24000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cookieRot"
    )
    val breatheScale by infinite.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cookieBreathe"
    )
    val floatOffset by infinite.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flankFloat"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 24.dp, end = 24.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .onGloballyPositioned { coords ->
                    val pos = coords.positionInRoot()
                    onHeroCenterPositioned(
                        Offset(
                            pos.x + coords.size.width / 2f,
                            pos.y + coords.size.height / 2f
                        )
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = palette.canvas,
                    border = BorderStroke(1.dp, palette.hairline),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 16.dp)
                        .graphicsLayer { translationY = floatOffset }
                        .size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Dialpad,
                            contentDescription = null,
                            tint = palette.ink,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = palette.canvas,
                    border = BorderStroke(1.dp, palette.hairline),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 16.dp)
                        .graphicsLayer { translationY = -floatOffset }
                        .size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Contacts,
                            contentDescription = null,
                            tint = palette.ink,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(136.dp)
                        .graphicsLayer {
                            scaleX = breatheScale
                            scaleY = breatheScale
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { rotationZ = cookieRotation }
                    ) {
                        val path = buildScallopedCookiePath(
                            cx = size.width / 2f,
                            cy = size.height / 2f,
                            baseRadius = size.minDimension * 0.44f,
                            lobeAmplitude = size.minDimension * 0.055f,
                            lobes = 10
                        )
                        drawPath(path = path, color = palette.accent)
                    }
                    Icon(
                        imageVector = Icons.Default.Call,
                        contentDescription = null,
                        tint = palette.onAccent,
                        modifier = Modifier.size(46.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 84.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = "Your calls,\nbeautifully reimagined",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Start,
                color = palette.ink,
                lineHeight = 34.sp
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "A privacy-first dialler built with fluid motion, expressive skins, and clean control.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Start,
                color = palette.mutedInk,
                lineHeight = 21.sp,
                maxLines = 2
            )
        }
    }
}

// ─── Page 2: Visual Craft (Dramatic 3-Card Entrance + Enlarge Animation) ──────

@Composable
private fun VisualCraftPage(
    palette: MinimalPalette,
    isActive: Boolean,
    prefs: PreferenceManager,
    haptics: MechanicalHaptics
) {
    val density = LocalDensity.current
    val offScreenPx = remember(density) { with(density) { 260.dp.toPx() } }

    val leftTx = remember { Animatable(-offScreenPx) }
    val rightTx = remember { Animatable(offScreenPx) }
    val sideAlpha = remember { Animatable(0f) }
    val leftRot = remember { Animatable(-22f) }
    val rightRot = remember { Animatable(22f) }
    val sideScale = remember { Animatable(0.85f) }

    val centerScale = remember { Animatable(0.25f) }
    val centerAlpha = remember { Animatable(0f) }

    LaunchedEffect(isActive) {
        if (!isActive) {
            leftTx.snapTo(-offScreenPx)
            rightTx.snapTo(offScreenPx)
            sideAlpha.snapTo(0f)
            leftRot.snapTo(-22f)
            rightRot.snapTo(22f)
            sideScale.snapTo(0.85f)
            centerScale.snapTo(0.25f)
            centerAlpha.snapTo(0f)
        } else {
            launch {
                sideAlpha.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
            }
            launch {
                leftTx.animateTo(0f, tween(520, easing = FastOutSlowInEasing))
            }
            launch {
                rightTx.animateTo(0f, tween(520, easing = FastOutSlowInEasing))
            }
            launch {
                leftRot.animateTo(
                    -10f,
                    spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
                )
            }
            launch {
                rightRot.animateTo(
                    10f,
                    spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
                )
            }
            launch {
                delay(180)
                sideScale.animateTo(
                    1.15f,
                    spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
                )
            }
            launch {
                delay(120)
                centerAlpha.animateTo(1f, tween(320))
            }
            launch {
                delay(120)
                centerScale.animateTo(
                    1.20f,
                    spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
                )
            }
        }
    }

    val infinite = rememberInfiniteTransition(label = "page2Cards")
    val drift by infinite.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cardDrift"
    )

    val darkCardBg = Color(0xFF1A1A1D)
    val darkCardBorder = Color(0xFFFFFFFF).copy(alpha = 0.14f)
    val darkCardInk = Color(0xFFF4F4F6)
    val skinsPinkRed = Color(0xFFE91E63)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 24.dp, end = 24.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            // Left dark card (Canvas)
            MinimalFannedCard(
                icon = Icons.Outlined.Wallpaper,
                label = "Canvas",
                containerColor = darkCardBg,
                contentColor = darkCardInk,
                borderColor = darkCardBorder,
                modifier = Modifier
                    .zIndex(0f)
                    .offset(x = (-68).dp, y = 12.dp)
                    .graphicsLayer {
                        translationX = leftTx.value
                        translationY = drift
                        alpha = sideAlpha.value
                        rotationZ = leftRot.value
                        scaleX = sideScale.value
                        scaleY = sideScale.value
                    }
            )
            // Right dark card (Glass)
            MinimalFannedCard(
                icon = Icons.Outlined.AutoAwesome,
                label = "Glass",
                containerColor = darkCardBg,
                contentColor = darkCardInk,
                borderColor = darkCardBorder,
                modifier = Modifier
                    .zIndex(1f)
                    .offset(x = 68.dp, y = 12.dp)
                    .graphicsLayer {
                        translationX = rightTx.value
                        translationY = -drift
                        alpha = sideAlpha.value
                        rotationZ = rightRot.value
                        scaleX = sideScale.value
                        scaleY = sideScale.value
                    }
            )
            // Center pink/red overlapping card (Skins)
            MinimalFannedCard(
                icon = Icons.Outlined.Palette,
                label = "Skins",
                containerColor = skinsPinkRed,
                contentColor = Color.White,
                borderColor = skinsPinkRed,
                modifier = Modifier
                    .zIndex(2f)
                    .offset(y = (-8).dp)
                    .graphicsLayer {
                        translationY = -drift * 0.5f
                        alpha = centerAlpha.value
                        scaleX = centerScale.value
                        scaleY = centerScale.value
                    }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 84.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = "Make every call\nfeel premium",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Start,
                color = palette.ink,
                lineHeight = 34.sp
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Contact backgrounds, custom avatar geometry, blur layers, and refined UI skins.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Start,
                color = palette.mutedInk,
                lineHeight = 21.sp,
                maxLines = 2
            )
            Spacer(Modifier.height(14.dp))
            var selectedLookId by remember { mutableStateOf(prefs.getAppLook()) }
            val skinOptions = remember {
                listOf(
                    PreferenceManager.APP_LOOK_THE_DIALER to "Default",
                    PreferenceManager.APP_LOOK_FROSTED_EYEOS_GLASS to "EyeOS",
                    PreferenceManager.APP_LOOK_MATERIAL_EXPRESSIVE to "Expressive",
                    PreferenceManager.APP_LOOK_OXYGEN_OS to "OxygenOS"
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                skinOptions.forEach { (lookId, label) ->
                    val selected = selectedLookId == lookId
                    val isOxygen = lookId == PreferenceManager.APP_LOOK_OXYGEN_OS
                    Surface(
                        onClick = {
                            haptics.tap()
                            selectedLookId = lookId
                            prefs.switchAppLook(AppLook.fromId(lookId))
                        },
                        shape = CircleShape,
                        color = when {
                            selected && isOxygen -> Color(0xFF19C952)
                            selected -> palette.ink
                            else -> Color.Transparent
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                selected -> Color.Transparent
                                isOxygen -> Color(0xFF19C952).copy(alpha = 0.55f)
                                else -> palette.hairline
                            }
                        )
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = when {
                                selected && isOxygen -> Color.White
                                selected -> palette.canvas
                                isOxygen -> Color(0xFF19C952)
                                else -> palette.mutedInk
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MinimalFannedCard(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp,
        modifier = modifier.size(width = 104.dp, height = 142.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(30.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = contentColor.copy(alpha = 0.88f),
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

// ─── Page 3: Unified Hub (Neural-Network Curvy Connections + Scattered Nodes) ─

private data class SynapticLink(
    val p0: Offset,
    val p1: Offset,
    val p2: Offset,
    val p3: Offset,
    val phaseOffset: Float
)

private fun evalCubicBezier(p0: Offset, p1: Offset, p2: Offset, p3: Offset, t: Float): Offset {
    val u = 1f - t
    val tt = t * t
    val uu = u * u
    val uuu = uu * u
    val ttt = tt * t
    return Offset(
        x = uuu * p0.x + 3f * uu * t * p1.x + 3f * u * tt * p2.x + ttt * p3.x,
        y = uuu * p0.y + 3f * uu * t * p1.y + 3f * u * tt * p2.y + ttt * p3.y
    )
}

@Composable
private fun CommunicationHubPage(palette: MinimalPalette) {
    val infinite = rememberInfiniteTransition(label = "page3Neural")
    val pulseProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "neuralPulse"
    )
    val orbitFloat by infinite.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbitFloat"
    )

    val density = LocalDensity.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 24.dp, end = 24.dp),
        horizontalAlignment = Alignment.Start
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val wPx = with(density) { maxWidth.toPx() }
            val hPx = with(density) { maxHeight.toPx() }
            val badgeHalfPx = with(density) { 24.dp.toPx() }
            val phoneW = 104.dp
            val phoneH = 172.dp
            val phoneHalfW = with(density) { (phoneW / 2).toPx() }
            val phoneHalfH = with(density) { (phoneH / 2).toPx() }

            val center = Offset(wPx * 0.50f, hPx * 0.50f)

            // Asymmetrically scattered orbital nodes around center phone frame
            val contactsNode = Offset(wPx * 0.14f, hPx * 0.16f) // 1. Top-Left
            val historyNode = Offset(wPx * 0.85f, hPx * 0.22f)  // 2. Upper-Right
            val smsNode = Offset(wPx * 0.18f, hPx * 0.78f)      // 3. Lower-Left
            val keypadNode = Offset(wPx * 0.82f, hPx * 0.84f)   // 4. Bottom-Right (clear of lever below)

            val synapticLinks = remember(wPx, hPx) {
                listOf(
                    // Contacts (Top-Left) — upward arc tendril
                    SynapticLink(
                        p0 = Offset(center.x - phoneHalfW * 0.55f, center.y - phoneHalfH * 0.72f),
                        p1 = Offset(wPx * 0.28f, hPx * 0.08f),
                        p2 = Offset(wPx * 0.34f, hPx * 0.38f),
                        p3 = contactsNode,
                        phaseOffset = 0.00f
                    ),
                    // Call History (Upper-Right) — sweeping S-curve tendril
                    SynapticLink(
                        p0 = Offset(center.x + phoneHalfW * 0.65f, center.y - phoneHalfH * 0.55f),
                        p1 = Offset(wPx * 0.66f, hPx * 0.44f),
                        p2 = Offset(wPx * 0.70f, hPx * 0.10f),
                        p3 = historyNode,
                        phaseOffset = 0.25f
                    ),
                    // SMS (Lower-Left) — S-looping lower tendril
                    SynapticLink(
                        p0 = Offset(center.x - phoneHalfW * 0.65f, center.y + phoneHalfH * 0.52f),
                        p1 = Offset(wPx * 0.34f, hPx * 0.56f),
                        p2 = Offset(wPx * 0.30f, hPx * 0.90f),
                        p3 = smsNode,
                        phaseOffset = 0.50f
                    ),
                    // Keypad (Bottom-Right) — outer sweeping neural branch
                    SynapticLink(
                        p0 = Offset(center.x + phoneHalfW * 0.58f, center.y + phoneHalfH * 0.65f),
                        p1 = Offset(wPx * 0.68f, hPx * 0.62f),
                        p2 = Offset(wPx * 0.64f, hPx * 0.94f),
                        p3 = keypadNode,
                        phaseOffset = 0.75f
                    )
                )
            }

            // Curvy organic neural-network paths + looping collateral tendrils + animated pulse dots
            Canvas(modifier = Modifier.fillMaxSize()) {
                val mainStroke = 1.5.dp.toPx()
                val tendrilStroke = 1.dp.toPx()

                synapticLinks.forEachIndexed { idx, link ->
                    val path = Path().apply {
                        moveTo(link.p0.x, link.p0.y)
                        cubicTo(link.p1.x, link.p1.y, link.p2.x, link.p2.y, link.p3.x, link.p3.y)
                    }
                    drawPath(
                        path = path,
                        color = palette.ink.copy(alpha = 0.18f),
                        style = Stroke(width = mainStroke, cap = StrokeCap.Round)
                    )

                    // Subtle secondary looping synaptic tendril
                    val mid = evalCubicBezier(link.p0, link.p1, link.p2, link.p3, 0.52f)
                    val offsetSign = if (idx % 2 == 0) 1f else -1f
                    val loopPath = Path().apply {
                        moveTo(link.p0.x, link.p0.y)
                        cubicTo(
                            mid.x + offsetSign * 26.dp.toPx(),
                            mid.y - 24.dp.toPx(),
                            link.p2.x - offsetSign * 18.dp.toPx(),
                            link.p2.y + 22.dp.toPx(),
                            link.p3.x,
                            link.p3.y
                        )
                    }
                    drawPath(
                        path = loopPath,
                        color = palette.accent.copy(alpha = 0.22f),
                        style = Stroke(width = tendrilStroke, cap = StrokeCap.Round)
                    )

                    // Traveling animated synaptic pulse dot along the main curve
                    val t = (pulseProgress + link.phaseOffset) % 1f
                    val pulsePt = evalCubicBezier(link.p0, link.p1, link.p2, link.p3, t)
                    drawCircle(
                        color = palette.accent.copy(alpha = 0.22f),
                        radius = 7.dp.toPx(),
                        center = pulsePt
                    )
                    drawCircle(
                        color = palette.accent,
                        radius = 3.2.dp.toPx(),
                        center = pulsePt
                    )
                }
            }

            // Center minimal smartphone wireframe
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = palette.canvas,
                border = BorderStroke(1.5.dp, palette.ink.copy(alpha = 0.28f)),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (center.x - phoneHalfW).roundToInt(),
                            (center.y - phoneHalfH).roundToInt()
                        )
                    }
                    .size(width = phoneW, height = phoneH)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .width(26.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(palette.ink.copy(alpha = 0.25f))
                    )
                    Surface(
                        shape = CircleShape,
                        color = palette.accent,
                        shadowElevation = 0.dp,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Call,
                                contentDescription = null,
                                tint = palette.onAccent,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        repeat(3) { idx ->
                            Box(
                                modifier = Modifier
                                    .size(5.5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (idx == 1) palette.accent else palette.ink.copy(alpha = 0.22f)
                                    )
                            )
                        }
                    }
                }
            }

            // 4 asymmetrically scattered satellite icon badges
            MinimalOrbitBadge(
                icon = Icons.Default.Contacts,
                palette = palette,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (contactsNode.x - badgeHalfPx).roundToInt(),
                            (contactsNode.y - badgeHalfPx + orbitFloat).roundToInt()
                        )
                    }
            )
            MinimalOrbitBadge(
                icon = Icons.Default.History,
                palette = palette,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (historyNode.x - badgeHalfPx).roundToInt(),
                            (historyNode.y - badgeHalfPx - orbitFloat).roundToInt()
                        )
                    }
            )
            MinimalOrbitBadge(
                icon = Icons.AutoMirrored.Filled.Message,
                palette = palette,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (smsNode.x - badgeHalfPx).roundToInt(),
                            (smsNode.y - badgeHalfPx - orbitFloat).roundToInt()
                        )
                    }
            )
            MinimalOrbitBadge(
                icon = Icons.Default.Dialpad,
                palette = palette,
                isAccent = true,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (keypadNode.x - badgeHalfPx).roundToInt(),
                            (keypadNode.y - badgeHalfPx + orbitFloat).roundToInt()
                        )
                    }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 84.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = "Everything you need,\nat your fingertips",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Start,
                color = palette.ink,
                lineHeight = 34.sp
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Contacts, call history, scheduled SMS, and local call recording in one workspace.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Start,
                color = palette.mutedInk,
                lineHeight = 21.sp,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun MinimalOrbitBadge(
    icon: ImageVector,
    palette: MinimalPalette,
    modifier: Modifier = Modifier,
    isAccent: Boolean = false
) {
    Surface(
        shape = CircleShape,
        color = if (isAccent) palette.accent else palette.canvas,
        border = if (isAccent) null else BorderStroke(1.dp, palette.hairline),
        shadowElevation = 0.dp,
        modifier = modifier.size(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isAccent) palette.onAccent else palette.ink,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// ─── Page 4: Essential Permissions (Uniform Razor-Sharp Alignment Grid) ───────

@Composable
private fun EssentialPermissionsPage(
    palette: MinimalPalette,
    haptics: MechanicalHaptics,
    callLogsChoice: SetupChoiceState,
    contactsChoice: SetupChoiceState,
    notificationsChoice: SetupChoiceState,
    phoneChoice: SetupChoiceState,
    onAllowCallLogs: () -> Unit,
    onDenyCallLogs: () -> Unit,
    onAllowContacts: () -> Unit,
    onDenyContacts: () -> Unit,
    onAllowNotifications: () -> Unit,
    onDenyNotifications: () -> Unit,
    onAllowPhone: () -> Unit,
    onDenyPhone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, top = 6.dp, bottom = 288.dp)
    ) {
        Text(
            text = "Permissions",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = palette.ink
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = "Grant access for calls, contacts, and incoming alerts.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.mutedInk
        )

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = palette.hairline, thickness = 1.dp)

        FlatPermissionRow(
            title = "Call Logs",
            subtitle = "Read & update call history",
            choiceState = callLogsChoice,
            palette = palette,
            haptics = haptics,
            compact = true,
            onAllow = onAllowCallLogs,
            onDeny = onDenyCallLogs
        )
        HorizontalDivider(color = palette.hairline, thickness = 1.dp)

        FlatPermissionRow(
            title = "Contacts & Accounts",
            subtitle = "Display and edit saved contacts",
            choiceState = contactsChoice,
            palette = palette,
            haptics = haptics,
            compact = true,
            onAllow = onAllowContacts,
            onDeny = onDenyContacts
        )
        HorizontalDivider(color = palette.hairline, thickness = 1.dp)

        FlatPermissionRow(
            title = "Notifications",
            subtitle = "Incoming call & message alerts",
            choiceState = notificationsChoice,
            palette = palette,
            haptics = haptics,
            compact = true,
            onAllow = onAllowNotifications,
            onDeny = onDenyNotifications
        )
        HorizontalDivider(color = palette.hairline, thickness = 1.dp)

        FlatPermissionRow(
            title = "Phone Calls",
            subtitle = "Place, answer, and manage calls",
            choiceState = phoneChoice,
            palette = palette,
            haptics = haptics,
            compact = true,
            onAllow = onAllowPhone,
            onDeny = onDenyPhone
        )
        HorizontalDivider(color = palette.hairline, thickness = 1.dp)
    }
}

@Composable
private fun FlatPermissionRow(
    title: String,
    subtitle: String,
    choiceState: SetupChoiceState,
    palette: MinimalPalette,
    haptics: MechanicalHaptics,
    compact: Boolean = false,
    onAllow: () -> Unit,
    onDeny: () -> Unit
) {
    val isAllowed = choiceState == SetupChoiceState.ALLOWED
    val isSkipped = choiceState == SetupChoiceState.SKIPPED

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = if (compact) 8.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = palette.ink
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedInk
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MinimalOutlinePill(
                label = "Don't allow",
                selected = isSkipped,
                palette = palette,
                heightDp = if (compact) 34 else 36,
                onClick = {
                    haptics.tap()
                    onDeny()
                },
                modifier = Modifier.weight(1f)
            )
            MinimalAccentPill(
                label = if (isAllowed) "Allowed ✓" else "Allow",
                confirmed = isAllowed,
                palette = palette,
                heightDp = if (compact) 34 else 36,
                onClick = {
                    haptics.tap()
                    onAllow()
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

// ─── Page 5: Android 14+ Restricted Settings (Before Default Apps!) ───────────

@Composable
private fun RestrictedSettingsPage(
    palette: MinimalPalette,
    haptics: MechanicalHaptics,
    onOpenAppInfo: () -> Unit
) {
    val steps = remember {
        listOf(
            "Open App info",
            "Tap ⋮ top-right",
            "Tap \"Allow restricted settings\"",
            "Return & pull lever"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, top = 6.dp, bottom = 288.dp)
    ) {
        Text(
            text = "Restricted Settings",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = palette.ink
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "On Android 14+ sideloaded builds, unlock restricted settings before setting Default Phone.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.mutedInk,
            lineHeight = 20.sp
        )

        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = palette.hairline, thickness = 1.dp)

        steps.forEachIndexed { index, step ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "${index + 1}.",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.accent
                )
                Text(
                    text = step,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = palette.ink,
                    modifier = Modifier.weight(1f)
                )
            }
            HorizontalDivider(color = palette.hairline, thickness = 1.dp)
        }

        Spacer(Modifier.height(14.dp))

        MinimalOutlinePill(
            label = "Open App Info",
            selected = false,
            palette = palette,
            onClick = {
                haptics.tap()
                onOpenAppInfo()
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// ─── Page 6: Default Apps (Phone, Optional SMS & Drawer Icon Toggles) ─────────

@Composable
private fun DefaultRolesPage(
    palette: MinimalPalette,
    haptics: MechanicalHaptics,
    isDefaultDialer: Boolean,
    isDefaultSms: Boolean,
    smsSkipped: Boolean,
    smsLauncherIconEnabled: Boolean,
    contactsLauncherIconEnabled: Boolean,
    onSetDefaultPhone: () -> Unit,
    onSetDefaultSms: () -> Unit,
    onSkipSms: () -> Unit,
    onToggleSmsLauncherIcon: (Boolean) -> Unit,
    onToggleContactsLauncherIcon: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, top = 6.dp, bottom = 288.dp)
    ) {
        Text(
            text = "Default Apps",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = palette.ink
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = "Choose The Dialer as your dialler and optionally handle SMS.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.mutedInk
        )

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = palette.hairline, thickness = 1.dp)

        // Row 1: Default Phone App
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Default Phone App",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.ink
                )
                Text(
                    text = "Calling UI, spam blocking & full call history",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedInk
                )
            }
            MinimalAccentPill(
                label = if (isDefaultDialer) "Active ✓" else "Set as Default",
                confirmed = isDefaultDialer,
                palette = palette,
                heightDp = 34,
                onClick = {
                    haptics.tap()
                    onSetDefaultPhone()
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
        HorizontalDivider(color = palette.hairline, thickness = 1.dp)

        // Row 2: Default SMS App (Optional)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Default SMS App (Optional)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.ink
                )
                Text(
                    text = "Use the built-in SMS hub or keep your current app",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedInk
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MinimalOutlinePill(
                    label = "Keep current",
                    selected = smsSkipped && !isDefaultSms,
                    palette = palette,
                    heightDp = 34,
                    onClick = {
                        haptics.tap()
                        onSkipSms()
                    },
                    modifier = Modifier.weight(1f)
                )
                MinimalAccentPill(
                    label = if (isDefaultSms) "Active ✓" else "Set as Default",
                    confirmed = isDefaultSms,
                    palette = palette,
                    heightDp = 34,
                    onClick = {
                        haptics.tap()
                        onSetDefaultSms()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        HorizontalDivider(color = palette.hairline, thickness = 1.dp)

        // Row 3: Add SMS icon to app drawer (uniform alignment with rows above)
        DrawerIconToggleRow(
            title = "Add SMS icon to app drawer",
            subtitle = "Dedicated launcher shortcut for SMS",
            checked = smsLauncherIconEnabled,
            palette = palette,
            haptics = haptics,
            onToggle = onToggleSmsLauncherIcon
        )
        HorizontalDivider(color = palette.hairline, thickness = 1.dp)

        // Row 4: Add contacts icon to app drawer
        DrawerIconToggleRow(
            title = "Add contacts icon to app drawer",
            subtitle = "Dedicated launcher shortcut for Contacts",
            checked = contactsLauncherIconEnabled,
            palette = palette,
            haptics = haptics,
            onToggle = onToggleContactsLauncherIcon
        )
        HorizontalDivider(color = palette.hairline, thickness = 1.dp)
    }
}

@Composable
private fun DrawerIconToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    palette: MinimalPalette,
    haptics: MechanicalHaptics,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptics.tap()
                onToggle(!checked)
            }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = palette.ink
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedInk
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = { next ->
                haptics.tap()
                onToggle(next)
            }
        )
    }
}

// ─── Page 7: Call Recording & Shizuku + Elevated Slide to Start ───────────────

@Composable
private fun CallRecordingShizukuPage(
    palette: MinimalPalette,
    haptics: MechanicalHaptics,
    callRecordingChoice: SetupChoiceState,
    shizukuChoice: SetupChoiceState,
    isShizukuInstalled: Boolean,
    isShizukuRunning: Boolean,
    hasShizukuPermission: Boolean,
    shizukuHelperMessage: String?,
    onAllowCallRecording: () -> Unit,
    onDenyCallRecording: () -> Unit,
    onAllowShizuku: () -> Unit,
    onDenyShizuku: () -> Unit,
    onOpenShizuku: () -> Unit,
    onSliderProgressChanged: (Float) -> Unit,
    onComplete: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = "Call Recording & Shizuku",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = palette.ink
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Enable microphone capture and optional Shizuku system audio.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.mutedInk
            )

            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = palette.hairline, thickness = 1.dp)

            FlatPermissionRow(
                title = "Call Recording",
                subtitle = "Microphone access for voice & call capture",
                choiceState = callRecordingChoice,
                palette = palette,
                haptics = haptics,
                onAllow = onAllowCallRecording,
                onDeny = onDenyCallRecording
            )
            HorizontalDivider(color = palette.hairline, thickness = 1.dp)

            val isShizukuAuthorized = hasShizukuPermission || shizukuChoice == SetupChoiceState.ALLOWED
            val isShizukuDenied = shizukuChoice == SetupChoiceState.SKIPPED && !hasShizukuPermission
            val shizukuSubtitle = shizukuHelperMessage ?: when {
                isShizukuAuthorized -> "Authorized for system-level audio capture."
                isShizukuRunning -> "Service running. Tap Allow to authorize."
                isShizukuInstalled -> "Installed. Start Shizuku before authorizing."
                else -> "Optional system-level call audio integration."
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Shizuku Integration",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.ink
                    )
                    Text(
                        text = shizukuSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedInk
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MinimalOutlinePill(
                        label = "Don't allow",
                        selected = isShizukuDenied,
                        palette = palette,
                        onClick = {
                            haptics.tap()
                            onDenyShizuku()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    MinimalAccentPill(
                        label = if (isShizukuAuthorized) "Authorized ✓" else "Allow",
                        confirmed = isShizukuAuthorized,
                        palette = palette,
                        onClick = {
                            haptics.tap()
                            onAllowShizuku()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (isShizukuInstalled && !isShizukuRunning && !isShizukuAuthorized) {
                    TextButton(
                        onClick = {
                            haptics.tap()
                            onOpenShizuku()
                        },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(
                            text = "Open Shizuku",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.accent
                        )
                    }
                }
            }
            HorizontalDivider(color = palette.hairline, thickness = 1.dp)
        }

        Spacer(Modifier.height(14.dp))

        TactileSlideToStartPill(
            palette = palette,
            haptics = haptics,
            onProgressChanged = onSliderProgressChanged,
            onCompleted = onComplete,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// ─── Crisp Minimal Pill Buttons ───────────────────────────────────────────────

@Composable
private fun MinimalOutlinePill(
    label: String,
    selected: Boolean,
    palette: MinimalPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    heightDp: Int = 36
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) palette.ink.copy(alpha = 0.08f) else Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) palette.ink.copy(alpha = 0.35f) else palette.hairline
        ),
        shadowElevation = 0.dp,
        modifier = modifier.height(heightDp.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = if (selected) palette.ink else palette.mutedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MinimalAccentPill(
    label: String,
    confirmed: Boolean,
    palette: MinimalPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    heightDp: Int = 36
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (confirmed) palette.accent.copy(alpha = 0.16f) else palette.accent,
        border = if (confirmed) BorderStroke(1.dp, palette.accent.copy(alpha = 0.55f)) else null,
        shadowElevation = 0.dp,
        modifier = modifier.height(heightDp.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (confirmed) palette.accent else palette.onAccent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ─── Canvas Scalloped Cookie Shape Helper ─────────────────────────────────────

private fun buildScallopedCookiePath(
    cx: Float,
    cy: Float,
    baseRadius: Float,
    lobeAmplitude: Float,
    lobes: Int
): Path {
    val path = Path()
    val steps = 180
    for (i in 0..steps) {
        val angle = (i.toFloat() / steps) * (2.0 * PI)
        val r = baseRadius + lobeAmplitude * cos(lobes * angle).toFloat()
        val x = cx + r * cos(angle).toFloat()
        val y = cy + r * sin(angle).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

// ─── Permission Check Helpers ─────────────────────────────────────────────────

private fun hasCallLogPermissions(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALL_LOG) == PackageManager.PERMISSION_GRANTED

private fun hasContactsPermissions(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED

private fun hasNotificationPermission(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }

private fun hasPhonePermissions(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.ANSWER_PHONE_CALLS) == PackageManager.PERMISSION_GRANTED

private fun hasRecordAudioPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
