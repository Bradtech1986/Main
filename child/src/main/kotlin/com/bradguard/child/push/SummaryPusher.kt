package com.bradguard.child.push

import android.util.Log
import com.bradguard.child.AppGraph
import com.bradguard.child.data.db.ParentEndpointEntity
import com.bradguard.child.summary.SummaryBuilder
import com.bradguard.common.Protocol
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Pushes the daily summary to every configured parent device at the configured time. */
class SummaryPusher(private val graph: AppGraph) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()
    private val json = Json

    suspend fun pushDailySummary() {
        val token = graph.settingsStore.token()
        if (token.isBlank()) return
        val endpoints = graph.database.parentEndpointDao().getAll()
        if (endpoints.isEmpty()) return

        val summary = SummaryBuilder(graph.database.messageDao()).buildToday()
        val bodyJson = json.encodeToString(summary)
        endpoints.forEach { sendTo(it, token, bodyJson) }
    }

    private fun sendTo(endpoint: ParentEndpointEntity, token: String, bodyJson: String) {
        val body = bodyJson.toRequestBody("application/json".toMediaType())
        val request = Request.Builder()
            .url("http://${endpoint.host}:${endpoint.port}${Protocol.ROUTE_PUSH_SUMMARY}")
            .addHeader(Protocol.AUTH_HEADER, token)
            .post(body)
            .build()
        try {
            client.newCall(request).execute().close()
        } catch (e: IOException) {
            Log.w(TAG, "Failed to push summary to ${endpoint.label}: ${e.message}")
        }
    }

    companion object {
        private const val TAG = "SummaryPusher"
    }
}
