package com.modiprincekr.thedialer.view.components

import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.provider.ContactsContract
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import com.modiprincekr.thedialer.R
import com.modiprincekr.thedialer.ghost.GhostEngine
import com.modiprincekr.thedialer.ghost.domain.FailureReason
import com.modiprincekr.thedialer.ghost.domain.TurnOutcome
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.ramcosta.composedestinations.generated.destinations.CallLogsSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.CallRecordingSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.ContactsSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.FavouritesSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.GhostModeScreenDestination
import com.ramcosta.composedestinations.generated.destinations.NotesSettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SmsSettingsScreenDestination
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.modiprincekr.thedialer.liquidglass.backdrops.LayerBackdrop
import com.modiprincekr.thedialer.liquidglass.backdrops.layerBackdrop
import com.modiprincekr.thedialer.liquidglass.backdrops.rememberLayerBackdrop
import com.modiprincekr.thedialer.liquidglass.drawBackdrop
import com.modiprincekr.thedialer.liquidglass.effects.blur
import com.modiprincekr.thedialer.liquidglass.effects.colorControls
import com.modiprincekr.thedialer.liquidglass.effects.lens
import com.modiprincekr.thedialer.liquidglass.highlight.Highlight
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.lerp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Nfc
import com.modiprincekr.thedialer.controller.util.rememberAdaptiveVoiceSearchAction
import androidx.compose.material3.*
import androidx.compose.material3.ripple
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.modiprincekr.thedialer.view.theme.expressive.IconShapeRegistry
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.controller.util.tr
import com.modiprincekr.thedialer.view.theme.AppLook
import com.modiprincekr.thedialer.view.theme.OxygenOsColors
import com.modiprincekr.thedialer.view.theme.oxygenGlass
import com.modiprincekr.thedialer.view.theme.oxygenOsIsDark
import com.modiprincekr.thedialer.view.theme.AppBarMode
import com.modiprincekr.thedialer.view.theme.EyeOsColors
import com.modiprincekr.thedialer.view.theme.LocalAppBarMode
import com.modiprincekr.thedialer.view.theme.LocalAppLook
import com.modiprincekr.thedialer.view.theme.LocalEyeOsLiquidGlass
import com.modiprincekr.thedialer.view.theme.eyeOsGlassSurface
import com.modiprincekr.thedialer.view.theme.eyeOsIsDark
import com.ramcosta.composedestinations.generated.destinations.SearchScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SettingsScreenDestination
import com.ramcosta.composedestinations.generated.destinations.TheDropeScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import org.koin.compose.koinInject
import com.modiprincekr.thedialer.view.theme.wpTurnstileHeader
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import com.modiprincekr.thedialer.view.theme.SettingsClickTracker
import kotlin.math.roundToInt

/** The pill-shaped, non-editable "Search in The Dialer" bar — tapping it opens the single
 *  unified [SearchScreenDestination] (contacts, non-contacts, contact notes, recording notes).
 *  Shown at the top of the main tabs (via [TopBar]) as well as Settings, Notes, and Recordings,
 *  so every entry point into search looks and behaves identically. */
@Composable
fun SearchBarPill(
    navigator: DestinationsNavigator,
    modifier: Modifier = Modifier,
    isExpanded: Boolean = SettingsClickTracker.isSearchOpening,
    placeholderText: String = tr("Search in The Dialer"),
    prioritizeRecents: Boolean = false
) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    var pillCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val recordSearchClick: () -> Unit = {
        pillCoordinates?.let { coords ->
            val center = coords.boundsInRoot().center
            val rootSize = coords.findRootCoordinates().size
            SettingsClickTracker.recordTap(center.x, center.y, rootSize.width.toFloat(), rootSize.height.toFloat())
        } ?: SettingsClickTracker.recordNormalized(0.50f, 0.05f)
    }

    val startVoiceSearch = rememberAdaptiveVoiceSearchAction { spokenText ->
        SettingsClickTracker.isSearchOpening = true
        SettingsClickTracker.triggerSearchBounce()
        recordSearchClick()
        navigator.navigate(SearchScreenDestination(initialQuery = spokenText, prioritizeRecents = prioritizeRecents))
    }

    val searchBounceX = remember { Animatable(0f) }
    val searchBounceY = remember { Animatable(0f) }
    val searchBounceScale = remember { Animatable(1f) }
    val searchBounceTrigger = SettingsClickTracker.searchBounceTrigger

    LaunchedEffect(searchBounceTrigger) {
        if (searchBounceTrigger == 0) return@LaunchedEffect
        launch {
            searchBounceX.snapTo(0f)
            searchBounceX.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 820
                    12f at 260 using FastOutSlowInEasing   // glide right once
                    2f at 560 using FastOutSlowInEasing    // float gently back
                    0f at 820 using FastOutSlowInEasing    // settle center
                }
            )
        }
        launch {
            searchBounceY.snapTo(0f)
            searchBounceY.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 820
                    (-8f) at 260 using FastOutSlowInEasing // float up once
                    (-1f) at 560 using FastOutSlowInEasing // float gently down
                    0f at 820 using FastOutSlowInEasing    // settle center
                }
            )
        }
        launch {
            searchBounceScale.snapTo(1f)
            searchBounceScale.animateTo(
                targetValue = 1f,
                animationSpec = keyframes {
                    durationMillis = 820
                    1.03f at 260 using FastOutSlowInEasing
                    1.005f at 560 using FastOutSlowInEasing
                    1f at 820 using FastOutSlowInEasing
                }
            )
        }
    }

    AppSearchBar(
        modifier = modifier.graphicsLayer {
            translationX = searchBounceX.value
            translationY = searchBounceY.value
            scaleX = searchBounceScale.value
            scaleY = searchBounceScale.value
        },
        isEditable = false,
        placeholderText = placeholderText,
        onSearchBarClick = {
            if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                performAppHaptic(context, prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light", prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f))
            }
            SettingsClickTracker.isSearchOpening = true
            SettingsClickTracker.triggerSearchBounce()
            recordSearchClick()
            navigator.navigate(SearchScreenDestination(prioritizeRecents = prioritizeRecents))
        },
        onVoiceClick = {
            if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                performAppHaptic(context, prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light", prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f))
            }
            startVoiceSearch()
        },
        onGloballyPositioned = { coords -> pillCoordinates = coords }
    )
}

val LocalExpressiveCollapseFraction = compositionLocalOf { 0f }

@Composable
fun rememberExpressiveCollapseFraction(
    listState: LazyListState,
    collapseRangeDp: Dp = 80.dp
): Float {
    val density = LocalDensity.current
    val rangePx = remember(density, collapseRangeDp) {
        with(density) { collapseRangeDp.toPx() }.coerceAtLeast(1f)
    }
    val rawFraction by remember(listState, rangePx) {
        derivedStateOf {
            when {
                listState.firstVisibleItemIndex > 0 -> 1f
                else -> (listState.firstVisibleItemScrollOffset / rangePx).coerceIn(0f, 1f)
            }
        }
    }
    return rawFraction
}

/**
 * Tracks smooth 1:1 collapse/expand progress via [NestedScrollConnection] for tall
 * One-Handed hero headers across every skin. In [AppBarMode.COMPACT] it consumes zero
 * scroll and keeps the header fixed in compact state.
 */
@Composable
fun rememberOneHandedCollapseState(
    collapseRangeDp: Dp = 180.dp,
    enabled: Boolean = LocalAppBarMode.current == AppBarMode.ONE_HANDED
): Pair<Float, NestedScrollConnection> {
    val density = LocalDensity.current
    val collapseRangePx = remember(density, collapseRangeDp) {
        with(density) { collapseRangeDp.toPx() }.coerceAtLeast(1f)
    }
    var collapseOffsetPx by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(enabled) {
        if (!enabled) {
            collapseOffsetPx = 0f
        }
    }
    val connection = remember(enabled, collapseRangePx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!enabled) return Offset.Zero
                val delta = available.y
                if (delta < 0f && collapseOffsetPx < collapseRangePx) {
                    val prev = collapseOffsetPx
                    collapseOffsetPx = (collapseOffsetPx - delta).coerceIn(0f, collapseRangePx)
                    return Offset(0f, -(collapseOffsetPx - prev))
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (!enabled) return Offset.Zero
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
    val fraction = if (!enabled) 1f else (collapseOffsetPx / collapseRangePx).coerceIn(0f, 1f)
    return fraction to connection
}

@Composable
fun rememberExpressiveCollapseFraction(
    gridState: LazyGridState,
    collapseRangeDp: Dp = 80.dp
): Float {
    val density = LocalDensity.current
    val rangePx = remember(density, collapseRangeDp) {
        with(density) { collapseRangeDp.toPx() }.coerceAtLeast(1f)
    }
    val rawFraction by remember(gridState, rangePx) {
        derivedStateOf {
            when {
                gridState.firstVisibleItemIndex > 0 -> 1f
                else -> (gridState.firstVisibleItemScrollOffset / rangePx).coerceIn(0f, 1f)
            }
        }
    }
    return rawFraction
}

@Composable
fun rememberExpressiveCollapseFraction(
    scrollState: ScrollState,
    collapseRangeDp: Dp = 80.dp
): Float {
    val density = LocalDensity.current
    val rangePx = remember(density, collapseRangeDp) {
        with(density) { collapseRangeDp.toPx() }.coerceAtLeast(1f)
    }
    val rawFraction by remember(scrollState, rangePx) {
        derivedStateOf {
            (scrollState.value / rangePx).coerceIn(0f, 1f)
        }
    }
    return rawFraction
}

@Composable
fun ExpressiveTonalIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    size: Dp = 40.dp,
    content: @Composable () -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "expressiveBtnScale"
    )
    Surface(
        onClick = onClick,
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            },
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        interactionSource = source
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExpressiveCollapsibleHeader(
    title: String,
    modifier: Modifier = Modifier,
    collapseFraction: Float = LocalExpressiveCollapseFraction.current,
    appBarMode: AppBarMode = LocalAppBarMode.current,
    onBackClick: (() -> Unit)? = null,
    onTitleLongClick: (() -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    titleContent: (@Composable () -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val isCompact = appBarMode == AppBarMode.COMPACT
    val isEyeOsGlass = LocalAppLook.current == AppLook.FROSTED_EYEOS_GLASS
    val isLiquidGlassActive = LocalEyeOsLiquidGlass.current
    val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5
    val isEyeOsDark = eyeOsIsDark()
    val density = LocalDensity.current

    val effectiveCollapse = if (isCompact) 1f else collapseFraction.coerceIn(0f, 1f)
    val expandedHeight = if (isCompact) 56.dp else 168.dp
    val collapsedHeight = 56.dp
    val headerHeight = lerp(expandedHeight, collapsedHeight, effectiveCollapse)

    val titleSizeSp = (50f + (21f - 50f) * effectiveCollapse).sp
    val titleLineHeightSp = (56f + (26f - 56f) * effectiveCollapse).sp
    val titleLetterSpacingSp = (-1.0f + (-0.3f - (-1.0f)) * effectiveCollapse).sp

    var containerWidthPx by remember { mutableFloatStateOf(0f) }
    var actionsWidthPx by remember { mutableFloatStateOf(0f) }
    var actionsHeightPx by remember { mutableFloatStateOf(with(density) { 40.dp.toPx() }) }
    var titleHeightPx by remember { mutableFloatStateOf(with(density) { 56.dp.toPx() }) }

    val backSizePx = with(density) { 40.dp.toPx() }
    val backGapPx = with(density) { 12.dp.toPx() }
    val collapsedBarHeightPx = with(density) { collapsedHeight.toPx() }
    val expandedTitleTopPx = with(density) { 46.dp.toPx() }
    val expandedActionRowTopPx = with(density) { 114.dp.toPx() }
    val actionsReserveGapPx = with(density) { 8.dp.toPx() }

    val collapsedTitleX = if (onBackClick != null) backSizePx + backGapPx else 0f
    val titleX = collapsedTitleX * effectiveCollapse
    val collapsedTitleY = ((collapsedBarHeightPx - titleHeightPx) * 0.5f).coerceAtLeast(0f)
    val titleY = expandedTitleTopPx + (collapsedTitleY - expandedTitleTopPx) * effectiveCollapse

    val collapsedBackY = ((collapsedBarHeightPx - backSizePx) * 0.5f).coerceAtLeast(0f)
    val backY = expandedActionRowTopPx + (collapsedBackY - expandedActionRowTopPx) * effectiveCollapse

    val collapsedActionsY = ((collapsedBarHeightPx - actionsHeightPx) * 0.5f).coerceAtLeast(0f)
    val actionsY = expandedActionRowTopPx + (collapsedActionsY - expandedActionRowTopPx) * effectiveCollapse

    val maxCollapsedTitleWidthPx = (containerWidthPx - collapsedTitleX -
        (if (actions != null) actionsWidthPx + actionsReserveGapPx else 0f)).coerceAtLeast(1f)
    val currentTitleMaxWidthPx = if (containerWidthPx > 0f) {
        containerWidthPx + (maxCollapsedTitleWidthPx - containerWidthPx) * effectiveCollapse
    } else {
        Float.MAX_VALUE
    }
    val currentTitleMaxWidthDp = with(density) {
        if (currentTitleMaxWidthPx == Float.MAX_VALUE) Dp.Unspecified else currentTitleMaxWidthPx.toDp()
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
        color = MaterialTheme.colorScheme.background,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(headerHeight)
                .clipToBounds()
                .padding(horizontal = 16.dp)
                .onSizeChanged { containerWidthPx = it.width.toFloat() }
        ) {
            if (onBackClick != null) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset(0, backY.roundToInt()) }
                ) {
                    ExpressiveTonalIconButton(
                        onClick = onBackClick,
                        containerColor = if (isEyeOsGlass) {
                            if (isEyeOsDark) EyeOsColors.DarkCard else EyeOsColors.LightSecondaryFill
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = if (isLiquidGlassActive) {
                            Modifier.oxygenGlass(shape = CircleShape, isDark = isDark, elevated = true, useGlass = true)
                        } else {
                            Modifier
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            val titleGestureModifier = if (onTitleLongClick != null) {
                Modifier.combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onTitleLongClick()
                    }
                )
            } else {
                Modifier
            }
            Box(
                modifier = Modifier
                    .offset { IntOffset(titleX.roundToInt(), titleY.roundToInt()) }
                    .then(
                        if (currentTitleMaxWidthDp != Dp.Unspecified) {
                            Modifier.widthIn(max = currentTitleMaxWidthDp)
                        } else {
                            Modifier
                        }
                    )
                    .then(titleGestureModifier)
                    .onSizeChanged { titleHeightPx = it.height.toFloat() },
                contentAlignment = Alignment.CenterStart
            ) {
                if (titleContent != null && title.isBlank()) {
                    ProvideTextStyle(
                        MaterialTheme.typography.displaySmall.copy(
                            fontSize = titleSizeSp,
                            lineHeight = titleLineHeightSp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = titleLetterSpacingSp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        titleContent()
                    }
                } else {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = titleSizeSp,
                            lineHeight = titleLineHeightSp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = titleLetterSpacingSp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (actions != null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset { IntOffset(0, actionsY.roundToInt()) }
                        .onSizeChanged {
                            actionsWidthPx = it.width.toFloat()
                            actionsHeightPx = it.height.toFloat()
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    content = actions
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TopBar(navController: NavController, navigator: DestinationsNavigator) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val prefs = koinInject<PreferenceManager>()
    // In landscape, Settings is reachable from the NavigationRail, and each tab screen hosts
    // its own search bar inline within its scrollable content (so it scrolls away with the
    // rest of the list instead of staying pinned) — so the shared top bar renders nothing here.
    if (isLandscape) {
        // Reserve the same top inset the fixed bar used to occupy so page content lines up
        // the same as before, without pinning a non-scrolling search bar on screen.
        Spacer(modifier = Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars))
        return
    }
    var visible by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "topBarAlpha"
    )
    val offsetY by animateDpAsState(
        targetValue = if (visible) 0.dp else (-16).dp,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "topBarOffset"
    )
    LaunchedEffect(Unit) { visible = true }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ""
    val isSettingsRunning = currentRoute.contains("settings", ignoreCase = true) || SettingsClickTracker.isSettingsOpening
    val isSearchRunning = currentRoute.contains("search", ignoreCase = true) || SettingsClickTracker.isSearchOpening
    val isEyeOsGlass = LocalAppLook.current == AppLook.FROSTED_EYEOS_GLASS
    val isMaterialExpressiveLook = LocalAppLook.current == AppLook.MATERIAL_EXPRESSIVE
    val isOxygenOsLook = LocalAppLook.current == AppLook.OXYGEN_OS
    val isOneHandedMode = LocalAppBarMode.current == AppBarMode.ONE_HANDED
    val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5
    val sectionTitleKey = remember(currentRoute, isOxygenOsLook) {
        when {
            currentRoute.startsWith("recent_screen", ignoreCase = true) -> if (isOxygenOsLook) "Calls" else "Recents"
            currentRoute.startsWith("contact_screen", ignoreCase = true) -> "Contacts"
            currentRoute.startsWith("favorites_screen", ignoreCase = true) -> "Favourites"
            currentRoute.startsWith("groups_screen", ignoreCase = true) -> "Groups"
            currentRoute.startsWith("recordings_screen", ignoreCase = true) -> "Recordings"
            currentRoute.startsWith("notes_screen", ignoreCase = true) -> "Notes"
            currentRoute.startsWith("sms_screen", ignoreCase = true) -> if (isOxygenOsLook) "SMS" else "Messages"
            currentRoute.startsWith("alternate_numbers", ignoreCase = true) -> "Alternate"
            else -> null
        }
    }
    val eyeOsTitleKey = if (isEyeOsGlass || isMaterialExpressiveLook || isOxygenOsLook) sectionTitleKey else null
    val eyeOsTitle = if (eyeOsTitleKey != null) tr(eyeOsTitleKey) else null
    val sectionTitle = if (sectionTitleKey != null) tr(sectionTitleKey) else null

    var prevRoute by remember { mutableStateOf(currentRoute) }
    LaunchedEffect(currentRoute) {
        if (prevRoute.contains("settings", ignoreCase = true) && !currentRoute.contains("settings", ignoreCase = true)) {
            SettingsClickTracker.triggerSettingsCloseBounce()
        }
        prevRoute = currentRoute
    }

    val isRecentsTab = currentRoute.startsWith("recent_screen", ignoreCase = true)
    val ghostGraph = remember(context) { GhostEngine.get(context) }
    val isGhostOn by ghostGraph.state.isOn.collectAsState()
    val isGhostBusy by ghostGraph.controller.isBusy.collectAsState()
    val ghostBackend by ghostGraph.shell.backend.collectAsState()
    val onGhostQuickToggle: () -> Unit = {
        if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
            performAppHaptic(
                context,
                prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
            )
        }
        if (isGhostBusy) {
            android.widget.Toast.makeText(
                context,
                context.getString(R.string.ghost_message_busy),
                android.widget.Toast.LENGTH_SHORT
            ).show()
        } else if (ghostBackend == null && !isGhostOn) {
            navigator.navigate(GhostModeScreenDestination)
        } else {
            val wasOn = isGhostOn
            ghostGraph.actions.launch {
                val outcome = ghostGraph.actions.toggle()
                withContext(Dispatchers.Main) {
                    val toastText = when (outcome) {
                        is TurnOutcome.Success -> if (wasOn) "Ghost Mode turned OFF" else "Ghost Mode ON — calls appear unavailable"
                        is TurnOutcome.Partial -> context.getString(
                            if (wasOn) R.string.ghost_message_partial_off else R.string.ghost_message_partial_on
                        )
                        is TurnOutcome.Failure -> when (outcome.reason) {
                            FailureReason.NOT_READY -> {
                                navigator.navigate(GhostModeScreenDestination)
                                context.getString(R.string.ghost_message_not_ready)
                            }
                            FailureReason.BUSY -> context.getString(R.string.ghost_message_busy)
                            FailureReason.NO_PRESET -> context.getString(R.string.ghost_message_no_preset)
                            FailureReason.ALL_COMMANDS_FAILED -> context.getString(R.string.ghost_message_all_failed)
                            FailureReason.PENDING_RESTORE -> context.getString(R.string.ghost_message_restore_pending)
                        }
                    }
                    android.widget.Toast.makeText(context, toastText, android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    val onGhostOpenScreen: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
            performAppHaptic(
                context,
                prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
            )
        }
        navigator.navigate(GhostModeScreenDestination)
    }

    val onSectionTitleLongClick: (() -> Unit)? = remember(currentRoute, navigator) {
        when {
            currentRoute.startsWith("recent_screen", ignoreCase = true) -> {
                { navigator.navigate(CallLogsSettingsScreenDestination()) }
            }
            currentRoute.startsWith("contact_screen", ignoreCase = true) -> {
                { navigator.navigate(ContactsSettingsScreenDestination()) }
            }
            currentRoute.startsWith("sms_screen", ignoreCase = true) -> {
                { navigator.navigate(SmsSettingsScreenDestination()) }
            }
            currentRoute.startsWith("favorites_screen", ignoreCase = true) -> {
                { navigator.navigate(FavouritesSettingsScreenDestination()) }
            }
            currentRoute.startsWith("recordings_screen", ignoreCase = true) -> {
                { navigator.navigate(CallRecordingSettingsScreenDestination()) }
            }
            currentRoute.startsWith("notes_screen", ignoreCase = true) -> {
                { navigator.navigate(NotesSettingsScreenDestination()) }
            }
            else -> null
        }
    }

    if (isMaterialExpressiveLook && sectionTitle != null) {
        val isContactsTab = currentRoute.startsWith("contact_screen", ignoreCase = true)
        val isEyeOsDark = eyeOsIsDark()
        val isGlass = LocalEyeOsLiquidGlass.current
        com.modiprincekr.thedialer.view.theme.expressive.MaterialExpressiveTopBar(
            title = sectionTitle,
            modifier = Modifier
                .zIndex(if (isSettingsRunning) 1000f else 1f)
                .alpha(alpha),
            onTitleLongClick = onSectionTitleLongClick,
            collapseFraction = LocalExpressiveCollapseFraction.current,
            actions = {
                val onSearchClick: () -> Unit = {
                    if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                        performAppHaptic(
                            context,
                            prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                            prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
                        )
                    }
                    SettingsClickTracker.isSearchOpening = true
                    navigator.navigate(SearchScreenDestination(prioritizeRecents = isRecentsTab))
                }
                ExpressiveTonalIconButton(
                    onClick = onSearchClick,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = tr("Search"),
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (isRecentsTab) {
                    GhostModeTopActionButton(
                        isActive = isGhostOn,
                        isBusy = isGhostBusy,
                        isGlass = isGlass,
                        isEyeOsGlass = isEyeOsGlass,
                        isDark = isDark,
                        isEyeOsDark = isEyeOsDark,
                        size = 40.dp,
                        onClick = onGhostQuickToggle,
                        onLongClick = onGhostOpenScreen
                    )
                    TheDropeTopActionButton(
                        isGlass = isGlass,
                        isEyeOsGlass = isEyeOsGlass,
                        isDark = isDark,
                        isEyeOsDark = isEyeOsDark,
                        size = 40.dp,
                        onClick = {
                            if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                                performAppHaptic(
                                    context,
                                    prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                                    prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
                                )
                            }
                            navigator.navigate(TheDropeScreenDestination)
                        }
                    )
                }
                if (isContactsTab) {
                    val onAddContactClick: () -> Unit = {
                        if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                            performAppHaptic(
                                context,
                                prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                                prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
                            )
                        }
                        runCatching {
                            val intent = Intent(Intent.ACTION_INSERT, ContactsContract.Contacts.CONTENT_URI)
                            context.startActivity(intent)
                        }
                    }
                    ExpressiveTonalIconButton(
                        onClick = onAddContactClick,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add Contact",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                SettingsIconButton(
                    navigator = navigator,
                    isExpanded = isSettingsRunning,
                    containerSizeOverride = 40.dp
                )
            }
        )
        return
    }

    if (sectionTitle != null && isOneHandedMode) {
        val isContactsTab = currentRoute.startsWith("contact_screen", ignoreCase = true)
        val isEyeOsDark = eyeOsIsDark()
        val isGlass = LocalEyeOsLiquidGlass.current
        ExpressiveCollapsibleHeader(
            title = sectionTitle,
            modifier = Modifier
                .zIndex(if (isSettingsRunning) 1000f else 1f)
                .alpha(alpha),
            onTitleLongClick = onSectionTitleLongClick,
            actions = {
                val onSearchClick: () -> Unit = {
                    if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                        performAppHaptic(
                            context,
                            prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                            prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
                        )
                    }
                    SettingsClickTracker.isSearchOpening = true
                    navigator.navigate(SearchScreenDestination(prioritizeRecents = isRecentsTab))
                }
                ExpressiveTonalIconButton(
                    onClick = onSearchClick,
                    containerColor = if (isGlass) {
                        Color.Transparent
                    } else if (isEyeOsGlass) {
                        if (isEyeOsDark) EyeOsColors.DarkCard else EyeOsColors.LightSecondaryFill
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = if (isGlass) {
                        Modifier.oxygenGlass(shape = CircleShape, isDark = isDark, elevated = true, useGlass = true)
                    } else {
                        Modifier
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = tr("Search"),
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (isRecentsTab) {
                    GhostModeTopActionButton(
                        isActive = isGhostOn,
                        isBusy = isGhostBusy,
                        isGlass = isGlass,
                        isEyeOsGlass = isEyeOsGlass,
                        isDark = isDark,
                        isEyeOsDark = isEyeOsDark,
                        size = 40.dp,
                        onClick = onGhostQuickToggle,
                        onLongClick = onGhostOpenScreen
                    )
                    TheDropeTopActionButton(
                        isGlass = isGlass,
                        isEyeOsGlass = isEyeOsGlass,
                        isDark = isDark,
                        isEyeOsDark = isEyeOsDark,
                        size = 40.dp,
                        onClick = {
                            if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                                performAppHaptic(
                                    context,
                                    prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                                    prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
                                )
                            }
                            navigator.navigate(TheDropeScreenDestination)
                        }
                    )
                }
                if (isContactsTab) {
                    val onAddContactClick: () -> Unit = {
                        if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                            performAppHaptic(
                                context,
                                prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                                prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
                            )
                        }
                        runCatching {
                            val intent = Intent(Intent.ACTION_INSERT, ContactsContract.Contacts.CONTENT_URI)
                            context.startActivity(intent)
                        }
                    }
                    ExpressiveTonalIconButton(
                        onClick = onAddContactClick,
                        containerColor = if (isOxygenOsLook) MaterialTheme.colorScheme.primary
                        else if (isEyeOsGlass) EyeOsColors.accentBlue(isEyeOsDark).copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.primaryContainer,
                        contentColor = if (isOxygenOsLook) MaterialTheme.colorScheme.onPrimary
                        else if (isEyeOsGlass) EyeOsColors.accentBlue(isEyeOsDark)
                        else MaterialTheme.colorScheme.onPrimaryContainer
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add Contact",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                SettingsIconButton(
                    navigator = navigator,
                    isExpanded = isSettingsRunning,
                    containerSizeOverride = 40.dp
                )
            }
        )
        return
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(if (isSettingsRunning) 1000f else 1f)
            .windowInsetsPadding(WindowInsets.statusBars)
            .alpha(alpha)
            .offset(y = offsetY),
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(if (isSettingsRunning) 1000f else 1f)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if ((isEyeOsGlass || isOxygenOsLook) && eyeOsTitle != null) {
                    val isEyeOsDark = eyeOsIsDark()
                    val isContactsTab = currentRoute.startsWith("contact_screen", ignoreCase = true)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, end = 2.dp, bottom = 8.dp, top = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = eyeOsTitle,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 32.sp,
                                letterSpacing = (-0.6).sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (onSectionTitleLongClick != null) {
                                        Modifier.combinedClickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = {},
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onSectionTitleLongClick()
                                            }
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                        )
                        if (isContactsTab) {
                            if (isOxygenOsLook) {
                                val onAddContactOxygen: () -> Unit = {
                                    if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                                        performAppHaptic(
                                            context,
                                            prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                                            prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
                                        )
                                    }
                                    runCatching {
                                        val intent = Intent(Intent.ACTION_INSERT, ContactsContract.Contacts.CONTENT_URI)
                                        context.startActivity(intent)
                                    }
                                }
                                Surface(
                                    onClick = onAddContactOxygen,
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = "Add Contact",
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            } else {
                            val contactsAddBlurState = rememberElementLiquidBlurState(
                                lgKey = PreferenceManager.KEY_LG_CONTACTS_FAB,
                                blurKey = PreferenceManager.KEY_BLUR_CONTACTS_FAB,
                                backdrop = LocalContactsAddBackdrop.current
                            )
                            val onAddContactClick: () -> Unit = {
                                if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                                    performAppHaptic(
                                        context,
                                        prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                                        prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
                                    )
                                }
                                runCatching {
                                    val intent = Intent(Intent.ACTION_INSERT, ContactsContract.Contacts.CONTENT_URI)
                                    context.startActivity(intent)
                                }
                            }
                            if (contactsAddBlurState.useLiquidGlass) {
                                Surface(
                                    onClick = onAddContactClick,
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.35f),
                                    contentColor = MaterialTheme.colorScheme.primary,
                                    shadowElevation = 0.dp,
                                    tonalElevation = 0.dp,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .applyElementLiquidBlur(
                                            state = contactsAddBlurState,
                                            shape = CircleShape,
                                            shadow = { com.modiprincekr.thedialer.liquidglass.shadow.Shadow.Default }
                                        )
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = "Add Contact",
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            } else if (contactsAddBlurState.useBlur) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .applyElementLiquidBlur(
                                            state = contactsAddBlurState,
                                            shape = CircleShape,
                                            shadow = { com.modiprincekr.thedialer.liquidglass.shadow.Shadow.Default }
                                        )
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .background(EyeOsColors.accentBlue(isEyeOsDark).copy(alpha = 0.35f), CircleShape)
                                    )
                                    IconButton(
                                        onClick = onAddContactClick,
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = "Add Contact",
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            } else {
                                IconButton(
                                    onClick = onAddContactClick,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Add Contact",
                                        tint = EyeOsColors.accentBlue(isEyeOsDark),
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            }
                        }
                    }
                }
                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Search bar
                        SearchBarPill(
                            navigator = navigator,
                            isExpanded = isSearchRunning,
                            placeholderText = if (isEyeOsGlass || isOxygenOsLook) tr("Search") else tr("Search in The Dialer"),
                            prioritizeRecents = isRecentsTab,
                            modifier = Modifier.weight(1f)
                        )
                        if (isRecentsTab) {
                            GhostModeTopActionButton(
                                isActive = isGhostOn,
                                isBusy = isGhostBusy,
                                isGlass = LocalEyeOsLiquidGlass.current,
                                isEyeOsGlass = isEyeOsGlass,
                                isDark = isDark,
                                isEyeOsDark = eyeOsIsDark(),
                                size = 44.dp,
                                onClick = onGhostQuickToggle,
                                onLongClick = onGhostOpenScreen
                            )
                            TheDropeTopActionButton(
                                isGlass = LocalEyeOsLiquidGlass.current,
                                isEyeOsGlass = isEyeOsGlass,
                                isDark = isDark,
                                isEyeOsDark = eyeOsIsDark(),
                                size = 44.dp,
                                onClick = {
                                    if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                                        performAppHaptic(
                                            context,
                                            prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                                            prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
                                        )
                                    }
                                    navigator.navigate(TheDropeScreenDestination)
                                }
                            )
                        }

                        // Spacer placeholder preserving identical SearchBarPill width and alignment
                        Spacer(modifier = Modifier.size(52.dp))
                    }

                    // Settings button rendered in floating top layer above row and search bar
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .zIndex(if (isSettingsRunning) 1000f else 2f)
                    ) {
                        SettingsIconButton(navigator = navigator, isExpanded = isSettingsRunning)
                    }
                }
            }
        }
    }
}

@Composable
private fun TheDropeTopActionButton(
    isGlass: Boolean,
    isEyeOsGlass: Boolean,
    isDark: Boolean,
    isEyeOsDark: Boolean,
    size: Dp,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val nfcEnabled = remember(context) {
        com.modiprincekr.thedialer.thedrope.TheDropeNfcManager.checkNfcState(context) ==
            com.modiprincekr.thedialer.thedrope.NfcHardwareState.ENABLED
    }
    val transferActive by com.modiprincekr.thedialer.thedrope.TheDropeHceService.isTransferActive.collectAsState()
    val containerBg = when {
        transferActive -> MaterialTheme.colorScheme.primaryContainer
        isGlass -> Color.Transparent
        isEyeOsGlass -> if (isEyeOsDark) EyeOsColors.DarkCard else EyeOsColors.LightSecondaryFill
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val iconTint = if (transferActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerBg,
        modifier = Modifier
            .size(size)
            .then(
                if (isGlass && !transferActive) {
                    Modifier.oxygenGlass(shape = CircleShape, isDark = isDark, elevated = true, useGlass = true)
                } else Modifier
            )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Outlined.Nfc,
                contentDescription = "The-Drope NFC Card",
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
            if (nfcEnabled || transferActive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 7.dp, end = 7.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GhostModeTopActionButton(
    isActive: Boolean,
    isBusy: Boolean,
    isGlass: Boolean,
    isEyeOsGlass: Boolean,
    isDark: Boolean,
    isEyeOsDark: Boolean,
    size: Dp,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "ghostBtnScale"
    )
    val containerColor = when {
        isActive -> Color(0xFFE53935)
        isGlass -> Color.Transparent
        isEyeOsGlass -> if (isEyeOsDark) EyeOsColors.DarkCard else EyeOsColors.LightSecondaryFill
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = if (isActive) Color.White else MaterialTheme.colorScheme.onSurface

    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(CircleShape)
            .background(containerColor, CircleShape)
            .then(
                if (isGlass && !isActive) {
                    Modifier.oxygenGlass(shape = CircleShape, isDark = isDark, elevated = true, useGlass = true)
                } else {
                    Modifier
                }
            )
            .combinedClickable(
                interactionSource = source,
                indication = ripple(),
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isBusy) {
            CircularProgressIndicator(
                modifier = Modifier.size(size - 6.dp),
                strokeWidth = 2.dp,
                color = contentColor,
                trackColor = Color.Transparent
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_ghost),
            contentDescription = "Ghost Mode",
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
        if (isActive && !isBusy) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF4ADE80), CircleShape)
                    .border(1.dp, Color(0xFFE53935), CircleShape)
            )
        }
    }
}

@Composable
fun SettingsIconButton(
    navigator: DestinationsNavigator,
    modifier: Modifier = Modifier,
    isExpanded: Boolean = SettingsClickTracker.isSettingsOpening,
    containerSizeOverride: Dp? = null
) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    val settingsSource = remember { MutableInteractionSource() }
    val settingsPressed by settingsSource.collectIsPressedAsState()
    val settingsScale by animateFloatAsState(
        targetValue = if (settingsPressed) 0.88f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "settingsScale"
    )

    val bounceScale = remember { Animatable(1f) }
    val settingsBounceTrigger = SettingsClickTracker.settingsBounceTrigger
    val isClosingBounce = SettingsClickTracker.isClosingBounce

    LaunchedEffect(settingsBounceTrigger) {
        if (settingsBounceTrigger == 0) return@LaunchedEffect
        val isClosing = isClosingBounce
        val duration = if (isClosing) 750 else 400
        val peakTime = if (isClosing) 320 else 160
        val peakScale = if (isClosing) 1.18f else 1.16f

        launch {
            bounceScale.snapTo(1f)
            bounceScale.animateTo(
                targetValue = 1f,
                animationSpec = keyframes {
                    durationMillis = duration
                    peakScale at peakTime using FastOutSlowInEasing
                    1.00f at duration using FastOutSlowInEasing
                }
            )
        }
    }

    val settingsVer by prefs.settingsChanged.collectAsState()
    val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5
    val isSaturatedActive = remember(settingsVer, isDark) { prefs.isSaturatedForTheme(isDark) }
    val solidIcons = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_SOLID_ICONS, false) }
    val solidIconsDynamic = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_SOLID_ICONS_DYNAMIC, false) }
    val iconShape = remember(settingsVer) { prefs.getIconShape() }
    val solidStyle = remember(settingsVer, isDark) { prefs.getSolidIconsStyle(isDark) }
    val isBackgroundTarget = remember(settingsVer) { prefs.getSaturatedTarget() == PreferenceManager.SATURATED_TARGET_BACKGROUND }
    val isDynamic = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_DYNAMIC_COLORS, true) }

    val isMaterialExpressiveLook = LocalAppLook.current == AppLook.MATERIAL_EXPRESSIVE
    val (settingsBgColor, settingsFgColor) = if (isMaterialExpressiveLook) {
        MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurface
    } else {
        resolveSettingsActionButtonColors(
            solidIcons = solidIcons,
            solidIconsDynamic = solidIconsDynamic,
            solidStyle = solidStyle,
            isDark = isDark,
            isSaturatedActive = isSaturatedActive,
            isBackgroundTarget = isBackgroundTarget,
            fallbackUsePrimary = isSaturatedActive || !isDynamic
        )
    }

    val isExpressive = com.modiprincekr.thedialer.view.theme.isMaterialExpressive()
    val appRoundness = LocalCardCornerRadius.current.value.coerceAtLeast(0f)
    val defaultSettingsShape = if (isMaterialExpressiveLook) {
        CircleShape
    } else if (isExpressive) {
        com.modiprincekr.thedialer.view.theme.expressive.PetalMaterialShapes.Cookie9Sided.toShape()
    } else {
        RoundedCornerShape((appRoundness * (16f / 28f)).dp)
    }
    val iconAnimate = remember(settingsVer) { prefs.getIconShapeAnimate() }
    val iconSizeScale = remember(settingsVer) { prefs.getIconSizeScale() }
    val iconBgShapeScale = remember(settingsVer) { prefs.getIconBgShapeScale() }
    val safeContainerSize = containerSizeOverride ?: (50.dp * iconBgShapeScale).coerceIn(40.dp, 56.dp)
    val safeIconSize = if (containerSizeOverride != null) 20.dp else (22.dp * iconSizeScale).coerceIn(16.dp, 28.dp)
    val settingsShapeKey = remember(iconShape, isMaterialExpressiveLook) {
        if (isMaterialExpressiveLook) IconShapeRegistry.KEY_CIRCLE
        else IconShapeRegistry.resolveShapeKey(iconShape, "top_bar_settings")
    }
    val settingsShape = if (isMaterialExpressiveLook) CircleShape else IconShapeRegistry.resolveShape(settingsShapeKey, defaultSettingsShape, 0.dp)
    val shouldAnimateSettings = !isMaterialExpressiveLook && iconAnimate && IconShapeRegistry.isExpressive(settingsShapeKey)
    val rotationAngleProvider = LocalPfpRotationAngle.current
    val isEyeOsGlass = LocalAppLook.current == AppLook.FROSTED_EYEOS_GLASS
    val isEyeOsLiquidGlass = isEyeOsGlass && LocalEyeOsLiquidGlass.current
    val isEyeOsDark = eyeOsIsDark()
    val useEyeOsBtn = isEyeOsGlass && !(isSaturatedActive && isBackgroundTarget)
    val useGlassSettingsBtn = LocalEyeOsLiquidGlass.current
    val resolvedEyeOsBtnBg = if (isEyeOsDark) EyeOsColors.DarkCard else EyeOsColors.LightSecondaryFill

    var iconCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    Surface(
        onClick = {
            if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                performAppHaptic(context, prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light", prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f))
            }
            SettingsClickTracker.isSettingsOpening = true
            SettingsClickTracker.triggerSettingsOpenBounce()
            iconCoordinates?.let { coords ->
                val center = coords.boundsInRoot().center
                val rootSize = coords.findRootCoordinates().size
                if (rootSize.width > 0 && rootSize.height > 0) {
                    val px = (center.x / rootSize.width.toFloat()).coerceIn(0f, 1f)
                    val py = (center.y / rootSize.height.toFloat()).coerceIn(0f, 1f)
                    SettingsClickTracker.settingsIconOrigin = TransformOrigin(px, py)
                }
                SettingsClickTracker.recordTap(center.x, center.y, rootSize.width.toFloat(), rootSize.height.toFloat())
            } ?: run {
                SettingsClickTracker.settingsIconOrigin = TransformOrigin(0.92f, 0.05f)
                SettingsClickTracker.recordNormalized(0.92f, 0.05f)
            }
            navigator.navigate(SettingsScreenDestination())
        },
        modifier = modifier
            .size(safeContainerSize)
            .zIndex(if (isExpanded) 1000f else 2f)
            .graphicsLayer {
                val s = settingsScale * bounceScale.value
                scaleX = s
                scaleY = s
                if (shouldAnimateSettings) {
                    rotationZ = rotationAngleProvider()
                }
                transformOrigin = TransformOrigin.Center
            }
            .onGloballyPositioned { coords ->
                iconCoordinates = coords
                val center = coords.boundsInRoot().center
                val rootSize = coords.findRootCoordinates().size
                if (rootSize.width > 0 && rootSize.height > 0) {
                    val px = (center.x / rootSize.width.toFloat()).coerceIn(0f, 1f)
                    val py = (center.y / rootSize.height.toFloat()).coerceIn(0f, 1f)
                    SettingsClickTracker.settingsIconOrigin = TransformOrigin(px, py)
                }
            }
            .then(
                when {
                    useGlassSettingsBtn && isEyeOsLiquidGlass -> Modifier.eyeOsGlassSurface(shape = settingsShape)
                    useGlassSettingsBtn -> Modifier.oxygenGlass(shape = settingsShape, isDark = isDark, elevated = true, useGlass = true)
                    else -> Modifier
                }
            ),
        shape = settingsShape,
        color = when {
            useGlassSettingsBtn -> Color.Transparent
            useEyeOsBtn -> resolvedEyeOsBtnBg
            else -> settingsBgColor
        },
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        interactionSource = settingsSource
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = "Settings",
                tint = when {
                    useGlassSettingsBtn -> MaterialTheme.colorScheme.onSurface
                    useEyeOsBtn -> MaterialTheme.colorScheme.onSurface
                    else -> settingsFgColor
                },
                modifier = Modifier
                    .size(safeIconSize)
                    .then(if (shouldAnimateSettings) Modifier.graphicsLayer {
                        rotationZ = -rotationAngleProvider()
                        scaleX = 1.18f
                        scaleY = 1.18f
                    } else Modifier)
            )
        }
    }
}

@Composable
private fun resolveSettingsActionButtonColors(
    solidIcons: Boolean,
    solidIconsDynamic: Boolean,
    solidStyle: String,
    isDark: Boolean,
    isSaturatedActive: Boolean,
    isBackgroundTarget: Boolean,
    fallbackUsePrimary: Boolean
): Pair<Color, Color> {
    return when {
        isSaturatedActive && isBackgroundTarget -> {
            val primary = MaterialTheme.colorScheme.primary
            val isBright = androidx.core.graphics.ColorUtils.calculateLuminance(primary.toArgb()) > 0.45
            primary to (if (isBright) Color(0xFF1C1B1F) else Color.White)
        }
        solidIcons && solidIconsDynamic -> {
            if (solidStyle == PreferenceManager.SOLID_ICONS_STYLE_BRIGHT) {
                val primary = MaterialTheme.colorScheme.primary
                if (isSaturatedActive && isDark) {
                    primary to Color.Black
                } else {
                    val isBright = androidx.core.graphics.ColorUtils.calculateLuminance(primary.toArgb()) > 0.45
                    primary to (if (isBright) Color(0xFF1C1B1F) else Color.White)
                }
            } else {
                val container = if (!isDark && isSaturatedActive) {
                    androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary, 0.30f)
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                }
                val isBright = androidx.core.graphics.ColorUtils.calculateLuminance(container.toArgb()) > 0.45
                container to (if (isBright) Color(0xFF1C1B1F) else if (isDark) Color.White else MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
        solidIcons -> {
            val adjusted = adjustIconColorForTheme(MaterialTheme.colorScheme.primary, isDark)
            val isBright = androidx.core.graphics.ColorUtils.calculateLuminance(adjusted.toArgb()) > 0.45
            adjusted to (if (isBright) Color(0xFF1C1B1F) else Color.White)
        }
        isSaturatedActive -> {
            if (solidStyle == PreferenceManager.SOLID_ICONS_STYLE_BRIGHT) {
                val primary = MaterialTheme.colorScheme.primary
                if (isDark) primary to Color.Black
                else {
                    val isBright = androidx.core.graphics.ColorUtils.calculateLuminance(primary.toArgb()) > 0.45
                    primary to (if (isBright) Color(0xFF1C1B1F) else Color.White)
                }
            } else {
                val container = if (!isDark) {
                    androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary, 0.30f)
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                }
                val isBright = androidx.core.graphics.ColorUtils.calculateLuminance(container.toArgb()) > 0.45
                container to (if (isBright) Color(0xFF1C1B1F) else if (isDark) Color.White else MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
        fallbackUsePrimary -> {
            val primary = MaterialTheme.colorScheme.primary
            val isBright = androidx.core.graphics.ColorUtils.calculateLuminance(primary.toArgb()) > 0.45
            primary to (if (isBright) Color(0xFF1C1B1F) else Color.White)
        }
        else -> {
            MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        }
    }
}

@Composable
fun SettingsBackIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs = koinInject<PreferenceManager>()
    val settingsVer by prefs.settingsChanged.collectAsState()
    val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5
    val isSaturatedActive = remember(settingsVer, isDark) { prefs.isSaturatedForTheme(isDark) }
    val isSaturatedContainer = remember(settingsVer) { prefs.getSaturatedTarget() == PreferenceManager.SATURATED_TARGET_CONTAINER }
    val isBackgroundTarget = remember(settingsVer) { prefs.getSaturatedTarget() == PreferenceManager.SATURATED_TARGET_BACKGROUND }
    val solidIcons = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_SOLID_ICONS, false) }
    val solidIconsDynamic = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_SOLID_ICONS_DYNAMIC, false) }
    val solidStyle = remember(settingsVer, isDark) { prefs.getSolidIconsStyle(isDark) }
    val isDynamic = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_DYNAMIC_COLORS, true) }
    val (containerBg, contentFg) = if (solidIcons || (isSaturatedActive && isSaturatedContainer)) {
        resolveSettingsActionButtonColors(
            solidIcons = solidIcons,
            solidIconsDynamic = solidIconsDynamic,
            solidStyle = solidStyle,
            isDark = isDark,
            isSaturatedActive = isSaturatedActive,
            isBackgroundTarget = isBackgroundTarget,
            fallbackUsePrimary = isSaturatedActive && isSaturatedContainer
        )
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurface
    }

    val iconShape = remember(settingsVer) { prefs.getIconShape() }
    val iconAnimate = remember(settingsVer) { prefs.getIconShapeAnimate() }
    val iconSizeScale = remember(settingsVer) { prefs.getIconSizeScale() }
    val iconBgShapeScale = remember(settingsVer) { prefs.getIconBgShapeScale() }
    val backShapeKey = remember(iconShape) {
        IconShapeRegistry.resolveShapeKey(iconShape, "settings_back_btn")
    }
    val backButtonShape = remember(backShapeKey) {
        IconShapeRegistry.resolveShape(backShapeKey, CircleShape, 0.dp)
    }
    val shouldAnimateBack = iconAnimate && IconShapeRegistry.isExpressive(backShapeKey)
    val rotationAngleProvider = LocalPfpRotationAngle.current

    val context = LocalContext.current
    val useGlassBack = LocalEyeOsLiquidGlass.current
    FilledIconButton(
        onClick = {
            if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                performAppHaptic(
                    context,
                    prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                    prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
                )
            }
            onClick()
        },
        shape = backButtonShape,
        modifier = modifier
            .size(44.dp * iconBgShapeScale)
            .then(if (shouldAnimateBack) Modifier.graphicsLayer { rotationZ = rotationAngleProvider() } else Modifier)
            .then(if (useGlassBack) Modifier.oxygenGlass(shape = backButtonShape, isDark = isDark, elevated = true, useGlass = true) else Modifier),
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = if (useGlassBack) Color.Transparent else containerBg,
            contentColor = if (useGlassBack) MaterialTheme.colorScheme.onSurface else contentFg,
            disabledContainerColor = if (useGlassBack) Color.Transparent else containerBg,
            disabledContentColor = if (useGlassBack) MaterialTheme.colorScheme.onSurface else contentFg
        )
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            modifier = Modifier
                .size(22.dp * iconSizeScale)
                .then(if (shouldAnimateBack) Modifier.graphicsLayer {
                    rotationZ = -rotationAngleProvider()
                    scaleX = 1.18f
                    scaleY = 1.18f
                } else Modifier)
        )
    }
}

val LocalSettingsTopBarBackdrop = compositionLocalOf<LayerBackdrop?> { null }
val LocalSettingsPillAtBottom = compositionLocalOf { false }
val LocalSettingsSearchController = compositionLocalOf<SettingsSearchCollapseController?> { null }
val LocalSettingsSearchCollapseProgress = compositionLocalOf { 0f }

@Stable
class SettingsSearchCollapseController(
    heroCollapseRangePx: Float,
    searchCollapseRangePx: Float
) {
    var heroCollapseRangePx by mutableFloatStateOf(heroCollapseRangePx)
    var searchCollapseRangePx by mutableFloatStateOf(searchCollapseRangePx)
    var useCollapsibleHero by mutableStateOf(false)
    var hasSearchBar by mutableStateOf(false)
    var heroOffsetPx by mutableFloatStateOf(0f)
    var bodyScrollPx by mutableFloatStateOf(0f)
    var isSearchActive by mutableStateOf(false)
    var focusSearchAction: (() -> Unit)? = null
    var scrollToTopAction: (() -> Unit)? = null
    internal var animateHeroResetAction: (() -> Unit)? = null

    val rawTotalScrollPx: Float
        get() = ((if (useCollapsibleHero) heroOffsetPx else 0f) + bodyScrollPx).coerceAtLeast(0f)

    val targetCollapseFraction: Float
        get() {
            if (!hasSearchBar || isSearchActive) return 0f
            val range = searchCollapseRangePx.coerceAtLeast(1f)
            return (rawTotalScrollPx / range).coerceIn(0f, 1f)
        }

    fun resetScroll(smoothHero: Boolean = true) {
        bodyScrollPx = 0f
        if (smoothHero && animateHeroResetAction != null) {
            animateHeroResetAction?.invoke()
        } else {
            heroOffsetPx = 0f
        }
    }

    fun requestExpandAndFocus() {
        isSearchActive = true
        val customScroll = scrollToTopAction
        if (customScroll != null) {
            customScroll()
        } else {
            resetScroll(smoothHero = true)
            focusSearchAction?.invoke()
        }
    }
}

/**
 * Drop-in Scaffold wrapper for Settings screens that captures body content in a [LayerBackdrop]
 * so [SettingsPillTopAppBar] can render real Liquid Glass or Blur Effects behind scrolled cards
 * without recursive RenderNode capture. Also supports relocating the floating header pill to the
 * bottom of the screen when [PreferenceManager.KEY_SETTINGS_HEADER_AT_BOTTOM] is enabled, and
 * tracks scroll collapse progress for Settings search bars.
 */
@Composable
fun RivoSettingsScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    floatingActionButtonPosition: FabPosition = FabPosition.End,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = contentColorFor(containerColor),
    contentWindowInsets: WindowInsets = WindowInsets(0, 0, 0, 0),
    content: @Composable (PaddingValues) -> Unit
) {
    val prefs = koinInject<PreferenceManager>()
    val settingsVer by prefs.settingsChanged.collectAsState()
    val settingsAtBottom = remember(settingsVer) {
        prefs.getBoolean(PreferenceManager.KEY_SETTINGS_HEADER_AT_BOTTOM, false)
    }
    val needTopBarBackdrop = rememberBackdropRequired(
        lgKey = PreferenceManager.KEY_LG_SETTINGS_TOP_BAR,
        blurKey = PreferenceManager.KEY_BLUR_SETTINGS_TOP_BAR,
        defaultElementEnabled = false
    )
    val topBarBackdrop = rememberLayerBackdrop()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val layoutDir = androidx.compose.ui.platform.LocalLayoutDirection.current
    val parentCollapseFraction = LocalExpressiveCollapseFraction.current
    val useCollapsibleHero = !settingsAtBottom &&
        LocalAppBarMode.current == AppBarMode.ONE_HANDED &&
        LocalAppLook.current != AppLook.MATERIAL_EXPRESSIVE
    val density = LocalDensity.current
    val scaffoldScope = rememberCoroutineScope()
    val heroRangePx = remember(density) { with(density) { 160.dp.toPx() }.coerceAtLeast(1f) }
    val searchRangePx = remember(density, useCollapsibleHero) {
        with(density) { (if (useCollapsibleHero) 112.dp else 88.dp).toPx() }.coerceAtLeast(1f)
    }
    val searchController = remember {
        SettingsSearchCollapseController(
            heroCollapseRangePx = heroRangePx,
            searchCollapseRangePx = searchRangePx
        )
    }
    searchController.heroCollapseRangePx = heroRangePx
    searchController.searchCollapseRangePx = searchRangePx
    searchController.useCollapsibleHero = useCollapsibleHero
    searchController.animateHeroResetAction = {
        val start = searchController.heroOffsetPx
        if (start > 0.5f) {
            scaffoldScope.launch {
                animate(
                    initialValue = start,
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f)
                ) { value, _ ->
                    searchController.heroOffsetPx = value
                }
            }
        } else {
            searchController.heroOffsetPx = 0f
        }
    }
    LaunchedEffect(useCollapsibleHero) {
        if (!useCollapsibleHero) {
            searchController.heroOffsetPx = 0f
        }
    }

    val heroNestedScrollConn = remember(searchController) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (searchController.useCollapsibleHero) {
                    val delta = available.y
                    if (delta < 0f && searchController.heroOffsetPx < searchController.heroCollapseRangePx) {
                        val prev = searchController.heroOffsetPx
                        searchController.heroOffsetPx = (searchController.heroOffsetPx - delta)
                            .coerceIn(0f, searchController.heroCollapseRangePx)
                        return Offset(0f, -(searchController.heroOffsetPx - prev))
                    }
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (consumed.y != 0f) {
                    searchController.bodyScrollPx = (searchController.bodyScrollPx - consumed.y).coerceAtLeast(0f)
                }
                val leftoverY = available.y
                if (leftoverY > 0f) {
                    searchController.bodyScrollPx = 0f
                    if (searchController.useCollapsibleHero && searchController.heroOffsetPx > 0f) {
                        val prev = searchController.heroOffsetPx
                        searchController.heroOffsetPx = (searchController.heroOffsetPx - leftoverY)
                            .coerceIn(0f, searchController.heroCollapseRangePx)
                        return Offset(0f, prev - searchController.heroOffsetPx)
                    }
                }
                return Offset.Zero
            }
        }
    }
    val scaffoldCollapseFraction = if (!useCollapsibleHero) {
        1f
    } else {
        (searchController.heroOffsetPx / searchController.heroCollapseRangePx).coerceIn(0f, 1f)
    }
    val effectiveCollapseFraction = if (useCollapsibleHero) {
        maxOf(parentCollapseFraction, scaffoldCollapseFraction)
    } else {
        parentCollapseFraction
    }
    val animatedSearchCollapse by animateFloatAsState(
        targetValue = searchController.targetCollapseFraction,
        animationSpec = spring(dampingRatio = 0.88f, stiffness = 520f),
        label = "settingsSearchCollapse"
    )
    val useInlineLayoutFlow = !settingsAtBottom && (useCollapsibleHero || !needTopBarBackdrop)

    CompositionLocalProvider(
        LocalSettingsTopBarBackdrop provides if (needTopBarBackdrop) topBarBackdrop else null,
        LocalSettingsPillAtBottom provides settingsAtBottom,
        LocalExpressiveCollapseFraction provides effectiveCollapseFraction,
        LocalSettingsSearchController provides searchController,
        LocalSettingsSearchCollapseProgress provides animatedSearchCollapse
    ) {
        if (useInlineLayoutFlow) {
            Scaffold(
                modifier = modifier,
                bottomBar = bottomBar,
                snackbarHost = snackbarHost,
                floatingActionButton = floatingActionButton,
                floatingActionButtonPosition = floatingActionButtonPosition,
                containerColor = containerColor,
                contentColor = contentColor,
                contentWindowInsets = contentWindowInsets
            ) { padding ->
                Column(modifier = Modifier.fillMaxSize()) {
                    topBar()
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clipToBounds()
                            .nestedScroll(heroNestedScrollConn)
                    ) {
                        val inlinePadding = PaddingValues(
                            start = padding.calculateStartPadding(layoutDir),
                            top = 0.dp,
                            end = padding.calculateEndPadding(layoutDir),
                            bottom = padding.calculateBottomPadding()
                        )
                        content(inlinePadding)
                    }
                }
            }
        } else {
            Scaffold(
                modifier = modifier,
                topBar = if (settingsAtBottom) { {} } else topBar,
                bottomBar = if (settingsAtBottom) {
                    {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            bottomBar()
                            topBar()
                        }
                    }
                } else {
                    bottomBar
                },
                snackbarHost = snackbarHost,
                floatingActionButton = floatingActionButton,
                floatingActionButtonPosition = floatingActionButtonPosition,
                containerColor = containerColor,
                contentColor = contentColor,
                contentWindowInsets = contentWindowInsets
            ) { padding ->
                val effectivePadding = if (settingsAtBottom) {
                    PaddingValues(
                        start = padding.calculateStartPadding(layoutDir),
                        top = statusTop,
                        end = padding.calculateEndPadding(layoutDir),
                        bottom = padding.calculateBottomPadding()
                    )
                } else {
                    padding
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds()
                        .nestedScroll(heroNestedScrollConn)
                        .then(
                            if (needTopBarBackdrop) {
                                Modifier
                                    .layerBackdrop(topBarBackdrop)
                                    .background(containerColor)
                            } else {
                                Modifier
                            }
                        )
                ) {
                    content(effectivePadding)
                }
            }
        }
    }
}

/**
 * Floating pill-styled top app bar header for Settings screens.
 * Supports solid surface appearance by default (borderless) or live Liquid Glass / Blur Effects
 * when enabled in Liquid & Blur Effects -> Settings.
 */
@Composable
private fun SettingsCollapsedSearchActionButton(
    visible: Boolean,
    onClick: () -> Unit
) {
    val prefs = koinInject<PreferenceManager>()
    val context = LocalContext.current
    val isEyeOsGlass = LocalAppLook.current == AppLook.FROSTED_EYEOS_GLASS
    val isLiquidGlassActive = LocalEyeOsLiquidGlass.current
    val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5
    val isEyeOsDark = eyeOsIsDark()

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)) + scaleIn(
            initialScale = 0.7f,
            animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f)
        ) + expandHorizontally(expandFrom = Alignment.End),
        exit = fadeOut(tween(130)) + scaleOut(targetScale = 0.7f) +
            shrinkHorizontally(shrinkTowards = Alignment.End)
    ) {
        ExpressiveTonalIconButton(
            onClick = {
                if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                    performAppHaptic(
                        context,
                        prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                        prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
                    )
                }
                onClick()
            },
            containerColor = if (isEyeOsGlass) {
                if (isEyeOsDark) EyeOsColors.DarkCard else EyeOsColors.LightSecondaryFill
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = if (isLiquidGlassActive) {
                Modifier.oxygenGlass(shape = CircleShape, isDark = isDark, elevated = true, useGlass = true)
            } else {
                Modifier
            }
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Search settings",
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun SettingsPillTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onBackClick: (() -> Unit)? = null,
    actions: @Composable (RowScope.() -> Unit)? = null,
    endActions: @Composable (RowScope.() -> Unit)? = null
) {
    val searchController = LocalSettingsSearchController.current
    val searchCollapseProgress = LocalSettingsSearchCollapseProgress.current
    val showCollapsedSearchBtn = searchController != null &&
        searchController.hasSearchBar &&
        searchCollapseProgress >= 0.48f

    val prefs = koinInject<PreferenceManager>()
    val settingsVer by prefs.settingsChanged.collectAsState()
    val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5
    val isSaturatedActive = remember(settingsVer, isDark) { prefs.isSaturatedForTheme(isDark) }
    val isDynamic = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_DYNAMIC_COLORS, true) }
    val isBackgroundTarget = remember(settingsVer) { prefs.getSaturatedTarget() == PreferenceManager.SATURATED_TARGET_BACKGROUND }
    val solidIcons = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_SOLID_ICONS, false) }
    val solidIconsDynamic = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_SOLID_ICONS_DYNAMIC, false) }
    val solidStyle = remember(settingsVer, isDark) { prefs.getSolidIconsStyle(isDark) }
    val context = LocalContext.current

    if (LocalAppLook.current == AppLook.MATERIAL_EXPRESSIVE) {
        val hasAnyHeroActions = actions != null || endActions != null || (searchController?.hasSearchBar == true)
        com.modiprincekr.thedialer.view.theme.expressive.MaterialExpressiveTopBar(
            title = "",
            modifier = modifier,
            appBarMode = AppBarMode.COMPACT,
            onBackClick = onBackClick,
            titleContent = title,
            actions = if (hasAnyHeroActions) {
                {
                    actions?.invoke(this)
                    endActions?.invoke(this)
                    SettingsCollapsedSearchActionButton(
                        visible = showCollapsedSearchBtn,
                        onClick = { searchController?.requestExpandAndFocus() }
                    )
                }
            } else null
        )
        return
    }

    val useHeroHeader = !LocalSettingsPillAtBottom.current &&
        LocalAppBarMode.current == AppBarMode.ONE_HANDED
    if (useHeroHeader) {
        val hasAnyHeroActions = actions != null || endActions != null || (searchController?.hasSearchBar == true)
        ExpressiveCollapsibleHeader(
            title = "",
            modifier = modifier,
            onBackClick = onBackClick,
            actions = if (hasAnyHeroActions) {
                {
                    actions?.invoke(this)
                    endActions?.invoke(this)
                    SettingsCollapsedSearchActionButton(
                        visible = showCollapsedSearchBtn,
                        onClick = { searchController?.requestExpandAndFocus() }
                    )
                }
            } else null,
            titleContent = title
        )
        return
    }

    val settingsBackdrop = LocalSettingsTopBarBackdrop.current
    val isAtBottom = LocalSettingsPillAtBottom.current
    val topBarBlurState = rememberElementLiquidBlurState(
        lgKey = PreferenceManager.KEY_LG_SETTINGS_TOP_BAR,
        blurKey = PreferenceManager.KEY_BLUR_SETTINGS_TOP_BAR,
        defaultElementEnabled = false,
        backdrop = settingsBackdrop
    )
    val useLgPill = topBarBlurState.useLiquidGlass
    val useBlurPill = topBarBlurState.useBlur

    val solidPillBackground = if (isSaturatedActive && isBackgroundTarget) {
        if (isDark) Color.Black else Color.White
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val pillShape = CircleShape

    val pillEffectModifier: Modifier = Modifier.applyElementLiquidBlur(
        state = topBarBlurState,
        shape = pillShape,
        shadow = null
    )
    val effectivePillColor = when {
        useLgPill -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.35f)
        useBlurPill -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.25f)
        else -> solidPillBackground
    }

    val mainPill: @Composable (Modifier) -> Unit = { pillModifier ->
        Surface(
            modifier = pillModifier
                .wrapContentSize()
                .wpTurnstileHeader()
                .then(pillEffectModifier),
            shape = pillShape,
            color = effectivePillColor,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            border = null
        ) {
            Row(
                modifier = Modifier
                    .wrapContentWidth()
                    .heightIn(min = 52.dp)
                    .padding(start = 7.dp, end = if (actions != null) 8.dp else 20.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBackClick != null) {
                    val lifecycleOwner = LocalLifecycleOwner.current
                    val lifecycleState by lifecycleOwner.lifecycle.currentStateFlow.collectAsState()
                    val isInteractive = lifecycleState.isAtLeast(Lifecycle.State.STARTED)

                    val (backBtnBg, backBtnFg) = resolveSettingsActionButtonColors(
                        solidIcons = solidIcons,
                        solidIconsDynamic = solidIconsDynamic,
                        solidStyle = solidStyle,
                        isDark = isDark,
                        isSaturatedActive = isSaturatedActive,
                        isBackgroundTarget = isBackgroundTarget,
                        fallbackUsePrimary = isSaturatedActive || !isDynamic
                    )
                    val iconShape = remember(settingsVer) { prefs.getIconShape() }
                    val iconAnimate = remember(settingsVer) { prefs.getIconShapeAnimate() }
                    val iconSizeScale = remember(settingsVer) { prefs.getIconSizeScale() }
                    val iconBgShapeScale = remember(settingsVer) { prefs.getIconBgShapeScale() }
                    val backShapeKey = remember(iconShape) {
                        IconShapeRegistry.resolveShapeKey(iconShape, "settings_pill_back")
                    }
                    val backButtonShape = remember(backShapeKey) {
                        IconShapeRegistry.resolveShape(backShapeKey, CircleShape, 0.dp)
                    }
                    val shouldAnimateBack = iconAnimate && IconShapeRegistry.isExpressive(backShapeKey)
                    val rotationAngleProvider = LocalPfpRotationAngle.current

                    FilledIconButton(
                        onClick = {
                            if (!isInteractive) return@FilledIconButton
                            if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                                performAppHaptic(
                                    context,
                                    prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                                    prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
                                )
                            }
                            LiquidRippleController.triggerCentered(context, RippleTrigger.BACK_GESTURES, prefs)
                            onBackClick()
                        },
                        enabled = true,
                        shape = backButtonShape,
                        modifier = Modifier
                            .size((42.dp * iconBgShapeScale).coerceIn(36.dp, 48.dp))
                            .then(
                                if (shouldAnimateBack) Modifier.graphicsLayer { rotationZ = rotationAngleProvider() }
                                else Modifier
                            ),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = backBtnBg,
                            contentColor = backBtnFg,
                            disabledContainerColor = backBtnBg,
                            disabledContentColor = backBtnFg
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            modifier = Modifier
                                .size((21.dp * iconSizeScale).coerceIn(16.dp, 26.dp))
                                .then(if (shouldAnimateBack) Modifier.graphicsLayer {
                                    rotationZ = -rotationAngleProvider()
                                    scaleX = 1.18f
                                    scaleY = 1.18f
                                } else Modifier)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                } else {
                    Spacer(Modifier.width(16.dp))
                }

                Box(
                    contentAlignment = Alignment.CenterStart
                ) {
                    ProvideTextStyle(
                        MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 19.sp,
                            color = rivoHeadingColor()
                        )
                    ) {
                        title()
                    }
                }

                if (actions != null) {
                    Spacer(Modifier.width(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        actions()
                    }
                }
            }
        }
    }

    val (compactActionBg, compactActionFg) = resolveSettingsActionButtonColors(
        solidIcons = solidIcons,
        solidIconsDynamic = solidIconsDynamic,
        solidStyle = solidStyle,
        isDark = isDark,
        isSaturatedActive = isSaturatedActive,
        isBackgroundTarget = isBackgroundTarget,
        fallbackUsePrimary = isSaturatedActive || !isDynamic
    )
    val hasRightPillContent = endActions != null || showCollapsedSearchBtn
    val endActionsPill: @Composable (Modifier) -> Unit = { pillModifier ->
        AnimatedVisibility(
            visible = hasRightPillContent,
            modifier = pillModifier,
            enter = fadeIn(tween(180)) + scaleIn(
                initialScale = 0.72f,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f)
            ),
            exit = fadeOut(tween(130)) + scaleOut(targetScale = 0.72f)
        ) {
            Surface(
                modifier = Modifier
                    .wrapContentSize()
                    .then(pillEffectModifier),
                shape = pillShape,
                color = effectivePillColor,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                border = null
            ) {
                Row(
                    modifier = Modifier
                        .wrapContentWidth()
                        .heightIn(min = 52.dp)
                        .padding(horizontal = if (endActions != null) 7.dp else 5.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    endActions?.invoke(this)
                    if (showCollapsedSearchBtn) {
                        val iconSizeScale = remember(settingsVer) { prefs.getIconSizeScale() }
                        val iconBgShapeScale = remember(settingsVer) { prefs.getIconBgShapeScale() }
                        val iconShape = remember(settingsVer) { prefs.getIconShape() }
                        val iconAnimate = remember(settingsVer) { prefs.getIconShapeAnimate() }
                        val searchShapeKey = remember(iconShape) {
                            IconShapeRegistry.resolveShapeKey(iconShape, "settings_pill_search")
                        }
                        val searchButtonShape = remember(searchShapeKey) {
                            IconShapeRegistry.resolveShape(searchShapeKey, CircleShape, 0.dp)
                        }
                        val shouldAnimateSearch = iconAnimate && IconShapeRegistry.isExpressive(searchShapeKey)
                        val rotationAngleProvider = LocalPfpRotationAngle.current
                        FilledIconButton(
                            onClick = {
                                if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                                    performAppHaptic(
                                        context,
                                        prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                                        prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
                                    )
                                }
                                searchController?.requestExpandAndFocus()
                            },
                            shape = searchButtonShape,
                            modifier = Modifier
                                .size((42.dp * iconBgShapeScale).coerceIn(36.dp, 48.dp))
                                .then(
                                    if (shouldAnimateSearch) Modifier.graphicsLayer { rotationZ = rotationAngleProvider() }
                                    else Modifier
                                ),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = compactActionBg,
                                contentColor = compactActionFg,
                                disabledContainerColor = compactActionBg,
                                disabledContentColor = compactActionFg
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search settings",
                                modifier = Modifier
                                    .size((21.dp * iconSizeScale).coerceIn(16.dp, 26.dp))
                                    .then(if (shouldAnimateSearch) Modifier.graphicsLayer {
                                        rotationZ = -rotationAngleProvider()
                                        scaleX = 1.18f
                                        scaleY = 1.18f
                                    } else Modifier)
                            )
                        }
                    }
                }
            }
        }
    }

    Box(
        modifier = if (isAtBottom) {
            modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp)
        } else {
            modifier
                .fillMaxWidth()
                .then(
                    if (!topBarBlurState.isFeatureToggledOn) {
                        Modifier.background(MaterialTheme.colorScheme.background)
                    } else {
                        Modifier
                    }
                )
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        },
        contentAlignment = if (isAtBottom) Alignment.Center else Alignment.CenterStart
    ) {
        if (isAtBottom) {
            if (!hasRightPillContent) {
                mainPill(Modifier)
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    mainPill(Modifier.weight(1f, fill = false))
                    endActionsPill(Modifier)
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                mainPill(Modifier.weight(1f, fill = false))
                if (hasRightPillContent) {
                    Spacer(Modifier.width(8.dp))
                    endActionsPill(Modifier)
                }
            }
        }
    }
}

@Composable
fun SettingsPillTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    onBackClick: (() -> Unit)? = null,
    actions: @Composable (RowScope.() -> Unit)? = null,
    endActions: @Composable (RowScope.() -> Unit)? = null
) {
    val searchController = LocalSettingsSearchController.current
    val searchCollapseProgress = LocalSettingsSearchCollapseProgress.current
    val showCollapsedSearchBtn = searchController != null &&
        searchController.hasSearchBar &&
        searchCollapseProgress >= 0.48f
    if (LocalAppLook.current == AppLook.MATERIAL_EXPRESSIVE) {
        val hasAnyHeroActions = actions != null || endActions != null || (searchController?.hasSearchBar == true)
        com.modiprincekr.thedialer.view.theme.expressive.MaterialExpressiveTopBar(
            title = title,
            modifier = modifier,
            appBarMode = AppBarMode.COMPACT,
            onBackClick = onBackClick,
            actions = if (hasAnyHeroActions) {
                {
                    actions?.invoke(this)
                    endActions?.invoke(this)
                    SettingsCollapsedSearchActionButton(
                        visible = showCollapsedSearchBtn,
                        onClick = { searchController?.requestExpandAndFocus() }
                    )
                }
            } else null
        )
        return
    }
    val useHeroHeader = !LocalSettingsPillAtBottom.current &&
        LocalAppBarMode.current == AppBarMode.ONE_HANDED
    if (useHeroHeader) {
        val hasAnyHeroActions = actions != null || endActions != null || (searchController?.hasSearchBar == true)
        ExpressiveCollapsibleHeader(
            title = title,
            modifier = modifier,
            onBackClick = onBackClick,
            actions = if (hasAnyHeroActions) {
                {
                    actions?.invoke(this)
                    endActions?.invoke(this)
                    SettingsCollapsedSearchActionButton(
                        visible = showCollapsedSearchBtn,
                        onClick = { searchController?.requestExpandAndFocus() }
                    )
                }
            } else null
        )
        return
    }
    SettingsPillTopAppBar(
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp,
                color = rivoHeadingColor(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        modifier = modifier,
        onBackClick = onBackClick,
        actions = actions,
        endActions = endActions
    )
}


