package com.am.arafat.browserhunter

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/** User-controlled persistent daily Shield feed refresh; no always-running service. */
internal object BackgroundUpdateScheduler {
    const val UNIQUE_WORK_NAME = "browser_hunter_shield_daily_update"
    const val WORK_TAG = "browser_hunter_shield_feed_refresh"
    const val PREFERENCE_KEY = "shield_background_updates_enabled"
    const val INTERVAL_HOURS = 24L
    const val INITIAL_BACKOFF_MINUTES = 30L

    fun isEnabledByDefault(): Boolean = false

    fun isEnabled(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences("browser_hunter_data", Context.MODE_PRIVATE)
            .getBoolean(PREFERENCE_KEY, isEnabledByDefault())

    fun setEnabled(context: Context, enabled: Boolean) {
        val app = context.applicationContext
        app.getSharedPreferences("browser_hunter_data", Context.MODE_PRIVATE)
            .edit().putBoolean(PREFERENCE_KEY, enabled).apply()
        if (enabled) {
            schedule(app)
        } else {
            WorkManager.getInstance(app).cancelUniqueWork(UNIQUE_WORK_NAME)
        }
    }

    fun schedule(context: Context) {
        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            buildRequest()
        )
    }

    internal fun buildRequest(): PeriodicWorkRequest =
        PeriodicWorkRequestBuilder<ShieldFeedUpdateWorker>(INTERVAL_HOURS, TimeUnit.HOURS)
            .setInitialDelay(INTERVAL_HOURS, TimeUnit.HOURS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                INITIAL_BACKOFF_MINUTES,
                TimeUnit.MINUTES
            )
            .addTag(WORK_TAG)
            .build()
}

/** Runs only when WorkManager's network constraint is satisfied. */
class ShieldFeedUpdateWorker(
    appContext: Context,
    params: WorkerParameters
) : Worker(appContext, params) {
    override fun doWork(): Result =
        if (ShieldProtection.updateForBackground(applicationContext)) Result.success()
        else Result.retry()
}
