package com.bradguard.parent.server

import com.bradguard.parent.AppGraph
import com.bradguard.parent.data.db.toEntity
import com.bradguard.common.AlertDto
import com.bradguard.common.Protocol
import com.bradguard.common.SimpleResult
import com.bradguard.common.SummaryDto
import fi.iki.elonen.NanoHTTPD
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Local HTTP server the child device pushes real-time alerts and daily
 * summaries to. Only reachable over the private Tailscale network; every
 * request must carry the shared-secret [Protocol.AUTH_HEADER].
 */
class ParentHttpServer(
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
                Protocol.ROUTE_PUSH_ALERT -> handleAlert(readBody(session))
                Protocol.ROUTE_PUSH_SUMMARY -> handleSummary(readBody(session))
                else -> jsonResponse(Response.Status.NOT_FOUND, SimpleResult(false, "not found"))
            }
        } catch (e: Exception) {
            jsonResponse(Response.Status.INTERNAL_ERROR, SimpleResult(false, e.message ?: "error"))
        }
    }

    private fun readBody(session: IHTTPSession): String {
        val files = HashMap<String, String>()
        session.parseBody(files)
        return files["postData"] ?: ""
    }

    private fun handleAlert(body: String): Response = runBlocking {
        val dto = json.decodeFromString<AlertDto>(body)
        graph.database.alertDao().insert(dto.toEntity(receivedAtMillis = System.currentTimeMillis()))
        graph.alertNotifier.notifyAlert(dto)
        jsonResponse(Response.Status.OK, SimpleResult(true))
    }

    private fun handleSummary(body: String): Response = runBlocking {
        val dto = json.decodeFromString<SummaryDto>(body)
        graph.database.summaryDao().insert(dto.toEntity(receivedAtMillis = System.currentTimeMillis()))
        jsonResponse(Response.Status.OK, SimpleResult(true))
    }

    private inline fun <reified T> jsonResponse(status: Response.Status, body: T): Response =
        newFixedLengthResponse(status, "application/json", json.encodeToString(body))
}
