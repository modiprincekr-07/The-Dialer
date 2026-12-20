package com.modiprincekr.thedialer.view.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Custom Canvas avatar for "Oie Ai":
 * - Deep royal-blue / indigo glowing sphere (#2B32FF -> #5E6BFF radial gradient + soft outer halo)
 * - Living monochrome vector expression face powered by all 52 hardcoded [OieExpression]s
 *   (no Settings toggle, automatically transitioning with natural blinks & subtle bobbing).
 */
@Composable
fun OieAiOrbAvatar(
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    isThinking: Boolean = false,
    isListening: Boolean = false,
    mood: OieMood? = null
) {
    val resolvedMood = mood ?: when {
        isListening -> OieMood.LISTENING
        isThinking -> OieMood.THINKING
        else -> OieMood.IDLE
    }
    val active = isThinking || isListening || resolvedMood == OieMood.THINKING || resolvedMood == OieMood.LISTENING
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

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val canvasMin = this.size.minDimension
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val orbRadius = canvasMin * 0.40f * if (active) (0.96f + (pulse - 0.92f) * 0.16f) else 1f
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
        }

        // Living 52-expression monochrome vector face centered inside the orb
        OieAiExpressionFace(
            size = size * 0.62f,
            mood = resolvedMood,
            inkColor = Color.White
        )
    }
}
