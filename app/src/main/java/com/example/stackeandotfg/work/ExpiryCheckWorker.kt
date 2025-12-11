package com.example.stackeandotfg.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.stackeandotfg.data.ShoppingRepository
import com.example.stackeandotfg.notifications.NotificationHelper
import java.time.LocalDate
import java.time.ZoneId

class ExpiryCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val repo = ShoppingRepository()
            val products = repo.getProducts()

            val now = LocalDate.now()
            val soonLimit = now.plusDays(3)

            val soonExpiring = products.filter { p ->
                val expiry = p.expiryDate?.toDate()
                    ?.toInstant()
                    ?.atZone(ZoneId.systemDefault())
                    ?.toLocalDate()

                expiry != null && !expiry.isAfter(soonLimit)
            }

            if (soonExpiring.isNotEmpty()) {
                NotificationHelper.notifyExpiry(
                    context = applicationContext,
                    products = soonExpiring
                )
            }

            Result.success()
        } catch (e: IllegalStateException) {
            // Usuario no autenticado
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}

