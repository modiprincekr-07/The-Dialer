package com.modiprincekr.thedialer.controller.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.EnumMap

data class DonateConfig(
    val creatorName: String = DEFAULT_CREATOR_NAME,
    val handle: String = DEFAULT_HANDLE,
    val upiId: String = DEFAULT_UPI_ID,
    val upiPayeeName: String = DEFAULT_UPI_PAYEE_NAME,
    val buyMeACoffeeUrl: String = DEFAULT_BUY_ME_A_COFFEE_URL,
    val githubProfileUrl: String = DEFAULT_GITHUB_PROFILE_URL,
    val githubRepoUrl: String = DEFAULT_GITHUB_REPO_URL,
    val websiteDonateUrl: String = DEFAULT_WEBSITE_DONATE_URL,
    val telegramUrl: String = DEFAULT_TELEGRAM_URL,
    val portfolioUrl: String = DEFAULT_PORTFOLIO_URL
) {
    companion object {
        const val REMOTE_DONATE_JSON_URL = "https://modiprincekr-portfolio.vercel.app/donate.json"
        const val PREFS_NAME = "donate_config_cache"
        const val KEY_CACHED_JSON = "donate_config_cache"

        const val DEFAULT_CREATOR_NAME = "Prince Kumar Modi"
        const val DEFAULT_HANDLE = "@modiprincekr"
        const val DEFAULT_UPI_ID = "7044050521-1@nyes"
        const val DEFAULT_UPI_PAYEE_NAME = "Prince Kumar Modi"
        const val DEFAULT_BUY_ME_A_COFFEE_URL = "https://buymeacoffee.com/modiprince5"
        const val DEFAULT_GITHUB_PROFILE_URL = "https://github.com/modiprincekr-07"
        const val DEFAULT_GITHUB_REPO_URL = "https://github.com/modiprincekr-07/The-Dialer"
        const val DEFAULT_WEBSITE_DONATE_URL = "https://modiprincekr-portfolio.vercel.app/#donate"
        const val DEFAULT_TELEGRAM_URL = "https://t.me/modiprincekr"
        const val DEFAULT_PORTFOLIO_URL = "https://modiprincekr-portfolio.vercel.app"
    }
}

object DonateConfigRepository {

    fun loadCached(context: Context): DonateConfig {
        val prefs = context.getSharedPreferences(DonateConfig.PREFS_NAME, Context.MODE_PRIVATE)
        val cachedJson = prefs.getString(DonateConfig.KEY_CACHED_JSON, null)
        return if (cachedJson.isNullOrBlank()) {
            DonateConfig()
        } else {
            parseDonateConfig(cachedJson)
        }
    }

    suspend fun fetchLatest(context: Context): DonateConfig = withContext(Dispatchers.IO) {
        val cached = loadCached(context)
        runCatching {
            val connection = (URL(DonateConfig.REMOTE_DONATE_JSON_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("Accept", "application/json")
            }
            try {
                val code = connection.responseCode
                if (code !in 200..299) return@runCatching cached
                val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                if (body.isBlank()) return@runCatching cached
                val parsed = parseDonateConfig(body)
                context.getSharedPreferences(DonateConfig.PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(DonateConfig.KEY_CACHED_JSON, body)
                    .apply()
                parsed
            } finally {
                connection.disconnect()
            }
        }.getOrDefault(cached)
    }

    fun buildUpiUri(upiId: String, payeeName: String, amountInr: Int?): String {
        val cleanId = upiId.ifBlank { DonateConfig.DEFAULT_UPI_ID }
        val cleanName = payeeName.ifBlank { DonateConfig.DEFAULT_UPI_PAYEE_NAME }
        return buildString {
            append("upi://pay?pa=").append(Uri.encode(cleanId))
            append("&pn=").append(Uri.encode(cleanName))
            append("&cu=INR")
            if (amountInr != null && amountInr > 0) {
                append("&am=").append(amountInr)
            }
        }
    }

    fun generateUpiQrBitmap(upiUri: String, sizePx: Int = 512): Bitmap? {
        return try {
            val hints: MutableMap<EncodeHintType, Any> = EnumMap(EncodeHintType::class.java)
            hints[EncodeHintType.CHARACTER_SET] = "UTF-8"
            hints[EncodeHintType.ERROR_CORRECTION] = ErrorCorrectionLevel.M
            hints[EncodeHintType.MARGIN] = 2

            val writer = QRCodeWriter()
            val bitMatrix = writer.encode(upiUri, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val width = bitMatrix.width
            val height = bitMatrix.height
            val pixels = IntArray(width * height)
            for (y in 0 until height) {
                val rowOffset = y * width
                for (x in 0 until width) {
                    pixels[rowOffset + x] = if (bitMatrix[x, y]) Color.BLACK else Color.WHITE
                }
            }
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, width, 0, 0, width, height)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseDonateConfig(rawJson: String): DonateConfig {
        return try {
            val json = JSONObject(rawJson)
            fun firstNonBlank(vararg keys: String): String? {
                for (key in keys) {
                    val v = json.optString(key, "").trim()
                    if (v.isNotEmpty() && !v.equals("null", ignoreCase = true)) {
                        return v
                    }
                }
                return null
            }

            DonateConfig(
                creatorName = firstNonBlank("creatorName", "creator_name", "name")
                    ?: DonateConfig.DEFAULT_CREATOR_NAME,
                handle = firstNonBlank("handle", "username")
                    ?: DonateConfig.DEFAULT_HANDLE,
                upiId = firstNonBlank("upiId", "upi_id", "upi")
                    ?: DonateConfig.DEFAULT_UPI_ID,
                upiPayeeName = firstNonBlank("upiPayeeName", "upi_payee_name", "payeeName", "creatorName", "name")
                    ?: DonateConfig.DEFAULT_UPI_PAYEE_NAME,
                buyMeACoffeeUrl = firstNonBlank("buyMeACoffeeUrl", "buy_me_a_coffee_url", "buymeacoffee", "bmacUrl")
                    ?: DonateConfig.DEFAULT_BUY_ME_A_COFFEE_URL,
                githubProfileUrl = firstNonBlank("githubProfileUrl", "github_profile_url", "githubProfile", "github")
                    ?: DonateConfig.DEFAULT_GITHUB_PROFILE_URL,
                githubRepoUrl = firstNonBlank("githubRepoUrl", "github_repo_url", "repoUrl", "sourceUrl")
                    ?: DonateConfig.DEFAULT_GITHUB_REPO_URL,
                websiteDonateUrl = firstNonBlank("websiteDonateUrl", "website_donate_url", "donateUrl")
                    ?: DonateConfig.DEFAULT_WEBSITE_DONATE_URL,
                telegramUrl = firstNonBlank("telegramUrl", "telegram_url", "telegram")
                    ?: DonateConfig.DEFAULT_TELEGRAM_URL,
                portfolioUrl = firstNonBlank("portfolioUrl", "portfolio_url", "websiteUrl", "website")
                    ?: DonateConfig.DEFAULT_PORTFOLIO_URL
            )
        } catch (_: Exception) {
            DonateConfig()
        }
    }
}
