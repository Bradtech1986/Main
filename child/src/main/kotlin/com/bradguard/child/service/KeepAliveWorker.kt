package com.bradguard.child.service

import android.content.Context
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.bradguard.child.BradGuardChildApp
import java.util.concurrent.TimeUnit

/**
 * Safety net for OEM battery managers that kill the foreground service:
 * every 15 minutes (WorkManager's floor for periodic work), nudge the
 * monitor service back up and retry any alerts that failed to push earlier.
 */
class KeepAliveWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val appContext = applicationContext
        val intent = android.content.Intent(appContext, MonitorForegroundService::class.java)
        ContextCompat.startForegroundService(appContext, intent)

        val graph = (appContext as BradGuardChildApp).graph
        graph.alertPusher.retryUnpushed()

        return Result.success()
    }

    companion object {
        private const val UNIQUE_NAME = "bradguard_keep_alive"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<KeepAliveWorker>(15, TimeUnit.MINUTES).build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(UNIQUE_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
