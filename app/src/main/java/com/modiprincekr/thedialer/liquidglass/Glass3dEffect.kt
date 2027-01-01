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
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.modiprincekr.thedialer.controller.util.LiquidGlassElementConfig
import com.modiprincekr.thedialer.liquidglass.effects.blur
import com.modiprincekr.thedialer.liquidglass.effects.colorControlsMultiplier
import com.modiprincekr.thedialer.liquidglass.effects.lens
import com.modiprincekr.thedialer.liquidglass.highlight.Highlight
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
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
    val backdropFilterEnabled: Boolean = true,
    val blurEnabled: Boolean = true,
    val blurRadius: Float = 32f,
    val brightnessEnabled: Boolean = true,
    val brightness: Float = 0.85f,
    val saturationEnabled: Boolean = true,
    val saturation: Float = 2.5f,
    val colorEnabled: Boolean = true,
    val colorAlpha: Float = 0.14f,
    val colorHue: Float = 205f,
    val colorSaturation: Float = 0.20f,
    val colorLightness: Float = 0.90f,
    val textureEnabled: Boolean = true,
    val textureStyle: Glass3dTextureStyle = Glass3dTextureStyle.EGG_SHELL
) {
    fun resolveTintColor(alphaOverride: Float? = null): Color {
        val h = colorHue.coerceIn(0f, 360f)
        val s = colorSaturation.coerceIn(0f, 1f)
        val l = colorLightness.coerceIn(0f, 1f)
        val a = (alphaOverride ?: colorAlpha).coerceIn(0f, 1f)
        return Color.hsl(hue = h, saturation = s, lightness = l, alpha = a)
    }

    fun formatHslString(): String {
        val h = colorHue.coerceIn(0f, 360f).roundToInt()
        val s = (colorSaturation.coerceIn(0f, 1f) * 100f).roundToInt()
        val l = (colorLightness.coerceIn(0f, 1f) * 100f).roundToInt()
        val a = String.format(Locale.US, "%.2f", colorAlpha.coerceIn(0f, 1f))
        return "hsl($h $s% $l% / $a)"
    }
}

/**
 * 100% offline procedural tileable texture generator for the 5 glass3d.dev styles.
 * Each 128x128 tile uses periodic toroidal math so edges repeat seamlessly with zero allocation at draw time.
 */
object Glass3dTextureCache {
    private const val TILE_SIZE = 128
    private val cache = ConcurrentHashMap<Glass3dTextureStyle, ShaderBrush>()

    fun brushFor(style: Glass3dTextureStyle): ShaderBrush =
        cache.getOrPut(style) {
            val bitmap = generateTileBitmap(style)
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

    private fun generateTileBitmap(style: Glass3dTextureStyle): Bitmap {
        val pixels = IntArray(TILE_SIZE * TILE_SIZE)
        val twoPiOverSize = (2.0 * PI / TILE_SIZE.toDouble()).toFloat()

        when (style) {
            Glass3dTextureStyle.RICE_PAPER -> {
                // Organic fibrous paper: fine warm grain + periodic criss-crossing filaments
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
                        val luma = (210 + (fine * 45f)).toInt().coerceIn(0, 255)
                        val alpha = ((fine * 0.35f + soft * 0.25f + fiber * 0.65f) * 145f).toInt().coerceIn(0, 255)
                        pixels[y * TILE_SIZE + x] = (alpha shl 24) or (luma shl 16) or (luma shl 8) or (luma - 6).coerceAtLeast(0)
                    }
                }
            }

            Glass3dTextureStyle.EGG_SHELL -> {
                // Smooth matte mineral dimples & micro-speckle
                for (y in 0 until TILE_SIZE) {
                    for (x in 0 until TILE_SIZE) {
                        val n1 = hash2d(x, y, 101)
                        val n2 = hash2d(x + 1, y, 101)
                        val n3 = hash2d(x, y + 1, 101)
                        val n4 = hash2d(x - 1, y - 1, 101)
                        val micro = (n1 * 0.55f + (n2 + n3 + n4) * 0.15f)
                        val dimple = smoothPeriodicNoise(x.toFloat(), y.toFloat(), 4, 203)
                        val combined = micro * 0.62f + dimple * 0.38f
                        val isLight = combined >= 0.48f
                        val shade = if (isLight) 248 else 26
                        val alpha = (abs(combined - 0.48f) * 240f).toInt().coerceIn(0, 220)
                        pixels[y * TILE_SIZE + x] = (alpha shl 24) or (shade shl 16) or (shade shl 8) or shade
                    }
                }
            }

            Glass3dTextureStyle.INK_JET -> {
                // Crisp high-frequency stochastic micro-droplet stipple
                for (y in 0 until TILE_SIZE) {
                    for (x in 0 until TILE_SIZE) {
                        val r = hash2d(x, y, 307)
                        val r2 = hash2d(x, y, 409)
                        val (shade, alpha) = when {
                            r > 0.84f -> 252 to ((r - 0.84f) / 0.16f * 200f).toInt().coerceIn(0, 210)
                            r < 0.15f -> 18 to ((0.15f - r) / 0.15f * 175f).toInt().coerceIn(0, 190)
                            r2 > 0.90f -> 235 to 90
                            else -> 128 to 14
                        }
                        pixels[y * TILE_SIZE + x] = (alpha shl 24) or (shade shl 16) or (shade shl 8) or shade
                    }
                }
            }

            Glass3dTextureStyle.COARSE -> {
                // Bold frosted pebble grit using multi-scale periodic value noise
                for (y in 0 until TILE_SIZE) {
                    for (x in 0 until TILE_SIZE) {
                        val n4 = smoothPeriodicNoise(x.toFloat(), y.toFloat(), 4, 503)
                        val n2 = smoothPeriodicNoise(x.toFloat(), y.toFloat(), 2, 607)
                        val grit = hash2d(x, y, 709)
                        val v = n4 * 0.50f + n2 * 0.32f + grit * 0.18f
                        val isLight = v >= 0.50f
                        val shade = if (isLight) 250 else 16
                        val alpha = (abs(v - 0.50f) * 340f).toInt().coerceIn(0, 235)
                        pixels[y * TILE_SIZE + x] = (alpha shl 24) or (shade shl 16) or (shade shl 8) or shade
                    }
                }
            }

            Glass3dTextureStyle.TOPOLOGY -> {
                // Periodic topographic elevation contour hairlines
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
                        val distToLine = abs(frac - 0.5f) * 2f // 0 at contour, 1 between
                        val lineIntensity = (1f - (distToLine / 0.18f)).coerceIn(0f, 1f)
                        val micro = hash2d(x, y, 811) * 0.14f
                        val alpha = ((lineIntensity * 0.85f + micro) * 190f).toInt().coerceIn(0, 220)
                        val shade = if (lineIntensity > 0.25f) 245 else 210
                        pixels[y * TILE_SIZE + x] = (alpha shl 24) or (shade shl 16) or (shade shl 8) or 250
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
 * Layer 1: Applies the glass3d.dev CSS `backdrop-filter` (`blur`, `brightness`, `saturation`)
 * via [RenderEffect] on API 31+, plus optional liquid lens refraction.
 */
fun BackdropEffectScope.applyGlass3dBackdropEffects(
    config: Glass3dConfig,
    refractionHeightPx: Float = 0f,
    refractionAmountPx: Float = 0f,
    chromaticAberration: Boolean = false,
    depthEffect: Boolean = false
) {
    if (config.backdropFilterEnabled) {
        val brightnessMul = if (config.brightnessEnabled) config.brightness else 1f
        val saturationMul = if (config.saturationEnabled) config.saturation else 1f
        colorControlsMultiplier(
            brightnessMultiplier = brightnessMul,
            saturationMultiplier = saturationMul
        )
        if (config.blurEnabled && config.blurRadius > 0f) {
            blur((config.blurRadius * density).coerceIn(0f, 150f))
        }
    }
    if (refractionHeightPx > 0f && refractionAmountPx > 0f) {
        lens(
            refractionHeight = refractionHeightPx,
            refractionAmount = refractionAmountPx,
            chromaticAberration = chromaticAberration,
            depthEffect = depthEffect
        )
    }
}

/**
 * Layers 2 & 3: Draws the HSL tint layer + offline tileable procedural texture inside [outline].
 */
fun DrawScope.drawGlass3dTintAndTexture(
    outline: Outline,
    clipPath: Path?,
    config: Glass3dConfig,
    extraTint: Color? = null,
    fallbackTranslucentBase: Color? = null
) {
    val canvas = drawContext.canvas
    canvas.save()
    try {
        canvas.clipOutline(outline, clipPath)
        if (fallbackTranslucentBase != null && fallbackTranslucentBase.alpha > 0f) {
            drawOutline(outline = outline, color = fallbackTranslucentBase)
        }
        if (config.colorEnabled && config.colorAlpha > 0f) {
            drawOutline(outline = outline, color = config.resolveTintColor())
        }
        if (extraTint != null && extraTint.alpha > 0f) {
            drawOutline(outline = outline, color = extraTint)
        }
        if (config.textureEnabled) {
            val textureAlpha = when (config.textureStyle) {
                Glass3dTextureStyle.COARSE -> 0.14f
                Glass3dTextureStyle.TOPOLOGY -> 0.15f
                Glass3dTextureStyle.INK_JET -> 0.11f
                Glass3dTextureStyle.RICE_PAPER -> 0.11f
                Glass3dTextureStyle.EGG_SHELL -> 0.09f
            }
            drawOutline(
                outline = outline,
                brush = Glass3dTextureCache.brushFor(config.textureStyle),
                alpha = textureAlpha
            )
        }
    } finally {
        canvas.restore()
    }
}

/**
 * Layer 4b: Crisp inner specular highlight along top-left edges (`hsl(205 20% 90%)` low-alpha rim)
 * plus subtle inner edge definition (`::after` inset).
 */
fun DrawScope.drawGlass3dInnerRim(
    outline: Outline,
    clipPath: Path?
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return

    val rimBrush = Brush.linearGradient(
        0.0f to Glass3dRimColor.copy(alpha = 0.62f),
        0.28f to Glass3dRimColor.copy(alpha = 0.24f),
        0.65f to Glass3dRimColor.copy(alpha = 0.07f),
        1.0f to Glass3dRimColor.copy(alpha = 0.20f),
        start = Offset.Zero,
        end = Offset(w, h)
    )
    val bevelBrush = Brush.linearGradient(
        0.0f to Glass3dRimColor.copy(alpha = 0.18f),
        0.45f to Color.Transparent,
        1.0f to Color.Black.copy(alpha = 0.08f),
        start = Offset.Zero,
        end = Offset(w, h)
    )

    val canvas = drawContext.canvas
    canvas.save()
    try {
        canvas.clipOutline(outline, clipPath)
        // Subtle inner bevel inset
        drawOutline(
            outline = outline,
            brush = bevelBrush,
            style = Stroke(width = 3.dp.toPx())
        )
        // Crisp top-left specular rim highlight
        drawOutline(
            outline = outline,
            brush = rimBrush,
            style = Stroke(width = 1.4.dp.toPx())
        )
    } finally {
        canvas.restore()
    }
}

/**
 * Layer 4a: Soft multi-layer outer drop shadow with interior cleared via [BlendMode.Clear]
 * so translucent glass never darkens inside its bounds.
 */
fun Modifier.glass3dOuterShadow(shape: Shape): Modifier =
    this.then(Glass3dOuterShadowElement(shape))

private class Glass3dOuterShadowElement(
    val shape: Shape
) : ModifierNodeElement<Glass3dOuterShadowNode>() {
    override fun create(): Glass3dOuterShadowNode = Glass3dOuterShadowNode(shape)

    override fun update(node: Glass3dOuterShadowNode) {
        if (node.shape != shape) {
            node.shape = shape
            node.invalidateDraw()
        }
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "glass3dOuterShadow"
        properties["shape"] = shape
    }

    override fun equals(other: Any?): Boolean =
        this === other || (other is Glass3dOuterShadowElement && shape == other.shape)

    override fun hashCode(): Int = shape.hashCode()
}

private class Glass3dOuterShadowNode(
    var shape: Shape
) : DrawModifierNode, Modifier.Node() {

    override val shouldAutoInvalidate: Boolean = false
    private var shadowLayer: GraphicsLayer? = null
    private val paint = Paint()

    override fun ContentDrawScope.draw() {
        val layer = shadowLayer
        if (layer != null && size.width > 0f && size.height > 0f) {
            try {
                val ambientRadius = 14.dp.toPx()
                val ambientOffsetY = 5.dp.toPx()
                val contactRadius = 4.dp.toPx()
                val contactOffsetY = 1.5.dp.toPx()

                val pad = ambientRadius * 2.5f
                val layerSize = IntSize(
                    ceil(size.width + pad * 2f).toInt().coerceAtLeast(1),
                    ceil(size.height + pad * 2f + ambientOffsetY).toInt().coerceAtLeast(1)
                )
                val outline = shape.createOutline(size, layoutDirection, this)

                layer.record(layerSize) {
                    translate(pad, pad) {
                        val canvas = drawContext.canvas
                        // Layer 1: Soft ambient depth shadow
                        paint.color = Color.Black.copy(alpha = 0.13f)
                        paint.asFrameworkPaint().maskFilter =
                            BlurMaskFilter(ambientRadius, BlurMaskFilter.Blur.NORMAL)
                        canvas.save()
                        canvas.translate(0f, ambientOffsetY)
                        canvas.drawOutline(outline, paint)
                        canvas.restore()

                        // Layer 2: Tighter contact drop shadow
                        paint.color = Color.Black.copy(alpha = 0.08f)
                        paint.asFrameworkPaint().maskFilter =
                            BlurMaskFilter(contactRadius, BlurMaskFilter.Blur.NORMAL)
                        canvas.save()
                        canvas.translate(0f, contactOffsetY)
                        canvas.drawOutline(outline, paint)
                        canvas.restore()

                        // Cut out the interior so glass translucency stays pure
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
 * Full 4-layer glass3d.dev modifier backed by a live [Backdrop].
 * On API 31+ applies RenderEffect backdrop blur + brightness + saturation, HSL tint,
 * procedural tileable texture, soft multi-layer outer drop shadow, and crisp top-left inner rim.
 */
fun Modifier.glass3dBackdrop(
    backdrop: Backdrop,
    shape: Shape,
    config: Glass3dConfig,
    isLiquidGlass: Boolean = true,
    lgConfig: LiquidGlassElementConfig? = null,
    showOuterShadow: Boolean = true,
    extraTint: Color? = null,
    highlight: (() -> Highlight?)? = { Highlight.Default }
): Modifier {
    val clipPath = Path()
    return this
        .then(if (showOuterShadow) glass3dOuterShadow(shape) else Modifier)
        .drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                val d = density
                val refH = if (isLiquidGlass && lgConfig != null) lgConfig.refractionHeightDp * d else 0f
                val refA = if (isLiquidGlass && lgConfig != null) lgConfig.refractionAmountDp * d else 0f
                applyGlass3dBackdropEffects(
                    config = config,
                    refractionHeightPx = refH,
                    refractionAmountPx = refA,
                    chromaticAberration = isLiquidGlass && (lgConfig?.chromaticAberration == true),
                    depthEffect = isLiquidGlass && (lgConfig?.depthEffect == true)
                )
            },
            highlight = highlight,
            shadow = null,
            onDrawSurface = {
                val outline = shape.createOutline(size, layoutDirection, this)
                val fallbackBase = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                    Glass3dRimColor.copy(alpha = 0.16f)
                } else {
                    null
                }
                drawGlass3dTintAndTexture(
                    outline = outline,
                    clipPath = if (outline is Outline.Rounded) clipPath else null,
                    config = config,
                    extraTint = extraTint,
                    fallbackTranslucentBase = fallbackBase
                )
            },
            onDrawFront = {
                val outline = shape.createOutline(size, layoutDirection, this)
                drawGlass3dInnerRim(
                    outline = outline,
                    clipPath = if (outline is Outline.Rounded) clipPath else null
                )
            }
        )
}

/**
 * Translucent glass3d.dev surface modifier for controls without a live [Backdrop]
 * (or as the smooth API < 31 fallback): renders translucent frosted fill + HSL tint +
 * procedural tileable texture + soft multi-layer outer drop shadow + crisp inner specular rim.
 */
fun Modifier.glass3dSurface(
    shape: Shape,
    config: Glass3dConfig,
    showOuterShadow: Boolean = true,
    extraTint: Color? = null,
    fallbackBaseColor: Color = Glass3dRimColor.copy(alpha = 0.18f)
): Modifier = this
    .then(if (showOuterShadow) glass3dOuterShadow(shape) else Modifier)
    .clip(shape)
    .drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val clipPath = if (outline is Outline.Rounded) Path() else null
        onDrawWithContent {
            drawGlass3dTintAndTexture(
                outline = outline,
                clipPath = clipPath,
                config = config,
                extraTint = extraTint,
                fallbackTranslucentBase = fallbackBaseColor
            )
            drawContent()
            drawGlass3dInnerRim(
                outline = outline,
                clipPath = clipPath
            )
        }
    }
