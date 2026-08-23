package com.bradguard.child.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import com.bradguard.child.BradGuardChildApp
import com.bradguard.child.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * A local kill switch: establishes a VPN tunnel that captures every route
 * (IPv4 + IPv6) but never reads from or forwards the resulting file
 * descriptor, so all traffic is silently dropped. No packets leave the
 * device - this never talks to a VPN server, there isn't one.
 */
class BlackHoleVpnService : VpnService() {

    private var tunInterface: ParcelFileDescriptor? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopVpn()
                return START_NOT_STICKY
            }
            else -> startVpn()
        }
        return START_STICKY
    }

    private fun startVpn() {
        if (tunInterface != null) return // already running

        startForeground(NOTIF_ID, buildNotification())

        tunInterface = Builder()
            .addAddress("10.233.0.1", 32)
            .addRoute("0.0.0.0", 0)
            .addAddress("fd00:bdgd:1::1", 128)
            .addRoute("::", 0)
            .setSession("BradGuard Kill Switch")
            .setBlocking(false)
            .establish()

        val graph = (application as BradGuardChildApp).graph
        scope.launch { graph.settingsStore.setVpnKilled(true) }
    }

    private fun stopVpn() {
        tunInterface?.close()
        tunInterface = null
        val graph = (application as BradGuardChildApp).graph
        scope.launch { graph.settingsStore.setVpnKilled(false) }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onRevoke() {
        // User (or another VPN app) revoked our permission from system settings.
        stopVpn()
        super.onRevoke()
    }

    override fun onDestroy() {
        tunInterface?.close()
        tunInterface = null
        super.onDestroy()
    }

    private fun buildNotification(): Notification {
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Network", NotificationManager.IMPORTANCE_LOW)
            nm.createNotificationChannel(channel)
        }
        val openApp = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("Network paused")
            .setSmallIcon(android.R.drawable.stat_sys_warning)
            .setContentIntent(openApp)
            .setOngoing(true)
            .build()
    }

    companion object {
        const val ACTION_START = "com.bradguard.child.vpn.START"
        const val ACTION_STOP = "com.bradguard.child.vpn.STOP"
        private const val CHANNEL_ID = "bradguard_vpn"
        private const val NOTIF_ID = 42
    }
}
