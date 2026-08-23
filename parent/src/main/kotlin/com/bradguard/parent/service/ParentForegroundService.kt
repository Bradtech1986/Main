package com.bradguard.parent.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.bradguard.parent.BradGuardParentApp
import com.bradguard.parent.R
import com.bradguard.parent.server.ParentHttpServer
import fi.iki.elonen.NanoHTTPD
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Persistent foreground service hosting [ParentHttpServer] so the child
 * device can push real-time alerts and daily summaries even when the
 * dashboard UI is closed - notifications fire straight from this service.
 */
class ParentForegroundService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var app: BradGuardParentApp
    private var httpServer: ParentHttpServer? = null

    override fun onCreate() {
        super.onCreate()
        app = application as BradGuardParentApp
        startForeground(NOTIF_ID, buildNotification())

        scope.launch {
            if (httpServer == null) {
                val port = app.graph.settingsStore.localServerPort()
                httpServer = ParentHttpServer(app.graph, port).also { it.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false) }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        httpServer?.stop()
        httpServer = null
        super.onDestroy()
    }

    private fun buildNotification(): Notification {
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notif_channel_monitor_name),
                NotificationManager.IMPORTANCE_MIN,
            ).apply { description = getString(R.string.notif_channel_monitor_desc) }
            nm.createNotificationChannel(channel)
        }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.monitor_notification_title))
            .setContentText(getString(R.string.monitor_notification_text))
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "bradguard_parent_monitor"
        private const val NOTIF_ID = 8
    }
}
