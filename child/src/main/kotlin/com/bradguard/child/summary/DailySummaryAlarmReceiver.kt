package com.bradguard.child.summary

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.bradguard.child.BradGuardChildApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class DailySummaryAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val graph = (appContext as BradGuardChildApp).graph
                graph.summaryPusher.pushDailySummary()
                val (hour, minute) = graph.settingsStore.summaryTime()
                DailySummaryScheduler.schedule(appContext, hour, minute)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
