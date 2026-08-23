package com.bradguard.child

import android.content.Context
import com.bradguard.child.data.db.AppDatabase
import com.bradguard.child.data.repo.AlertRepository
import com.bradguard.child.data.repo.MessageRepository
import com.bradguard.child.detection.DefaultKeywords
import com.bradguard.child.push.AlertPusher
import com.bradguard.child.push.SummaryPusher
import com.bradguard.child.settings.SettingsStore

/** Simple hand-rolled dependency graph - deliberately no DI framework given the app's size. */
class AppGraph(context: Context) {

    val appContext: Context = context.applicationContext

    val database: AppDatabase by lazy { AppDatabase.get(appContext) }
    val settingsStore: SettingsStore by lazy { SettingsStore(appContext) }

    val alertPusher: AlertPusher by lazy { AlertPusher(this) }
    val summaryPusher: SummaryPusher by lazy { SummaryPusher(this) }

    val messageRepository: MessageRepository by lazy {
        MessageRepository(
            messageDao = database.messageDao(),
            alertDao = database.alertDao(),
            keywordDao = database.keywordDao(),
            onAlertRaised = { alert -> alertPusher.pushAsync(alert) },
        )
    }

    val alertRepository: AlertRepository by lazy {
        AlertRepository(
            alertDao = database.alertDao(),
            keywordDao = database.keywordDao(),
            onAlertRaised = { alert -> alertPusher.pushAsync(alert) },
        )
    }

    suspend fun seedDefaultsIfNeeded() {
        if (database.keywordDao().count() == 0) {
            DefaultKeywords.seedList().forEach { database.keywordDao().insert(it) }
        }
    }
}
