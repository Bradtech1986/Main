package com.bradguard.child.summary

import com.bradguard.child.data.db.MessageDao
import com.bradguard.common.MessageDirection
import com.bradguard.common.SummaryDto
import java.time.LocalDate
import java.time.ZoneId

class SummaryBuilder(private val messageDao: MessageDao) {

    suspend fun buildToday(): SummaryDto {
        val start = startOfTodayMillis()
        val messages = messageDao.getSince(start)
        val incoming = messages.count { it.direction == MessageDirection.INCOMING }
        val outgoing = messages.count { it.direction == MessageDirection.OUTGOING }
        val flagged = messages.count { it.flagged }
        val contacts = messages.map { it.contact }.distinct().sorted()

        return SummaryDto(
            dateIso = LocalDate.now().toString(),
            messageCount = messages.size,
            incomingCount = incoming,
            outgoingCount = outgoing,
            flaggedCount = flagged,
            contacts = contacts,
            generatedAtMillis = System.currentTimeMillis(),
        )
    }

    companion object {
        fun startOfTodayMillis(): Long =
            LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }
}
