package com.modiprincekr.thedialer.controller.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

enum class StickerPack(val label: String) {
    REACTIONS("Reactions"),
    LOVE("Love"),
    GREETINGS("Greetings"),
    FUN("Fun")
}

enum class StickerCutoutShape(val label: String) {
    CIRCLE("Circle"),
    SQUIRCLE("Squircle"),
    HEART("Heart"),
    STAR("Star"),
    ROUNDED_SQUARE("Rounded Square")
}

enum class StickerOutlineStyle(val label: String) {
    NONE("None"),
    WHITE_CLASSIC("White Classic"),
    PRIMARY_ACCENT("Primary Accent"),
    GOLD("Gold")
}

enum class StickerCaptionPlacement(val label: String) {
    BOTTOM("Bottom"),
    TOP("Top")
}

data class BuiltInSticker(
    val id: String,
    val label: String,
    val pack: StickerPack,
    val primaryColor: Int,
    val secondaryColor: Int,
    val styleKind: String
)

data class CustomStickerItem(
    val id: String,
    val file: File,
    val createdAt: Long
)

/**
 * Manages built-in 512x512 transparent PNG sticker packs, custom user-created stickers in
 * `filesDir/custom_stickers/`, and immediate MIME-aware caching of IME media URIs into
 * `cacheDir/mms_media/`.
 */
object SmsStickerRepository {

    private const val STICKER_SIZE_PX = 512
    private const val BUILT_IN_VERSION = 1
    private val builtInMutex = Mutex()

    val builtInStickers: List<BuiltInSticker> = listOf(
        // Reactions
        BuiltInSticker("react_lol", "LOL", StickerPack.REACTIONS, 0xFFFFB300.toInt(), 0xFFFF6F00.toInt(), "burst"),
        BuiltInSticker("react_omg", "OMG!", StickerPack.REACTIONS, 0xFFFF5252.toInt(), 0xFFD500F9.toInt(), "bubble"),
        BuiltInSticker("react_yes", "YES!", StickerPack.REACTIONS, 0xFF00E676.toInt(), 0xFF00B0FF.toInt(), "pill"),
        BuiltInSticker("react_nope", "NOPE", StickerPack.REACTIONS, 0xFFEF5350.toInt(), 0xFFC62828.toInt(), "octagon"),
        BuiltInSticker("react_nice", "NICE", StickerPack.REACTIONS, 0xFF29B6F6.toInt(), 0xFF5E35B1.toInt(), "badge"),

        // Love
        BuiltInSticker("love_heart", "LOVE U", StickerPack.LOVE, 0xFFFF4D7E.toInt(), 0xFFD5004F.toInt(), "heart"),
        BuiltInSticker("love_xoxo", "XOXO", StickerPack.LOVE, 0xFFEC407A.toInt(), 0xFFAB47BC.toInt(), "heart"),
        BuiltInSticker("love_miss", "MISS U", StickerPack.LOVE, 0xFFFF7043.toInt(), 0xFFE91E63.toInt(), "bubble"),
        BuiltInSticker("love_hug", "HUG", StickerPack.LOVE, 0xFFFFA726.toInt(), 0xFFEC407A.toInt(), "pill"),
        BuiltInSticker("love_kiss", "MWUAH", StickerPack.LOVE, 0xFFF06292.toInt(), 0xFFC2185B.toInt(), "heart"),

        // Greetings
        BuiltInSticker("greet_hi", "HI!", StickerPack.GREETINGS, 0xFF26C6DA.toInt(), 0xFF1E88E5.toInt(), "bubble"),
        BuiltInSticker("greet_gm", "GM!", StickerPack.GREETINGS, 0xFFFFCA28.toInt(), 0xFFFF8F00.toInt(), "burst"),
        BuiltInSticker("greet_gn", "GN!", StickerPack.GREETINGS, 0xFF5C6BC0.toInt(), 0xFF283593.toInt(), "badge"),
        BuiltInSticker("greet_ty", "THX!", StickerPack.GREETINGS, 0xFF66BB6A.toInt(), 0xFF00897B.toInt(), "pill"),
        BuiltInSticker("greet_brb", "BRB", StickerPack.GREETINGS, 0xFF7E57C2.toInt(), 0xFF3949AB.toInt(), "bubble"),

        // Fun
        BuiltInSticker("fun_party", "PARTY", StickerPack.FUN, 0xFFAB47BC.toInt(), 0xFFFF4081.toInt(), "burst"),
        BuiltInSticker("fun_cool", "COOL", StickerPack.FUN, 0xFF00B0FF.toInt(), 0xFF00E5FF.toInt(), "badge"),
        BuiltInSticker("fun_fire", "LIT!", StickerPack.FUN, 0xFFFF7043.toInt(), 0xFFFF1744.toInt(), "burst"),
        BuiltInSticker("fun_100", "100%", StickerPack.FUN, 0xFFFF5252.toInt(), 0xFFFFAB00.toInt(), "pill"),
        BuiltInSticker("fun_vip", "VIP", StickerPack.FUN, 0xFFFFD54F.toInt(), 0xFFFF8F00.toInt(), "star")
    )

    fun getMmsMediaCacheDir(context: Context): File =
        File(context.cacheDir, "mms_media").apply { mkdirs() }

    fun getBuiltInStickersDir(context: Context): File =
        File(context.cacheDir, "built_in_stickers").apply { mkdirs() }

    fun getCustomStickersDir(context: Context): File =
        File(context.filesDir, "custom_stickers").apply { mkdirs() }

    /**
     * Immediately copies a content URI (such as a Gboard GIF/sticker URI with short-lived
     * permission) into `context.cacheDir/mms_media/` with its real extension (`.gif`, `.png`, `.webp`, `.jpg`).
     */
    fun copyUriToMmsMediaCache(
        context: Context,
        sourceUri: Uri,
        preferredMimeType: String? = null
    ): Pair<Uri, String>? {
        return try {
            val resolver = context.contentResolver
            val rawMime = preferredMimeType?.takeIf { it.isNotBlank() && it != "*/*" }
                ?: resolver.getType(sourceUri)

            val bytes = resolver.openInputStream(sourceUri)?.use { it.readBytes() } ?: return null
            if (bytes.isEmpty()) return null

            val detectedMime = detectImageMimeFromBytes(bytes) ?: rawMime ?: "image/png"
            val ext = mimeToExtension(detectedMime, sourceUri)
            val destDir = getMmsMediaCacheDir(context)
            val destFile = File(destDir, "ime_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.$ext")
            FileOutputStream(destFile).use { it.write(bytes) }

            Uri.fromFile(destFile) to detectedMime
        } catch (_: Throwable) {
            null
        }
    }

    private fun detectImageMimeFromBytes(bytes: ByteArray): String? {
        if (bytes.size >= 6) {
            val hdr6 = String(bytes, 0, 6, Charsets.US_ASCII)
            if (hdr6 == "GIF87a" || hdr6 == "GIF89a") return "image/gif"
        }
        if (bytes.size >= 8 &&
            bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()
        ) {
            return "image/png"
        }
        if (bytes.size >= 12 &&
            String(bytes, 0, 4, Charsets.US_ASCII) == "RIFF" &&
            String(bytes, 8, 4, Charsets.US_ASCII) == "WEBP"
        ) {
            return "image/webp"
        }
        if (bytes.size >= 3 &&
            bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()
        ) {
            return "image/jpeg"
        }
        return null
    }

    private fun mimeToExtension(mime: String, uri: Uri): String {
        val lower = mime.lowercase()
        return when {
            lower.contains("gif") -> "gif"
            lower.contains("webp") -> "webp"
            lower.contains("png") -> "png"
            lower.contains("jpeg") || lower.contains("jpg") -> "jpg"
            else -> {
                val pathExt = uri.lastPathSegment?.substringAfterLast('.', "")?.lowercase().orEmpty()
                when (pathExt) {
                    "gif", "webp", "png", "jpg", "jpeg" -> pathExt
                    else -> "png"
                }
            }
        }
    }

    suspend fun ensureAllBuiltInStickers(context: Context): Map<String, File> = withContext(Dispatchers.IO) {
        builtInMutex.withLock {
            val dir = getBuiltInStickersDir(context)
            val result = linkedMapOf<String, File>()
            for (sticker in builtInStickers) {
                val file = File(dir, "${sticker.id}_v$BUILT_IN_VERSION.png")
                if (!file.exists() || file.length() < 128L) {
                    renderBuiltInStickerToFile(sticker, file)
                }
                result[sticker.id] = file
            }
            result
        }
    }

    suspend fun ensureBuiltInStickerFile(context: Context, stickerId: String): File? = withContext(Dispatchers.IO) {
        val sticker = builtInStickers.firstOrNull { it.id == stickerId } ?: return@withContext null
        builtInMutex.withLock {
            val file = File(getBuiltInStickersDir(context), "${sticker.id}_v$BUILT_IN_VERSION.png")
            if (!file.exists() || file.length() < 128L) {
                renderBuiltInStickerToFile(sticker, file)
            }
            file
        }
    }

    private fun renderBuiltInStickerToFile(sticker: BuiltInSticker, outFile: File) {
        val bmp = Bitmap.createBitmap(STICKER_SIZE_PX, STICKER_SIZE_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        try {
            canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
            drawBuiltInSticker(canvas, sticker)
            val tmp = File(outFile.parentFile, "${outFile.name}.tmp")
            FileOutputStream(tmp).use { fos ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            if (outFile.exists()) outFile.delete()
            tmp.renameTo(outFile)
        } finally {
            bmp.recycle()
        }
    }

    private fun drawBuiltInSticker(canvas: Canvas, sticker: BuiltInSticker) {
        val s = STICKER_SIZE_PX.toFloat()
        val cx = s * 0.5f
        val cy = s * 0.5f

        val basePath = when (sticker.styleKind) {
            "heart" -> buildStickerHeartPath(cx, cy + 12f, s * 0.37f)
            "star" -> buildStarPath(cx, cy + 4f, s * 0.38f, s * 0.21f, 5)
            "burst" -> buildStarPath(cx, cy, s * 0.40f, s * 0.29f, 12)
            "octagon" -> buildPolygonPath(cx, cy, s * 0.36f, 8, rotationDeg = 22.5f)
            "bubble" -> buildSpeechBubblePath(cx, cy)
            "badge" -> buildSquirclePath(cx, cy, s * 0.36f)
            else -> Path().apply {
                addRoundRect(RectF(56f, 118f, s - 56f, s - 118f), 112f, 112f, Path.Direction.CW)
            }
        }

        // Subtle sticker shadow
        canvas.save()
        canvas.translate(0f, 10f)
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(68, 0, 0, 0)
            style = Paint.Style.FILL_AND_STROKE
            strokeWidth = 34f
            strokeJoin = Paint.Join.ROUND
        }
        canvas.drawPath(basePath, shadowPaint)
        canvas.restore()

        // Thick crisp white die-cut sticker border
        val whiteBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL_AND_STROKE
            strokeWidth = 34f
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawPath(basePath, whiteBorderPaint)

        // Inner gradient fill
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                64f, 64f, s - 64f, s - 64f,
                sticker.primaryColor, sticker.secondaryColor,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(basePath, fillPaint)

        // Subtle glossy top highlight
        canvas.save()
        canvas.clipPath(basePath)
        val glossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(56, 255, 255, 255)
        }
        canvas.drawOval(RectF(60f, 36f, s - 60f, cy + 28f), glossPaint)
        canvas.restore()

        // Crisp sticker typography with dark outline + white fill
        val label = sticker.label
        val textSize = when {
            label.length <= 3 -> 106f
            label.length == 4 -> 88f
            else -> 72f
        }
        val textY = cy + textSize * 0.34f + (if (sticker.styleKind == "heart") 6f else 0f)

        val strokeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            this.textSize = textSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            style = Paint.Style.STROKE
            strokeWidth = 14f
            strokeJoin = Paint.Join.ROUND
            color = Color.argb(165, 16, 16, 24)
        }
        val fillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            this.textSize = textSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = Color.WHITE
        }

        canvas.save()
        if (sticker.styleKind == "burst" || sticker.styleKind == "pill") {
            canvas.rotate(-5f, cx, cy)
        }
        canvas.drawText(label, cx, textY, strokeTextPaint)
        canvas.drawText(label, cx, textY, fillTextPaint)
        canvas.restore()
    }

    suspend fun loadCustomStickers(context: Context): List<CustomStickerItem> = withContext(Dispatchers.IO) {
        val dir = getCustomStickersDir(context)
        val files = dir.listFiles { file ->
            file.isFile && file.extension.equals("png", ignoreCase = true)
        } ?: emptyArray()
        files.sortedByDescending { it.lastModified() }
            .map { CustomStickerItem(id = it.nameWithoutExtension, file = it, createdAt = it.lastModified()) }
    }

    suspend fun deleteCustomSticker(file: File): Boolean = withContext(Dispatchers.IO) {
        try {
            file.delete()
        } catch (_: Throwable) {
            false
        }
    }

    suspend fun saveCustomSticker(
        context: Context,
        photoUri: Uri,
        shape: StickerCutoutShape,
        outlineStyle: StickerOutlineStyle,
        primaryAccentArgb: Int,
        captionText: String,
        captionPlacement: StickerCaptionPlacement
    ): CustomStickerItem? = withContext(Dispatchers.IO) {
        val bitmap = renderCustomStickerBitmap(
            context = context,
            photoUri = photoUri,
            shape = shape,
            outlineStyle = outlineStyle,
            primaryAccentArgb = primaryAccentArgb,
            captionText = captionText,
            captionPlacement = captionPlacement,
            sizePx = STICKER_SIZE_PX
        ) ?: return@withContext null

        try {
            val dir = getCustomStickersDir(context)
            val now = System.currentTimeMillis()
            val outFile = File(dir, "sticker_${now}_${UUID.randomUUID().toString().take(4)}.png")
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            CustomStickerItem(id = outFile.nameWithoutExtension, file = outFile, createdAt = now)
        } catch (_: Throwable) {
            null
        } finally {
            bitmap.recycle()
        }
    }

    suspend fun renderCustomStickerBitmap(
        context: Context,
        photoUri: Uri,
        shape: StickerCutoutShape,
        outlineStyle: StickerOutlineStyle,
        primaryAccentArgb: Int,
        captionText: String,
        captionPlacement: StickerCaptionPlacement,
        sizePx: Int = STICKER_SIZE_PX
    ): Bitmap? = withContext(Dispatchers.IO) {
        val sourceBitmap = decodeSampledBitmap(context, photoUri, sizePx) ?: return@withContext null
        try {
            val outBitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(outBitmap)
            canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)

            val s = sizePx.toFloat()
            val cx = s * 0.5f
            val cy = s * 0.5f
            val radius = s * 0.41f
            val borderStroke = (s * 0.046f).coerceAtLeast(10f)

            val cutoutPath = when (shape) {
                StickerCutoutShape.CIRCLE -> Path().apply {
                    addCircle(cx, cy, radius, Path.Direction.CW)
                }
                StickerCutoutShape.SQUIRCLE -> buildSquirclePath(cx, cy, radius)
                StickerCutoutShape.HEART -> buildStickerHeartPath(cx, cy + s * 0.025f, radius * 0.98f)
                StickerCutoutShape.STAR -> buildStarPath(cx, cy + s * 0.015f, radius * 1.04f, radius * 0.54f, 5)
                StickerCutoutShape.ROUNDED_SQUARE -> Path().apply {
                    val left = cx - radius
                    val top = cy - radius
                    val right = cx + radius
                    val bottom = cy + radius
                    val cr = s * 0.12f
                    addRoundRect(RectF(left, top, right, bottom), cr, cr, Path.Direction.CW)
                }
            }

            // Optional outline behind photo cutout
            val outlineColor: Int? = when (outlineStyle) {
                StickerOutlineStyle.NONE -> null
                StickerOutlineStyle.WHITE_CLASSIC -> Color.WHITE
                StickerOutlineStyle.PRIMARY_ACCENT -> primaryAccentArgb
                StickerOutlineStyle.GOLD -> 0xFFFFD54F.toInt()
            }

            if (outlineColor != null) {
                canvas.save()
                canvas.translate(0f, s * 0.014f)
                val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(72, 0, 0, 0)
                    style = Paint.Style.FILL_AND_STROKE
                    strokeWidth = borderStroke * 2f
                    strokeJoin = Paint.Join.ROUND
                }
                canvas.drawPath(cutoutPath, shadowPaint)
                canvas.restore()

                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = outlineColor
                    style = Paint.Style.FILL_AND_STROKE
                    strokeWidth = borderStroke * 2f
                    strokeJoin = Paint.Join.ROUND
                    strokeCap = Paint.Cap.ROUND
                }
                canvas.drawPath(cutoutPath, borderPaint)
            }

            // Draw center-cropped photo inside cutout path via BitmapShader
            val bw = sourceBitmap.width.toFloat().coerceAtLeast(1f)
            val bh = sourceBitmap.height.toFloat().coerceAtLeast(1f)
            val targetSize = radius * 2f
            val scale = max(targetSize / bw, targetSize / bh)
            val dx = cx - (bw * scale) * 0.5f
            val dy = cy - (bh * scale) * 0.5f
            val shaderMatrix = Matrix().apply {
                setScale(scale, scale)
                postTranslate(dx, dy)
            }
            val photoShader = BitmapShader(sourceBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                setLocalMatrix(shaderMatrix)
            }
            val photoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                shader = photoShader
            }
            canvas.drawPath(cutoutPath, photoPaint)

            // Optional caption text (top or bottom)
            val cleanCaption = captionText.trim().take(20)
            if (cleanCaption.isNotEmpty()) {
                val capSize = (s * when {
                    cleanCaption.length <= 5 -> 0.125f
                    cleanCaption.length <= 10 -> 0.10f
                    else -> 0.082f
                })
                val capY = when (captionPlacement) {
                    StickerCaptionPlacement.TOP -> s * 0.21f
                    StickerCaptionPlacement.BOTTOM -> s * 0.87f
                }

                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    textAlign = Paint.Align.CENTER
                    textSize = capSize
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    style = Paint.Style.STROKE
                    strokeWidth = (capSize * 0.22f).coerceAtLeast(6f)
                    strokeJoin = Paint.Join.ROUND
                    color = Color.argb(230, 18, 18, 24)
                }
                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    textAlign = Paint.Align.CENTER
                    textSize = capSize
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    color = Color.WHITE
                }
                canvas.drawText(cleanCaption, cx, capY, strokePaint)
                canvas.drawText(cleanCaption, cx, capY, textPaint)
            }

            outBitmap
        } finally {
            sourceBitmap.recycle()
        }
    }

    private fun decodeSampledBitmap(context: Context, uri: Uri, maxEdgePx: Int): Bitmap? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val src = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width
                    val h = info.size.height
                    val longest = max(w, h)
                    if (longest > maxEdgePx * 2 && longest > 0) {
                        val scale = (maxEdgePx * 1.5f) / longest.toFloat()
                        decoder.setTargetSize(
                            (w * scale).toInt().coerceAtLeast(1),
                            (h * scale).toInt().coerceAtLeast(1)
                        )
                    }
                }
            } else {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, boundsOpts)
                }
                var sampleSize = 1
                val longest = max(boundsOpts.outWidth, boundsOpts.outHeight)
                while (longest / sampleSize > maxEdgePx * 2) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, decodeOpts)
                }
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun buildStickerHeartPath(cx: Float, cy: Float, radius: Float): Path {
        return Path().apply {
            moveTo(cx, cy + radius * 0.92f)
            cubicTo(
                cx - radius * 1.2f, cy + radius * 0.22f,
                cx - radius * 1.15f, cy - radius * 0.78f,
                cx - radius * 0.48f, cy - radius * 0.88f
            )
            cubicTo(
                cx - radius * 0.14f, cy - radius * 0.94f,
                cx, cy - radius * 0.54f,
                cx, cy - radius * 0.42f
            )
            cubicTo(
                cx, cy - radius * 0.54f,
                cx + radius * 0.14f, cy - radius * 0.94f,
                cx + radius * 0.48f, cy - radius * 0.88f
            )
            cubicTo(
                cx + radius * 1.15f, cy - radius * 0.78f,
                cx + radius * 1.2f, cy + radius * 0.22f,
                cx, cy + radius * 0.92f
            )
            close()
        }
    }

    private fun buildStarPath(cx: Float, cy: Float, outerR: Float, innerR: Float, points: Int): Path {
        val path = Path()
        val step = PI / points
        for (i in 0 until points * 2) {
            val r = if (i % 2 == 0) outerR else innerR
            val angle = -PI / 2.0 + i * step
            val x = cx + (cos(angle) * r).toFloat()
            val y = cy + (sin(angle) * r).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    private fun buildPolygonPath(cx: Float, cy: Float, radius: Float, sides: Int, rotationDeg: Float): Path {
        val path = Path()
        val rotRad = Math.toRadians(rotationDeg.toDouble())
        for (i in 0 until sides) {
            val angle = rotRad + i * (2.0 * PI / sides)
            val x = cx + (cos(angle) * radius).toFloat()
            val y = cy + (sin(angle) * radius).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    private fun buildSquirclePath(cx: Float, cy: Float, radius: Float): Path {
        val path = Path()
        val steps = 48
        val exp = 0.55 // superellipse exponent for smooth squircle
        for (i in 0..steps) {
            val theta = (i.toDouble() / steps) * 2.0 * PI
            val ct = cos(theta)
            val st = sin(theta)
            val x = cx + (kotlin.math.sign(ct) * kotlin.math.abs(ct).pow(exp) * radius).toFloat()
            val y = cy + (kotlin.math.sign(st) * kotlin.math.abs(st).pow(exp) * radius).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    private fun buildSpeechBubblePath(cx: Float, cy: Float): Path {
        val left = cx - 186f
        val top = cy - 124f
        val right = cx + 186f
        val bottom = cy + 104f
        return Path().apply {
            addRoundRect(RectF(left, top, right, bottom), 96f, 96f, Path.Direction.CW)
            moveTo(cx - 56f, bottom - 18f)
            lineTo(cx - 106f, bottom + 64f)
            lineTo(cx + 8f, bottom - 4f)
            close()
        }
    }
}
