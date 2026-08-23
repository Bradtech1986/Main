package com.bradguard.child.boot

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.bradguard.child.BradGuardChildApp
import com.bradguard.child.service.MonitorForegroundService
import com.bradguard.child.vpn.VpnController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Restarts the monitor service (and re-applies an active kill switch) after reboot or an app update. */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return

        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val graph = (appContext as BradGuardChildApp).graph
                if (!graph.settingsStore.onboardedFlow.first()) return@launch // setup was never completed

                ContextCompat.startForegroundService(appContext, Intent(appContext, MonitorForegroundService::class.java))
                if (graph.settingsStore.vpnKilledFlow.first()) {
                    VpnController.kill(appContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
