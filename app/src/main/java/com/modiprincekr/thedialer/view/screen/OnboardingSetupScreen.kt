package com.modiprincekr.thedialer.view.screen

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.coolappstore.everdialer.by.svhp.feature.AppFeatures
import com.modiprincekr.thedialer.controller.util.DefaultDialerManager
import com.modiprincekr.thedialer.controller.util.DefaultSmsManager
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.view.screen.settings.DEFAULT_SMS_APP_ICON_KEY
import com.modiprincekr.thedialer.view.screen.settings.normalizeSmsAppIconKey
import com.modiprincekr.thedialer.view.screen.settings.updateSmsLauncherAliasFull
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

    // Hoisted interaction progress (0f..1f) from active lever (Pages 1-6) or slider (Page 7)
    var interactionProgress by remember { mutableFloatStateOf(0f) }

    // Container & Page 1 hero measurement for dead-center background expressive gear alignment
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

    // Default Role & SMS App Drawer states (Page 5)
    var isDefaultDialer by remember { mutableStateOf(DefaultDialerManager.isDefaultDialer(context)) }
    var isDefaultSms by remember { mutableStateOf(DefaultSmsManager.isDefaultSms(context)) }
    var smsSkipped by remember { mutableStateOf(false) }
    val smsLauncherIconEnabled = remember(settingsVer) {
        prefs.isSmsLauncherIconEnabled()
    }
    val smsAppName = remember(settingsVer) {
        prefs.getString(PreferenceManager.KEY_SMS_LAUNCHER_APP_NAME, "Ever SMS") ?: "Ever SMS"
    }
    val smsAppIcon = remember(settingsVer) {
        normalizeSmsAppIconKey(
            prefs.getString(PreferenceManager.KEY_SMS_SELECTED_APP_ICON, DEFAULT_SMS_APP_ICON_KEY)
        )
    }

    // Call Recording & Shizuku states (Page 6)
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
    var awaitingShizukuGrant by remember { mutableStateOf(false) }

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
            awaitingShizukuGrant = false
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

    LaunchedEffect(pagerState.currentPage) {
        interactionProgress = 0f
    }

    // Poll briefly after requesting Shizuku permission since Shizuku uses its own callback/dialog
    LaunchedEffect(awaitingShizukuGrant) {
        if (awaitingShizukuGrant) {
            repeat(20) {
                delay(400)
                isShizukuRunning = AppFeatures.isShizukuRunning()
                hasShizukuPerm = AppFeatures.hasShizukuPermission(context)
                if (hasShizukuPerm) {
                    shizukuChoice = SetupChoiceState.ALLOWED
                    shizukuHelperMessage = null
                    awaitingShizukuGrant = false
                    return@LaunchedEffect
                }
            }
            awaitingShizukuGrant = false
        }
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .onGloballyPositioned { coords ->
                rootOriginInRoot = coords.positionInRoot()
                rootSize = coords.size
            }
    ) {
        FluidGradientBlobsBackground(
            pageProgress = pagerState.currentPage / (ONBOARDING_PAGE_COUNT - 1f)
        )

        ExpressiveBackgroundGear(
            currentPage = pagerState.currentPage,
            interactionProgress = interactionProgress,
            rootSize = rootSize,
            page1HeroCenterLocal = page1HeroCenterLocal
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top bar: 1..7 animated pill dots (Skip removed across all pages; Close shown only on replay)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.align(Alignment.CenterStart),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(ONBOARDING_PAGE_COUNT) { index ->
                        val isActive = pagerState.currentPage == index
                        val dotWidth by animateDpAsState(
                            targetValue = if (isActive) 24.dp else 7.dp,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "dotWidth_$index"
                        )
                        val dotColor by animateColorAsState(
                            targetValue = if (isActive) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f),
                            animationSpec = tween(220),
                            label = "dotColor_$index"
                        )
                        Box(
                            modifier = Modifier
                                .height(7.dp)
                                .width(dotWidth)
                                .clip(RoundedCornerShape(50))
                                .background(dotColor)
                                .clickable {
                                    scope.launch { pagerState.animateScrollToPage(index) }
                                }
                        )
                    }
                }

                if (isReplay) {
                    IconButton(
                        onClick = onComplete,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close setup guide",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Main Horizontal Pager (7 pages)
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { pageIndex ->
                when (pageIndex) {
                    0 -> IntroShowcasePage(
                        onHeroCenterPositioned = { centerInRoot ->
                            page1HeroCenterInRoot = centerInRoot
                        }
                    )
                    1 -> VisualCraftPage()
                    2 -> CommunicationHubPage()
                    3 -> EssentialPermissionsPage(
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
                            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                                notificationsChoice = SetupChoiceState.ALLOWED
                            } else {
                                notificationsChoice = SetupChoiceState.SKIPPED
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
                    4 -> DefaultRolesPage(
                        isDefaultDialer = isDefaultDialer,
                        isDefaultSms = isDefaultSms,
                        smsSkipped = smsSkipped,
                        smsLauncherIconEnabled = smsLauncherIconEnabled,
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
                        }
                    )
                    5 -> CallRecordingShizukuPage(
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
                                    shizukuHelperMessage = "Waiting for Shizuku authorization..."
                                    awaitingShizukuGrant = true
                                    AppFeatures.requestShizukuPermission(context)
                                }
                                isShizukuInstalled -> {
                                    shizukuHelperMessage = "Shizuku is installed but its service isn't running yet. Start Shizuku, then tap Allow."
                                }
                                else -> {
                                    shizukuHelperMessage = "Shizuku app isn't installed on this device. You can install it later or skip for now."
                                }
                            }
                        },
                        onDenyShizuku = {
                            awaitingShizukuGrant = false
                            shizukuHelperMessage = null
                            shizukuChoice = SetupChoiceState.SKIPPED
                        },
                        onOpenShizuku = {
                            AppFeatures.openShizukuApp(context)
                        }
                    )
                    6 -> RestrictedSettingsPage(
                        onOpenAppInfo = {
                            runCatching {
                                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.fromParts("package", context.packageName, null)
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            }
                        },
                        onSliderProgressChanged = { progress ->
                            interactionProgress = progress
                        },
                        onComplete = finishOnboarding
                    )
                }
            }
        }

        // Standardized bottom-left step label + bottom-right TactilePullLever across Pages 1-6
        AnimatedVisibility(
            visible = pagerState.currentPage < ONBOARDING_PAGE_COUNT - 1,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(160)),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 24.dp, end = 96.dp, bottom = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "STEP ${pagerState.currentPage + 1} OF $ONBOARDING_PAGE_COUNT",
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (pagerState.currentPage < 3) "Pull down the lever to continue"
                        else "Configure above, then pull the lever",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                TactilePullLever(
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
                        .padding(end = 16.dp, bottom = 20.dp)
                )
            }
        }
    }
}

// ─── Animated Fluid Organic Gradient Background ───────────────────────────────

@Composable
private fun FluidGradientBlobsBackground(pageProgress: Float) {
    val infinite = rememberInfiniteTransition(label = "onboardingBlobs")
    val phaseA by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "blobPhaseA"
    )
    val phaseB by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(22000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "blobPhaseB"
    )

    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val secondaryContainer = MaterialTheme.colorScheme.secondaryContainer

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        val c1 = Offset(
            x = w * (0.22f + 0.16f * cos(phaseA) + pageProgress * 0.15f),
            y = h * (0.18f + 0.08f * sin(phaseB))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.20f), Color.Transparent),
                center = c1,
                radius = w * 0.85f
            ),
            radius = w * 0.85f,
            center = c1
        )

        val c2 = Offset(
            x = w * (0.82f - 0.14f * sin(phaseA) - pageProgress * 0.10f),
            y = h * (0.48f + 0.10f * cos(phaseB))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tertiary.copy(alpha = 0.16f), Color.Transparent),
                center = c2,
                radius = w * 0.78f
            ),
            radius = w * 0.78f,
            center = c2
        )

        val c3 = Offset(
            x = w * (0.35f + 0.18f * sin(phaseB)),
            y = h * (0.85f - 0.07f * cos(phaseA))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(secondaryContainer.copy(alpha = 0.30f), Color.Transparent),
                center = c3,
                radius = w * 0.80f
            ),
            radius = w * 0.80f,
            center = c3
        )
    }
}

// ─── Material You Expressive Background Gear (All 7 Pages, Live Synced) ──────

@Composable
private fun ExpressiveBackgroundGear(
    currentPage: Int,
    interactionProgress: Float,
    rootSize: IntSize,
    page1HeroCenterLocal: Offset
) {
    val infinite = rememberInfiniteTransition(label = "expressiveBgGear")
    val continuousAmbientAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(36000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gearAmbientRotation"
    )

    val w = rootSize.width.toFloat()
    val h = rootSize.height.toFloat()

    val page1FallbackCenter = Offset(w * 0.5f, h * 0.34f)
    val page1Center = if (page1HeroCenterLocal != Offset.Zero) page1HeroCenterLocal else page1FallbackCenter

    val targetCenter = if (w <= 0f || h <= 0f) {
        Offset.Zero
    } else {
        when (currentPage) {
            0 -> page1Center
            1, 2 -> Offset(w * 0.5f, h * 0.31f)
            else -> Offset(w * 0.78f, h * 0.27f)
        }
    }

    val animatedCenter by animateOffsetAsState(
        targetValue = targetCenter,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "gearCenter"
    )

    val minDim = min(w, h)
    val targetOuterRadius = if (minDim <= 0f) {
        0f
    } else when (currentPage) {
        0 -> minDim * 0.38f
        1, 2 -> minDim * 0.39f
        else -> minDim * 0.44f
    }

    val animatedRadius by animateFloatAsState(
        targetValue = targetOuterRadius,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "gearRadius"
    )

    val gearAlpha by animateFloatAsState(
        targetValue = if (currentPage <= 2) 1f else 0.78f,
        animationSpec = tween(260),
        label = "gearAlpha"
    )

    val primary = MaterialTheme.colorScheme.primary
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val rotation = continuousAmbientAngle + interactionProgress * 120f

    Canvas(modifier = Modifier.fillMaxSize()) {
        if (w <= 0f || h <= 0f || animatedRadius <= 8f) return@Canvas
        val center = if (animatedCenter == Offset.Zero) targetCenter else animatedCenter
        val outerR = animatedRadius
        val innerHoleR = outerR * 0.37f

        val gearPath = buildExpressiveGearPath(
            cx = center.x,
            cy = center.y,
            outerRadius = outerR,
            innerHoleRadius = innerHoleR,
            teeth = 12
        )

        rotate(degrees = rotation, pivot = center) {
            drawPath(
                path = gearPath,
                brush = Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.11f * gearAlpha),
                        surfaceVariant.copy(alpha = 0.30f * gearAlpha),
                        primary.copy(alpha = 0.06f * gearAlpha)
                    ),
                    center = center,
                    radius = outerR
                )
            )
            drawPath(
                path = gearPath,
                color = primary.copy(alpha = 0.14f * gearAlpha),
                style = Stroke(width = 1.5.dp.toPx())
            )
            drawCircle(
                color = surfaceVariant.copy(alpha = 0.24f * gearAlpha),
                radius = outerR * 0.49f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}

private fun buildExpressiveGearPath(
    cx: Float,
    cy: Float,
    outerRadius: Float,
    innerHoleRadius: Float,
    teeth: Int
): Path {
    val path = Path().apply {
        fillType = PathFillType.EvenOdd
    }
    val baseRadius = outerRadius * 0.84f
    val toothAmplitude = outerRadius * 0.145f
    val tanhNorm = tanh(2.6)
    val steps = 360

    for (i in 0..steps) {
        val angle = (i.toDouble() / steps) * (2.0 * PI)
        val cogWave = (tanh(2.6 * cos(teeth * angle)) / tanhNorm).toFloat()
        val r = baseRadius + toothAmplitude * cogWave
        val x = cx + r * cos(angle).toFloat()
        val y = cy + r * sin(angle).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()

    path.addOval(
        Rect(
            left = cx - innerHoleRadius,
            top = cy - innerHoleRadius,
            right = cx + innerHoleRadius,
            bottom = cy + innerHoleRadius
        )
    )
    return path
}

// ─── Blockit-Inspired Standardized Tactile Pull Lever (Pages 1–6) ─────────────

@Composable
private fun TactilePullLever(
    onProgressChanged: (Float) -> Unit,
    onTriggered: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val triggerScope = rememberCoroutineScope()
    val density = LocalDensity.current

    val currentOnTriggered by rememberUpdatedState(onTriggered)
    val currentOnProgressChanged by rememberUpdatedState(onProgressChanged)

    val trackWidth = 68.dp
    val trackHeight = 232.dp
    val innerPad = 6.dp
    val handleSize = 56.dp
    val maxTravelPx = remember(density) {
        with(density) { (trackHeight - handleSize - innerPad * 2).toPx().coerceAtLeast(1f) }
    }

    val offsetY = remember { Animatable(0f) }
    var isTriggering by remember { mutableStateOf(false) }

    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val outlineColor = MaterialTheme.colorScheme.outlineVariant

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
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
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

    Column(
        modifier = modifier.width(trackWidth),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "PULL\nLEVER",
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            lineHeight = 12.sp,
            letterSpacing = 1.1.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { fireTriggerWithSpringBack() }
                .padding(horizontal = 6.dp, vertical = 4.dp)
        )

        Box(
            modifier = Modifier
                .width(trackWidth)
                .height(trackHeight)
                .clip(RoundedCornerShape(34.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f))
                .border(1.2.dp, outlineColor.copy(alpha = 0.48f), RoundedCornerShape(34.dp))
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
                                val detent = (progress * 6f).toInt().coerceIn(0, 6)
                                if (detent != lastDetent) {
                                    lastDetent = detent
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }

                                change.consume()

                                if (progress >= 0.78f && !fired) {
                                    fired = true
                                    break
                                }
                            }
                        } finally {
                            val progress = (totalDrag / maxTravelPx).coerceIn(0f, 1f)
                            val wasTap = accumulatedAbsDy < 8f
                            if (fired || wasTap || progress >= 0.65f) {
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
            // Clear horizontal detent tick lines & glowing center dots inside the 68x232 track
            Canvas(modifier = Modifier.fillMaxSize()) {
                val centerX = size.width / 2f
                val topMargin = 32.dp.toPx()
                val bottomMargin = 32.dp.toPx()
                val span = (size.height - topMargin - bottomMargin).coerceAtLeast(1f)
                val currentProgress = (offsetY.value / maxTravelPx).coerceIn(0f, 1f)

                val ribCount = 15
                for (i in 0 until ribCount) {
                    val y = topMargin + (i.toFloat() / (ribCount - 1)) * span
                    drawLine(
                        color = outlineColor.copy(alpha = 0.22f),
                        start = Offset(14.dp.toPx(), y),
                        end = Offset(size.width - 14.dp.toPx(), y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val detentTicks = 7
                for (i in 0 until detentTicks) {
                    val frac = i.toFloat() / (detentTicks - 1)
                    val y = topMargin + frac * span
                    val lit = currentProgress >= frac - 0.04f
                    val tickColor = if (lit) primary else outlineColor.copy(alpha = 0.55f)
                    val tickWidth = if (lit) 2.dp.toPx() else 1.4.dp.toPx()

                    drawLine(
                        color = tickColor.copy(alpha = if (lit) 0.9f else 0.45f),
                        start = Offset(8.dp.toPx(), y),
                        end = Offset(18.dp.toPx(), y),
                        strokeWidth = tickWidth
                    )
                    drawLine(
                        color = tickColor.copy(alpha = if (lit) 0.9f else 0.45f),
                        start = Offset(size.width - 18.dp.toPx(), y),
                        end = Offset(size.width - 8.dp.toPx(), y),
                        strokeWidth = tickWidth
                    )
                    drawCircle(
                        color = tickColor,
                        radius = if (lit) 3.4.dp.toPx() else 2.2.dp.toPx(),
                        center = Offset(centerX, y)
                    )
                }
            }

            // Textured draggable handle
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = primary,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .padding(top = innerPad)
                    .align(Alignment.TopCenter)
                    .offset { IntOffset(0, offsetY.value.roundToInt()) }
                    .size(handleSize)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .width(22.dp)
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(onPrimary.copy(alpha = 0.55f))
                    )
                    Spacer(Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .width(14.dp)
                            .height(2.dp)
                            .clip(RoundedCornerShape(50))
                            .background(onPrimary.copy(alpha = 0.40f))
                    )
                    Spacer(Modifier.height(4.dp))
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Pull lever down",
                        tint = onPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

// ─── Blockit-Inspired Tactile Slide-to-Start Pill (Page 7) ────────────────────

@Composable
private fun TactileSlideToStartPill(
    onProgressChanged: (Float) -> Unit,
    onCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val currentOnProgressChanged by rememberUpdatedState(onProgressChanged)
    val currentOnCompleted by rememberUpdatedState(onCompleted)

    val trackHeight = 64.dp
    val handleSize = 52.dp
    val padPx = with(density) { 6.dp.toPx() }
    val handleSizePx = with(density) { handleSize.toPx() }

    var trackWidthPx by remember { mutableIntStateOf(0) }
    val maxTravelPx = (trackWidthPx.toFloat() - handleSizePx - padPx * 2f).coerceAtLeast(1f)
    val offsetX = remember { Animatable(0f) }
    var isDone by remember { mutableStateOf(false) }

    val progress = (offsetX.value / maxTravelPx).coerceIn(0f, 1f)
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary

    LaunchedEffect(offsetX.value, maxTravelPx) {
        currentOnProgressChanged((offsetX.value / maxTravelPx).coerceIn(0f, 1f))
    }

    Box(
        modifier = modifier
            .height(trackHeight)
            .clip(RoundedCornerShape(32.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(32.dp))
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
                            val tick = (p * 6f).toInt().coerceIn(0, 6)
                            if (tick != lastTick) {
                                lastTick = tick
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            change.consume()
                        }
                    } finally {
                        val p = (dragX / maxTravelPx).coerceIn(0f, 1f)
                        if (p >= 0.80f && !isDone) {
                            isDone = true
                            scope.launch {
                                offsetX.animateTo(
                                    targetValue = maxTravelPx,
                                    animationSpec = spring(stiffness = Spring.StiffnessMedium)
                                )
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                currentOnCompleted()
                            }
                        } else if (!isDone) {
                            scope.launch {
                                if (!moved && offsetX.value < 4f) {
                                    offsetX.animateTo(
                                        targetValue = (maxTravelPx * 0.14f),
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
                .fillMaxWidth((0.16f + progress * 0.84f).coerceIn(0f, 1f))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            primary.copy(alpha = 0.22f * progress),
                            primary.copy(alpha = 0.08f * progress)
                        )
                    )
                )
        )

        Text(
            text = "SLIDE TO START",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.6.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = (1f - progress * 1.4f).coerceIn(0f, 0.85f)),
            modifier = Modifier.align(Alignment.Center)
        )

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = primary,
            shadowElevation = 6.dp,
            modifier = Modifier
                .padding(start = 6.dp)
                .align(Alignment.CenterStart)
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .size(handleSize)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Slide to start",
                    tint = onPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

// ─── Page 1 (DX-01): App Showcase ─────────────────────────────────────────────

@Composable
private fun IntroShowcasePage(
    onHeroCenterPositioned: (Offset) -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "page1Hero")
    val cookieRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(22000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cookieRot"
    )
    val breatheScale by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cookieBreathe"
    )
    val floatOffset by infinite.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flankFloat"
    )

    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 24.dp, end = 16.dp, bottom = 70.dp),
        horizontalAlignment = Alignment.Start
    ) {
        // Upper hero centered over the background expressive gear
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(end = 8.dp)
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
                    .height(220.dp),
                contentAlignment = Alignment.Center
            ) {
                // Left Dialpad badge
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    tonalElevation = 4.dp,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 18.dp)
                        .graphicsLayer { translationY = floatOffset }
                        .size(60.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Dialpad,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                // Right Contacts badge
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    tonalElevation = 4.dp,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 18.dp)
                        .graphicsLayer { translationY = -floatOffset }
                        .size(60.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Contacts,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                // Center Scalloped Cookie Emblem
                Box(
                    modifier = Modifier
                        .size(148.dp)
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
                        drawPath(path = path, color = primary)
                    }
                    Icon(
                        imageVector = Icons.Default.Call,
                        contentDescription = null,
                        tint = onPrimary,
                        modifier = Modifier.size(54.dp)
                    )
                }
            }
        }

        // Left-aligned typography in the lower-left area with end = 84.dp clearance from the lever
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 84.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = "Your calls, beautifully reimagined",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Start,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = "A smart, privacy-first dialler crafted with fluid animations, custom skins, and complete control.",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Start,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 23.sp
            )
        }
    }
}

// ─── Page 2 (DX-02): Visual Craft & Personalization ───────────────────────────

@Composable
private fun VisualCraftPage() {
    val infinite = rememberInfiniteTransition(label = "page2Cards")
    val drift by infinite.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cardDrift"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 28.dp, end = 28.dp, bottom = 264.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp),
            contentAlignment = Alignment.Center
        ) {
            FannedThemePreviewCard(
                icon = Icons.Outlined.Wallpaper,
                label = "Canvas",
                brush = Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.tertiaryContainer,
                        MaterialTheme.colorScheme.secondaryContainer
                    )
                ),
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier
                    .offset(x = (-64).dp, y = 14.dp)
                    .graphicsLayer {
                        rotationZ = -14f
                        translationY = drift
                    }
            )

            FannedThemePreviewCard(
                icon = Icons.Outlined.AutoAwesome,
                label = "Glass",
                brush = Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.secondaryContainer,
                        MaterialTheme.colorScheme.primaryContainer
                    )
                ),
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier
                    .offset(x = 64.dp, y = 14.dp)
                    .graphicsLayer {
                        rotationZ = 14f
                        translationY = -drift
                    }
            )

            FannedThemePreviewCard(
                icon = Icons.Outlined.Palette,
                label = "Skins",
                brush = Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.tertiary
                    )
                ),
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .offset(y = (-6).dp)
                    .graphicsLayer {
                        translationY = -drift * 0.6f
                    },
                elevated = true
            )
        }

        Spacer(Modifier.height(22.dp))

        Text(
            text = "Make every call feel premium",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(Modifier.height(10.dp))

        Text(
            text = "Dynamic contact backgrounds, custom PFP shapes, Liquid Glass & Blur, and expressive skins tailored to you.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 23.sp
        )
    }
}

@Composable
private fun FannedThemePreviewCard(
    icon: ImageVector,
    label: String,
    brush: Brush,
    contentColor: Color,
    modifier: Modifier = Modifier,
    elevated: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color.Transparent,
        shadowElevation = if (elevated) 10.dp else 4.dp,
        modifier = modifier.size(width = 110.dp, height = 148.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(brush)
                .padding(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(34.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = contentColor.copy(alpha = 0.9f),
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

// ─── Page 3 (DX-03): Unified Communication Hub ────────────────────────────────

@Composable
private fun CommunicationHubPage() {
    val infinite = rememberInfiniteTransition(label = "page3Orbit")
    val orbitFloat by infinite.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbitFloat"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 28.dp, end = 28.dp, bottom = 264.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.92f),
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                shadowElevation = 6.dp,
                modifier = Modifier.size(width = 122.dp, height = 198.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .width(34.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Call,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(3) { idx ->
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (idx == 1) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant
                                    )
                            )
                        }
                    }
                }
            }

            OrbitingHubBadge(
                icon = Icons.Default.Contacts,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 24.dp, top = 20.dp)
                    .graphicsLayer { translationY = orbitFloat }
            )
            OrbitingHubBadge(
                icon = Icons.Default.History,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 24.dp, top = 20.dp)
                    .graphicsLayer { translationY = -orbitFloat }
            )
            OrbitingHubBadge(
                icon = Icons.AutoMirrored.Filled.Message,
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 24.dp, bottom = 20.dp)
                    .graphicsLayer { translationY = -orbitFloat }
            )
            OrbitingHubBadge(
                icon = Icons.Default.Dialpad,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 24.dp, bottom = 20.dp)
                    .graphicsLayer { translationY = orbitFloat }
            )
        }

        Spacer(Modifier.height(22.dp))

        Text(
            text = "Everything you need, right at your fingertips",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(Modifier.height(10.dp))

        Text(
            text = "Manage contacts, browse call history, send scheduled SMS, and record calls effortlessly.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 23.sp
        )
    }
}

@Composable
private fun OrbitingHubBadge(
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        shadowElevation = 6.dp,
        modifier = modifier.size(52.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

// ─── Page 4: Core Runtime Permissions ─────────────────────────────────────────

@Composable
private fun EssentialPermissionsPage(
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
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 276.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Essential Permissions",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Grant permissions so The-Dialer can display your calls, contacts, and alerts.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(2.dp))

        PermissionChoiceCard(
            icon = Icons.Default.History,
            question = "Allow The-Dialer to access your phone call logs?",
            choiceState = callLogsChoice,
            onAllow = onAllowCallLogs,
            onDeny = onDenyCallLogs
        )
        PermissionChoiceCard(
            icon = Icons.Default.Contacts,
            question = "Allow The-Dialer to access contacts and accounts on this device?",
            choiceState = contactsChoice,
            onAllow = onAllowContacts,
            onDeny = onDenyContacts
        )
        PermissionChoiceCard(
            icon = Icons.Default.Notifications,
            question = "Allow The-Dialer to send you notifications?",
            choiceState = notificationsChoice,
            onAllow = onAllowNotifications,
            onDeny = onDenyNotifications
        )
        PermissionChoiceCard(
            icon = Icons.Default.Phone,
            question = "Allow The-Dialer to make and manage phone calls?",
            choiceState = phoneChoice,
            onAllow = onAllowPhone,
            onDeny = onDenyPhone
        )
    }
}

@Composable
private fun PermissionChoiceCard(
    icon: ImageVector,
    question: String,
    choiceState: SetupChoiceState,
    onAllow: () -> Unit,
    onDeny: () -> Unit,
    helperNote: String? = null,
    extraActionLabel: String? = null,
    onExtraAction: (() -> Unit)? = null
) {
    val isAllowed = choiceState == SetupChoiceState.ALLOWED
    val isSkipped = choiceState == SetupChoiceState.SKIPPED
    val statusText = when (choiceState) {
        SetupChoiceState.ALLOWED -> "Allowed"
        SetupChoiceState.SKIPPED -> "Skipped"
        SetupChoiceState.UNSET -> "Pending"
    }
    val statusBg = when (choiceState) {
        SetupChoiceState.ALLOWED -> MaterialTheme.colorScheme.primaryContainer
        SetupChoiceState.SKIPPED -> MaterialTheme.colorScheme.surfaceContainerHighest
        SetupChoiceState.UNSET -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
    }
    val statusFg = when (choiceState) {
        SetupChoiceState.ALLOWED -> MaterialTheme.colorScheme.onPrimaryContainer
        SetupChoiceState.SKIPPED -> MaterialTheme.colorScheme.onSurfaceVariant
        SetupChoiceState.UNSET -> MaterialTheme.colorScheme.onSecondaryContainer
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.92f),
        border = BorderStroke(
            width = if (isAllowed) 1.5.dp else 1.dp,
            color = if (isAllowed) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = question,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = statusBg
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            if (!helperNote.isNullOrBlank()) {
                Text(
                    text = helperNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onDeny,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (isSkipped) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp)
                ) {
                    Text("Don't allow", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }

                Button(
                    onClick = onAllow,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isAllowed) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.primary,
                        contentColor = if (isAllowed) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp)
                ) {
                    if (isAllowed) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(if (isAllowed) "Allowed" else "Allow", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }

            if (!extraActionLabel.isNullOrBlank() && onExtraAction != null) {
                TextButton(
                    onClick = onExtraAction,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(extraActionLabel, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

// ─── Page 5 (DX-04): Default Phone & Optional SMS App + SMS Drawer Toggle ─────

@Composable
private fun DefaultRolesPage(
    isDefaultDialer: Boolean,
    isDefaultSms: Boolean,
    smsSkipped: Boolean,
    smsLauncherIconEnabled: Boolean,
    onSetDefaultPhone: () -> Unit,
    onSetDefaultSms: () -> Unit,
    onSkipSms: () -> Unit,
    onToggleSmsLauncherIcon: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 276.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val primary = MaterialTheme.colorScheme.primary
            val onPrimary = MaterialTheme.colorScheme.onPrimary
            Box(
                modifier = Modifier.size(58.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawPath(
                        path = buildScallopedCookiePath(
                            cx = size.width / 2f,
                            cy = size.height / 2f,
                            baseRadius = size.minDimension * 0.44f,
                            lobeAmplitude = size.minDimension * 0.055f,
                            lobes = 8
                        ),
                        color = primary
                    )
                }
                Icon(
                    imageVector = Icons.Default.Phone,
                    contentDescription = null,
                    tint = onPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = "Set The-Dialer as your default phone & SMS app",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CapabilityRow(icon = Icons.Default.Call, text = "Make and receive calls")
            CapabilityRow(icon = Icons.Default.Contacts, text = "Manage contacts seamlessly")
            CapabilityRow(icon = Icons.Default.History, text = "Access call history and caller info")
        }

        // Phone Role Card (Primary)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.94f),
            border = BorderStroke(
                width = if (isDefaultDialer) 1.5.dp else 1.dp,
                color = if (isDefaultDialer) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Call,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Default Phone App",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Enables custom calling UI, call blocking & full history",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Button(
                    onClick = onSetDefaultPhone,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDefaultDialer) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.primary,
                        contentColor = if (isDefaultDialer) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isDefaultDialer) "Default Phone Active ✓" else "Set as Default Phone",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // SMS Role Card (100% Optional)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.94f),
            border = BorderStroke(
                width = if (isDefaultSms) 1.5.dp else 1.dp,
                color = if (isDefaultSms) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Sms,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Optional • Built-in SMS Hub",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = "Default SMS App",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onSkipSms,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (smsSkipped && !isDefaultSms) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Not now / Keep current SMS",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = onSetDefaultSms,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDefaultSms) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondary,
                            contentColor = if (isDefaultSms) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondary
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (isDefaultSms) "Default SMS Active ✓" else "Set as Default SMS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Add SMS icon to app drawer toggle directly below Default SMS option
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.94f),
            border = BorderStroke(
                width = if (smsLauncherIconEnabled) 1.5.dp else 1.dp,
                color = if (smsLauncherIconEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .clickable { onToggleSmsLauncherIcon(!smsLauncherIconEnabled) }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Apps,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Add SMS icon to app drawer",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Show a dedicated icon in your app drawer to launch SMS directly",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = smsLauncherIconEnabled,
                    onCheckedChange = onToggleSmsLauncherIcon
                )
            }
        }
    }
}

@Composable
private fun CapabilityRow(icon: ImageVector, text: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.78f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

// ─── Page 6: Call Recording & Shizuku Setup ───────────────────────────────────

@Composable
private fun CallRecordingShizukuPage(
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
    onOpenShizuku: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 276.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Call Recording & Shizuku",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Enable crystal-clear call recording and optional Shizuku integration for system-level audio capture.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(2.dp))

        PermissionChoiceCard(
            icon = Icons.Default.Mic,
            question = "Allow microphone access for call recording?",
            helperNote = if (AppFeatures.isCallRecorderAvailable) {
                "Enables call recording controls and saves voice recordings cleanly."
            } else {
                "Grants microphone permission for voice/WhatsApp call recording."
            },
            choiceState = callRecordingChoice,
            onAllow = onAllowCallRecording,
            onDeny = onDenyCallRecording
        )

        val defaultShizukuNote = when {
            hasShizukuPermission -> "Shizuku permission granted and ready for system-level audio capture."
            isShizukuRunning -> "Shizuku service is running. Tap Allow to authorize The-Dialer."
            isShizukuInstalled -> "Shizuku app detected. Start Shizuku if you want two-way system audio capture."
            else -> "Optional: install Shizuku for advanced system-level call audio capture."
        }

        PermissionChoiceCard(
            icon = Icons.Default.Security,
            question = "Enable optional Shizuku integration?",
            helperNote = shizukuHelperMessage ?: defaultShizukuNote,
            choiceState = shizukuChoice,
            onAllow = onAllowShizuku,
            onDeny = onDenyShizuku,
            extraActionLabel = if (isShizukuInstalled && !isShizukuRunning) "Open Shizuku" else null,
            onExtraAction = if (isShizukuInstalled && !isShizukuRunning) onOpenShizuku else null
        )
    }
}

// ─── Page 7: Android 14+ Restricted Settings & Raised Slide-to-Start ──────────

@Composable
private fun RestrictedSettingsPage(
    onOpenAppInfo: () -> Unit,
    onSliderProgressChanged: (Float) -> Unit,
    onComplete: () -> Unit
) {
    val steps = remember {
        listOf(
            "Long-press The Dialer icon → tap App info",
            "Tap the ⋮ menu (top-right corner)",
            "Tap \"Allow restricted settings\"",
            "Return here and slide below to launch!"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Android 14+ Restricted Settings",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Required when installed outside Play Store so Android allows default dialler & call permissions.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(2.dp))

        steps.forEachIndexed { index, stepText ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                    Text(
                        text = stepText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(Modifier.height(2.dp))

        OutlinedButton(
            onClick = onOpenAppInfo,
            shape = RoundedCornerShape(50),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Open App Info", fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(10.dp))

        TactileSlideToStartPill(
            onProgressChanged = onSliderProgressChanged,
            onCompleted = onComplete,
            modifier = Modifier.fillMaxWidth()
        )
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
