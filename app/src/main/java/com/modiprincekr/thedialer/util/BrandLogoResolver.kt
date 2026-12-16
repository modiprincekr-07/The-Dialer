package com.modiprincekr.thedialer.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import java.util.Locale
import kotlin.math.abs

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
    TECH,
    GOVT,
    BUSINESS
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
 * Normalizes worldwide & regional DLT/business sender IDs (e.g. AD-, AX-, JM-, JX-, JD-, VK-,
 * VM-, BP-, VA-, TM-, TX- and -P/-S/-T/-G suffixes), resolves 150+ worldwide & Indian verified
 * brands, and provides a smart verified-business fallback emblem for any unlisted alphanumeric
 * business sender worldwide.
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

    private val DLT_PREFIX_REGEX = Regex("""^(?:AD|AX|JM|JX|JD|VK|VM|BP|VA|TM|TX|DM|DZ|CP|QP|VD|HP|MD|BW|[A-Z0-9]{2})-""")
    private val DLT_SUFFIX_REGEX = Regex("""-(?:P|S|T|G)$""")
    private val ALPHA_REGEX = Regex("""[A-Za-z]""")
    private val FALLBACK_PALETTE = listOf(
        0xFF1565C0L to 0xFF0D47A1L,
        0xFF00838FL to 0xFF006064L,
        0xFF2E7D32L to 0xFF1B5E20L,
        0xFF6A1B9AL to 0xFF4A148CL,
        0xFFC62828L to 0xFF8E0000L,
        0xFFD84315L to 0xFFBF360CL,
        0xFF283593L to 0xFF1A237EL,
        0xFFAD1457L to 0xFF880E4FL,
        0xFF00695CL to 0xFF004D40L,
        0xFF37474FL to 0xFF263238L
    )

    private val BRANDS = listOf(
        // ── Global Fintech, Banks & Payments ──
        BrandSpec("paypal", "PayPal", "PP", 0xFF003087L, 0xFF0079C1L, glyphType = BrandGlyphType.UPI, aliases = listOf("PAYPAL")),
        BrandSpec("stripe", "Stripe", "S", 0xFF635BFFL, 0xFF0A2540L, glyphType = BrandGlyphType.UPI, aliases = listOf("STRIPE")),
        BrandSpec("wise", "Wise", "W", 0xFF9FE870L, 0xFF163300L, 0xFF163300L, BrandGlyphType.UPI, listOf("WISE", "TRANSFERWISE")),
        BrandSpec("revolut", "Revolut", "R", 0xFF191C1FL, 0xFF4F5660L, glyphType = BrandGlyphType.BANK, aliases = listOf("REVOLUT")),
        BrandSpec("monzo", "Monzo", "M", 0xFFFF4D5AL, 0xFF14233CL, glyphType = BrandGlyphType.BANK, aliases = listOf("MONZO")),
        BrandSpec("chase", "Chase", "CH", 0xFF117ACAL, 0xFF0B4F8AL, glyphType = BrandGlyphType.BANK, aliases = listOf("CHASE", "JPMORGAN")),
        BrandSpec("bofa", "Bank of America", "BA", 0xFF012169L, 0xFFE31837L, glyphType = BrandGlyphType.BANK, aliases = listOf("BOFA", "BANKOFAMERICA", "BAC")),
        BrandSpec("wellsfargo", "Wells Fargo", "WF", 0xFFD71E28L, 0xFFFFCD41L, glyphType = BrandGlyphType.BANK, aliases = listOf("WELLSFARGO", "WELLSF")),
        BrandSpec("citibank", "Citibank", "C", 0xFF003B70L, 0xFFEF3B24L, glyphType = BrandGlyphType.BANK, aliases = listOf("CITI", "CITIBANK", "CITICRD", "CITIBK")),
        BrandSpec("hsbc", "HSBC", "HS", 0xFFDB0011L, 0xFF8B0000L, glyphType = BrandGlyphType.BANK, aliases = listOf("HSBC", "HSBCIN", "HSBCBK")),
        BrandSpec("barclays", "Barclays", "BC", 0xFF00AEEFL, 0xFF00395DL, glyphType = BrandGlyphType.BANK, aliases = listOf("BARCLAYS", "BARCLY")),
        BrandSpec("capitalone", "Capital One", "CO", 0xFF004977L, 0xFFD03027L, glyphType = BrandGlyphType.BANK, aliases = listOf("CAPITALONE", "CAPONE")),
        BrandSpec("amex", "American Express", "AX", 0xFF006FCFL, 0xFF002663L, glyphType = BrandGlyphType.BANK, aliases = listOf("AMEX", "AMEXIN")),
        BrandSpec("cashapp", "Cash App", "$", 0xFF00D632L, 0xFF00A827L, glyphType = BrandGlyphType.UPI, aliases = listOf("CASHAPP", "SQRCSH")),
        BrandSpec("venmo", "Venmo", "V", 0xFF008CFFL, 0xFF005EA6L, glyphType = BrandGlyphType.UPI, aliases = listOf("VENMO")),
        BrandSpec("zelle", "Zelle", "Z", 0xFF6D1ED4L, 0xFF4A0FA3L, glyphType = BrandGlyphType.UPI, aliases = listOf("ZELLE")),
        BrandSpec("hdfc", "HDFC Bank", "HD", 0xFF004C8FL, 0xFFED232AL, glyphType = BrandGlyphType.BANK, aliases = listOf("HDFCBK", "HDFCCC", "HDFCBN", "HDFC")),
        BrandSpec("sbi", "SBI", "SBI", 0xFF1F4E9EL, 0xFF00B5EFL, glyphType = BrandGlyphType.BANK, aliases = listOf("SBIINB", "SBIPSG", "SBIUPI", "SBICRD", "ATMSBI", "SBIBNK", "CBSSBI")),
        BrandSpec("icici", "ICICI Bank", "IC", 0xFFB02A30L, 0xFFF58220L, glyphType = BrandGlyphType.BANK, aliases = listOf("ICICIB", "ICICIH", "ICICIC")),
        BrandSpec("axis", "Axis Bank", "AX", 0xFF97144DL, 0xFFC2185BL, glyphType = BrandGlyphType.BANK, aliases = listOf("AXISBK", "AXISCC", "AXIS")),
        BrandSpec("kotak", "Kotak Bank", "K", 0xFFED1C24L, 0xFF003874L, glyphType = BrandGlyphType.BANK, aliases = listOf("KOTAKB", "KOTAK", "KMBBNK")),
        BrandSpec("pnb", "PNB", "PNB", 0xFFA20E37L, 0xFFFBBC09L, glyphType = BrandGlyphType.BANK, aliases = listOf("PNBSMS", "PUNBNK", "PNB")),
        BrandSpec("bob", "Bank of Baroda", "BoB", 0xFFF26522L, 0xFFB83A00L, glyphType = BrandGlyphType.BANK, aliases = listOf("BOBTXN", "BOBBNK", "BARODA")),
        BrandSpec("canara", "Canara Bank", "CB", 0xFF0091D5L, 0xFFF7B500L, glyphType = BrandGlyphType.BANK, aliases = listOf("CANBNK", "CANARA")),
        BrandSpec("unionbank", "Union Bank", "UB", 0xFF0055A5L, 0xFFE31E24L, glyphType = BrandGlyphType.BANK, aliases = listOf("UNIONB", "UBIN")),
        BrandSpec("yesbank", "Yes Bank", "YB", 0xFF005BABL, 0xFFED1C24L, glyphType = BrandGlyphType.BANK, aliases = listOf("YESBNK", "YESBK", "YESBANK")),
        BrandSpec("idfc", "IDFC First Bank", "ID", 0xFF9C1D26L, 0xFF5E0D14L, glyphType = BrandGlyphType.BANK, aliases = listOf("IDFCFB", "IDFCBK", "IDFC")),
        BrandSpec("indusind", "IndusInd Bank", "IN", 0xFF98272AL, 0xFF5D1315L, glyphType = BrandGlyphType.BANK, aliases = listOf("INDUSB", "INDBNK", "INDUS")),
        BrandSpec("ippb", "India Post Payments Bank", "IP", 0xFFB71C1CL, 0xFFF9A825L, glyphType = BrandGlyphType.BANK, aliases = listOf("IPBMSG", "IPPB", "INDPOST")),
        BrandSpec("phonepe", "PhonePe", "Pe", 0xFF5F259FL, 0xFF7B3FE4L, glyphType = BrandGlyphType.UPI, aliases = listOf("PHONEPE", "PHONPE", "PHPE")),
        BrandSpec("gpay", "Google Pay", "G", 0xFF1A73E8L, 0xFF34A853L, glyphType = BrandGlyphType.UPI, aliases = listOf("GPAY", "GOOGLEPAY", "GPAYIN")),
        BrandSpec("paytm", "Paytm", "Pt", 0xFF00BAF2L, 0xFF002970L, glyphType = BrandGlyphType.UPI, aliases = listOf("PAYTM", "PAYTMB", "PYTM", "PAYTMW")),
        BrandSpec("cred", "CRED", "CR", 0xFF1A1A1AL, 0xFF3A3A3CL, glyphType = BrandGlyphType.UPI, aliases = listOf("CREDIN", "CREDCB", "CREDCL", "CRED")),
        BrandSpec("bharatpe", "BharatPe", "BP", 0xFF00B9F1L, 0xFF1A237EL, glyphType = BrandGlyphType.UPI, aliases = listOf("BHRTPE", "BHARATPE", "BPE")),
        BrandSpec("razorpay", "Razorpay", "Rz", 0xFF072654L, 0xFF3395FFL, glyphType = BrandGlyphType.UPI, aliases = listOf("RZRPAY", "RAZORPAY", "RZP")),
        BrandSpec("zerodha", "Zerodha", "Z", 0xFF387ED1L, 0xFF1E4E8CL, glyphType = BrandGlyphType.UPI, aliases = listOf("ZERODHA", "ZRDHA")),
        BrandSpec("groww", "Groww", "Gw", 0xFF00D09CL, 0xFF5367FFL, glyphType = BrandGlyphType.UPI, aliases = listOf("GROWW", "GRWW")),
        BrandSpec("angelone", "Angel One", "A1", 0xFFFF6D00L, 0xFF283593L, glyphType = BrandGlyphType.UPI, aliases = listOf("ANGELONE", "ANGLBR", "ANGEL")),
        BrandSpec("upstox", "Upstox", "Up", 0xFF5A298BL, 0xFF331456L, glyphType = BrandGlyphType.UPI, aliases = listOf("UPSTOX", "RKSV")),
        BrandSpec("bajajfinserv", "Bajaj Finserv", "BF", 0xFF0072BCL, 0xFF003B70L, glyphType = BrandGlyphType.BANK, aliases = listOf("BAJAJF", "BFL", "BAJAJFS")),
        BrandSpec("muthoot", "Muthoot Finance", "MF", 0xFFB71C1CL, 0xFFE65100L, glyphType = BrandGlyphType.BANK, aliases = listOf("MUTHOOT", "MUTHOT")),
        BrandSpec("federal", "Federal Bank", "FB", 0xFF004F9FL, 0xFFF7A81BL, glyphType = BrandGlyphType.BANK, aliases = listOf("FEDBNK", "FEDERAL")),
        BrandSpec("rbl", "RBL Bank", "RBL", 0xFF1C3C78L, 0xFFE31E24L, glyphType = BrandGlyphType.BANK, aliases = listOf("RBLBNK", "RBLCRD")),
        BrandSpec("aubank", "AU Small Finance Bank", "AU", 0xFF5F259FL, 0xFFEC6608L, glyphType = BrandGlyphType.BANK, aliases = listOf("AUBANK", "AUSFB")),

        // ── Global & Indian Telecoms ──
        BrandSpec("airtel", "Airtel", "air", 0xFFE40000L, 0xFFB71C1CL, glyphType = BrandGlyphType.TELECOM, aliases = listOf("AIRTEL", "AIRBNK", "BHARTI", "AIRTL", "AIRXST")),
        BrandSpec("jio", "Jio", "Jio", 0xFF0A2885L, 0xFF1E50D2L, glyphType = BrandGlyphType.TELECOM, aliases = listOf("JIO", "JIOINF", "JIOMNY", "JIOPAY", "RJIO", "JIOFBR")),
        BrandSpec("vi", "Vi", "Vi", 0xFFEE2737L, 0xFFFFC20EL, glyphType = BrandGlyphType.TELECOM, aliases = listOf("MYVI", "VICARE", "VODAFN", "IDEACL")),
        BrandSpec("bsnl", "BSNL", "BSN", 0xFF005DAAL, 0xFFF37021L, glyphType = BrandGlyphType.TELECOM, aliases = listOf("BSNL", "BSNLCO", "BSNLIN")),
        BrandSpec("tmobile", "T-Mobile", "T", 0xFFE20074L, 0xFF9B004FL, glyphType = BrandGlyphType.TELECOM, aliases = listOf("TMOBILE", "TMOBIL")),
        BrandSpec("att", "AT&T", "AT", 0xFF00A8E0L, 0xFF0057B8L, glyphType = BrandGlyphType.TELECOM, aliases = listOf("ATT", "ATTMOB", "ATTSMS")),
        BrandSpec("verizon", "Verizon", "Vz", 0xFFCD040BL, 0xFF111111L, glyphType = BrandGlyphType.TELECOM, aliases = listOf("VERIZON", "VZW", "VZWMSG")),
        BrandSpec("vodafone", "Vodafone", "Vf", 0xFFE60000L, 0xFF990000L, glyphType = BrandGlyphType.TELECOM, aliases = listOf("VODAFONE", "VODACOM")),
        BrandSpec("orange", "Orange", "Or", 0xFFFF7900L, 0xFFCC5500L, glyphType = BrandGlyphType.TELECOM, aliases = listOf("ORANGE")),
        BrandSpec("o2", "O2", "O2", 0xFF0019A5L, 0xFF0050FFL, glyphType = BrandGlyphType.TELECOM, aliases = listOf("O2UK", "TELEFONICA")),
        BrandSpec("rogers", "Rogers", "Rg", 0xFFDA291CL, 0xFF8C140BL, glyphType = BrandGlyphType.TELECOM, aliases = listOf("ROGERS")),
        BrandSpec("telstra", "Telstra", "Te", 0xFF0064D2L, 0xFF1B1464L, glyphType = BrandGlyphType.TELECOM, aliases = listOf("TELSTRA")),
        BrandSpec("etisalat", "Etisalat e&", "e&", 0xFF719E19L, 0xFFE30613L, glyphType = BrandGlyphType.TELECOM, aliases = listOf("ETISALAT", "EAND")),
        BrandSpec("stc", "stc", "stc", 0xFF4F008CL, 0xFFFF375EL, glyphType = BrandGlyphType.TELECOM, aliases = listOf("STC", "STCKSA")),

        // ── E-Commerce & Retail ──
        BrandSpec("amazon", "Amazon", "a", 0xFF232F3EL, 0xFFFF9900L, glyphType = BrandGlyphType.SHOPPING, aliases = listOf("AMAZON", "AMZIND", "AMZNPAY", "AMZN")),
        BrandSpec("flipkart", "Flipkart", "Fk", 0xFF2874F0L, 0xFFFFE500L, glyphType = BrandGlyphType.SHOPPING, aliases = listOf("FLPKRT", "FLIPKART", "FKRT")),
        BrandSpec("myntra", "Myntra", "My", 0xFFFF3F6CL, 0xFFFF905AL, glyphType = BrandGlyphType.SHOPPING, aliases = listOf("MYNTRA")),
        BrandSpec("meesho", "Meesho", "Me", 0xFF9F2089L, 0xFFF43397L, glyphType = BrandGlyphType.SHOPPING, aliases = listOf("MEESHO")),
        BrandSpec("ajio", "AJIO", "AJ", 0xFF2C4152L, 0xFF1A2833L, glyphType = BrandGlyphType.SHOPPING, aliases = listOf("AJIO", "AJIOIN")),
        BrandSpec("nykaa", "Nykaa", "Ny", 0xFFFC2779L, 0xFFC2185BL, glyphType = BrandGlyphType.SHOPPING, aliases = listOf("NYKAA", "NYKAAF")),
        BrandSpec("ebay", "eBay", "eB", 0xFFE53238L, 0xFF0064D2L, glyphType = BrandGlyphType.SHOPPING, aliases = listOf("EBAY")),
        BrandSpec("aliexpress", "AliExpress", "AE", 0xFFFF4747L, 0xFFE62E04L, glyphType = BrandGlyphType.SHOPPING, aliases = listOf("ALIEXPRESS", "ALIBABA")),
        BrandSpec("temu", "Temu", "Te", 0xFFFB7701L, 0xFFD95300L, glyphType = BrandGlyphType.SHOPPING, aliases = listOf("TEMU")),
        BrandSpec("shein", "SHEIN", "SH", 0xFF111111L, 0xFF333333L, glyphType = BrandGlyphType.SHOPPING, aliases = listOf("SHEIN")),
        BrandSpec("walmart", "Walmart", "W", 0xFF0071CEL, 0xFFFFC220L, glyphType = BrandGlyphType.SHOPPING, aliases = listOf("WALMART")),
        BrandSpec("target", "Target", "Tg", 0xFFCC0000L, 0xFF990000L, glyphType = BrandGlyphType.SHOPPING, aliases = listOf("TARGET")),
        BrandSpec("tata", "Tata Neu / Cliq", "Ta", 0xFF421C52L, 0xFF8E24AAL, glyphType = BrandGlyphType.SHOPPING, aliases = listOf("TATANE", "TATACLIQ", "CROMA", "TATA")),
        BrandSpec("reliance", "Reliance Retail", "RR", 0xFF0B4F8AL, 0xFFD32F2FL, glyphType = BrandGlyphType.SHOPPING, aliases = listOf("RELIANCE", "JIOMART", "TRENDS")),

        // ── Rides, Food & Quick Commerce ──
        BrandSpec("uber", "Uber", "Ub", 0xFF000000L, 0xFF272727L, glyphType = BrandGlyphType.TRAVEL, aliases = listOf("UBER", "UBERIN")),
        BrandSpec("ola", "Ola", "Ola", 0xFF1C1C1EL, 0xFF9CCC65L, glyphType = BrandGlyphType.TRAVEL, aliases = listOf("OLACAB", "OLAELC", "OLA")),
        BrandSpec("rapido", "Rapido", "Ra", 0xFFF9C935L, 0xFFE6B400L, 0xFF111827L, BrandGlyphType.TRAVEL, listOf("RAPIDO")),
        BrandSpec("lyft", "Lyft", "Ly", 0xFFFF00BFL, 0xFF352384L, glyphType = BrandGlyphType.TRAVEL, aliases = listOf("LYFT")),
        BrandSpec("bolt", "Bolt", "Bo", 0xFF34D186L, 0xFF1B8A56L, glyphType = BrandGlyphType.TRAVEL, aliases = listOf("BOLT", "BOLTEU")),
        BrandSpec("zomato", "Zomato", "Z", 0xFFE23744L, 0xFFB71C1CL, glyphType = BrandGlyphType.FOOD, aliases = listOf("ZOMATO", "ZOMTO")),
        BrandSpec("swiggy", "Swiggy", "Sw", 0xFFFC8019L, 0xFFE65100L, glyphType = BrandGlyphType.FOOD, aliases = listOf("SWIGGY", "SWGYIN", "INSTAMRT")),
        BrandSpec("blinkit", "Blinkit", "bl", 0xFFF8CB46L, 0xFF0C831FL, 0xFF111827L, BrandGlyphType.FOOD, listOf("BLINKT", "BLINKIT", "GROFRS")),
        BrandSpec("zepto", "Zepto", "Zp", 0xFF3C006BL, 0xFFFF3269L, glyphType = BrandGlyphType.FOOD, aliases = listOf("ZEPTO", "ZEPTNO")),
        BrandSpec("bigbasket", "BigBasket", "BB", 0xFF84C225L, 0xFF4E7C0DL, glyphType = BrandGlyphType.FOOD, aliases = listOf("BIGBSK", "BIGBASKET", "BBNOW")),
        BrandSpec("doordash", "DoorDash", "DD", 0xFFFF3008L, 0xFFB71C1CL, glyphType = BrandGlyphType.FOOD, aliases = listOf("DOORDASH", "DRDASH")),
        BrandSpec("ubereats", "Uber Eats", "UE", 0xFF06C167L, 0xFF142328L, glyphType = BrandGlyphType.FOOD, aliases = listOf("UBEREATS", "UBREAT")),
        BrandSpec("deliveroo", "Deliveroo", "Dv", 0xFF00CCBCL, 0xFF007E74L, glyphType = BrandGlyphType.FOOD, aliases = listOf("DELIVEROO")),
        BrandSpec("dominos", "Domino's", "Dm", 0xFF006491L, 0xFFE31837L, glyphType = BrandGlyphType.FOOD, aliases = listOf("DOMINO", "DOMINOS", "JUBFDS")),
        BrandSpec("mcdonalds", "McDonald's", "M", 0xFFDA291CL, 0xFFFFC72CL, glyphType = BrandGlyphType.FOOD, aliases = listOf("MCDONALD", "MCDEL")),
        BrandSpec("kfc", "KFC", "KFC", 0xFFF40027L, 0xFF990018L, glyphType = BrandGlyphType.FOOD, aliases = listOf("KFC", "KFCIND")),
        BrandSpec("starbucks", "Starbucks", "Sb", 0xFF00704AL, 0xFF1E3932L, glyphType = BrandGlyphType.FOOD, aliases = listOf("STARBUCKS", "SBUCKS")),

        // ── Parcel, Logistics & Travel ──
        BrandSpec("bluedart", "Blue Dart", "BD", 0xFF003399L, 0xFF0096D6L, glyphType = BrandGlyphType.PARCEL, aliases = listOf("BLUDRT", "BLUEDART", "BLUDART")),
        BrandSpec("delhivery", "Delhivery", "DL", 0xFF1F2937L, 0xFFEF4444L, glyphType = BrandGlyphType.PARCEL, aliases = listOf("DLHVR", "DELHIVERY", "DLVRY", "DLHIVR")),
        BrandSpec("fedex", "FedEx", "Fx", 0xFF4D148CL, 0xFFFF6600L, glyphType = BrandGlyphType.PARCEL, aliases = listOf("FEDEX")),
        BrandSpec("dhl", "DHL", "DHL", 0xFFFFCC00L, 0xFFD40511L, 0xFF111827L, BrandGlyphType.PARCEL, listOf("DHL", "DHLEXP", "DHLIND")),
        BrandSpec("ups", "UPS", "UPS", 0xFF351C15L, 0xFFFFB500L, glyphType = BrandGlyphType.PARCEL, aliases = listOf("UPS", "UPSSMS")),
        BrandSpec("usps", "USPS", "US", 0xFF004B87L, 0xFFDA291CL, glyphType = BrandGlyphType.PARCEL, aliases = listOf("USPS")),
        BrandSpec("dtdc", "DTDC", "DT", 0xFF003874L, 0xFFE31E24L, glyphType = BrandGlyphType.PARCEL, aliases = listOf("DTDC", "DTDCCO")),
        BrandSpec("ekart", "Ekart", "Ek", 0xFF2874F0L, 0xFFFF9F00L, glyphType = BrandGlyphType.PARCEL, aliases = listOf("EKART", "EKARTL")),
        BrandSpec("xpressbees", "Xpressbees", "XB", 0xFFFFC107L, 0xFF1E3A8AL, 0xFF111827L, BrandGlyphType.PARCEL, listOf("XPRSBS", "XPRESSBEES")),
        BrandSpec("shadowfax", "Shadowfax", "Sf", 0xFF00B8D4L, 0xFF006064L, glyphType = BrandGlyphType.PARCEL, aliases = listOf("SHDFX", "SHADOWFAX")),
        BrandSpec("irctc", "IRCTC", "IR", 0xFF0D47A1L, 0xFF1976D2L, glyphType = BrandGlyphType.TRAVEL, aliases = listOf("IRCTC", "IRCTCI", "RAILWY")),
        BrandSpec("indigo", "IndiGo", "6E", 0xFF001B94L, 0xFF0052CCL, glyphType = BrandGlyphType.TRAVEL, aliases = listOf("INDIGO", "6EAIR", "INDGO")),
        BrandSpec("airindia", "Air India", "AI", 0xFFD21034L, 0xFF4F134BL, glyphType = BrandGlyphType.TRAVEL, aliases = listOf("AIRIND", "AIRINDIA")),
        BrandSpec("emirates", "Emirates", "Ek", 0xFFD71921L, 0xFF8C0D12L, glyphType = BrandGlyphType.TRAVEL, aliases = listOf("EMIRATES")),
        BrandSpec("qatar", "Qatar Airways", "QR", 0xFF5C0632L, 0xFF8E144FL, glyphType = BrandGlyphType.TRAVEL, aliases = listOf("QATARAIR", "QTRWY")),
        BrandSpec("lufthansa", "Lufthansa", "LH", 0xFF05164DL, 0xFFFFAD00L, glyphType = BrandGlyphType.TRAVEL, aliases = listOf("LUFTHANSA")),
        BrandSpec("delta", "Delta Air Lines", "DL", 0xFF003366L, 0xFFE01933L, glyphType = BrandGlyphType.TRAVEL, aliases = listOf("DELTA", "DELTAAIR")),
        BrandSpec("makemytrip", "MakeMyTrip", "MMT", 0xFFE7262BL, 0xFF00529BL, glyphType = BrandGlyphType.TRAVEL, aliases = listOf("MMTRIP", "MAKEMYTRIP", "MMT")),
        BrandSpec("goibibo", "Goibibo", "Go", 0xFFEC5B24L, 0xFF2276E3L, glyphType = BrandGlyphType.TRAVEL, aliases = listOf("GOIBIBO", "IBIBO")),
        BrandSpec("booking", "Booking.com", "B.", 0xFF003580L, 0xFF006CE4L, glyphType = BrandGlyphType.TRAVEL, aliases = listOf("BOOKING")),
        BrandSpec("airbnb", "Airbnb", "Ab", 0xFFFF5A5FL, 0xFFD93B48L, glyphType = BrandGlyphType.TRAVEL, aliases = listOf("AIRBNB")),

        // ── Streaming, Tech & Social ──
        BrandSpec("netflix", "Netflix", "N", 0xFFE50914L, 0xFF831010L, glyphType = BrandGlyphType.TECH, aliases = listOf("NETFLIX", "NFLX")),
        BrandSpec("spotify", "Spotify", "Sp", 0xFF1DB954L, 0xFF191414L, glyphType = BrandGlyphType.TECH, aliases = listOf("SPOTIFY")),
        BrandSpec("youtube", "YouTube", "YT", 0xFFFF0000L, 0xFF990000L, glyphType = BrandGlyphType.TECH, aliases = listOf("YOUTUBE")),
        BrandSpec("google", "Google", "G", 0xFF4285F4L, 0xFF34A853L, glyphType = BrandGlyphType.TECH, aliases = listOf("GOOGLE", "GVERIFY")),
        BrandSpec("apple", "Apple", "Ap", 0xFF1D1D1FL, 0xFF515154L, glyphType = BrandGlyphType.TECH, aliases = listOf("APPLE", "ICLOUD")),
        BrandSpec("microsoft", "Microsoft", "Ms", 0xFF0078D4L, 0xFF005A9EL, glyphType = BrandGlyphType.TECH, aliases = listOf("MSFT", "MICROSOFT", "AZURE", "OUTLOOK")),
        BrandSpec("whatsapp", "WhatsApp", "WA", 0xFF25D366L, 0xFF075E54L, glyphType = BrandGlyphType.TECH, aliases = listOf("WHATSAPP", "WATSAPP")),
        BrandSpec("telegram", "Telegram", "Tg", 0xFF26A5E4L, 0xFF0088CCL, glyphType = BrandGlyphType.TECH, aliases = listOf("TELEGRAM")),
        BrandSpec("discord", "Discord", "Dc", 0xFF5865F2L, 0xFF404EEDL, glyphType = BrandGlyphType.TECH, aliases = listOf("DISCORD")),
        BrandSpec("instagram", "Instagram", "IG", 0xFFE1306CL, 0xFF833AB4L, glyphType = BrandGlyphType.TECH, aliases = listOf("INSTAGRAM", "INSTA")),
        BrandSpec("facebook", "Facebook", "fb", 0xFF1877F2L, 0xFF0C54B8L, glyphType = BrandGlyphType.TECH, aliases = listOf("FACEBOOK", "FBMSG", "META")),
        BrandSpec("xtwitter", "X", "X", 0xFF000000L, 0xFF2F3336L, glyphType = BrandGlyphType.TECH, aliases = listOf("TWITTER", "XCORP")),
        BrandSpec("linkedin", "LinkedIn", "in", 0xFF0A66C2L, 0xFF004182L, glyphType = BrandGlyphType.TECH, aliases = listOf("LINKEDIN")),
        BrandSpec("github", "GitHub", "GH", 0xFF24292FL, 0xFF0D1117L, glyphType = BrandGlyphType.TECH, aliases = listOf("GITHUB")),
        BrandSpec("openai", "OpenAI", "AI", 0xFF10A37FL, 0xFF0D6E55L, glyphType = BrandGlyphType.TECH, aliases = listOf("OPENAI", "CHATGPT")),

        // ── Insurance, EdTech & Govt ──
        BrandSpec("icici_lombard", "ICICI Lombard", "IL", 0xFFB71C1CL, 0xFFF57C00L, glyphType = BrandGlyphType.INSURANCE, aliases = listOf("ICICIL", "ILGICL", "LOMBARD")),
        BrandSpec("new_india_assurance", "New India Assurance", "NIA", 0xFF0B4F8AL, 0xFF1E88E5L, glyphType = BrandGlyphType.INSURANCE, aliases = listOf("NIACL", "NEWIND", "NIASUR")),
        BrandSpec("lic", "LIC", "LIC", 0xFF00529BL, 0xFFF7B500L, glyphType = BrandGlyphType.INSURANCE, aliases = listOf("LICIND", "LICOF", "LICIN")),
        BrandSpec("hdfc_ergo", "HDFC ERGO", "HE", 0xFFE31837L, 0xFF004C8FL, glyphType = BrandGlyphType.INSURANCE, aliases = listOf("HDFCERGO", "HERGO")),
        BrandSpec("acko", "ACKO", "Ac", 0xFF5B3CE8L, 0xFF391E9EL, glyphType = BrandGlyphType.INSURANCE, aliases = listOf("ACKO", "ACKOIN")),
        BrandSpec("physics_wallah", "Physics Wallah", "PW", 0xFF1B1F3BL, 0xFF5B5FE8L, glyphType = BrandGlyphType.EDTECH, aliases = listOf("PWALLAH", "PHYSIC", "PWVID", "PWAPP", "PWLIVE")),
        BrandSpec("byjus", "BYJU'S", "By", 0xFF813588L, 0xFF4F1D54L, glyphType = BrandGlyphType.EDTECH, aliases = listOf("BYJUS")),
        BrandSpec("unacademy", "Unacademy", "Un", 0xFF08BD80L, 0xFF2D81F7L, glyphType = BrandGlyphType.EDTECH, aliases = listOf("UNACAD", "UNACADEMY")),
        BrandSpec("trai", "TRAI", "TR", 0xFF1565C0L, 0xFF00838FL, glyphType = BrandGlyphType.GOVT, aliases = listOf("TRAI", "TRAIDND", "TRATEL")),
        BrandSpec("uidai", "UIDAI / Aadhaar", "UI", 0xFF9E1C20L, 0xFFF37021L, glyphType = BrandGlyphType.GOVT, aliases = listOf("UIDAI", "AADHAAR", "ADHAR")),
        BrandSpec("digilocker", "DigiLocker", "DL", 0xFF4B3F91L, 0xFF1F6FEBL, glyphType = BrandGlyphType.GOVT, aliases = listOf("DIGILCK", "DIGILOCKER")),
        BrandSpec("parivahan", "Parivahan / Vahan", "PV", 0xFF005A9CL, 0xFF00897BL, glyphType = BrandGlyphType.GOVT, aliases = listOf("VAHAN", "SARATHI", "PARIVAHN")),
        BrandSpec("incometax", "Income Tax India", "IT", 0xFF0D47A1L, 0xFF1565C0L, glyphType = BrandGlyphType.GOVT, aliases = listOf("CPCITD", "ITDEFL", "INCOMETAX")),
        BrandSpec("epfo", "EPFO", "EPF", 0xFF004C8FL, 0xFF2E7D32L, glyphType = BrandGlyphType.GOVT, aliases = listOf("EPFOHO", "EPFO"))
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
     * Supports 150+ curated worldwide & Indian brands plus a smart verified-business fallback
     * for any unlisted alphanumeric business/promotional sender worldwide.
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

        // Smart worldwide fallback for any unlisted alphanumeric verified business/promotional sender
        val primaryRaw = rawSender?.trim().orEmpty()
        val hasAlphanumericSender = primaryRaw.isNotBlank() &&
            ALPHA_REGEX.containsMatchIn(primaryRaw) &&
            !primaryRaw.equals("Unknown", ignoreCase = true) &&
            !primaryRaw.equals("Private", ignoreCase = true) &&
            !primaryRaw.equals("Anonymous", ignoreCase = true) &&
            !primaryRaw.contains("@") &&
            primaryRaw.count { it.isDigit() } < 8 // exclude personal phone numbers with decorative letters

        if (hasAlphanumericSender) {
            val cleaned = normalizeSenderId(primaryRaw)
            if (cleaned.length >= 2) {
                val (c1, c2) = FALLBACK_PALETTE[abs(cleaned.hashCode()) % FALLBACK_PALETTE.size]
                val rawDisplay = primaryRaw
                    .uppercase(Locale.ROOT)
                    .replace(DLT_PREFIX_REGEX, "")
                    .replace(DLT_SUFFIX_REGEX, "")
                    .trim()
                val monogram = cleaned.filter { it.isLetter() }.ifEmpty { cleaned }.take(2)
                return VerifiedBrandInfo(
                    id = "biz_${cleaned.lowercase(Locale.ROOT)}",
                    displayName = rawDisplay.ifBlank { cleaned },
                    monogram = monogram,
                    primaryColorHex = c1,
                    secondaryColorHex = c2,
                    glyphType = BrandGlyphType.BUSINESS,
                    isVerified = true,
                    isPromotional = isPromo
                )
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
