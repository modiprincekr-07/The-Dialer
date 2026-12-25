package com.modiprincekr.thedialer.view.screen

import android.app.Activity
import android.content.ContextWrapper
import android.Manifest
import android.content.res.Configuration
import com.modiprincekr.thedialer.view.theme.TabTransitionStyle
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CallLog
import android.telecom.TelecomManager
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import com.modiprincekr.thedialer.view.theme.scrollMotionBlur
import com.modiprincekr.thedialer.view.theme.AppLook
import com.modiprincekr.thedialer.view.theme.EyeOsColors
import com.modiprincekr.thedialer.view.theme.LocalAppLook
import com.modiprincekr.thedialer.view.theme.LocalEyeOsLiquidGlass
import com.modiprincekr.thedialer.view.theme.eyeOsGlassCircle
import com.modiprincekr.thedialer.view.theme.eyeOsGlassSurface
import com.modiprincekr.thedialer.view.theme.eyeOsIsDark
import com.modiprincekr.thedialer.view.theme.eyeOsScreenCanvas
import com.modiprincekr.thedialer.view.theme.rememberEyeOsGlassPalette
import com.modiprincekr.thedialer.view.theme.expressive.expressiveGroupedItemShape
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallReceived
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.filled.*
import android.content.Intent
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import kotlinx.coroutines.isActive
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.util.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.PermissionStatus
import com.google.accompanist.permissions.rememberPermissionState
import com.modiprincekr.thedialer.controller.CallLogViewModel
import com.modiprincekr.thedialer.modal.data.CallLogEntry
import com.modiprincekr.thedialer.controller.util.formatDateHeader
import com.modiprincekr.thedialer.controller.util.makeCall
import com.modiprincekr.thedialer.controller.util.placeCallHonoringContactSim
import com.modiprincekr.thedialer.controller.util.numbersLikelyMatch
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.modal.data.CallLogFilter
import com.modiprincekr.thedialer.view.components.*
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.ContactDetailsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.ContactScreenDestination
import com.ramcosta.composedestinations.generated.destinations.GroupsScreenDestination
import androidx.activity.compose.PredictiveBackHandler
import kotlinx.coroutines.CancellationException
import com.ramcosta.composedestinations.generated.destinations.FavoritesScreenDestination
import com.ramcosta.composedestinations.generated.destinations.NotesScreenDestination
import com.ramcosta.composedestinations.generated.destinations.OieAiChatScreenDestination
import com.ramcosta.composedestinations.generated.destinations.RecentScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import androidx.activity.compose.BackHandler
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinActivityViewModel
import com.modiprincekr.thedialer.controller.ContactsViewModel
import android.os.Build
import com.modiprincekr.thedialer.liquidglass.drawBackdrop
import com.modiprincekr.thedialer.liquidglass.effects.lens
import com.modiprincekr.thedialer.liquidglass.effects.blur
import com.modiprincekr.thedialer.liquidglass.effects.colorControls
import com.modiprincekr.thedialer.liquidglass.highlight.Highlight
import com.modiprincekr.thedialer.liquidglass.backdrops.rememberLayerBackdrop
import com.modiprincekr.thedialer.liquidglass.backdrops.layerBackdrop
import com.modiprincekr.thedialer.liquidglass.LocalLiquidGlassBackdrop
import com.modiprincekr.thedialer.view.theme.OxygenOsColors
import com.modiprincekr.thedialer.view.theme.oxygenGlass
import com.modiprincekr.thedialer.view.theme.oxygenOsIsDark
import java.util.Calendar
import java.util.Locale

private val ColorBlue   = Color(0xFF2196F3)
private val ColorRed    = Color(0xFFE91E63)
private val ColorGreen  = Color(0xFF4CAF50)
private val ColorOrange = Color(0xFFFF9800)
private val ColorPurple = Color(0xFF9C27B0)

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Destination<RootGraph>(start = true, style = TabTransitionStyle::class)
@Composable
fun RecentScreen(navController: NavController, navigator: DestinationsNavigator) {
    val permState = rememberPermissionState(Manifest.permission.READ_CALL_LOG)
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val prefs = koinInject<com.modiprincekr.thedialer.controller.util.PreferenceManager>()
    val pillNav = remember { prefs.getBoolean(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_PILL_NAV, true) }

    var showDialpad by remember { mutableStateOf(false) }
    var fabVisible by remember { mutableStateOf(false) }
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    // Hoisted selection state
    val context = LocalContext.current
    val recentsLifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var isCallLogAllowed by remember {
        mutableStateOf(com.modiprincekr.thedialer.controller.util.DefaultDialerManager.isCallLogAccessAllowed(context))
    }
    val defaultDialerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) {
        val allowed = com.modiprincekr.thedialer.controller.util.DefaultDialerManager.isCallLogAccessAllowed(context)
        isCallLogAllowed = allowed
        if (allowed) {
            try {
                org.koin.core.context.GlobalContext.get().getOrNull<CallLogViewModel>()?.refreshLogs()
            } catch (_: Throwable) {}
        }
    }
    DisposableEffect(recentsLifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                val allowed = com.modiprincekr.thedialer.controller.util.DefaultDialerManager.isCallLogAccessAllowed(context)
                if (allowed != isCallLogAllowed) {
                    isCallLogAllowed = allowed
                    if (allowed) {
                        try {
                            org.koin.core.context.GlobalContext.get().getOrNull<CallLogViewModel>()?.refreshLogs()
                        } catch (_: Throwable) {}
                    }
                }
            }
        }
        recentsLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { recentsLifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedLogs by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showSelectionDeleteConfirm by remember { mutableStateOf(false) }
    var showSelectionMenuOuter by remember { mutableStateOf(false) }

    BackHandler(enabled = selectionMode) {
        selectionMode = false
        selectedLogs = emptySet()
    }

    var fabCenter by remember { mutableStateOf<Offset?>(null) }
    var dialpadClosing by remember { mutableStateOf(false) }
    val dialpadProgress = remember { Animatable(if (showDialpad) 1f else 0f) }

    val currentNavEntry by navController.currentBackStackEntryAsState()
    val isRecentsTop = currentNavEntry?.destination?.route?.contains(RecentScreenDestination.baseRoute, ignoreCase = true) == true

    SideEffect {
        if (showDialpad && !dialpadClosing) {
            NavBarVisibilityState.hideForDialpad = true
        }
    }

    LaunchedEffect(showDialpad) {
        NavBarVisibilityState.hideForDialpad = showDialpad
        if (showDialpad) {
            dialpadClosing = false
            if (dialpadProgress.value < 0.99f) {
                dialpadProgress.snapTo(0f)
                dialpadProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = com.modiprincekr.thedialer.view.theme.animDuration(680), easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f))
                )
            }
        } else {
            dialpadProgress.snapTo(0f)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            NavBarVisibilityState.hideForDialpad = false
        }
    }

    val closeDialpad: ((() -> Unit)?) -> Unit = { onClosed ->
        if (showDialpad && !dialpadClosing) {
            dialpadClosing = true
            NavBarVisibilityState.hideForDialpad = false
            scope.launch {
                dialpadProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = com.modiprincekr.thedialer.view.theme.animDuration(520), easing = CubicBezierEasing(0.2f, 0f, 0f, 1f))
                )
                showDialpad = false
                dialpadClosing = false
                onClosed?.invoke()
            }
        }
    }

    val predictiveBackEnabled = remember(prefs.settingsChanged.collectAsState().value) {
        prefs.getBoolean(PreferenceManager.KEY_PREDICTIVE_BACK_GESTURE, true)
    }

    if (predictiveBackEnabled) {
        PredictiveBackHandler(enabled = showDialpad && !dialpadClosing && isRecentsTop) { progressFlow ->
            var isCommitted = false
            try {
                progressFlow.collect { backEvent ->
                    // Interactive scrub: scale down smoothly with gesture progress
                    val p = 1f - (backEvent.progress * 0.45f)
                    dialpadProgress.snapTo(p)
                }
                isCommitted = true
            } catch (e: CancellationException) {
                if (!isCommitted) {
                    dialpadClosing = false
                    dialpadProgress.animateTo(1f, spring(stiffness = Spring.StiffnessMediumLow))
                }
            }
            if (isCommitted) {
                closeDialpad(null)
            }
        }
    } else {
        BackHandler(enabled = showDialpad && !dialpadClosing && isRecentsTop) {
            closeDialpad(null)
        }
    }

    val isDialpadOpen = showDialpad && !dialpadClosing
    val isLight = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) >= 0.5
    val currentView = LocalView.current
    DisposableEffect(isDialpadOpen, isLight) {
        val window = (currentView.context as? Activity)?.window
        if (isDialpadOpen && isLight && window != null) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.isAppearanceLightStatusBars = true
            controller.isAppearanceLightNavigationBars = true
            window.statusBarColor = android.graphics.Color.WHITE
            window.navigationBarColor = android.graphics.Color.WHITE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isStatusBarContrastEnforced = false
                window.isNavigationBarContrastEnforced = false
            }
        }
        onDispose {
            if (isLight && window != null) {
                window.statusBarColor = android.graphics.Color.TRANSPARENT
                window.navigationBarColor = android.graphics.Color.TRANSPARENT
            }
        }
    }
    val dialpadExpandScale by animateFloatAsState(
        targetValue = if (isDialpadOpen) 2.6f else 1f,
        animationSpec = tween(
            durationMillis = if (isDialpadOpen) 680 else 520,
            easing = if (isDialpadOpen) CubicBezierEasing(0.16f, 1f, 0.3f, 1f) else CubicBezierEasing(0.2f, 0f, 0f, 1f)
        ),
        label = "dialpadExpandScale"
    )
    val dialpadFabElevation by animateDpAsState(
        targetValue = if (isDialpadOpen) 12.dp else 6.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dialpadFabElevation"
    )

    val fabScale by animateFloatAsState(
        targetValue = if (fabVisible) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "fabScale"
    )
    LaunchedEffect(Unit) {
        fabVisible = true
        if (prefs.getBoolean(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_OPEN_DIALPAD_DEFAULT, false)) {
            showDialpad = true
        }
    }

    val callLogViewModel: CallLogViewModel = koinActivityViewModel()
    val allCallLogs by callLogViewModel.allCallLogs.collectAsState()
    val contactsViewModel: ContactsViewModel = koinActivityViewModel()
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

    LaunchedEffect(permState.status) {
        if (permState.status == PermissionStatus.Granted) {
            callLogViewModel.refreshLogs()
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
                val isNewContacts = prefs.getBoolean(PreferenceManager.KEY_NEW_CONTACTS_LOGIC, false)
                if (isNewContacts) {
                    if (contactsViewModel.allContacts.value.isEmpty()) {
                        contactsViewModel.fetchContacts()
                    }
                } else {
                    contactsViewModel.fetchContacts()
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                callLogViewModel.refreshLogs()
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
                    val isNewContacts = prefs.getBoolean(PreferenceManager.KEY_NEW_CONTACTS_LOGIC, false)
                    if (isNewContacts) {
                        if (contactsViewModel.allContacts.value.isEmpty()) {
                            contactsViewModel.fetchContacts()
                        }
                    } else {
                        contactsViewModel.fetchContacts()
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var childHScrolling by remember { mutableStateOf(false) }
    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // A child LazyRow is consuming horizontal scroll – block our swipe nav
                if (kotlin.math.abs(available.x) > kotlin.math.abs(available.y)) {
                    childHScrolling = true
                }
                return Offset.Zero
            }
        }
    }

    val isRtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    val recentsBackdrop = rememberLayerBackdrop()
    val settingsVersion by prefs.settingsChanged.collectAsState()
    val dialpadBgType = remember(settingsVersion) { prefs.getString(PreferenceManager.KEY_DIALPAD_BG_TYPE, "none") ?: "none" }
    val dialpadBgPath = remember(settingsVersion) { prefs.getString(PreferenceManager.KEY_DIALPAD_BG_PATH, "") ?: "" }
    val dialpadBgFile = remember(dialpadBgPath) { if (dialpadBgPath.isNotEmpty()) java.io.File(dialpadBgPath) else null }
    val hasDialpadCustomBg = (dialpadBgType == "wallpaper") || ((dialpadBgType == "picture" || dialpadBgType == "video") && dialpadBgFile != null && dialpadBgFile.exists())
    val dialpadBgZoom = remember(settingsVersion) { prefs.getFloat(PreferenceManager.KEY_DIALPAD_BG_ZOOM, 1f) }
    val dialpadBgPanX = remember(settingsVersion) { prefs.getFloat(PreferenceManager.KEY_DIALPAD_BG_PAN_X, 0f) }
    val dialpadBgPanY = remember(settingsVersion) { prefs.getFloat(PreferenceManager.KEY_DIALPAD_BG_PAN_Y, 0f) }
    val dialpadBgDim = remember(settingsVersion) { prefs.getFloat(PreferenceManager.KEY_DIALPAD_BG_DIM, 0f) }
    val dialpadBgBlur = remember(settingsVersion) { prefs.getFloat(PreferenceManager.KEY_DIALPAD_BG_BLUR, 0f) }
    val dialpadBgVideoSpeed = remember(settingsVersion) { prefs.getFloat(PreferenceManager.KEY_DIALPAD_BG_VIDEO_SPEED, 1.0f) }

    val activity = remember(context) {
        var c: Context? = context
        while (c is ContextWrapper) {
            if (c is Activity) break
            c = c.baseContext
        }
        c as? Activity
    }

    val isEyeOsGlass = LocalAppLook.current == AppLook.FROSTED_EYEOS_GLASS
    val isMaterialExpressiveLook = LocalAppLook.current == AppLook.MATERIAL_EXPRESSIVE
    val (collapseFraction, heroNestedScroll) = com.modiprincekr.thedialer.view.components.rememberOneHandedCollapseState()
    val hasCustomRecentsBg = dialpadBgType == "wallpaper"
    Box(modifier = Modifier.fillMaxSize().eyeOsScreenCanvas(hasCustomBackground = hasCustomRecentsBg)) {
    CompositionLocalProvider(
        com.modiprincekr.thedialer.view.components.LocalExpressiveCollapseFraction provides collapseFraction
    ) {
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = dialpadProgress.value
                alpha = if (dialpadBgType == "wallpaper" && p > 0.05f) (1f - p * 1.5f).coerceIn(0f, 1f) else 1f
            }
            .nestedScroll(heroNestedScroll)
            .nestedScroll(nestedScrollConnection)
            .pointerInput(isRtl) {
                // Use PointerEventPass.Final so children (LazyColumn) get events first.
                // Only trigger navigation when the horizontal movement clearly dominates
                // vertical movement, preventing accidental swipes during scrolling.
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitPointerEvent(PointerEventPass.Final).changes.firstOrNull() ?: continue
                        if (!down.pressed) continue
                        val startX = down.position.x
                        val startY = down.position.y
                        val startTime = System.currentTimeMillis()
                        var triggered = false
                        childHScrolling = false // reset at start of each gesture
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Final)
                            val change = event.changes.firstOrNull() ?: break
                            val dx = change.position.x - startX
                            val dy = change.position.y - startY
                            val elapsed = System.currentTimeMillis() - startTime
                            if (!triggered &&
                                !change.isConsumed &&
                                !childHScrolling &&
                                elapsed >= 150L &&
                                kotlin.math.abs(dx) > 700f &&
                                kotlin.math.abs(dx) > kotlin.math.abs(dy) * 5.5f
                            ) {
                                triggered = true
                                scope.launch {
                                    TabNavigationHelper.navigateAdjacentTab(
                                        navController = navController,
                                        currentRoute = RecentScreenDestination.route,
                                        goForward = dx < 0,
                                        prefs = prefs,
                                        isRtl = isRtl
                                    )
                                }
                            }
                            if (!change.pressed) {
                                childHScrolling = false
                                break
                            }
                        }
                    }
                }
            },
        topBar = { TopBar(navController, navigator) },
        floatingActionButton = {
            val hasSplitDialpadInNav = com.modiprincekr.thedialer.view.theme.LocalNavBarStyle.current == com.modiprincekr.thedialer.view.theme.NavBarStyle.EXPRESSIVE_SPLIT
            val fabSettingsVer by prefs.settingsChanged.collectAsState()
            val showOieAiFab = remember(fabSettingsVer) {
                prefs.getBoolean(PreferenceManager.KEY_OIE_AI_FAB_ENABLED, true)
            }
            val isMaterialExpressiveRecents = LocalAppLook.current == AppLook.MATERIAL_EXPRESSIVE
            if (hasSplitDialpadInNav && !isLandscape) {
                if (showOieAiFab) {
                    if (isMaterialExpressiveRecents) {
                        SmallFloatingActionButton(
                            onClick = {
                                performAppHaptic(
                                    context,
                                    prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                                    prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
                                )
                                navigator.navigate(OieAiChatScreenDestination())
                            },
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            shape = CircleShape,
                            elevation = FloatingActionButtonDefaults.elevation(
                                defaultElevation = 2.dp,
                                pressedElevation = 4.dp
                            ),
                            modifier = Modifier
                                .navigationBarsPadding()
                                .padding(bottom = if (pillNav) 86.dp else 76.dp)
                                .size(48.dp)
                        ) {
                            OieAiOrbAvatar(size = 34.dp)
                        }
                    } else {
                        FloatingActionButton(
                            onClick = {
                                performAppHaptic(
                                    context,
                                    prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                                    prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
                                )
                                navigator.navigate(OieAiChatScreenDestination())
                            },
                            containerColor = Color(0xFF1A1FBF),
                            contentColor = Color.White,
                            shape = CircleShape,
                            elevation = FloatingActionButtonDefaults.elevation(
                                defaultElevation = 6.dp,
                                pressedElevation = 8.dp
                            ),
                            modifier = Modifier
                                .navigationBarsPadding()
                                .padding(bottom = if (pillNav) 92.dp else 80.dp)
                                .size(56.dp)
                        ) {
                            OieAiOrbAvatar(size = 46.dp)
                        }
                    }
                }
            } else {
            val recentsBlurState = rememberElementLiquidBlurState(
                lgKey = PreferenceManager.KEY_LG_RECENTS_FAB,
                blurKey = PreferenceManager.KEY_BLUR_RECENTS_FAB,
                backdrop = recentsBackdrop
            )
            val settingsVer by prefs.settingsChanged.collectAsState()
            val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5
            val isEyeOsLiquidGlass = isEyeOsGlass && LocalEyeOsLiquidGlass.current
            val isOxygenOsLook = LocalAppLook.current == AppLook.OXYGEN_OS
            val isSaturatedActive = remember(settingsVer, isDark) { prefs.isSaturatedForTheme(isDark) }
            val isDynamic = remember(settingsVer) { prefs.getBoolean(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_DYNAMIC_COLORS, true) }
            val usePrimary = isSaturatedActive || !isDynamic
            val fabBg = when {
                isOxygenOsLook -> MaterialTheme.colorScheme.primary
                isEyeOsGlass -> EyeOsColors.CallGreen
                usePrimary -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.primaryContainer
            }
            val fabFg = if (isOxygenOsLook) MaterialTheme.colorScheme.onPrimary else if (isEyeOsGlass) Color.White else if (isSaturatedActive && isDark) Color.Black else if (usePrimary) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
            val fabShape = when {
                isEyeOsGlass || isOxygenOsLook -> CircleShape
                isMaterialExpressiveRecents -> RoundedCornerShape(18.dp)
                else -> RoundedCornerShape(17.dp)
            }
            val useLiquidGlass = recentsBlurState.useLiquidGlass
            val useBlur = recentsBlurState.useBlur
            val onOpenDialpad: () -> Unit = {
                try {
                    performAppHaptic(
                        context,
                        prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                        prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
                    )
                } catch (_: Throwable) {}
                dialpadClosing = false
                showDialpad = true
            }
            val baseModifier = Modifier
                .onGloballyPositioned { coordinates ->
                    fabCenter = coordinates.boundsInRoot().center
                }
                .scale(fabScale * dialpadExpandScale)
                .then(
                    if (isLandscape) {
                        Modifier.navigationBarsPadding().padding(bottom = 12.dp, end = 8.dp)
                    } else if (pillNav) {
                        Modifier.navigationBarsPadding().padding(bottom = 92.dp)
                    } else {
                        Modifier.navigationBarsPadding().padding(bottom = 80.dp)
                    }
                )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            if (showOieAiFab && !isLandscape) {
                SmallFloatingActionButton(
                    onClick = { navigator.navigate(OieAiChatScreenDestination()) },
                    containerColor = if (isMaterialExpressiveRecents) MaterialTheme.colorScheme.secondaryContainer else Color(0xFF1A1FBF),
                    contentColor = if (isMaterialExpressiveRecents) MaterialTheme.colorScheme.onSecondaryContainer else Color.White,
                    shape = CircleShape,
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = if (isMaterialExpressiveRecents) 2.dp else 6.dp,
                        pressedElevation = if (isMaterialExpressiveRecents) 4.dp else 8.dp
                    ),
                    modifier = Modifier.size(46.dp)
                ) {
                    OieAiOrbAvatar(size = if (isMaterialExpressiveRecents) 32.dp else 38.dp)
                }
            }
            if (useLiquidGlass) {
                FloatingActionButton(
                    onClick = onOpenDialpad,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.35f),
                    contentColor = MaterialTheme.colorScheme.primary,
                    shape = fabShape,
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = 0.dp,
                        pressedElevation = 0.dp,
                        focusedElevation = 0.dp,
                        hoveredElevation = 0.dp
                    ),
                    modifier = baseModifier.applyElementLiquidBlur(
                        state = recentsBlurState,
                        shape = fabShape,
                        shadow = { com.modiprincekr.thedialer.liquidglass.shadow.Shadow.Default }
                    )
                ) { Icon(Icons.Default.Dialpad, "Dialpad") }
            } else if (useBlur) {
                Box(
                    modifier = baseModifier.applyElementLiquidBlur(
                        state = recentsBlurState,
                        shape = fabShape,
                        shadow = { com.modiprincekr.thedialer.liquidglass.shadow.Shadow.Default }
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(fabBg.copy(alpha = 0.35f), fabShape)
                    )
                    FloatingActionButton(
                        onClick = onOpenDialpad,
                        containerColor = Color.Transparent,
                        contentColor = fabFg,
                        shape = fabShape,
                        elevation = FloatingActionButtonDefaults.elevation(
                            defaultElevation = 0.dp,
                            pressedElevation = 0.dp,
                            focusedElevation = 0.dp,
                            hoveredElevation = 0.dp
                        ),
                    ) { Icon(Icons.Default.Dialpad, "Dialpad") }
                }
            } else if (isEyeOsGlass && isEyeOsLiquidGlass) {
                FloatingActionButton(
                    onClick = onOpenDialpad,
                    containerColor = Color.Transparent,
                    contentColor = fabFg,
                    shape = fabShape,
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = 0.dp,
                        pressedElevation = 0.dp,
                        focusedElevation = 0.dp,
                        hoveredElevation = 0.dp
                    ),
                    modifier = baseModifier.eyeOsGlassCircle(
                        tintColor = EyeOsColors.CallGreen,
                        elevated = true,
                        useLiquidGlass = true
                    )
                ) { Icon(Icons.Default.Dialpad, "Dialpad") }
            } else {
                FloatingActionButton(
                    onClick = onOpenDialpad,
                    containerColor = fabBg,
                    contentColor = fabFg,
                    shape = fabShape,
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = if (isEyeOsGlass) 4.dp else dialpadFabElevation,
                        pressedElevation = if (isEyeOsGlass) 6.dp else dialpadFabElevation,
                        focusedElevation = if (isEyeOsGlass) 4.dp else dialpadFabElevation,
                        hoveredElevation = if (isEyeOsGlass) 4.dp else dialpadFabElevation
                    ),
                    modifier = baseModifier
                ) { Icon(Icons.Default.Dialpad, "Dialpad") }
            }
            }
            }
        },
        containerColor = if (isEyeOsGlass) Color.Transparent else MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0)
    ) { innerPadding ->
        val needBackdropContent = rememberBackdropRequired(
            lgKey = PreferenceManager.KEY_LG_RECENTS_FAB,
            blurKey = PreferenceManager.KEY_BLUR_RECENTS_FAB
        )
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .clipToBounds()
                .then(if (needBackdropContent) Modifier.layerBackdrop(recentsBackdrop) else Modifier)
        ) {
            CallLogFullContent(
                navController = navController,
                navigator = navigator,
                isGranted = permState.status == PermissionStatus.Granted && isCallLogAllowed,
                needsDefaultDialer = !isCallLogAllowed,
                onRequestPermission = {
                    if (!isCallLogAllowed) {
                        com.modiprincekr.thedialer.controller.util.DefaultDialerManager.requestDefaultDialer(defaultDialerLauncher, context)
                    } else {
                        permState.launchPermissionRequest()
                    }
                },
                listState = listState,
                selectionMode = selectionMode,
                selectedLogs = selectedLogs,
                onSelectionModeChange = { selectionMode = it },
                onSelectedLogsChange = { selectedLogs = it },
                showSelectionDeleteConfirm = showSelectionDeleteConfirm,
                onShowSelectionDeleteConfirmChange = { showSelectionDeleteConfirm = it }
            )
        }
    }
    // Selection bar overlays at screen root level (outside Scaffold)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .align(Alignment.TopStart)
            .zIndex(10f)
    ) {
                AnimatedVisibility(
                    visible = selectionMode,
                    enter = slideInVertically(initialOffsetY = { -it }, animationSpec = tween(200, easing = FastOutSlowInEasing)) + fadeIn(animationSpec = tween(160)),
                    exit  = slideOutVertically(targetOffsetY = { -it }, animationSpec = tween(140, easing = FastOutLinearInEasing)) + fadeOut(animationSpec = tween(110))
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                        tonalElevation = 2.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { selectionMode = false; selectedLogs = emptySet() }) {
                                Icon(Icons.Default.Close, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                            Text(
                                "${selectedLogs.size} selected",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            Box {
                                IconButton(onClick = { showSelectionMenuOuter = true }) {
                                    Icon(Icons.Default.MoreVert, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                                RivoDropdownMenu(expanded = showSelectionMenuOuter, onDismissRequest = { showSelectionMenuOuter = false }) {
                                    RivoDropdownMenuItem(
                                        text = "Select All",
                                        icon = Icons.Default.SelectAll,
                                        onClick = {
                                            showSelectionMenuOuter = false
                                            selectedLogs = allCallLogs.map { "${it.number}|${it.date}" }.toSet()
                                        }
                                    )
                                    RivoDropdownMenuItem(
                                        text = "Delete",
                                        icon = Icons.Default.Delete,
                                        isDestructive = true,
                                        onClick = { showSelectionMenuOuter = false; if (selectedLogs.isNotEmpty()) showSelectionDeleteConfirm = true }
                                    )
                                    RivoDropdownMenuItem(
                                        text = "Share",
                                        icon = Icons.Default.Share,
                                        onClick = {
                                            showSelectionMenuOuter = false
                                            val text = selectedLogs.joinToString("\n") { it.split("|").firstOrNull() ?: it }
                                            val intent = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }
                                            context.startActivity(Intent.createChooser(intent, "Share call logs"))
                                        }
                                    )
                                    RivoDropdownMenuItem(
                                        text = "Deselect All",
                                        icon = Icons.Default.Close,
                                        onClick = { showSelectionMenuOuter = false; selectedLogs = emptySet() }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

        val p = dialpadProgress.value
        val isWallpaperActive = p > 0.05f && dialpadBgType == "wallpaper"
        DisposableEffect(isWallpaperActive) {
            com.modiprincekr.thedialer.controller.util.WallpaperWindowManager.setWallpaperActive(
                activity,
                "RecentsDialpad",
                isWallpaperActive
            )
            onDispose {
                com.modiprincekr.thedialer.controller.util.WallpaperWindowManager.setWallpaperActive(
                    activity,
                    "RecentsDialpad",
                    false
                )
            }
        }

        if (p > 0.001f || showDialpad) {
            // Scrim
            if (dialpadBgType != "wallpaper") {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(20f)
                        .background(Color.Black.copy(alpha = (if (isMaterialExpressiveLook) 0.55f else 0.45f) * p))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { closeDialpad(null) }
                )
            } else if (dialpadBgDim > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(20f)
                        .background(Color.Black.copy(alpha = dialpadBgDim * p))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { closeDialpad(null) }
                )
            }

            // Expanding Dialpad Container originating at the FAB
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(21f)
            ) {
                val density = LocalDensity.current
                val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
                val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }
                val pivotX = ((fabCenter?.x ?: (screenWidthPx * 0.88f)) / screenWidthPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
                val pivotY = ((fabCenter?.y ?: (screenHeightPx * 0.92f)) / screenHeightPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
                val isEyeOsDarkDialpad = eyeOsIsDark()
                val dialpadSheetBg = when {
                    hasDialpadCustomBg -> Color.Transparent
                    isEyeOsGlass -> EyeOsColors.canvasColor(isEyeOsDarkDialpad)
                    isLight -> Color(0xFFFFFFFF)
                    else -> MaterialTheme.colorScheme.surface
                }
                val sheetTopRadius = if (isMaterialExpressiveLook) 0.dp else 28.dp
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            if (!isMaterialExpressiveLook) {
                                val scale = lerp(0.10f, 1f, p)
                                scaleX = scale
                                scaleY = scale
                                transformOrigin = TransformOrigin(pivotX, pivotY)
                            }
                            this.alpha = ((p - 0.03f) / 0.97f).coerceIn(0f, 1f)
                        },
                    shape = RoundedCornerShape(
                        topStart = if (p < 0.96f && !isMaterialExpressiveLook) sheetTopRadius else 0.dp,
                        topEnd = if (p < 0.96f && !isMaterialExpressiveLook) sheetTopRadius else 0.dp,
                        bottomStart = 0.dp,
                        bottomEnd = 0.dp
                    ),
                    color = dialpadSheetBg,
                    tonalElevation = if (hasDialpadCustomBg || isLight || isEyeOsGlass) 0.dp else 4.dp
                ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    val dialpadSheetBackdrop = rememberLayerBackdrop()
                    val needDialpadBackdrop = rememberBackdropRequired(
                        lgKey = PreferenceManager.KEY_LG_DIALPAD_CALL_BUTTON,
                        blurKey = PreferenceManager.KEY_BLUR_DIALPAD_CALL_BUTTON
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (needDialpadBackdrop) Modifier.layerBackdrop(dialpadSheetBackdrop) else Modifier)
                    ) {
                        if (!hasDialpadCustomBg) {
                            val fallbackSheetCanvas = when {
                                isEyeOsGlass -> EyeOsColors.canvasColor(isEyeOsDarkDialpad)
                                isLight -> Color(0xFFFFFFFF)
                                else -> MaterialTheme.colorScheme.surface
                            }
                            Box(modifier = Modifier.fillMaxSize().background(fallbackSheetCanvas))
                        }
                        if (hasDialpadCustomBg) {
                            if (dialpadBgType == "wallpaper") {
                                if (dialpadBgDim > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = dialpadBgDim))
                                    )
                                }
                            } else if (dialpadBgFile != null) {
                                com.modiprincekr.thedialer.view.components.DialpadBackgroundLayer(
                                    bgType = dialpadBgType,
                                    bgFile = dialpadBgFile,
                                    bgZoom = dialpadBgZoom,
                                    bgPanX = dialpadBgPanX,
                                    bgPanY = dialpadBgPanY,
                                    bgDim = dialpadBgDim,
                                    bgBlur = dialpadBgBlur,
                                    bgVideoSpeed = dialpadBgVideoSpeed,
                                    modifier = Modifier.matchParentSize()
                                )
                            }
                        }
                    }
                    CompositionLocalProvider(
                        LocalDialpadBackdrop provides if (needDialpadBackdrop) dialpadSheetBackdrop else null
                    ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Transparent)
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp, bottom = 4.dp)
                                .pointerInput(Unit) {
                                     detectVerticalDragGestures { _, dragAmount ->
                                         if (dragAmount > 15f) {
                                             closeDialpad(null)
                                         }
                                     }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(3.dp),
                                color = if (hasDialpadCustomBg) Color.White.copy(alpha = 0.5f) else if (isLight) Color(0xFF74777F).copy(alpha = 0.4f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                                modifier = Modifier.size(width = 36.dp, height = 4.dp)
                            ) {}
                        }
                        com.modiprincekr.thedialer.view.theme.ProvideScaledDensity(prefs = prefs) {
                            DialPadContent(
                                navigator = navigator,
                                onDismiss = { closeDialpad(null) },
                                closing = dialpadClosing,
                                keypadDismissProgress = if (isMaterialExpressiveLook) (1f - p).coerceIn(0f, 1f) else 0f,
                                onNavigateToContact = { contactId, phoneNumber ->
                                    navigator.navigate(
                                        ContactDetailsScreenDestination(
                                            contactId = contactId,
                                            phoneNumber = phoneNumber
                                        )
                                    )
                                }
                            )
                        }
                    }
                    }
                }
                }
            }
        }
    }

private fun formatDuration(totalSeconds: Long): String {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return when {
        hours > 0 -> "${hours}h ${minutes}m"
        minutes > 0 -> "${minutes}m ${seconds}s"
        else -> "${seconds}s"
    }
}

private fun todayStartMillis(): Long {
    val cal = Calendar.getInstance()
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavouritesSection(
    favorites: List<com.modiprincekr.thedialer.modal.data.Contact>,
    isExpanded: Boolean,
    autoScroll: Boolean,
    onToggleExpand: () -> Unit,
    onContactClick: (com.modiprincekr.thedialer.modal.data.Contact) -> Unit,
    onContactLongClick: (com.modiprincekr.thedialer.modal.data.Contact) -> Unit,
    modifier: Modifier = Modifier,
    showHeaderPill: Boolean = true
) {
    if (favorites.isEmpty()) return

    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 0f else 180f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "favsChevronRotation"
    )

    val lazyRowState = rememberLazyListState()
    val density = LocalDensity.current
    val isDragged by lazyRowState.interactionSource.collectIsDraggedAsState()
    var isUserTouchingFavourites by remember { mutableStateOf(false) }

    val cycleSize = favorites.size

    LaunchedEffect(autoScroll, isExpanded, cycleSize) {
        if (autoScroll && isExpanded && cycleSize > 1) {
            val half = Int.MAX_VALUE / 2
            val startIdx = half - (half % cycleSize)
            if (lazyRowState.firstVisibleItemIndex < cycleSize * 10 ||
                lazyRowState.firstVisibleItemIndex > Int.MAX_VALUE - cycleSize * 100
            ) {
                lazyRowState.scrollToItem(startIdx)
            }
        }
    }

    LaunchedEffect(autoScroll, isExpanded, isUserTouchingFavourites, isDragged, cycleSize) {
        if (!autoScroll || !isExpanded || cycleSize <= 1) return@LaunchedEffect
        if (isUserTouchingFavourites || isDragged) return@LaunchedEffect

        // Wait for any fling momentum to finish before starting the 800ms resume grace delay
        while (isActive && lazyRowState.isScrollInProgress) {
            delay(40L)
        }
        delay(800L)

        val stepPx = with(density) { 0.85.dp.toPx() }
        while (isActive) {
            delay(20L)
            if (!isUserTouchingFavourites && !isDragged && lazyRowState.canScrollForward) {
                try {
                    lazyRowState.scrollBy(stepPx)
                } catch (_: CancellationException) {
                    break
                } catch (_: Throwable) {
                    // Ignore transient mutator contention if user takes control mid-frame
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (showHeaderPill) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f))
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = com.modiprincekr.thedialer.controller.util.tr("Favourites"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (isExpanded) "Collapse Favourites" else "Expand Favourites",
                        modifier = Modifier
                            .size(18.dp)
                            .rotate(if (isExpanded) chevronRotation else chevronRotation - 180f),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = if (!showHeaderPill) true else isExpanded,
            enter = expandVertically(animationSpec = tween(200, easing = FastOutSlowInEasing)) + fadeIn(tween(160)),
            exit = shrinkVertically(animationSpec = tween(150, easing = FastOutLinearInEasing)) + fadeOut(tween(110))
        ) {
            LazyRow(
                state = lazyRowState,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            isUserTouchingFavourites = true
                            try {
                                do {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                } while (event.changes.any { it.pressed })
                            } finally {
                                isUserTouchingFavourites = false
                            }
                        }
                    },
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (autoScroll && cycleSize > 1) {
                    items(
                        count = Int.MAX_VALUE,
                        key = { idx -> "${favorites[idx % cycleSize].id}_$idx" }
                    ) { idx ->
                        val contact = favorites[idx % cycleSize]
                        RecentsFavoriteItem(
                            contact = contact,
                            onClick = { onContactClick(contact) },
                            onLongClick = { onContactLongClick(contact) }
                        )
                    }
                } else {
                    items(favorites, key = { it.id }) { contact ->
                        RecentsFavoriteItem(
                            contact = contact,
                            onClick = { onContactClick(contact) },
                            onLongClick = { onContactLongClick(contact) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecentsFavoriteItem(
    contact: com.modiprincekr.thedialer.modal.data.Contact,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(68.dp)
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier.size(56.dp),
            contentAlignment = Alignment.Center
        ) {
            ExpressiveAvatar(
                name = contact.name,
                photoUri = contact.photoUri,
                pfpScreen = "calls",
                size = 56.dp,
                modifier = Modifier.size(56.dp)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(22.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
                    .border(1.5.dp, MaterialTheme.colorScheme.background, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Call,
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = contact.name,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            lineHeight = 14.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun CallLogFullContent(
    navController: NavController,
    navigator: DestinationsNavigator,
    isGranted: Boolean,
    needsDefaultDialer: Boolean = false,
    onRequestPermission: () -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState,
    selectionMode: Boolean = false,
    selectedLogs: Set<String> = emptySet(),
    onSelectionModeChange: (Boolean) -> Unit = {},
    onSelectedLogsChange: (Set<String>) -> Unit = {},
    showSelectionDeleteConfirm: Boolean = false,
    onShowSelectionDeleteConfirmChange: (Boolean) -> Unit = {}
) {
    val prefs = koinInject<com.modiprincekr.thedialer.controller.util.PreferenceManager>()
    val settingsVersion by prefs.settingsChanged.collectAsState()
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isEyeOsGlass = LocalAppLook.current == AppLook.FROSTED_EYEOS_GLASS
    val eyeOsPalette = rememberEyeOsGlassPalette()

    if (isGranted) {
        val viewModel: CallLogViewModel = koinActivityViewModel()
        val contactsViewModel: com.modiprincekr.thedialer.controller.ContactsViewModel = koinActivityViewModel()
        val logs by viewModel.allCallLogs.collectAsState()
        val isFullHistoryLoaded by viewModel.isFullHistoryLoaded.collectAsState()
        val isLoadingMore by viewModel.isLoadingMore.collectAsState()
        val contacts by contactsViewModel.allContacts.collectAsState()
        val selectedFilter by viewModel.selectedFilter.collectAsState()
        val selectedCategoryId by viewModel.selectedCategoryId.collectAsState()
        val allCategories = remember(settingsVersion) { prefs.getAllCallCategories() }
        val hiddenCategories = remember(settingsVersion) { prefs.getHiddenCallCategories() }
        val visibleCategories = remember(allCategories, hiddenCategories) {
            allCategories.filterNot { hiddenCategories.contains(it.id) }
        }
        val customCategories = remember(settingsVersion) { prefs.getCustomCallCategories() }

        LaunchedEffect(visibleCategories) {
            val def = prefs.getDefaultCallCategory()
            if (visibleCategories.isNotEmpty() && visibleCategories.none { it.id == selectedCategoryId }) {
                val fallback = if (visibleCategories.any { it.id == def }) def else visibleCategories.first().id
                viewModel.setCategoryId(fallback)
            }
        }

        val context = LocalContext.current
        val telecomManager = remember { context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager }

        var showSimPicker by remember { mutableStateOf(false) }
        var pendingNumber by remember { mutableStateOf<String?>(null) }
        var showAllGroupMenuPortrait by remember { mutableStateOf(false) }
        var showAllGroupMenuLandscape by remember { mutableStateOf(false) }

        // Selection mode state - hoisted to parent

        // Track previous filter index for slide direction
        val filterEntries = CallLogFilter.entries
        var previousFilterIndex by remember { mutableIntStateOf(0) }

        val hiddenIds = remember(settingsVersion) {
            val raw = prefs.getString(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_CONTACTS_HIDER_IDS, "") ?: ""
            if (raw.isBlank()) emptySet() else raw.split(",").filter { it.isNotBlank() }.toSet()
        }

        val favoriteContactIds = remember(contacts) { contacts.filter { it.isFavorite }.map { it.id }.toSet() }
        val favoritePhoneNumbers = remember(contacts) { contacts.filter { it.isFavorite }.flatMap { it.phoneNumbers }.toSet() }

        val favoriteContacts = remember(contacts, hiddenIds) {
            contacts.filter { it.isFavorite && (hiddenIds.isEmpty() || it.id !in hiddenIds) }
        }
        val savedFavoritesOrder = remember(settingsVersion) {
            prefs.getString(PreferenceManager.KEY_FAVORITES_ORDER, null)
                ?.split(",")?.filter { it.isNotEmpty() } ?: emptyList()
        }
        val orderedFavorites = remember(favoriteContacts, savedFavoritesOrder) {
            if (savedFavoritesOrder.isEmpty()) {
                favoriteContacts
            } else {
                val favMap = favoriteContacts.associateBy { it.id }
                val ordered = savedFavoritesOrder.mapNotNull { favMap[it] }.toMutableList()
                val remaining = favoriteContacts.filter { it.id !in savedFavoritesOrder }
                ordered.addAll(remaining)
                ordered
            }
        }
        val hideRecentsFavourites = remember(settingsVersion) {
            prefs.isHideRecentsFavourites()
        }
        val recentsFavStartupState = remember(settingsVersion) {
            prefs.getRecentsFavouritesStartupState()
        }
        val recentsFavAutoScroll = remember(settingsVersion) {
            prefs.isRecentsFavouritesAutoScroll()
        }
        var isExpanded by rememberSaveable(recentsFavStartupState) {
            mutableStateOf(
                when (recentsFavStartupState) {
                    PreferenceManager.RECENTS_FAVS_STARTUP_ALWAYS_COLLAPSED -> false
                    PreferenceManager.RECENTS_FAVS_STARTUP_REMEMBER_LAST -> prefs.isRecentsFavouritesLastExpanded()
                    else -> true
                }
            )
        }
        val onToggleFavoritesExpand: () -> Unit = {
            val next = !isExpanded
            isExpanded = next
            prefs.setRecentsFavouritesLastExpanded(next)
        }

        val onFavoriteContactClick: (com.modiprincekr.thedialer.modal.data.Contact) -> Unit = { contact ->
            val phoneNumber = contact.phoneNumbers.firstOrNull()
            if (!phoneNumber.isNullOrBlank()) {
                placeCallHonoringContactSim(context, prefs, contact.id, phoneNumber) {
                    pendingNumber = phoneNumber
                    showSimPicker = true
                }
            } else {
                navigator.navigate(ContactDetailsScreenDestination(contactId = contact.id))
            }
        }

        val onFavoriteContactLongClick: (com.modiprincekr.thedialer.modal.data.Contact) -> Unit = { contact ->
            val phoneNumber = contact.phoneNumbers.firstOrNull() ?: ""
            navigator.navigate(ContactDetailsScreenDestination(contactId = contact.id, phoneNumber = phoneNumber))
        }

        val filteredLogs = remember(logs, selectedCategoryId, hiddenIds, favoriteContactIds, favoritePhoneNumbers, customCategories) {
            val base = if (hiddenIds.isEmpty()) logs else logs.filter { it.contactId == null || it.contactId !in hiddenIds }
            val custom = customCategories.firstOrNull { it.id == selectedCategoryId }
            if (custom != null) {
                base.filter { entry ->
                    custom.contactPhones.any { numbersLikelyMatch(entry.number, it) }
                }
            } else {
                when (selectedCategoryId) {
                    "all" -> base
                    "contacts" -> base.filter { it.name != null && it.name != it.number && !it.isCallerIdName }
                    "favourites" -> {
                        base.filter { log ->
                            (log.contactId != null && log.contactId in favoriteContactIds) ||
                            log.number in favoritePhoneNumbers
                        }
                    }
                    "unknown" -> base.filter { it.contactId.isNullOrBlank() || it.name.isNullOrEmpty() || it.name == it.number || it.isCallerIdName }
                    "missed" -> base.filter { it.type == CallLog.Calls.MISSED_TYPE || it.type == 5 /* REJECTED */ || it.types.any { t -> t == CallLog.Calls.MISSED_TYPE || t == 5 } }
                    "incoming" -> base.filter { it.type == CallLog.Calls.INCOMING_TYPE || it.type == 7 /* ANSWERED_EXTERNALLY */ || it.types.any { t -> t == CallLog.Calls.INCOMING_TYPE || t == 7 } }
                    "outgoing" -> base.filter { it.type == CallLog.Calls.OUTGOING_TYPE || it.types.any { t -> t == CallLog.Calls.OUTGOING_TYPE } }
                    "whatsapp" -> base.filter { it.isWhatsApp }
                    "alternate" -> base.filter { it.isAlternate || com.modiprincekr.thedialer.controller.util.AlternateNumberRepository.findByNumber(context, it.number) != null }
                    else -> base
                }
            }
        }
        val totalCallsMap = remember(logs) {
            val map = mutableMapOf<String, Int>()
            for (entry in logs) {
                val key = entry.contactId?.takeIf { it.isNotBlank() } ?: entry.number.filter { it.isDigit() }.ifEmpty { entry.number }
                map[key] = (map[key] ?: 0) + entry.count
            }
            map
        }
        val groupCallsByLatest = remember(settingsVersion) {
            prefs.getBoolean(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_GROUP_CALLS_BY_LATEST, false)
        }
        val groupedLogs: Map<String, List<CallLogEntry>> = remember(filteredLogs, groupCallsByLatest) {
            if (groupCallsByLatest) {
                val groupedByNumber = LinkedHashMap<String, MutableList<CallLogEntry>>()
                for (entry in filteredLogs) {
                    val isMissed = entry.type == CallLog.Calls.MISSED_TYPE || entry.type == 5
                    val typeGroup = if (isMissed) "missed" else "normal"
                    val baseKey = entry.contactId?.takeIf { it.isNotBlank() }
                        ?: entry.number.filter { it.isDigit() }.ifEmpty { null }
                        ?: "unknown_${entry.date}_${entry.number}"
                    val key = "${baseKey}_$typeGroup"
                    groupedByNumber.getOrPut(key) { mutableListOf() }.add(entry)
                }
                val mergedList = groupedByNumber.values.map { list ->
                    val first = list.first()
                    if (list.size == 1) {
                        first
                    } else {
                        first.copy(
                            types = listOf(first.type) + list.flatMap { it.types }.filter { it != first.type },
                            callIds = list.flatMap { it.callIds }.distinct(),
                            dates = list.flatMap { it.dates }.distinct()
                        )
                    }
                }
                mergedList.sortedByDescending { it.date }.groupBy { formatDateHeader(it.date) }
            } else {
                filteredLogs.groupBy { formatDateHeader(it.date) }
            }
        }

        val contactsById = remember(contacts) {
            contacts.associateBy { it.id }
        }
        val contactsByDigits = remember(contacts) {
            val map = HashMap<String, com.modiprincekr.thedialer.modal.data.Contact>(contacts.size * 2)
            for (c in contacts) {
                for (n in c.phoneNumbers) {
                    val d = com.modiprincekr.thedialer.controller.util.normalizeNumberDigits(n)
                    if (d.isNotEmpty()) {
                        map[d] = c
                        if (d.length >= 7) {
                            map[d.takeLast(7)] = c
                        }
                    }
                }
            }
            map
        }
        val contactsByName = remember(contacts) {
            val map = HashMap<String, com.modiprincekr.thedialer.modal.data.Contact>(contacts.size)
            for (c in contacts) {
                val trimmed = c.name.trim().lowercase()
                if (trimmed.isNotEmpty()) {
                    map.putIfAbsent(trimmed, c)
                }
            }
            map
        }

        val avatarConfig = com.modiprincekr.thedialer.view.components.rememberAvatarDisplayConfig(
            prefs,
            settingsVersion,
            PreferenceManager.KEY_CALL_LOGS_PFP_SHAPE,
            PreferenceManager.KEY_CALL_LOGS_PFP_SHAPE_ANIMATE
        )
        val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5
        val isSaturatedActive = remember(settingsVersion, isDark) { prefs.isSaturatedForTheme(isDark) }
        val colorScheme = MaterialTheme.colorScheme
        val leftSwipeKey = remember(settingsVersion) { prefs.getSwipeAction("call_logs", "left") }
        val rightSwipeKey = remember(settingsVersion) { prefs.getSwipeAction("call_logs", "right") }
        val leftSwipeAction = remember(leftSwipeKey, colorScheme) { com.modiprincekr.thedialer.controller.util.SwipeActionHelper.resolveActionItem(leftSwipeKey, colorScheme) }
        val rightSwipeAction = remember(rightSwipeKey, colorScheme) { com.modiprincekr.thedialer.controller.util.SwipeActionHelper.resolveActionItem(rightSwipeKey, colorScheme) }

        val callLogDisplayConfig = remember(settingsVersion, groupCallsByLatest, hiddenIds, isSaturatedActive, leftSwipeKey, rightSwipeKey, leftSwipeAction, rightSwipeAction) {
            val fakeCallInContextMenu = prefs.getBoolean(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_FAKE_CALL_IN_CONTEXT_MENU, false)
            val use24HourTime = prefs.getBoolean(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_CALL_TIME_FORMAT_24H, false)
            val showTalkTime = prefs.getBoolean(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_SHOW_TALK_TIME_IN_CALL_LOGS, false)
            val showTotalCallsMade = groupCallsByLatest || prefs.getBoolean(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_SHOW_TOTAL_CALLS_MADE, false)
            val hideNames = prefs.getBoolean(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_CONTACTS_HIDER_HIDE_NAMES, false)
            val nameNonContactsAsUnknown = prefs.getBoolean(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_NAME_NON_CONTACTS_AS_UNKNOWN, true)
            val showSimsSetting = prefs.getBoolean(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_SHOW_SIMS_IN_CALL_LOGS, prefs.getShowSimsInCallLogsDefault())
            val sim1Color = Color(prefs.getInt(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_SIM1_COLOR, com.modiprincekr.thedialer.controller.util.PreferenceManager.DEFAULT_SIM1_COLOR))
            val sim2Color = Color(prefs.getInt(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_SIM2_COLOR, com.modiprincekr.thedialer.controller.util.PreferenceManager.DEFAULT_SIM2_COLOR))
            val isScrollAnimEnabled = prefs.getBoolean(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_SCROLL_ANIMATION, true)
            val showAvatarsInCalls = prefs.getBoolean(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_SHOW_AVATARS_CALLS, true)
            val showNumbersInCallLogs = prefs.getBoolean(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_SHOW_NUMBERS_IN_CALL_LOGS, true)
            val showMissedCallDuration = prefs.getBoolean(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_SHOW_MISSED_CALL_DURATION, false)

            com.modiprincekr.thedialer.view.components.CallLogDisplayConfig(
                use24HourTime = use24HourTime,
                showTalkTime = showTalkTime,
                showMissedCallDuration = showMissedCallDuration,
                groupCallsByLatest = groupCallsByLatest,
                showTotalCallsMade = showTotalCallsMade,
                showSims = showSimsSetting,
                hideNames = hideNames,
                hiddenIds = hiddenIds,
                nameNonContactsAsUnknown = nameNonContactsAsUnknown,
                fakeCallInContextMenu = fakeCallInContextMenu,
                showAvatars = showAvatarsInCalls,
                sim1Color = sim1Color,
                sim2Color = sim2Color,
                isScrollAnimEnabled = isScrollAnimEnabled,
                showNumbersInCallLogs = showNumbersInCallLogs,
                isSaturatedActive = isSaturatedActive,
                leftSwipeKey = leftSwipeKey,
                rightSwipeKey = rightSwipeKey,
                leftSwipeAction = leftSwipeAction,
                rightSwipeAction = rightSwipeAction
            )
        }

        if (showSelectionDeleteConfirm) {
            AlertDialog(
                onDismissRequest = { onShowSelectionDeleteConfirmChange(false) },
                title = { Text(com.modiprincekr.thedialer.controller.util.tr("Delete entries?")) },
                text = { Text(com.modiprincekr.thedialer.controller.util.tr("This will permanently delete the selected call log entries.")) },
                confirmButton = {
                    Button(
                        onClick = {
                            onShowSelectionDeleteConfirmChange(false)
                            val entriesToDelete = groupedLogs.values.flatten().filter { "${it.number}|${it.date}" in selectedLogs }
                            if (entriesToDelete.isNotEmpty()) {
                                viewModel.deleteCallLogs(entriesToDelete)
                            } else {
                                viewModel.deleteCallLogsByKeys(selectedLogs)
                            }
                            onSelectedLogsChange(emptySet())
                            onSelectionModeChange(false)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) { Text(com.modiprincekr.thedialer.controller.util.tr("Delete")) }
                },
                dismissButton = { TextButton(onClick = { onShowSelectionDeleteConfirmChange(false) }) { Text(com.modiprincekr.thedialer.controller.util.tr("Cancel")) } }
            )
        }

        // Bug fix: a new call (e.g. the first call of a new day, when the last entry in the list
        // was from yesterday) gets correctly prepended to the top of `logs` the moment it's
        // detected, but the LazyColumn's scroll position doesn't move on its own — if the user
        // was sitting at/near the top already, the new "Today" section is inserted *above* the
        // current viewport and never becomes visible until they manually scroll up, which reads
        // as "the call log isn't updating". Detect exactly that case (the very top entry's
        // identity changed) and, only when the user was already near the top of the list, scroll
        // them to it automatically. If they've scrolled down into older history, leave their
        // position alone rather than yanking them back up.
        val currentCallSession by com.modiprincekr.thedialer.controller.CallService.currentCallSession.collectAsState()
        val incomingCallSession by com.modiprincekr.thedialer.controller.CallService.incomingCallSession.collectAsState()
        val inCall = currentCallSession != null || incomingCallSession != null
        var wasInCall by remember { mutableStateOf(false) }

        LaunchedEffect(inCall) {
            if (inCall) {
                wasInCall = true
            } else if (wasInCall) {
                wasInCall = false
                listState.scrollToItem(0)
            }
        }

        val topEntryKey = remember(groupedLogs) {
            groupedLogs.entries.firstOrNull()?.value?.firstOrNull()?.let { "${it.number}_${it.date}" }
        }
        var lastKnownTopEntryKey by remember { mutableStateOf<String?>(null) }
        LaunchedEffect(topEntryKey) {
            val previous = lastKnownTopEntryKey
            lastKnownTopEntryKey = topEntryKey
            if (previous != null && topEntryKey != null && topEntryKey != previous &&
                listState.firstVisibleItemIndex == 0 &&
                listState.firstVisibleItemScrollOffset == 0 &&
                !listState.isScrollInProgress
            ) {
                listState.animateScrollToItem(0)
            }
        }


        if (showSimPicker && pendingNumber != null) {
            SimPickerDialog(
                onDismissRequest = { showSimPicker = false },
                number = pendingNumber,
                onSimSelected = { handle ->
                    makeCall(context, pendingNumber!!, handle)
                    showSimPicker = false
                }
            )
        }

        if (logs.isEmpty()) {
            // Only show a spinner on the very first launch when no disk cache exists.
            // On subsequent opens the disk cache fills instantly so this won't be seen.
            var showSpinner by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                // Give the disk cache ~200ms to arrive; only show spinner if still empty
                kotlinx.coroutines.delay(200)
                showSpinner = true
            }
            if (isLandscape) {
                com.modiprincekr.thedialer.view.components.SearchBarPill(
                    navigator = navigator,
                    prioritizeRecents = true,
                    modifier = Modifier.fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            if (showSpinner) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(36.dp), strokeWidth = 3.dp)
                }
            }
        } else {
            // Use start-of-day (midnight) for "today" so all four stat cards
            // consistently reflect the current calendar day.
            val todayStart = remember(logs) { todayStartMillis() }
            val todayLogs  = remember(logs, todayStart) { logs.filter { it.date >= todayStart } }
            val missedResetTime = remember(settingsVersion) {
                prefs.getLong(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_MISSED_CALL_RESET_TIME, 0L)
            }

            val totalToday = remember(todayLogs) { todayLogs.sumOf { it.count } }
            val incomingToday = remember(todayLogs) {
                todayLogs.sumOf { entry ->
                    if (entry.types.isNotEmpty()) {
                        entry.types.count { it == CallLog.Calls.INCOMING_TYPE || it == 7 /* ANSWERED_EXTERNALLY */ }
                    } else {
                        if (entry.type == CallLog.Calls.INCOMING_TYPE || entry.type == 7) 1 else 0
                    }
                }
            }
            val missedToday = remember(todayLogs, missedResetTime) {
                todayLogs.sumOf { entry ->
                    if (entry.types.isNotEmpty()) {
                        entry.types.count { t -> (t == CallLog.Calls.MISSED_TYPE || t == 5 /* REJECTED */) && entry.date > missedResetTime }
                    } else {
                        if ((entry.type == CallLog.Calls.MISSED_TYPE || entry.type == 5) && entry.date > missedResetTime) 1 else 0
                    }
                }
            }
            val outgoingToday = remember(todayLogs) {
                todayLogs.sumOf { entry ->
                    if (entry.types.isNotEmpty()) {
                        entry.types.count { it == CallLog.Calls.OUTGOING_TYPE }
                    } else {
                        if (entry.type == CallLog.Calls.OUTGOING_TYPE) 1 else 0
                    }
                }
            }
            val totalDurationToday = remember(todayLogs) {
                todayLogs.filter { it.duration > 0 }.sumOf { it.duration }
            }

            Column(modifier = Modifier.fillMaxSize()) {

                // Stat cards – visibility and order controlled by Call UI settings
                val showCallOverviewCard = remember(settingsVersion) {
                    prefs.getBoolean(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_SHOW_CALL_OVERVIEW_CARD, true)
                }
                val callOverviewAnimation = remember(settingsVersion) {
                    prefs.isCallOverviewAnimationEnabled()
                }
                val showToday    = remember(settingsVersion) { prefs.getBoolean(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_CALL_UI_SHOW_TODAY, true) }
                val showIncoming = remember(settingsVersion) { prefs.getBoolean(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_CALL_UI_SHOW_INCOMING, true) }
                val showMissed   = remember(settingsVersion) { prefs.getBoolean(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_CALL_UI_SHOW_MISSED, true) }
                val showOutgoing = remember(settingsVersion) { prefs.getBoolean(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_CALL_UI_SHOW_OUTGOING, true) }
                val showCallTime = remember(settingsVersion) { prefs.getBoolean(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_CALL_UI_SHOW_CALL_TIME, true) }
                val showContacts = remember(settingsVersion) { prefs.getBoolean(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_CALL_UI_SHOW_CONTACTS, false) }
                val showGroups   = remember(settingsVersion) { prefs.getBoolean(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_CALL_UI_SHOW_GROUPS, false) }
                val callUIOrder  = remember(settingsVersion) {
                    com.modiprincekr.thedialer.controller.util.PreferenceManager.parseCallUIOrder(
                        prefs.getString(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_CALL_UI_ORDER, null)
                    )
                }
                val contactsVM: ContactsViewModel = koinActivityViewModel()
                val contactsList by contactsVM.allContacts.collectAsState()
                val contactsCount = contactsList.size
                val contactGroups by contactsVM.contactGroups.collectAsState()
                val hiddenGroupIds = remember(settingsVersion) { prefs.getHiddenContactGroupIds() }
                val enabledAccountKeys by contactsVM.enabledAccountKeys.collectAsState()
                val visibleContactGroups = remember(contactGroups, hiddenGroupIds, enabledAccountKeys) {
                    contactGroups.filter { it.id !in hiddenGroupIds }.filter { group ->
                        isGroupMatchingAccountFilter(group, enabledAccountKeys)
                    }
                }
                val groupsCount = visibleContactGroups.size

                val visibleStatCards = remember(callUIOrder, showToday, showIncoming, showMissed, showOutgoing, showCallTime, showContacts, showGroups) {
                    callUIOrder.filter { key ->
                        when (key) {
                            "today"     -> showToday
                            "incoming"  -> showIncoming
                            "missed"    -> showMissed
                            "outgoing"  -> showOutgoing
                            "call_time" -> showCallTime
                            "contacts"  -> showContacts
                            "groups"    -> showGroups
                            else        -> false
                        }
                    }
                }

                @Composable
                fun buildOverviewCardSpec(cardKey: String): OverviewCardSpec? {
                    val isDarkCard = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5
                    val isExpressiveTonal = LocalAppLook.current == AppLook.MATERIAL_EXPRESSIVE
                    val tonalCardBg = MaterialTheme.colorScheme.surfaceContainerHigh
                    val tonalBadgeBg = MaterialTheme.colorScheme.secondaryContainer
                    val tonalBadgeFg = MaterialTheme.colorScheme.onSecondaryContainer
                    return when (cardKey) {
                        "today" -> OverviewCardSpec(
                            label = com.modiprincekr.thedialer.controller.util.tr("Today"),
                            value = totalToday.toString(),
                            icon = Icons.Rounded.Call,
                            iconTint = if (isExpressiveTonal) MaterialTheme.colorScheme.onPrimaryContainer else Color(0xFF1976D2),
                            containerColor = if (isExpressiveTonal) tonalCardBg else if (isDarkCard) Color(0xFF1B263B) else Color(0xFFEAF2FE),
                            badgeBgColor = if (isExpressiveTonal) MaterialTheme.colorScheme.primaryContainer else if (isDarkCard) Color(0xFF263550) else Color(0xFFD3E4FD),
                            badgeContentColor = if (isExpressiveTonal) MaterialTheme.colorScheme.onPrimaryContainer else if (isDarkCard) Color(0xFF90CAF9) else Color(0xFF1565C0),
                            onClick = { viewModel.setFilter(CallLogFilter.All) }
                        )
                        "incoming" -> OverviewCardSpec(
                            label = com.modiprincekr.thedialer.controller.util.tr("Incoming"),
                            value = incomingToday.toString(),
                            icon = Icons.Rounded.CallReceived,
                            iconTint = if (isExpressiveTonal) tonalBadgeFg else Color(0xFF0288D1),
                            containerColor = if (isExpressiveTonal) tonalCardBg else if (isDarkCard) Color(0xFF152A32) else Color(0xFFE6F4FA),
                            badgeBgColor = if (isExpressiveTonal) tonalBadgeBg else if (isDarkCard) Color(0xFF1F3A45) else Color(0xFFCEECF8),
                            badgeContentColor = if (isExpressiveTonal) tonalBadgeFg else if (isDarkCard) Color(0xFF81D4FA) else Color(0xFF0288D1),
                            onClick = { viewModel.setFilter(CallLogFilter.Incoming) }
                        )
                        "missed" -> OverviewCardSpec(
                            label = com.modiprincekr.thedialer.controller.util.tr("Missed"),
                            value = missedToday.toString(),
                            icon = Icons.AutoMirrored.Filled.CallMissed,
                            iconTint = if (isExpressiveTonal) MaterialTheme.colorScheme.onErrorContainer else Color(0xFFD32F2F),
                            containerColor = if (isExpressiveTonal) tonalCardBg else if (isDarkCard) Color(0xFF2E1922) else Color(0xFFFCE8EE),
                            badgeBgColor = if (isExpressiveTonal) MaterialTheme.colorScheme.errorContainer else if (isDarkCard) Color(0xFF421D28) else Color(0xFFF9D0DC),
                            badgeContentColor = if (isExpressiveTonal) MaterialTheme.colorScheme.onErrorContainer else if (isDarkCard) Color(0xFFEF9A9A) else Color(0xFFD32F2F),
                            onClick = { viewModel.setFilter(CallLogFilter.Missed) },
                            onLongClick = {
                                if (prefs.getBoolean(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_APP_HAPTICS, true)) {
                                    performAppHaptic(context, prefs.getString(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light", prefs.getFloat(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f))
                                }
                                prefs.setLong(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_MISSED_CALL_RESET_TIME, System.currentTimeMillis())
                                com.modiprincekr.thedialer.controller.util.MissedCallBadgeManager.markMissedCallsAsRead(context)
                            }
                        )
                        "outgoing" -> OverviewCardSpec(
                            label = com.modiprincekr.thedialer.controller.util.tr("Outgoing"),
                            value = outgoingToday.toString(),
                            icon = Icons.AutoMirrored.Filled.CallMade,
                            iconTint = if (isExpressiveTonal) tonalBadgeFg else Color(0xFF2E7D32),
                            containerColor = if (isExpressiveTonal) tonalCardBg else if (isDarkCard) Color(0xFF16291C) else Color(0xFFE7F6EC),
                            badgeBgColor = if (isExpressiveTonal) tonalBadgeBg else if (isDarkCard) Color(0xFF203B26) else Color(0xFFCEF0D8),
                            badgeContentColor = if (isExpressiveTonal) tonalBadgeFg else if (isDarkCard) Color(0xFFA5D6A7) else Color(0xFF2E7D32),
                            onClick = { viewModel.setFilter(CallLogFilter.Outgoing) }
                        )
                        "call_time" -> OverviewCardSpec(
                            label = com.modiprincekr.thedialer.controller.util.tr("Call Time"),
                            value = if (totalDurationToday > 0) formatDuration(totalDurationToday) else "0s",
                            icon = Icons.Default.Timer,
                            iconTint = if (isExpressiveTonal) tonalBadgeFg else ColorOrange,
                            containerColor = if (isExpressiveTonal) tonalCardBg else if (isDarkCard) Color(0xFF2C2016) else Color(0xFFFFF3E0),
                            badgeBgColor = if (isExpressiveTonal) tonalBadgeBg else if (isDarkCard) Color(0xFF3E2B1D) else Color(0xFFFFE0B2),
                            badgeContentColor = if (isExpressiveTonal) tonalBadgeFg else if (isDarkCard) Color(0xFFFFCC80) else Color(0xFFE65100),
                            onClick = { viewModel.setFilter(CallLogFilter.Incoming) }
                        )
                        "contacts" -> OverviewCardSpec(
                            label = com.modiprincekr.thedialer.controller.util.tr("Contacts"),
                            value = if (contactsCount > 0) contactsCount.toString() else "Open",
                            icon = Icons.Default.People,
                            iconTint = if (isExpressiveTonal) tonalBadgeFg else ColorPurple,
                            containerColor = if (isExpressiveTonal) tonalCardBg else if (isDarkCard) Color(0xFF2A1B30) else Color(0xFFF3E5F5),
                            badgeBgColor = if (isExpressiveTonal) tonalBadgeBg else if (isDarkCard) Color(0xFF3B2544) else Color(0xFFE1BEE7),
                            badgeContentColor = if (isExpressiveTonal) tonalBadgeFg else if (isDarkCard) Color(0xFFCE93D8) else Color(0xFF7B1FA2),
                            onClick = {
                                navController.navigate(ContactScreenDestination.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                        "groups" -> OverviewCardSpec(
                            label = com.modiprincekr.thedialer.controller.util.tr("Groups"),
                            value = if (groupsCount > 0) groupsCount.toString() else "Open",
                            icon = Icons.Default.Group,
                            iconTint = if (isExpressiveTonal) tonalBadgeFg else Color(0xFF00897B),
                            containerColor = if (isExpressiveTonal) tonalCardBg else if (isDarkCard) Color(0xFF142926) else Color(0xFFE0F2F1),
                            badgeBgColor = if (isExpressiveTonal) tonalBadgeBg else if (isDarkCard) Color(0xFF1E3A36) else Color(0xFFB2DFDB),
                            badgeContentColor = if (isExpressiveTonal) tonalBadgeFg else if (isDarkCard) Color(0xFF80CBC4) else Color(0xFF00695C),
                            onClick = {
                                navController.navigate(GroupsScreenDestination.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                        else -> null
                    }
                }

                @Composable
                fun StatCardItem(cardKey: String, delayMs: Long) {
                    val spec = buildOverviewCardSpec(cardKey) ?: return
                    val isExpressiveCompact = LocalAppLook.current == AppLook.MATERIAL_EXPRESSIVE
                    AnimatedStatCard(
                        delayMs = delayMs,
                        label = spec.label,
                        value = spec.value,
                        icon = spec.icon,
                        iconTint = spec.iconTint,
                        containerColor = spec.containerColor,
                        badgeBgColor = spec.badgeBgColor,
                        badgeContentColor = spec.badgeContentColor,
                        modifier = if (isExpressiveCompact) Modifier.size(width = 104.dp, height = 106.dp) else Modifier.size(110.dp),
                        onClick = spec.onClick,
                        onLongClick = spec.onLongClick
                    )
                }

                @Composable
                fun CallOverviewRow() {
                    if (callOverviewAnimation) {
                        val overviewListState = rememberLazyListState()
                        val specs = visibleStatCards.mapNotNull { buildOverviewCardSpec(it) }
                        ExpressiveCarouselOverviewRow(
                            specs = specs,
                            cardKeys = visibleStatCards,
                            listState = overviewListState
                        )
                    } else {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(visibleStatCards, key = { it }) { cardKey ->
                                val idx = visibleStatCards.indexOf(cardKey)
                                StatCardItem(cardKey, (idx * 60).toLong())
                            }
                        }
                    }
                }

                // In portrait, render stat cards and pills above the list (sticky)
                // In landscape, they go inside the LazyColumn so they scroll with content
                if (!isLandscape) {
                    if (!isEyeOsGlass && showCallOverviewCard && visibleStatCards.isNotEmpty()) {
                        CallOverviewRow()
                    }

                    if (!hideRecentsFavourites && orderedFavorites.isNotEmpty()) {
                        FavouritesSection(
                            favorites = orderedFavorites,
                            isExpanded = isExpanded,
                            autoScroll = recentsFavAutoScroll,
                            onToggleExpand = onToggleFavoritesExpand,
                            onContactClick = onFavoriteContactClick,
                            onContactLongClick = onFavoriteContactLongClick,
                            showHeaderPill = true
                        )
                    }

                    if (isEyeOsGlass || LocalAppLook.current == AppLook.OXYGEN_OS) {
                        EyeOsRecentsFilterBar(
                            visibleCategories = visibleCategories,
                            selectedCategoryId = selectedCategoryId,
                            showAllGroupMenu = showAllGroupMenuPortrait,
                            onDismissAllGroupMenu = { showAllGroupMenuPortrait = false },
                            groupCallsByLatest = groupCallsByLatest,
                            prefs = prefs,
                            context = context,
                            onSelectCategory = { catId ->
                                previousFilterIndex = visibleCategories.indexOfFirst { it.id == selectedCategoryId }
                                viewModel.setCategoryId(catId)
                                com.modiprincekr.thedialer.view.components.LiquidRippleController.triggerCentered(
                                    context,
                                    com.modiprincekr.thedialer.view.components.RippleTrigger.SECTION_CHANGE,
                                    prefs
                                )
                            },
                            onAllLongClick = {
                                if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                                    performAppHaptic(context, prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light", prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f))
                                }
                                showAllGroupMenuPortrait = true
                            }
                        )
                    } else {
                    // ── Filter pills ──────────────────────────────────────────────
                    val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5
                    val isExpressiveLookChips = LocalAppLook.current == AppLook.MATERIAL_EXPRESSIVE
                    val isSaturatedActive = remember(settingsVersion, isDark) { prefs.isSaturatedForTheme(isDark) }
                    val isDynamic = remember(settingsVersion) { prefs.getBoolean(PreferenceManager.KEY_DYNAMIC_COLORS, true) }
                    val usePrimary = isSaturatedActive || !isDynamic
                    val solidIcons = remember(settingsVersion) { prefs.getBoolean(PreferenceManager.KEY_SOLID_ICONS, false) }
                    val solidStyle = remember(settingsVersion, isDark) { prefs.getSolidIconsStyle(isDark) }
                    val isSaturatedSolidBrightDark = isDark && isSaturatedActive && solidIcons && (solidStyle == PreferenceManager.SOLID_ICONS_STYLE_BRIGHT)
                    val activeChipBg = when {
                        isExpressiveLookChips -> MaterialTheme.colorScheme.secondaryContainer
                        usePrimary -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.primaryContainer
                    }
                    val activeChipFg = when {
                        isExpressiveLookChips -> MaterialTheme.colorScheme.onSecondaryContainer
                        isSaturatedSolidBrightDark -> Color.Black
                        usePrimary -> MaterialTheme.colorScheme.onPrimary
                        else -> MaterialTheme.colorScheme.onPrimaryContainer
                    }

                    LazyRow(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(visibleCategories, key = { it.id }) { cat ->
                            val isSelected = selectedCategoryId == cat.id
                            val containerColor by animateColorAsState(
                                targetValue = if (isSelected) activeChipBg
                                              else if (isExpressiveLookChips) MaterialTheme.colorScheme.surfaceContainerHigh
                                              else MaterialTheme.colorScheme.surfaceContainerLow,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "chipColor"
                            )
                            val labelColor by animateColorAsState(
                                targetValue = if (isSelected) activeChipFg
                                              else if (isExpressiveLookChips) MaterialTheme.colorScheme.onSurfaceVariant
                                              else MaterialTheme.colorScheme.onSurface,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "chipLabelColor"
                            )
                            val scale by animateFloatAsState(
                                targetValue = if (isSelected) (if (isExpressiveLookChips) 1.03f else 1.08f) else 1f,
                                animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioMediumBouncy),
                                label = "chipScale"
                            )
                            Box {
                                Surface(
                                    shape = RoundedCornerShape(50.dp),
                                    color = containerColor,
                                    modifier = Modifier
                                        .scale(scale)
                                        .clip(RoundedCornerShape(50.dp))
                                        .combinedClickable(
                                            onClick = {
                                                previousFilterIndex = visibleCategories.indexOfFirst { it.id == selectedCategoryId }
                                                viewModel.setCategoryId(cat.id)
                                                com.modiprincekr.thedialer.view.components.LiquidRippleController.triggerCentered(
                                                    context,
                                                    com.modiprincekr.thedialer.view.components.RippleTrigger.SECTION_CHANGE,
                                                    prefs
                                                )
                                            },
                                            onLongClick = if (cat.id == "all") {
                                                {
                                                    if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                                                        performAppHaptic(context, prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light", prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f))
                                                    }
                                                    showAllGroupMenuPortrait = true
                                                }
                                            } else null
                                        )
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .height(32.dp)
                                            .padding(horizontal = 16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            com.modiprincekr.thedialer.controller.util.tr(cat.name),
                                            color = labelColor,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }

                                if (cat.id == "all") {
                                    CallGroupingDropdownMenu(
                                        expanded = showAllGroupMenuPortrait,
                                        onDismiss = { showAllGroupMenuPortrait = false },
                                        groupCallsByLatest = groupCallsByLatest,
                                        prefs = prefs,
                                        context = context
                                    )
                                }
                            }
                        }
                    }
                    }
                }

                // ── Animated content: slides left/right on filter change ──────
                // On the very first data load (startup) we use a slow fade-in so the
                // list appears gracefully instead of jumping. A data-only refresh (e.g. a
                // call log entry appearing right after a call ends) applies instantly with
                // no animation — it should never feel like something is "loading". Only an
                // actual filter change (All/Missed/etc.) gets the slide transition.
                var hasLoadedOnce by remember { mutableStateOf(false) }
                val isRtlFilter = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
                AnimatedContent(
                    targetState = selectedCategoryId,
                    transitionSpec = {
                        val filterChanged = initialState != targetState
                        if (!hasLoadedOnce) {
                            // Startup: slow gentle fade, no slide
                            fadeIn(animationSpec = tween(600, easing = LinearOutSlowInEasing)) togetherWith
                                fadeOut(animationSpec = tween(0))
                        } else if (!filterChanged) {
                            // Data-only refresh: instant, no animation whatsoever
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            val currentIdx = visibleCategories.indexOfFirst { it.id == targetState }
                            val prevIdx = visibleCategories.indexOfFirst { it.id == initialState }
                            val goingRight = if (isRtlFilter) currentIdx < prevIdx else currentIdx > prevIdx
                            if (goingRight) {
                                slideInHorizontally(
                                    initialOffsetX = { it },
                                    animationSpec = tween(300, easing = FastOutSlowInEasing)
                                ) togetherWith slideOutHorizontally(
                                    targetOffsetX = { -it },
                                    animationSpec = tween(300, easing = FastOutSlowInEasing)
                                )
                            } else {
                                slideInHorizontally(
                                    initialOffsetX = { -it },
                                    animationSpec = tween(300, easing = FastOutSlowInEasing)
                                ) togetherWith slideOutHorizontally(
                                    targetOffsetX = { it },
                                    animationSpec = tween(300, easing = FastOutSlowInEasing)
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                    label = "filterSlide"
                ) { _ ->
                    LaunchedEffect(Unit) { hasLoadedOnce = true }
                    ScrollHapticsEffect(listState = listState)
                    val isScrollingDown = com.modiprincekr.thedialer.view.components.rememberIsScrollingDown(listState)
                    CompositionLocalProvider(
                        com.modiprincekr.thedialer.view.components.LocalAvatarDisplayConfig provides avatarConfig,
                        com.modiprincekr.thedialer.view.components.LocalScrollDirectionIsDown provides isScrollingDown,
                        com.modiprincekr.thedialer.view.components.LocalPfpScreen provides "calls"
                    ) {
                    val isMaterialExpressiveList = LocalAppLook.current == AppLook.MATERIAL_EXPRESSIVE
                    val navBarBottomPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize().scrollMotionBlur(),
                        contentPadding = PaddingValues(
                            bottom = if (isMaterialExpressiveList) 164.dp + navBarBottomPad else 100.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        // In landscape, stat cards and filter pills scroll with the list
                        if (isLandscape) {
                            item(key = "search_bar_pill", contentType = "searchBar") {
                                com.modiprincekr.thedialer.view.components.SearchBarPill(
                                    navigator = navigator,
                                    prioritizeRecents = true,
                                    modifier = Modifier.fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                            if (!isEyeOsGlass && showCallOverviewCard && visibleStatCards.isNotEmpty()) {
                                item(key = "stat_cards", contentType = "statCards") {
                                    CallOverviewRow()
                                }
                            }
                            if (!hideRecentsFavourites && orderedFavorites.isNotEmpty()) {
                                item(key = "favourites_section", contentType = "favouritesSection") {
                                    FavouritesSection(
                                        favorites = orderedFavorites,
                                        isExpanded = isExpanded,
                                        autoScroll = recentsFavAutoScroll,
                                        onToggleExpand = onToggleFavoritesExpand,
                                        onContactClick = onFavoriteContactClick,
                                        onContactLongClick = onFavoriteContactLongClick,
                                        showHeaderPill = true
                                    )
                                }
                            }
                            item(key = "filter_pills", contentType = "filterPills") {
                                if (isEyeOsGlass || LocalAppLook.current == AppLook.OXYGEN_OS) {
                                    EyeOsRecentsFilterBar(
                                        visibleCategories = visibleCategories,
                                        selectedCategoryId = selectedCategoryId,
                                        showAllGroupMenu = showAllGroupMenuLandscape,
                                        onDismissAllGroupMenu = { showAllGroupMenuLandscape = false },
                                        groupCallsByLatest = groupCallsByLatest,
                                        prefs = prefs,
                                        context = context,
                                        onSelectCategory = { catId ->
                                            previousFilterIndex = visibleCategories.indexOfFirst { it.id == selectedCategoryId }
                                            viewModel.setCategoryId(catId)
                                            com.modiprincekr.thedialer.view.components.LiquidRippleController.triggerCentered(
                                                context,
                                                com.modiprincekr.thedialer.view.components.RippleTrigger.SECTION_CHANGE,
                                                prefs
                                            )
                                        },
                                        onAllLongClick = {
                                            if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                                                performAppHaptic(context, prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light", prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f))
                                            }
                                            showAllGroupMenuLandscape = true
                                        }
                                    )
                                } else {
                                val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5
                                val isSaturatedActive = remember(settingsVersion, isDark) { prefs.isSaturatedForTheme(isDark) }
                                val isDynamic = remember(settingsVersion) { prefs.getBoolean(PreferenceManager.KEY_DYNAMIC_COLORS, true) }
                                val usePrimary = isSaturatedActive || !isDynamic
                                val solidIcons = remember(settingsVersion) { prefs.getBoolean(PreferenceManager.KEY_SOLID_ICONS, false) }
                                val solidStyle = remember(settingsVersion, isDark) { prefs.getSolidIconsStyle(isDark) }
                                val isSaturatedSolidBrightDark = isDark && isSaturatedActive && solidIcons && (solidStyle == PreferenceManager.SOLID_ICONS_STYLE_BRIGHT)
                                val activeChipBg = if (usePrimary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer
                                val activeChipFg = if (isSaturatedSolidBrightDark) Color.Black else if (usePrimary) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer

                                LazyRow(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(visibleCategories, key = { it.id }) { cat ->
                                        val isSelected = selectedCategoryId == cat.id
                                        val containerColor by animateColorAsState(
                                            targetValue = if (isSelected) activeChipBg
                                                          else MaterialTheme.colorScheme.surfaceContainerLow,
                                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                            label = "chipColor"
                                        )
                                        val labelColor by animateColorAsState(
                                            targetValue = if (isSelected) activeChipFg
                                                          else MaterialTheme.colorScheme.onSurface,
                                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                            label = "chipLabelColor"
                                        )
                                        val scale by animateFloatAsState(
                                            targetValue = if (isSelected) 1.08f else 1f,
                                            animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioMediumBouncy),
                                            label = "chipScale"
                                        )
                                        Box {
                                            Surface(
                                                shape = RoundedCornerShape(50.dp),
                                                color = containerColor,
                                                modifier = Modifier
                                                    .scale(scale)
                                                    .clip(RoundedCornerShape(50.dp))
                                                    .combinedClickable(
                                                        onClick = {
                                                            previousFilterIndex = visibleCategories.indexOfFirst { it.id == selectedCategoryId }
                                                            viewModel.setCategoryId(cat.id)
                                                            com.modiprincekr.thedialer.view.components.LiquidRippleController.triggerCentered(
                                                                context,
                                                                com.modiprincekr.thedialer.view.components.RippleTrigger.SECTION_CHANGE,
                                                                prefs
                                                            )
                                                        },
                                                        onLongClick = if (cat.id == "all") {
                                                            {
                                                                if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                                                                    performAppHaptic(context, prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light", prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f))
                                                                }
                                                                showAllGroupMenuLandscape = true
                                                            }
                                                        } else null
                                                    )
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .height(32.dp)
                                                        .padding(horizontal = 16.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        com.modiprincekr.thedialer.controller.util.tr(cat.name),
                                                        color = labelColor,
                                                        style = MaterialTheme.typography.labelLarge
                                                    )
                                                }
                                            }

                                            if (cat.id == "all") {
                                                CallGroupingDropdownMenu(
                                                    expanded = showAllGroupMenuLandscape,
                                                    onDismiss = { showAllGroupMenuLandscape = false },
                                                    groupCallsByLatest = groupCallsByLatest,
                                                    prefs = prefs,
                                                    context = context
                                                )
                                            }
                                        }
                                    }
                                }
                                }
                            }
                        }

                        val directCall = prefs.getBoolean(com.modiprincekr.thedialer.controller.util.PreferenceManager.KEY_DIRECT_CALL_ON_TAP, true)
                        groupedLogs.forEach { (header, logsInGroup) ->
                            // Section header as its own item
                            if (header.isNotBlank()) {
                                item(key = "header_$header", contentType = "sectionHeader") {
                                    RivoScrollAnimatedItem(enabled = callLogDisplayConfig.isScrollAnimEnabled) {
                                        RivoSectionHeader(title = header)
                                    }
                                }
                            } else {
                                item(key = "header_top_spacer") {
                                    Spacer(modifier = Modifier.height(6.dp))
                                }
                            }
                            // Individual items per log entry with per-item rounded corners
                            itemsIndexed(
                                items = logsInGroup,
                                key = { _, lg -> lg.callIds.firstOrNull()?.toString() ?: "${lg.number}_${lg.date}" },
                                contentType = { _, _ -> "callLogEntry" }
                            ) { index, lg ->
                                val isFirst = index == 0
                                val isLast = index == logsInGroup.size - 1
                                val isMaterialExpressiveLook = LocalAppLook.current == AppLook.MATERIAL_EXPRESSIVE
                                val isOxygenOsRow = LocalAppLook.current == AppLook.OXYGEN_OS
                                val isOxygenDark = oxygenOsIsDark()
                                val cornerRadius = when {
                                    isOxygenOsRow -> 20.dp
                                    isMaterialExpressiveLook -> 18.dp
                                    isEyeOsGlass -> 16.dp
                                    else -> 28.dp
                                }
                                val topStart = if (isMaterialExpressiveLook || isFirst) cornerRadius else 0.dp
                                val topEnd = if (isMaterialExpressiveLook || isFirst) cornerRadius else 0.dp
                                val bottomStart = if (isMaterialExpressiveLook || isLast) cornerRadius else 0.dp
                                val bottomEnd = if (isMaterialExpressiveLook || isLast) cornerRadius else 0.dp
                                RivoScrollAnimatedItem(delayMs = 0L, enabled = callLogDisplayConfig.isScrollAnimEnabled) {
                                    val logRowShape = if (isMaterialExpressiveLook) {
                                        expressiveGroupedItemShape(
                                            index = index,
                                            count = logsInGroup.size,
                                            outerRadius = 18.dp,
                                            innerRadius = 4.dp
                                        )
                                    } else {
                                        RoundedCornerShape(
                                            topStart = topStart,
                                            topEnd = topEnd,
                                            bottomStart = bottomStart,
                                            bottomEnd = bottomEnd
                                        )
                                    }
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        Surface(
                                            shape = logRowShape,
                                            color = when {
                                                isEyeOsGlass -> Color.Transparent
                                                isOxygenOsRow -> OxygenOsColors.cardColor(isOxygenDark)
                                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .then(
                                                    if (isEyeOsGlass) Modifier.eyeOsGlassSurface(
                                                        shape = logRowShape,
                                                        borderWidth = 0.dp
                                                    ) else Modifier
                                                )
                                        ) {
                                            Column {
                                                if (!isFirst && !isMaterialExpressiveLook) {
                                                    HorizontalDivider(
                                                        modifier = Modifier.padding(
                                                            start = if (isEyeOsGlass) 68.dp else if (isOxygenOsRow) 0.dp else 16.dp,
                                                            end = if (isOxygenOsRow) 0.dp else 16.dp
                                                        ),
                                                        color = when {
                                                            isOxygenOsRow -> OxygenOsColors.dividerColor(isOxygenDark)
                                                            isEyeOsGlass -> eyeOsPalette.dividerColor
                                                            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                                        },
                                                        thickness = if (isOxygenOsRow) 1.dp else 0.5.dp
                                                    )
                                                }
                                                val contactKey = lg.contactId?.takeIf { it.isNotBlank() } ?: lg.number.filter { it.isDigit() }.ifEmpty { lg.number }
                                                val matchedContact = if (!lg.contactId.isNullOrBlank() && lg.contactId != "0" && lg.contactId != "-1" && lg.contactId != "null") {
                                                    contactsById[lg.contactId]
                                                } else if (lg.number.isNotBlank()) {
                                                    val digits = com.modiprincekr.thedialer.controller.util.normalizeNumberDigits(lg.number)
                                                    val byDigit = contactsByDigits[digits] ?: if (digits.length >= 7) contactsByDigits[digits.takeLast(7)] else null
                                                    byDigit ?: if (lg.isWhatsApp) contactsByName[(lg.name ?: lg.number).trim().lowercase()] else null
                                                } else if (lg.isWhatsApp) {
                                                    contactsByName[(lg.name ?: lg.number).trim().lowercase()]
                                                } else null
                                                CallLogTile(
                                                    log = lg,
                                                    config = callLogDisplayConfig,
                                                    totalCallsCount = totalCallsMap[contactKey] ?: lg.count,
                                                    isSelected = selectedLogs.contains("${lg.number}|${lg.date}"),
                                                    selectionMode = selectionMode,
                                                    navigator = navigator,
                                                    matchedContact = matchedContact,
                                                    rowShape = if (isMaterialExpressiveLook) logRowShape else null,
                                                    onSelectToggle = { log ->
                                                        val key = "${log.number}|${log.date}"
                                                        onSelectedLogsChange(if (selectedLogs.contains(key)) selectedLogs - key else selectedLogs + key)
                                                    },
                                                    onSelectMode = { log ->
                                                        onSelectionModeChange(true)
                                                        val key = "${log.number}|${log.date}"
                                                        onSelectedLogsChange(setOf(key))
                                                    },
                                                    onTileClick = { log ->
                                                        if (selectionMode) {
                                                            val key = "${log.number}|${log.date}"
                                                            onSelectedLogsChange(if (selectedLogs.contains(key)) selectedLogs - key else selectedLogs + key)
                                                        } else if (directCall) {
                                                            if (log.isWhatsApp) {
                                                                val targetNumber = when {
                                                                    log.number.isNotBlank() && log.number.any { it.isDigit() } && !log.number.contains("@") -> log.number
                                                                    matchedContact?.phoneNumbers?.firstOrNull() != null -> matchedContact.phoneNumbers.first()
                                                                    else -> log.number
                                                                }
                                                                if (log.isVideo) {
                                                                    com.modiprincekr.thedialer.controller.util.launchDirectWhatsAppVideoCall(context, targetNumber)
                                                                } else {
                                                                    com.modiprincekr.thedialer.controller.util.startWhatsAppVoiceCall(context, targetNumber)
                                                                }
                                                            } else {
                                                                val recentSlot = if (log.simSlot in 0..1) log.simSlot else null
                                                                placeCallHonoringContactSim(context, prefs, log.contactId ?: log.number, log.number, recentSlot) {
                                                                    pendingNumber = log.number; showSimPicker = true
                                                                }
                                                            }
                                                        } else {
                                                            navigator.navigate(ContactDetailsScreenDestination(contactId = log.contactId ?: "null", phoneNumber = log.number))
                                                        }
                                                    },
                                                    onAvatarClick = { log ->
                                                        navigator.navigate(ContactDetailsScreenDestination(contactId = log.contactId ?: "null", phoneNumber = log.number))
                                                    },
                                                    onButtonClick = { log ->
                                                        if (log.isWhatsApp) {
                                                            val targetNumber = when {
                                                                log.number.isNotBlank() && log.number.any { it.isDigit() } && !log.number.contains("@") -> log.number
                                                                matchedContact?.phoneNumbers?.firstOrNull() != null -> matchedContact.phoneNumbers.first()
                                                                else -> log.number
                                                            }
                                                            if (log.isVideo) {
                                                                com.modiprincekr.thedialer.controller.util.launchDirectWhatsAppVideoCall(context, targetNumber)
                                                            } else {
                                                                com.modiprincekr.thedialer.controller.util.startWhatsAppVoiceCall(context, targetNumber)
                                                            }
                                                        } else {
                                                            val recentSlot = if (log.simSlot in 0..1) log.simSlot else null
                                                            placeCallHonoringContactSim(context, prefs, log.contactId ?: log.number, log.number, recentSlot) {
                                                                pendingNumber = log.number; showSimPicker = true
                                                            }
                                                        }
                                                    },
                                                    onDelete = { viewModel.refreshLogs() }
                                                )
                                            }
                                        }
                                    }
                                }
                                if (isLast) Spacer(modifier = Modifier.height(12.dp))
                                else if (isMaterialExpressiveLook) Spacer(modifier = Modifier.height(2.dp))
                            }
                        }
                    }
                    }
                }
            }
        }
    } else {
        PermissionDeniedView(
            icon = if (needsDefaultDialer) Icons.Default.PhoneAndroid else Icons.Default.Call,
            title = if (needsDefaultDialer) "Default Phone App" else "Call History",
            description = if (needsDefaultDialer) {
                "Set The Dialer as your default phone app to view and manage your call history."
            } else {
                "The Dialer needs access to your call logs to show your recent activity and missed calls."
            },
            buttonLabel = if (needsDefaultDialer) "Set as Default" else "Grant Permission",
            onGrantClick = onRequestPermission
        )
    }
}

private data class OverviewCardSpec(
    val label: String,
    val value: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val iconTint: Color,
    val containerColor: Color,
    val badgeBgColor: Color,
    val badgeContentColor: Color,
    val onClick: () -> Unit,
    val onLongClick: (() -> Unit)? = null
)

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ExpressiveCarouselOverviewRow(
    specs: List<OverviewCardSpec>,
    cardKeys: List<String>,
    listState: androidx.compose.foundation.lazy.LazyListState
) {
    val isMaterialExpressiveCarousel = LocalAppLook.current == AppLook.MATERIAL_EXPRESSIVE
    if (isMaterialExpressiveCarousel) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            val spacing = 8.dp
            val cardHeight = 104.dp
            val cardWidth = if (specs.size in 1..4) {
                ((maxWidth - 32.dp - spacing * (specs.size - 1)) / specs.size).coerceIn(88.dp, 112.dp)
            } else {
                104.dp
            }
            val pillShape = RoundedCornerShape(18.dp)
            LazyRow(
                state = listState,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(spacing)
            ) {
                itemsIndexed(
                    items = specs,
                    key = { idx, _ -> cardKeys.getOrElse(idx) { idx.toString() } }
                ) { index, spec ->
                    var visible by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) { delay((index * 40).toLong()); visible = true }
                    val entranceAlpha by animateFloatAsState(if (visible) 1f else 0f, tween(260), label = "expressiveStatAlpha")
                    Surface(
                        shape = pillShape,
                        color = spec.containerColor,
                        modifier = Modifier
                            .size(width = cardWidth, height = cardHeight)
                            .graphicsLayer { alpha = entranceAlpha }
                            .clip(pillShape)
                            .combinedClickable(
                                onClick = spec.onClick,
                                onLongClick = spec.onLongClick
                            )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.Start
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(spec.badgeBgColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = spec.icon,
                                    contentDescription = null,
                                    tint = spec.badgeContentColor,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(1.dp),
                                horizontalAlignment = Alignment.Start
                            ) {
                                Text(
                                    text = spec.value,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = spec.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
        return
    }
    val cardHeight = 110.dp
    val cardWidth = 112.dp
    LazyRow(
        state = listState,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        itemsIndexed(
            items = specs,
            key = { idx, _ -> cardKeys.getOrElse(idx) { idx.toString() } }
        ) { index, spec ->
            val carouselMetrics by remember(listState, index) {
                derivedStateOf {
                    val layoutInfo = listState.layoutInfo
                    val vpStart = layoutInfo.viewportStartOffset.toFloat()
                    val vpEnd = layoutInfo.viewportEndOffset.toFloat()
                    val vpWidth = (vpEnd - vpStart).coerceAtLeast(1f)
                    val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
                    if (itemInfo == null) {
                        Triple(1f, 0f, false)
                    } else {
                        val itemStart = itemInfo.offset.toFloat()
                        val itemSize = itemInfo.size.toFloat().coerceAtLeast(1f)
                        val itemEnd = itemStart + itemSize
                        val itemCenter = itemStart + itemSize * 0.5f
                        val vpCenter = vpStart + vpWidth * 0.5f

                        val visiblePx = (minOf(itemEnd, vpEnd) - maxOf(itemStart, vpStart)).coerceAtLeast(0f)
                        val visFraction = (visiblePx / itemSize).coerceIn(0f, 1f)
                        val edgeInset = minOf(itemSize * 0.35f, vpWidth * 0.14f)
                        val leftProximity = ((itemCenter - vpStart) / (itemSize * 0.5f + edgeInset)).coerceIn(0f, 1f)
                        val rightProximity = ((vpEnd - itemCenter) / (itemSize * 0.5f + edgeInset)).coerceIn(0f, 1f)
                        val rawMorph = minOf(visFraction, minOf(leftProximity, rightProximity)).coerceIn(0f, 1f)
                        val eased = FastOutSlowInEasing.transform(rawMorph)
                        val parallaxNorm = ((itemCenter - vpCenter) / (vpWidth * 0.5f)).coerceIn(-1f, 1f)
                        val isOnRightEdge = itemCenter > vpCenter
                        Triple(eased, parallaxNorm, isOnRightEdge)
                    }
                }
            }

            val easedFactor = carouselMetrics.first
            val parallaxNorm = carouselMetrics.second
            val isOnRightEdge = carouselMetrics.third

            val pillWidth = androidx.compose.ui.unit.lerp(46.dp, cardWidth, easedFactor)
            val pillHeight = androidx.compose.ui.unit.lerp(cardHeight - 14.dp, cardHeight, easedFactor)
            val cardScale = 0.94f + 0.06f * easedFactor
            val textAlpha = ((easedFactor - 0.35f) / 0.55f).coerceIn(0f, 1f)
            val pillShape = RoundedCornerShape(24.dp)

            var visible by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { delay((index * 45).toLong()); visible = true }
            val entranceAlpha by animateFloatAsState(if (visible) 1f else 0f, tween(300), label = "carouselStatAlpha")

            // Fixed outer slot avoids LazyRow layout-feedback jitter while the inner pill smoothly compresses toward edges
            Box(
                modifier = Modifier
                    .size(width = cardWidth, height = cardHeight)
                    .graphicsLayer { alpha = entranceAlpha },
                contentAlignment = if (isOnRightEdge) Alignment.CenterStart else Alignment.CenterEnd
            ) {
                Surface(
                    shape = pillShape,
                    color = spec.containerColor,
                    modifier = Modifier
                        .size(width = pillWidth, height = pillHeight)
                        .graphicsLayer {
                            scaleX = cardScale
                            scaleY = cardScale
                            clip = true
                            shape = pillShape
                        }
                        .clip(pillShape)
                        .combinedClickable(
                            onClick = spec.onClick,
                            onLongClick = spec.onLongClick
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(if (easedFactor < 0.65f) Alignment.Center else Alignment.TopStart)
                                .graphicsLayer {
                                    translationX = parallaxNorm * -6f
                                    scaleX = 0.88f + 0.12f * easedFactor
                                    scaleY = 0.88f + 0.12f * easedFactor
                                }
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(spec.badgeBgColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = spec.icon,
                                contentDescription = null,
                                tint = spec.badgeContentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .graphicsLayer {
                                    alpha = textAlpha
                                    translationX = parallaxNorm * -10f
                                },
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = spec.value,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = spec.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun AnimatedStatCard(
    delayMs: Long,
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    badgeBgColor: Color? = null,
    badgeContentColor: Color? = null,
    onClick: () -> Unit = {},
    onLongClick: (() -> Unit)? = null
) {
    val isEyeOsGlass = LocalAppLook.current == AppLook.FROSTED_EYEOS_GLASS
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(delayMs); visible = true }
    val cardAlpha by animateFloatAsState(if (visible) 1f else 0f, tween(350), label = "statAlpha")
    val cardOffset by animateDpAsState(if (visible) 0.dp else 16.dp, spring(stiffness = Spring.StiffnessMediumLow), label = "statOffset")
    Box(modifier = Modifier.graphicsLayer {
        alpha = cardAlpha
        translationY = cardOffset.toPx()
    }) {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(20.dp))
                .then(
                    if (isEyeOsGlass) Modifier.eyeOsGlassSurface(
                        shape = RoundedCornerShape(20.dp),
                        tintColor = containerColor
                    ) else Modifier
                )
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
        ) {
            RivoStatCard(
                label = label,
                value = value,
                icon = icon,
                iconTint = iconTint,
                containerColor = if (isEyeOsGlass) Color.Transparent else containerColor,
                badgeBgColor = badgeBgColor,
                badgeContentColor = badgeContentColor,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun CallGroupingDropdownMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    groupCallsByLatest: Boolean,
    prefs: PreferenceManager,
    context: Context
) {
    RivoDropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss
    ) {
        RivoDropdownMenuItem(
            text = "Grouped based on date",
            icon = if (!groupCallsByLatest) Icons.Default.Check else null,
            onClick = {
                if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                    performAppHaptic(
                        context,
                        prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                        prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
                    )
                }
                prefs.setBoolean(PreferenceManager.KEY_GROUP_CALLS_BY_LATEST, false)
                prefs.setBoolean(PreferenceManager.KEY_SHOW_TOTAL_CALLS_MADE, false)
                onDismiss()
            }
        )
        RivoDropdownMenuItem(
            text = "Grouped based on number",
            icon = if (groupCallsByLatest) Icons.Default.Check else null,
            onClick = {
                if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                    performAppHaptic(
                        context,
                        prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                        prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
                    )
                }
                prefs.setBoolean(PreferenceManager.KEY_GROUP_CALLS_BY_LATEST, true)
                prefs.setBoolean(PreferenceManager.KEY_SHOW_TOTAL_CALLS_MADE, true)
                onDismiss()
            }
        )
    }
}

/**
 * Clean Right Dialer header bar: a single horizontally scrollable rectangular segmented track
 * containing all call-log filters (All, Missed, Unknown, Incoming, Outgoing, WhatsApp, etc.).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EyeOsRecentsFilterBar(
    visibleCategories: List<com.modiprincekr.thedialer.controller.util.CallCategoryItem>,
    selectedCategoryId: String,
    showAllGroupMenu: Boolean,
    onDismissAllGroupMenu: () -> Unit,
    groupCallsByLatest: Boolean,
    prefs: PreferenceManager,
    context: Context,
    onSelectCategory: (String) -> Unit,
    onAllLongClick: () -> Unit
) {
    if (visibleCategories.isEmpty()) return
    val isOxygenOsBar = LocalAppLook.current == AppLook.OXYGEN_OS
    val isGlassActive = com.modiprincekr.thedialer.view.theme.LocalEyeOsLiquidGlass.current
    val isDark = eyeOsIsDark()
    val trackBg = if (isOxygenOsBar && isGlassActive) Color.Transparent else if (isOxygenOsBar) MaterialTheme.colorScheme.surfaceContainerHigh else if (isDark) Color(0xFF1C1C1E) else Color(0xFFE5E5EA)
    val activeSegmentBg = if (isOxygenOsBar) {
        if (isDark) Color(0xFF323236) else Color.White
    } else if (isDark) Color(0xFF2C2C2E) else Color.White
    val rowListState = rememberLazyListState()

    LaunchedEffect(selectedCategoryId, visibleCategories) {
        val selectedIndex = visibleCategories.indexOfFirst { it.id == selectedCategoryId }
        if (selectedIndex >= 0) {
            rowListState.animateScrollToItem(selectedIndex)
        }
    }

    Surface(
        shape = if (isOxygenOsBar) CircleShape else RoundedCornerShape(12.dp),
        color = trackBg,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .then(if (isOxygenOsBar && isGlassActive) Modifier.oxygenGlass(shape = CircleShape, isDark = isDark, useGlass = true) else Modifier)
    ) {
        LazyRow(
            state = rowListState,
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(visibleCategories, key = { it.id }) { cat ->
                val isSelected = selectedCategoryId == cat.id
                val segmentBg by animateColorAsState(
                    targetValue = if (isSelected) activeSegmentBg else Color.Transparent,
                    animationSpec = tween(160),
                    label = "eyeOsFilterSegBg"
                )
                val segShape = if (isOxygenOsBar) CircleShape else RoundedCornerShape(9.dp)
                Surface(
                    shape = segShape,
                    color = segmentBg,
                    shadowElevation = if (isSelected && !isOxygenOsBar) 2.dp else 0.dp,
                    modifier = Modifier
                        .height(34.dp)
                        .defaultMinSize(minWidth = 64.dp)
                        .clip(segShape)
                        .combinedClickable(
                            onClick = { onSelectCategory(cat.id) },
                            onLongClick = if (cat.id == "all") onAllLongClick else null
                        )
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = com.modiprincekr.thedialer.controller.util.tr(cat.name),
                            color = if (isSelected) MaterialTheme.colorScheme.onSurface else EyeOsColors.MutedGray,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (cat.id == "all") {
                            CallGroupingDropdownMenu(
                                expanded = showAllGroupMenu,
                                onDismiss = onDismissAllGroupMenu,
                                groupCallsByLatest = groupCallsByLatest,
                                prefs = prefs,
                                context = context
                            )
                        }
                    }
                }
            }
        }
    }
}
