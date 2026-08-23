package com.bradguard.child.server

import com.bradguard.child.AppGraph
import com.bradguard.child.data.db.toDto
import com.bradguard.child.summary.SummaryBuilder
import com.bradguard.child.vpn.VpnController
import com.bradguard.common.AlertsResponse
import com.bradguard.common.MessagesResponse
import com.bradguard.common.Protocol
import com.bradguard.common.SimpleResult
import com.bradguard.common.StatusDto
import com.bradguard.child.BuildConfig
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import fi.iki.elonen.NanoHTTPD

/**
 * Local HTTP server the BradGuard Parent app talks to over the private
 * Tailscale network - never exposed publicly. Every request must carry the
 * shared-secret [Protocol.AUTH_HEADER]; nothing here reaches the open
 * internet on its own.
 */
class ChildHttpServer(
    private val graph: AppGraph,
    port: Int,
) : NanoHTTPD(port) {

    private val json = Json { ignoreUnknownKeys = true }

    override fun serve(session: IHTTPSession): Response {
        val provided = session.headers[Protocol.AUTH_HEADER.lowercase()]
        val expected = runBlocking { graph.settingsStore.token() }
        if (expected.isBlank() || provided.isNullOrBlank() || provided != expected) {
            return jsonResponse(Response.Status.UNAUTHORIZED, SimpleResult(false, "unauthorized"))
        }

        return try {
            when (session.uri) {
                Protocol.ROUTE_STATUS -> handleStatus()
                Protocol.ROUTE_SUMMARY_TODAY -> handleSummaryToday()
                Protocol.ROUTE_MESSAGES_TODAY -> handleMessagesToday()
                Protocol.ROUTE_ALERTS -> handleAlerts()
                Protocol.ROUTE_KILL -> handleKill()
                Protocol.ROUTE_RESTORE -> handleRestore()
                else -> jsonResponse(Response.Status.NOT_FOUND, SimpleResult(false, "not found"))
            }
        } catch (e: Exception) {
            jsonResponse(Response.Status.INTERNAL_ERROR, SimpleResult(false, e.message ?: "error"))
        }
    }

    private fun handleStatus(): Response = runBlocking {
        val latest = graph.database.messageDao().getLatest()
        val dto = StatusDto(
            deviceLabel = graph.settingsStore.deviceLabelFlow.first(),
            internetKilled = graph.settingsStore.vpnKilledFlow.first(),
            monitorServiceRunning = true,
            lastMessageAtMillis = latest?.timestampMillis,
            appVersion = BuildConfig.VERSION_NAME,
        )
        jsonResponse(Response.Status.OK, dto)
    }

    private fun handleSummaryToday(): Response = runBlocking {
        val summary = SummaryBuilder(graph.database.messageDao()).buildToday()
        jsonResponse(Response.Status.OK, summary)
    }

    private fun handleMessagesToday(): Response = runBlocking {
        val since = SummaryBuilder.startOfTodayMillis()
        val messages = graph.messageRepository.messagesSince(since).map { it.toDto() }
        jsonResponse(Response.Status.OK, MessagesResponse(messages))
    }

    private fun handleAlerts(): Response = runBlocking {
        val thirtyDaysAgo = System.currentTimeMillis() - THIRTY_DAYS_MILLIS
        val alerts = graph.alertRepository.since(thirtyDaysAgo).map { it.toDto() }
        jsonResponse(Response.Status.OK, AlertsResponse(alerts))
    }

    private fun handleKill(): Response {
        VpnController.kill(graph.appContext)
        return jsonResponse(Response.Status.OK, SimpleResult(true, "internet killed"))
    }

    private fun handleRestore(): Response {
        VpnController.restore(graph.appContext)
        return jsonResponse(Response.Status.OK, SimpleResult(true, "internet restored"))
    }

    private inline fun <reified T> jsonResponse(status: Response.Status, body: T): Response =
        newFixedLengthResponse(status, "application/json", json.encodeToString(body))

    companion object {
        private const val THIRTY_DAYS_MILLIS = 30L * 24 * 60 * 60 * 1000
    }
}
