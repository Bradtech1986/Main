package com.bradguard.parent.boot

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.bradguard.parent.BradGuardParentApp
import com.bradguard.parent.service.ParentForegroundService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Restarts the alert-listening service after reboot or an app update, if setup was already completed. */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return

        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val graph = (appContext as BradGuardParentApp).graph
                if (!graph.settingsStore.onboardedFlow.first()) return@launch
                ContextCompat.startForegroundService(appContext, Intent(appContext, ParentForegroundService::class.java))
            } finally {
                pendingResult.finish()
            }
        }
    }
}
