package com.modiprincekr.thedialer.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import java.util.Locale

enum class BrandGlyphType {
    TELECOM,
    BANK,
    UPI,
    SHOPPING,
    FOOD,
    TRAVEL,
    PARCEL,
    INSURANCE,
    EDTECH,
    GOVT
}

data class VerifiedBrandInfo(
    val id: String,
    val displayName: String,
    val monogram: String,
    val primaryColorHex: Long,
    val secondaryColorHex: Long,
    val textColorHex: Long = 0xFFFFFFFFL,
    val glyphType: BrandGlyphType,
    val isVerified: Boolean = true,
    val isPromotional: Boolean = false
)

/**
 * Normalizes DLT/business sender IDs (e.g. AD-, AX-, JM-, JX-, JD-, VK-, VM-, BP-, VA-
 * and -P/-S/-T/-G suffixes) and maps verified Indian & global brands to official brand colors,
 * monogram/vector emblems, and verified badges.
 */
object BrandLogoResolver {

    private data class BrandSpec(
        val id: String,
        val displayName: String,
        val monogram: String,
        val primaryColorHex: Long,
        val secondaryColorHex: Long,
        val textColorHex: Long = 0xFFFFFFFFL,
        val glyphType: BrandGlyphType,
        val aliases: List<String>
    )

    private val DLT_PREFIX_REGEX = Regex("""^(?:AD|AX|JM|JX|JD|VK|VM|BP|VA|[A-Z0-9]{2})-""")
    private val DLT_SUFFIX_REGEX = Regex("""-(?:P|S|T|G)$""")

    private val BRANDS = listOf(
        // Telecom
        BrandSpec(
            id = "airtel",
            displayName = "Airtel",
            monogram = "air",
            primaryColorHex = 0xFFE40000L,
            secondaryColorHex = 0xFFB71C1CL,
            glyphType = BrandGlyphType.TELECOM,
            aliases = listOf("AIRTEL", "AIRBNK", "BHARTI", "AIRTL")
        ),
        BrandSpec(
            id = "jio",
            displayName = "Jio",
            monogram = "Jio",
            primaryColorHex = 0xFF0A2885L,
            secondaryColorHex = 0xFF1E50D2L,
            glyphType = BrandGlyphType.TELECOM,
            aliases = listOf("JIO", "JIOINF", "JIOMNY", "JIOPAY", "RJIO", "JIOFBR")
        ),
        BrandSpec(
            id = "vi",
            displayName = "Vi",
            monogram = "Vi",
            primaryColorHex = 0xFFEE2737L,
            secondaryColorHex = 0xFFFFC20EL,
            glyphType = BrandGlyphType.TELECOM,
            aliases = listOf("MYVI", "VICARE", "VODAFN", "VODAFONE", "IDEACL")
        ),
        BrandSpec(
            id = "bsnl",
            displayName = "BSNL",
            monogram = "BSN",
            primaryColorHex = 0xFF005DAAL,
            secondaryColorHex = 0xFFF37021L,
            glyphType = BrandGlyphType.TELECOM,
            aliases = listOf("BSNL", "BSNLCO", "BSNLIN")
        ),

        // Banks
        BrandSpec(
            id = "hdfc",
            displayName = "HDFC Bank",
            monogram = "HD",
            primaryColorHex = 0xFF004C8FL,
            secondaryColorHex = 0xFFED232AL,
            glyphType = BrandGlyphType.BANK,
            aliases = listOf("HDFCBK", "HDFCCC", "HDFCBN", "HDFC")
        ),
        BrandSpec(
            id = "sbi",
            displayName = "SBI",
            monogram = "SBI",
            primaryColorHex = 0xFF1F4E9EL,
            secondaryColorHex = 0xFF00B5EFL,
            glyphType = BrandGlyphType.BANK,
            aliases = listOf("SBIINB", "SBIPSG", "SBIUPI", "SBICRD", "ATMSBI", "SBIBNK", "CBSSBI")
        ),
        BrandSpec(
            id = "icici",
            displayName = "ICICI Bank",
            monogram = "IC",
            primaryColorHex = 0xFFB02A30L,
            secondaryColorHex = 0xFFF58220L,
            glyphType = BrandGlyphType.BANK,
            aliases = listOf("ICICIB", "ICICIH", "ICICIC")
        ),
        BrandSpec(
            id = "axis",
            displayName = "Axis Bank",
            monogram = "AX",
            primaryColorHex = 0xFF97144DL,
            secondaryColorHex = 0xFFC2185BL,
            glyphType = BrandGlyphType.BANK,
            aliases = listOf("AXISBK", "AXISCC", "AXIS")
        ),
        BrandSpec(
            id = "kotak",
            displayName = "Kotak Bank",
            monogram = "K",
            primaryColorHex = 0xFFED1C24L,
            secondaryColorHex = 0xFF003874L,
            glyphType = BrandGlyphType.BANK,
            aliases = listOf("KOTAKB", "KOTAK", "KMBBNK")
        ),
        BrandSpec(
            id = "ippb",
            displayName = "India Post Payments Bank",
            monogram = "IP",
            primaryColorHex = 0xFFB71C1CL,
            secondaryColorHex = 0xFFF9A825L,
            glyphType = BrandGlyphType.BANK,
            aliases = listOf("IPBMSG", "IPPB", "INDPOST")
        ),

        // UPI & Fintech
        BrandSpec(
            id = "phonepe",
            displayName = "PhonePe",
            monogram = "Pe",
            primaryColorHex = 0xFF5F259FL,
            secondaryColorHex = 0xFF7B3FE4L,
            glyphType = BrandGlyphType.UPI,
            aliases = listOf("PHONEPE", "PHONPE", "PHPE")
        ),
        BrandSpec(
            id = "gpay",
            displayName = "Google Pay",
            monogram = "G",
            primaryColorHex = 0xFF1A73E8L,
            secondaryColorHex = 0xFF34A853L,
            glyphType = BrandGlyphType.UPI,
            aliases = listOf("GPAY", "GOOGLEPAY", "GOOGLE")
        ),
        BrandSpec(
            id = "paytm",
            displayName = "Paytm",
            monogram = "Pt",
            primaryColorHex = 0xFF00BAF2L,
            secondaryColorHex = 0xFF002970L,
            glyphType = BrandGlyphType.UPI,
            aliases = listOf("PAYTM", "PAYTMB", "PYTM", "PAYTMW")
        ),

        // E-commerce & Food
        BrandSpec(
            id = "amazon",
            displayName = "Amazon",
            monogram = "a",
            primaryColorHex = 0xFF232F3EL,
            secondaryColorHex = 0xFFFF9900L,
            glyphType = BrandGlyphType.SHOPPING,
            aliases = listOf("AMAZON", "AMZIND", "AMZNPAY", "AMZN")
        ),
        BrandSpec(
            id = "flipkart",
            displayName = "Flipkart",
            monogram = "Fk",
            primaryColorHex = 0xFF2874F0L,
            secondaryColorHex = 0xFFFFE500L,
            glyphType = BrandGlyphType.SHOPPING,
            aliases = listOf("FLPKRT", "FLIPKART", "FKRT", "MYNTRA")
        ),
        BrandSpec(
            id = "swiggy",
            displayName = "Swiggy",
            monogram = "Sw",
            primaryColorHex = 0xFFFC8019L,
            secondaryColorHex = 0xFFE65100L,
            glyphType = BrandGlyphType.FOOD,
            aliases = listOf("SWIGGY", "SWGYIN")
        ),
        BrandSpec(
            id = "zomato",
            displayName = "Zomato",
            monogram = "Z",
            primaryColorHex = 0xFFE23744L,
            secondaryColorHex = 0xFFB71C1CL,
            glyphType = BrandGlyphType.FOOD,
            aliases = listOf("ZOMATO", "ZOMTO")
        ),

        // Travel, Logistics & Mobility
        BrandSpec(
            id = "irctc",
            displayName = "IRCTC",
            monogram = "IR",
            primaryColorHex = 0xFF0D47A1L,
            secondaryColorHex = 0xFF1976D2L,
            glyphType = BrandGlyphType.TRAVEL,
            aliases = listOf("IRCTC", "IRCTCI", "RAILWY")
        ),
        BrandSpec(
            id = "bluedart",
            displayName = "Blue Dart",
            monogram = "BD",
            primaryColorHex = 0xFF003399L,
            secondaryColorHex = 0xFF0096D6L,
            glyphType = BrandGlyphType.PARCEL,
            aliases = listOf("BLUDRT", "BLUEDART", "BLUDART")
        ),
        BrandSpec(
            id = "delhivery",
            displayName = "Delhivery",
            monogram = "DL",
            primaryColorHex = 0xFF1F2937L,
            secondaryColorHex = 0xFFEF4444L,
            glyphType = BrandGlyphType.PARCEL,
            aliases = listOf("DLHVR", "DELHIVERY", "DLVRY")
        ),
        BrandSpec(
            id = "rapido",
            displayName = "Rapido",
            monogram = "Ra",
            primaryColorHex = 0xFFF9C935L,
            secondaryColorHex = 0xFFE6B400L,
            textColorHex = 0xFF111827L,
            glyphType = BrandGlyphType.TRAVEL,
            aliases = listOf("RAPIDO")
        ),

        // Insurance, EdTech & Govt
        BrandSpec(
            id = "icici_lombard",
            displayName = "ICICI Lombard",
            monogram = "IL",
            primaryColorHex = 0xFFB71C1CL,
            secondaryColorHex = 0xFFF57C00L,
            glyphType = BrandGlyphType.INSURANCE,
            aliases = listOf("ICICIL", "ILGICL", "LOMBARD")
        ),
        BrandSpec(
            id = "new_india_assurance",
            displayName = "New India Assurance",
            monogram = "NIA",
            primaryColorHex = 0xFF0B4F8AL,
            secondaryColorHex = 0xFF1E88E5L,
            glyphType = BrandGlyphType.INSURANCE,
            aliases = listOf("NIACL", "NEWIND", "NIASUR")
        ),
        BrandSpec(
            id = "lic",
            displayName = "LIC",
            monogram = "LIC",
            primaryColorHex = 0xFF00529BL,
            secondaryColorHex = 0xFFF7B500L,
            glyphType = BrandGlyphType.INSURANCE,
            aliases = listOf("LICIND", "LICOF", "LICIN")
        ),
        BrandSpec(
            id = "physics_wallah",
            displayName = "Physics Wallah",
            monogram = "PW",
            primaryColorHex = 0xFF1B1F3BL,
            secondaryColorHex = 0xFF5B5FE8L,
            glyphType = BrandGlyphType.EDTECH,
            aliases = listOf("PWALLAH", "PHYSIC", "PWVID", "PWAPP", "PWLIVE")
        ),
        BrandSpec(
            id = "trai",
            displayName = "TRAI",
            monogram = "TR",
            primaryColorHex = 0xFF1565C0L,
            secondaryColorHex = 0xFF00838FL,
            glyphType = BrandGlyphType.GOVT,
            aliases = listOf("TRAI", "TRAIDND", "TRATEL")
        ),
        BrandSpec(
            id = "uidai",
            displayName = "UIDAI / Aadhaar",
            monogram = "UI",
            primaryColorHex = 0xFF9E1C20L,
            secondaryColorHex = 0xFFF37021L,
            glyphType = BrandGlyphType.GOVT,
            aliases = listOf("UIDAI", "AADHAAR", "ADHAR")
        )
    )

    fun normalizeSenderId(rawSender: String): String {
        val trimmed = rawSender.trim().uppercase(Locale.ROOT)
        if (trimmed.isEmpty()) return ""
        return trimmed
            .replace(DLT_PREFIX_REGEX, "")
            .replace(DLT_SUFFIX_REGEX, "")
            .filter { it.isLetterOrDigit() }
    }

    fun isPromotionalSender(rawSender: String): Boolean {
        val upper = rawSender.trim().uppercase(Locale.ROOT)
        return upper.endsWith("-P")
    }

    /**
     * Resolves a sender address/name/DLT header to a verified brand specification if matched.
     * Supports exact DLT sender IDs (e.g. "JM-BLUDRT-S", "AD-HDFCBK-S", "VK-AIRTEL-P")
     * as well as readable brand display names ("Blue Dart", "Airtel", "HDFC Bank").
     */
    fun resolve(rawSender: String?, secondaryName: String? = null): VerifiedBrandInfo? {
        val candidates = listOfNotNull(rawSender, secondaryName)
            .map { it.trim() }
            .filter { it.isNotBlank() }
        if (candidates.isEmpty()) return null

        val isPromo = candidates.any { isPromotionalSender(it) }

        for (candidate in candidates) {
            val normalized = normalizeSenderId(candidate)
            val upper = candidate.uppercase(Locale.ROOT)
            if (normalized.isEmpty()) continue

            // Check longer/more specific aliases first (e.g. ICICIL before ICICIB, AIRBNK before AIRTEL)
            for (spec in BRANDS) {
                val matchedAlias = spec.aliases.any { alias ->
                    normalized == alias ||
                        (alias.length >= 4 && normalized.contains(alias)) ||
                        upper.contains(spec.displayName.uppercase(Locale.ROOT))
                }
                if (matchedAlias) {
                    return VerifiedBrandInfo(
                        id = spec.id,
                        displayName = spec.displayName,
                        monogram = spec.monogram,
                        primaryColorHex = spec.primaryColorHex,
                        secondaryColorHex = spec.secondaryColorHex,
                        textColorHex = spec.textColorHex,
                        glyphType = spec.glyphType,
                        isVerified = true,
                        isPromotional = isPromo
                    )
                }
            }
        }
        return null
    }

    /**
     * Renders a crisp circular verified-brand avatar bitmap for Android notifications.
     */
    fun createBrandNotificationBitmap(context: Context, brand: VerifiedBrandInfo): Bitmap {
        val density = context.resources.displayMetrics.density
        val size = (64 * density).toInt().coerceAtLeast(128)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, size.toFloat(), size.toFloat(),
                brand.primaryColorHex.toInt(),
                brand.secondaryColorHex.toInt(),
                Shader.TileMode.CLAMP
            )
            style = Paint.Style.FILL
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, bgPaint)

        val label = brand.monogram.ifBlank { brand.displayName.take(2).uppercase(Locale.ROOT) }
        val textScale = when (label.length) {
            1 -> 0.46f
            2 -> 0.36f
            else -> 0.28f
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = brand.textColorHex.toInt()
            textSize = size * textScale
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        val yPos = (size / 2f) - ((textPaint.descent() + textPaint.ascent()) / 2f)
        canvas.drawText(label, size / 2f, yPos, textPaint)
        return bitmap
    }
}
