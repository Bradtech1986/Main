package com.bradguard.parent.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.bradguard.common.AlertDto
import com.bradguard.parent.R
import com.bradguard.parent.ui.MainActivity
import java.util.concurrent.atomic.AtomicInteger

/** Fires a push-style notification for every keyword hit, even while the app UI is closed. */
class AlertNotifier(private val context: Context) {

    private val nextId = AtomicInteger(1000)

    init {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_channel_alerts_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply { description = context.getString(R.string.notif_channel_alerts_desc) }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    fun notifyAlert(alert: AlertDto) {
        val openApp = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("Flagged: ${alert.contact}")
            .setContentText("\"${alert.keyword}\" (${alert.category.name.lowercase()}) - ${alert.excerpt}")
            .setStyle(NotificationCompat.BigTextStyle().bigText(alert.excerpt))
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(openApp)
            .build()

        val nm = context.getSystemService(NotificationManager::class.java)
        nm.notify(nextId.incrementAndGet(), notification)
    }

    companion object {
        private const val CHANNEL_ID = "bradguard_alerts"
    }
}
