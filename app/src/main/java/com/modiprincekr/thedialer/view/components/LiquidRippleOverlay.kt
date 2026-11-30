package com.modiprincekr.thedialer.view.components

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.modiprincekr.thedialer.controller.util.PreferenceManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.hypot

data class RippleEvent(
    val id: Long,
    val x: Float,
    val y: Float,
    val timestamp: Long = System.currentTimeMillis()
)

object LiquidRippleController {
    private val _rippleEvent = MutableStateFlow<RippleEvent?>(null)
    val rippleEvent = _rippleEvent.asStateFlow()

    private var eventCounter = 0L

    fun trigger(x: Float, y: Float) {
        _rippleEvent.value = RippleEvent(
            id = ++eventCounter,
            x = x,
            y = y
        )
    }
}

private const val AGSL_RIPPLE_SHADER = """
    uniform shader composable;
    uniform float2 center;
    uniform float progress;
    uniform float amount;
    uniform float2 resolution;

    half4 main(float2 fragCoord) {
        float2 dir = fragCoord - center;
        float dist = length(dir);
        float maxDim = length(resolution);
        float currentRadius = progress * maxDim * 0.95;
        float ringWidth = 140.0 * amount;
        float diff = dist - currentRadius;
        
        if (abs(diff) < ringWidth && dist > 1.0) {
            float normDiff = diff / ringWidth; // -1.0 to 1.0
            float wave = sin(normDiff * 3.14159265);
            float falloff = (1.0 - progress) * (1.0 - abs(normDiff));
            float displacement = wave * 32.0 * amount * falloff;
            float2 uvOffset = (dir / dist) * displacement;
            float2 sampleCoord = clamp(fragCoord + uvOffset, float2(0.0), resolution);
            return composable.eval(sampleCoord);
        }
        return composable.eval(fragCoord);
    }
"""

@Composable
fun LiquidRippleContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { PreferenceManager(context) }

    val rippleEnabled by remember {
        mutableStateOf(prefs.getBoolean(PreferenceManager.KEY_RIPPLE_ANIMATION, true))
    }
    val rippleAmount by remember {
        mutableFloatStateOf(prefs.getFloat(PreferenceManager.KEY_RIPPLE_AMOUNT, 1.0f))
    }
    val triggerSingleTap by remember {
        mutableStateOf(prefs.getBoolean(PreferenceManager.KEY_RIPPLE_TRIGGER_SINGLE_TAP, true))
    }
    val triggerLongPress by remember {
        mutableStateOf(prefs.getBoolean(PreferenceManager.KEY_RIPPLE_TRIGGER_LONG_PRESS, true))
    }
    val triggerBeforeScroll by remember {
        mutableStateOf(prefs.getBoolean(PreferenceManager.KEY_RIPPLE_TRIGGER_BEFORE_SCROLL, true))
    }
    val animationSpeed by remember {
        mutableFloatStateOf(prefs.getAnimationSpeed())
    }

    var containerSize by remember { mutableStateOf(androidx.compose.ui.geometry.Size.Zero) }
    val progressAnim = remember { Animatable(0f) }
    var currentCenter by remember { mutableStateOf(Offset.Zero) }

    val activeRipple by LiquidRippleController.rippleEvent.collectAsState()

    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(activeRipple) {
        val event = activeRipple ?: return@LaunchedEffect
        currentCenter = Offset(event.x, event.y)
        progressAnim.snapTo(0f)
        val durationMs = ((550 / animationSpeed.coerceAtLeast(0.1f)).toInt()).coerceIn(120, 1500)
        progressAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = LinearOutSlowInEasing)
        )
    }

    val progress = progressAnim.value
    val isRippleActive = rippleEnabled && progress > 0f && progress < 1f

    val runtimeShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                RuntimeShader(AGSL_RIPPLE_SHADER)
            } catch (_: Throwable) {
                null
            }
        } else null
    }

    val shaderModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && runtimeShader != null) {
        Modifier.graphicsLayer {
            if (isRippleActive && containerSize.width > 0 && containerSize.height > 0) {
                try {
                    runtimeShader.setFloatUniform("center", currentCenter.x, currentCenter.y)
                    runtimeShader.setFloatUniform("progress", progress)
                    runtimeShader.setFloatUniform("amount", rippleAmount)
                    runtimeShader.setFloatUniform("resolution", containerSize.width, containerSize.height)
                    val effect = RenderEffect.createRuntimeShaderEffect(runtimeShader, "composable")
                    renderEffect = effect.asComposeRenderEffect()
                } catch (_: Throwable) {
                    renderEffect = null
                }
            } else {
                renderEffect = null
            }
        }
    } else {
        Modifier.drawWithContent {
            drawContent()
            if (isRippleActive) {
                val maxDim = hypot(size.width, size.height) * 0.95f
                val currentRadius = progress * maxDim
                val ringStroke = 36.dp.toPx() * rippleAmount
                val alpha = (1f - progress) * 0.45f * rippleAmount.coerceAtMost(1.5f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = alpha * 0.8f),
                            Color(0xFF00BCD4).copy(alpha = alpha * 0.45f),
                            Color.Transparent
                        ),
                        center = currentCenter,
                        radius = (currentRadius + ringStroke).coerceAtLeast(1f)
                    ),
                    radius = currentRadius,
                    center = currentCenter,
                    style = Stroke(width = ringStroke)
                )
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it.toSize() }
            .pointerInput(rippleEnabled, triggerSingleTap, triggerLongPress, triggerBeforeScroll) {
                if (!rippleEnabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(pass = PointerEventPass.Initial, requireUnconsumed = false)
                    val downPos = down.position
                    var isDragOrScroll = false
                    var longPressFired = false
                    val longPressTimeout = viewConfiguration.longPressTimeoutMillis
                    val touchSlop = viewConfiguration.touchSlop
                    val startTime = System.currentTimeMillis()

                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val currentChange = event.changes.firstOrNull { it.id == down.id } ?: break
                        val elapsed = System.currentTimeMillis() - startTime

                        if (!isDragOrScroll && !longPressFired && elapsed >= longPressTimeout) {
                            if (triggerLongPress) {
                                LiquidRippleController.trigger(downPos.x, downPos.y)
                            }
                            longPressFired = true
                        }

                        val diff = (currentChange.position - downPos).getDistance()
                        if (!isDragOrScroll && diff > touchSlop) {
                            isDragOrScroll = true
                            if (triggerBeforeScroll) {
                                LiquidRippleController.trigger(currentChange.position.x, currentChange.position.y)
                            }
                        }

                        if (!currentChange.pressed) {
                            if (!isDragOrScroll && !longPressFired && triggerSingleTap) {
                                LiquidRippleController.trigger(currentChange.position.x, currentChange.position.y)
                            }
                            break
                        }
                    }
                }
            }
            .then(shaderModifier)
    ) {
        content()
    }
}
