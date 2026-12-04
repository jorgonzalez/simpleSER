package com.simpleser.app

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/**
 * Deletes downloads once they are older than the days chosen in the settings. Runs about
 * once an hour in the background, whether the app is open or not.
 */
class CleanupWorker(context: Context, params: WorkerParameters) : Worker(context, params) {

    override fun doWork(): Result {
        val settings = applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)
        val keepDays = settings.getInt(Downloads.KEY_KEEP_DAYS, Downloads.DEFAULT_KEEP_DAYS)
        Downloads(applicationContext).cleanUp(keepDays)
        return Result.success()
    }

    companion object {
        /** Schedules the hourly run; does nothing if it is already scheduled. */
        fun schedule(context: Context) {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "download-cleanup",
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<CleanupWorker>(1, TimeUnit.HOURS).build(),
            )
        }
    }
}
