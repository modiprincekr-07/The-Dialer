package com.modiprincekr.thedialer.view.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils

/**
 * Top-level App Look selector controlling the visual skin layered over The Dialer.
 * [THE_DIALER] preserves the original UI 100% unchanged; [FROSTED_EYEOS_GLASS] applies an
 * iOS-inspired translucent frosted glass presentation skin while keeping every engine and feature intact.
 */
enum class AppLook(val id: String, val title: String, val subtitle: String) {
    THE_DIALER("the_dialer", "The-Dialer", "Original expressive Material You interface"),
    FROSTED_EYEOS_GLASS("frosted_eyeos_glass", "Frosted EyeOS Glass", "Translucent frosted glass & iOS-inspired layout");

    companion object {
        fun fromId(id: String?): AppLook =
            entries.firstOrNull { it.id == id } ?: THE_DIALER
    }
}

enum class EyeOsTabBarSurface(val id: String, val label: String) {
    GLASS("glass", "Glass"),
    NORMAL("normal", "Normal");

    companion object {
        fun fromId(id: String?): EyeOsTabBarSurface =
            entries.firstOrNull { it.id == id } ?: GLASS
    }
}

enum class EyeOsTabBarShape(val id: String, val label: String) {
    PILL("pill", "Pill Shaped"),
    NORMAL("normal", "Normal");

    companion object {
        fun fromId(id: String?): EyeOsTabBarShape =
            entries.firstOrNull { it.id == id } ?: PILL
    }
}

val LocalAppLook = compositionLocalOf { AppLook.THE_DIALER }
val LocalEyeOsTabBarSurface = compositionLocalOf { EyeOsTabBarSurface.GLASS }
val LocalEyeOsTabBarShape = compositionLocalOf { EyeOsTabBarShape.PILL }

@Composable
fun isFrostedEyeOsGlass(): Boolean = LocalAppLook.current == AppLook.FROSTED_EYEOS_GLASS

object EyeOsColors {
    val CallGreen = Color(0xFF34C759)
    val CallRed = Color(0xFFFF3B30)
    val ActionBlue = Color(0xFF007AFF)
    val ActionIndigo = Color(0xFF5856D6)
    val ActionTeal = Color(0xFF32ADE6)
}

@Immutable
data class EyeOsGlassPalette(
    val isDark: Boolean,
    val isPureWhite: Boolean,
    val isAmoledBlack: Boolean,
    val fillBrush: Brush,
    val borderBrush: Brush,
    val containerColor: Color,
    val activeCapsuleColor: Color,
    val dividerColor: Color,
    val subtleWashBrush: Brush
)

@Composable
fun rememberEyeOsGlassPalette(
    overWallpaper: Boolean = false,
    elevated: Boolean = false,
    tintColor: Color? = null,
    alphaMultiplier: Float = 1f,
    forceDark: Boolean? = null,
    colorScheme: ColorScheme = MaterialTheme.colorScheme
): EyeOsGlassPalette {
    return remember(colorScheme, overWallpaper, elevated, tintColor, alphaMultiplier, forceDark) {
        buildEyeOsGlassPalette(
            colorScheme = colorScheme,
            overWallpaper = overWallpaper,
            elevated = elevated,
            tintColor = tintColor,
            alphaMultiplier = alphaMultiplier,
            forceDark = forceDark
        )
    }
}

fun buildEyeOsGlassPalette(
    colorScheme: ColorScheme,
    overWallpaper: Boolean = false,
    elevated: Boolean = false,
    tintColor: Color? = null,
    alphaMultiplier: Float = 1f,
    forceDark: Boolean? = null
): EyeOsGlassPalette {
    val bgLum = ColorUtils.calculateLuminance(colorScheme.background.toArgb())
    val surfLum = ColorUtils.calculateLuminance(colorScheme.surface.toArgb())
    val isDark = forceDark ?: (bgLum < 0.45 && surfLum < 0.45)
    val isAmoledBlack = (forceDark == null) && isDark && bgLum <= 0.008
    val isPureWhite = !isDark && bgLum >= 0.975 && surfLum >= 0.975

    val mult = alphaMultiplier.coerceIn(0.2f, 1.3f)

    val topColor: Color
    val midColor: Color
    val bottomColor: Color
    val borderTop: Color
    val borderMid: Color
    val borderBottom: Color
    val activeCap: Color
    val divider: Color

    when {
        isAmoledBlack -> {
            val base = tintColor ?: lerp(Color(0xFF1A1D26), colorScheme.primary, 0.06f)
            val topAlpha = (if (overWallpaper) (if (elevated) 0.56f else 0.44f) else (if (elevated) 0.78f else 0.68f)) * mult
            val botAlpha = (if (overWallpaper) (if (elevated) 0.40f else 0.30f) else (if (elevated) 0.64f else 0.52f)) * mult
            topColor = lerp(base, Color(0xFF2B303D), 0.35f).copy(alpha = topAlpha.coerceIn(0f, 0.96f))
            midColor = base.copy(alpha = ((topAlpha + botAlpha) * 0.5f).coerceIn(0f, 0.94f))
            bottomColor = lerp(base, Color(0xFF101218), 0.35f).copy(alpha = botAlpha.coerceIn(0f, 0.92f))
            borderTop = Color.White.copy(alpha = if (overWallpaper) 0.38f else 0.28f)
            borderMid = Color.White.copy(alpha = 0.10f)
            borderBottom = Color.White.copy(alpha = if (overWallpaper) 0.18f else 0.14f)
            activeCap = Color.White.copy(alpha = 0.15f)
            divider = Color.White.copy(alpha = 0.11f)
        }
        isDark -> {
            val base = tintColor ?: lerp(colorScheme.surfaceContainerHigh, Color(0xFF242834), 0.45f)
            val topAlpha = (if (overWallpaper) (if (elevated) 0.52f else 0.40f) else (if (elevated) 0.74f else 0.62f)) * mult
            val botAlpha = (if (overWallpaper) (if (elevated) 0.36f else 0.28f) else (if (elevated) 0.58f else 0.48f)) * mult
            topColor = lerp(base, Color.White, 0.10f).copy(alpha = topAlpha.coerceIn(0f, 0.95f))
            midColor = base.copy(alpha = ((topAlpha + botAlpha) * 0.5f).coerceIn(0f, 0.92f))
            bottomColor = lerp(base, Color.Black, 0.12f).copy(alpha = botAlpha.coerceIn(0f, 0.90f))
            borderTop = Color.White.copy(alpha = if (overWallpaper) 0.36f else 0.24f)
            borderMid = Color.White.copy(alpha = 0.09f)
            borderBottom = Color.White.copy(alpha = if (overWallpaper) 0.16f else 0.12f)
            activeCap = Color.White.copy(alpha = 0.14f)
            divider = Color.White.copy(alpha = 0.10f)
        }
        isPureWhite -> {
            // Pure White canvas (#FFFFFF) needs subtle misty frost contrast + crisp edge sheen
            val base = tintColor ?: lerp(Color(0xFFF1F4FA), colorScheme.primaryContainer, 0.14f)
            val topAlpha = (if (overWallpaper) (if (elevated) 0.64f else 0.50f) else (if (elevated) 0.86f else 0.78f)) * mult
            val botAlpha = (if (overWallpaper) (if (elevated) 0.48f else 0.38f) else (if (elevated) 0.72f else 0.66f)) * mult
            topColor = lerp(base, Color.White, 0.45f).copy(alpha = topAlpha.coerceIn(0f, 0.95f))
            midColor = base.copy(alpha = ((topAlpha + botAlpha) * 0.5f).coerceIn(0f, 0.93f))
            bottomColor = lerp(base, Color(0xFFE6EBF5), 0.30f).copy(alpha = botAlpha.coerceIn(0f, 0.90f))
            borderTop = Color.White.copy(alpha = 0.95f)
            borderMid = Color(0xFF94A3B8).copy(alpha = if (overWallpaper) 0.22f else 0.24f)
            borderBottom = Color(0xFF64748B).copy(alpha = if (overWallpaper) 0.18f else 0.20f)
            activeCap = Color.Black.copy(alpha = 0.07f)
            divider = Color(0xFF64748B).copy(alpha = 0.14f)
        }
        else -> {
            val base = tintColor ?: lerp(Color.White, colorScheme.primaryContainer, 0.16f)
            val topAlpha = (if (overWallpaper) (if (elevated) 0.62f else 0.48f) else (if (elevated) 0.84f else 0.72f)) * mult
            val botAlpha = (if (overWallpaper) (if (elevated) 0.46f else 0.34f) else (if (elevated) 0.68f else 0.56f)) * mult
            topColor = lerp(base, Color.White, 0.55f).copy(alpha = topAlpha.coerceIn(0f, 0.95f))
            midColor = base.copy(alpha = ((topAlpha + botAlpha) * 0.5f).coerceIn(0f, 0.92f))
            bottomColor = lerp(base, colorScheme.surfaceContainerLow, 0.30f).copy(alpha = botAlpha.coerceIn(0f, 0.90f))
            borderTop = Color.White.copy(alpha = 0.92f)
            borderMid = colorScheme.outlineVariant.copy(alpha = if (overWallpaper) 0.28f else 0.22f)
            borderBottom = Color.Black.copy(alpha = if (overWallpaper) 0.10f else 0.07f)
            activeCap = lerp(colorScheme.primary, Color.White, 0.72f).copy(alpha = 0.62f)
            divider = colorScheme.outlineVariant.copy(alpha = 0.32f)
        }
    }

    val washTop = when {
        isAmoledBlack -> Color(0xFF000000)
        isDark -> lerp(colorScheme.background, colorScheme.primaryContainer, 0.06f)
        isPureWhite -> Color(0xFFFFFFFF)
        else -> lerp(colorScheme.background, colorScheme.primaryContainer, 0.09f)
    }
    val washBottom = when {
        isAmoledBlack -> Color(0xFF000000)
        isDark -> colorScheme.background
        isPureWhite -> Color(0xFFFFFFFF)
        else -> lerp(colorScheme.surface, colorScheme.surfaceContainerLowest, 0.45f)
    }

    return EyeOsGlassPalette(
        isDark = isDark,
        isPureWhite = isPureWhite,
        isAmoledBlack = isAmoledBlack,
        fillBrush = Brush.verticalGradient(colors = listOf(topColor, midColor, bottomColor)),
        borderBrush = Brush.linearGradient(colors = listOf(borderTop, borderMid, borderBottom)),
        containerColor = midColor,
        activeCapsuleColor = activeCap,
        dividerColor = divider,
        subtleWashBrush = Brush.verticalGradient(colors = listOf(washTop, washBottom))
    )
}

/**
 * Lightweight, high-FPS translucent frosted glass container modifier with specular 1.dp rim.
 * Adapts automatically across Light, White, Dark, and Pure AMOLED Black color modes.
 */
fun Modifier.eyeOsGlassSurface(
    shape: Shape = RoundedCornerShape(22.dp),
    overWallpaper: Boolean = false,
    elevated: Boolean = false,
    borderWidth: Dp = 1.dp,
    tintColor: Color? = null,
    alphaMultiplier: Float = 1f,
    forceDark: Boolean? = null
): Modifier = composed {
    val palette = rememberEyeOsGlassPalette(
        overWallpaper = overWallpaper,
        elevated = elevated,
        tintColor = tintColor,
        alphaMultiplier = alphaMultiplier,
        forceDark = forceDark
    )
    this
        .clip(shape)
        .background(brush = palette.fillBrush, shape = shape)
        .then(
            if (borderWidth > 0.dp) {
                Modifier.border(width = borderWidth, brush = palette.borderBrush, shape = shape)
            } else {
                Modifier
            }
        )
}

/**
 * Translucent frosted pill modifier with specular 1.dp glass highlight border.
 */
fun Modifier.eyeOsGlassPill(
    overWallpaper: Boolean = false,
    elevated: Boolean = false,
    borderWidth: Dp = 1.dp,
    tintColor: Color? = null,
    alphaMultiplier: Float = 1f,
    forceDark: Boolean? = null
): Modifier = eyeOsGlassSurface(
    shape = RoundedCornerShape(50),
    overWallpaper = overWallpaper,
    elevated = elevated,
    borderWidth = borderWidth,
    tintColor = tintColor,
    alphaMultiplier = alphaMultiplier,
    forceDark = forceDark
)

/**
 * Translucent frosted circle modifier for iOS dialpad keys, in-call action controls, and buttons.
 */
fun Modifier.eyeOsGlassCircle(
    overWallpaper: Boolean = false,
    elevated: Boolean = false,
    borderWidth: Dp = 1.dp,
    tintColor: Color? = null,
    alphaMultiplier: Float = 1f,
    forceDark: Boolean? = null
): Modifier = eyeOsGlassSurface(
    shape = CircleShape,
    overWallpaper = overWallpaper,
    elevated = elevated,
    borderWidth = borderWidth,
    tintColor = tintColor,
    alphaMultiplier = alphaMultiplier,
    forceDark = forceDark
)

/**
 * Provides subtle atmospheric canvas depth when [AppLook.FROSTED_EYEOS_GLASS] is active and no
 * custom background wallpaper is present, while staying zero-overhead and pure AMOLED/White faithful.
 */
fun Modifier.eyeOsScreenCanvas(
    hasCustomBackground: Boolean = false
): Modifier = composed {
    if (hasCustomBackground || !isFrostedEyeOsGlass()) {
        this
    } else {
        val palette = rememberEyeOsGlassPalette()
        this.background(palette.subtleWashBrush)
    }
}
