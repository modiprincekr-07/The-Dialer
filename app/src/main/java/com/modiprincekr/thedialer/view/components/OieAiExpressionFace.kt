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
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.random.Random

/**
 * Exact 12 chunky, eyes-only minimalist robot/bot expressions for Oie Ai.
 * Hardcoded directly in Jetpack Compose Canvas with ZERO Settings UI or asset bloat.
 */
enum class OieExpression {
    // Row 1
    RelaxedClosed,
    WorriedTallBars,
    WinkSquintSkeptical,

    // Row 2
    AnnoyedHalfLid,
    SideGlanceSmirk,
    NeutralTallBars,

    // Row 3
    HappyArches,
    BashfulDownArcs,
    WideRoundedSquares,

    // Row 4
    DeadpanXEyes,
    BaymaxConnected,
    SqueezedTight
}

enum class OieMood {
    IDLE,
    LISTENING,
    THINKING,
    HAPPY,
    CONFUSED,
    ERROR,
    LOW_RAM,
    SLEEPY,
    GREETING,
    LOVE
}

internal fun expressionsForMood(mood: OieMood): List<OieExpression> = when (mood) {
    OieMood.IDLE -> listOf(
        OieExpression.NeutralTallBars,
        OieExpression.WideRoundedSquares,
        OieExpression.RelaxedClosed,
        OieExpression.HappyArches,
        OieExpression.BashfulDownArcs,
        OieExpression.BaymaxConnected,
        OieExpression.WinkSquintSkeptical,
        OieExpression.SideGlanceSmirk
    )
    OieMood.LISTENING -> listOf(
        OieExpression.WideRoundedSquares,
        OieExpression.NeutralTallBars,
        OieExpression.HappyArches,
        OieExpression.BaymaxConnected
    )
    OieMood.THINKING -> listOf(
        OieExpression.SideGlanceSmirk,
        OieExpression.WinkSquintSkeptical,
        OieExpression.AnnoyedHalfLid,
        OieExpression.BaymaxConnected
    )
    OieMood.HAPPY, OieMood.GREETING, OieMood.LOVE -> listOf(
        OieExpression.HappyArches,
        OieExpression.SqueezedTight,
        OieExpression.WinkSquintSkeptical,
        OieExpression.WideRoundedSquares
    )
    OieMood.CONFUSED -> listOf(
        OieExpression.WinkSquintSkeptical,
        OieExpression.SideGlanceSmirk,
        OieExpression.WorriedTallBars
    )
    OieMood.ERROR, OieMood.LOW_RAM -> listOf(
        OieExpression.DeadpanXEyes,
        OieExpression.WorriedTallBars,
        OieExpression.AnnoyedHalfLid,
        OieExpression.SqueezedTight
    )
    OieMood.SLEEPY -> listOf(
        OieExpression.RelaxedClosed,
        OieExpression.BashfulDownArcs,
        OieExpression.BaymaxConnected
    )
}

private const val VISOR_ASPECT_RATIO = 1.85f

/**
 * Renders Oie Ai's animated eyes-only visor inside a normalized ~1.85:1 box.
 * Smoothly transitions between expressions with quick blink squash/stretch,
 * gentle crossfade, and subtle idle floating bob.
 */
@Composable
fun OieAiExpressionFace(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    mood: OieMood = OieMood.IDLE,
    inkColor: Color = LocalContentColor.current
) {
    val moodPool = remember(mood) { expressionsForMood(mood) }
    var currentExpression by remember(mood) { mutableStateOf(moodPool.first()) }
    var deck by remember(mood) { mutableStateOf(moodPool.drop(1).shuffled()) }

    val blinkScaleY = remember { Animatable(1f) }
    val faceAlpha = remember { Animatable(1f) }
    val popScale = remember { Animatable(1f) }

    LaunchedEffect(mood) {
        while (true) {
            val dwellMs = when (mood) {
                OieMood.THINKING, OieMood.LISTENING -> Random.nextLong(2600L, 4200L)
                OieMood.SLEEPY -> Random.nextLong(3800L, 5200L)
                else -> Random.nextLong(2600L, 5200L)
            }
            delay(dwellMs)

            // Occasional subtle mid-dwell blink without changing expression
            if (Random.nextFloat() < 0.35f) {
                blinkScaleY.animateTo(0.12f, animationSpec = tween(85, easing = FastOutSlowInEasing))
                blinkScaleY.animateTo(1f, animationSpec = tween(120, easing = FastOutSlowInEasing))
                delay(Random.nextLong(700L, 1400L))
            }

            // Pick next expression from shuffled pool so every expression visits naturally
            if (deck.isEmpty()) {
                val basePool = if (mood == OieMood.IDLE) {
                    // Gently weight calm/friendly faces, still glancing with quirky ones
                    expressionsForMood(OieMood.IDLE) + listOf(
                        OieExpression.NeutralTallBars,
                        OieExpression.WideRoundedSquares,
                        OieExpression.HappyArches
                    )
                } else {
                    moodPool
                }
                deck = basePool.shuffled().filterNot { it == currentExpression }.ifEmpty { moodPool }
            }
            val next = deck.first()
            deck = deck.drop(1)

            // Quick blink + crossfade out
            blinkScaleY.animateTo(0.12f, animationSpec = tween(95, easing = FastOutSlowInEasing))
            faceAlpha.animateTo(0.25f, animationSpec = tween(55, easing = FastOutSlowInEasing))

            currentExpression = next

            // Open back up with gentle pop
            popScale.snapTo(0.92f)
            faceAlpha.animateTo(1f, animationSpec = tween(110, easing = FastOutSlowInEasing))
            blinkScaleY.animateTo(1f, animationSpec = tween(145, easing = FastOutSlowInEasing))
            popScale.animateTo(1f, animationSpec = tween(160, easing = FastOutSlowInEasing))
        }
    }

    val bobTransition = rememberInfiniteTransition(label = "oieFaceBob")
    val bobOffsetY by bobTransition.animateFloat(
        initialValue = -1.2f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bobY"
    )

    val visorHeight = size / VISOR_ASPECT_RATIO

    Canvas(
        modifier = modifier
            .size(width = size, height = visorHeight)
            .graphicsLayer {
                translationY = bobOffsetY * density
                scaleX = popScale.value
                scaleY = blinkScaleY.value * popScale.value
                alpha = faceAlpha.value
            }
    ) {
        drawOieEyes(expression = currentExpression, color = inkColor)
    }
}

private fun DrawScope.drawOieEyes(
    expression: OieExpression,
    color: Color
) {
    val w = size.width
    val h = size.height
    val baseStroke = (h * 0.12f).coerceAtLeast(1.8f)
    val roundStroke = Stroke(width = baseStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)

    when (expression) {
        OieExpression.RelaxedClosed -> {
            // Two wide-set thick curved closed-eye arcs drooping softly in the middle
            val stroke = Stroke(width = h * 0.115f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val leftArc = Path().apply {
                moveTo(w * 0.08f, h * 0.44f)
                quadraticTo(w * 0.25f, h * 0.72f, w * 0.42f, h * 0.49f)
            }
            val rightArc = Path().apply {
                moveTo(w * 0.58f, h * 0.49f)
                quadraticTo(w * 0.75f, h * 0.72f, w * 0.92f, h * 0.44f)
            }
            drawPath(leftArc, color = color, style = stroke)
            drawPath(rightArc, color = color, style = stroke)
        }

        OieExpression.WorriedTallBars -> {
            // Two vertical rounded-rectangle bar eyes with short arched worried brows above
            val barW = w * 0.092f
            val barH = h * 0.36f
            val cr = CornerRadius(w * 0.032f, w * 0.032f)
            val topY = h * 0.45f
            drawRoundRect(
                color = color,
                topLeft = Offset(w * 0.29f - barW / 2f, topY),
                size = Size(barW, barH),
                cornerRadius = cr
            )
            drawRoundRect(
                color = color,
                topLeft = Offset(w * 0.71f - barW / 2f, topY),
                size = Size(barW, barH),
                cornerRadius = cr
            )

            val browStroke = Stroke(width = h * 0.105f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val leftBrow = Path().apply {
                moveTo(w * 0.15f, h * 0.34f)
                quadraticTo(w * 0.25f, h * 0.20f, w * 0.38f, h * 0.18f)
            }
            val rightBrow = Path().apply {
                moveTo(w * 0.62f, h * 0.18f)
                quadraticTo(w * 0.75f, h * 0.20f, w * 0.85f, h * 0.34f)
            }
            drawPath(leftBrow, color = color, style = browStroke)
            drawPath(rightBrow, color = color, style = browStroke)
        }

        OieExpression.WinkSquintSkeptical -> {
            // Left: slanted narrow thick rounded-bar squint + smaller filled block tucked underneath inner edge
            val squintStroke = Stroke(width = h * 0.115f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawLine(
                color = color,
                start = Offset(w * 0.12f, h * 0.32f),
                end = Offset(w * 0.41f, h * 0.47f),
                strokeWidth = squintStroke.width,
                cap = StrokeCap.Round
            )
            drawRoundRect(
                color = color,
                topLeft = Offset(w * 0.22f, h * 0.50f),
                size = Size(w * 0.135f, h * 0.20f),
                cornerRadius = CornerRadius(w * 0.032f, w * 0.032f)
            )

            // Right: bold big rounded square
            val sqW = w * 0.20f
            val sqH = h * 0.39f
            drawRoundRect(
                color = color,
                topLeft = Offset(w * 0.70f - sqW / 2f, h * 0.50f - sqH / 2f),
                size = Size(sqW, sqH),
                cornerRadius = CornerRadius(w * 0.052f, w * 0.052f)
            )
        }

        OieExpression.AnnoyedHalfLid -> {
            // Chunky low-profile eyes with heavy V-lids sweeping UP outward from inner edge
            val lidStroke = Stroke(width = h * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val leftEye = Path().apply {
                moveTo(w * 0.17f, h * 0.40f)
                lineTo(w * 0.39f, h * 0.51f)
                lineTo(w * 0.39f, h * 0.68f)
                quadraticTo(w * 0.39f, h * 0.74f, w * 0.33f, h * 0.74f)
                lineTo(w * 0.23f, h * 0.74f)
                quadraticTo(w * 0.17f, h * 0.74f, w * 0.17f, h * 0.68f)
                close()
            }
            val rightEye = Path().apply {
                moveTo(w * 0.61f, h * 0.51f)
                lineTo(w * 0.83f, h * 0.40f)
                lineTo(w * 0.83f, h * 0.68f)
                quadraticTo(w * 0.83f, h * 0.74f, w * 0.77f, h * 0.74f)
                lineTo(w * 0.67f, h * 0.74f)
                quadraticTo(w * 0.61f, h * 0.74f, w * 0.61f, h * 0.68f)
                close()
            }
            drawPath(leftEye, color = color)
            drawPath(rightEye, color = color)

            // Crisp angled brow/eyelid bars sweeping upward toward outer sides
            drawLine(
                color = color,
                start = Offset(w * 0.11f, h * 0.29f),
                end = Offset(w * 0.43f, h * 0.45f),
                strokeWidth = lidStroke.width,
                cap = StrokeCap.Round
            )
            drawLine(
                color = color,
                start = Offset(w * 0.57f, h * 0.45f),
                end = Offset(w * 0.89f, h * 0.29f),
                strokeWidth = lidStroke.width,
                cap = StrokeCap.Round
            )
        }

        OieExpression.SideGlanceSmirk -> {
            // Parallel upward-slanted diagonal brow angle (low-left -> high-right)
            val browWidth = h * 0.108f
            drawLine(
                color = color,
                start = Offset(w * 0.11f, h * 0.45f),
                end = Offset(w * 0.41f, h * 0.30f),
                strokeWidth = browWidth,
                cap = StrokeCap.Round
            )
            drawRoundRect(
                color = color,
                topLeft = Offset(w * 0.22f, h * 0.47f),
                size = Size(w * 0.14f, h * 0.22f),
                cornerRadius = CornerRadius(w * 0.032f, w * 0.032f)
            )

            drawLine(
                color = color,
                start = Offset(w * 0.59f, h * 0.29f),
                end = Offset(w * 0.89f, h * 0.14f),
                strokeWidth = browWidth,
                cap = StrokeCap.Round
            )
            drawRoundRect(
                color = color,
                topLeft = Offset(w * 0.62f, h * 0.36f),
                size = Size(w * 0.16f, h * 0.36f),
                cornerRadius = CornerRadius(w * 0.038f, w * 0.038f)
            )
        }

        OieExpression.NeutralTallBars -> {
            val barW = w * 0.092f
            val barH = h * 0.48f
            val cr = CornerRadius(w * 0.034f, w * 0.034f)
            val topY = h * 0.50f - barH / 2f
            drawRoundRect(
                color = color,
                topLeft = Offset(w * 0.31f - barW / 2f, topY),
                size = Size(barW, barH),
                cornerRadius = cr
            )
            drawRoundRect(
                color = color,
                topLeft = Offset(w * 0.69f - barW / 2f, topY),
                size = Size(barW, barH),
                cornerRadius = cr
            )
        }

        OieExpression.HappyArches -> {
            val stroke = Stroke(width = h * 0.125f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val leftArch = Path().apply {
                moveTo(w * 0.12f, h * 0.65f)
                quadraticTo(w * 0.27f, h * 0.14f, w * 0.42f, h * 0.65f)
            }
            val rightArch = Path().apply {
                moveTo(w * 0.58f, h * 0.65f)
                quadraticTo(w * 0.73f, h * 0.14f, w * 0.88f, h * 0.65f)
            }
            drawPath(leftArch, color = color, style = stroke)
            drawPath(rightArch, color = color, style = stroke)
        }

        OieExpression.BashfulDownArcs -> {
            // Softer, slightly smaller downward-curving U-arcs closer together and lower than RelaxedClosed
            val stroke = Stroke(width = h * 0.108f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val leftU = Path().apply {
                moveTo(w * 0.21f, h * 0.51f)
                quadraticTo(w * 0.32f, h * 0.78f, w * 0.43f, h * 0.51f)
            }
            val rightU = Path().apply {
                moveTo(w * 0.57f, h * 0.51f)
                quadraticTo(w * 0.68f, h * 0.78f, w * 0.79f, h * 0.51f)
            }
            drawPath(leftU, color = color, style = stroke)
            drawPath(rightU, color = color, style = stroke)
        }

        OieExpression.WideRoundedSquares -> {
            val sqW = w * 0.185f
            val sqH = h * 0.35f
            val cr = CornerRadius(w * 0.064f, w * 0.064f)
            val topY = h * 0.50f - sqH / 2f
            drawRoundRect(
                color = color,
                topLeft = Offset(w * 0.30f - sqW / 2f, topY),
                size = Size(sqW, sqH),
                cornerRadius = cr
            )
            drawRoundRect(
                color = color,
                topLeft = Offset(w * 0.70f - sqW / 2f, topY),
                size = Size(sqW, sqH),
                cornerRadius = cr
            )
        }

        OieExpression.DeadpanXEyes -> {
            val dx = w * 0.092f
            val dy = h * 0.21f
            val cy = h * 0.50f
            val lx = w * 0.28f
            val rx = w * 0.72f
            val sw = h * 0.12f

            drawLine(color, Offset(lx - dx, cy - dy), Offset(lx + dx, cy + dy), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(color, Offset(lx + dx, cy - dy), Offset(lx - dx, cy + dy), strokeWidth = sw, cap = StrokeCap.Round)

            drawLine(color, Offset(rx - dx, cy - dy), Offset(rx + dx, cy + dy), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(color, Offset(rx + dx, cy - dy), Offset(rx - dx, cy + dy), strokeWidth = sw, cap = StrokeCap.Round)
        }

        OieExpression.BaymaxConnected -> {
            val cy = h * 0.50f
            val lx = w * 0.24f
            val rx = w * 0.76f
            val dotRadius = h * 0.14f
            drawLine(
                color = color,
                start = Offset(lx, cy),
                end = Offset(rx, cy),
                strokeWidth = h * 0.056f,
                cap = StrokeCap.Round
            )
            drawCircle(color = color, radius = dotRadius, center = Offset(lx, cy))
            drawCircle(color = color, radius = dotRadius, center = Offset(rx, cy))
        }

        OieExpression.SqueezedTight -> {
            val leftChevron = Path().apply {
                moveTo(w * 0.18f, h * 0.27f)
                lineTo(w * 0.37f, h * 0.50f)
                lineTo(w * 0.18f, h * 0.73f)
            }
            val rightChevron = Path().apply {
                moveTo(w * 0.82f, h * 0.27f)
                lineTo(w * 0.63f, h * 0.50f)
                lineTo(w * 0.82f, h * 0.73f)
            }
            drawPath(leftChevron, color = color, style = roundStroke)
            drawPath(rightChevron, color = color, style = roundStroke)
        }
    }
}
