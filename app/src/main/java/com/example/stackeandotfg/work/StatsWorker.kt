package com.example.stackeandotfg.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.stackeandotfg.data.ShoppingRepository
import com.example.stackeandotfg.notifications.NotificationHelper

class StatsWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val repo = ShoppingRepository()
            val products = repo.getProducts()

            val top = products
                .filter { it.timesBought > 0 }
                .sortedByDescending { it.timesBought }
                .take(3)

            if (top.isNotEmpty()) {
                NotificationHelper.notifyStats(
                    context = applicationContext,
                    topProducts = top
                )
            }

            Result.success()
        } catch (e: IllegalStateException) {
            // Usuario no autenticado -> no reintentos infinitos
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
