package com.bradguard.child.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.bradguard.common.Protocol
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.dataStore by preferencesDataStore(name = "bradguard_child_settings")

/**
 * Scalar device settings, shared across every parent endpoint. The pairing
 * token must be copied into each BradGuard Parent app's setup screen -
 * requests without a matching [Protocol.AUTH_HEADER] are rejected.
 */
class SettingsStore(private val context: Context) {

    private object Keys {
        val TOKEN = stringPreferencesKey("pairing_token")
        val SERVER_PORT = intPreferencesKey("server_port")
        val DEVICE_LABEL = stringPreferencesKey("device_label")
        val SUMMARY_HOUR = intPreferencesKey("summary_hour")
        val SUMMARY_MINUTE = intPreferencesKey("summary_minute")
        val VPN_KILLED = booleanPreferencesKey("vpn_killed")
        val ONBOARDED = booleanPreferencesKey("onboarded")
        val LAST_SENT_SMS_ID = longPreferencesKey("last_sent_sms_id")
    }

    val tokenFlow: Flow<String> = context.dataStore.data.map { it[Keys.TOKEN] ?: "" }
    val serverPortFlow: Flow<Int> = context.dataStore.data.map { it[Keys.SERVER_PORT] ?: Protocol.CHILD_DEFAULT_PORT }
    val deviceLabelFlow: Flow<String> = context.dataStore.data.map { it[Keys.DEVICE_LABEL] ?: "Caleb's phone" }
    val summaryHourFlow: Flow<Int> = context.dataStore.data.map { it[Keys.SUMMARY_HOUR] ?: 20 }
    val summaryMinuteFlow: Flow<Int> = context.dataStore.data.map { it[Keys.SUMMARY_MINUTE] ?: 0 }
    val vpnKilledFlow: Flow<Boolean> = context.dataStore.data.map { it[Keys.VPN_KILLED] ?: false }
    val onboardedFlow: Flow<Boolean> = context.dataStore.data.map { it[Keys.ONBOARDED] ?: false }

    suspend fun token(): String = tokenFlow.first()
    suspend fun serverPort(): Int = serverPortFlow.first()
    suspend fun summaryTime(): Pair<Int, Int> = summaryHourFlow.first() to summaryMinuteFlow.first()

    suspend fun ensureToken(): String {
        val existing = token()
        if (existing.isNotBlank()) return existing
        val generated = UUID.randomUUID().toString().replace("-", "")
        context.dataStore.edit { it[Keys.TOKEN] = generated }
        return generated
    }

    suspend fun setToken(token: String) {
        context.dataStore.edit { it[Keys.TOKEN] = token }
    }

    suspend fun setServerPort(port: Int) {
        context.dataStore.edit { it[Keys.SERVER_PORT] = port }
    }

    suspend fun setDeviceLabel(label: String) {
        context.dataStore.edit { it[Keys.DEVICE_LABEL] = label }
    }

    suspend fun setSummaryTime(hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.SUMMARY_HOUR] = hour
            it[Keys.SUMMARY_MINUTE] = minute
        }
    }

    suspend fun setVpnKilled(killed: Boolean) {
        context.dataStore.edit { it[Keys.VPN_KILLED] = killed }
    }

    suspend fun setOnboarded(done: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDED] = done }
    }

    suspend fun lastSentSmsId(): Long = context.dataStore.data.map { it[Keys.LAST_SENT_SMS_ID] ?: 0L }.first()

    suspend fun setLastSentSmsId(id: Long) {
        context.dataStore.edit { it[Keys.LAST_SENT_SMS_ID] = id }
    }
}
