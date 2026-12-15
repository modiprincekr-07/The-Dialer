package com.modiprincekr.thedialer.controller.util

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream

/**
 * Weekly WorkManager job syncing global-spam-db.json.gz (with .json fallback)
 * from GitHub Release tag `spam-db-latest` using zero telemetry.
 */
class SpamDbSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = PreferenceManager(applicationContext)
        if (!prefs.getBoolean(PreferenceManager.KEY_SPAM_WEEKLY_SYNC_ENABLED, true)) {
            return Result.success()
        }
        val syncResult = syncNow(applicationContext)
        return if (syncResult.isSuccess) Result.success() else Result.retry()
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "global_spam_db_weekly_sync"
        private const val IMMEDIATE_WORK_NAME = "global_spam_db_manual_sync"
        private const val GZ_URL =
            "https://github.com/modiprincekr-07/The-Dialer/releases/download/spam-db-latest/global-spam-db.json.gz"
        private const val JSON_URL =
            "https://github.com/modiprincekr-07/The-Dialer/releases/download/spam-db-latest/global-spam-db.json"
        private const val TIMEOUT_MS = 15_000

        private fun getWorkManagerSafely(context: Context): WorkManager? = runCatching {
            val appCtx = context.applicationContext
            if (!WorkManager.isInitialized()) {
                WorkManager.initialize(
                    appCtx,
                    androidx.work.Configuration.Builder().build()
                )
            }
            WorkManager.getInstance(appCtx)
        }.getOrNull()

        fun ensurePeriodicScheduled(context: Context) {
            runCatching {
                val prefs = PreferenceManager(context.applicationContext)
                if (!prefs.getBoolean(PreferenceManager.KEY_SPAM_WEEKLY_SYNC_ENABLED, true)) {
                    cancelPeriodic(context)
                    return@runCatching
                }
                val wm = getWorkManagerSafely(context) ?: return@runCatching
                val constraints = Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
                val request = PeriodicWorkRequestBuilder<SpamDbSyncWorker>(7, TimeUnit.DAYS)
                    .setConstraints(constraints)
                    .build()
                wm.enqueueUniquePeriodicWork(
                    PERIODIC_WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            }
        }

        fun cancelPeriodic(context: Context) {
            runCatching {
                getWorkManagerSafely(context)?.cancelUniqueWork(PERIODIC_WORK_NAME)
            }
        }

        fun enqueueImmediateSync(context: Context) {
            runCatching {
                val wm = getWorkManagerSafely(context) ?: return@runCatching
                val constraints = Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
                val request = OneTimeWorkRequestBuilder<SpamDbSyncWorker>()
                    .setConstraints(constraints)
                    .build()
                wm.enqueueUniqueWork(
                    IMMEDIATE_WORK_NAME,
                    ExistingWorkPolicy.REPLACE,
                    request
                )
            }
        }

        suspend fun syncNow(context: Context): kotlin.Result<Int> = withContext(Dispatchers.IO) {
            try {
                val jsonText = try {
                    downloadString(GZ_URL, gzipped = true)
                } catch (_: Throwable) {
                    downloadString(JSON_URL, gzipped = false)
                }
                val ruleCount = GlobalSpamEngine.applyDownloadedCommunityJson(context, jsonText)

                // Also refresh user custom URLs silently when connected if desired
                kotlin.Result.success(ruleCount)
            } catch (t: Throwable) {
                kotlin.Result.failure(t)
            }
        }

        private fun downloadString(urlString: String, gzipped: Boolean): String {
            val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "The-Dialer-Android/1.0")
            }
            return try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    throw IllegalStateException("HTTP $code from $urlString")
                }
                val rawStream = BufferedInputStream(conn.inputStream)
                val stream = if (gzipped) GZIPInputStream(rawStream) else rawStream
                stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } finally {
                conn.disconnect()
            }
        }
    }
}
