package com.bradguard.child.data.db

import com.bradguard.common.AlertDto
import com.bradguard.common.MessageDto

fun MessageEntity.toDto(): MessageDto = MessageDto(
    id = id,
    contact = contact,
    body = body,
    direction = direction,
    timestampMillis = timestampMillis,
    flagged = flagged,
    matchedKeywords = if (matchedKeywords.isBlank()) emptyList() else matchedKeywords.split(","),
)

fun AlertEntity.toDto(): AlertDto = AlertDto(
    id = id,
    source = source,
    contact = contact,
    excerpt = excerpt,
    keyword = keyword,
    category = category,
    timestampMillis = timestampMillis,
)
