package com.bradguard.parent

import android.content.Context
import com.bradguard.parent.client.ChildApiClient
import com.bradguard.parent.data.db.AppDatabase
import com.bradguard.parent.notifications.AlertNotifier
import com.bradguard.parent.settings.SettingsStore

/** Simple hand-rolled dependency graph - deliberately no DI framework given the app's size. */
class AppGraph(context: Context) {

    val appContext: Context = context.applicationContext

    val database: AppDatabase by lazy { AppDatabase.get(appContext) }
    val settingsStore: SettingsStore by lazy { SettingsStore(appContext) }
    val alertNotifier: AlertNotifier by lazy { AlertNotifier(appContext) }
    val childApiClient: ChildApiClient by lazy { ChildApiClient(settingsStore) }
}
