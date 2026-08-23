package com.bradguard.child.notifications

import android.app.Notification
import android.content.pm.PackageManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.bradguard.child.BradGuardChildApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Catches flagged content from other apps (social/chat apps) via their
 * notification text, since BradGuard Child has no access to their message
 * stores directly. Only flagged hits are ever persisted - see
 * [com.bradguard.child.data.repo.AlertRepository.recordNotificationText].
 */
class AppNotificationListenerService : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return // ignore our own foreground-service notification

        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()

        val combined = listOf(title, text, bigText).filter { it.isNotBlank() }.joinToString(" - ")
        if (combined.isBlank()) return

        val appLabel = resolveAppLabel(sbn.packageName)
        val postTime = sbn.postTime

        val graph = (application as BradGuardChildApp).graph
        scope.launch {
            graph.alertRepository.recordNotificationText(
                sourceApp = appLabel,
                text = combined,
                timestampMillis = postTime,
            )
        }
    }

    private fun resolveAppLabel(packageName: String): String = try {
        val pm: PackageManager = packageManager
        val appInfo = pm.getApplicationInfo(packageName, 0)
        pm.getApplicationLabel(appInfo).toString()
    } catch (_: PackageManager.NameNotFoundException) {
        packageName
    }
}
