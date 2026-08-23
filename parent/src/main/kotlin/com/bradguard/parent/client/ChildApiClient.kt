package com.bradguard.parent.client

import android.util.Log
import com.bradguard.common.AlertDto
import com.bradguard.common.AlertsResponse
import com.bradguard.common.MessageDto
import com.bradguard.common.MessagesResponse
import com.bradguard.common.Protocol
import com.bradguard.common.SimpleResult
import com.bradguard.common.StatusDto
import com.bradguard.common.SummaryDto
import com.bradguard.parent.settings.SettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

sealed class ApiResult<out T> {
    data class Success<T>(val value: T) : ApiResult<T>()
    data class Failure(val message: String) : ApiResult<Nothing>()
}

/** Talks to the child device's local HTTP server over Tailscale - GET for reads, POST for the kill switch. */
class ChildApiClient(private val settingsStore: SettingsStore) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun getStatus(): ApiResult<StatusDto> = get(Protocol.ROUTE_STATUS)

    suspend fun getSummaryToday(): ApiResult<SummaryDto> = get(Protocol.ROUTE_SUMMARY_TODAY)

    suspend fun getMessagesToday(): ApiResult<List<MessageDto>> =
        when (val result = get<MessagesResponse>(Protocol.ROUTE_MESSAGES_TODAY)) {
            is ApiResult.Success -> ApiResult.Success(result.value.messages)
            is ApiResult.Failure -> result
        }

    suspend fun getAlerts(): ApiResult<List<AlertDto>> =
        when (val result = get<AlertsResponse>(Protocol.ROUTE_ALERTS)) {
            is ApiResult.Success -> ApiResult.Success(result.value.alerts)
            is ApiResult.Failure -> result
        }

    suspend fun killInternet(): ApiResult<SimpleResult> = post(Protocol.ROUTE_KILL)

    suspend fun restoreInternet(): ApiResult<SimpleResult> = post(Protocol.ROUTE_RESTORE)

    private suspend inline fun <reified T> get(route: String): ApiResult<T> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder().url(urlFor(route)).addHeader(Protocol.AUTH_HEADER, token()).get().build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext ApiResult.Failure("HTTP ${response.code}")
                val body = response.body?.string() ?: return@withContext ApiResult.Failure("empty response")
                ApiResult.Success(json.decodeFromString(body))
            }
        } catch (e: IOException) {
            Log.w(TAG, "GET $route failed: ${e.message}")
            ApiResult.Failure(e.message ?: "network error")
        }
    }

    private suspend inline fun <reified T> post(route: String): ApiResult<T> = withContext(Dispatchers.IO) {
        try {
            val body = "{}".toRequestBody()
            val request = Request.Builder().url(urlFor(route)).addHeader(Protocol.AUTH_HEADER, token()).post(body).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext ApiResult.Failure("HTTP ${response.code}")
                val respBody = response.body?.string() ?: return@withContext ApiResult.Failure("empty response")
                ApiResult.Success(json.decodeFromString(respBody))
            }
        } catch (e: IOException) {
            Log.w(TAG, "POST $route failed: ${e.message}")
            ApiResult.Failure(e.message ?: "network error")
        }
    }

    private suspend fun urlFor(route: String): String {
        val host = settingsStore.childHost()
        val port = settingsStore.childPort()
        return "http://$host:$port$route"
    }

    private suspend fun token(): String = settingsStore.token()

    companion object {
        private const val TAG = "ChildApiClient"
    }
}
