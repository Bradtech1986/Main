package com.bradguard.parent.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.bradguard.common.Protocol
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "bradguard_parent_settings")

/** Where and how to reach the child device, plus this parent server's own listening port. */
class SettingsStore(private val context: Context) {

    private object Keys {
        val TOKEN = stringPreferencesKey("pairing_token")
        val CHILD_LABEL = stringPreferencesKey("child_label")
        val CHILD_HOST = stringPreferencesKey("child_host")
        val CHILD_PORT = intPreferencesKey("child_port")
        val LOCAL_SERVER_PORT = intPreferencesKey("local_server_port")
        val ONBOARDED = booleanPreferencesKey("onboarded")
    }

    val tokenFlow: Flow<String> = context.dataStore.data.map { it[Keys.TOKEN] ?: "" }
    val childLabelFlow: Flow<String> = context.dataStore.data.map { it[Keys.CHILD_LABEL] ?: "Caleb's phone" }
    val childHostFlow: Flow<String> = context.dataStore.data.map { it[Keys.CHILD_HOST] ?: "" }
    val childPortFlow: Flow<Int> = context.dataStore.data.map { it[Keys.CHILD_PORT] ?: Protocol.CHILD_DEFAULT_PORT }
    val localServerPortFlow: Flow<Int> =
        context.dataStore.data.map { it[Keys.LOCAL_SERVER_PORT] ?: Protocol.PARENT_DEFAULT_PORT }
    val onboardedFlow: Flow<Boolean> = context.dataStore.data.map { it[Keys.ONBOARDED] ?: false }

    suspend fun token(): String = tokenFlow.first()
    suspend fun childHost(): String = childHostFlow.first()
    suspend fun childPort(): Int = childPortFlow.first()
    suspend fun localServerPort(): Int = localServerPortFlow.first()

    suspend fun setToken(token: String) {
        context.dataStore.edit { it[Keys.TOKEN] = token }
    }

    suspend fun setChildDevice(label: String, host: String, port: Int) {
        context.dataStore.edit {
            it[Keys.CHILD_LABEL] = label
            it[Keys.CHILD_HOST] = host
            it[Keys.CHILD_PORT] = port
        }
    }

    suspend fun setLocalServerPort(port: Int) {
        context.dataStore.edit { it[Keys.LOCAL_SERVER_PORT] = port }
    }

    suspend fun setOnboarded(done: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDED] = done }
    }
}
