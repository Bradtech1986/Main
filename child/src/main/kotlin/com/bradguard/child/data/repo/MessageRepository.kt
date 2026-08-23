package com.bradguard.child.data.repo

import com.bradguard.child.data.db.AlertDao
import com.bradguard.child.data.db.AlertEntity
import com.bradguard.child.data.db.KeywordDao
import com.bradguard.child.data.db.MessageDao
import com.bradguard.child.data.db.MessageEntity
import com.bradguard.child.detection.KeywordMatcher
import com.bradguard.common.AlertSource
import com.bradguard.common.MessageDirection

class MessageRepository(
    private val messageDao: MessageDao,
    private val alertDao: AlertDao,
    private val keywordDao: KeywordDao,
    private val onAlertRaised: suspend (AlertEntity) -> Unit,
) {
    /**
     * Runs the keyword watch-list against an SMS body, stores it, and - if
     * flagged - raises an alert and notifies [onAlertRaised] so it can be
     * pushed to the parent devices in real time.
     */
    suspend fun recordSms(contact: String, body: String, direction: MessageDirection, timestampMillis: Long) {
        val matcher = KeywordMatcher(keywordDao.getEnabled())
        val hits = matcher.findMatches(body)

        messageDao.insert(
            MessageEntity(
                contact = contact,
                body = body,
                direction = direction,
                timestampMillis = timestampMillis,
                flagged = hits.isNotEmpty(),
                matchedKeywords = hits.joinToString(",") { it.term },
            ),
        )

        hits.forEach { hit ->
            val alert = AlertEntity(
                source = AlertSource.SMS,
                contact = contact,
                excerpt = body.take(160),
                keyword = hit.term,
                category = hit.category,
                timestampMillis = timestampMillis,
            )
            val id = alertDao.insert(alert)
            onAlertRaised(alert.copy(id = id))
        }
    }

    suspend fun countToday(startOfDayMillis: Long) = messageDao.countSince(startOfDayMillis)

    suspend fun messagesSince(sinceMillis: Long) = messageDao.getSince(sinceMillis)

    suspend fun latestMessage() = messageDao.getLatest()
}
