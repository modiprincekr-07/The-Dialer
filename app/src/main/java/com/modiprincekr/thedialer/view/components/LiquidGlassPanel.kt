package com.modiprincekr.thedialer.view.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.modiprincekr.thedialer.controller.util.BlurElementConfig
import com.modiprincekr.thedialer.controller.util.LiquidGlassElementConfig
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.liquidglass.Backdrop
import com.modiprincekr.thedialer.liquidglass.Glass3dConfig
import com.modiprincekr.thedialer.liquidglass.LocalLiquidGlassBackdrop
import com.modiprincekr.thedialer.liquidglass.glass3dBackdrop
import com.modiprincekr.thedialer.liquidglass.glass3dSurface
import com.modiprincekr.thedialer.liquidglass.highlight.Highlight
import com.modiprincekr.thedialer.liquidglass.shadow.Shadow
import org.koin.compose.koinInject

@Composable
fun LiquidGlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    tintColor: Color = MaterialTheme.colorScheme.surface,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    blurRadius: Dp = 18.dp,
    isGlassActive: Boolean = true,
    isBlurActive: Boolean = true,
    showSpecularSheen: Boolean = true,
    content: @Composable () -> Unit
) {
    if (!isGlassActive && !isBlurActive) {
        Box(
            modifier = modifier
                .clip(shape)
                .background(tintColor)
        ) {
            content()
        }
        return
    }

    val prefs = koinInject<PreferenceManager>()
    val settingsVer by prefs.settingsChanged.collectAsState()
    val glass3dConfig = remember(settingsVer) { prefs.getGlass3dConfig() }
    val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5
    val alpha = if (isGlassActive) 0.24f else 0.36f
    val baseFill = tintColor.copy(alpha = alpha)

    Box(
        modifier = modifier.glass3dSurface(
            shape = shape,
            config = glass3dConfig,
            isDark = isDark,
            showOuterShadow = showSpecularSheen,
            fallbackBaseColor = baseFill
        )
    ) {
        // Frosted Blur Backdrop (on API 31+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurRadius > 0.dp && isBlurActive) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .blur(radius = blurRadius)
                    .background(baseFill.copy(alpha = 0.22f))
            )
        }

        // Foreground content
        content()
    }
}

val LocalContactsAddBackdrop = compositionLocalOf<Backdrop?> { null }
val LocalDialpadBackdrop = compositionLocalOf<Backdrop?> { null }

/**
 * Skin-independent resolved state for global Liquid Glass & Blur Effects on a specific UI element.
 * Works identically across every [com.modiprincekr.thedialer.view.theme.AppLook] preset.
 */
@Immutable
data class ElementLiquidBlurState(
    val useLiquidGlass: Boolean,
    val useBlur: Boolean,
    val isFeatureToggledOn: Boolean = useLiquidGlass || useBlur,
    val lgConfig: LiquidGlassElementConfig,
    val blurConfig: BlurElementConfig,
    val glass3dConfig: Glass3dConfig = Glass3dConfig(),
    val isDark: Boolean = false,
    val backdrop: Backdrop?
) {
    val isAnyEffectActive: Boolean get() = useLiquidGlass || useBlur
}

@Composable
fun rememberBackdropRequired(
    lgKey: String,
    blurKey: String,
    defaultElementEnabled: Boolean = true
): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
    val prefs = koinInject<PreferenceManager>()
    val settingsVer by prefs.settingsChanged.collectAsState()
    return remember(settingsVer, lgKey, blurKey, defaultElementEnabled) {
        val lg = prefs.getBoolean(PreferenceManager.KEY_LIQUID_GLASS, false) &&
            prefs.getBoolean(lgKey, defaultElementEnabled)
        val bl = prefs.getBoolean(PreferenceManager.KEY_BLUR_EFFECTS, false) &&
            prefs.getBoolean(blurKey, defaultElementEnabled)
        lg || bl
    }
}

@Composable
fun rememberElementLiquidBlurState(
    lgKey: String,
    blurKey: String,
    defaultElementEnabled: Boolean = true,
    overrideEnabled: Boolean = false,
    backdrop: Backdrop? = LocalLiquidGlassBackdrop.current
): ElementLiquidBlurState {
    val prefs = koinInject<PreferenceManager>()
    val settingsVer by prefs.settingsChanged.collectAsState()
    val lgMaster = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_LIQUID_GLASS, false) }
    val blurMaster = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_BLUR_EFFECTS, false) }
    val lgElem = remember(settingsVer, lgKey, defaultElementEnabled) { prefs.getBoolean(lgKey, defaultElementEnabled) }
    val blurElem = remember(settingsVer, blurKey, defaultElementEnabled) { prefs.getBoolean(blurKey, defaultElementEnabled) }
    val lgConfig = remember(settingsVer, lgKey) { prefs.getLiquidGlassConfig(lgKey) }
    val blurConfig = remember(settingsVer, blurKey) { prefs.getBlurConfig(blurKey) }
    val glass3dConfig = remember(settingsVer) { prefs.getGlass3dConfig() }
    val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5

    val canRenderShader = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && backdrop != null
    val lgActive = (lgMaster && lgElem) || overrideEnabled
    val blurActive = blurMaster && blurElem
    val useLg = canRenderShader && lgActive
    val useBlur = canRenderShader && !useLg && blurActive

    return ElementLiquidBlurState(
        useLiquidGlass = useLg,
        useBlur = useBlur,
        isFeatureToggledOn = lgActive || blurActive,
        lgConfig = lgConfig,
        blurConfig = blurConfig,
        glass3dConfig = glass3dConfig,
        isDark = isDark,
        backdrop = backdrop
    )
}

/**
 * Resolves the global master glass3d state for UI elements governed by the master
 * Liquid Glass / Blur Effects toggles (e.g. Recents action buttons, Contact Info top bar).
 */
@Composable
fun rememberMasterGlass3dState(
    backdrop: Backdrop? = LocalLiquidGlassBackdrop.current,
    overrideEnabled: Boolean = false
): ElementLiquidBlurState {
    val prefs = koinInject<PreferenceManager>()
    val settingsVer by prefs.settingsChanged.collectAsState()
    val lgMaster = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_LIQUID_GLASS, false) }
    val blurMaster = remember(settingsVer) { prefs.getBoolean(PreferenceManager.KEY_BLUR_EFFECTS, false) }
    val lgConfig = remember(settingsVer) { prefs.getLiquidGlassDefaultConfig(PreferenceManager.KEY_LG_BOTTOM_NAV) }
    val blurConfig = remember(settingsVer) { prefs.getBlurDefaultConfig(PreferenceManager.KEY_BLUR_BOTTOM_NAV) }
    val glass3dConfig = remember(settingsVer) { prefs.getGlass3dConfig() }
    val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(MaterialTheme.colorScheme.surface.toArgb()) < 0.5

    val canRenderShader = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && backdrop != null
    val lgActive = lgMaster || overrideEnabled
    val blurActive = blurMaster
    val useLg = canRenderShader && lgActive
    val useBlur = canRenderShader && !useLg && blurActive

    return ElementLiquidBlurState(
        useLiquidGlass = useLg,
        useBlur = useBlur,
        isFeatureToggledOn = lgActive || blurActive,
        lgConfig = lgConfig,
        blurConfig = blurConfig,
        glass3dConfig = glass3dConfig,
        isDark = isDark,
        backdrop = backdrop
    )
}

/**
 * Applies the shared 4-layer glass engine (theme-aware backdrop blur/filter, frosted tint,
 * polished procedural tileable texture, and 3D depth + rim lighting) consistently across all App Look skins,
 * with a smooth translucent fallback when a live backdrop isn't available or on API < 31.
 */
fun Modifier.applyElementLiquidBlur(
    state: ElementLiquidBlurState,
    shape: Shape,
    highlight: (() -> Highlight?)? = { Highlight.Default },
    shadow: (() -> Shadow?)? = null,
    showOuterShadow: Boolean = shadow != null,
    extraTint: Color? = null
): Modifier {
    val backdrop = state.backdrop
    return when {
        state.useLiquidGlass && backdrop != null -> this.glass3dBackdrop(
            backdrop = backdrop,
            shape = shape,
            config = state.glass3dConfig,
            isDark = state.isDark,
            isLiquidGlass = true,
            lgConfig = state.lgConfig,
            blurConfig = state.blurConfig,
            showOuterShadow = showOuterShadow,
            extraTint = extraTint,
            highlight = highlight
        )
        state.useBlur && backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> this.glass3dBackdrop(
            backdrop = backdrop,
            shape = shape,
            config = state.glass3dConfig,
            isDark = state.isDark,
            isLiquidGlass = false,
            lgConfig = null,
            blurConfig = state.blurConfig,
            showOuterShadow = showOuterShadow,
            extraTint = extraTint,
            highlight = highlight
        )
        state.isFeatureToggledOn -> this.glass3dSurface(
            shape = shape,
            config = state.glass3dConfig,
            isDark = state.isDark,
            showOuterShadow = showOuterShadow,
            extraTint = extraTint
        )
        else -> this
    }
}

@Composable
fun rememberDropdownGlassState(): ElementLiquidBlurState = rememberElementLiquidBlurState(
    lgKey = PreferenceManager.KEY_LG_DROPDOWN_MENU,
    blurKey = PreferenceManager.KEY_BLUR_DROPDOWN_MENU,
    backdrop = null
)

@Composable
fun RivoGlassDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val glassState = rememberDropdownGlassState()
    val useGlass = glassState.isFeatureToggledOn
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        shape = shape,
        containerColor = if (useGlass) Color.Transparent else MenuDefaults.containerColor,
        tonalElevation = if (useGlass) 0.dp else MenuDefaults.TonalElevation,
        shadowElevation = if (useGlass) 0.dp else MenuDefaults.ShadowElevation,
        modifier = if (useGlass) {
            modifier.glass3dSurface(
                shape = shape,
                config = glassState.glass3dConfig,
                isDark = glassState.isDark
            )
        } else {
            modifier
        },
        content = content
    )
}

@Composable
fun rememberBottomSheetGlassState(): ElementLiquidBlurState =
    rememberMasterGlass3dState(backdrop = null)

fun Modifier.rivoGlassSheetSurface(
    state: ElementLiquidBlurState,
    shape: Shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
): Modifier = if (state.isFeatureToggledOn) {
    this.glass3dSurface(
        shape = shape,
        config = state.glass3dConfig,
        isDark = state.isDark,
        showOuterShadow = false,
        fallbackBaseColor = if (state.isDark) Color(0xFF181A20).copy(alpha = 0.86f) else Color.White.copy(alpha = 0.90f)
    )
} else {
    this
}
