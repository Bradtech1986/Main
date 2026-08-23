package com.bradguard.child.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.provider.Telephony
import androidx.core.app.NotificationCompat
import com.bradguard.child.BradGuardChildApp
import com.bradguard.child.R
import com.bradguard.child.server.ChildHttpServer
import com.bradguard.child.sms.SmsContentObserver
import com.bradguard.child.summary.DailySummaryScheduler
import fi.iki.elonen.NanoHTTPD
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Persistent foreground service - hosts the local HTTP server and the SMS
 * outbound observer for as long as the device is on. Restarted by
 * [com.bradguard.child.boot.BootReceiver] on boot and nudged back to life by
 * the periodic [KeepAliveWorker] if an OEM task-killer stops it.
 */
class MonitorForegroundService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var app: BradGuardChildApp
    private var httpServer: ChildHttpServer? = null
    private var contentObserver: SmsContentObserver? = null
    private var observerThread: HandlerThread? = null

    override fun onCreate() {
        super.onCreate()
        app = application as BradGuardChildApp
        startForeground(NOTIF_ID, buildNotification())

        scope.launch {
            app.graph.seedDefaultsIfNeeded()
            app.graph.settingsStore.ensureToken()
            startHttpServerIfNeeded()
            registerSmsObserverIfNeeded()
            val (hour, minute) = app.graph.settingsStore.summaryTime()
            DailySummaryScheduler.schedule(applicationContext, hour, minute)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        httpServer?.stop()
        httpServer = null
        contentObserver?.let { contentResolver.unregisterContentObserver(it) }
        observerThread?.quitSafely()
        super.onDestroy()
    }

    private suspend fun startHttpServerIfNeeded() {
        if (httpServer != null) return
        val port = app.graph.settingsStore.serverPort()
        httpServer = ChildHttpServer(app.graph, port).also { it.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false) }
    }

    private fun registerSmsObserverIfNeeded() {
        if (contentObserver != null) return
        val thread = HandlerThread("SmsObserverThread").also { it.start() }
        observerThread = thread
        val observer = SmsContentObserver(applicationContext, app.graph, Handler(thread.looper))
        contentObserver = observer
        contentResolver.registerContentObserver(Telephony.Sms.CONTENT_URI, true, observer)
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
        private const val CHANNEL_ID = "bradguard_monitor"
        private const val NOTIF_ID = 7
    }
}
