package com.coolappstore.evercallrecorder.by.svhp.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.CallMerge
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import android.media.MediaPlayer
import com.coolappstore.evercallrecorder.by.svhp.ui.common.SwipeActionItem
import com.coolappstore.evercallrecorder.by.svhp.ui.common.SwipeableItemContainer
import com.coolappstore.evercallrecorder.by.svhp.ui.common.DualRecordingAvatar
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.coolappstore.evercallrecorder.by.svhp.ui.viewmodels.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    appVersion: String,
    onSettingsClick: () -> Unit,
    onRecordingClick: (com.coolappstore.evercallrecorder.by.svhp.ui.viewmodels.RecordingItem, String) -> Unit = { _, _ -> },
    onSelectionModeChanged: (Boolean) -> Unit = {},
    onGlobalSearchClick: () -> Unit = {},
    onEverDialerSettingsClick: () -> Unit = {},
    everDialerSettingsButton: (@Composable () -> Unit)? = null,
    onBackClick: (() -> Unit)? = null,
    onOpenContactInfo: ((com.coolappstore.evercallrecorder.by.svhp.ui.viewmodels.RecordingItem) -> Unit)? = null,
    isMaterialExpressive: Boolean = false,
    isOneHanded: Boolean = true,
    modifier: Modifier = Modifier
) {
    val vm: HomeViewModel = viewModel()
    val recordings     by vm.recordings.collectAsState()
    val isLoading      by vm.isLoading.collectAsState()
    val query          by vm.searchQuery.collectAsState()
    val filterTab      by vm.filterTab.collectAsState()
    val sortConfig     by vm.sortConfig.collectAsState()
    val selectedUris   by vm.selectedUris.collectAsState()
    val isSelectionMode = selectedUris.isNotEmpty()
    val context = LocalContext.current
    val isLandscape = androidx.compose.ui.platform.LocalConfiguration.current.orientation ==
        android.content.res.Configuration.ORIENTATION_LANDSCAPE

    // Let the host (Ever Dialer's Recordings tab) know when the recording-selection pill is
    // showing, so it can smoothly animate its own bottom navigation pill out of the way instead
    // of the two pills overlapping.
    LaunchedEffect(isSelectionMode) { onSelectionModeChanged(isSelectionMode) }
    DisposableEffect(Unit) { onDispose { onSelectionModeChanged(false) } }

    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    BackHandler(enabled = isSelectionMode) { vm.clearSelection() }
    BackHandler(enabled = !isSelectionMode && query.isNotBlank()) {
        vm.searchQuery.value = ""
        keyboardController?.hide()
        focusManager.clearFocus()
    }

    var recordingEnabledState by remember {
        mutableStateOf(com.coolappstore.evercallrecorder.by.svhp.data.AppPreferences(context).isCallRecordingEnabled())
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refresh()
                recordingEnabledState = com.coolappstore.evercallrecorder.by.svhp.data.AppPreferences(context).isCallRecordingEnabled()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var showBulkDeleteConfirm by remember { mutableStateOf(false) }

    val rivoPrefs = remember { context.getSharedPreferences("rivo_prefs", Context.MODE_PRIVATE) }
    var pfpShapeKey by remember {
        mutableStateOf(rivoPrefs.getString("contact_info_pfp_shape", "circle") ?: "circle")
    }
    var animatePfpShape by remember {
        mutableStateOf(rivoPrefs.getBoolean("contact_info_pfp_shape_animate", true))
    }
    var appLookId by remember {
        mutableStateOf(rivoPrefs.getString("app_look", "the_dialer") ?: "the_dialer")
    }
    var appBarModeId by remember {
        mutableStateOf(rivoPrefs.getString("app_bar_mode", "one_handed") ?: "one_handed")
    }

    var isLiquidGlassOn by remember {
        mutableStateOf(
            rivoPrefs.getBoolean("liquid_glass_ui", false) ||
                rivoPrefs.getBoolean("blur_effects_ui", false)
        )
    }

    DisposableEffect(rivoPrefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { sp, key ->
            when (key) {
                "contact_info_pfp_shape" -> pfpShapeKey = sp.getString("contact_info_pfp_shape", "circle") ?: "circle"
                "contact_info_pfp_shape_animate" -> animatePfpShape = sp.getBoolean("contact_info_pfp_shape_animate", true)
                "app_look" -> appLookId = sp.getString("app_look", "the_dialer") ?: "the_dialer"
                "app_bar_mode" -> appBarModeId = sp.getString("app_bar_mode", "one_handed") ?: "one_handed"
                "liquid_glass_ui", "blur_effects_ui" -> isLiquidGlassOn = sp.getBoolean("liquid_glass_ui", false) || sp.getBoolean("blur_effects_ui", false)
            }
        }
        rivoPrefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            rivoPrefs.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }

    val isOxygenOs = appLookId == "oxygen_os"
    val useGlassButtons = isLiquidGlassOn
    val isEffectiveExpressive = isMaterialExpressive || appLookId == "material_expressive"
    val effectiveOneHanded = isOneHanded && appBarModeId == "one_handed"
    val useHeroHeader = !isEffectiveExpressive && effectiveOneHanded
    var playingUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var isInlinePlaying by remember { mutableStateOf(false) }
    val inlineMediaPlayer = remember { mutableStateOf<MediaPlayer?>(null) }
    DisposableEffect(Unit) {
        onDispose {
            try {
                inlineMediaPlayer.value?.stop()
                inlineMediaPlayer.value?.release()
            } catch (_: Throwable) {}
            inlineMediaPlayer.value = null
        }
    }
    val toggleInlinePlayback: (com.coolappstore.evercallrecorder.by.svhp.ui.viewmodels.RecordingItem) -> Unit = { targetItem ->
        val currentPlayer = inlineMediaPlayer.value
        if (playingUri == targetItem.uri && currentPlayer != null) {
            try {
                if (currentPlayer.isPlaying) {
                    currentPlayer.pause()
                    isInlinePlaying = false
                } else {
                    currentPlayer.start()
                    isInlinePlaying = true
                }
            } catch (_: Throwable) {
                isInlinePlaying = false
            }
        } else {
            try {
                currentPlayer?.stop()
                currentPlayer?.release()
            } catch (_: Throwable) {}
            inlineMediaPlayer.value = null
            playingUri = null
            isInlinePlaying = false
            try {
                val player = MediaPlayer()
                player.setDataSource(context, targetItem.uri)
                player.setOnCompletionListener {
                    isInlinePlaying = false
                    playingUri = null
                    try { it.release() } catch (_: Throwable) {}
                    if (inlineMediaPlayer.value === it) inlineMediaPlayer.value = null
                }
                player.setOnErrorListener { mp, _, _ ->
                    isInlinePlaying = false
                    playingUri = null
                    try { mp.release() } catch (_: Throwable) {}
                    if (inlineMediaPlayer.value === mp) inlineMediaPlayer.value = null
                    true
                }
                player.setOnPreparedListener { mp ->
                    mp.start()
                    playingUri = targetItem.uri
                    isInlinePlaying = true
                }
                inlineMediaPlayer.value = player
                player.prepareAsync()
            } catch (_: Throwable) {
                playingUri = null
                isInlinePlaying = false
            }
        }
    }
    val isDarkSurface = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5
    val buttonContentFg = if (isDarkSurface) Color.White else Color(0xFF111113)
    val oxygenGlassBg = if (isDarkSurface) Color(0xFF242426).copy(alpha = 0.88f) else Color(0xFFFFFFFF).copy(alpha = 0.92f)
    val oxygenGlassBorder = if (isDarkSurface) {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.05f)))
    } else {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.95f), Color.Black.copy(alpha = 0.10f)))
    }

    val isExpressivePfp = com.coolappstore.evercallrecorder.by.svhp.ui.common.RecorderPfpShapeRegistry.isExpressive(pfpShapeKey) && pfpShapeKey != "circle" && pfpShapeKey != "square"
    val shouldAnimatePfp = animatePfpShape && isExpressivePfp

    val pfpRotationAngle = if (shouldAnimatePfp) {
        val transition = rememberInfiniteTransition(label = "recorderPfpRotation")
        val rot by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 14000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "recorderPfpAngle"
        )
        rot
    } else 0f

    val homeListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val localDensity = LocalDensity.current
    val collapseRangePx = remember(localDensity, isEffectiveExpressive) {
        with(localDensity) { (if (isEffectiveExpressive) 44.dp else 160.dp).toPx() }.coerceAtLeast(1f)
    }
    var collapseOffsetPx by remember { mutableFloatStateOf(0f) }
    val heroScrollActive = effectiveOneHanded && (useHeroHeader || isEffectiveExpressive)
    LaunchedEffect(heroScrollActive) {
        if (!heroScrollActive) collapseOffsetPx = 0f
    }
    val heroNestedScroll = remember(heroScrollActive, collapseRangePx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!heroScrollActive) return Offset.Zero
                val delta = available.y
                if (delta < 0f && collapseOffsetPx < collapseRangePx) {
                    val prev = collapseOffsetPx
                    collapseOffsetPx = (collapseOffsetPx - delta).coerceIn(0f, collapseRangePx)
                    return Offset(0f, -(collapseOffsetPx - prev))
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: NestedScrollSource, source: NestedScrollSource): Offset {
                if (!heroScrollActive) return Offset.Zero
                val delta = available.y
                if (delta > 0f && collapseOffsetPx > 0f) {
                    val prev = collapseOffsetPx
                    collapseOffsetPx = (collapseOffsetPx - delta).coerceIn(0f, collapseRangePx)
                    return Offset(0f, prev - collapseOffsetPx)
                }
                return Offset.Zero
            }
        }
    }
    val rawCollapseFraction = if (!heroScrollActive) 1f else (collapseOffsetPx / collapseRangePx).coerceIn(0f, 1f)

    CompositionLocalProvider(
        com.coolappstore.evercallrecorder.by.svhp.ui.common.LocalRecorderPfpRotationAngle provides pfpRotationAngle,
        com.coolappstore.evercallrecorder.by.svhp.ui.common.LocalRecorderPfpShapeKey provides pfpShapeKey,
        com.coolappstore.evercallrecorder.by.svhp.ui.common.LocalRecorderPfpAnimate provides shouldAnimatePfp
    ) {
    Scaffold(
        modifier = modifier.fillMaxSize().nestedScroll(heroNestedScroll),
        topBar = {
            if (isEffectiveExpressive) {
                val effectiveCollapse = if (!effectiveOneHanded || isSelectionMode) 1f else rawCollapseFraction
                val expandedLargeAlpha = (1f - effectiveCollapse * 1.45f).coerceIn(0f, 1f)
                val collapsedTitleAlpha = ((effectiveCollapse - 0.35f) / 0.55f).coerceIn(0f, 1f)
                val expandedRowHeight = lerp(44.dp, 0.dp, effectiveCollapse)
                val titleHaptic = LocalHapticFeedback.current
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .windowInsetsPadding(WindowInsets.statusBars),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 0.dp
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (onBackClick != null && !isSelectionMode) {
                                Surface(
                                    onClick = onBackClick,
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.AutoMirrored.Outlined.ArrowBack,
                                            contentDescription = "Back",
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                            }
                            Text(
                                text = "Call Recorder",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 4.dp)
                                    .graphicsLayer { alpha = collapsedTitleAlpha }
                                    .then(
                                        if (onBackClick == null) {
                                            Modifier.combinedClickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                onClick = {},
                                                onLongClick = {
                                                    titleHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onSettingsClick()
                                                }
                                            )
                                        } else Modifier
                                    )
                            )
                            androidx.compose.animation.AnimatedVisibility(
                                visible = !isSelectionMode,
                                enter = fadeIn(),
                                exit = fadeOut()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (!isLandscape && onBackClick == null) {
                                        if (everDialerSettingsButton != null) {
                                            everDialerSettingsButton()
                                        } else {
                                            Surface(
                                                onClick = onEverDialerSettingsClick,
                                                modifier = Modifier.size(40.dp),
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                contentColor = MaterialTheme.colorScheme.onSurface
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        Icons.Default.Tune,
                                                        contentDescription = "The Dialer Settings",
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Surface(
                                        onClick = onSettingsClick,
                                        modifier = Modifier.size(40.dp),
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Outlined.Settings,
                                                contentDescription = "Settings",
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (expandedRowHeight > 0.5.dp) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(expandedRowHeight)
                                    .clipToBounds()
                                    .padding(horizontal = 20.dp),
                                contentAlignment = Alignment.BottomStart
                            ) {
                                Text(
                                    text = "Call Recorder",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .padding(bottom = 8.dp)
                                        .graphicsLayer { alpha = expandedLargeAlpha }
                                )
                            }
                        }
                    }
                }
            } else if (useHeroHeader) {
                val effectiveCollapse = if (!effectiveOneHanded) 1f else rawCollapseFraction
                val expandedHeight = if (!effectiveOneHanded) 56.dp else 168.dp
                val collapsedHeight = 56.dp
                val headerHeight = lerp(expandedHeight, collapsedHeight, effectiveCollapse)
                val titleSizeSp = (50f + (21f - 50f) * effectiveCollapse).sp
                val titleLineHeightSp = (56f + (26f - 56f) * effectiveCollapse).sp
                val titleLetterSpacingSp = (-1.0f + (-0.3f - (-1.0f)) * effectiveCollapse).sp

                var containerWidthPx by remember { mutableFloatStateOf(0f) }
                var actionsWidthPx by remember { mutableFloatStateOf(0f) }
                var actionsHeightPx by remember { mutableFloatStateOf(with(localDensity) { 40.dp.toPx() }) }
                var titleHeightPx by remember { mutableFloatStateOf(with(localDensity) { 56.dp.toPx() }) }

                val hasBack = onBackClick != null && !isSelectionMode
                val backSizePx = with(localDensity) { 40.dp.toPx() }
                val backGapPx = with(localDensity) { 12.dp.toPx() }
                val collapsedBarHeightPx = with(localDensity) { collapsedHeight.toPx() }
                val expandedTitleTopPx = with(localDensity) { 46.dp.toPx() }
                val expandedActionRowTopPx = with(localDensity) { 114.dp.toPx() }
                val actionsReserveGapPx = with(localDensity) { 8.dp.toPx() }

                val collapsedTitleX = if (hasBack) backSizePx + backGapPx else 0f
                val titleX = collapsedTitleX * effectiveCollapse
                val collapsedTitleY = ((collapsedBarHeightPx - titleHeightPx) * 0.5f).coerceAtLeast(0f)
                val titleY = expandedTitleTopPx + (collapsedTitleY - expandedTitleTopPx) * effectiveCollapse
                val collapsedBackY = ((collapsedBarHeightPx - backSizePx) * 0.5f).coerceAtLeast(0f)
                val backY = expandedActionRowTopPx + (collapsedBackY - expandedActionRowTopPx) * effectiveCollapse
                val collapsedActionsY = ((collapsedBarHeightPx - actionsHeightPx) * 0.5f).coerceAtLeast(0f)
                val actionsY = expandedActionRowTopPx + (collapsedActionsY - expandedActionRowTopPx) * effectiveCollapse
                val hasActions = !isSelectionMode
                val maxCollapsedTitleWidthPx = (containerWidthPx - collapsedTitleX -
                    (if (hasActions) actionsWidthPx + actionsReserveGapPx else 0f)).coerceAtLeast(1f)
                val currentTitleMaxWidthPx = if (containerWidthPx > 0f) {
                    containerWidthPx + (maxCollapsedTitleWidthPx - containerWidthPx) * effectiveCollapse
                } else {
                    Float.MAX_VALUE
                }
                val currentTitleMaxWidthDp = with(localDensity) {
                    if (currentTitleMaxWidthPx == Float.MAX_VALUE) Dp.Unspecified else currentTitleMaxWidthPx.toDp()
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .windowInsetsPadding(WindowInsets.statusBars),
                    color = MaterialTheme.colorScheme.background,
                    shadowElevation = 0.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(headerHeight)
                            .clipToBounds()
                            .padding(horizontal = 16.dp)
                            .onSizeChanged { containerWidthPx = it.width.toFloat() }
                    ) {
                        if (hasBack) {
                            Box(modifier = Modifier.offset { IntOffset(0, backY.roundToInt()) }) {
                                Surface(
                                    onClick = onBackClick!!,
                                    shape = CircleShape,
                                    color = if (useGlassButtons) oxygenGlassBg else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = if (useGlassButtons) buttonContentFg else MaterialTheme.colorScheme.onSurface,
                                    border = if (useGlassButtons) androidx.compose.foundation.BorderStroke(1.dp, oxygenGlassBorder) else null,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .offset { IntOffset(titleX.roundToInt(), titleY.roundToInt()) }
                                .then(
                                    if (currentTitleMaxWidthDp != Dp.Unspecified) Modifier.widthIn(max = currentTitleMaxWidthDp)
                                    else Modifier
                                )
                                .onSizeChanged { titleHeightPx = it.height.toFloat() },
                            contentAlignment = Alignment.CenterStart
                        ) {
                            val titleHaptic = LocalHapticFeedback.current
                            Text(
                                text = "Call Recorder",
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontSize = titleSizeSp,
                                    lineHeight = titleLineHeightSp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = titleLetterSpacingSp
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = if (!hasBack) {
                                    Modifier.combinedClickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = {},
                                        onLongClick = {
                                            titleHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onSettingsClick()
                                        }
                                    )
                                } else {
                                    Modifier
                                }
                            )
                        }

                        AnimatedVisibility(
                            visible = !isSelectionMode,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset { IntOffset(0, actionsY.roundToInt()) }
                                .onSizeChanged {
                                    actionsWidthPx = it.width.toFloat()
                                    actionsHeightPx = it.height.toFloat()
                                }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!isLandscape && onBackClick == null) {
                                    if (everDialerSettingsButton != null) {
                                        everDialerSettingsButton()
                                    } else {
                                        Surface(
                                            onClick = onEverDialerSettingsClick,
                                            modifier = Modifier.size(40.dp),
                                            shape = CircleShape,
                                            color = if (useGlassButtons) oxygenGlassBg else MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = if (useGlassButtons) buttonContentFg else MaterialTheme.colorScheme.onSurface,
                                            border = if (useGlassButtons) androidx.compose.foundation.BorderStroke(1.dp, oxygenGlassBorder) else null
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Default.Tune, contentDescription = "The Dialer Settings", modifier = Modifier.size(20.dp))
                                            }
                                        }
                                    }
                                }
                                Surface(
                                    onClick = onSettingsClick,
                                    modifier = Modifier.size(40.dp),
                                    shape = CircleShape,
                                    color = if (useGlassButtons) oxygenGlassBg else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = if (useGlassButtons) buttonContentFg else MaterialTheme.colorScheme.onSurface,
                                    border = if (useGlassButtons) androidx.compose.foundation.BorderStroke(1.dp, oxygenGlassBorder) else null
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Outlined.Settings, contentDescription = "Settings", modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
            TopAppBar(
                title = {
                    val titleHaptic = LocalHapticFeedback.current
                    Text(
                        text = "Call Recorder",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = if (onBackClick == null) {
                            Modifier.combinedClickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                                onLongClick = {
                                    titleHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSettingsClick()
                                }
                            )
                        } else {
                            Modifier
                        }
                    )
                },
                navigationIcon = {
                    if (onBackClick != null && !isSelectionMode) {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Back",
                                tint = buttonContentFg
                            )
                        }
                    }
                },
                actions = {
                    AnimatedVisibility(visible = !isSelectionMode, enter = fadeIn(), exit = fadeOut()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (!isLandscape && onBackClick == null) {
                                if (everDialerSettingsButton != null) {
                                    everDialerSettingsButton()
                                } else {
                                    Surface(
                                        onClick = onEverDialerSettingsClick,
                                        modifier = Modifier.size(40.dp),
                                        shape = if (isOxygenOs) CircleShape else RoundedCornerShape(14.dp),
                                        color = if (useGlassButtons) oxygenGlassBg else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = if (useGlassButtons) buttonContentFg else MaterialTheme.colorScheme.onSurface,
                                        border = if (useGlassButtons) androidx.compose.foundation.BorderStroke(1.dp, oxygenGlassBorder) else null
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Default.Tune,
                                                contentDescription = "The Dialer Settings",
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Surface(
                                onClick = onSettingsClick,
                                modifier = Modifier.padding(end = 8.dp).size(40.dp),
                                shape = CircleShape,
                                color = if (useGlassButtons) oxygenGlassBg else MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = if (useGlassButtons) buttonContentFg else MaterialTheme.colorScheme.onSurface,
                                border = if (useGlassButtons) androidx.compose.foundation.BorderStroke(1.dp, oxygenGlassBorder) else null
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Settings, contentDescription = "Settings", modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->

        val grouped: Map<String, List<com.coolappstore.evercallrecorder.by.svhp.ui.viewmodels.RecordingItem>> = remember(recordings) {
            recordings.groupBy { groupLabel(it.date) }
        }

        val navBarBottomRec = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding).clipToBounds()) {
            com.coolappstore.evercallrecorder.by.svhp.ui.common.ScrollHapticsEffect(listState = homeListState)
            LazyColumn(
                state = homeListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = if (isEffectiveExpressive) 144.dp + navBarBottomRec else 100.dp)
            ) {
                if (!recordingEnabledState) {
                    item {
                        CallRecordingDisabledBanner(
                            onClick = onSettingsClick,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
                item {
                    GlobalSearchPill(
                        onClick = onGlobalSearchClick,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
                item {
                    FilterPillRow(
                        filterTab = filterTab,
                        sortConfig = sortConfig,
                        isExpressiveMode = isEffectiveExpressive,
                        onFilterChange = { vm.filterTab.value = it },
                        onSortChange   = { vm.sortConfig.value = it },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
                when {
                    isLoading && recordings.isEmpty() -> item {
                        Box(modifier = Modifier.fillMaxWidth().height(240.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    recordings.isEmpty() -> item {
                        EmptyState(isFavourites = filterTab == FilterTab.FAVOURITES, hasQuery = query.isNotBlank())
                    }
                    else -> {
                        grouped.forEach { (dateLabel, items) ->
                            item(key = "header_$dateLabel") {
                                DateGroupHeader(label = dateLabel, modifier = Modifier.animateItem(fadeInSpec = tween(340), placementSpec = spring(stiffness = Spring.StiffnessLow), fadeOutSpec = tween(220)))
                            }
                            item(key = "group_$dateLabel") {
                                RecordingGroupCard(
                                    items = items,
                                    searchQuery = query,
                                    isSelectionMode = isSelectionMode,
                                    selectedUris = selectedUris,
                                    isMaterialExpressive = isEffectiveExpressive,
                                    playingUri = playingUri,
                                    isInlinePlaying = isInlinePlaying,
                                    onInlinePlayToggle = if (isEffectiveExpressive) toggleInlinePlayback else null,
                                    onFavouriteToggle = { vm.toggleFavourite(it) },
                                    onRecordingClick  = { recording -> onRecordingClick(recording, query) },
                                    onToggleSelect    = { vm.toggleSelection(it.uri) },
                                    onOpenContactInfo = onOpenContactInfo,
                                    modifier = Modifier.animateItem(fadeInSpec = tween(380, easing = FastOutSlowInEasing), placementSpec = spring(stiffness = Spring.StiffnessLow), fadeOutSpec = tween(240))
                                )
                            }
                        }
                        if (isEffectiveExpressive && recordings.size <= 3 && query.isBlank()) {
                            item(key = "expressive_summary_footer") {
                                Spacer(Modifier.height(14.dp))
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Mic,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${recordings.size} saved recording${if (recordings.size == 1) "" else "s"}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = if (recordingEnabledState) "Auto-capture active on supported calls" else "Auto-capture is currently off",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ── Floating selection bar ────────────────────────────────────────
            // Use graphicsLayer instead of AnimatedVisibility so the Surface shadow
            // is captured in the same render layer as the content — preventing the
            // one-frame shadow "blink" that AnimatedVisibility causes on Surface.
            val density = LocalDensity.current
            val offsetPx = with(density) { 110.dp.toPx() }
            val barAlpha by animateFloatAsState(
                targetValue   = if (isSelectionMode) 1f else 0f,
                animationSpec = tween(300, easing = FastOutSlowInEasing),
                label = "barAlpha"
            )
            val barTranslateY by animateFloatAsState(
                targetValue   = if (isSelectionMode) 0f else offsetPx,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness    = Spring.StiffnessMediumLow
                ),
                label = "barTranslate"
            )
            // Only keep in composition while visible to avoid wasted recompositions
            if (barAlpha > 0f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 20.dp, vertical = 48.dp)
                        .graphicsLayer {
                            alpha        = barAlpha
                            translationY = barTranslateY
                        }
                ) {
                    SelectionBar(
                        count       = selectedUris.size,
                        total       = recordings.size,
                        onCancel    = { vm.clearSelection() },
                        onSelectAll = { vm.selectAll(recordings.map { it.uri }) },
                        onShare     = {
                            val uris = ArrayList(selectedUris.toList())
                            val hasVideo = recordings.any { it.uri in selectedUris && it.extension.equals("mp4", ignoreCase = true) }
                            val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                                type = if (hasVideo) "*/*" else "audio/*"
                                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share Recordings"))
                        },
                        onDelete    = { showBulkDeleteConfirm = true }
                    )
                }
            }
        }
    }
    }

    if (showBulkDeleteConfirm) {
        val count = selectedUris.size
        AlertDialog(
            onDismissRequest = { showBulkDeleteConfirm = false },
            icon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Delete $count Recording${if (count != 1) "s" else ""}?") },
            text  = { Text("This will permanently delete the selected recording${if (count != 1) "s" else ""}. This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = { showBulkDeleteConfirm = false; vm.deleteSelected(context) },
                    colors  = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showBulkDeleteConfirm = false }) { Text("Cancel") } }
        )
    }

}

// ── Floating selection action bar ─────────────────────────────────────────────

@Composable
private fun SelectionBar(
    count: Int,
    total: Int,
    onCancel: () -> Unit,
    onSelectAll: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape          = RoundedCornerShape(28.dp),
        color          = MaterialTheme.colorScheme.surfaceContainerHighest,
        tonalElevation = 6.dp,
        shadowElevation = 0.dp,
        border         = androidx.compose.foundation.BorderStroke(
                             0.8.dp,
                             MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                         ),
        modifier       = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onCancel) {
                Icon(Icons.Rounded.Close, contentDescription = "Cancel selection", tint = MaterialTheme.colorScheme.onSurface)
            }
            Text(
                text  = "$count selected",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
            )
            if (count < total) {
                Surface(
                    onClick = onSelectAll,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    contentColor = MaterialTheme.colorScheme.primary
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.SelectAll, contentDescription = null, modifier = Modifier.size(14.dp))
                        Text("Select All", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            IconButton(onClick = onShare, enabled = count > 0) {
                Icon(Icons.Outlined.Share, contentDescription = "Share selected", tint = MaterialTheme.colorScheme.onSurface)
            }
            IconButton(onClick = onDelete, enabled = count > 0) {
                Icon(Icons.Outlined.Delete, contentDescription = "Delete selected", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

// ── Search bar ────────────────────────────────────────────────────────────────

/** Same look/behaviour as the "Search in Ever Dialer" pill shown atop the main Calls / Contacts
 *  / Favourites tabs: a non-editable pill that opens the app's single unified search screen
 *  (which also searches call recordings and recording notes) rather than filtering only the
 *  recordings list in place. */
@Composable
fun GlobalSearchPill(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val rivoPrefs = remember { context.getSharedPreferences("rivo_prefs", Context.MODE_PRIVATE) }
    val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5
    val isSaturatedActive = remember(rivoPrefs, isDark) {
        val sat = rivoPrefs.getBoolean("saturated_colors", false)
        if (!sat) false
        else {
            val modes = (rivoPrefs.getString("saturated_modes", "light,dark,white,black") ?: "light,dark,white,black")
                .split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
            val themeMode = rivoPrefs.getString("theme_mode", "auto") ?: "auto"
            val effectiveMode = when (themeMode) {
                "white" -> "white"
                "black" -> "black"
                "light" -> "light"
                "dark" -> "dark"
                "auto_bw" -> if (isDark) "black" else "white"
                else -> if (isDark) "dark" else "light"
            }
            modes.contains(effectiveMode)
        }
    }

    val searchBarBg = if (isSaturatedActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
    val searchBarFg = if (isSaturatedActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        onClick = onClick,
        modifier = modifier.height(52.dp),
        shape = CircleShape,
        color = searchBarBg
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = "Search",
                tint = searchBarFg
            )
            Text(
                text = "Search recordings",
                style = MaterialTheme.typography.bodyLarge,
                color = searchBarFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

// ── Filter + Sort pills ────────────────────────────────────────────────────────

@Composable
private fun FilterPillRow(
    filterTab: FilterTab,
    sortConfig: SortConfig,
    onFilterChange: (FilterTab) -> Unit,
    onSortChange: (SortConfig) -> Unit,
    modifier: Modifier = Modifier,
    isExpressiveMode: Boolean = false
) {
    var showSortMenu by remember { mutableStateOf(false) }
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterPill(label = "All",        selected = filterTab == FilterTab.ALL,        icon = Icons.Outlined.List,          isExpressiveMode = isExpressiveMode, onClick = { onFilterChange(FilterTab.ALL) })
        FilterPill(label = "Favourites", selected = filterTab == FilterTab.FAVOURITES, icon = Icons.Outlined.FavoriteBorder, isExpressiveMode = isExpressiveMode, onClick = { onFilterChange(FilterTab.FAVOURITES) })
        Spacer(Modifier.weight(1f))
        Box {
            val sortLabel = when (sortConfig.field) {
                SortField.TIME, SortField.DATE -> "Date"
                SortField.NAME -> "Name"
            }
            FilterPill(
                label = sortLabel,
                selected = false,
                icon = Icons.Outlined.Sort,
                trailingIcon = if (sortConfig.order == SortOrder.DESC) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                isExpressiveMode = isExpressiveMode,
                onClick = { showSortMenu = true }
            )
            DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }, shape = RoundedCornerShape(16.dp)) {
                SortOption.entries.forEach { opt ->
                    val selected = sortConfig.field == opt.field && sortConfig.order == opt.order
                    DropdownMenuItem(
                        text = { Text(opt.label, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal) },
                        leadingIcon = { Icon(opt.icon, null, tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) },
                        trailingIcon = if (selected) {{ Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp)) }} else null,
                        onClick = { onSortChange(SortConfig(opt.field, opt.order)); showSortMenu = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterPill(label: String, selected: Boolean, icon: ImageVector, trailingIcon: ImageVector? = null, isExpressiveMode: Boolean = false, onClick: () -> Unit) {
    val containerColor = when {
        selected && isExpressiveMode -> MaterialTheme.colorScheme.secondaryContainer
        selected -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val isDarkContainer = androidx.core.graphics.ColorUtils.calculateLuminance(containerColor.toArgb()) < 0.5
    val rawSelectedContent = if (isExpressiveMode) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
    val selectedLooksWashedOut = !isDarkContainer &&
        androidx.core.graphics.ColorUtils.calculateLuminance(rawSelectedContent.toArgb()) > 0.65
    val contentColor = when {
        selected && selectedLooksWashedOut -> Color(0xFF111113)
        selected -> rawSelectedContent
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(onClick = onClick, shape = CircleShape, color = containerColor, contentColor = contentColor, tonalElevation = 0.dp) {
        Row(modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
            if (trailingIcon != null) Icon(trailingIcon, contentDescription = null, modifier = Modifier.size(14.dp))
        }
    }
}

// ── Sort options ──────────────────────────────────────────────────────────────

private enum class SortOption(val label: String, val field: SortField, val order: SortOrder, val icon: ImageVector) {
    DATE_DESC("Newest first",  SortField.TIME, SortOrder.DESC, Icons.Rounded.ArrowDownward),
    DATE_ASC ("Oldest first",  SortField.TIME, SortOrder.ASC,  Icons.Rounded.ArrowUpward),
    NAME_ASC ("Name A → Z",    SortField.NAME, SortOrder.ASC,  Icons.Rounded.ArrowDownward),
    NAME_DESC("Name Z → A",    SortField.NAME, SortOrder.DESC, Icons.Rounded.ArrowUpward)
}

// ── Date group header ─────────────────────────────────────────────────────────

@Composable
private fun DateGroupHeader(label: String, modifier: Modifier = Modifier) {
    Text(text = label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier.padding(horizontal = 20.dp, vertical = 6.dp))
}

// ── Recording group card ──────────────────────────────────────────────────────

@Composable
private fun RecordingGroupCard(
    items: List<com.coolappstore.evercallrecorder.by.svhp.ui.viewmodels.RecordingItem>,
    searchQuery: String,
    isSelectionMode: Boolean,
    selectedUris: Set<android.net.Uri>,
    onFavouriteToggle: (com.coolappstore.evercallrecorder.by.svhp.ui.viewmodels.RecordingItem) -> Unit,
    onRecordingClick:  (com.coolappstore.evercallrecorder.by.svhp.ui.viewmodels.RecordingItem) -> Unit,
    onToggleSelect:    (com.coolappstore.evercallrecorder.by.svhp.ui.viewmodels.RecordingItem) -> Unit,
    isMaterialExpressive: Boolean = false,
    playingUri: android.net.Uri? = null,
    isInlinePlaying: Boolean = false,
    onInlinePlayToggle: ((com.coolappstore.evercallrecorder.by.svhp.ui.viewmodels.RecordingItem) -> Unit)? = null,
    onOpenContactInfo: ((com.coolappstore.evercallrecorder.by.svhp.ui.viewmodels.RecordingItem) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (isMaterialExpressive) {
        Column(
            modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items.forEachIndexed { index, item ->
                val topRadius = if (index == 0) 18.dp else 4.dp
                val bottomRadius = if (index == items.lastIndex) 18.dp else 4.dp
                val itemShape = RoundedCornerShape(
                    topStart = topRadius,
                    topEnd = topRadius,
                    bottomStart = bottomRadius,
                    bottomEnd = bottomRadius
                )
                Surface(
                    shape = itemShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RecordingRow(
                        item = item,
                        searchQuery = searchQuery,
                        isSelectionMode = isSelectionMode,
                        isSelected = item.uri in selectedUris,
                        shape = itemShape,
                        isPlayingInline = playingUri == item.uri && isInlinePlaying,
                        onInlinePlayToggle = onInlinePlayToggle?.let { toggle -> { toggle(item) } },
                        onFavouriteToggle = { onFavouriteToggle(item) },
                        onClick = {
                            if (isSelectionMode) onToggleSelect(item)
                            else onRecordingClick(item)
                        },
                        onEnterSelectionMode = { onToggleSelect(item) },
                        onOpenContactInfo = onOpenContactInfo
                    )
                }
            }
        }
        return
    }
    Card(
        modifier  = modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape     = RoundedCornerShape(20.dp),
        colors    = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
            items.forEachIndexed { index, item ->
                val rowShape = RoundedCornerShape(
                    topStart = if (index == 0) 20.dp else 0.dp,
                    topEnd = if (index == 0) 20.dp else 0.dp,
                    bottomStart = if (index == items.lastIndex) 20.dp else 0.dp,
                    bottomEnd = if (index == items.lastIndex) 20.dp else 0.dp
                )
                RecordingRow(
                    item            = item,
                    searchQuery     = searchQuery,
                    isSelectionMode = isSelectionMode,
                    isSelected      = item.uri in selectedUris,
                    shape           = rowShape,
                    onFavouriteToggle = { onFavouriteToggle(item) },
                    onClick         = {
                        if (isSelectionMode) onToggleSelect(item)
                        else onRecordingClick(item)
                    },
                    onEnterSelectionMode = { onToggleSelect(item) },
                    onOpenContactInfo = onOpenContactInfo
                )
                if (index < items.lastIndex) {
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

private fun resolveRecordingSwipeAction(
    actionKey: String,
    colorScheme: androidx.compose.material3.ColorScheme
): SwipeActionItem? {
    return when (actionKey) {
        "share" -> SwipeActionItem(
            key = actionKey,
            label = "Share",
            icon = Icons.Outlined.Share,
            backgroundColor = colorScheme.tertiary,
            contentColor = colorScheme.onTertiary,
            isDestructive = false
        )
        "delete" -> SwipeActionItem(
            key = actionKey,
            label = "Delete",
            icon = Icons.Outlined.Delete,
            backgroundColor = colorScheme.error,
            contentColor = colorScheme.onError,
            isDestructive = true
        )
        "toggle_favourite", "toggle_favorite" -> SwipeActionItem(
            key = actionKey,
            label = "Favourite",
            icon = Icons.Rounded.Favorite,
            backgroundColor = colorScheme.primary,
            contentColor = colorScheme.onPrimary,
            isDestructive = false
        )
        "view_info" -> SwipeActionItem(
            key = actionKey,
            label = "Info",
            icon = Icons.Outlined.Info,
            backgroundColor = colorScheme.secondary,
            contentColor = colorScheme.onSecondary,
            isDestructive = false
        )
        "select" -> SwipeActionItem(
            key = actionKey,
            label = "Select",
            icon = Icons.Outlined.CheckCircle,
            backgroundColor = colorScheme.secondary,
            contentColor = colorScheme.onSecondary,
            isDestructive = false
        )
        "call", "call_back" -> SwipeActionItem(
            key = actionKey,
            label = "Call",
            icon = Icons.Outlined.Call,
            backgroundColor = colorScheme.primary,
            contentColor = colorScheme.onPrimary,
            isDestructive = false
        )
        else -> null
    }
}

// ── Single recording row ──────────────────────────────────────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecordingRow(
    item: com.coolappstore.evercallrecorder.by.svhp.ui.viewmodels.RecordingItem,
    searchQuery: String,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(0.dp),
    isPlayingInline: Boolean = false,
    onInlinePlayToggle: (() -> Unit)? = null,
    onFavouriteToggle: () -> Unit,
    onClick: () -> Unit,
    onEnterSelectionMode: () -> Unit,
    onOpenContactInfo: ((com.coolappstore.evercallrecorder.by.svhp.ui.viewmodels.RecordingItem) -> Unit)? = null
) {
    val vm: HomeViewModel = viewModel()
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val sharedPrefs = remember(context) { context.getSharedPreferences("rivo_prefs", Context.MODE_PRIVATE) }
    var leftSwipeKey by remember {
        mutableStateOf(sharedPrefs.getString("swipe_action_recordings_left", "none") ?: "none")
    }
    var rightSwipeKey by remember {
        mutableStateOf(sharedPrefs.getString("swipe_action_recordings_right", "none") ?: "none")
    }

    DisposableEffect(sharedPrefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { sp, key ->
            if (key == "swipe_action_recordings_left") {
                leftSwipeKey = sp.getString("swipe_action_recordings_left", "none") ?: "none"
            } else if (key == "swipe_action_recordings_right") {
                rightSwipeKey = sp.getString("swipe_action_recordings_right", "none") ?: "none"
            }
        }
        sharedPrefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            sharedPrefs.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }

    val leftSwipeAction = remember(leftSwipeKey, colorScheme) { resolveRecordingSwipeAction(leftSwipeKey, colorScheme) }
    val rightSwipeAction = remember(rightSwipeKey, colorScheme) { resolveRecordingSwipeAction(rightSwipeKey, colorScheme) }

    val isIncoming = item.direction == "in"
    val accentColor = if (isIncoming) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
    val directionIcon  = if (isIncoming) Icons.Rounded.CallReceived else Icons.Rounded.CallMade
    val directionLabel = if (isIncoming) "Incoming" else "Outgoing"
    val timeStr    = item.date?.let { java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault()).format(it) } ?: ""
    val displayName = when {
        item.isMergedCall || item.isMultiCall -> {
            val p1 = item.contactName?.ifBlank { null } ?: item.phoneNumber
            val p2 = item.secondContactName?.ifBlank { null } ?: item.secondPhoneNumber ?: ""
            if (p2.isNotBlank()) "$p1 & $p2" else p1
        }
        else -> item.contactName?.ifBlank { null } ?: item.phoneNumber
    }

    var showMenu        by remember { mutableStateOf(false) }
    var showInfoDialog  by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    fun executeRecordingAction(actionKey: String) {
        when (actionKey) {
            "share" -> {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = if (item.extension.equals("mp4", ignoreCase = true)) "video/mp4" else "audio/*"
                    putExtra(Intent.EXTRA_STREAM, item.uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "Share Recording"))
            }
            "delete" -> {
                showDeleteConfirm = true
            }
            "toggle_favourite", "toggle_favorite" -> {
                onFavouriteToggle()
            }
            "view_info" -> {
                showInfoDialog = true
            }
            "select" -> {
                onEnterSelectionMode()
            }
            "call", "call_back" -> {
                if (item.phoneNumber.isNotBlank()) {
                    val dialIntent = Intent(Intent.ACTION_CALL, android.net.Uri.parse("tel:${android.net.Uri.encode(item.phoneNumber)}")).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    try {
                        context.startActivity(dialIntent)
                    } catch (e: Exception) {
                        context.startActivity(Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:${android.net.Uri.encode(item.phoneNumber)}")).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        })
                    }
                }
            }
        }
    }

    var photoBitmap by remember(item.phoneNumber) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(item.phoneNumber) { photoBitmap = vm.loadContactPhoto(context, item.phoneNumber) }
    var secondPhotoBitmap by remember(item.secondPhoneNumber) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(item.secondPhoneNumber) {
        if (!item.secondPhoneNumber.isNullOrBlank()) {
            secondPhotoBitmap = vm.loadContactPhoto(context, item.secondPhoneNumber!!)
        }
    }

    val lowerQuery = searchQuery.trim().lowercase()
    val noteSnippet: String? = remember(item.noteText, lowerQuery) {
        if (lowerQuery.isNotBlank() && item.noteText.lowercase().contains(lowerQuery))
            buildNoteSnippet(item.noteText, lowerQuery) else null
    }

    // Animated selection background
    val rowBg by animateColorAsState(
        targetValue  = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f) else MaterialTheme.colorScheme.surfaceContainerLow,
        animationSpec = tween(220),
        label = "rowBg"
    )

    SwipeableItemContainer(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        enabled = !isSelectionMode,
        leftAction = leftSwipeAction,
        rightAction = rightSwipeAction,
        onSwipeLeft = { executeRecordingAction(leftSwipeKey) },
        onSwipeRight = { executeRecordingAction(rightSwipeKey) }
    ) {
    Box(modifier = Modifier.fillMaxWidth().background(rowBg)) {
        ListItem(
            modifier = Modifier.combinedClickable(
                onLongClick = { if (isSelectionMode) showMenu = true else onEnterSelectionMode() },
                onClick     = onClick
            ),
            leadingContent = {
                Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                    // Avatar alpha — fades out when selection mode enters
                    val avatarAlpha by animateFloatAsState(
                        targetValue   = if (isSelectionMode) 0f else 1f,
                        animationSpec = tween(280, easing = FastOutSlowInEasing),
                        label = "avatarAlpha"
                    )
                    // Checkbox layer scale + alpha — animates in with a bouncy spring
                    val checkLayerScale by animateFloatAsState(
                        targetValue   = if (isSelectionMode) 1f else 0.65f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                        label = "checkLayerScale"
                    )
                    val checkLayerAlpha by animateFloatAsState(
                        targetValue   = if (isSelectionMode) 1f else 0f,
                        animationSpec = tween(260, easing = FastOutSlowInEasing),
                        label = "checkLayerAlpha"
                    )
                    // Inner scale pulses when selected/deselected
                    val innerBounce by animateFloatAsState(
                        targetValue   = if (isSelected) 1f else 0.88f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "innerBounce"
                    )
                    val tickAlpha by animateFloatAsState(
                        targetValue   = if (isSelected) 1f else 0f,
                        animationSpec = tween(200, easing = FastOutSlowInEasing),
                        label = "tickAlpha"
                    )
                    val tickScale by animateFloatAsState(
                        targetValue   = if (isSelected) 1f else 0.4f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "tickScale"
                    )

                    // Avatar layer (always in tree, fades behind checkbox)
                    val pfpShapeKey = com.coolappstore.evercallrecorder.by.svhp.ui.common.LocalRecorderPfpShapeKey.current
                    val pfpRotationAngle = com.coolappstore.evercallrecorder.by.svhp.ui.common.LocalRecorderPfpRotationAngle.current
                    val shouldAnimatePfp = com.coolappstore.evercallrecorder.by.svhp.ui.common.LocalRecorderPfpAnimate.current
                    val effectiveShape = remember(pfpShapeKey) {
                        when (pfpShapeKey) {
                            "circle" -> CircleShape
                            "square" -> RoundedCornerShape(12.dp)
                            else -> com.coolappstore.evercallrecorder.by.svhp.ui.common.RecorderPfpShapeRegistry.getShape(pfpShapeKey)
                        }
                    }
                    val shouldRotate = shouldAnimatePfp && pfpRotationAngle != 0f

                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .graphicsLayer {
                                alpha = avatarAlpha
                                if (shouldRotate) rotationZ = pfpRotationAngle
                            }
                            .clip(effectiveShape)
                            .background(accentColor.copy(alpha = 0.12f))
                            .then(if (onOpenContactInfo != null && !isSelectionMode) Modifier.clickable { onOpenContactInfo(item) } else Modifier),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    if (shouldRotate) Modifier.graphicsLayer {
                                        rotationZ = -pfpRotationAngle
                                        scaleX = 1.18f
                                        scaleY = 1.18f
                                    } else Modifier
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (item.isMultiCall && !item.secondPhoneNumber.isNullOrBlank()) {
                                val p1 = item.contactName?.ifBlank { null } ?: item.phoneNumber
                                val p2 = item.secondContactName?.ifBlank { null } ?: item.secondPhoneNumber ?: ""
                                DualRecordingAvatar(
                                    name1 = p1,
                                    number1 = item.phoneNumber,
                                    photo1 = photoBitmap,
                                    name2 = p2,
                                    number2 = item.secondPhoneNumber ?: "",
                                    photo2 = secondPhotoBitmap,
                                    size = 44.dp,
                                    shape = null
                                )
                            } else {
                                val isContact = !item.contactName.isNullOrBlank() &&
                                    item.contactName != item.phoneNumber &&
                                    !item.contactName.equals("Unknown", ignoreCase = true)
                                if (photoBitmap != null) {
                                    Image(bitmap = photoBitmap!!, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                } else if (isContact) {
                                    val initial = item.contactName?.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
                                    Text(initial, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = accentColor)
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Checkbox layer (overlaid, fades/scales in on selection mode)
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .graphicsLayer { alpha = checkLayerAlpha; scaleX = checkLayerScale; scaleY = checkLayerScale }
                            .scale(innerBounce)
                            .clip(CircleShape)
                            .background(if (isSelected) accentColor.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerHigh)
                            .then(if (isSelected) Modifier.border(2.dp, accentColor, CircleShape) else Modifier.border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = accentColor,
                            modifier = Modifier.size(22.dp).graphicsLayer { alpha = tickAlpha; scaleX = tickScale; scaleY = tickScale }
                        )
                    }
                }
            },
            headlineContent = {
                Text(text = displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            supportingContent = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (item.isMergedCall || item.isMultiCall) {
                        val num1 = item.phoneNumber
                        val num2 = item.secondPhoneNumber ?: ""
                        val subText = if (item.isMergedCall) {
                            if (num2.isNotBlank()) "$num1 • $num2" else num1
                        } else {
                            if (num2.isNotBlank()) "1 active, 1 on hold • $num1 & $num2" else "2 calls connected"
                        }
                        Text(
                            text = subText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = directionIcon, contentDescription = null, tint = accentColor, modifier = Modifier.size(11.dp))
                        Text(text = directionLabel, style = MaterialTheme.typography.labelSmall, color = accentColor)
                        if (item.durationMs > 0L) {
                            Text("\u00b7", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatDurationMs(item.durationMs), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                        }
                        if (timeStr.isNotBlank()) {
                            Text("\u00b7", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(timeStr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (item.sizeBytes > 0) {
                            Text("\u00b7", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatSize(item.sizeBytes), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (noteSnippet != null) {
                        val highlightColor = MaterialTheme.colorScheme.primary
                        val annotated = buildAnnotatedString {
                            val lower = noteSnippet.lowercase()
                            var start = 0
                            while (true) {
                                val idx = lower.indexOf(lowerQuery, start)
                                if (idx == -1) { withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) { append(noteSnippet.substring(start)) }; break }
                                withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) { append(noteSnippet.substring(start, idx)) }
                                withStyle(SpanStyle(color = highlightColor, fontWeight = FontWeight.Bold, background = highlightColor.copy(alpha = 0.15f))) { append(noteSnippet.substring(idx, idx + lowerQuery.length)) }
                                start = idx + lowerQuery.length
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.Notes, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(12.dp))
                            Text(annotated, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            },
            trailingContent = {
                AnimatedContent(
                    targetState = isSelectionMode,
                    transitionSpec = { fadeIn(tween(180)).togetherWith(fadeOut(tween(140))) },
                    label = "trailing"
                ) { inSelMode ->
                    if (!inSelMode) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (onInlinePlayToggle != null) {
                                Surface(
                                    onClick = onInlinePlayToggle,
                                    shape = CircleShape,
                                    color = if (isPlayingInline) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = if (isPlayingInline) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isPlayingInline) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = if (isPlayingInline) "Pause recording" else "Play recording",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            IconButton(onClick = onFavouriteToggle, modifier = Modifier.size(36.dp)) {
                                Icon(
                                    imageVector = if (item.isFavourite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = null,
                                    tint = if (item.isFavourite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    } else {
                        Spacer(Modifier.size(36.dp))
                    }
                }
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )

        // Context menu — only when NOT already in selection mode from long-press on this item
        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
            shape = RoundedCornerShape(16.dp)
        ) {
            DropdownMenuItem(
                text = { Text("Select") },
                leadingIcon = { Icon(Icons.Outlined.CheckCircle, contentDescription = null) },
                onClick = { showMenu = false; onEnterSelectionMode() }
            )
            if (onOpenContactInfo != null) {
                DropdownMenuItem(
                    text = { Text(if (item.isMultiCall) "View Contacts" else "View Contact") },
                    leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                    onClick = {
                        showMenu = false
                        onOpenContactInfo(item)
                    }
                )
            }
            DropdownMenuItem(
                text = { Text("Share") },
                leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                onClick = {
                    showMenu = false
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = if (item.extension.equals("mp4", ignoreCase = true)) "video/mp4" else "audio/*"
                        putExtra(Intent.EXTRA_STREAM, item.uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share Recording"))
                }
            )
            DropdownMenuItem(
                text = { Text("View Info") },
                leadingIcon = { Icon(Icons.Outlined.Info, contentDescription = null) },
                onClick = { showMenu = false; showInfoDialog = true }
            )
            DropdownMenuItem(
                text = { Text(if (item.isFavourite) "Remove Favourite" else "Add to Favourites") },
                leadingIcon = { Icon(if (item.isFavourite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder, contentDescription = null) },
                onClick = { showMenu = false; onFavouriteToggle() }
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            DropdownMenuItem(
                text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                onClick = { showMenu = false; showDeleteConfirm = true }
            )
        }
    }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            icon  = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Delete Recording?") },
            text  = { Text("This will permanently delete the recording of ${item.contactName ?: item.phoneNumber}. This action cannot be undone.") },
            confirmButton = {
                Button(onClick = { showDeleteConfirm = false; vm.deleteRecording(context, item) }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
        )
    }

    if (showInfoDialog) {
        RecordingInfoDialog(item = item, onDismiss = { showInfoDialog = false })
    }
}

@Composable
private fun RecordingInfoDialog(item: com.coolappstore.evercallrecorder.by.svhp.ui.viewmodels.RecordingItem, onDismiss: () -> Unit) {
    val isIncoming  = item.direction == "in"
    val accentColor = if (isIncoming) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        icon  = {
            Box(modifier = Modifier.size(48.dp).clip(CircleShape).background(accentColor.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                Icon(imageVector = if (isIncoming) Icons.Rounded.CallReceived else Icons.Rounded.CallMade, contentDescription = null, tint = accentColor, modifier = Modifier.size(24.dp))
            }
        },
        title = { Text("Recording Info", fontWeight = FontWeight.SemiBold) },
        text  = {
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                if (item.isMultiCall) {
                    InfoRow("Type", if (item.isMergedCall) "Merged Call (2 people)" else "Multi-party Call")
                    InfoRow("Contact 1", item.contactName ?: "\u2014")
                    InfoRow("Number 1", item.phoneNumber)
                    InfoRow("Contact 2", item.secondContactName ?: "\u2014")
                    InfoRow("Number 2", item.secondPhoneNumber ?: "\u2014")
                } else {
                    InfoRow("Contact",   item.contactName ?: "\u2014")
                    InfoRow("Number",    item.phoneNumber)
                }
                InfoRow("Direction", if (isIncoming) "Incoming" else "Outgoing")
                InfoRow("Date",      item.date?.let { java.text.SimpleDateFormat("MMM d, yyyy", java.util.Locale.getDefault()).format(it) } ?: "\u2014")
                InfoRow("Time",      item.date?.let { java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault()).format(it) } ?: "\u2014")
                InfoRow("Duration",  if (item.durationMs > 0L) formatDurationMs(item.durationMs) else "\u2014")
                InfoRow("Size",      formatSize(item.sizeBytes))
                InfoRow("Format",    item.extension.uppercase().ifBlank { "\u2014" })
                InfoRow("Favourite", if (item.isFavourite) "Yes" else "No")
                if (item.noteText.isNotBlank()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Text("Note", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text(item.noteText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.4f))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(0.6f), textAlign = TextAlign.End, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

// ── Call recording disabled banner ─────────────────────────────────────────────

@Composable
private fun CallRecordingDisabledBanner(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFB71C1C),
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Call recording is turned off",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                Text(
                    text = "Calls aren't being monitored or recorded. Tap to turn it on in Settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.8f)
            )
        }
    }
}

// ── Empty state ───────────────────────────────────────────────────────────────

@Composable
private fun EmptyState(isFavourites: Boolean, hasQuery: Boolean) {
    val icon  = when { hasQuery -> Icons.Outlined.SearchOff; isFavourites -> Icons.Outlined.FavoriteBorder; else -> Icons.Outlined.MicNone }
    val title = when { hasQuery -> "No results found"; isFavourites -> "No favourites yet"; else -> "No recordings yet" }
    val body  = when {
        hasQuery     -> "Try a different search term."
        isFavourites -> "Tap the heart icon on any recording to save it here."
        else         -> "Recordings will appear here once calls are captured."
    }
    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 48.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.size(64.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh), contentAlignment = Alignment.Center) {
                Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(32.dp))
            }
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Text(text = body,  style = MaterialTheme.typography.bodySmall,  color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

// ── Helpers ───────────────────────────────────────────────────────────────────

private fun buildNoteSnippet(noteText: String, query: String): String {
    val idx   = noteText.lowercase().indexOf(query.lowercase())
    if (idx == -1) return noteText.take(80)
    val start  = (idx - 20).coerceAtLeast(0)
    val end    = (idx + query.length + 40).coerceAtMost(noteText.length)
    val prefix = if (start > 0) "\u2026" else ""
    val suffix = if (end < noteText.length) "\u2026" else ""
    return "$prefix${noteText.substring(start, end)}$suffix"
}

private fun groupLabel(date: Date?): String {
    if (date == null) return "Unknown date"
    val now = Calendar.getInstance()
    val cal = Calendar.getInstance().apply { time = date }
    return when {
        isSameDay(now, cal)  -> "Today"
        isYesterday(now, cal)-> "Yesterday"
        isSameWeek(now, cal) -> SimpleDateFormat("EEEE", Locale.getDefault()).format(date)
        isSameYear(now, cal) -> SimpleDateFormat("MMMM d", Locale.getDefault()).format(date)
        else                 -> SimpleDateFormat("MMMM d, yyyy", Locale.getDefault()).format(date)
    }
}

private fun isSameDay(a: Calendar, b: Calendar) = a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
private fun isYesterday(now: Calendar, b: Calendar): Boolean { val y = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }; return isSameDay(y, b) }
private fun isSameWeek(now: Calendar, b: Calendar) = now.get(Calendar.YEAR) == b.get(Calendar.YEAR) && now.get(Calendar.WEEK_OF_YEAR) == b.get(Calendar.WEEK_OF_YEAR)
private fun isSameYear(now: Calendar, b: Calendar) = now.get(Calendar.YEAR) == b.get(Calendar.YEAR)
private fun formatSize(bytes: Long): String = when { bytes < 1024 -> "${bytes}B"; bytes < 1024 * 1024 -> "${bytes / 1024}KB"; else -> "${"%.1f".format(bytes / (1024.0 * 1024.0))}MB" }
private fun formatDurationMs(ms: Long): String { val mins = ms / 60_000; val secs = (ms % 60_000) / 1_000; return "%d:%02d".format(mins, secs) }
