package com.modiprincekr.thedialer.view.components

import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import android.os.VibratorManager
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.indication
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import kotlinx.coroutines.CancellationException
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import com.modiprincekr.thedialer.view.theme.AppLook
import com.modiprincekr.thedialer.view.theme.EyeOsColors
import com.modiprincekr.thedialer.view.theme.LocalAppLook
import com.modiprincekr.thedialer.view.theme.LocalEyeOsLiquidGlass
import com.modiprincekr.thedialer.view.theme.OxygenOsColors
import com.modiprincekr.thedialer.view.theme.eyeOsGlassSurface
import com.modiprincekr.thedialer.view.theme.eyeOsIsDark
import com.modiprincekr.thedialer.view.theme.oxygenGlass
import com.modiprincekr.thedialer.view.theme.oxygenOsIsDark
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.view.theme.isWindowsPhoneAnimation
import com.modiprincekr.thedialer.view.theme.wpTurnstileCard
import kotlinx.coroutines.delay
import org.koin.compose.koinInject
import androidx.compose.ui.draw.blur
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.graphics.graphicsLayer
import com.modiprincekr.thedialer.liquidglass.drawBackdrop
import com.modiprincekr.thedialer.liquidglass.drawPlainBackdrop
import com.modiprincekr.thedialer.liquidglass.effects.blur
import com.modiprincekr.thedialer.liquidglass.effects.lens
import com.modiprincekr.thedialer.liquidglass.effects.colorControls
import com.modiprincekr.thedialer.liquidglass.highlight.Highlight
import com.modiprincekr.thedialer.liquidglass.LocalLiquidGlassBackdrop
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.modiprincekr.thedialer.view.theme.isMaterialExpressive
import com.modiprincekr.thedialer.view.theme.expressive.ExpressiveShapeHolder
import com.modiprincekr.thedialer.view.theme.expressive.IconShapeRegistry
import com.modiprincekr.thedialer.view.theme.expressive.PetalMaterialShapes
import com.modiprincekr.thedialer.view.theme.expressive.featureShape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat

// ─── App Haptics Helper ────────────────────────────────────────────────────────

private var lastAppHapticTime = 0L
private var lastScrollHapticTime = 0L

/**
 * strength: "light" | "strong" | "custom"
 * customIntensity: 0f..1f, only used when strength == "custom"
 * fromDirectTouch: true when invoked by direct touch detection (e.g. Activity.dispatchTouchEvent)
 */
fun performAppHaptic(
    context: android.content.Context,
    strength: String,
    customIntensity: Float = 0.5f,
    fromDirectTouch: Boolean = false
) {
    try {
        val prefs = try { org.koin.core.context.GlobalContext.get().get<PreferenceManager>() } catch (_: Throwable) { null }
        val touchOnly = prefs?.getBoolean(PreferenceManager.KEY_HAPTIC_TOUCH_ONLY, false) == true
        if (touchOnly && !fromDirectTouch) {
            // When "Trigger only by just touching screen" is enabled, suppress component-level onClick haptics to prevent duplicates
            return
        }

        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastAppHapticTime < 80L) return
        lastAppHapticTime = now

        val durationMs: Long
        val amplitude: Int
        when (strength) {
            "strong" -> { durationMs = 40; amplitude = VibrationEffect.DEFAULT_AMPLITUDE }
            "custom" -> {
                durationMs = (10 + customIntensity * 70).toLong().coerceIn(10, 80)
                amplitude  = (40  + (customIntensity * 215)).toInt().coerceIn(40, 255)
            }
            else -> { durationMs = 20; amplitude = 80 } // light
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(VibratorManager::class.java)
            vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
        } else {
            val vibrator = context.getSystemService(Vibrator::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(durationMs)
            }
        }
    } catch (_: Exception) {}
}

fun performScrollHaptic(context: android.content.Context, amplitude: Int = 60) {
    try {
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastScrollHapticTime < 20L) return
        lastScrollHapticTime = now

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(VibratorManager::class.java)
            val vibrator = vm?.defaultVibrator
            val effect = VibrationEffect.createOneShot(10, amplitude.coerceIn(1, 255))
            vibrator?.vibrate(effect)
        } else {
            val vibrator = context.getSystemService(Vibrator::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = VibrationEffect.createOneShot(10, amplitude.coerceIn(1, 255))
                vibrator?.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(10L)
            }
        }
    } catch (_: Exception) {}
}

/**
 * A composable effect that triggers scroll haptics based on physical scroll distance for ScrollState.
 */
@Composable
fun ScrollHapticsScrollStateEffect(scrollState: ScrollState) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val prefs = koinInject<PreferenceManager>()
    val settingsVersion by prefs.settingsChanged.collectAsState()

    val scrollHapticsEnabled = remember(settingsVersion) { prefs.getBoolean(PreferenceManager.KEY_SCROLL_HAPTICS, false) }
    val cmPerHaptic = remember(settingsVersion) { prefs.getFloat(PreferenceManager.KEY_SCROLL_CM_PER_HAPTIC, 1.5f) }
    val hapticAmplitude = remember(settingsVersion) { prefs.getInt(PreferenceManager.KEY_SCROLL_HAPTIC_STRENGTH, 60) }

    val pxPerCm = with(density) { (160f / 2.54f).dp.toPx() }
    val pxThreshold = (cmPerHaptic * pxPerCm).coerceAtLeast(8f)

    LaunchedEffect(scrollHapticsEnabled, pxThreshold, hapticAmplitude) {
        if (!scrollHapticsEnabled) return@LaunchedEffect

        var lastAbsolutePx = 0f
        var hapticBucket = 0f
        var initialized = false

        snapshotFlow { scrollState.value.toFloat() }.collect { absolutePx ->
            if (!initialized) {
                lastAbsolutePx = absolutePx
                initialized = true
                return@collect
            }
            val delta = kotlin.math.abs(absolutePx - lastAbsolutePx)
            lastAbsolutePx = absolutePx
            hapticBucket += delta
            if (hapticBucket >= pxThreshold) {
                val count = (hapticBucket / pxThreshold).toInt()
                hapticBucket -= count * pxThreshold
                performScrollHaptic(context, hapticAmplitude)
            }
        }
    }
}

/**
 * A composable effect that triggers scroll haptics based on physical scroll distance.
 * Uses snapshotFlow to reliably track scroll position changes in real time.
 */
@Composable
fun ScrollHapticsEffect(listState: LazyListState) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val prefs = koinInject<PreferenceManager>()
    val settingsVersion by prefs.settingsChanged.collectAsState()

    val scrollHapticsEnabled = remember(settingsVersion) { prefs.getBoolean(PreferenceManager.KEY_SCROLL_HAPTICS, false) }
    val cmPerHaptic = remember(settingsVersion) { prefs.getFloat(PreferenceManager.KEY_SCROLL_CM_PER_HAPTIC, 1.5f) }
    val hapticAmplitude = remember(settingsVersion) { prefs.getInt(PreferenceManager.KEY_SCROLL_HAPTIC_STRENGTH, 60) }

    // Physical pixels per cm on this screen
    val pxPerCm = with(density) { (160f / 2.54f).dp.toPx() }
    val pxThreshold = (cmPerHaptic * pxPerCm).coerceAtLeast(8f)

    LaunchedEffect(scrollHapticsEnabled, pxThreshold, hapticAmplitude) {
        if (!scrollHapticsEnabled) return@LaunchedEffect

        var lastAbsolutePx = 0f
        var hapticBucket = 0f
        var initialized = false

        snapshotFlow {
            // Use layoutInfo so we always get the real item size, not just index+offset
            val info = listState.layoutInfo
            val firstItem = info.visibleItemsInfo.firstOrNull()
            val itemSize = firstItem?.size?.toFloat()?.takeIf { it > 0f }
                ?: info.viewportSize.height.toFloat().takeIf { it > 0f }
                ?: 1f
            val index = listState.firstVisibleItemIndex
            val offset = listState.firstVisibleItemScrollOffset
            // Absolute scroll position in pixels from top of content
            index * itemSize + offset
        }.collect { absolutePx ->
            if (!initialized) {
                lastAbsolutePx = absolutePx
                initialized = true
                return@collect
            }
            val delta = kotlin.math.abs(absolutePx - lastAbsolutePx)
            lastAbsolutePx = absolutePx
            hapticBucket += delta
            if (hapticBucket >= pxThreshold) {
                val count = (hapticBucket / pxThreshold).toInt()
                hapticBucket -= count * pxThreshold
                performScrollHaptic(context, hapticAmplitude)
            }
        }
    }
}

/**
 * Scroll haptics for LazyVerticalGrid / LazyHorizontalGrid.
 */
@Composable
fun ScrollHapticsGridEffect(gridState: androidx.compose.foundation.lazy.grid.LazyGridState) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val prefs = koinInject<PreferenceManager>()
    val settingsVersion by prefs.settingsChanged.collectAsState()

    val scrollHapticsEnabled = remember(settingsVersion) { prefs.getBoolean(PreferenceManager.KEY_SCROLL_HAPTICS, false) }
    val cmPerHaptic = remember(settingsVersion) { prefs.getFloat(PreferenceManager.KEY_SCROLL_CM_PER_HAPTIC, 1.5f) }
    val hapticAmplitude = remember(settingsVersion) { prefs.getInt(PreferenceManager.KEY_SCROLL_HAPTIC_STRENGTH, 60) }

    val pxPerCm = with(density) { (160f / 2.54f).dp.toPx() }
    val pxThreshold = (cmPerHaptic * pxPerCm).coerceAtLeast(8f)

    LaunchedEffect(scrollHapticsEnabled, pxThreshold, hapticAmplitude) {
        if (!scrollHapticsEnabled) return@LaunchedEffect

        var lastAbsolutePx = 0f
        var hapticBucket = 0f
        var initialized = false

        snapshotFlow {
            val info = gridState.layoutInfo
            val firstItem = info.visibleItemsInfo.firstOrNull()
            val itemSize = firstItem?.size?.height?.toFloat()?.takeIf { it > 0f }
                ?: info.viewportSize.height.toFloat().takeIf { it > 0f }
                ?: 1f
            val index = gridState.firstVisibleItemIndex
            val offset = gridState.firstVisibleItemScrollOffset
            index * itemSize + offset
        }.collect { absolutePx ->
            if (!initialized) {
                lastAbsolutePx = absolutePx
                initialized = true
                return@collect
            }
            val delta = kotlin.math.abs(absolutePx - lastAbsolutePx)
            lastAbsolutePx = absolutePx
            hapticBucket += delta
            if (hapticBucket >= pxThreshold) {
                val count = (hapticBucket / pxThreshold).toInt()
                hapticBucket -= count * pxThreshold
                performScrollHaptic(context, hapticAmplitude)
            }
        }
    }
}

// ─── Animated Section ──────────────────────────────────────────────────────────
/**
 * Wraps content in a staggered fade+slide-up entrance animation.
 * delayMs controls when the animation fires relative to screen entry.
 */
@Composable
fun RivoAnimatedSection(
    delayMs: Long = 0L,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    if (isWindowsPhoneAnimation()) {
        Box(modifier = modifier.wpTurnstileCard(delayMs = delayMs.toInt())) {
            content()
        }
        return
    }

    val prefs = koinInject<PreferenceManager>()
    val settingsVersion by prefs.settingsChanged.collectAsState()
    val scrollAnimEnabled = remember(settingsVersion) {
        prefs.getBoolean(PreferenceManager.KEY_SCROLL_ANIMATION, true)
    }
    val animSpeed = remember(settingsVersion) { prefs.getAnimationSpeed().coerceAtLeast(0.1f) }
    val scrollingDown = LocalScrollDirectionIsDown.current

    if (!scrollAnimEnabled) {
        Box(modifier = modifier) { content() }
        return
    }

    val anim = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (delayMs > 0L) kotlinx.coroutines.delay((delayMs / animSpeed).toLong().coerceAtMost(250L))
        val durationMs = (240f / animSpeed).toInt().coerceIn(80, 650)
        anim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMs, easing = androidx.compose.animation.core.FastOutSlowInEasing)
        )
    }
    Box(
        modifier = modifier.graphicsLayer {
            val p = anim.value
            val dirSign = if (scrollingDown) 1f else -1f
            alpha = p
            translationY = (1f - p) * (26.dp.toPx() * dirSign)
            rotationX = (1f - p) * (-10f * dirSign)
            cameraDistance = 12f * density
        }
    ) {
        content()
    }
}

// ─── Card ──────────────────────────────────────────────────────────────────────

val LocalCardCornerRadius = compositionLocalOf { 28.dp }
val LocalCompactDetailsDensity = compositionLocalOf { false }

@Composable
fun RivoExpressiveCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    icon: ImageVector? = null,
    shape: androidx.compose.ui.graphics.Shape? = null,
    containerColor: Color? = null,
    frostedGlass: Boolean = false,
    overWallpaper: Boolean = false,
    trailingContent: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isExpressive = isMaterialExpressive()
    val isMaterialExpressiveLook = LocalAppLook.current == AppLook.MATERIAL_EXPRESSIVE
    val isOxygenOsLook = LocalAppLook.current == AppLook.OXYGEN_OS
    val isEyeOsLiquidGlass = LocalEyeOsLiquidGlass.current
    val isCompactDensity = LocalCompactDetailsDensity.current && !frostedGlass && !isMaterialExpressiveLook
    val resolvedShape = shape ?: RoundedCornerShape(
        when {
            frostedGlass -> 16.dp
            isOxygenOsLook -> 20.dp
            isMaterialExpressiveLook -> 18.dp
            isCompactDensity -> 18.dp
            isExpressive -> 28.dp
            else -> LocalCardCornerRadius.current
        }
    )
    val resolvedContainerColor = when {
        frostedGlass -> Color.Transparent
        else -> containerColor ?: MaterialTheme.colorScheme.surfaceContainerLow
    }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (frostedGlass) {
                    Modifier.eyeOsGlassSurface(
                        shape = resolvedShape,
                        overWallpaper = overWallpaper,
                        borderWidth = if (isEyeOsLiquidGlass) 0.75.dp else 0.dp,
                        tintColor = containerColor?.takeIf { it != Color.Transparent },
                        useLiquidGlass = isEyeOsLiquidGlass
                    )
                } else {
                    Modifier
                }
            ),
        shape = resolvedShape,
        colors = CardDefaults.cardColors(containerColor = resolvedContainerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (isCompactDensity) 14.dp else 16.dp,
                vertical = if (isCompactDensity) 10.dp else 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(if (isCompactDensity) 6.dp else 12.dp)
        ) {
            if (title != null || icon != null || trailingContent != null) {
                val cardHeaderColor = when {
                    frostedGlass -> EyeOsColors.MutedGray
                    else -> MaterialTheme.colorScheme.primary
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (isCompactDensity) 2.dp else 4.dp,
                            vertical = if (isCompactDensity) 0.dp else 4.dp
                        )
                ) {
                    if (icon != null) {
                        Icon(
                            icon, null,
                            tint = cardHeaderColor,
                            modifier = Modifier.size(if (isCompactDensity) 16.dp else 18.dp)
                        )
                        Spacer(Modifier.width(if (isCompactDensity) 6.dp else 8.dp))
                    }
                    if (title != null) {
                        Text(
                            text = title,
                            style = if (isCompactDensity) MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp)
                            else MaterialTheme.typography.labelMedium,
                            color = cardHeaderColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (trailingContent != null) {
                        Spacer(Modifier.weight(1f))
                        trailingContent()
                    }
                }
            }
            content()
        }
    }
}

// ─── Section Header ────────────────────────────────────────────────────────────

@Composable
fun rivoHeadingColor(): Color {
    val prefs = koinInject<PreferenceManager>()
    val settingsVer by prefs.settingsChanged.collectAsState()
    val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5
    val isSaturatedActive = remember(settingsVer, isDark) { prefs.isSaturatedForTheme(isDark) }
    val isBackgroundTarget = remember(settingsVer) { prefs.getSaturatedTarget() == PreferenceManager.SATURATED_TARGET_BACKGROUND }
    return if (isSaturatedActive && isBackgroundTarget) {
        if (isDark) Color.White else Color(0xFF111827)
    } else {
        MaterialTheme.colorScheme.primary
    }
}

@Composable
fun RivoSectionHeader(title: String, modifier: Modifier = Modifier) {
    val isEyeOsGlass = LocalAppLook.current == AppLook.FROSTED_EYEOS_GLASS
    Text(
        text = title,
        style = if (isEyeOsGlass) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelLarge,
        color = if (isEyeOsGlass) MaterialTheme.colorScheme.onSurface else rivoHeadingColor(),
        fontWeight = if (isEyeOsGlass) FontWeight.SemiBold else FontWeight.Bold,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = if (isEyeOsGlass) 6.dp else 4.dp)
    )
}

@Composable
fun RivoSettingsSectionTitle(title: String, modifier: Modifier = Modifier) {
    Text(
        text = com.modiprincekr.thedialer.controller.util.tr(title),
        style = MaterialTheme.typography.labelLarge,
        color = rivoHeadingColor(),
        modifier = modifier.padding(start = 12.dp, bottom = 8.dp)
    )
}

// ─── Expressive Button ─────────────────────────────────────────────────────────

@Composable
fun RivoExpressiveButton(
    onClick: () -> Unit,
    icon: ImageVector,
    label: String? = null,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    size: Dp = 64.dp,
    iconSize: Dp = 24.dp,
    modifier: Modifier = Modifier,
    iconBitmap: androidx.compose.ui.graphics.ImageBitmap? = null,
    labelSpacing: Dp = if (LocalCompactDetailsDensity.current) 4.dp else 8.dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val cornerRadius by animateDpAsState(
        targetValue = if (isPressed) (size / 4) else (size / 2.2f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "ButtonShape"
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.91f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "ButtonScale"
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Surface(
            onClick = onClick,
            modifier = Modifier.size(size).scale(scale),
            shape = RoundedCornerShape(cornerRadius),
            color = if (iconBitmap != null) Color.Transparent else containerColor,
            contentColor = contentColor,
            interactionSource = interactionSource,
            shadowElevation = 0.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (iconBitmap != null) {
                    // Real app icons already have their own background baked in — don't put
                    // another filled circle behind them, or it reads as a halo/outline. Let the
                    // icon fill almost the whole tap target instead.
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = label,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier
                            .size(size)
                            .clip(CircleShape)
                    )
                } else {
                    Icon(icon, contentDescription = label, modifier = Modifier.size(iconSize))
                }
            }
        }
        if (label != null) {
            Spacer(modifier = Modifier.height(labelSpacing))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

// ─── Stat Card ────────────────────────────────────────────────────────────────

@Composable
fun RivoStatCard(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    badgeBgColor: Color? = null,
    badgeContentColor: Color? = null
) {
    val prefs = koinInject<PreferenceManager>()
    val settingsVer by prefs.settingsChanged.collectAsState()
    val solidIcons = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_SOLID_ICONS, false) }
    val iconShape = remember(settingsVer) { prefs.getIconShape() }
    val iconAnimate = remember(settingsVer) { prefs.getIconShapeAnimate() }
    val iconSizeScale = remember(settingsVer) { prefs.getIconSizeScale() }
    val iconBgShapeScale = remember(settingsVer) { prefs.getIconBgShapeScale() }
    val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5
    val isSaturatedActive = remember(settingsVer, isDark) { prefs.isSaturatedForTheme(isDark) }
    val solidStyle = remember(settingsVer, isDark) { prefs.getSolidIconsStyle(isDark) }

    val adjustedTint = adjustIconColorForTheme(iconTint, isDark)

    val actualContainerColor = when {
        containerColor != MaterialTheme.colorScheme.surfaceContainerLow -> containerColor
        !solidIcons -> {
            if (containerColor == Color.Transparent) Color.Transparent
            else adjustedTint.copy(alpha = if (isDark) 0.18f else 0.12f)
        }
        isSaturatedActive -> {
            if (containerColor == Color.Transparent) Color.Transparent
            else MaterialTheme.colorScheme.primary
        }
        else -> containerColor
    }

    val solidIconsDynamic = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_SOLID_ICONS_DYNAMIC, false) }
    val isSaturatedSolidBrightDark = isDark && isSaturatedActive && solidIcons && solidIconsDynamic && (solidStyle == PreferenceManager.SOLID_ICONS_STYLE_BRIGHT)
    val valueTextColor = if (isSaturatedSolidBrightDark) Color.Black else if (solidIcons && solidIconsDynamic && isSaturatedActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val labelTextColor = if (isSaturatedSolidBrightDark) Color.Black.copy(alpha = 0.78f) else if (solidIcons && solidIconsDynamic && isSaturatedActive) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant

    val (computedIconBg, computedIconContent) = when {
        solidIcons -> {
            if (solidIconsDynamic) {
                if (isSaturatedActive) {
                    if (solidStyle == PreferenceManager.SOLID_ICONS_STYLE_BRIGHT) {
                        if (isDark) Color.Black to MaterialTheme.colorScheme.primary
                        else {
                            val isPrimaryBright = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.primary.toArgb()) > 0.45
                            MaterialTheme.colorScheme.onPrimary to (if (isPrimaryBright) MaterialTheme.colorScheme.primary else Color(0xFF1C1B1F))
                        }
                    } else {
                        MaterialTheme.colorScheme.onPrimary to (if (isDark) Color.White else Color(0xFF1C1B1F))
                    }
                } else if (solidStyle == PreferenceManager.SOLID_ICONS_STYLE_BRIGHT) {
                    val primary = MaterialTheme.colorScheme.primary
                    val isBright = androidx.core.graphics.ColorUtils.calculateLuminance(primary.toArgb()) > 0.45
                    primary to (if (isBright) Color(0xFF1C1B1F) else Color.White)
                } else {
                    val container = if (!isDark && isSaturatedActive) androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary, 0.30f) else MaterialTheme.colorScheme.primaryContainer
                    val isBright = androidx.core.graphics.ColorUtils.calculateLuminance(container.toArgb()) > 0.45
                    container to (if (isBright) Color(0xFF1C1B1F) else if (isDark) Color.White else MaterialTheme.colorScheme.onPrimaryContainer)
                }
            } else {
                val isBright = androidx.core.graphics.ColorUtils.calculateLuminance(adjustedTint.toArgb()) > 0.45
                adjustedTint to (if (isBright) Color(0xFF1C1B1F) else Color.White)
            }
        }
        else -> {
            // Solid icons is OFF: icon has its translucent colored background and adjusted tint
            val bgAlpha = if (isDark) 0.28f else 0.20f
            adjustedTint.copy(alpha = bgAlpha) to adjustedTint
        }
    }

    val (iconBgColor, iconContentColor) = if (badgeBgColor != null && badgeContentColor != null) {
        badgeBgColor to badgeContentColor
    } else {
        computedIconBg to computedIconContent
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = actualContainerColor,
        border = null,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            // Icon placed in the top right corner
            val badgeShapeKey = remember(iconShape, icon.name) {
                IconShapeRegistry.resolveShapeKey(iconShape, icon.name)
            }
            val badgeShape = IconShapeRegistry.resolveShape(badgeShapeKey, RoundedCornerShape(11.dp), 0.dp)
            val shouldAnimateBadge = iconAnimate && IconShapeRegistry.isExpressive(badgeShapeKey)
            val rotationAngleProvider = LocalPfpRotationAngle.current

            Surface(
                shape = badgeShape,
                color = iconBgColor,
                modifier = Modifier
                    .size(34.dp * iconBgShapeScale)
                    .align(Alignment.TopEnd)
                    .then(if (shouldAnimateBadge) Modifier.graphicsLayer { rotationZ = rotationAngleProvider() } else Modifier)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (shouldAnimateBadge) Modifier.graphicsLayer {
                                rotationZ = -rotationAngleProvider()
                                scaleX = 1.18f
                                scaleY = 1.18f
                            } else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconContentColor,
                        modifier = Modifier.size(20.dp * iconSizeScale)
                    )
                }
            }

            // Value & Label on bottom left with dynamic text scaling
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val valueStyle = when {
                    value.length > 7 -> MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    value.length > 5 -> MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    else -> MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                }
                Text(
                    text = value,
                    style = valueStyle,
                    color = valueTextColor,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = labelTextColor,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ─── Icon Color & Luminance Helper ────────────────────────────────────────────

internal fun adjustIconColorForTheme(color: Color, isDark: Boolean): Color {
    val hsl = FloatArray(3)
    androidx.core.graphics.ColorUtils.colorToHSL(color.toArgb(), hsl)
    return if (isDark) {
        val newL = hsl[2].coerceAtLeast(0.72f)
        val newS = hsl[1].coerceIn(0.65f, 1f)
        Color(androidx.core.graphics.ColorUtils.HSLToColor(floatArrayOf(hsl[0], newS, newL)))
    } else {
        val newL = hsl[2].coerceAtMost(0.42f)
        val newS = hsl[1].coerceIn(0.65f, 1f)
        Color(androidx.core.graphics.ColorUtils.HSLToColor(floatArrayOf(hsl[0], newS, newL)))
    }
}

// ─── Feature Icon & Hero (Material Expressive) ──────────────────────────────

/**
 * Feature icon in a Material 3 Expressive shape (cookie, sunny, clover, flower...)
 * with a translucent tinted fill.
 */
@Composable
fun FeatureIcon(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    backgroundAlpha: Float = 0.16f,
    shape: ExpressiveShapeHolder = featureShape(tint),
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(shape.toShape())
            .background(tint.copy(alpha = backgroundAlpha)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Hero banner at the top of settings screens: a slowly rotating Material 3 Expressive shape
 * carrying the feature icon, over a soft tinted container.
 */
@Composable
fun PetalFeatureHero(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    shape: ExpressiveShapeHolder = featureShape(tint),
) {
    val spin = rememberInfiniteTransition(label = "heroSpin")
    val angle by spin.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(32_000, easing = LinearEasing), RepeatMode.Restart),
        label = "heroAngle",
    )
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = tint.copy(alpha = 0.14f).compositeOver(MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(modifier = Modifier.size(68.dp), contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = angle }
                        .clip(shape.toShape())
                        .background(tint),
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(32.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ─── Icon Container Helper ────────────────────────────────────────────────────
/**
 * Renders a colored square or expressive-shaped icon box with translucent tinted background.
 * iconContainerColor = null → falls back to secondaryContainer theming.
 */
@Composable
fun RivoIconBox(
    icon: ImageVector?,
    iconContainerColor: Color?,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 24.dp,
    shape: androidx.compose.ui.graphics.Shape? = null,
    painter: Painter? = null,
    shapeSeed: String? = null
) {
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val iconScale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.5f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "iconScale"
    )
    val iconAlpha by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(250),
        label = "iconAlpha"
    )

    val prefs = koinInject<PreferenceManager>()
    val settingsVer by prefs.settingsChanged.collectAsState()
    val isExpressive = isMaterialExpressive()
    val isMaterialExpressiveLook = LocalAppLook.current == AppLook.MATERIAL_EXPRESSIVE
    val solidIcons = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_SOLID_ICONS, false) }
    val iconShape = remember(settingsVer) { prefs.getIconShape() }
    val iconAnimate = remember(settingsVer) { prefs.getIconShapeAnimate() }
    val iconSizeScale = remember(settingsVer) { prefs.getIconSizeScale() }
    val iconBgShapeScale = remember(settingsVer) { prefs.getIconBgShapeScale() }
    val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5
    val isSaturatedActive = remember(settingsVer, isDark) { prefs.isSaturatedForTheme(isDark) }
    val solidIconsDynamic = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_SOLID_ICONS_DYNAMIC, false) }
    val solidStyle = remember(settingsVer, isDark) { prefs.getSolidIconsStyle(isDark) }
    val themePrimary = MaterialTheme.colorScheme.primary
    val (bgColor, fgColor) = if (solidIcons) {
        if (solidIconsDynamic) {
            if (solidStyle == PreferenceManager.SOLID_ICONS_STYLE_BRIGHT) {
                val primary = MaterialTheme.colorScheme.primary
                if (isSaturatedActive && isDark) {
                    primary to Color.Black
                } else {
                    val isBright = androidx.core.graphics.ColorUtils.calculateLuminance(primary.toArgb()) > 0.45
                    primary to (if (isBright) Color(0xFF1C1B1F) else Color.White)
                }
            } else {
                val container = if (!isDark && isSaturatedActive) androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary, 0.30f) else MaterialTheme.colorScheme.primaryContainer
                val isBright = androidx.core.graphics.ColorUtils.calculateLuminance(container.toArgb()) > 0.45
                container to (if (isBright) Color(0xFF1C1B1F) else if (isDark) Color.White else MaterialTheme.colorScheme.onPrimaryContainer)
            }
        } else {
            val baseColor = iconContainerColor ?: themePrimary
            val adjusted = adjustIconColorForTheme(baseColor, isDark)
            val isBright = androidx.core.graphics.ColorUtils.calculateLuminance(adjusted.toArgb()) > 0.45
            adjusted to (if (isBright) Color(0xFF1C1B1F) else Color.White)
        }
    } else {
        val baseColor = iconContainerColor ?: themePrimary
        val adjusted = adjustIconColorForTheme(baseColor, isDark)
        adjusted.copy(alpha = if (isDark) 0.22f else 0.14f) to adjusted
    }

    val cornerRadius = (size.value * (14f / 44f)).dp
    val defaultShape = when {
        isMaterialExpressiveLook -> CircleShape
        isExpressive -> {
            val baseColor = iconContainerColor ?: MaterialTheme.colorScheme.primary
            featureShape(baseColor).toShape()
        }
        else -> RoundedCornerShape(cornerRadius)
    }
    val effectiveShapeKey = remember(iconShape, icon?.name, shapeSeed) {
        IconShapeRegistry.resolveShapeKey(iconShape, shapeSeed ?: icon?.name ?: "ghost_icon")
    }
    val resolvedShape = IconShapeRegistry.resolveShape(effectiveShapeKey, defaultShape, 0.dp)
    val shouldAnimate = iconAnimate && IconShapeRegistry.isExpressive(effectiveShapeKey)
    val rotationAngleProvider = LocalPfpRotationAngle.current

    val finalBgColor = if (isMaterialExpressiveLook && !solidIcons) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else if ((isExpressive || isMaterialExpressiveLook) && !solidIcons) {
        val baseColor = iconContainerColor ?: MaterialTheme.colorScheme.primary
        val adjusted = adjustIconColorForTheme(baseColor, isDark)
        adjusted.copy(alpha = if (isDark) 0.22f else 0.16f)
    } else {
        bgColor
    }

    val finalFgColor = if (isMaterialExpressiveLook && !solidIcons) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else if ((isExpressive || isMaterialExpressiveLook) && !solidIcons) {
        val baseColor = iconContainerColor ?: MaterialTheme.colorScheme.primary
        adjustIconColorForTheme(baseColor, isDark)
    } else {
        fgColor
    }

    val targetBoxSize = if (isMaterialExpressiveLook && size == 44.dp) 40.dp else size
    val effectiveBoxSize = targetBoxSize * iconBgShapeScale
    val effectiveIconSize = iconSize * iconSizeScale

    Surface(
        modifier = modifier
            .size(effectiveBoxSize)
            .scale(iconScale)
            .alpha(iconAlpha)
            .then(if (shouldAnimate && !isMaterialExpressiveLook) Modifier.graphicsLayer { rotationZ = rotationAngleProvider() } else Modifier),
        shape = shape ?: if (isMaterialExpressiveLook) CircleShape else resolvedShape,
        color = finalBgColor,
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (shouldAnimate && !isMaterialExpressiveLook) Modifier.graphicsLayer {
                        rotationZ = -rotationAngleProvider()
                        scaleX = 1.18f
                        scaleY = 1.18f
                    } else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            if (painter != null) {
                Icon(
                    painter = painter,
                    contentDescription = null,
                    tint = finalFgColor,
                    modifier = Modifier.size(effectiveIconSize)
                )
            } else if (icon != null) {
                Icon(
                    icon, null,
                    tint = finalFgColor,
                    modifier = Modifier.size(effectiveIconSize)
                )
            }
        }
    }
}

// ─── List Item ────────────────────────────────────────────────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RivoListItem(
    headline: String,
    supporting: String? = null,
    headlineMaxLines: Int = 1,
    leadingIcon: ImageVector? = null,
    leadingPainter: Painter? = null,
    iconContainerColor: Color? = null,
    trailingIcon: ImageVector? = null,
    trailingIconTint: Color? = null,
    trailingIconContainerColor: Color? = null,
    trailingText: String? = null,
    trailingTextColor: Color? = null,
    trailingSubText: String? = null,
    trailingSubTextColor: Color? = null,
    trailingStartContent: (@Composable () -> Unit)? = null,
    headlineStartContent: (@Composable () -> Unit)? = null,
    supportingStartContent: (@Composable () -> Unit)? = null,
    headlineEndContent: (@Composable () -> Unit)? = null,
    supportingEndContent: (@Composable () -> Unit)? = null,
    avatarName: String? = null,
    avatarForcePersonIcon: Boolean = false,
    photoUri: String? = null,
    avatarObeySolidIcons: Boolean = true,
    customAvatar: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
    onAvatarClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    isMenuOpen: Boolean = false,
    /** Tighter vertical padding for lists of many short, similar rows (e.g. a contact's several
     *  phone numbers) where the default spacing wastes space. */
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isMaterialExpressiveListItem = LocalAppLook.current == AppLook.MATERIAL_EXPRESSIVE
    val isExpressive = isMaterialExpressive()
    val scale by animateFloatAsState(
        targetValue = if (isMenuOpen) 0.97f else if (isPressed) (if (isMaterialExpressiveListItem) 0.985f else if (isExpressive) 0.96f else 0.95f) else 1f,
        animationSpec = spring(stiffness = if (isExpressive || isMaterialExpressiveListItem) Spring.StiffnessMediumLow else Spring.StiffnessLow, dampingRatio = if (isMaterialExpressiveListItem) 0.84f else Spring.DampingRatioMediumBouncy),
        label = "ListItemScale"
    )

    var avatarCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var rowCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val recordAvatarClick: () -> Unit = {
        avatarCoords?.let { coords ->
            val center = coords.boundsInRoot().center
            val rootSize = coords.findRootCoordinates().size
            com.modiprincekr.thedialer.view.theme.SettingsClickTracker.recordTap(
                center.x, center.y, rootSize.width.toFloat(), rootSize.height.toFloat()
            )
        } ?: rowCoords?.let { coords ->
            val bounds = coords.boundsInRoot()
            val rootSize = coords.findRootCoordinates().size
            com.modiprincekr.thedialer.view.theme.SettingsClickTracker.recordTap(
                bounds.left + 36f, bounds.center.y, rootSize.width.toFloat(), rootSize.height.toFloat()
            )
        } ?: com.modiprincekr.thedialer.view.theme.SettingsClickTracker.recordNormalized(0.12f, 0.5f)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleState by lifecycleOwner.lifecycle.currentStateFlow.collectAsState()
    val isInteractive = lifecycleState.isAtLeast(Lifecycle.State.STARTED)
    val isCompactDensity = LocalCompactDetailsDensity.current
    var lastClickTime by remember { mutableLongStateOf(0L) }
    val itemCornerRadius = if (isExpressive) 20.dp else (LocalCardCornerRadius.current.value.coerceAtLeast(0f) * (16f / 28f)).dp

    Surface(
        color = Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { coords -> rowCoords = coords }
                .clip(RoundedCornerShape(itemCornerRadius))
                .then(
                    if (isInteractive) {
                        Modifier
                            .combinedClickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = {
                                    val now = android.os.SystemClock.uptimeMillis()
                                    if (now - lastClickTime < 400L) return@combinedClickable
                                    lastClickTime = now
                                    recordAvatarClick()
                                    if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                                        performAppHaptic(
                                            context,
                                            prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                                            prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
                                        )
                                    }
                                    onClick()
                                },
                                onLongClick = onLongClick
                            )
                            .pointerInput(onLongClick) {
                                if (onLongClick != null) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                                                onLongClick()
                                            }
                                        }
                                    }
                                }
                            }
                    } else Modifier
                )
                .padding(
                    horizontal = if (isCompactDensity) 8.dp else 12.dp,
                    vertical = if (isCompactDensity) (if (compact) 5.dp else 6.dp) else (if (compact) 6.dp else 14.dp)
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (customAvatar != null) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .onGloballyPositioned { coords -> avatarCoords = coords }
                        .then(
                            if (onAvatarClick != null)
                                Modifier
                                    .combinedClickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = {
                                            recordAvatarClick()
                                            onAvatarClick()
                                        }
                                    )
                            else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    customAvatar()
                }
                Spacer(modifier = Modifier.width(16.dp))
            } else if (avatarName != null || photoUri != null) {
                RivoAvatar(
                    name = avatarName ?: "",
                    photoUri = photoUri,
                    forcePersonIcon = avatarForcePersonIcon,
                    obeySolidIcons = avatarObeySolidIcons,
                    size = 48.dp,
                    modifier = Modifier
                        .size(48.dp)
                        .onGloballyPositioned { coords -> avatarCoords = coords }
                        .then(
                            if (onAvatarClick != null)
                                Modifier
                                    .combinedClickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = {
                                            recordAvatarClick()
                                            onAvatarClick()
                                        }
                                    )
                            else Modifier
                        )
                )
                Spacer(modifier = Modifier.width(16.dp))
            } else if (leadingPainter != null || leadingIcon != null) {
                RivoIconBox(
                    icon = leadingIcon,
                    painter = leadingPainter,
                    shapeSeed = headline,
                    iconContainerColor = iconContainerColor,
                    size = if (isCompactDensity) 36.dp else 44.dp,
                    iconSize = if (isCompactDensity) 18.dp else 24.dp
                )
                Spacer(modifier = Modifier.width(if (isCompactDensity) 12.dp else 16.dp))
            }

            val displayHeadline = com.modiprincekr.thedialer.controller.util.tr(headline)
            val displaySupporting = supporting?.let { com.modiprincekr.thedialer.controller.util.tr(it) }

            Column(modifier = Modifier.weight(1f)) {
                if (headlineStartContent != null || headlineEndContent != null) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        headlineStartContent?.let {
                            it()
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = displayHeadline,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = headlineMaxLines,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        headlineEndContent?.let {
                            Spacer(modifier = Modifier.width(6.dp))
                            it()
                        }
                    }
                } else {
                    Text(
                        text = displayHeadline,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = headlineMaxLines,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!displaySupporting.isNullOrBlank()) {
                    if (supportingStartContent != null || supportingEndContent != null) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            supportingStartContent?.let {
                                it()
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = displaySupporting,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = if (isMaterialExpressiveListItem) 2 else 1,
                                softWrap = isMaterialExpressiveListItem,
                                overflow = if (isMaterialExpressiveListItem) TextOverflow.Ellipsis else TextOverflow.Clip,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .then(
                                        if (isMaterialExpressiveListItem) Modifier
                                        else Modifier.basicMarquee(
                                            iterations = Int.MAX_VALUE,
                                            repeatDelayMillis = 1200,
                                            velocity = 36.dp
                                        )
                                    )
                            )
                            supportingEndContent?.let {
                                Spacer(modifier = Modifier.width(6.dp))
                                it()
                            }
                        }
                    } else {
                        Text(
                            text = displaySupporting,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = if (isMaterialExpressiveListItem) 2 else 1,
                            softWrap = isMaterialExpressiveListItem,
                            overflow = if (isMaterialExpressiveListItem) TextOverflow.Ellipsis else TextOverflow.Clip,
                            modifier = if (isMaterialExpressiveListItem) {
                                Modifier
                            } else {
                                Modifier.basicMarquee(
                                    iterations = Int.MAX_VALUE,
                                    repeatDelayMillis = 1200,
                                    velocity = 36.dp
                                )
                            }
                        )
                    }
                }
            }

            if (trailingStartContent != null) {
                trailingStartContent()
                Spacer(modifier = Modifier.width(8.dp))
            }

            if (trailingText != null || trailingSubText != null) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    if (trailingText != null) {
                        Text(
                            text = trailingText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = trailingTextColor ?: MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (trailingSubText != null) {
                        Text(
                            text = trailingSubText,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.sp,
                            color = trailingSubTextColor ?: MaterialTheme.colorScheme.error.copy(alpha = 0.9f),
                            fontWeight = FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            val effectiveTrailingIcon = trailingIcon ?: if (
                LocalAppLook.current == AppLook.OXYGEN_OS &&
                leadingIcon != null &&
                avatarName == null &&
                customAvatar == null &&
                trailingStartContent == null &&
                trailingText == null
            ) Icons.Default.ChevronRight else null

            if (effectiveTrailingIcon != null) {
                val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                val shouldMirror = isRtl && (
                    effectiveTrailingIcon == Icons.Default.ChevronRight ||
                    effectiveTrailingIcon == Icons.Outlined.ChevronRight ||
                    effectiveTrailingIcon == Icons.Default.ArrowForward ||
                    effectiveTrailingIcon == Icons.Default.KeyboardArrowRight
                )
                val mirrorModifier = if (shouldMirror) Modifier.graphicsLayer { scaleX = -1f } else Modifier
                if (trailingIconContainerColor != null) {
                    Surface(
                        shape = CircleShape,
                        color = trailingIconContainerColor,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                effectiveTrailingIcon, null,
                                tint = trailingIconTint ?: MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp).then(mirrorModifier)
                            )
                        }
                    }
                } else {
                    Icon(
                        effectiveTrailingIcon, null,
                        tint = trailingIconTint ?: MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp).then(mirrorModifier)
                    )
                }
            }
        }
    }
}

// ─── Switch List Item ─────────────────────────────────────────────────────────

@Composable
fun RivoSwitchListItem(
    headline: String,
    supporting: String? = null,
    leadingIcon: ImageVector? = null,
    iconContainerColor: Color? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onArrowClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    val settingsVersion by prefs.settingsChanged.collectAsState()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.98f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "SwitchItemScale"
    )

    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleState by lifecycleOwner.lifecycle.currentStateFlow.collectAsState()
    val isInteractive = lifecycleState.isAtLeast(Lifecycle.State.STARTED)

    Surface(
        color = Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .then(if (!enabled) Modifier.alpha(0.38f) else Modifier)
            .then(
                if (isInteractive) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        enabled = enabled,
                        onClick = {
                            if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                                performAppHaptic(
                                    context,
                                    prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                                    prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
                                )
                            }
                            onCheckedChange(!checked)
                        }
                    )
                } else Modifier
            ),
        shape = RoundedCornerShape((LocalCardCornerRadius.current.value.coerceAtLeast(0f) * (16f / 28f)).dp),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                RivoIconBox(
                    icon = leadingIcon,
                    iconContainerColor = iconContainerColor
                )
                Spacer(modifier = Modifier.width(16.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (supporting != null) {
                    Text(
                        text = supporting,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5
            val isSaturatedActive = remember(settingsVersion, isDark) { prefs.isSaturatedForTheme(isDark) }
            val solidIcons = remember(settingsVersion) { prefs.getBoolean(PreferenceManager.KEY_SOLID_ICONS, false) }
            val solidStyle = remember(settingsVersion, isDark) { prefs.getSolidIconsStyle(isDark) }
            val isSaturatedSolidBrightDark = isDark && isSaturatedActive && solidIcons && (solidStyle == PreferenceManager.SOLID_ICONS_STYLE_BRIGHT)
            val isTrackBright = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.primary.toArgb()) > 0.40
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Switch(
                    checked = checked && enabled,
                    onCheckedChange = {
                        if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                            performAppHaptic(
                                context,
                                prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                                prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
                            )
                        }
                        onCheckedChange(it)
                    },
                    enabled = enabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = if (isSaturatedSolidBrightDark) Color.Black else if (isTrackBright) Color(0xFF1C1B1F) else Color.White,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                        checkedBorderColor = Color.Transparent,
                        uncheckedThumbColor = if (isDark) Color(0xFFB0B0B5) else Color(0xFF6B7280),
                        uncheckedTrackColor = if (isDark) Color(0xFF2C2C2E) else Color(0xFFE5E7EB),
                        uncheckedBorderColor = if (isDark) Color(0xFF48484A) else Color(0xFF9CA3AF)
                    )
                )

                if (onArrowClick != null) {
                    FilledTonalIconButton(
                        onClick = {
                            if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                                performAppHaptic(
                                    context,
                                    prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                                    prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
                                )
                            }
                            onArrowClick()
                        },
                        enabled = enabled,
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Configure",
                            tint = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

// ─── Checkbox List Item ──────────────────────────────────────────────────────

@Composable
fun RivoCheckboxListItem(
    headline: String,
    supporting: String? = null,
    leadingIcon: ImageVector? = null,
    iconContainerColor: Color? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    val settingsVersion by prefs.settingsChanged.collectAsState()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "CheckboxItemScale"
    )

    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleState by lifecycleOwner.lifecycle.currentStateFlow.collectAsState()
    val isInteractive = lifecycleState.isAtLeast(Lifecycle.State.STARTED)

    Surface(
        color = Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .then(
                if (isInteractive) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = {
                            if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                                performAppHaptic(
                                    context,
                                    prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                                    prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
                                )
                            }
                            onCheckedChange(!checked)
                        }
                    )
                } else Modifier
            ),
        shape = RoundedCornerShape((LocalCardCornerRadius.current.value.coerceAtLeast(0f) * (16f / 28f)).dp),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                RivoIconBox(
                    icon = leadingIcon,
                    iconContainerColor = iconContainerColor
                )
                Spacer(modifier = Modifier.width(16.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (supporting != null) {
                    Text(
                        text = supporting,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5
            val isSaturatedActive = remember(settingsVersion, isDark) { prefs.isSaturatedForTheme(isDark) }
            val solidIcons = remember(settingsVersion) { prefs.getBoolean(PreferenceManager.KEY_SOLID_ICONS, false) }
            val solidStyle = remember(settingsVersion, isDark) { prefs.getSolidIconsStyle(isDark) }
            val isSaturatedSolidBrightDark = isDark && isSaturatedActive && solidIcons && (solidStyle == PreferenceManager.SOLID_ICONS_STYLE_BRIGHT)
            val isTrackBright = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.primary.toArgb()) > 0.40
            Checkbox(
                checked = checked,
                onCheckedChange = {
                    if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                        performAppHaptic(
                            context,
                            prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                            prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
                        )
                    }
                    onCheckedChange(it)
                },
                colors = CheckboxDefaults.colors(
                    checkedColor = MaterialTheme.colorScheme.primary,
                    checkmarkColor = if (isSaturatedSolidBrightDark) Color.Black else if (isTrackBright) Color(0xFF1C1B1F) else Color.White,
                    uncheckedColor = MaterialTheme.colorScheme.outline
                )
            )
        }
    }
}

// ─── Scroll Animated Item ─────────────────────────────────────────────────────

val LocalScrollDirectionIsDown = compositionLocalOf { true }

/**
 * Tracks live scroll direction for any [LazyListState] so items entering the viewport
 * can animate smoothly in the direction of scroll (true = scrolling down, false = up).
 */
@Composable
fun rememberIsScrollingDown(listState: LazyListState): Boolean {
    var isScrollingDown by remember(listState) { mutableStateOf(true) }
    LaunchedEffect(listState) {
        var prevIndex = listState.firstVisibleItemIndex
        var prevOffset = listState.firstVisibleItemScrollOffset
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { (index, offset) ->
                if (index != prevIndex) {
                    isScrollingDown = index > prevIndex
                    prevIndex = index
                    prevOffset = offset
                } else if (offset != prevOffset) {
                    isScrollingDown = offset > prevOffset
                    prevOffset = offset
                }
            }
    }
    return isScrollingDown
}

/**
 * Wraps a list item with a directional 3D flip + vertical slide + fade-in entrance
 * animation, controlled by the scroll animation preference. Uses a flat
 * [Modifier.graphicsLayer] (Android 17 HWUI safe).
 */
@Composable
fun RivoScrollAnimatedItem(
    delayMs: Long = 0L,
    enabled: Boolean? = null,
    isScrollingDown: Boolean? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val prefs = koinInject<PreferenceManager>()
    val settingsVersion by prefs.settingsChanged.collectAsState()
    val scrollAnimEnabled = enabled ?: remember(settingsVersion) {
        prefs.getBoolean(PreferenceManager.KEY_SCROLL_ANIMATION, true)
    }
    val animSpeed = remember(settingsVersion) { prefs.getAnimationSpeed().coerceAtLeast(0.1f) }
    val scrollingDown = isScrollingDown ?: LocalScrollDirectionIsDown.current

    if (scrollAnimEnabled) {
        val progressAnim = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            if (delayMs > 0L) kotlinx.coroutines.delay((delayMs / animSpeed).toLong().coerceAtMost(250L))
            val durationMs = (260f / animSpeed).toInt().coerceIn(80, 700)
            progressAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMs, easing = androidx.compose.animation.core.FastOutSlowInEasing)
            )
        }
        Box(
            modifier = modifier.graphicsLayer {
                val p = progressAnim.value
                val dirSign = if (scrollingDown) 1f else -1f
                alpha = p
                translationY = (1f - p) * (26.dp.toPx() * dirSign)
                rotationX = (1f - p) * (-10f * dirSign)
                cameraDistance = 12f * density
            }
        ) {
            content()
        }
    } else {
        Box(modifier = modifier) { content() }
    }
}

// ─── Rivo Dropdown Menu ───────────────────────────────────────────────────────

/**
 * Styled context menu that matches The Dialer's card-based design.
 * Uses a Popup so the menu is statically positioned without jumping on finger release.
 * The shadow is rendered by Compose's draw.shadow (not the window elevation)
 * so it clips correctly to the rounded shape on all API levels.
 */
@Composable
fun RivoDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val prefs = koinInject<PreferenceManager>()
    val settingsVer by prefs.settingsChanged.collectAsState()
    var showContent by remember { mutableStateOf(false) }

    LaunchedEffect(expanded) {
        if (expanded) showContent = true
    }

    if (showContent) {
        Dialog(
            onDismissRequest = onDismissRequest,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            com.modiprincekr.thedialer.view.theme.ProvideScaledDensity(prefs) {
                val predictiveBackEnabled = remember(settingsVer) {
                    prefs.getBoolean(PreferenceManager.KEY_PREDICTIVE_BACK_GESTURE, true)
                }
                val backScale = remember { Animatable(1f) }
                val backAlpha = remember { Animatable(1f) }

                PredictiveBackHandler(enabled = expanded && predictiveBackEnabled) { progressFlow ->
                    try {
                        progressFlow.collect { backEvent ->
                            val p = backEvent.progress
                            backScale.snapTo(1f - p * 0.28f)
                            backAlpha.snapTo(1f - p * 0.45f)
                        }
                        onDismissRequest()
                    } catch (e: CancellationException) {
                        backScale.animateTo(1f, spring(stiffness = Spring.StiffnessMediumLow))
                        backAlpha.animateTo(1f, spring(stiffness = Spring.StiffnessMediumLow))
                    }
                }

                val dimAlpha by animateFloatAsState(
                    targetValue = if (expanded) 0.45f else 0f,
                    animationSpec = tween(320),
                    label = "dimAlpha",
                    finishedListener = { if (!expanded) showContent = false }
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = dimAlpha * backAlpha.value))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismissRequest
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedVisibility(
                        visible = expanded,
                        enter = scaleIn(
                            animationSpec = spring(
                                stiffness = Spring.StiffnessLow,
                                dampingRatio = Spring.DampingRatioMediumBouncy
                            ),
                            initialScale = 0.75f,
                            transformOrigin = TransformOrigin(0.5f, 0.5f)
                        ) + fadeIn(tween(280)),
                        exit = scaleOut(
                            animationSpec = tween(220, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                            targetScale = 0.85f,
                            transformOrigin = TransformOrigin(0.5f, 0.5f)
                        ) + fadeOut(tween(200))
                    ) {
                        val menuShape = RoundedCornerShape(35.dp)
                        val globalBackdrop = LocalLiquidGlassBackdrop.current
                        val dropdownBlurState = rememberElementLiquidBlurState(
                            lgKey = PreferenceManager.KEY_LG_DROPDOWN_MENU,
                            blurKey = PreferenceManager.KEY_BLUR_DROPDOWN_MENU,
                            backdrop = globalBackdrop
                        )
                        val useLgDropdown = dropdownBlurState.useLiquidGlass
                        val useBlurDropdown = dropdownBlurState.useBlur
                        val isDropdownFeatureOn = dropdownBlurState.isFeatureToggledOn
                        val isEyeOsGlassMenu = LocalAppLook.current == AppLook.FROSTED_EYEOS_GLASS
                        val isOxygenOsMenu = LocalAppLook.current == AppLook.OXYGEN_OS
                        val useFallbackGlassMenu = isDropdownFeatureOn && (isOxygenOsMenu || isEyeOsGlassMenu)
                        val solidMenuColor = when {
                            useFallbackGlassMenu -> Color.Transparent
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        }

                        Box(
                            modifier = Modifier
                                .width(260.dp)
                                .then(modifier)
                                .scale(backScale.value)
                                .alpha(backAlpha.value)
                                .then(
                                    if (useLgDropdown || useFallbackGlassMenu) Modifier
                                    else Modifier.shadow(
                                        elevation = 16.dp,
                                        shape = RoundedCornerShape(24.dp),
                                        spotColor = Color.Black.copy(alpha = 0.28f),
                                        ambientColor = Color.Black.copy(alpha = 0.12f)
                                    )
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {}
                                )
                        ) {
                            val dropdownShape = when {
                                useLgDropdown -> menuShape
                                isOxygenOsMenu -> RoundedCornerShape(22.dp)
                                else -> RoundedCornerShape(24.dp)
                            }
                            if (useLgDropdown) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .applyElementLiquidBlur(
                                            state = dropdownBlurState,
                                            shape = menuShape,
                                            highlight = { Highlight.Plain },
                                            shadow = { com.modiprincekr.thedialer.liquidglass.shadow.Shadow.Default }
                                        ),
                                    shape = menuShape,
                                    color = Color.Black.copy(alpha = 0.25f),
                                    tonalElevation = 0.dp
                                ) {
                                    Column(modifier = Modifier.padding(vertical = 8.dp)) { content() }
                                }
                            } else if (useBlurDropdown) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .applyElementLiquidBlur(
                                            state = dropdownBlurState,
                                            shape = dropdownShape,
                                            highlight = { Highlight.Default },
                                            shadow = { com.modiprincekr.thedialer.liquidglass.shadow.Shadow.Default }
                                        ),
                                    shape = dropdownShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.35f),
                                    tonalElevation = 0.dp
                                ) {
                                    Column(modifier = Modifier.padding(vertical = 8.dp)) { content() }
                                }
                            } else {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (useFallbackGlassMenu) Modifier.oxygenGlass(
                                                shape = dropdownShape,
                                                elevated = true,
                                                useGlass = true
                                            ) else Modifier
                                        ),
                                    shape = dropdownShape,
                                    color = solidMenuColor,
                                    tonalElevation = 0.dp
                                ) {
                                    Column(modifier = Modifier.padding(vertical = 8.dp)) { content() }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * A single styled item for [RivoDropdownMenu].
 * Icons are rendered inside a tinted rounded box matching the app's icon containers.
 * Supports destructive (error-coloured) styling.
 */
@Composable
fun RivoDropdownMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconBitmap: androidx.compose.ui.graphics.ImageBitmap? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    isDestructive: Boolean = false,
    maxLines: Int = 1,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val prefs2 = koinInject<PreferenceManager>()
    val settingsVer2 by prefs2.settingsChanged.collectAsState()
    val dropdownBlurState2 = rememberElementLiquidBlurState(
        lgKey = PreferenceManager.KEY_LG_DROPDOWN_MENU,
        blurKey = PreferenceManager.KEY_BLUR_DROPDOWN_MENU
    )
    val useLgDropdown2 = dropdownBlurState2.useLiquidGlass

    // Text color: white only when liquid glass dropdown is active
    val textColor  = when {
        isDestructive -> MaterialTheme.colorScheme.error
        useLgDropdown2 -> Color.White
        else -> MaterialTheme.colorScheme.onSurface
    }
    val tintColor  = if (isDestructive) MaterialTheme.colorScheme.error else iconTint
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "rMenuItemScale"
    )

    Surface(
        onClick = onClick,
        color = Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        shape = RoundedCornerShape(12.dp),
        interactionSource = interactionSource
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (icon != null || iconBitmap != null) {
                val solidIcons = remember(settingsVer2) { prefs2.getBoolean(PreferenceManager.KEY_SOLID_ICONS, false) }
                val solidIconsDynamic = remember(settingsVer2) { prefs2.getBoolean(PreferenceManager.KEY_SOLID_ICONS_DYNAMIC, false) }
                val iconShape = remember(settingsVer2) { prefs2.getIconShape() }
                val solidMode = solidIcons || useLgDropdown2
                val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5
                val isSaturatedActive = remember(settingsVer2, isDark) { prefs2.isSaturatedForTheme(isDark) }
                val solidStyle = remember(settingsVer2, isDark) { prefs2.getSolidIconsStyle(isDark) }

                val (iconBgColor, iconTintColor) = when {
                    solidMode && isDestructive -> {
                        if (isDark) {
                            Color(0xFFE57373) to Color(0xFF1C1B1F)
                        } else {
                            Color(0xFFD32F2F) to Color.White
                        }
                    }
                    solidMode -> {
                        if (solidIconsDynamic) {
                            if (solidStyle == PreferenceManager.SOLID_ICONS_STYLE_BRIGHT) {
                                val primary = MaterialTheme.colorScheme.primary
                                if (isSaturatedActive && isDark) {
                                    primary to Color.Black
                                } else {
                                    val isBright = androidx.core.graphics.ColorUtils.calculateLuminance(primary.toArgb()) > 0.45
                                    primary to (if (isBright) Color(0xFF1C1B1F) else Color.White)
                                }
                            } else {
                                val container = if (!isDark && isSaturatedActive) androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary, 0.30f) else MaterialTheme.colorScheme.primaryContainer
                                val isBright = androidx.core.graphics.ColorUtils.calculateLuminance(container.toArgb()) > 0.45
                                container to (if (isBright) Color(0xFF1C1B1F) else if (isDark) Color.White else MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        } else {
                            val baseColor = adjustIconColorForTheme(tintColor, isDark)
                            val isBright = androidx.core.graphics.ColorUtils.calculateLuminance(baseColor.toArgb()) > 0.45
                            baseColor to (if (isBright) Color(0xFF1C1B1F) else Color.White)
                        }
                    }
                    isDestructive -> {
                        val adjusted = adjustIconColorForTheme(Color(0xFFD32F2F), isDark)
                        adjusted.copy(alpha = if (isDark) 0.22f else 0.14f) to adjusted
                    }
                    else -> {
                        val adjusted = adjustIconColorForTheme(tintColor, isDark)
                        adjusted.copy(alpha = if (isDark) 0.22f else 0.14f) to adjusted
                    }
                }

                val iconSizeScale = remember(settingsVer2) { prefs2.getIconSizeScale() }
                val iconBgShapeScale = remember(settingsVer2) { prefs2.getIconBgShapeScale() }
                val iconAnimate = remember(settingsVer2) { prefs2.getIconShapeAnimate() }
                val effectiveShapeKey = remember(iconShape, icon?.name ?: text) {
                    IconShapeRegistry.resolveShapeKey(iconShape, icon?.name ?: text)
                }
                val resolvedShape = IconShapeRegistry.resolveShape(effectiveShapeKey, RoundedCornerShape(11.dp), 0.dp)
                val shouldAnimate = iconAnimate && IconShapeRegistry.isExpressive(effectiveShapeKey)
                val rotationAngleProvider = LocalPfpRotationAngle.current

                val effectiveBoxSize = 36.dp * iconBgShapeScale
                val effectiveIconSize = 22.dp * iconSizeScale
                val effectiveBitmapSize = 28.dp * iconSizeScale

                Surface(
                    shape = resolvedShape,
                    color = if (iconBitmap != null) Color.Transparent else iconBgColor,
                    modifier = Modifier
                        .size(effectiveBoxSize)
                        .then(if (shouldAnimate) Modifier.graphicsLayer { rotationZ = rotationAngleProvider() } else Modifier)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (shouldAnimate) Modifier.graphicsLayer {
                                    rotationZ = -rotationAngleProvider()
                                    scaleX = 1.18f
                                    scaleY = 1.18f
                                } else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (iconBitmap != null) {
                            androidx.compose.foundation.Image(
                                bitmap = iconBitmap,
                                contentDescription = null,
                                modifier = Modifier.size(effectiveBitmapSize)
                            )
                        } else if (icon != null) {
                            Icon(
                                imageVector        = icon,
                                contentDescription = null,
                                tint               = iconTintColor,
                                modifier           = Modifier.size(effectiveIconSize)
                            )
                        }
                    }
                }
            }
            Text(
                text       = text,
                style      = MaterialTheme.typography.bodyLarge,
                color      = textColor,
                fontWeight = FontWeight.Medium,
                maxLines   = maxLines,
                overflow   = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            if (trailingContent != null) {
                Spacer(modifier = Modifier.weight(1f))
                trailingContent()
            }
        }
    }
}

/**
 * A FAB that optionally shows a background-only blur effect (frosted glass).
 * When [useBlur] is true and API >= 31, a blurred background layer is drawn
 * behind the content so the icon remains sharp and fully readable.
 */
@Composable
fun RivoBlurFab(
    onClick: () -> Unit,
    shape: androidx.compose.foundation.shape.RoundedCornerShape,
    useBlur: Boolean,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    if (useBlur) {
        FloatingActionButton(
            onClick = onClick,
            containerColor = containerColor,
            contentColor = contentColor,
            shape = shape,
            elevation = FloatingActionButtonDefaults.elevation(0.dp),
            modifier = modifier
        ) { content() }
    } else {
        FloatingActionButton(
            onClick = onClick,
            containerColor = containerColor,
            contentColor = contentColor,
            shape = shape,
            elevation = FloatingActionButtonDefaults.elevation(0.dp),
            modifier = modifier
        ) { content() }
    }
}

/**
 * Expressive slider that seamlessly delegates to [FancyExpressiveSlider] when
 * Material Expressive is selected, or standard Material [Slider] when in Material You mode.
 */
@Composable
fun RivoExpressiveSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    displayValue: String? = null
) {
    if (com.modiprincekr.thedialer.view.theme.isMaterialExpressive()) {
        com.modiprincekr.thedialer.view.theme.expressive.FancyExpressiveSlider(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            valueRange = valueRange,
            displayValue = displayValue
        )
    } else {
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = modifier
        )
    }
}

// ─── Collapsible Accordion Cards ──────────────────────────────────────────────

@Composable
fun RivoCollapsibleCard(
    title: String,
    summary: String,
    icon: ImageVector,
    iconContainerColor: Color? = null,
    modifier: Modifier = Modifier,
    onReset: (() -> Unit)? = null,
    resetContentDescription: String = "Reset",
    initiallyExpanded: Boolean = false,
    wrapInCard: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 380f),
        label = "CollapsibleCardChevron"
    )
    val toggleExpand: () -> Unit = {
        if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
            performAppHaptic(
                context,
                prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
            )
        }
        expanded = !expanded
    }
    val innerContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = toggleExpand)
            ) {
                RivoIconBox(
                    icon = icon,
                    iconContainerColor = iconContainerColor
                )
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = com.modiprincekr.thedialer.controller.util.tr(title),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (summary.isNotBlank()) {
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                            modifier = Modifier.basicMarquee(
                                iterations = Int.MAX_VALUE,
                                repeatDelayMillis = 1200,
                                velocity = 36.dp
                            )
                        )
                    }
                }
                if (onReset != null) {
                    Spacer(Modifier.width(8.dp))
                    FilledTonalIconButton(
                        onClick = {
                            if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
                                performAppHaptic(
                                    context,
                                    prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                                    prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
                                )
                            }
                            onReset()
                        },
                        modifier = Modifier.size(30.dp),
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = resetContentDescription,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(Modifier.width(4.dp))
                IconButton(
                    onClick = toggleExpand,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(22.dp)
                            .rotate(chevronRotation)
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(animationSpec = spring(dampingRatio = 0.85f, stiffness = 380f)) + fadeIn(),
                exit = shrinkVertically(animationSpec = spring(dampingRatio = 0.85f, stiffness = 380f)) + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp),
                    content = content
                )
            }
        }
    }

    if (wrapInCard) {
        RivoExpressiveCard(modifier = modifier) {
            innerContent()
        }
    } else {
        Column(modifier = modifier.fillMaxWidth()) {
            innerContent()
        }
    }
}

@Composable
fun RivoCollapsibleSwitchItem(
    headline: String,
    supporting: String? = null,
    leadingIcon: ImageVector? = null,
    iconContainerColor: Color? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    initiallyExpanded: Boolean = false,
    subContent: (@Composable ColumnScope.() -> Unit)? = null
) {
    val context = LocalContext.current
    val prefs = koinInject<PreferenceManager>()
    val settingsVersion by prefs.settingsChanged.collectAsState()
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 380f),
        label = "CollapsibleSwitchChevron"
    )
    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleState by lifecycleOwner.lifecycle.currentStateFlow.collectAsState()
    val isInteractive = lifecycleState.isAtLeast(Lifecycle.State.STARTED)

    val triggerHaptic: () -> Unit = {
        if (prefs.getBoolean(PreferenceManager.KEY_APP_HAPTICS, true)) {
            performAppHaptic(
                context,
                prefs.getString(PreferenceManager.KEY_APP_HAPTICS_STRENGTH, "light") ?: "light",
                prefs.getFloat(PreferenceManager.KEY_HAPTICS_CUSTOM_INTENSITY, 0.5f)
            )
        }
    }

    val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5
    val isSaturatedActive = remember(settingsVersion, isDark) { prefs.isSaturatedForTheme(isDark) }
    val solidIcons = remember(settingsVersion) { prefs.getBoolean(PreferenceManager.KEY_SOLID_ICONS, false) }
    val solidStyle = remember(settingsVersion, isDark) { prefs.getSolidIconsStyle(isDark) }
    val isSaturatedSolidBrightDark = isDark && isSaturatedActive && solidIcons && (solidStyle == PreferenceManager.SOLID_ICONS_STYLE_BRIGHT)
    val isTrackBright = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.primary.toArgb()) > 0.40

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (!enabled) Modifier.alpha(0.38f) else Modifier)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape((LocalCardCornerRadius.current.value.coerceAtLeast(0f) * (16f / 28f)).dp))
                .then(
                    if (isInteractive && subContent != null) {
                        Modifier.clickable {
                            triggerHaptic()
                            expanded = !expanded
                        }
                    } else if (isInteractive && enabled) {
                        Modifier.clickable {
                            triggerHaptic()
                            onCheckedChange(!checked)
                        }
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                RivoIconBox(
                    icon = leadingIcon,
                    iconContainerColor = iconContainerColor
                )
                Spacer(modifier = Modifier.width(16.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = com.modiprincekr.thedialer.controller.util.tr(headline),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!supporting.isNullOrBlank()) {
                    Text(
                        text = com.modiprincekr.thedialer.controller.util.tr(supporting),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier.basicMarquee(
                            iterations = Int.MAX_VALUE,
                            repeatDelayMillis = 1200,
                            velocity = 36.dp
                        )
                    )
                }
            }

            if (subContent != null) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse options" else "Expand options",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(20.dp)
                        .rotate(chevronRotation)
                )
            }

            Switch(
                checked = checked && enabled,
                onCheckedChange = {
                    triggerHaptic()
                    onCheckedChange(it)
                },
                enabled = enabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = if (isSaturatedSolidBrightDark) Color.Black else if (isTrackBright) Color(0xFF1C1B1F) else Color.White,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    checkedBorderColor = Color.Transparent,
                    uncheckedThumbColor = if (isDark) Color(0xFFB0B0B5) else Color(0xFF6B7280),
                    uncheckedTrackColor = if (isDark) Color(0xFF2C2C2E) else Color(0xFFE5E7EB),
                    uncheckedBorderColor = if (isDark) Color(0xFF48484A) else Color(0xFF9CA3AF)
                )
            )
        }

        AnimatedVisibility(
            visible = expanded && subContent != null,
            enter = expandVertically(animationSpec = spring(dampingRatio = 0.85f, stiffness = 380f)) + fadeIn(),
            exit = shrinkVertically(animationSpec = spring(dampingRatio = 0.85f, stiffness = 380f)) + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
            ) {
                subContent?.invoke(this)
            }
        }
    }
}
