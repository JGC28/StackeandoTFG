package com.example.stackeandotfg.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.stackeandotfg.R
import com.example.stackeandotfg.data.model.Product

object NotificationHelper {

    private const val EXPIRY_CHANNEL_ID = "expiry_channel"
    private const val STATS_CHANNEL_ID = "stats_channel"

    private const val EXPIRY_NOTIFICATION_ID = 1001
    private const val STATS_NOTIFICATION_ID = 1002

    fun notifyExpiry(context: Context, products: List<Product>) {
        ensureChannel(
            context,
            EXPIRY_CHANNEL_ID,
            "Caducidad",
            "Avisos de productos que caducan pronto"
        )

        val names = products.take(5).joinToString { it.name }
        val extra = if (products.size > 5) " y ${products.size - 5} más" else ""

        val text = "Caducan pronto: $names$extra"

        val notification = NotificationCompat.Builder(context, EXPIRY_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Productos por caducar")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        manager(context).notify(EXPIRY_NOTIFICATION_ID, notification)
    }

    fun notifyStats(context: Context, topProducts: List<Product>) {
        ensureChannel(
            context,
            STATS_CHANNEL_ID,
            "Estadísticas",
            "Resumenes automáticos de consumo y gasto"
        )

        val text = "Top consumidos: " + topProducts.joinToString { it.name }

        val notification = NotificationCompat.Builder(context, STATS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Tu resumen")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        manager(context).notify(STATS_NOTIFICATION_ID, notification)
    }

    private fun ensureChannel(
        context: Context,
        id: String,
        name: String,
        desc: String
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                id,
                name,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = desc
            }
            manager(context).createNotificationChannel(channel)
        }
    }

    private fun manager(context: Context): NotificationManager {
        return context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }
}

