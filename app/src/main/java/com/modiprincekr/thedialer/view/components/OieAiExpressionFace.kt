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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.random.Random

/**
 * All 52 minimalist monochrome vector expressions for Oie Ai.
 * Hardcoded directly in Jetpack Compose Canvas with ZERO Settings UI or asset bloat.
 */
enum class OieExpression {
    // Row 1 (6)
    HappyTongueClosed,
    GentleSmile,
    SkepticalHalfLid,
    SparklySquiggle,
    DotSadFrown,
    SmallOhTilt,

    // Row 2 (6)
    DeadpanFlat,
    AnnoyedFrown,
    OpenHappyGrin,
    ArchPlayfulTongue,
    TallShockO,
    GrimaceInvertedD,

    // Row 3 (7)
    SleepyFrownClosed,
    ChillSquintWavy,
    CoolShadesSmirk,
    YawnClosedO,
    CatSmileW,
    CurlyCatSmirk,
    TiltedToothGrin,

    // Row 4 (7)
    WavyCheekySmile,
    CrookedWorried,
    TinyFlatLine,
    SadClosedArc,
    ChevronConfused,
    LaughRightTilt,
    FilledBiteGrimace,

    // Row 5 (7)
    CheekySideD,
    TinyDotFrown,
    PoutSmallO,
    SlantedOops,
    BeanSideSmirk,
    ArchWideGasp,
    ArchBigLaugh,

    // Row 6 (6)
    HugeOpenLaugh,
    ArchShoutYawn,
    TriangleGasp,
    CuteInvTriangle,
    BigCircleShock,
    DeadpanLongBlep,

    // Row 7 (6)
    HappyBeanGrin,
    HeartEyesLove,
    FlatSideBlep,
    LipLickSwirl,
    GiantSadFrown,
    CrookedBigOpen,

    // Row 8 (7)
    BoxySquareLaugh,
    TinyTiltGasp,
    LongGoofyTongue,
    OrganicBigLaugh,
    BigWavyUnsure,
    BoxyNotchedGrimace,
    StreamingTears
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
    OieMood.IDLE -> OieExpression.entries
    OieMood.THINKING -> listOf(
        OieExpression.SkepticalHalfLid,
        OieExpression.SmallOhTilt,
        OieExpression.ChillSquintWavy,
        OieExpression.ChevronConfused,
        OieExpression.BigWavyUnsure,
        OieExpression.DeadpanFlat
    )
    OieMood.HAPPY, OieMood.GREETING -> listOf(
        OieExpression.OpenHappyGrin,
        OieExpression.SparklySquiggle,
        OieExpression.CoolShadesSmirk,
        OieExpression.ArchBigLaugh,
        OieExpression.HugeOpenLaugh,
        OieExpression.HeartEyesLove,
        OieExpression.HappyBeanGrin,
        OieExpression.HappyTongueClosed
    )
    OieMood.ERROR, OieMood.LOW_RAM -> listOf(
        OieExpression.SlantedOops,
        OieExpression.CrookedWorried,
        OieExpression.GiantSadFrown,
        OieExpression.StreamingTears,
        OieExpression.YawnClosedO,
        OieExpression.GrimaceInvertedD
    )
    OieMood.LISTENING -> listOf(
        OieExpression.SparklySquiggle,
        OieExpression.TallShockO,
        OieExpression.CatSmileW,
        OieExpression.GentleSmile,
        OieExpression.CurlyCatSmirk
    )
    OieMood.CONFUSED -> listOf(
        OieExpression.ChevronConfused,
        OieExpression.BigWavyUnsure,
        OieExpression.SkepticalHalfLid,
        OieExpression.CrookedWorried,
        OieExpression.SmallOhTilt
    )
    OieMood.SLEEPY -> listOf(
        OieExpression.SleepyFrownClosed,
        OieExpression.YawnClosedO,
        OieExpression.TinyFlatLine,
        OieExpression.SadClosedArc
    )
    OieMood.LOVE -> listOf(
        OieExpression.HeartEyesLove,
        OieExpression.HappyBeanGrin,
        OieExpression.CatSmileW,
        OieExpression.SparklySquiggle
    )
}

/**
 * Pure vector Canvas living expression face for Oie Ai.
 * Automatically transitions across expressions with randomized dwell timing (~2.2-4.8s),
 * quick blink frames, and gentle breathing/bobbing motion.
 */
@Composable
fun OieAiExpressionFace(
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    mood: OieMood = OieMood.IDLE,
    fixedExpression: OieExpression? = null,
    inkColor: Color = LocalContentColor.current
) {
    val pool = remember(mood) { expressionsForMood(mood) }
    var currentExpression by remember(mood, fixedExpression) {
        mutableStateOf(fixedExpression ?: pool.first())
    }
    val blinkScale = remember { Animatable(1f) }
    val popScale = remember { Animatable(1f) }

    val bobTransition = rememberInfiniteTransition(label = "oieFaceBob")
    val bobY by bobTransition.animateFloat(
        initialValue = -0.025f,
        targetValue = 0.025f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (mood == OieMood.THINKING) 900 else 1850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bobY"
    )

    LaunchedEffect(mood, fixedExpression) {
        if (fixedExpression != null) {
            currentExpression = fixedExpression
            return@LaunchedEffect
        }
        val rng = Random(System.nanoTime())
        // Shuffle copy so idle visits all 52 expressions naturally before repeating
        var deck = pool.shuffled(rng).toMutableList()
        while (true) {
            val dwellMs = when (mood) {
                OieMood.THINKING, OieMood.LISTENING -> rng.nextLong(1600L, 2800L)
                else -> rng.nextLong(2200L, 4800L)
            }
            delay(dwellMs)
            // Natural blink frame before expression switch
            blinkScale.animateTo(0.14f, tween(80))
            if (deck.isEmpty()) deck = pool.shuffled(rng).toMutableList()
            val next = deck.removeAt(0)
            currentExpression = if (next == currentExpression && deck.isNotEmpty()) deck.removeAt(0) else next
            popScale.snapTo(0.92f)
            blinkScale.animateTo(1f, tween(110))
            popScale.animateTo(1f, tween(180, easing = FastOutSlowInEasing))
        }
    }

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = minOf(w, h) * popScale.value
        val cx = w / 2f
        val cy = h / 2f + h * bobY
        val strokeW = (s * 0.078f).coerceAtLeast(1.8f)
        val stroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val eyeY = cy - s * 0.14f
        val eyeX = s * 0.23f
        val mouthY = cy + s * 0.14f
        val blink = blinkScale.value

        drawOieExpression(
            expr = currentExpression,
            cx = cx,
            cy = cy,
            s = s,
            eyeX = eyeX,
            eyeY = eyeY,
            mouthY = mouthY,
            blink = blink,
            ink = inkColor,
            stroke = stroke,
            strokeW = strokeW
        )
    }
}

private fun DrawScope.drawOieExpression(
    expr: OieExpression,
    cx: Float,
    cy: Float,
    s: Float,
    eyeX: Float,
    eyeY: Float,
    mouthY: Float,
    blink: Float,
    ink: Color,
    stroke: Stroke,
    strokeW: Float
) {
    fun dotEye(x: Float, y: Float, r: Float = s * 0.055f) {
        drawOval(
            color = ink,
            topLeft = Offset(x - r, y - r * blink),
            size = Size(r * 2f, (r * 2f * blink).coerceAtLeast(strokeW * 0.7f))
        )
    }

    fun closedArcEye(x: Float, y: Float, w: Float = s * 0.15f, up: Boolean = true) {
        val p = Path().apply {
            moveTo(x - w / 2f, y)
            quadraticTo(x, if (up) y - w * 0.55f else y + w * 0.55f, x + w / 2f, y)
        }
        drawPath(p, ink, style = stroke)
    }

    fun halfLidEye(x: Float, y: Float) {
        drawLine(ink, Offset(x - s * 0.08f, y - s * 0.02f), Offset(x + s * 0.08f, y - s * 0.02f), strokeW, StrokeCap.Round)
        drawOval(ink, Offset(x - s * 0.048f, y - s * 0.015f), Size(s * 0.096f, s * 0.09f * blink))
    }

    fun flatEye(x: Float, y: Float, w: Float = s * 0.15f) {
        drawLine(ink, Offset(x - w / 2f, y), Offset(x + w / 2f, y), strokeW, StrokeCap.Round)
    }

    fun chevronEye(x: Float, y: Float, leftSide: Boolean) {
        val dir = if (leftSide) 1f else -1f
        val p = Path().apply {
            moveTo(x - dir * s * 0.06f, y - s * 0.06f)
            lineTo(x + dir * s * 0.06f, y)
            lineTo(x - dir * s * 0.06f, y + s * 0.06f)
        }
        drawPath(p, ink, style = stroke)
    }

    fun heartEye(x: Float, y: Float) {
        val hs = s * 0.09f * blink.coerceAtLeast(0.4f)
        val p = Path().apply {
            moveTo(x, y + hs * 0.85f)
            cubicTo(x - hs * 1.4f, y + hs * 0.1f, x - hs * 1.2f, y - hs * 1.1f, x, y - hs * 0.35f)
            cubicTo(x + hs * 1.2f, y - hs * 1.1f, x + hs * 1.4f, y + hs * 0.1f, x, y + hs * 0.85f)
            close()
        }
        drawPath(p, ink)
    }

    fun smileMouth(w: Float = s * 0.28f, dip: Float = s * 0.14f, y: Float = mouthY) {
        val p = Path().apply {
            moveTo(cx - w / 2f, y)
            quadraticTo(cx, y + dip, cx + w / 2f, y)
        }
        drawPath(p, ink, style = stroke)
    }

    fun frownMouth(w: Float = s * 0.26f, rise: Float = s * 0.12f, y: Float = mouthY + s * 0.06f) {
        val p = Path().apply {
            moveTo(cx - w / 2f, y)
            quadraticTo(cx, y - rise, cx + w / 2f, y)
        }
        drawPath(p, ink, style = stroke)
    }

    fun wavyMouth(w: Float = s * 0.32f, amp: Float = s * 0.055f, y: Float = mouthY) {
        val p = Path().apply {
            moveTo(cx - w / 2f, y)
            cubicTo(cx - w / 4f, y - amp, cx - w / 8f, y + amp, cx, y)
            cubicTo(cx + w / 8f, y - amp, cx + w / 4f, y + amp, cx + w / 2f, y)
        }
        drawPath(p, ink, style = stroke)
    }

    fun catWMouth(w: Float = s * 0.30f, y: Float = mouthY) {
        val p = Path().apply {
            moveTo(cx - w / 2f, y - s * 0.02f)
            quadraticTo(cx - w / 4f, y + s * 0.10f, cx, y - s * 0.02f)
            quadraticTo(cx + w / 4f, y + s * 0.10f, cx + w / 2f, y - s * 0.02f)
        }
        drawPath(p, ink, style = stroke)
    }

    fun openDMouth(w: Float = s * 0.34f, h: Float = s * 0.22f, filled: Boolean = false, y: Float = mouthY - s * 0.02f) {
        val p = Path().apply {
            moveTo(cx - w / 2f, y)
            lineTo(cx + w / 2f, y)
            quadraticTo(cx + w * 0.45f, y + h, cx, y + h)
            quadraticTo(cx - w * 0.45f, y + h, cx - w / 2f, y)
            close()
        }
        if (filled) drawPath(p, ink) else drawPath(p, ink, style = stroke)
    }

    fun tongueBlep(x: Float = cx, y: Float = mouthY + s * 0.02f, w: Float = s * 0.11f, h: Float = s * 0.13f) {
        val p = Path().apply {
            moveTo(x - w / 2f, y)
            lineTo(x - w / 2f, y + h * 0.6f)
            quadraticTo(x, y + h * 1.15f, x + w / 2f, y + h * 0.6f)
            lineTo(x + w / 2f, y)
        }
        drawPath(p, ink, style = stroke)
    }

    fun tearDrops(leftX: Float, rightX: Float, startY: Float) {
        drawRoundRect(ink.copy(alpha = 0.72f), Offset(leftX - s * 0.035f, startY), Size(s * 0.07f, s * 0.28f), CornerRadius(s * 0.035f))
        drawRoundRect(ink.copy(alpha = 0.72f), Offset(rightX - s * 0.035f, startY), Size(s * 0.07f, s * 0.28f), CornerRadius(s * 0.035f))
    }

    when (expr) {
        // Row 1 (6)
        OieExpression.HappyTongueClosed -> {
            closedArcEye(cx - eyeX, eyeY); closedArcEye(cx + eyeX, eyeY)
            smileMouth(s * 0.28f, s * 0.10f, mouthY - s * 0.02f)
            tongueBlep(cx, mouthY + s * 0.02f, s * 0.10f, s * 0.11f)
        }
        OieExpression.GentleSmile -> {
            dotEye(cx - eyeX, eyeY); dotEye(cx + eyeX, eyeY)
            smileMouth(s * 0.24f, s * 0.11f)
        }
        OieExpression.SkepticalHalfLid -> {
            halfLidEye(cx - eyeX, eyeY); halfLidEye(cx + eyeX, eyeY)
            drawLine(ink, Offset(cx - s * 0.10f, mouthY + s * 0.02f), Offset(cx + s * 0.12f, mouthY - s * 0.03f), strokeW, StrokeCap.Round)
        }
        OieExpression.SparklySquiggle -> {
            dotEye(cx - eyeX, eyeY, s * 0.068f); dotEye(cx + eyeX, eyeY, s * 0.068f)
            wavyMouth(s * 0.26f, s * 0.05f)
        }
        OieExpression.DotSadFrown -> {
            dotEye(cx - eyeX, eyeY, s * 0.042f); dotEye(cx + eyeX, eyeY, s * 0.042f)
            frownMouth(s * 0.20f, s * 0.09f)
        }
        OieExpression.SmallOhTilt -> {
            rotate(degrees = -8f, pivot = Offset(cx, cy)) {
                dotEye(cx - eyeX, eyeY); dotEye(cx + eyeX, eyeY)
                drawOval(ink, Offset(cx - s * 0.055f, mouthY - s * 0.04f), Size(s * 0.11f, s * 0.13f), style = stroke)
            }
        }

        // Row 2 (6)
        OieExpression.DeadpanFlat -> {
            flatEye(cx - eyeX, eyeY); flatEye(cx + eyeX, eyeY)
            drawLine(ink, Offset(cx - s * 0.11f, mouthY + s * 0.02f), Offset(cx + s * 0.11f, mouthY + s * 0.02f), strokeW, StrokeCap.Round)
        }
        OieExpression.AnnoyedFrown -> {
            halfLidEye(cx - eyeX, eyeY); halfLidEye(cx + eyeX, eyeY)
            frownMouth(s * 0.24f, s * 0.10f)
        }
        OieExpression.OpenHappyGrin -> {
            dotEye(cx - eyeX, eyeY); dotEye(cx + eyeX, eyeY)
            openDMouth(s * 0.34f, s * 0.20f, filled = false)
        }
        OieExpression.ArchPlayfulTongue -> {
            closedArcEye(cx - eyeX, eyeY); closedArcEye(cx + eyeX, eyeY)
            openDMouth(s * 0.28f, s * 0.14f, filled = false)
            tongueBlep(cx + s * 0.04f, mouthY + s * 0.07f, s * 0.09f, s * 0.10f)
        }
        OieExpression.TallShockO -> {
            dotEye(cx - eyeX, eyeY, s * 0.062f); dotEye(cx + eyeX, eyeY, s * 0.062f)
            drawOval(ink, Offset(cx - s * 0.075f, mouthY - s * 0.05f), Size(s * 0.15f, s * 0.24f), style = stroke)
        }
        OieExpression.GrimaceInvertedD -> {
            dotEye(cx - eyeX, eyeY); dotEye(cx + eyeX, eyeY)
            val p = Path().apply {
                moveTo(cx - s * 0.16f, mouthY + s * 0.12f)
                lineTo(cx + s * 0.16f, mouthY + s * 0.12f)
                quadraticTo(cx, mouthY - s * 0.10f, cx - s * 0.16f, mouthY + s * 0.12f)
                close()
            }
            drawPath(p, ink, style = stroke)
        }

        // Row 3 (7)
        OieExpression.SleepyFrownClosed -> {
            closedArcEye(cx - eyeX, eyeY, up = false); closedArcEye(cx + eyeX, eyeY, up = false)
            frownMouth(s * 0.20f, s * 0.08f)
        }
        OieExpression.ChillSquintWavy -> {
            flatEye(cx - eyeX, eyeY, s * 0.14f); flatEye(cx + eyeX, eyeY, s * 0.14f)
            wavyMouth(s * 0.28f, s * 0.045f)
        }
        OieExpression.CoolShadesSmirk -> {
            drawRoundRect(ink, Offset(cx - eyeX - s * 0.11f, eyeY - s * 0.065f), Size(s * 0.22f, s * 0.13f), CornerRadius(s * 0.04f))
            drawRoundRect(ink, Offset(cx + eyeX - s * 0.11f, eyeY - s * 0.065f), Size(s * 0.22f, s * 0.13f), CornerRadius(s * 0.04f))
            drawLine(ink, Offset(cx - s * 0.12f, eyeY - s * 0.02f), Offset(cx + s * 0.12f, eyeY - s * 0.02f), strokeW, StrokeCap.Round)
            val sm = Path().apply {
                moveTo(cx - s * 0.08f, mouthY + s * 0.02f)
                quadraticTo(cx + s * 0.05f, mouthY + s * 0.09f, cx + s * 0.14f, mouthY - s * 0.03f)
            }
            drawPath(sm, ink, style = stroke)
        }
        OieExpression.YawnClosedO -> {
            closedArcEye(cx - eyeX, eyeY, up = false); closedArcEye(cx + eyeX, eyeY, up = false)
            drawOval(ink, Offset(cx - s * 0.07f, mouthY - s * 0.03f), Size(s * 0.14f, s * 0.20f), style = stroke)
        }
        OieExpression.CatSmileW -> {
            dotEye(cx - eyeX, eyeY); dotEye(cx + eyeX, eyeY)
            catWMouth()
        }
        OieExpression.CurlyCatSmirk -> {
            closedArcEye(cx - eyeX, eyeY); dotEye(cx + eyeX, eyeY)
            catWMouth(s * 0.32f, mouthY + s * 0.01f)
        }
        OieExpression.TiltedToothGrin -> {
            rotate(degrees = 7f, pivot = Offset(cx, cy)) {
                dotEye(cx - eyeX, eyeY); dotEye(cx + eyeX, eyeY)
                drawRoundRect(ink, Offset(cx - s * 0.16f, mouthY - s * 0.04f), Size(s * 0.32f, s * 0.15f), CornerRadius(s * 0.06f), style = stroke)
                drawLine(ink, Offset(cx - s * 0.14f, mouthY + s * 0.035f), Offset(cx + s * 0.14f, mouthY + s * 0.035f), strokeW * 0.65f)
            }
        }

        // Row 4 (7)
        OieExpression.WavyCheekySmile -> {
            dotEye(cx - eyeX, eyeY); closedArcEye(cx + eyeX, eyeY)
            wavyMouth(s * 0.30f, s * 0.06f)
        }
        OieExpression.CrookedWorried -> {
            dotEye(cx - eyeX, eyeY + s * 0.02f); dotEye(cx + eyeX, eyeY - s * 0.02f)
            val p = Path().apply {
                moveTo(cx - s * 0.15f, mouthY + s * 0.06f)
                lineTo(cx - s * 0.04f, mouthY - s * 0.02f)
                lineTo(cx + s * 0.06f, mouthY + s * 0.05f)
                lineTo(cx + s * 0.16f, mouthY - s * 0.01f)
            }
            drawPath(p, ink, style = stroke)
        }
        OieExpression.TinyFlatLine -> {
            dotEye(cx - eyeX, eyeY, s * 0.04f); dotEye(cx + eyeX, eyeY, s * 0.04f)
            drawLine(ink, Offset(cx - s * 0.06f, mouthY + s * 0.02f), Offset(cx + s * 0.06f, mouthY + s * 0.02f), strokeW, StrokeCap.Round)
        }
        OieExpression.SadClosedArc -> {
            closedArcEye(cx - eyeX, eyeY, up = false); closedArcEye(cx + eyeX, eyeY, up = false)
            frownMouth(s * 0.24f, s * 0.11f)
        }
        OieExpression.ChevronConfused -> {
            chevronEye(cx - eyeX, eyeY, true); chevronEye(cx + eyeX, eyeY, false)
            wavyMouth(s * 0.24f, s * 0.05f)
        }
        OieExpression.LaughRightTilt -> {
            rotate(degrees = 10f, pivot = Offset(cx, cy)) {
                closedArcEye(cx - eyeX, eyeY); closedArcEye(cx + eyeX, eyeY)
                openDMouth(s * 0.34f, s * 0.22f, filled = true)
            }
        }
        OieExpression.FilledBiteGrimace -> {
            dotEye(cx - eyeX, eyeY); dotEye(cx + eyeX, eyeY)
            drawRoundRect(ink, Offset(cx - s * 0.17f, mouthY - s * 0.03f), Size(s * 0.34f, s * 0.14f), CornerRadius(s * 0.05f))
            drawLine(Color.White.copy(alpha = 0.85f), Offset(cx - s * 0.11f, mouthY + s * 0.04f), Offset(cx + s * 0.11f, mouthY + s * 0.04f), strokeW * 0.55f)
        }

        // Row 5 (7)
        OieExpression.CheekySideD -> {
            dotEye(cx - eyeX, eyeY); dotEye(cx + eyeX, eyeY)
            val p = Path().apply {
                moveTo(cx - s * 0.04f, mouthY - s * 0.02f)
                lineTo(cx + s * 0.18f, mouthY - s * 0.02f)
                quadraticTo(cx + s * 0.14f, mouthY + s * 0.18f, cx - s * 0.04f, mouthY - s * 0.02f)
                close()
            }
            drawPath(p, ink, style = stroke)
        }
        OieExpression.TinyDotFrown -> {
            dotEye(cx - eyeX, eyeY, s * 0.035f); dotEye(cx + eyeX, eyeY, s * 0.035f)
            frownMouth(s * 0.14f, s * 0.07f)
        }
        OieExpression.PoutSmallO -> {
            dotEye(cx - eyeX, eyeY); dotEye(cx + eyeX, eyeY)
            drawCircle(ink, radius = s * 0.055f, center = Offset(cx, mouthY + s * 0.02f), style = stroke)
        }
        OieExpression.SlantedOops -> {
            flatEye(cx - eyeX, eyeY - s * 0.02f, s * 0.12f); flatEye(cx + eyeX, eyeY + s * 0.02f, s * 0.12f)
            drawOval(ink, Offset(cx - s * 0.06f, mouthY), Size(s * 0.12f, s * 0.09f), style = stroke)
        }
        OieExpression.BeanSideSmirk -> {
            dotEye(cx - eyeX, eyeY); dotEye(cx + eyeX, eyeY)
            val p = Path().apply {
                moveTo(cx - s * 0.10f, mouthY + s * 0.06f)
                quadraticTo(cx + s * 0.06f, mouthY + s * 0.14f, cx + s * 0.16f, mouthY - s * 0.02f)
            }
            drawPath(p, ink, style = stroke)
        }
        OieExpression.ArchWideGasp -> {
            closedArcEye(cx - eyeX, eyeY); closedArcEye(cx + eyeX, eyeY)
            drawOval(ink, Offset(cx - s * 0.11f, mouthY - s * 0.02f), Size(s * 0.22f, s * 0.18f), style = stroke)
        }
        OieExpression.ArchBigLaugh -> {
            closedArcEye(cx - eyeX, eyeY); closedArcEye(cx + eyeX, eyeY)
            openDMouth(s * 0.42f, s * 0.24f, filled = false)
        }

        // Row 6 (6)
        OieExpression.HugeOpenLaugh -> {
            closedArcEye(cx - eyeX, eyeY, s * 0.18f); closedArcEye(cx + eyeX, eyeY, s * 0.18f)
            openDMouth(s * 0.46f, s * 0.30f, filled = true, y = mouthY - s * 0.05f)
        }
        OieExpression.ArchShoutYawn -> {
            closedArcEye(cx - eyeX, eyeY); closedArcEye(cx + eyeX, eyeY)
            drawOval(ink, Offset(cx - s * 0.12f, mouthY - s * 0.06f), Size(s * 0.24f, s * 0.28f))
        }
        OieExpression.TriangleGasp -> {
            dotEye(cx - eyeX, eyeY); dotEye(cx + eyeX, eyeY)
            val p = Path().apply {
                moveTo(cx, mouthY - s * 0.06f)
                lineTo(cx + s * 0.14f, mouthY + s * 0.16f)
                lineTo(cx - s * 0.14f, mouthY + s * 0.16f)
                close()
            }
            drawPath(p, ink, style = stroke)
        }
        OieExpression.CuteInvTriangle -> {
            dotEye(cx - eyeX, eyeY); dotEye(cx + eyeX, eyeY)
            val p = Path().apply {
                moveTo(cx - s * 0.12f, mouthY - s * 0.02f)
                lineTo(cx + s * 0.12f, mouthY - s * 0.02f)
                lineTo(cx, mouthY + s * 0.14f)
                close()
            }
            drawPath(p, ink, style = stroke)
        }
        OieExpression.BigCircleShock -> {
            drawCircle(ink, s * 0.085f, Offset(cx - eyeX, eyeY), style = stroke)
            drawCircle(ink, s * 0.085f, Offset(cx + eyeX, eyeY), style = stroke)
            drawCircle(ink, s * 0.13f, Offset(cx, mouthY + s * 0.05f), style = stroke)
        }
        OieExpression.DeadpanLongBlep -> {
            flatEye(cx - eyeX, eyeY); flatEye(cx + eyeX, eyeY)
            drawLine(ink, Offset(cx - s * 0.16f, mouthY), Offset(cx + s * 0.16f, mouthY), strokeW, StrokeCap.Round)
            tongueBlep(cx, mouthY, s * 0.11f, s * 0.18f)
        }

        // Row 7 (6)
        OieExpression.HappyBeanGrin -> {
            closedArcEye(cx - eyeX, eyeY); closedArcEye(cx + eyeX, eyeY)
            openDMouth(s * 0.36f, s * 0.22f, filled = true)
        }
        OieExpression.HeartEyesLove -> {
            heartEye(cx - eyeX, eyeY); heartEye(cx + eyeX, eyeY)
            smileMouth(s * 0.24f, s * 0.12f)
        }
        OieExpression.FlatSideBlep -> {
            dotEye(cx - eyeX, eyeY); dotEye(cx + eyeX, eyeY)
            drawLine(ink, Offset(cx - s * 0.15f, mouthY), Offset(cx + s * 0.15f, mouthY), strokeW, StrokeCap.Round)
            tongueBlep(cx + s * 0.08f, mouthY, s * 0.09f, s * 0.12f)
        }
        OieExpression.LipLickSwirl -> {
            dotEye(cx - eyeX, eyeY); closedArcEye(cx + eyeX, eyeY)
            val p = Path().apply {
                moveTo(cx - s * 0.14f, mouthY)
                quadraticTo(cx, mouthY + s * 0.12f, cx + s * 0.12f, mouthY)
                cubicTo(cx + s * 0.20f, mouthY - s * 0.06f, cx + s * 0.18f, mouthY + s * 0.12f, cx + s * 0.06f, mouthY + s * 0.08f)
            }
            drawPath(p, ink, style = stroke)
        }
        OieExpression.GiantSadFrown -> {
            dotEye(cx - eyeX, eyeY - s * 0.02f); dotEye(cx + eyeX, eyeY - s * 0.02f)
            frownMouth(s * 0.36f, s * 0.20f, mouthY + s * 0.12f)
        }
        OieExpression.CrookedBigOpen -> {
            rotate(-6f, Offset(cx, cy)) {
                dotEye(cx - eyeX, eyeY); dotEye(cx + eyeX, eyeY)
                drawRoundRect(ink, Offset(cx - s * 0.18f, mouthY - s * 0.02f), Size(s * 0.36f, s * 0.20f), CornerRadius(s * 0.09f), style = stroke)
            }
        }

        // Row 8 (7)
        OieExpression.BoxySquareLaugh -> {
            closedArcEye(cx - eyeX, eyeY); closedArcEye(cx + eyeX, eyeY)
            drawRoundRect(ink, Offset(cx - s * 0.18f, mouthY - s * 0.02f), Size(s * 0.36f, s * 0.22f), CornerRadius(s * 0.04f))
        }
        OieExpression.TinyTiltGasp -> {
            rotate(9f, Offset(cx, cy)) {
                dotEye(cx - eyeX, eyeY, s * 0.04f); dotEye(cx + eyeX, eyeY, s * 0.04f)
                drawCircle(ink, s * 0.055f, Offset(cx, mouthY + s * 0.02f), style = stroke)
            }
        }
        OieExpression.LongGoofyTongue -> {
            dotEye(cx - eyeX, eyeY, s * 0.05f); closedArcEye(cx + eyeX, eyeY)
            drawLine(ink, Offset(cx - s * 0.14f, mouthY - s * 0.01f), Offset(cx + s * 0.14f, mouthY - s * 0.01f), strokeW, StrokeCap.Round)
            tongueBlep(cx, mouthY - s * 0.01f, s * 0.12f, s * 0.24f)
        }
        OieExpression.OrganicBigLaugh -> {
            closedArcEye(cx - eyeX, eyeY); closedArcEye(cx + eyeX, eyeY)
            val p = Path().apply {
                moveTo(cx - s * 0.20f, mouthY - s * 0.02f)
                quadraticTo(cx, mouthY + s * 0.04f, cx + s * 0.20f, mouthY - s * 0.02f)
                cubicTo(cx + s * 0.24f, mouthY + s * 0.28f, cx - s * 0.24f, mouthY + s * 0.28f, cx - s * 0.20f, mouthY - s * 0.02f)
                close()
            }
            drawPath(p, ink)
        }
        OieExpression.BigWavyUnsure -> {
            halfLidEye(cx - eyeX, eyeY); halfLidEye(cx + eyeX, eyeY)
            wavyMouth(s * 0.36f, s * 0.08f)
        }
        OieExpression.BoxyNotchedGrimace -> {
            flatEye(cx - eyeX, eyeY); flatEye(cx + eyeX, eyeY)
            val p = Path().apply {
                moveTo(cx - s * 0.18f, mouthY)
                lineTo(cx + s * 0.18f, mouthY)
                lineTo(cx + s * 0.18f, mouthY + s * 0.14f)
                lineTo(cx + s * 0.06f, mouthY + s * 0.10f)
                lineTo(cx - s * 0.06f, mouthY + s * 0.14f)
                lineTo(cx - s * 0.18f, mouthY + s * 0.14f)
                close()
            }
            drawPath(p, ink, style = stroke)
        }
        OieExpression.StreamingTears -> {
            closedArcEye(cx - eyeX, eyeY, up = false); closedArcEye(cx + eyeX, eyeY, up = false)
            tearDrops(cx - eyeX, cx + eyeX, eyeY + s * 0.04f)
            frownMouth(s * 0.22f, s * 0.12f, mouthY + s * 0.10f)
        }
    }
}
