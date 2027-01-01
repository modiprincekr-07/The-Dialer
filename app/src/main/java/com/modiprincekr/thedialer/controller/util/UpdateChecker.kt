package com.modiprincekr.thedialer.controller.util

import android.app.DownloadManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import com.modiprincekr.thedialer.GITHUB_API_RELEASES
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val tagName: String,
    val apkUrl: String?,
    val releaseNotes: String? = null,
    val publishedAt: String? = null
)

sealed class LatestReleaseResult {
    data class Available(val release: ReleaseInfo) : LatestReleaseResult()
    object NoReleases : LatestReleaseResult()
    object Error : LatestReleaseResult()
}

private fun parseReleaseJson(json: JSONObject): ReleaseInfo? {
    if (json.optBoolean("draft", false)) return null
    val tag = json.optString("tag_name", "").trimStart('v', 'V').trim()
    if (tag.isBlank()) return null
    val assets = json.optJSONArray("assets")
    var apkUrl: String? = null
    if (assets != null) {
        for (i in 0 until assets.length()) {
            val asset = assets.getJSONObject(i)
            if (asset.optString("name", "").endsWith(".apk", ignoreCase = true)) {
                apkUrl = asset.optString("browser_download_url")
                break
            }
        }
    }
    val notes = json.optString("body", "").trim().ifBlank { null }
    val publishedAt = json.optString("published_at", "").ifBlank { null }
    return ReleaseInfo(
        tagName = tag,
        apkUrl = apkUrl,
        releaseNotes = notes,
        publishedAt = publishedAt
    )
}

suspend fun fetchLatestReleaseResult(apiUrl: String): LatestReleaseResult = withContext(Dispatchers.IO) {
    // Enforce strictly pointing to modiprincekr-07/The-Dialer releases
    val targetUrl = if (apiUrl.contains("modiprincekr-07/The-Dialer", ignoreCase = true)) apiUrl else GITHUB_API_RELEASES
    var connection: HttpURLConnection? = null
    try {
        connection = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "The-Dialer")
            connectTimeout = 10_000
            readTimeout = 10_000
        }
        when (connection.responseCode) {
            200 -> {
                val body = connection.inputStream.bufferedReader().readText()
                val release = parseReleaseJson(JSONObject(body))
                if (release != null) LatestReleaseResult.Available(release) else LatestReleaseResult.NoReleases
            }
            404 -> LatestReleaseResult.NoReleases
            else -> LatestReleaseResult.Error
        }
    } catch (_: Exception) {
        LatestReleaseResult.Error
    } finally {
        connection?.disconnect()
    }
}

suspend fun fetchLatestRelease(apiUrl: String): ReleaseInfo? =
    when (val result = fetchLatestReleaseResult(apiUrl)) {
        is LatestReleaseResult.Available -> result.release
        LatestReleaseResult.NoReleases, LatestReleaseResult.Error -> null
    }

/**
 * Fetches the release whose tag matches [version] (with or without a leading "v")
 * from the repo's full releases list. Used to show release notes for the
 * currently-installed version, so the user can compare it against the latest.
 */
suspend fun fetchReleaseForVersion(apiListUrl: String, version: String): ReleaseInfo? = withContext(Dispatchers.IO) {
    var connection: HttpURLConnection? = null
    try {
        connection = (URL(apiListUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "The-Dialer")
            connectTimeout = 10_000
            readTimeout = 10_000
        }
        if (connection.responseCode != 200) return@withContext null
        val body = connection.inputStream.bufferedReader().readText()
        val array = org.json.JSONArray(body)
        val target = version.trimStart('v', 'V').trim()
        if (target.isBlank()) return@withContext null
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val tag = obj.optString("tag_name", "").trimStart('v', 'V').trim()
            if (tag == target) return@withContext parseReleaseJson(obj)
        }
        null
    } catch (_: Exception) {
        null
    } finally {
        connection?.disconnect()
    }
}

fun isNewerVersion(latest: String, current: String): Boolean {
    val cleanLatest = latest.trimStart('v', 'V').trim()
    if (cleanLatest.isBlank()) return false
    fun parts(v: String) = v.trimStart('v', 'V')
        .trim()
        .substringBefore('-')
        .split(".")
        .mapNotNull { it.toIntOrNull() }
    val l = parts(cleanLatest); val c = parts(current)
    if (l.isEmpty()) return false
    val len = maxOf(l.size, c.size)
    for (i in 0 until len) {
        val lp = l.getOrElse(i) { 0 }; val cp = c.getOrElse(i) { 0 }
        if (lp > cp) return true; if (lp < cp) return false
    }
    return false
}

private const val APK_FILE_NAME = "TheDialer_update.apk"

fun canInstallUnknownApps(context: Context): Boolean {
    return Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
        runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
}

fun createUnknownSourcesIntent(context: Context): Intent {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        )
    } else {
        Intent(Settings.ACTION_SECURITY_SETTINGS)
    }
}

/** App-private external Downloads folder — scoped-storage safe & covered by FileProvider without storage permission. */
fun getApkDestinationFile(context: Context? = null): File {
    val dir = context?.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
        ?: context?.cacheDir
        ?: Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
    if (!dir.exists()) dir.mkdirs()
    return File(dir, APK_FILE_NAME)
}

/**
 * Enqueue an APK download to app-private external Downloads folder (no runtime storage permission needed).
 * Returns the DownloadManager download ID, or null on failure.
 */
fun enqueueApkDownload(context: Context, apkUrl: String): Long? {
    return try {
        val file = getApkDestinationFile(context)
        if (file.exists()) file.delete()

        val request = DownloadManager.Request(Uri.parse(apkUrl)).apply {
            setTitle("The Dialer Update")
            setDescription("Downloading latest version…")
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
            if (context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) != null) {
                setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, APK_FILE_NAME)
            } else {
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, APK_FILE_NAME)
            }
            setAllowedOverMetered(true)
            setAllowedOverRoaming(true)
        }

        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        dm.enqueue(request)
    } catch (_: Exception) { null }
}

/**
 * Trigger the PackageInstaller UI immediately and delete the APK only on a successful install.
 */
fun installApkAndScheduleDelete(context: Context, file: File) {
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            val packageInstaller = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
            val sessionId = packageInstaller.createSession(params)
            val session = packageInstaller.openSession(sessionId)

            FileInputStream(file).use { fis ->
                session.openWrite("package", 0, file.length()).use { os ->
                    fis.copyTo(os)
                    session.fsync(os)
                }
            }

            val installResultAction = "${context.packageName}.INSTALL_RESULT"

            // Delete APK only on STATUS_SUCCESS
            val resultReceiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    try { context.unregisterReceiver(this) } catch (_: Exception) {}
                    val status = intent?.getIntExtra(PackageInstaller.EXTRA_STATUS, -1)
                    if (status == PackageInstaller.STATUS_SUCCESS) {
                        try { file.delete() } catch (_: Exception) {}
                    }
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(resultReceiver, IntentFilter(installResultAction), Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                context.registerReceiver(resultReceiver, IntentFilter(installResultAction))
            }

            val intent = Intent(installResultAction)
            val pi = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.getBroadcast(context, sessionId, intent, PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            } else {
                PendingIntent.getBroadcast(context, sessionId, intent, PendingIntent.FLAG_UPDATE_CURRENT)
            }

            session.commit(pi.intentSender)
        } else {
            installApkLegacy(context, file)
        }
    } catch (e: Exception) {
        try { installApkLegacy(context, file) } catch (_: Exception) {
            Toast.makeText(context, "Install failed: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}

private fun installApkLegacy(context: Context, file: File) {
    val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
    } else {
        Uri.fromFile(file)
    }
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/vnd.android.package-archive")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
    }
    context.startActivity(intent)
    // Best-effort delete after 90s for legacy path
    Thread { Thread.sleep(90_000); try { file.delete() } catch (_: Exception) {} }.start()
}

// Keep old name for call-site compatibility
fun downloadAndInstallApk(context: Context, apkUrl: String) {
    enqueueApkDownload(context, apkUrl)
}

fun installApk(context: Context, file: File) = installApkAndScheduleDelete(context, file)
