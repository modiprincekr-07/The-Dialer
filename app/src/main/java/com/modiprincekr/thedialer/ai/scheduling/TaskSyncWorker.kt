package com.modiprincekr.thedialer.ai.scheduling

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.modiprincekr.thedialer.ai.memory.AiDatabase
import java.util.concurrent.TimeUnit

/**
 * WorkManager safety net reconciling Room `scheduled_tasks` against AlarmManager
 * (e.g., recovering tasks missed due to OEM battery optimization) using lazy initialization.
 */
class TaskSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = runCatching {
        TaskScheduler.rescheduleAllActive(applicationContext)
        val sixtyDaysAgo = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(60)
        AiDatabase.getInstance(applicationContext).scheduledTaskDao()
            .pruneOldCompletedOrCancelled(sixtyDaysAgo)
        Result.success()
    }.getOrElse {
        Result.retry()
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "oie_ai_scheduled_task_sync"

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
                val wm = getWorkManagerSafely(context) ?: return@runCatching
                val req = PeriodicWorkRequestBuilder<TaskSyncWorker>(6, TimeUnit.HOURS).build()
                wm.enqueueUniquePeriodicWork(
                    PERIODIC_WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    req
                )
            }
        }
    }
}
