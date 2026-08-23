package com.bradguard.parent.data.db

import com.bradguard.common.AlertDto
import com.bradguard.common.MessageDto
import com.bradguard.common.SummaryDto

fun SummaryDto.toEntity(receivedAtMillis: Long): SummaryEntity = SummaryEntity(
    dateIso = dateIso,
    messageCount = messageCount,
    incomingCount = incomingCount,
    outgoingCount = outgoingCount,
    flaggedCount = flaggedCount,
    contacts = contacts.joinToString(","),
    generatedAtMillis = generatedAtMillis,
    receivedAtMillis = receivedAtMillis,
)

fun AlertDto.toEntity(receivedAtMillis: Long): AlertEntity = AlertEntity(
    source = source,
    contact = contact,
    excerpt = excerpt,
    keyword = keyword,
    category = category,
    timestampMillis = timestampMillis,
    receivedAtMillis = receivedAtMillis,
)

fun MessageDto.toCachedEntity(): CachedMessageEntity = CachedMessageEntity(
    remoteId = id,
    contact = contact,
    body = body,
    direction = direction,
    timestampMillis = timestampMillis,
    flagged = flagged,
    matchedKeywords = matchedKeywords.joinToString(","),
)
