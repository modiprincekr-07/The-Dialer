package com.modiprincekr.thedialer.thedrope

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID

enum class TheDropeTemplate(val key: String, val label: String) {
    IDENTITY_BADGE("identity_badge", "Identity Badge"),
    SHOWCASE_CARD("showcase_card", "Showcase Card");

    companion object {
        fun fromKey(key: String?): TheDropeTemplate =
            entries.firstOrNull { it.key == key } ?: IDENTITY_BADGE
    }
}

data class TheDropeSocialHandle(
    val id: String = UUID.randomUUID().toString(),
    val platform: String,
    val handle: String
)

data class TheDropeProfile(
    val name: String = "",
    val nicknameOrStatus: String = "",
    val phoneNumber: String = "",
    val email: String = "",
    val socials: List<TheDropeSocialHandle> = emptyList(),
    val address: String = "",
    val birthday: String = "",
    val notes: String = "",
    val footerMotto: String = "",
    val cardCode: String = "",
    val avatarPath: String? = null,
    val activeTemplate: TheDropeTemplate = TheDropeTemplate.IDENTITY_BADGE,
    val sharePhone: Boolean = true,
    val shareEmail: Boolean = true,
    val shareSocials: Boolean = true,
    val shareAddress: Boolean = true,
    val shareBirthday: Boolean = true,
    val shareNotes: Boolean = true
) {
    fun effectiveCardCode(): String {
        if (cardCode.isNotBlank()) return cardCode.trim().uppercase(Locale.ROOT).take(12)
        val initials = name.trim().split(Regex("\\s+"))
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .take(3)
            .joinToString("")
            .ifBlank { "DRP" }
        val suffix = phoneNumber.filter { it.isDigit() }.takeLast(4).ifBlank { "01" }
        return "$initials-$suffix"
    }

    fun barcodePayload(): String {
        val handle = socials.firstOrNull { it.handle.isNotBlank() }?.handle?.trim()
        val phoneDigits = phoneNumber.filter { it.isDigit() || it == '+' }
        return when {
            phoneDigits.isNotBlank() -> phoneDigits
            !handle.isNullOrBlank() -> handle
            name.isNotBlank() -> name.trim().take(24)
            else -> "THE-DROPE"
        }
    }

    /**
     * Generates a standards-compliant vCard 3.0 string.
     * - For NFC taps (`includePhoto = false`), stays compact for reliable single-tap APDU transfers.
     * - For `.vcf` file shares (`includePhoto = true`), embeds a compressed JPEG avatar if available.
     */
    fun toVCard(includePhoto: Boolean = false): String = buildString {
        val safeName = vcardEscape(name.ifBlank { nicknameOrStatus.ifBlank { "The-Drope User" } })
        appendLine("BEGIN:VCARD")
        appendLine("VERSION:3.0")
        appendLine("FN:$safeName")
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        val last = if (parts.size > 1) parts.last() else ""
        val first = if (parts.isNotEmpty()) parts.first() else safeName
        appendLine("N:${vcardEscape(last)};${vcardEscape(first)};;;")
        if (nicknameOrStatus.isNotBlank()) {
            appendLine("NICKNAME:${vcardEscape(nicknameOrStatus)}")
        }
        if (sharePhone && phoneNumber.isNotBlank()) {
            appendLine("TEL;TYPE=CELL:${phoneNumber.trim()}")
        }
        if (shareEmail && email.isNotBlank()) {
            appendLine("EMAIL;TYPE=INTERNET:${email.trim()}")
        }
        if (shareAddress && address.isNotBlank()) {
            appendLine("ADR;TYPE=HOME:;;${vcardEscape(address)};;;;")
        }
        if (shareBirthday && birthday.isNotBlank()) {
            appendLine("BDAY:${birthday.trim()}")
        }
        if (shareSocials) {
            socials.filter { it.handle.isNotBlank() }.forEach { s ->
                val plat = s.platform.trim().ifBlank { "Social" }
                val handle = s.handle.trim()
                val url = socialToUrl(plat, handle)
                if (url != null) {
                    appendLine("URL;TYPE=${plat.uppercase(Locale.ROOT)}:$url")
                }
                appendLine("X-SOCIALPROFILE;TYPE=${plat.lowercase(Locale.ROOT)}:${vcardEscape(handle)}")
            }
        }
        val combinedNote = buildList {
            if (shareNotes && notes.isNotBlank()) add(notes.trim())
            if (footerMotto.isNotBlank()) add(footerMotto.trim())
            if (shareSocials && socials.any { it.handle.isNotBlank() }) {
                val socialLine = socials.filter { it.handle.isNotBlank() }
                    .joinToString(", ") { "${it.platform}: ${it.handle}" }
                add(socialLine)
            }
        }.joinToString(" | ")
        if (combinedNote.isNotBlank()) {
            appendLine("NOTE:${vcardEscape(combinedNote)}")
        }
        if (includePhoto && !avatarPath.isNullOrBlank()) {
            val b64 = runCatching { encodeCompressedAvatarBase64(File(avatarPath)) }.getOrNull()
            if (!b64.isNullOrBlank()) {
                appendLine("PHOTO;ENCODING=b;TYPE=JPEG:$b64")
            }
        }
        append("END:VCARD")
    }

    private fun encodeCompressedAvatarBase64(file: File): String? {
        if (!file.exists() || !file.isFile) return null
        val src = BitmapFactory.decodeFile(file.absolutePath) ?: return null
        val maxDim = 256
        val ratio = minOf(maxDim.toFloat() / src.width, maxDim.toFloat() / src.height, 1f)
        val scaled = if (ratio < 1f) {
            Bitmap.createScaledBitmap(src, (src.width * ratio).toInt().coerceAtLeast(1), (src.height * ratio).toInt().coerceAtLeast(1), true)
        } else src
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 76, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    companion object {
        private fun vcardEscape(raw: String): String = raw
            .replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .replace("\n", "\\n")
            .replace("\r", "")

        private fun socialToUrl(platform: String, handle: String): String? {
            if (handle.startsWith("http://", true) || handle.startsWith("https://", true)) return handle
            val clean = handle.removePrefix("@").trim()
            if (clean.isEmpty()) return null
            return when (platform.lowercase(Locale.ROOT)) {
                "instagram" -> "https://instagram.com/$clean"
                "telegram" -> "https://t.me/$clean"
                "github" -> "https://github.com/$clean"
                "x", "twitter", "x/twitter" -> "https://x.com/$clean"
                "linkedin" -> "https://linkedin.com/in/$clean"
                "website" -> "https://$clean"
                else -> null
            }
        }
    }
}

data class ReceivedDropCard(
    val name: String,
    val nickname: String = "",
    val phoneNumber: String = "",
    val email: String = "",
    val address: String = "",
    val birthday: String = "",
    val notes: String = "",
    val socials: List<TheDropeSocialHandle> = emptyList(),
    val rawPayload: String = ""
)

object TheDropeStore {
    private const val PREFS_NAME = "the_drope_store"
    private const val KEY_PROFILE_JSON = "profile_json"
    private const val AVATAR_FILENAME = "thedrope_avatar.jpg"

    fun loadProfile(context: Context): TheDropeProfile {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_PROFILE_JSON, null) ?: return TheDropeProfile()
        return runCatching {
            val obj = JSONObject(raw)
            val socials = mutableListOf<TheDropeSocialHandle>()
            val arr = obj.optJSONArray("socials")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    socials.add(
                        TheDropeSocialHandle(
                            id = item.optString("id", UUID.randomUUID().toString()),
                            platform = item.optString("platform", "Instagram"),
                            handle = item.optString("handle", "")
                        )
                    )
                }
            }
            val storedAvatar = obj.optString("avatarPath", "").takeIf { it.isNotBlank() && File(it).exists() }
            TheDropeProfile(
                name = obj.optString("name", ""),
                nicknameOrStatus = obj.optString("nicknameOrStatus", ""),
                phoneNumber = obj.optString("phoneNumber", ""),
                email = obj.optString("email", ""),
                socials = socials,
                address = obj.optString("address", ""),
                birthday = obj.optString("birthday", ""),
                notes = obj.optString("notes", ""),
                footerMotto = obj.optString("footerMotto", ""),
                cardCode = obj.optString("cardCode", ""),
                avatarPath = storedAvatar,
                activeTemplate = TheDropeTemplate.fromKey(obj.optString("activeTemplate")),
                sharePhone = obj.optBoolean("sharePhone", true),
                shareEmail = obj.optBoolean("shareEmail", true),
                shareSocials = obj.optBoolean("shareSocials", true),
                shareAddress = obj.optBoolean("shareAddress", true),
                shareBirthday = obj.optBoolean("shareBirthday", true),
                shareNotes = obj.optBoolean("shareNotes", true)
            )
        }.getOrDefault(TheDropeProfile())
    }

    fun saveProfile(context: Context, profile: TheDropeProfile) {
        val obj = JSONObject().apply {
            put("name", profile.name)
            put("nicknameOrStatus", profile.nicknameOrStatus)
            put("phoneNumber", profile.phoneNumber)
            put("email", profile.email)
            put("address", profile.address)
            put("birthday", profile.birthday)
            put("notes", profile.notes)
            put("footerMotto", profile.footerMotto)
            put("cardCode", profile.cardCode)
            put("avatarPath", profile.avatarPath ?: "")
            put("activeTemplate", profile.activeTemplate.key)
            put("sharePhone", profile.sharePhone)
            put("shareEmail", profile.shareEmail)
            put("shareSocials", profile.shareSocials)
            put("shareAddress", profile.shareAddress)
            put("shareBirthday", profile.shareBirthday)
            put("shareNotes", profile.shareNotes)
            put("socials", JSONArray().apply {
                profile.socials.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("platform", s.platform)
                        put("handle", s.handle)
                    })
                }
            })
        }
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PROFILE_JSON, obj.toString())
            .apply()
    }

    fun saveAvatarFromUri(context: Context, uri: Uri): String? = runCatching {
        val appCtx = context.applicationContext
        val dest = File(appCtx.filesDir, AVATAR_FILENAME)
        val input = appCtx.contentResolver.openInputStream(uri) ?: return@runCatching null
        val decoded = input.use { BitmapFactory.decodeStream(it) } ?: return@runCatching null
        val maxDim = 960
        val ratio = minOf(maxDim.toFloat() / decoded.width, maxDim.toFloat() / decoded.height, 1f)
        val scaled = if (ratio < 1f) {
            Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * ratio).toInt().coerceAtLeast(1),
                (decoded.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else decoded
        FileOutputStream(dest).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 90, out)
            out.flush()
        }
        dest.absolutePath
    }.getOrNull()

    fun deleteAvatar(context: Context) {
        runCatching { File(context.applicationContext.filesDir, AVATAR_FILENAME).delete() }
    }

    fun writeTempVcfFile(context: Context, profile: TheDropeProfile): File {
        val fileName = (profile.name.ifBlank { "thedrope_card" }
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .take(32)) + ".vcf"
        val file = File(context.applicationContext.cacheDir, fileName)
        file.writeText(profile.toVCard(includePhoto = true), Charsets.UTF_8)
        return file
    }

    /**
     * Parses incoming vCard (2.1/3.0/4.0), MeDrop JSON, or plain NDEF text/URI payloads.
     */
    fun parseIncomingPayload(raw: String): ReceivedDropCard? {
        val text = raw.trim()
        if (text.isEmpty()) return null

        // 1. Check MeDrop web fallback URL `#v=<base64url>`
        if (text.contains("#v=")) {
            val encoded = text.substringAfter("#v=").substringBefore("&").trim()
            val decoded = runCatching {
                String(Base64.decode(encoded, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING), Charsets.UTF_8)
            }.getOrNull()
            if (!decoded.isNullOrBlank()) {
                return parseIncomingPayload(decoded)
            }
        }

        // 2. JSON card format
        if (text.startsWith("{")) {
            val parsed = runCatching {
                val obj = JSONObject(text)
                val socials = mutableListOf<TheDropeSocialHandle>()
                val arr = obj.optJSONArray("socials")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val s = arr.optJSONObject(i) ?: continue
                        socials.add(TheDropeSocialHandle(platform = s.optString("platform", "Social"), handle = s.optString("handle", "")))
                    }
                }
                ReceivedDropCard(
                    name = obj.optString("name", obj.optString("fn", "Shared Contact")),
                    nickname = obj.optString("nickname", obj.optString("nicknameOrStatus", "")),
                    phoneNumber = obj.optString("phone", obj.optString("phoneNumber", "")),
                    email = obj.optString("email", ""),
                    address = obj.optString("address", ""),
                    birthday = obj.optString("birthday", ""),
                    notes = obj.optString("notes", ""),
                    socials = socials,
                    rawPayload = text
                )
            }.getOrNull()
            if (parsed != null) return parsed
        }

        // 3. vCard format
        if (text.contains("BEGIN:VCARD", ignoreCase = true)) {
            var fn = ""
            var nFallback = ""
            var nick = ""
            var phone = ""
            var email = ""
            var address = ""
            var bday = ""
            val notes = mutableListOf<String>()
            val socials = mutableListOf<TheDropeSocialHandle>()

            text.replace("\r\n", "\n").replace("\n ", "").lines().forEach { line ->
                val colonIdx = line.indexOf(':')
                if (colonIdx <= 0) return@forEach
                val keyPart = line.substring(0, colonIdx).uppercase(Locale.ROOT)
                val valPart = line.substring(colonIdx + 1).trim()
                    .replace("\\n", "\n")
                    .replace("\\,", ",")
                    .replace("\\;", ";")
                    .replace("\\\\", "\\")
                when {
                    keyPart == "FN" -> fn = valPart
                    keyPart.startsWith("N;") || keyPart == "N" -> {
                        val segs = valPart.split(";")
                        val first = segs.getOrNull(1).orEmpty()
                        val last = segs.getOrNull(0).orEmpty()
                        nFallback = listOf(first, last).filter { it.isNotBlank() }.joinToString(" ")
                    }
                    keyPart.startsWith("NICKNAME") -> nick = valPart
                    keyPart.startsWith("TEL") && phone.isBlank() -> phone = valPart
                    keyPart.startsWith("EMAIL") && email.isBlank() -> email = valPart
                    keyPart.startsWith("ADR") && address.isBlank() -> {
                        address = valPart.split(";").filter { it.isNotBlank() }.joinToString(", ")
                    }
                    keyPart.startsWith("BDAY") -> bday = valPart
                    keyPart.startsWith("NOTE") -> if (valPart.isNotBlank()) notes.add(valPart)
                    keyPart.startsWith("X-SOCIALPROFILE") -> {
                        val type = keyPart.substringAfter("TYPE=", "Social").substringBefore(";").replaceFirstChar { it.uppercaseChar() }
                        if (valPart.isNotBlank()) socials.add(TheDropeSocialHandle(platform = type, handle = valPart))
                    }
                }
            }
            return ReceivedDropCard(
                name = fn.ifBlank { nFallback.ifBlank { phone.ifBlank { "Shared Contact" } } },
                nickname = nick,
                phoneNumber = phone,
                email = email,
                address = address,
                birthday = bday,
                notes = notes.joinToString("\n"),
                socials = socials,
                rawPayload = text
            )
        }

        // 4. Plain text / URI fallback
        return ReceivedDropCard(
            name = text.take(40),
            notes = text,
            rawPayload = text
        )
    }
}
