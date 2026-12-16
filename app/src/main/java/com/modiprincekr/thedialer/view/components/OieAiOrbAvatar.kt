package com.modiprincekr.thedialer.view.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Custom Canvas avatar for "Oie Ai":
 * - Deep royal-blue / indigo glowing sphere (#2B32FF -> #5E6BFF radial gradient + soft outer halo)
 * - Two crisp vertical white pill-shaped eyes (#FFFFFF) that blink naturally and gently pulse
 *   whenever Oie Ai is thinking or listening.
 */
@Composable
fun OieAiOrbAvatar(
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    isThinking: Boolean = false,
    isListening: Boolean = false
) {
    val active = isThinking || isListening
    val transition = rememberInfiniteTransition(label = "oieAiOrbPulse")
    val pulse by transition.animateFloat(
        initialValue = if (active) 0.92f else 0.97f,
        targetValue = if (active) 1.12f else 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (active) 700 else 1900,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "haloPulse"
    )

    val eyeBlinkScale = remember { Animatable(1f) }
    LaunchedEffect(active) {
        while (true) {
            delay(if (active) 1600L else 3600L)
            eyeBlinkScale.animateTo(0.18f, tween(95))
            eyeBlinkScale.animateTo(1f, tween(130))
        }
    }

    Canvas(modifier = modifier.size(size)) {
        val canvasMin = this.size.minDimension
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val orbRadius = canvasMin * 0.39f * if (active) (0.96f + (pulse - 0.92f) * 0.16f) else 1f
        val haloRadius = canvasMin * 0.50f * pulse

        // Soft glowing outer halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF5E6BFF).copy(alpha = if (active) 0.62f else 0.42f),
                    Color(0xFF2B32FF).copy(alpha = if (active) 0.28f else 0.18f),
                    Color.Transparent
                ),
                center = center,
                radius = haloRadius
            ),
            radius = haloRadius,
            center = center
        )

        // Core royal-blue / indigo orb gradient
        val highlightCenter = Offset(center.x - orbRadius * 0.28f, center.y - orbRadius * 0.30f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF5E6BFF),
                    Color(0xFF2B32FF),
                    Color(0xFF1A1FBF)
                ),
                center = highlightCenter,
                radius = orbRadius * 1.35f
            ),
            radius = orbRadius,
            center = center
        )

        // Two crisp vertical white pill-shaped eyes
        val eyeWidth = orbRadius * 0.22f
        val baseEyeHeight = orbRadius * 0.56f
        val eyeHeight = (baseEyeHeight * eyeBlinkScale.value).coerceAtLeast(eyeWidth)
        val eyeOffsetX = orbRadius * 0.25f
        val eyeTop = center.y - (eyeHeight / 2f)
        val cornerRadius = CornerRadius(eyeWidth / 2f, eyeWidth / 2f)

        // Left eye
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(center.x - eyeOffsetX - eyeWidth / 2f, eyeTop),
            size = Size(eyeWidth, eyeHeight),
            cornerRadius = cornerRadius
        )
        // Right eye
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(center.x + eyeOffsetX - eyeWidth / 2f, eyeTop),
            size = Size(eyeWidth, eyeHeight),
            cornerRadius = cornerRadius
        )
    }
}
