package com.prayertimes.widget.widget

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/**
 * Periodic background worker that refreshes countdowns and periodically updates the
 * device's location so prayer times stay accurate when traveling.
 */
class PrayerUpdateWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            PrayerWidgetUpdater.updateAllWidgets(
                context = applicationContext,
                refreshDeviceLocation = false
            )
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
