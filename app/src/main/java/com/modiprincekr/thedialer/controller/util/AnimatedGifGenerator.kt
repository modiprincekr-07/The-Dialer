package com.modiprincekr.thedialer.controller.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class BuiltInGifReaction(
    val id: String,
    val title: String,
    val accentColor: Int
)

/**
 * Pure-Kotlin GIF89a multi-frame encoder & procedural reaction GIF generator.
 * Generates looping 240x240 animated GIFs (10 smooth frames) and caches them in
 * `context.cacheDir/built_in_gifs/`.
 */
object AnimatedGifGenerator {

    private const val GIF_SIZE = 240
    private const val FRAME_COUNT = 10
    private const val FRAME_DELAY_CS = 8 // 80ms per frame (~12.5 fps)
    private const val TRANSPARENT_INDEX = 255
    private const val CACHE_VERSION = 1

    private val generationMutex = Mutex()

    val reactions: List<BuiltInGifReaction> = listOf(
        BuiltInGifReaction("heart_pulse", "Heart Pulse", 0xFFE91E63.toInt()),
        BuiltInGifReaction("laughing", "Laughing", 0xFFFFB300.toInt()),
        BuiltInGifReaction("party_confetti", "Party Confetti", 0xFFAB47BC.toInt()),
        BuiltInGifReaction("thumbs_up", "Thumbs Up", 0xFF29B6F6.toInt()),
        BuiltInGifReaction("fire", "Fire", 0xFFFF5722.toInt()),
        BuiltInGifReaction("clapping", "Clapping", 0xFFFFCA28.toInt()),
        BuiltInGifReaction("shocked", "Shocked", 0xFFFF7043.toInt()),
        BuiltInGifReaction("sad_tears", "Sad Tears", 0xFF42A5F5.toInt()),
        BuiltInGifReaction("cool_shades", "Cool Shades", 0xFF26C6DA.toInt()),
        BuiltInGifReaction("100_percent", "100%", 0xFFEF5350.toInt())
    )

    fun getGifDir(context: Context): File =
        File(context.cacheDir, "built_in_gifs").apply { mkdirs() }

    fun getCachedGifFile(context: Context, reactionId: String): File =
        File(getGifDir(context), "${reactionId}_v$CACHE_VERSION.gif")

    suspend fun ensureAllGenerated(context: Context): Map<String, File> = withContext(Dispatchers.IO) {
        generationMutex.withLock {
            val result = linkedMapOf<String, File>()
            for (reaction in reactions) {
                val outFile = getCachedGifFile(context, reaction.id)
                if (!outFile.exists() || outFile.length() < 128L) {
                    generateReactionGif(reaction, outFile)
                }
                result[reaction.id] = outFile
            }
            result
        }
    }

    suspend fun ensureReactionGif(context: Context, reactionId: String): File? = withContext(Dispatchers.IO) {
        val reaction = reactions.firstOrNull { it.id == reactionId } ?: return@withContext null
        generationMutex.withLock {
            val outFile = getCachedGifFile(context, reaction.id)
            if (!outFile.exists() || outFile.length() < 128L) {
                generateReactionGif(reaction, outFile)
            }
            outFile
        }
    }

    private fun generateReactionGif(reaction: BuiltInGifReaction, outFile: File) {
        val tempFile = File(outFile.parentFile, "${outFile.name}.tmp")
        val bitmap = Bitmap.createBitmap(GIF_SIZE, GIF_SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val pixels = IntArray(GIF_SIZE * GIF_SIZE)

        try {
            BufferedOutputStream(FileOutputStream(tempFile), 16384).use { bos ->
                val encoder = Gif89aEncoder(GIF_SIZE, GIF_SIZE, bos)
                encoder.writeHeaderAndGlobalColorTable()
                encoder.writeNetscapeLoopExtension()

                for (frameIdx in 0 until FRAME_COUNT) {
                    val progress = frameIdx.toFloat() / FRAME_COUNT.toFloat()
                    canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
                    drawReactionFrame(canvas, reaction, progress)
                    bitmap.getPixels(pixels, 0, GIF_SIZE, 0, 0, GIF_SIZE, GIF_SIZE)
                    encoder.writeFrame(pixels, FRAME_DELAY_CS)
                }

                encoder.finish()
            }
            if (outFile.exists()) outFile.delete()
            tempFile.renameTo(outFile)
        } finally {
            if (tempFile.exists()) tempFile.delete()
            bitmap.recycle()
        }
    }

    private fun drawReactionFrame(
        canvas: Canvas,
        reaction: BuiltInGifReaction,
        t: Float
    ) {
        val w = GIF_SIZE.toFloat()
        val h = GIF_SIZE.toFloat()
        val cx = w * 0.5f
        val cy = h * 0.5f
        val phase = (t * 2.0 * PI).toFloat()

        // Crisp dark badge backdrop with transparent outer corners
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy * 0.85f, w * 0.62f,
                intArrayOf(blendWithDark(reaction.accentColor, 0.34f), 0xFF151824.toInt()),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        val cardRect = RectF(10f, 10f, w - 10f, h - 10f)
        canvas.drawRoundRect(cardRect, 46f, 46f, bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = withAlpha(reaction.accentColor, 110)
        }
        canvas.drawRoundRect(RectF(12f, 12f, w - 12f, h - 12f), 44f, 44f, borderPaint)

        when (reaction.id) {
            "heart_pulse" -> drawHeartPulse(canvas, cx, cy, phase)
            "laughing" -> drawLaughing(canvas, cx, cy, phase)
            "party_confetti" -> drawPartyConfetti(canvas, cx, cy, t, phase)
            "thumbs_up" -> drawThumbsUp(canvas, cx, cy, phase)
            "fire" -> drawFire(canvas, cx, cy, t, phase)
            "clapping" -> drawClapping(canvas, cx, cy, phase)
            "shocked" -> drawShocked(canvas, cx, cy, phase)
            "sad_tears" -> drawSadTears(canvas, cx, cy, t, phase)
            "cool_shades" -> drawCoolShades(canvas, cx, cy, t, phase)
            "100_percent" -> drawHundredPercent(canvas, cx, cy, t, phase)
        }
    }

    private fun drawHeartPulse(canvas: Canvas, cx: Float, cy: Float, phase: Float) {
        val pulse = 1f + 0.14f * sin(phase).coerceAtLeast(-0.4f)
        val echoAlpha = ((1f - (sin(phase) * 0.5f + 0.5f)) * 150).toInt().coerceIn(25, 160)

        // Outer ripple ring
        val ringRadius = 56f + 28f * (sin(phase) * 0.5f + 0.5f)
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = Color.argb(echoAlpha, 255, 82, 130)
        }
        canvas.drawCircle(cx, cy, ringRadius, ringPaint)

        // Main heart
        canvas.save()
        canvas.translate(cx, cy + 8f)
        canvas.scale(pulse, pulse)
        val heartPath = buildHeartPath(112f)
        val heartPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, -55f, 0f, 55f,
                0xFFFF4D7E.toInt(), 0xFFD5004F.toInt(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(heartPath, heartPaint)

        val shinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(145, 255, 255, 255)
        }
        canvas.drawOval(RectF(-34f, -34f, -14f, -16f), shinePaint)
        canvas.restore()

        // Orbiting sparkles
        val sparkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFD54F.toInt() }
        for (i in 0 until 3) {
            val angle = phase + i * (2f * PI.toFloat() / 3f)
            val sx = cx + cos(angle) * 76f
            val sy = cy + sin(angle) * 72f
            drawSparkleStar(canvas, sx, sy, 8f + 3f * sin(phase + i), sparkPaint)
        }
    }

    private fun drawLaughing(canvas: Canvas, cx: Float, cy: Float, phase: Float) {
        val bounceY = -8f * kotlin.math.abs(sin(phase))
        val tilt = 7f * sin(phase)

        canvas.save()
        canvas.translate(cx, cy + bounceY)
        canvas.rotate(tilt)

        drawEmojiFaceBase(canvas, 68f)

        // Happy curved > < eyes
        val featurePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF3E2723.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 6.5f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val leftEye = Path().apply {
            moveTo(-36f, -20f)
            lineTo(-16f, -10f)
            lineTo(-36f, 0f)
        }
        val rightEye = Path().apply {
            moveTo(36f, -20f)
            lineTo(16f, -10f)
            lineTo(36f, 0f)
        }
        canvas.drawPath(leftEye, featurePaint)
        canvas.drawPath(rightEye, featurePaint)

        // Open laughing mouth
        val mouthPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF4E1E16.toInt() }
        val mouthPath = Path().apply {
            moveTo(-38f, 12f)
            lineTo(38f, 12f)
            quadTo(34f, 52f, 0f, 52f)
            quadTo(-34f, 52f, -38f, 12f)
            close()
        }
        canvas.drawPath(mouthPath, mouthPaint)

        // Teeth strip & tongue
        val teethPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(RectF(-30f, 12f, 30f, 22f), 4f, 4f, teethPaint)
        val tonguePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFF5277.toInt() }
        canvas.drawOval(RectF(-18f, 32f, 18f, 50f), tonguePaint)

        // Animated flying joy tears
        val tearOffset = 10f * (sin(phase) * 0.5f + 0.5f)
        val tearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF4FC3F7.toInt() }
        drawTearDrop(canvas, -54f - tearOffset, 2f + tearOffset * 0.4f, -35f, tearPaint)
        drawTearDrop(canvas, 54f + tearOffset, 2f + tearOffset * 0.4f, 35f, tearPaint)

        canvas.restore()
    }

    private fun drawPartyConfetti(canvas: Canvas, cx: Float, cy: Float, t: Float, phase: Float) {
        val confettiColors = intArrayOf(
            0xFFFF4081.toInt(), 0xFFFFD740.toInt(), 0xFF40C4FF.toInt(),
            0xFF69F0AE.toInt(), 0xFFFF6E40.toInt()
        )
        val confettiPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until 12) {
            val localT = (t + i * 0.17f) % 1f
            val angle = -2.2f + i * 0.36f
            val dist = 26f + localT * 78f
            val px = cx - 10f + cos(angle) * dist
            val py = cy + 10f + sin(angle) * dist + localT * localT * 22f
            confettiPaint.color = confettiColors[i % confettiColors.size]
            canvas.save()
            canvas.translate(px, py)
            canvas.rotate(localT * 360f + i * 35f)
            if (i % 2 == 0) {
                canvas.drawRoundRect(RectF(-7f, -3.5f, 7f, 3.5f), 2f, 2f, confettiPaint)
            } else {
                canvas.drawCircle(0f, 0f, 5f, confettiPaint)
            }
            canvas.restore()
        }

        // Party popper cone
        val recoil = 4f * sin(phase)
        canvas.save()
        canvas.translate(cx - 24f - recoil, cy + 28f + recoil)
        canvas.rotate(-38f)
        val conePath = Path().apply {
            moveTo(-26f, 34f)
            lineTo(0f, -36f)
            lineTo(26f, 34f)
            close()
        }
        val conePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(-26f, 0f, 26f, 0f, 0xFFFFCA28.toInt(), 0xFFFF7043.toInt(), Shader.TileMode.CLAMP)
        }
        canvas.drawPath(conePath, conePaint)
        val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFEC407A.toInt() }
        canvas.drawRoundRect(RectF(-15f, -4f, 15f, 6f), 3f, 3f, stripePaint)
        canvas.restore()
    }

    private fun drawThumbsUp(canvas: Canvas, cx: Float, cy: Float, phase: Float) {
        val lift = -9f * kotlin.math.abs(sin(phase))
        val tilt = -10f * sin(phase)

        // Radiating burst rays
        val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF4FC3F7.toInt()
            strokeWidth = 4.5f
            strokeCap = Paint.Cap.ROUND
        }
        val rayReach = 64f + 12f * kotlin.math.abs(sin(phase))
        for (i in 0 until 6) {
            val a = -2.5f + i * 0.45f
            canvas.drawLine(
                cx + cos(a) * (rayReach - 14f),
                cy + sin(a) * (rayReach - 14f),
                cx + cos(a) * rayReach,
                cy + sin(a) * rayReach,
                rayPaint
            )
        }

        canvas.save()
        canvas.translate(cx, cy + 8f + lift)
        canvas.rotate(tilt)

        // Cuff
        val cuffPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1976D2.toInt() }
        canvas.drawRoundRect(RectF(-52f, -6f, -24f, 44f), 8f, 8f, cuffPaint)

        // Golden hand + thumb
        val handPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, -58f, 0f, 46f, 0xFFFFE082.toInt(), 0xFFFFA726.toInt(), Shader.TileMode.CLAMP)
        }
        val thumbPath = Path().apply {
            moveTo(-22f, -6f)
            quadTo(-10f, -26f, -6f, -52f)
            quadTo(-2f, -66f, 12f, -60f)
            quadTo(20f, -52f, 12f, -18f)
            lineTo(38f, -18f)
            quadTo(50f, -18f, 48f, -4f)
            quadTo(50f, 12f, 44f, 24f)
            quadTo(44f, 44f, 26f, 44f)
            lineTo(-22f, 44f)
            close()
        }
        canvas.drawPath(thumbPath, handPaint)

        val fingerLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE65100.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 3f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(22f, -2f, 42f, -2f, fingerLinePaint)
        canvas.drawLine(22f, 14f, 42f, 14f, fingerLinePaint)
        canvas.drawLine(20f, 29f, 38f, 29f, fingerLinePaint)

        canvas.restore()
    }

    private fun drawFire(canvas: Canvas, cx: Float, cy: Float, t: Float, phase: Float) {
        val sway = 8f * sin(phase)
        val heightBoost = 10f * sin(phase * 2f)

        // Outer flame
        val outerPath = Path().apply {
            moveTo(cx, cy + 70f)
            cubicTo(cx - 64f, cy + 66f, cx - 64f, cy - 6f, cx - 18f, cy - 42f)
            cubicTo(cx - 8f, cy - 64f, cx + sway, cy - 82f - heightBoost, cx + sway * 0.6f, cy - 82f - heightBoost)
            cubicTo(cx + 26f, cy - 52f, cx + 66f, cy - 10f, cx + 56f, cy + 44f)
            cubicTo(cx + 48f, cy + 68f, cx + 18f, cy + 70f, cx, cy + 70f)
            close()
        }
        val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(cx, cy - 80f, cx, cy + 70f, 0xFFFF9100.toInt(), 0xFFD50000.toInt(), Shader.TileMode.CLAMP)
        }
        canvas.drawPath(outerPath, outerPaint)

        // Inner bright flame
        val innerPath = Path().apply {
            moveTo(cx, cy + 66f)
            cubicTo(cx - 34f, cy + 64f, cx - 34f, cy + 16f, cx - 8f, cy - 14f)
            cubicTo(cx, cy - 34f - heightBoost * 0.5f, cx + sway * 0.8f, cy - 36f, cx + 16f, cy - 8f)
            cubicTo(cx + 36f, cy + 20f, cx + 30f, cy + 64f, cx, cy + 66f)
            close()
        }
        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(cx, cy - 36f, cx, cy + 66f, 0xFFFFFF8D.toInt(), 0xFFFFAB00.toInt(), Shader.TileMode.CLAMP)
        }
        canvas.drawPath(innerPath, innerPaint)

        // Rising embers
        val emberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFD180.toInt() }
        for (i in 0 until 4) {
            val lt = (t + i * 0.25f) % 1f
            val ex = cx + sin(lt * 6f + i * 2f) * 26f
            val ey = cy - 42f - lt * 54f
            emberPaint.alpha = ((1f - lt) * 240).toInt().coerceIn(20, 240)
            canvas.drawCircle(ex, ey, 4f * (1f - lt * 0.4f), emberPaint)
        }
    }

    private fun drawClapping(canvas: Canvas, cx: Float, cy: Float, phase: Float) {
        val gap = 14f * (0.5f + 0.5f * cos(phase * 2f))

        // Shockwave lines when hands meet
        if (gap < 7f) {
            val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFFD54F.toInt()
                strokeWidth = 4.5f
                strokeCap = Paint.Cap.ROUND
            }
            for (i in -1..1) {
                val ay = cy - 48f + i * 16f
                canvas.drawLine(cx - 22f, ay, cx - 36f, ay - 10f, rayPaint)
                canvas.drawLine(cx + 22f, ay, cx + 36f, ay - 10f, rayPaint)
            }
        }

        val handPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, -60f, 0f, 56f, 0xFFFFE082.toInt(), 0xFFFFB300.toInt(), Shader.TileMode.CLAMP)
        }
        val palmLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE65100.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }

        // Left hand
        canvas.save()
        canvas.translate(cx - 12f - gap, cy + 8f)
        canvas.rotate(-16f - gap * 0.7f)
        canvas.drawRoundRect(RectF(-18f, -48f, 18f, 44f), 16f, 16f, handPaint)
        canvas.drawRoundRect(RectF(-18f, -48f, 18f, 44f), 16f, 16f, palmLine)
        canvas.restore()

        // Right hand
        canvas.save()
        canvas.translate(cx + 12f + gap, cy + 8f)
        canvas.rotate(16f + gap * 0.7f)
        canvas.drawRoundRect(RectF(-18f, -48f, 18f, 44f), 16f, 16f, handPaint)
        canvas.drawRoundRect(RectF(-18f, -48f, 18f, 44f), 16f, 16f, palmLine)
        canvas.restore()
    }

    private fun drawShocked(canvas: Canvas, cx: Float, cy: Float, phase: Float) {
        val jitter = 2.5f * sin(phase * 3f)
        val mouthScale = 1f + 0.16f * sin(phase)

        canvas.save()
        canvas.translate(cx + jitter, cy)
        drawEmojiFaceBase(canvas, 68f)

        // Wide eyes
        val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val pupilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF212121.toInt() }
        canvas.drawOval(RectF(-40f, -32f, -10f, 2f), whitePaint)
        canvas.drawOval(RectF(10f, -32f, 40f, 2f), whitePaint)
        canvas.drawCircle(-25f, -14f, 6.5f, pupilPaint)
        canvas.drawCircle(25f, -14f, 6.5f, pupilPaint)

        // Raised brows
        val browPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF4E342E.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 5f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(RectF(-40f, -48f, -10f, -32f), 195f, 150f, false, browPaint)
        canvas.drawArc(RectF(10f, -48f, 40f, -32f), 195f, 150f, false, browPaint)

        // Surprised O-mouth
        val mouthPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF4E1E16.toInt() }
        canvas.drawOval(
            RectF(-16f * mouthScale, 14f, 16f * mouthScale, 48f * mouthScale),
            mouthPaint
        )
        canvas.restore()

        // Exclamation lightning bolt accent
        val boltPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFD54F.toInt() }
        val bolt = Path().apply {
            moveTo(cx + 68f, cy - 68f)
            lineTo(cx + 56f, cy - 42f)
            lineTo(cx + 66f, cy - 42f)
            lineTo(cx + 54f, cy - 18f)
            lineTo(cx + 76f, cy - 48f)
            lineTo(cx + 64f, cy - 48f)
            close()
        }
        canvas.drawPath(bolt, boltPaint)
    }

    private fun drawSadTears(canvas: Canvas, cx: Float, cy: Float, t: Float, phase: Float) {
        val droopY = 4f * sin(phase)
        canvas.save()
        canvas.translate(cx, cy + droopY)
        drawEmojiFaceBase(canvas, 68f)

        // Streaming tears
        val tearStreamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF4FC3F7.toInt() }
        val streamDrop = (t * 48f) % 24f
        canvas.drawRoundRect(RectF(-34f, -8f, -20f, 44f), 7f, 7f, tearStreamPaint)
        canvas.drawRoundRect(RectF(20f, -8f, 34f, 44f), 7f, 7f, tearStreamPaint)
        drawTearDrop(canvas, -27f, 38f + streamDrop * 0.5f, 0f, tearStreamPaint)
        drawTearDrop(canvas, 27f, 38f + streamDrop * 0.5f, 0f, tearStreamPaint)

        // Sad eyes & frown
        val featurePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF3E2723.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 5.5f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(-38f, -14f, -16f, -10f, featurePaint)
        canvas.drawLine(38f, -14f, 16f, -10f, featurePaint)
        canvas.drawArc(RectF(-22f, 24f, 22f, 48f), 200f, 140f, false, featurePaint)

        canvas.restore()
    }

    private fun drawCoolShades(canvas: Canvas, cx: Float, cy: Float, t: Float, phase: Float) {
        val nod = 5f * sin(phase)
        canvas.save()
        canvas.translate(cx, cy + nod)
        drawEmojiFaceBase(canvas, 68f)

        // Confident smirk
        val smirkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF3E2723.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 6f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(RectF(-28f, 8f, 30f, 42f), 25f, 120f, false, smirkPaint)

        // Sunglasses
        val shadesPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF11131A.toInt() }
        canvas.drawRoundRect(RectF(-56f, -28f, -6f, 2f), 10f, 10f, shadesPaint)
        canvas.drawRoundRect(RectF(6f, -28f, 56f, 2f), 10f, 10f, shadesPaint)
        canvas.drawRect(RectF(-10f, -24f, 10f, -16f), shadesPaint)

        // Specular glint sweep across lenses
        val glintX = -56f + t * 124f
        val glintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(175, 255, 255, 255)
            strokeWidth = 6f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.save()
        val clipPath = Path().apply {
            addRoundRect(RectF(-56f, -28f, -6f, 2f), 10f, 10f, Path.Direction.CW)
            addRoundRect(RectF(6f, -28f, 56f, 2f), 10f, 10f, Path.Direction.CW)
        }
        canvas.clipPath(clipPath)
        canvas.drawLine(glintX, -32f, glintX - 18f, 6f, glintPaint)
        canvas.restore()

        canvas.restore()
    }

    private fun drawHundredPercent(canvas: Canvas, cx: Float, cy: Float, t: Float, phase: Float) {
        val scale = 1f + 0.09f * sin(phase)
        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(-8f)
        canvas.scale(scale, scale)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = 76f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            shader = LinearGradient(
                0f, -50f, 0f, 30f,
                0xFFFF5252.toInt(), 0xFFD50000.toInt(),
                Shader.TileMode.CLAMP
            )
        }
        val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = 76f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            style = Paint.Style.STROKE
            strokeWidth = 9f
            color = Color.WHITE
        }
        canvas.drawText("100", 0f, 16f, outlinePaint)
        canvas.drawText("100", 0f, 16f, textPaint)

        // Double underline
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFF5252.toInt()
            strokeWidth = 7f
            strokeCap = Paint.Cap.ROUND
        }
        val sweep = 1f - 0.15f * kotlin.math.abs(sin(phase))
        canvas.drawLine(-58f * sweep, 34f, 58f * sweep, 34f, linePaint)
        canvas.drawLine(-46f * sweep, 48f, 46f * sweep, 48f, linePaint)

        canvas.restore()

        val sparkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFD740.toInt() }
        val pulseR = 7f + 4f * sin(t * 2f * PI.toFloat())
        drawSparkleStar(canvas, cx - 70f, cy - 52f, pulseR, sparkPaint)
        drawSparkleStar(canvas, cx + 68f, cy - 44f, pulseR * 0.85f, sparkPaint)
    }

    private fun drawEmojiFaceBase(canvas: Canvas, radius: Float) {
        val facePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                -radius * 0.25f, -radius * 0.3f, radius * 1.3f,
                intArrayOf(0xFFFFEE58.toInt(), 0xFFFFB300.toInt(), 0xFFFB8C00.toInt()),
                floatArrayOf(0f, 0.7f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(0f, 0f, radius, facePaint)
    }

    private fun buildHeartPath(size: Float): Path {
        val s = size * 0.5f
        return Path().apply {
            moveTo(0f, s * 0.92f)
            cubicTo(-s * 1.15f, s * 0.2f, -s * 1.12f, -s * 0.78f, -s * 0.48f, -s * 0.88f)
            cubicTo(-s * 0.14f, -s * 0.94f, 0f, -s * 0.56f, 0f, -s * 0.45f)
            cubicTo(0f, -s * 0.56f, s * 0.14f, -s * 0.94f, s * 0.48f, -s * 0.88f)
            cubicTo(s * 1.12f, -s * 0.78f, s * 1.15f, s * 0.2f, 0f, s * 0.92f)
            close()
        }
    }

    private fun drawTearDrop(canvas: Canvas, x: Float, y: Float, rotDeg: Float, paint: Paint) {
        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(rotDeg)
        val p = Path().apply {
            moveTo(0f, -12f)
            quadraticTo(10f, 2f, 0f, 12f)
            quadraticTo(-10f, 2f, 0f, -12f)
            close()
        }
        canvas.drawPath(p, paint)
        canvas.restore()
    }

    private fun drawSparkleStar(canvas: Canvas, x: Float, y: Float, r: Float, paint: Paint) {
        val p = Path().apply {
            moveTo(x, y - r)
            quadraticTo(x, y, x + r, y)
            quadraticTo(x, y, x, y + r)
            quadraticTo(x, y, x - r, y)
            quadraticTo(x, y, x, y - r)
            close()
        }
        canvas.drawPath(p, paint)
    }

    private fun blendWithDark(color: Int, factor: Float): Int {
        val r = ((Color.red(color) * factor) + 21 * (1f - factor)).toInt().coerceIn(0, 255)
        val g = ((Color.green(color) * factor) + 24 * (1f - factor)).toInt().coerceIn(0, 255)
        val b = ((Color.blue(color) * factor) + 36 * (1f - factor)).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    /**
     * Minimal GIF89a LZW + Netscape 2.0 looping binary encoder using a fixed 256-color
     * Global Color Table (6x6x6 RGB cube + 39-step grayscale ramp + transparent index 255).
     */
    private class Gif89aEncoder(
        private val width: Int,
        private val height: Int,
        private val out: OutputStream
    ) {
        private val hashKeys = IntArray(5003)
        private val hashCodes = IntArray(5003)
        private val subBlock = ByteArray(255)
        private var subBlockLen = 0
        private var curBits = 0
        private var curAccum = 0

        fun writeHeaderAndGlobalColorTable() {
            out.write("GIF89a".toByteArray(Charsets.US_ASCII))
            writeShortLE(width)
            writeShortLE(height)
            out.write(0xF7) // GCT present, 8-bit color res, unsorted, 256 entries
            out.write(TRANSPARENT_INDEX)
            out.write(0x00) // default pixel aspect ratio

            // 0..215: 6x6x6 RGB cube
            val levels = intArrayOf(0, 51, 102, 153, 204, 255)
            for (r in levels) {
                for (g in levels) {
                    for (b in levels) {
                        out.write(r)
                        out.write(g)
                        out.write(b)
                    }
                }
            }
            // 216..254: 39-step grayscale ramp
            for (i in 0 until 39) {
                val v = (i * 255) / 38
                out.write(v)
                out.write(v)
                out.write(v)
            }
            // 255: transparent background sentinel
            out.write(0)
            out.write(0)
            out.write(0)
        }

        fun writeNetscapeLoopExtension() {
            out.write(0x21)
            out.write(0xFF)
            out.write(0x0B)
            out.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
            out.write(0x03)
            out.write(0x01)
            writeShortLE(0) // infinite loop
            out.write(0x00)
        }

        fun writeFrame(argbPixels: IntArray, delayCentiseconds: Int) {
            // Graphic Control Extension (disposal = 2 restore bg, transparent flag = 1)
            out.write(0x21)
            out.write(0xF9)
            out.write(0x04)
            out.write(0x09)
            writeShortLE(delayCentiseconds)
            out.write(TRANSPARENT_INDEX)
            out.write(0x00)

            // Image Descriptor
            out.write(0x2C)
            writeShortLE(0)
            writeShortLE(0)
            writeShortLE(width)
            writeShortLE(height)
            out.write(0x00)

            val indexed = ByteArray(argbPixels.size)
            for (i in argbPixels.indices) {
                indexed[i] = argbToPaletteIndex(argbPixels[i]).toByte()
            }
            writeLzwImageData(indexed)
        }

        fun finish() {
            out.write(0x3B) // GIF Trailer
            out.flush()
        }

        private fun argbToPaletteIndex(argb: Int): Int {
            val a = (argb ushr 24) and 0xFF
            if (a < 96) return TRANSPARENT_INDEX
            val r = (argb ushr 16) and 0xFF
            val g = (argb ushr 8) and 0xFF
            val b = argb and 0xFF
            val maxC = max(r, max(g, b))
            val minC = min(r, min(g, b))
            if (maxC - minC <= 14) {
                val lum = (r * 30 + g * 59 + b * 11) / 100
                return 216 + ((lum * 38 + 127) / 255).coerceIn(0, 38)
            }
            val rIdx = ((r * 5 + 127) / 255).coerceIn(0, 5)
            val gIdx = ((g * 5 + 127) / 255).coerceIn(0, 5)
            val bIdx = ((b * 5 + 127) / 255).coerceIn(0, 5)
            return rIdx * 36 + gIdx * 6 + bIdx
        }

        private fun writeLzwImageData(pixels: ByteArray) {
            val minCodeSize = 8
            val clearCode = 1 shl minCodeSize
            val eoiCode = clearCode + 1
            var codeSize = minCodeSize + 1
            var nextCode = eoiCode + 1

            out.write(minCodeSize)
            subBlockLen = 0
            curBits = 0
            curAccum = 0
            hashKeys.fill(-1)

            writeBits(clearCode, codeSize)

            var prefix = pixels[0].toInt() and 0xFF
            for (i in 1 until pixels.size) {
                val k = pixels[i].toInt() and 0xFF
                val combined = (prefix shl 8) or k
                var slot = (combined xor (combined ushr 11)) % hashKeys.size
                if (slot < 0) slot += hashKeys.size
                var found = false
                while (hashKeys[slot] != -1) {
                    if (hashKeys[slot] == combined) {
                        prefix = hashCodes[slot]
                        found = true
                        break
                    }
                    slot = (slot + 1) % hashKeys.size
                }
                if (!found) {
                    writeBits(prefix, codeSize)
                    if (nextCode < 4096) {
                        hashKeys[slot] = combined
                        hashCodes[slot] = nextCode
                        if (nextCode == (1 shl codeSize) && codeSize < 12) {
                            codeSize++
                        }
                        nextCode++
                    } else {
                        writeBits(clearCode, codeSize)
                        hashKeys.fill(-1)
                        codeSize = minCodeSize + 1
                        nextCode = eoiCode + 1
                    }
                    prefix = k
                }
            }

            writeBits(prefix, codeSize)
            writeBits(eoiCode, codeSize)
            flushBits()
            flushSubBlock()
            out.write(0x00) // Block Terminator
        }

        private fun writeBits(code: Int, bits: Int) {
            curAccum = curAccum or (code shl curBits)
            curBits += bits
            while (curBits >= 8) {
                emitSubBlockByte(curAccum and 0xFF)
                curAccum = curAccum ushr 8
                curBits -= 8
            }
        }

        private fun flushBits() {
            if (curBits > 0) {
                emitSubBlockByte(curAccum and 0xFF)
                curAccum = 0
                curBits = 0
            }
        }

        private fun emitSubBlockByte(b: Int) {
            subBlock[subBlockLen++] = b.toByte()
            if (subBlockLen == 255) {
                flushSubBlock()
            }
        }

        private fun flushSubBlock() {
            if (subBlockLen > 0) {
                out.write(subBlockLen)
                out.write(subBlock, 0, subBlockLen)
                subBlockLen = 0
            }
        }

        private fun writeShortLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v ushr 8) and 0xFF)
        }
    }
}
