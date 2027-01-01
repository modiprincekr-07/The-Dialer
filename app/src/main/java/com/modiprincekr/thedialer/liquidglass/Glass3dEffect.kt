package com.modiprincekr.thedialer.liquidglass

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.modiprincekr.thedialer.controller.util.BlurElementConfig
import com.modiprincekr.thedialer.controller.util.LiquidGlassElementConfig
import com.modiprincekr.thedialer.liquidglass.effects.blur
import com.modiprincekr.thedialer.liquidglass.effects.colorControlsMultiplier
import com.modiprincekr.thedialer.liquidglass.effects.lens
import com.modiprincekr.thedialer.liquidglass.highlight.Highlight
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

enum class Glass3dTextureStyle(val id: String, val label: String) {
    RICE_PAPER("rice_paper", "Rice paper"),
    EGG_SHELL("egg_shell", "Egg shell"),
    INK_JET("ink_jet", "Ink jet"),
    COARSE("coarse", "Coarse"),
    TOPOLOGY("topology", "Topology");

    companion object {
        fun fromId(id: String?): Glass3dTextureStyle =
            entries.firstOrNull { it.id == id } ?: EGG_SHELL
    }
}

@Immutable
data class Glass3dConfig(
    val textureEnabled: Boolean = true,
    val textureStyle: Glass3dTextureStyle = Glass3dTextureStyle.EGG_SHELL
)

/**
 * 100% offline procedural tileable texture generator for the 5 glass3d texture styles.
 * Each 128x128 tile uses periodic toroidal math so edges repeat seamlessly with zero allocation at draw time,
 * tuned separately for light and dark themes so grain stays refined and never muddy.
 */
object Glass3dTextureCache {
    private const val TILE_SIZE = 128
    private val cache = ConcurrentHashMap<Pair<Glass3dTextureStyle, Boolean>, ShaderBrush>()

    fun brushFor(style: Glass3dTextureStyle, isDark: Boolean): ShaderBrush =
        cache.getOrPut(style to isDark) {
            val bitmap = generateTileBitmap(style, isDark)
            val shader = ImageShader(bitmap.asImageBitmap(), TileMode.Repeated, TileMode.Repeated)
            ShaderBrush(shader)
        }

    private fun hash2d(x: Int, y: Int, seed: Int): Float {
        val wx = ((x % TILE_SIZE) + TILE_SIZE) % TILE_SIZE
        val wy = ((y % TILE_SIZE) + TILE_SIZE) % TILE_SIZE
        var n = wx * 374761393 + wy * 668265263 + seed * 1442695041
        n = (n xor (n ushr 13)) * 1274126177
        n = n xor (n ushr 16)
        return (n and 0x7FFFFFFF).toFloat() / Int.MAX_VALUE.toFloat()
    }

    private fun smoothPeriodicNoise(x: Float, y: Float, cellSize: Int, seed: Int): Float {
        val gridCount = (TILE_SIZE / cellSize).coerceAtLeast(1)
        val gx = x / cellSize.toFloat()
        val gy = y / cellSize.toFloat()
        val x0 = floor(gx).toInt()
        val y0 = floor(gy).toInt()
        val fx = gx - x0
        val fy = gy - y0
        val u = fx * fx * (3f - 2f * fx)
        val v = fy * fy * (3f - 2f * fy)

        fun gridHash(ix: Int, iy: Int): Float {
            val wx = ((ix % gridCount) + gridCount) % gridCount
            val wy = ((iy % gridCount) + gridCount) % gridCount
            return hash2d(wx, wy, seed)
        }

        val n00 = gridHash(x0, y0)
        val n10 = gridHash(x0 + 1, y0)
        val n01 = gridHash(x0, y0 + 1)
        val n11 = gridHash(x0 + 1, y0 + 1)
        val nx0 = n00 + (n10 - n00) * u
        val nx1 = n01 + (n11 - n01) * u
        return nx0 + (nx1 - nx0) * v
    }

    private fun generateTileBitmap(style: Glass3dTextureStyle, isDark: Boolean): Bitmap {
        val pixels = IntArray(TILE_SIZE * TILE_SIZE)
        val twoPiOverSize = (2.0 * PI / TILE_SIZE.toDouble()).toFloat()

        when (style) {
            Glass3dTextureStyle.RICE_PAPER -> {
                for (y in 0 until TILE_SIZE) {
                    for (x in 0 until TILE_SIZE) {
                        val fine = hash2d(x, y, 11)
                        val soft = smoothPeriodicNoise(x.toFloat(), y.toFloat(), 8, 29)
                        val u = x * twoPiOverSize
                        val v = y * twoPiOverSize
                        val fiberA = abs(sin((u * 3f + v * 5f + soft * 2.2f).toDouble())).toFloat()
                        val fiberB = abs(sin((u * 6f - v * 4f + soft * 1.8f).toDouble())).toFloat()
                        val fiber = ((1f - fiberA).coerceAtLeast(0f).let { it * it * it } +
                            (1f - fiberB).coerceAtLeast(0f).let { it * it * it }) * 0.5f
                        val intensity = (fine * 0.25f + soft * 0.20f + fiber * 0.70f).coerceIn(0f, 1f)
                        val alpha = (intensity * if (isDark) 135f else 110f).toInt().coerceIn(0, 220)
                        val r = if (isDark) 244 else 132
                        val g = if (isDark) 246 else 142
                        val b = if (isDark) 242 else 156
                        pixels[y * TILE_SIZE + x] = (alpha shl 24) or (r shl 16) or (g shl 8) or b
                    }
                }
            }

            Glass3dTextureStyle.EGG_SHELL -> {
                for (y in 0 until TILE_SIZE) {
                    for (x in 0 until TILE_SIZE) {
                        val n1 = hash2d(x, y, 101)
                        val n2 = hash2d(x + 1, y, 101)
                        val n3 = hash2d(x, y + 1, 101)
                        val n4 = hash2d(x - 1, y - 1, 101)
                        val micro = (n1 * 0.55f + (n2 + n3 + n4) * 0.15f)
                        val dimple = smoothPeriodicNoise(x.toFloat(), y.toFloat(), 4, 203)
                        val combined = micro * 0.58f + dimple * 0.42f
                        val delta = abs(combined - 0.50f) * 2f
                        val isHighlight = combined >= 0.50f
                        val shade = if (isDark) {
                            if (isHighlight) 248 else 195
                        } else {
                            if (isHighlight) 255 else 145
                        }
                        val alpha = (delta * if (isDark) 125f else 105f).toInt().coerceIn(0, 200)
                        pixels[y * TILE_SIZE + x] = (alpha shl 24) or (shade shl 16) or (shade shl 8) or shade
                    }
                }
            }

            Glass3dTextureStyle.INK_JET -> {
                for (y in 0 until TILE_SIZE) {
                    for (x in 0 until TILE_SIZE) {
                        val r = hash2d(x, y, 307)
                        val r2 = hash2d(x, y, 409)
                        val (shade, alpha) = if (isDark) {
                            when {
                                r > 0.85f -> 252 to ((r - 0.85f) / 0.15f * 165f).toInt().coerceIn(0, 180)
                                r < 0.12f -> 180 to ((0.12f - r) / 0.12f * 90f).toInt().coerceIn(0, 110)
                                r2 > 0.91f -> 235 to 75
                                else -> 220 to 8
                            }
                        } else {
                            when {
                                r > 0.86f -> 255 to ((r - 0.86f) / 0.14f * 145f).toInt().coerceIn(0, 160)
                                r < 0.11f -> 125 to ((0.11f - r) / 0.11f * 115f).toInt().coerceIn(0, 130)
                                r2 > 0.92f -> 150 to 65
                                else -> 180 to 6
                            }
                        }
                        pixels[y * TILE_SIZE + x] = (alpha shl 24) or (shade shl 16) or (shade shl 8) or shade
                    }
                }
            }

            Glass3dTextureStyle.COARSE -> {
                for (y in 0 until TILE_SIZE) {
                    for (x in 0 until TILE_SIZE) {
                        val n4 = smoothPeriodicNoise(x.toFloat(), y.toFloat(), 4, 503)
                        val n2 = smoothPeriodicNoise(x.toFloat(), y.toFloat(), 2, 607)
                        val grit = hash2d(x, y, 709)
                        val v = n4 * 0.50f + n2 * 0.32f + grit * 0.18f
                        val isLight = v >= 0.50f
                        val shade = if (isDark) {
                            if (isLight) 250 else 170
                        } else {
                            if (isLight) 255 else 130
                        }
                        val alpha = (abs(v - 0.50f) * if (isDark) 240f else 195f).toInt().coerceIn(0, 210)
                        pixels[y * TILE_SIZE + x] = (alpha shl 24) or (shade shl 16) or (shade shl 8) or shade
                    }
                }
            }

            Glass3dTextureStyle.TOPOLOGY -> {
                for (y in 0 until TILE_SIZE) {
                    for (x in 0 until TILE_SIZE) {
                        val u = x * twoPiOverSize
                        val v = y * twoPiOverSize
                        val elev = 0.45f * sin(u) * cos(v) +
                            0.28f * sin(2f * u - v + 0.6f) +
                            0.18f * cos(u + 2f * v - 0.4f) +
                            0.12f * sin(3f * u + 2f * v)
                        val bands = elev * 7.5f
                        val frac = bands - floor(bands)
                        val distToLine = abs(frac - 0.5f) * 2f
                        val lineIntensity = (1f - (distToLine / 0.18f)).coerceIn(0f, 1f)
                        val micro = hash2d(x, y, 811) * 0.10f
                        val alpha = ((lineIntensity * 0.85f + micro) * if (isDark) 175f else 135f).toInt().coerceIn(0, 200)
                        val r = if (isDark) 240 else 108
                        val g = if (isDark) 246 else 124
                        val b = if (isDark) 255 else 148
                        pixels[y * TILE_SIZE + x] = (alpha shl 24) or (r shl 16) or (g shl 8) or b
                    }
                }
            }
        }

        return Bitmap.createBitmap(pixels, TILE_SIZE, TILE_SIZE, Bitmap.Config.ARGB_8888)
    }
}

private val Glass3dRimColor = Color.hsl(205f, 0.20f, 0.90f)
private val Glass3dMaskPaint = Paint().apply {
    blendMode = BlendMode.Clear
}

/**
 * Layer 1: Automatic theme-aware backdrop filter (blur + brightness + saturation)
 * via [RenderEffect] on API 31+, plus optional liquid lens refraction.
 * Keeps Light Theme bright and crisp instead of darkening white surfaces into grey.
 */
fun BackdropEffectScope.applyGlass3dBackdropEffects(
    isDark: Boolean,
    isLiquidGlass: Boolean,
    lgConfig: LiquidGlassElementConfig? = null,
    blurConfig: BlurElementConfig? = null
) {
    if (isLiquidGlass && lgConfig != null) {
        val bMul = if (isDark) {
            (0.92f + lgConfig.brightness * 0.35f).coerceIn(0.65f, 1.12f)
        } else {
            (1.03f + lgConfig.brightness * 0.20f).coerceIn(0.94f, 1.14f)
        }
        val sMul = lgConfig.saturation.coerceIn(1.0f, 1.8f)
        colorControlsMultiplier(brightnessMultiplier = bMul, saturationMultiplier = sMul)
        if (lgConfig.blurRadiusDp > 0f) {
            blur((lgConfig.blurRadiusDp * density).coerceIn(0f, 120f))
        }
        if (lgConfig.refractionHeightDp > 0f && lgConfig.refractionAmountDp > 0f) {
            lens(
                refractionHeight = lgConfig.refractionHeightDp * density,
                refractionAmount = lgConfig.refractionAmountDp * density,
                chromaticAberration = lgConfig.chromaticAberration,
                depthEffect = lgConfig.depthEffect
            )
        }
    } else {
        val blurDp = blurConfig?.blurRadiusDp ?: 22f
        val satMul = (blurConfig?.saturation ?: if (isDark) 1.35f else 1.25f).coerceIn(1.0f, 1.8f)
        val bMul = if (isDark) 0.90f else 1.04f
        colorControlsMultiplier(brightnessMultiplier = bMul, saturationMultiplier = satMul)
        if (blurDp > 0f) {
            blur((blurDp * density).coerceIn(0f, 120f))
        }
    }
}

/**
 * Layers 2 & 3: Automatic theme-aware frosted tint + polished offline tileable texture inside [outline].
 */
fun DrawScope.drawGlass3dTintAndTexture(
    outline: Outline,
    clipPath: Path?,
    config: Glass3dConfig,
    isDark: Boolean,
    hasLiveBackdrop: Boolean,
    extraTint: Color? = null,
    fallbackBaseColor: Color? = null
) {
    val autoTint = fallbackBaseColor ?: if (isDark) {
        Color(0xFF181A20).copy(alpha = if (hasLiveBackdrop) 0.44f else 0.72f)
    } else {
        Color.White.copy(alpha = if (hasLiveBackdrop) 0.56f else 0.84f)
    }

    val canvas = drawContext.canvas
    canvas.save()
    try {
        canvas.clipOutline(outline, clipPath)
        if (autoTint.alpha > 0f) {
            drawOutline(outline = outline, color = autoTint)
        }
        if (extraTint != null && extraTint.alpha > 0f) {
            drawOutline(outline = outline, color = extraTint)
        }
        if (config.textureEnabled) {
            val textureAlpha = if (isDark) {
                when (config.textureStyle) {
                    Glass3dTextureStyle.COARSE -> 0.09f
                    Glass3dTextureStyle.TOPOLOGY -> 0.10f
                    Glass3dTextureStyle.INK_JET -> 0.07f
                    Glass3dTextureStyle.RICE_PAPER -> 0.08f
                    Glass3dTextureStyle.EGG_SHELL -> 0.06f
                }
            } else {
                when (config.textureStyle) {
                    Glass3dTextureStyle.COARSE -> 0.065f
                    Glass3dTextureStyle.TOPOLOGY -> 0.075f
                    Glass3dTextureStyle.INK_JET -> 0.05f
                    Glass3dTextureStyle.RICE_PAPER -> 0.055f
                    Glass3dTextureStyle.EGG_SHELL -> 0.045f
                }
            }
            drawOutline(
                outline = outline,
                brush = Glass3dTextureCache.brushFor(config.textureStyle, isDark),
                alpha = textureAlpha
            )
        }
    } finally {
        canvas.restore()
    }
}

/**
 * Layer 4b: Crisp inner specular highlight along top-left edges + clean hairline definition
 * so light-theme white glass pills stay sharp and legible over bright backgrounds.
 */
fun DrawScope.drawGlass3dInnerRim(
    outline: Outline,
    clipPath: Path?,
    isDark: Boolean
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return

    val rimBrush = if (isDark) {
        Brush.linearGradient(
            0.0f to Glass3dRimColor.copy(alpha = 0.48f),
            0.30f to Glass3dRimColor.copy(alpha = 0.18f),
            0.68f to Glass3dRimColor.copy(alpha = 0.06f),
            1.0f to Glass3dRimColor.copy(alpha = 0.16f),
            start = Offset.Zero,
            end = Offset(w, h)
        )
    } else {
        Brush.linearGradient(
            0.0f to Color.White.copy(alpha = 0.92f),
            0.35f to Color.White.copy(alpha = 0.55f),
            0.70f to Color(0xFFCBD5E1).copy(alpha = 0.25f),
            1.0f to Color(0xFF94A3B8).copy(alpha = 0.22f),
            start = Offset.Zero,
            end = Offset(w, h)
        )
    }

    val canvas = drawContext.canvas
    canvas.save()
    try {
        canvas.clipOutline(outline, clipPath)
        if (!isDark) {
            // Crisp dark hairline rim for light-theme separation
            drawOutline(
                outline = outline,
                color = Color.Black.copy(alpha = 0.08f),
                style = Stroke(width = 1.6.dp.toPx())
            )
        } else {
            val bevelBrush = Brush.linearGradient(
                0.0f to Glass3dRimColor.copy(alpha = 0.14f),
                0.45f to Color.Transparent,
                1.0f to Color.Black.copy(alpha = 0.08f),
                start = Offset.Zero,
                end = Offset(w, h)
            )
            drawOutline(
                outline = outline,
                brush = bevelBrush,
                style = Stroke(width = 2.8.dp.toPx())
            )
        }
        drawOutline(
            outline = outline,
            brush = rimBrush,
            style = Stroke(width = 1.3.dp.toPx())
        )
    } finally {
        canvas.restore()
    }
}

/**
 * Layer 4a: Soft multi-layer outer drop shadow with interior cleared via [BlendMode.Clear]
 * so translucent glass never darkens inside its bounds.
 */
fun Modifier.glass3dOuterShadow(
    shape: Shape,
    isDark: Boolean = true
): Modifier = this.then(Glass3dOuterShadowElement(shape, isDark))

private class Glass3dOuterShadowElement(
    val shape: Shape,
    val isDark: Boolean
) : ModifierNodeElement<Glass3dOuterShadowNode>() {
    override fun create(): Glass3dOuterShadowNode = Glass3dOuterShadowNode(shape, isDark)

    override fun update(node: Glass3dOuterShadowNode) {
        if (node.shape != shape || node.isDark != isDark) {
            node.shape = shape
            node.isDark = isDark
            node.invalidateDraw()
        }
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "glass3dOuterShadow"
        properties["shape"] = shape
        properties["isDark"] = isDark
    }

    override fun equals(other: Any?): Boolean =
        this === other || (other is Glass3dOuterShadowElement && shape == other.shape && isDark == other.isDark)

    override fun hashCode(): Int = 31 * shape.hashCode() + isDark.hashCode()
}

private class Glass3dOuterShadowNode(
    var shape: Shape,
    var isDark: Boolean
) : DrawModifierNode, Modifier.Node() {

    override val shouldAutoInvalidate: Boolean = false
    private var shadowLayer: GraphicsLayer? = null
    private val paint = Paint()

    override fun ContentDrawScope.draw() {
        val layer = shadowLayer
        if (layer != null && size.width > 0f && size.height > 0f) {
            try {
                val ambientRadius = (if (isDark) 14.dp else 11.dp).toPx()
                val ambientOffsetY = (if (isDark) 5.dp else 4.dp).toPx()
                val contactRadius = (if (isDark) 4.dp else 3.dp).toPx()
                val contactOffsetY = 1.5.dp.toPx()
                val ambientAlpha = if (isDark) 0.16f else 0.08f
                val contactAlpha = if (isDark) 0.10f else 0.05f

                val pad = ambientRadius * 2.5f
                val layerSize = IntSize(
                    ceil(size.width + pad * 2f).toInt().coerceAtLeast(1),
                    ceil(size.height + pad * 2f + ambientOffsetY).toInt().coerceAtLeast(1)
                )
                val outline = shape.createOutline(size, layoutDirection, this)

                layer.record(layerSize) {
                    translate(pad, pad) {
                        val canvas = drawContext.canvas
                        paint.color = Color.Black.copy(alpha = ambientAlpha)
                        paint.asFrameworkPaint().maskFilter =
                            BlurMaskFilter(ambientRadius, BlurMaskFilter.Blur.NORMAL)
                        canvas.save()
                        canvas.translate(0f, ambientOffsetY)
                        canvas.drawOutline(outline, paint)
                        canvas.restore()

                        paint.color = Color.Black.copy(alpha = contactAlpha)
                        paint.asFrameworkPaint().maskFilter =
                            BlurMaskFilter(contactRadius, BlurMaskFilter.Blur.NORMAL)
                        canvas.save()
                        canvas.translate(0f, contactOffsetY)
                        canvas.drawOutline(outline, paint)
                        canvas.restore()

                        canvas.drawOutline(outline, Glass3dMaskPaint)
                    }
                }
                translate(-pad, -pad) {
                    drawLayer(layer)
                }
            } catch (_: Throwable) {
                // Safe shadow fallback
            }
        }
        drawContent()
    }

    override fun onAttach() {
        shadowLayer = requireGraphicsContext().createGraphicsLayer().apply {
            compositingStrategy = CompositingStrategy.Offscreen
        }
    }

    override fun onDetach() {
        shadowLayer?.let { requireGraphicsContext().releaseGraphicsLayer(it) }
        shadowLayer = null
    }
}

/**
 * Full 4-layer glass modifier backed by a live [Backdrop].
 */
fun Modifier.glass3dBackdrop(
    backdrop: Backdrop,
    shape: Shape,
    config: Glass3dConfig,
    isDark: Boolean = false,
    isLiquidGlass: Boolean = true,
    lgConfig: LiquidGlassElementConfig? = null,
    blurConfig: BlurElementConfig? = null,
    showOuterShadow: Boolean = true,
    extraTint: Color? = null,
    highlight: (() -> Highlight?)? = { Highlight.Default }
): Modifier {
    val clipPath = Path()
    return this
        .then(if (showOuterShadow) glass3dOuterShadow(shape, isDark = isDark) else Modifier)
        .drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                applyGlass3dBackdropEffects(
                    isDark = isDark,
                    isLiquidGlass = isLiquidGlass,
                    lgConfig = lgConfig,
                    blurConfig = blurConfig
                )
            },
            highlight = highlight,
            shadow = null,
            onDrawSurface = {
                val outline = shape.createOutline(size, layoutDirection, this)
                drawGlass3dTintAndTexture(
                    outline = outline,
                    clipPath = if (outline is Outline.Rounded) clipPath else null,
                    config = config,
                    isDark = isDark,
                    hasLiveBackdrop = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                    extraTint = extraTint
                )
            },
            onDrawFront = {
                val outline = shape.createOutline(size, layoutDirection, this)
                drawGlass3dInnerRim(
                    outline = outline,
                    clipPath = if (outline is Outline.Rounded) clipPath else null,
                    isDark = isDark
                )
            }
        )
}

/**
 * Translucent glass surface modifier for controls without a live [Backdrop]
 * (or as the smooth API < 31 fallback): renders theme-aware frosted fill +
 * polished procedural tileable texture + soft multi-layer outer drop shadow + crisp inner rim.
 */
fun Modifier.glass3dSurface(
    shape: Shape,
    config: Glass3dConfig,
    isDark: Boolean = false,
    showOuterShadow: Boolean = true,
    extraTint: Color? = null,
    fallbackBaseColor: Color? = null
): Modifier = this
    .then(if (showOuterShadow) glass3dOuterShadow(shape, isDark = isDark) else Modifier)
    .clip(shape)
    .drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val clipPath = if (outline is Outline.Rounded) Path() else null
        onDrawWithContent {
            drawGlass3dTintAndTexture(
                outline = outline,
                clipPath = clipPath,
                config = config,
                isDark = isDark,
                hasLiveBackdrop = false,
                extraTint = extraTint,
                fallbackBaseColor = fallbackBaseColor
            )
            drawContent()
            drawGlass3dInnerRim(
                outline = outline,
                clipPath = clipPath,
                isDark = isDark
            )
        }
    }
