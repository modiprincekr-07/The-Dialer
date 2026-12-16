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
 * [THE_DIALER] preserves the original UI 100% unchanged; [FROSTED_EYEOS_GLASS] applies
 * EyeOS UI — a clean iOS-inspired Right Dialer / Right Messages / Right Contacts skin
 * with solid opaque iOS surfaces while keeping every engine and feature intact.
 */
enum class AppLook(val id: String, val title: String, val subtitle: String) {
    THE_DIALER("the_dialer", "The-Dialer", "Original expressive Material You interface"),
    FROSTED_EYEOS_GLASS("frosted_eyeos_glass", "EyeOS UI", "Clean iOS-inspired Right Dialer layout"),
    MATERIAL_EXPRESSIVE("material_expressive", "Material Expressive", "DialX-inspired expressive M3 cards, collapsible headers & spring motion"),
    OXYGEN_OS("oxygen_os", "OxygenOS", "AMOLED black, frosted glass controls & emerald-cobalt accents");

    companion object {
        fun fromId(id: String?): AppLook =
            entries.firstOrNull { it.id == id } ?: THE_DIALER
    }
}

enum class AppBarMode(val id: String, val title: String, val subtitle: String) {
    ONE_HANDED("one_handed", "One-handed", "Collapsible headers for better reachability"),
    COMPACT("compact", "Compact", "Standard headers, maximised screen content");

    companion object {
        fun fromId(id: String?): AppBarMode =
            entries.firstOrNull { it.id == id } ?: ONE_HANDED
    }
}

enum class EyeOsTabBarSurface(val id: String, val label: String) {
    GLASS("glass", "Glass"),
    NORMAL("normal", "Normal");

    companion object {
        fun fromId(id: String?): EyeOsTabBarSurface =
            entries.firstOrNull { it.id == id } ?: NORMAL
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

/**
 * Extensible bottom navigation bar style registry shared across all AppLook skins.
 * Defaults to [EXPRESSIVE_SPLIT] across every skin so users get the Material Expressive
 * floating pill + independent circular Dialpad button out of the box, while keeping
 * [CLASSIC_PILL] (and future styles) selectable under Settings -> Navigation -> Tab Bar Customization.
 */
enum class NavBarStyle(
    val id: String,
    val title: String,
    val subtitle: String,
    val hasSplitDialpad: Boolean
) {
    EXPRESSIVE_SPLIT(
        id = "expressive_split",
        title = "Material Expressive Split",
        subtitle = "Floating pill dock paired with a matching circular Dialpad button",
        hasSplitDialpad = true
    ),
    CLASSIC_PILL(
        id = "classic_pill",
        title = "Classic Floating Pill",
        subtitle = "The-Dialer's original unified floating bottom pill bar",
        hasSplitDialpad = false
    );

    companion object {
        fun fromId(id: String?): NavBarStyle =
            entries.firstOrNull { it.id == id } ?: EXPRESSIVE_SPLIT
    }
}

val LocalAppLook = compositionLocalOf { AppLook.THE_DIALER }
val LocalAppBarMode = compositionLocalOf { AppBarMode.ONE_HANDED }
val LocalEyeOsLiquidGlass = compositionLocalOf { false }
val LocalEyeOsTabBarSurface = compositionLocalOf { EyeOsTabBarSurface.NORMAL }
val LocalEyeOsTabBarShape = compositionLocalOf { EyeOsTabBarShape.PILL }
val LocalNavBarStyle = compositionLocalOf { NavBarStyle.EXPRESSIVE_SPLIT }
val LocalNavBarGlass = compositionLocalOf { false }

@Composable
fun isFrostedEyeOsGlass(): Boolean = LocalAppLook.current == AppLook.FROSTED_EYEOS_GLASS

@Composable
fun isMaterialExpressiveLook(): Boolean = LocalAppLook.current == AppLook.MATERIAL_EXPRESSIVE

@Composable
fun isEyeOsLiquidGlass(): Boolean =
    LocalAppLook.current == AppLook.FROSTED_EYEOS_GLASS && LocalEyeOsLiquidGlass.current

@Composable
fun eyeOsIsDark(colorScheme: ColorScheme = MaterialTheme.colorScheme): Boolean {
    val bgLum = ColorUtils.calculateLuminance(colorScheme.background.toArgb())
    val surfLum = ColorUtils.calculateLuminance(colorScheme.surface.toArgb())
    return bgLum < 0.45 && surfLum < 0.45
}

object EyeOsColors {
    val CallGreen = Color(0xFF34C759)
    val CallRed = Color(0xFFFF3B30)
    val ActionBlue = Color(0xFF007AFF)
    val ActionBlueDark = Color(0xFF0A84FF)
    val ActionIndigo = Color(0xFF5856D6)
    val ActionTeal = Color(0xFF32ADE6)
    val MutedGray = Color(0xFF8E8E93)

    // Solid iOS Light / Dark grouped surface tokens (used when Liquid Glass is OFF)
    val LightCanvas = Color(0xFFF2F2F7)
    val LightCard = Color(0xFFFFFFFF)
    val LightSecondaryFill = Color(0xFFE5E5EA)
    val LightBarBackground = Color(0xFFF9F9F9)
    val LightDivider = Color(0xFFC6C6C8)
    val LightIncomingBubble = Color(0xFFE9E9EB)

    val DarkCanvas = Color(0xFF000000)
    val DarkCard = Color(0xFF1C1C1E)
    val DarkSecondaryFill = Color(0xFF2C2C2E)
    val DarkBarBackground = Color(0xFF121214)
    val DarkDivider = Color(0xFF38383A)
    val DarkIncomingBubble = Color(0xFF262629)

    fun canvasColor(isDark: Boolean): Color = if (isDark) DarkCanvas else LightCanvas
    fun cardColor(isDark: Boolean): Color = if (isDark) DarkCard else LightCard
    fun secondaryFillColor(isDark: Boolean): Color = if (isDark) DarkSecondaryFill else LightSecondaryFill
    fun barBackgroundColor(isDark: Boolean): Color = if (isDark) DarkBarBackground else LightBarBackground
    fun dividerColor(isDark: Boolean): Color = if (isDark) DarkDivider else LightDivider.copy(alpha = 0.65f)
    fun accentBlue(isDark: Boolean): Color = if (isDark) ActionBlueDark else ActionBlue
    fun incomingBubbleColor(isDark: Boolean): Color = if (isDark) DarkIncomingBubble else LightIncomingBubble
}

@Immutable
data class EyeOsGlassPalette(
    val isDark: Boolean,
    val isPureWhite: Boolean,
    val isAmoledBlack: Boolean,
    val isLiquidGlass: Boolean,
    val fillBrush: Brush,
    val borderBrush: Brush,
    val containerColor: Color,
    val canvasColor: Color,
    val secondaryFillColor: Color,
    val accentBlue: Color,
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
    useLiquidGlass: Boolean = LocalEyeOsLiquidGlass.current,
    minAlpha: Float = 0f,
    solidBackgroundColor: Color? = null,
    colorScheme: ColorScheme = MaterialTheme.colorScheme
): EyeOsGlassPalette {
    return remember(
        colorScheme, overWallpaper, elevated, tintColor,
        alphaMultiplier, forceDark, useLiquidGlass, minAlpha, solidBackgroundColor
    ) {
        buildEyeOsGlassPalette(
            colorScheme = colorScheme,
            overWallpaper = overWallpaper,
            elevated = elevated,
            tintColor = tintColor,
            alphaMultiplier = alphaMultiplier,
            forceDark = forceDark,
            useLiquidGlass = useLiquidGlass,
            minAlpha = minAlpha,
            solidBackgroundColor = solidBackgroundColor
        )
    }
}

fun buildEyeOsGlassPalette(
    colorScheme: ColorScheme,
    overWallpaper: Boolean = false,
    elevated: Boolean = false,
    tintColor: Color? = null,
    alphaMultiplier: Float = 1f,
    forceDark: Boolean? = null,
    useLiquidGlass: Boolean = false,
    minAlpha: Float = 0f,
    solidBackgroundColor: Color? = null
): EyeOsGlassPalette {
    val bgLum = ColorUtils.calculateLuminance(colorScheme.background.toArgb())
    val surfLum = ColorUtils.calculateLuminance(colorScheme.surface.toArgb())
    val isDark = forceDark ?: (bgLum < 0.45 && surfLum < 0.45)
    val isAmoledBlack = (forceDark == null) && isDark && bgLum <= 0.008
    val isPureWhite = !isDark && bgLum >= 0.975 && surfLum >= 0.975

    val canvas = EyeOsColors.canvasColor(isDark)
    val secFill = EyeOsColors.secondaryFillColor(isDark)
    val accent = EyeOsColors.accentBlue(isDark)

    if (!useLiquidGlass) {
        val solidSurface = solidBackgroundColor ?: tintColor?.copy(alpha = 1f) ?: EyeOsColors.cardColor(isDark)
        val pressedOrElevated = if (elevated && solidBackgroundColor == null && tintColor == null) {
            if (isDark) EyeOsColors.DarkCard else EyeOsColors.LightCard
        } else {
            solidSurface
        }
        val hairline = if (isDark) EyeOsColors.DarkDivider else EyeOsColors.LightDivider.copy(alpha = 0.55f)
        val divider = EyeOsColors.dividerColor(isDark)
        val activeCap = accent.copy(alpha = if (isDark) 0.18f else 0.12f)
        return EyeOsGlassPalette(
            isDark = isDark,
            isPureWhite = isPureWhite,
            isAmoledBlack = isAmoledBlack,
            isLiquidGlass = false,
            fillBrush = Brush.verticalGradient(colors = listOf(pressedOrElevated, pressedOrElevated)),
            borderBrush = Brush.verticalGradient(colors = listOf(hairline, hairline)),
            containerColor = pressedOrElevated,
            canvasColor = canvas,
            secondaryFillColor = secFill,
            accentBlue = accent,
            activeCapsuleColor = activeCap,
            dividerColor = divider,
            subtleWashBrush = Brush.verticalGradient(colors = listOf(canvas, canvas))
        )
    }

    val mult = alphaMultiplier.coerceIn(0.2f, 1.3f)
    val clampedMinAlpha = minAlpha.coerceIn(0f, 0.98f)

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
            topColor = lerp(base, Color(0xFF2B303D), 0.35f).copy(alpha = topAlpha.coerceIn(clampedMinAlpha, 0.96f))
            midColor = base.copy(alpha = ((topAlpha + botAlpha) * 0.5f).coerceIn(clampedMinAlpha, 0.95f))
            bottomColor = lerp(base, Color(0xFF101218), 0.35f).copy(alpha = botAlpha.coerceIn(clampedMinAlpha, 0.94f))
            borderTop = Color.White.copy(alpha = if (overWallpaper) 0.38f else 0.28f)
            borderMid = Color.White.copy(alpha = 0.10f)
            borderBottom = Color.White.copy(alpha = if (overWallpaper) 0.18f else 0.14f)
            activeCap = Color.White.copy(alpha = 0.15f)
            divider = EyeOsColors.DarkDivider
        }
        isDark -> {
            val base = tintColor ?: lerp(EyeOsColors.DarkCard, Color(0xFF242834), 0.35f)
            val topAlpha = (if (overWallpaper) (if (elevated) 0.52f else 0.40f) else (if (elevated) 0.74f else 0.62f)) * mult
            val botAlpha = (if (overWallpaper) (if (elevated) 0.36f else 0.28f) else (if (elevated) 0.58f else 0.48f)) * mult
            topColor = lerp(base, Color.White, 0.08f).copy(alpha = topAlpha.coerceIn(clampedMinAlpha, 0.96f))
            midColor = base.copy(alpha = ((topAlpha + botAlpha) * 0.5f).coerceIn(clampedMinAlpha, 0.95f))
            bottomColor = lerp(base, Color.Black, 0.12f).copy(alpha = botAlpha.coerceIn(clampedMinAlpha, 0.94f))
            borderTop = Color.White.copy(alpha = if (overWallpaper) 0.36f else 0.24f)
            borderMid = Color.White.copy(alpha = 0.09f)
            borderBottom = Color.White.copy(alpha = if (overWallpaper) 0.16f else 0.12f)
            activeCap = Color.White.copy(alpha = 0.14f)
            divider = EyeOsColors.DarkDivider
        }
        isPureWhite -> {
            val base = tintColor ?: lerp(Color(0xFFF1F4FA), colorScheme.primaryContainer, 0.14f)
            val topAlpha = (if (overWallpaper) (if (elevated) 0.64f else 0.50f) else (if (elevated) 0.86f else 0.78f)) * mult
            val botAlpha = (if (overWallpaper) (if (elevated) 0.48f else 0.38f) else (if (elevated) 0.72f else 0.66f)) * mult
            topColor = lerp(base, Color.White, 0.45f).copy(alpha = topAlpha.coerceIn(clampedMinAlpha, 0.96f))
            midColor = base.copy(alpha = ((topAlpha + botAlpha) * 0.5f).coerceIn(clampedMinAlpha, 0.95f))
            bottomColor = lerp(base, Color(0xFFE6EBF5), 0.30f).copy(alpha = botAlpha.coerceIn(clampedMinAlpha, 0.94f))
            borderTop = Color.White.copy(alpha = 0.95f)
            borderMid = Color(0xFF94A3B8).copy(alpha = if (overWallpaper) 0.22f else 0.24f)
            borderBottom = Color(0xFF64748B).copy(alpha = if (overWallpaper) 0.18f else 0.20f)
            activeCap = accent.copy(alpha = 0.12f)
            divider = EyeOsColors.LightDivider.copy(alpha = 0.65f)
        }
        else -> {
            val base = tintColor ?: lerp(Color.White, colorScheme.primaryContainer, 0.14f)
            val topAlpha = (if (overWallpaper) (if (elevated) 0.62f else 0.48f) else (if (elevated) 0.84f else 0.72f)) * mult
            val botAlpha = (if (overWallpaper) (if (elevated) 0.46f else 0.34f) else (if (elevated) 0.68f else 0.56f)) * mult
            topColor = lerp(base, Color.White, 0.55f).copy(alpha = topAlpha.coerceIn(clampedMinAlpha, 0.96f))
            midColor = base.copy(alpha = ((topAlpha + botAlpha) * 0.5f).coerceIn(clampedMinAlpha, 0.95f))
            bottomColor = lerp(base, colorScheme.surfaceContainerLow, 0.30f).copy(alpha = botAlpha.coerceIn(clampedMinAlpha, 0.94f))
            borderTop = Color.White.copy(alpha = 0.92f)
            borderMid = colorScheme.outlineVariant.copy(alpha = if (overWallpaper) 0.28f else 0.22f)
            borderBottom = Color.Black.copy(alpha = if (overWallpaper) 0.10f else 0.07f)
            activeCap = accent.copy(alpha = 0.14f)
            divider = EyeOsColors.LightDivider.copy(alpha = 0.65f)
        }
    }

    val washTop = when {
        isDark -> Color(0xFF000000)
        isPureWhite -> Color(0xFFFFFFFF)
        else -> lerp(EyeOsColors.LightCanvas, colorScheme.primaryContainer, 0.08f)
    }
    val washBottom = when {
        isDark -> Color(0xFF05060A)
        isPureWhite -> Color(0xFFFFFFFF)
        else -> EyeOsColors.LightCanvas
    }

    return EyeOsGlassPalette(
        isDark = isDark,
        isPureWhite = isPureWhite,
        isAmoledBlack = isAmoledBlack,
        isLiquidGlass = true,
        fillBrush = Brush.verticalGradient(colors = listOf(topColor, midColor, bottomColor)),
        borderBrush = Brush.linearGradient(colors = listOf(borderTop, borderMid, borderBottom)),
        containerColor = midColor,
        canvasColor = canvas,
        secondaryFillColor = secFill,
        accentBlue = accent,
        activeCapsuleColor = activeCap,
        dividerColor = divider,
        subtleWashBrush = Brush.verticalGradient(colors = listOf(washTop, washBottom))
    )
}

/**
 * Container modifier for EyeOS UI skin.
 * Renders crisp solid opaque iOS surfaces when [useLiquidGlass] is false,
 * or frosted translucent glass with specular rim when [useLiquidGlass] is true.
 */
fun Modifier.eyeOsGlassSurface(
    shape: Shape = RoundedCornerShape(16.dp),
    overWallpaper: Boolean = false,
    elevated: Boolean = false,
    borderWidth: Dp = 1.dp,
    tintColor: Color? = null,
    alphaMultiplier: Float = 1f,
    forceDark: Boolean? = null,
    useLiquidGlass: Boolean? = null,
    minAlpha: Float = 0f,
    solidColor: Color? = null
): Modifier = composed {
    val resolvedLiquidGlass = useLiquidGlass ?: LocalEyeOsLiquidGlass.current
    val palette = rememberEyeOsGlassPalette(
        overWallpaper = overWallpaper,
        elevated = elevated,
        tintColor = tintColor,
        alphaMultiplier = alphaMultiplier,
        forceDark = forceDark,
        useLiquidGlass = resolvedLiquidGlass,
        minAlpha = minAlpha,
        solidBackgroundColor = solidColor
    )
    val effectiveBorderWidth = if (!resolvedLiquidGlass && borderWidth > 0.dp) {
        minOf(borderWidth, 0.5.dp)
    } else {
        borderWidth
    }
    this
        .clip(shape)
        .background(brush = palette.fillBrush, shape = shape)
        .then(
            if (effectiveBorderWidth > 0.dp) {
                Modifier.border(width = effectiveBorderWidth, brush = palette.borderBrush, shape = shape)
            } else {
                Modifier
            }
        )
}

/**
 * Pill modifier for search bars, tab bars, and filter pills.
 */
fun Modifier.eyeOsGlassPill(
    overWallpaper: Boolean = false,
    elevated: Boolean = false,
    borderWidth: Dp = 1.dp,
    tintColor: Color? = null,
    alphaMultiplier: Float = 1f,
    forceDark: Boolean? = null,
    useLiquidGlass: Boolean? = null,
    solidColor: Color? = null
): Modifier = eyeOsGlassSurface(
    shape = RoundedCornerShape(50),
    overWallpaper = overWallpaper,
    elevated = elevated,
    borderWidth = borderWidth,
    tintColor = tintColor,
    alphaMultiplier = alphaMultiplier,
    forceDark = forceDark,
    useLiquidGlass = useLiquidGlass,
    solidColor = solidColor
)

/**
 * Circle modifier for iOS dialpad keys, in-call action controls, and buttons.
 */
fun Modifier.eyeOsGlassCircle(
    overWallpaper: Boolean = false,
    elevated: Boolean = false,
    borderWidth: Dp = 1.dp,
    tintColor: Color? = null,
    alphaMultiplier: Float = 1f,
    forceDark: Boolean? = null,
    useLiquidGlass: Boolean? = null,
    solidColor: Color? = null
): Modifier = eyeOsGlassSurface(
    shape = CircleShape,
    overWallpaper = overWallpaper,
    elevated = elevated,
    borderWidth = borderWidth,
    tintColor = tintColor,
    alphaMultiplier = alphaMultiplier,
    forceDark = forceDark,
    useLiquidGlass = useLiquidGlass,
    solidColor = solidColor
)

/**
 * Color tokens & helpers for the OxygenOS Skin (`AppLook.OXYGEN_OS`).
 */
object OxygenOsColors {
    val DarkCanvas = Color(0xFF000000)
    val DarkCard = Color(0xFF18181A)
    val DarkCardElevated = Color(0xFF242426)
    val DarkDivider = Color(0xFF2C2C2E)
    val DarkPrimaryText = Color(0xFFFFFFFF)
    val DarkSecondaryText = Color(0xFF8E8E93)

    val LightCanvas = Color(0xFFF5F5F7)
    val LightCard = Color(0xFFFFFFFF)
    val LightCardElevated = Color(0xFFEEEEF2)
    val LightDivider = Color(0xFFE5E5EA)
    val LightPrimaryText = Color(0xFF111113)
    val LightSecondaryText = Color(0xFF8E8E93)

    /** Signature OxygenOS Emerald Green: Dialpad FAB, Add Contact FAB, Call pill, Answer pill, sliders */
    val EmeraldGreen = Color(0xFF19C952)

    /** Calm Cobalt Blue: Active toggle switches and selected radio rings */
    val CobaltBlue = Color(0xFF4C8DF6)

    /** Coral Red: Missed calls & Decline/End call actions */
    val CoralRed = Color(0xFFFF5A5F)

    fun canvasColor(isDark: Boolean): Color = if (isDark) DarkCanvas else LightCanvas
    fun cardColor(isDark: Boolean): Color = if (isDark) DarkCard else LightCard
    fun cardElevatedColor(isDark: Boolean): Color = if (isDark) DarkCardElevated else LightCardElevated
    fun dividerColor(isDark: Boolean): Color = if (isDark) DarkDivider else LightDivider
    fun primaryTextColor(isDark: Boolean): Color = if (isDark) DarkPrimaryText else LightPrimaryText
    fun secondaryTextColor(): Color = DarkSecondaryText
}

@Composable
fun isOxygenOs(): Boolean = LocalAppLook.current == AppLook.OXYGEN_OS

@Composable
fun oxygenOsIsDark(): Boolean =
    ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5

/**
 * Top-lit specular frosted glass surface for OxygenOS floating controls, pills, docks,
 * sheets, and dialog/menu containers.
 */
fun Modifier.oxygenGlass(
    shape: Shape = RoundedCornerShape(22.dp),
    isDark: Boolean? = null,
    elevated: Boolean = false,
    borderWidth: Dp = 1.dp,
    tintColor: Color? = null,
    glowStrength: Float = 1f,
    useGlass: Boolean? = null,
    solidColor: Color? = null
): Modifier = composed {
    val resolvedGlass = useGlass ?: LocalEyeOsLiquidGlass.current
    if (!resolvedGlass) {
        val solidBg = solidColor ?: if (elevated) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        }
        return@composed this
            .clip(shape)
            .background(color = solidBg, shape = shape)
    }
    val dark = isDark ?: oxygenOsIsDark()
    val fillColor = tintColor ?: if (dark) {
        Color(0xFF242426).copy(alpha = if (elevated) 0.88f else 0.82f)
    } else {
        Color(0xFFFFFFFF).copy(alpha = if (elevated) 0.92f else 0.86f)
    }
    val borderBrush = if (dark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = (0.24f * glowStrength).coerceIn(0f, 1f)),
                Color.White.copy(alpha = (0.05f * glowStrength).coerceIn(0f, 1f))
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.95f),
                Color.Black.copy(alpha = 0.08f)
            )
        )
    }
    this
        .clip(shape)
        .background(color = fillColor, shape = shape)
        .then(
            if (borderWidth > 0.dp) {
                Modifier.border(width = borderWidth, brush = borderBrush, shape = shape)
            } else {
                Modifier
            }
        )
}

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
