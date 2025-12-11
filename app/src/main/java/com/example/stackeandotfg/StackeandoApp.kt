package com.example.stackeandotfg

import android.app.Application
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.stackeandotfg.work.ExpiryCheckWorker
import com.example.stackeandotfg.work.StatsWorker
import java.util.concurrent.TimeUnit

class StackeandoApp : Application() {

    override fun onCreate() {
        super.onCreate()
        scheduleExpiryWorker()
        scheduleStatsWorker()
    }

    private fun scheduleExpiryWorker() {
        val constraints = Constraints.Builder()
            // Si tu comprobación no necesita internet, puedes quitar esta línea
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<ExpiryCheckWorker>(
            12, TimeUnit.HOURS
        )
            .setConstraints(constraints)
            .addTag(EXPIRY_TAG)
            .build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            EXPIRY_UNIQUE_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    private fun scheduleStatsWorker() {
        val constraints = Constraints.Builder()
            // Igual: si tus estadísticas no dependen de red, puedes quitarlo
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<StatsWorker>(
            1, TimeUnit.DAYS
        )
            .setConstraints(constraints)
            .addTag(STATS_TAG)
            .build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            STATS_UNIQUE_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    companion object {
        // Expiry worker
        private const val EXPIRY_TAG = "expiry_check_worker"
        private const val EXPIRY_UNIQUE_NAME = "expiry_check_worker_unique"

        // Stats worker
        private const val STATS_TAG = "stats_worker"
        private const val STATS_UNIQUE_NAME = "stats_worker_unique"
    }
}
