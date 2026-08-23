package com.bradguard.common

import kotlinx.serialization.Serializable

enum class MessageDirection { INCOMING, OUTGOING }

enum class KeywordCategory {
    BULLYING, SEXUAL, ABUSIVE, MEETUP_REQUEST, LOCATION_QUESTION, SECRECY, CUSTOM
}

enum class AlertSource { SMS, NOTIFICATION }

@Serializable
data class MessageDto(
    val id: Long,
    val contact: String,
    val body: String,
    val direction: MessageDirection,
    val timestampMillis: Long,
    val flagged: Boolean,
    val matchedKeywords: List<String> = emptyList(),
)

@Serializable
data class AlertDto(
    val id: Long,
    val source: AlertSource,
    val contact: String,
    val excerpt: String,
    val keyword: String,
    val category: KeywordCategory,
    val timestampMillis: Long,
)

@Serializable
data class SummaryDto(
    val dateIso: String,
    val messageCount: Int,
    val incomingCount: Int,
    val outgoingCount: Int,
    val flaggedCount: Int,
    val contacts: List<String>,
    val generatedAtMillis: Long,
)

@Serializable
data class StatusDto(
    val deviceLabel: String,
    val internetKilled: Boolean,
    val monitorServiceRunning: Boolean,
    val lastMessageAtMillis: Long?,
    val appVersion: String,
)

@Serializable
data class MessagesResponse(val messages: List<MessageDto>)

@Serializable
data class AlertsResponse(val alerts: List<AlertDto>)

@Serializable
data class SimpleResult(val ok: Boolean, val message: String = "")
