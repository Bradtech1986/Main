package com.bradguard.child.data.repo

import com.bradguard.child.data.db.AlertDao
import com.bradguard.child.data.db.AlertEntity
import com.bradguard.child.data.db.KeywordDao
import com.bradguard.child.detection.KeywordMatcher
import com.bradguard.common.AlertSource

class AlertRepository(
    private val alertDao: AlertDao,
    private val keywordDao: KeywordDao,
    private val onAlertRaised: suspend (AlertEntity) -> Unit,
) {
    /**
     * Runs the keyword watch-list against text pulled from another app's
     * notification (via NotificationListenerService). Notifications don't
     * belong to a "conversation" the same way SMS does, so only flagged hits
     * are stored - there is no full notification-text log.
     */
    suspend fun recordNotificationText(sourceApp: String, text: String, timestampMillis: Long) {
        val matcher = KeywordMatcher(keywordDao.getEnabled())
        val hits = matcher.findMatches(text)

        hits.forEach { hit ->
            val alert = AlertEntity(
                source = AlertSource.NOTIFICATION,
                contact = sourceApp,
                excerpt = text.take(160),
                keyword = hit.term,
                category = hit.category,
                timestampMillis = timestampMillis,
            )
            val id = alertDao.insert(alert)
            onAlertRaised(alert.copy(id = id))
        }
    }

    suspend fun all() = alertDao.getAll()

    suspend fun since(sinceMillis: Long) = alertDao.getSince(sinceMillis)

    suspend fun unpushed() = alertDao.getUnpushed()

    suspend fun markPushed(alert: AlertEntity) {
        alertDao.update(alert.copy(pushed = true))
    }
}
