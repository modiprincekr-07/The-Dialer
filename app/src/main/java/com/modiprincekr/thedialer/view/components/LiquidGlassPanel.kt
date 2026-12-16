package com.modiprincekr.thedialer.view.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.modiprincekr.thedialer.controller.util.BlurElementConfig
import com.modiprincekr.thedialer.controller.util.LiquidGlassElementConfig
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import com.modiprincekr.thedialer.liquidglass.Backdrop
import com.modiprincekr.thedialer.liquidglass.LocalLiquidGlassBackdrop
import com.modiprincekr.thedialer.liquidglass.drawBackdrop
import com.modiprincekr.thedialer.liquidglass.effects.blur
import com.modiprincekr.thedialer.liquidglass.effects.colorControls
import com.modiprincekr.thedialer.liquidglass.effects.lens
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

    val alpha = if (isGlassActive) 0.34f else 0.48f
    val baseFill = tintColor.copy(alpha = alpha)

    val borderBrush = Brush.linearGradient(
        listOf(
            Color.White.copy(alpha = 0.55f),
            accentColor.copy(alpha = 0.35f),
            Color.White.copy(alpha = 0.25f)
        )
    )

    Box(
        modifier = modifier
            .clip(shape)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
    ) {
        // 1. Frosted Blur Backdrop (on API 31+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurRadius > 0.dp && isBlurActive) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .blur(radius = blurRadius)
                    .background(baseFill)
            )
        } else {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(baseFill)
            )
        }

        // 2. Specular Liquid Lens Rim / Sheen
        if (showSpecularSheen) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.38f),
                                Color.White.copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        // 3. Foreground content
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
        backdrop = backdrop
    )
}

/**
 * Applies the shared Liquid Glass refraction or Blur `drawBackdrop` modifier consistently
 * across all App Look skins.
 */
fun Modifier.applyElementLiquidBlur(
    state: ElementLiquidBlurState,
    shape: Shape,
    highlight: (() -> Highlight?)? = { Highlight.Default },
    shadow: (() -> Shadow?)? = null
): Modifier {
    val backdrop = state.backdrop ?: return this
    return when {
        state.useLiquidGlass -> this.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                val d = density
                colorControls(brightness = state.lgConfig.brightness, saturation = state.lgConfig.saturation)
                if (state.lgConfig.blurRadiusDp > 0f) blur(state.lgConfig.blurRadiusDp * d)
                lens(
                    refractionHeight = state.lgConfig.refractionHeightDp * d,
                    refractionAmount = state.lgConfig.refractionAmountDp * d,
                    chromaticAberration = state.lgConfig.chromaticAberration,
                    depthEffect = state.lgConfig.depthEffect
                )
            },
            highlight = highlight,
            shadow = shadow
        )
        state.useBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> this.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                val d = density
                colorControls(saturation = state.blurConfig.saturation)
                if (state.blurConfig.blurRadiusDp > 0f) blur(state.blurConfig.blurRadiusDp * d)
            },
            highlight = highlight,
            shadow = shadow
        )
        else -> this
    }
}
