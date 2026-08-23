package com.bradguard.child.push

import android.util.Log
import com.bradguard.child.AppGraph
import com.bradguard.child.data.db.AlertEntity
import com.bradguard.child.data.db.ParentEndpointEntity
import com.bradguard.child.data.db.toDto
import com.bradguard.common.Protocol
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Pushes a real-time keyword-hit alert to every configured parent device.
 * If none are reachable right now the alert stays `pushed = false` in Room
 * and [retryUnpushed] (invoked by the periodic keep-alive worker) tries again
 * later - there is no cloud queue to hold it for us.
 */
class AlertPusher(private val graph: AppGraph) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()
    private val json = Json

    fun pushAsync(alert: AlertEntity) {
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch { push(alert) }
    }

    suspend fun retryUnpushed() {
        graph.alertRepository.unpushed().forEach { push(it) }
    }

    private suspend fun push(alert: AlertEntity) {
        val token = graph.settingsStore.token()
        if (token.isBlank()) return
        val endpoints = graph.database.parentEndpointDao().getAll()
        if (endpoints.isEmpty()) return

        var anySuccess = false
        val bodyJson = json.encodeToString(alert.toDto())
        for (endpoint in endpoints) {
            if (sendTo(endpoint, token, Protocol.ROUTE_PUSH_ALERT, bodyJson)) anySuccess = true
        }
        if (anySuccess) graph.alertRepository.markPushed(alert)
    }

    private fun sendTo(endpoint: ParentEndpointEntity, token: String, route: String, bodyJson: String): Boolean {
        val body = bodyJson.toRequestBody("application/json".toMediaType())
        val request = Request.Builder()
            .url("http://${endpoint.host}:${endpoint.port}$route")
            .addHeader(Protocol.AUTH_HEADER, token)
            .post(body)
            .build()
        return try {
            client.newCall(request).execute().use { it.isSuccessful }
        } catch (e: IOException) {
            Log.w(TAG, "Failed to push to ${endpoint.label} (${endpoint.host}:${endpoint.port}): ${e.message}")
            false
        }
    }

    companion object {
        private const val TAG = "AlertPusher"
    }
}
