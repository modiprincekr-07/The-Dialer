package com.modiprincekr.thedialer.controller.util

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.util.EnumMap

data class ParsedQrContact(
    val rawPayload: String,
    val name: String? = null,
    val phone: String? = null,
    val email: String? = null,
    val isVCard: Boolean = false
)

object QrCodeUtils {
    fun generateQrCode(content: String, size: Int): Bitmap? {
        return try {
            val hints: MutableMap<EncodeHintType, Any> = EnumMap(EncodeHintType::class.java)
            hints[EncodeHintType.CHARACTER_SET] = "UTF-8"
            hints[EncodeHintType.MARGIN] = 1

            val writer = QRCodeWriter()
            val bitMatrix = writer.encode(content, BarcodeFormat.QR_CODE, size, size, hints)
            val width = bitMatrix.width
            val height = bitMatrix.height
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
            for (x in 0 until width) {
                for (y in 0 until height) {
                    bitmap.setPixel(x, y, if (bitMatrix[x, y]) Color.BLACK else Color.WHITE)
                }
            }
            bitmap
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Encodes [content] into a boolean QR module matrix (quiet-zone margin = 0 so callers
     * can manage exact padding in Compose Canvas / Bitmap rendering). Uses High error correction
     * by default so a centered emblem badge remains cleanly scannable.
     */
    fun encodeQrMatrix(content: String, highErrorCorrection: Boolean = true): Array<BooleanArray>? {
        return try {
            val hints: MutableMap<EncodeHintType, Any> = EnumMap(EncodeHintType::class.java)
            hints[EncodeHintType.CHARACTER_SET] = "UTF-8"
            hints[EncodeHintType.MARGIN] = 0
            hints[EncodeHintType.ERROR_CORRECTION] = if (highErrorCorrection) {
                ErrorCorrectionLevel.H
            } else {
                ErrorCorrectionLevel.M
            }
            val writer = QRCodeWriter()
            val bitMatrix = writer.encode(content, BarcodeFormat.QR_CODE, 0, 0, hints)
            val width = bitMatrix.width
            val height = bitMatrix.height
            Array(height) { y ->
                BooleanArray(width) { x ->
                    bitMatrix[x, y]
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    fun generateVCard(name: String, phone: String?, email: String?): String {
        return buildString {
            append("BEGIN:VCARD\n")
            append("VERSION:3.0\n")
            append("FN:$name\n")
            if (!phone.isNullOrBlank() && phone != "Unknown") append("TEL;TYPE=CELL:$phone\n")
            if (!email.isNullOrBlank()) append("EMAIL:$email\n")
            append("END:VCARD")
        }
    }

    fun decodeQrFromBitmap(bitmap: Bitmap): String? {
        return try {
            // Downscale very large gallery photos so ZXing decoding stays fast and avoids OOM.
            val maxDim = 1600
            val scaled = if (bitmap.width > maxDim || bitmap.height > maxDim) {
                val scale = maxDim.toFloat() / maxOf(bitmap.width, bitmap.height).toFloat()
                Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * scale).toInt().coerceAtLeast(1),
                    (bitmap.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                bitmap
            }
            val width = scaled.width
            val height = scaled.height
            val pixels = IntArray(width * height)
            scaled.getPixels(pixels, 0, width, 0, 0, width, height)
            if (scaled !== bitmap) scaled.recycle()

            val source = RGBLuminanceSource(width, height, pixels)
            val hints: Map<DecodeHintType, Any> = EnumMap<DecodeHintType, Any>(DecodeHintType::class.java).apply {
                put(DecodeHintType.TRY_HARDER, true)
                put(DecodeHintType.POSSIBLE_FORMATS, listOf(BarcodeFormat.QR_CODE))
            }
            val reader = MultiFormatReader()
            try {
                reader.decode(BinaryBitmap(HybridBinarizer(source)), hints).text
            } catch (_: Exception) {
                try {
                    reader.reset()
                    reader.decode(BinaryBitmap(GlobalHistogramBinarizer(source)), hints).text
                } catch (_: Exception) {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    fun parseQrContactPayload(raw: String): ParsedQrContact? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null

        if (trimmed.contains("BEGIN:VCARD", ignoreCase = true)) {
            var fn: String? = null
            var structuredN: String? = null
            var phone: String? = null
            var email: String? = null

            // Unfold RFC 2425 / 6350 folded lines before parsing fields.
            val unfolded = trimmed.replace("\r\n ", "").replace("\r\n\t", "")
                .replace("\n ", "").replace("\n\t", "")
            unfolded.lineSequence().forEach { line ->
                val colonIdx = line.indexOf(':')
                if (colonIdx <= 0) return@forEach
                val keyPart = line.substring(0, colonIdx).uppercase()
                val valPart = line.substring(colonIdx + 1).trim()
                if (valPart.isEmpty()) return@forEach
                when {
                    keyPart == "FN" || keyPart.startsWith("FN;") -> {
                        if (fn == null) fn = valPart
                    }
                    keyPart == "N" || keyPart.startsWith("N;") -> {
                        if (structuredN == null) {
                            val parts = valPart.split(";").map { it.trim() }.filter { it.isNotEmpty() }
                            if (parts.isNotEmpty()) {
                                structuredN = if (parts.size >= 2) "${parts[1]} ${parts[0]}".trim() else parts[0]
                            }
                        }
                    }
                    keyPart == "TEL" || keyPart.startsWith("TEL;") -> {
                        if (phone == null) phone = valPart
                    }
                    keyPart == "EMAIL" || keyPart.startsWith("EMAIL;") -> {
                        if (email == null) email = valPart
                    }
                }
            }
            return ParsedQrContact(
                rawPayload = trimmed,
                name = fn ?: structuredN,
                phone = phone,
                email = email,
                isVCard = true
            )
        }

        if (trimmed.startsWith("MECARD:", ignoreCase = true)) {
            var name: String? = null
            var phone: String? = null
            var email: String? = null
            trimmed.removePrefix("MECARD:").removePrefix("mecard:").split(";").forEach { token ->
                when {
                    token.startsWith("N:", ignoreCase = true) -> {
                        name = token.substring(2).replace(",", " ").trim().ifEmpty { null }
                    }
                    token.startsWith("TEL:", ignoreCase = true) -> {
                        if (phone == null) phone = token.substring(4).trim().ifEmpty { null }
                    }
                    token.startsWith("EMAIL:", ignoreCase = true) -> {
                        if (email == null) email = token.substring(6).trim().ifEmpty { null }
                    }
                }
            }
            return ParsedQrContact(
                rawPayload = trimmed,
                name = name,
                phone = phone,
                email = email,
                isVCard = true
            )
        }

        if (trimmed.startsWith("tel:", ignoreCase = true)) {
            val number = trimmed.substring(4).trim()
            return ParsedQrContact(
                rawPayload = trimmed,
                name = null,
                phone = number.ifEmpty { null },
                email = null,
                isVCard = false
            )
        }

        // Plain phone number QR
        val stripped = trimmed.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
        if (stripped.count { it.isDigit() } >= 3 && trimmed.length <= 28 && !trimmed.contains("://")) {
            return ParsedQrContact(
                rawPayload = trimmed,
                name = null,
                phone = trimmed,
                email = null,
                isVCard = false
            )
        }

        return ParsedQrContact(rawPayload = trimmed)
    }
}
