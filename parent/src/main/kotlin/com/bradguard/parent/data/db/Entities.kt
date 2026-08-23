package com.bradguard.parent.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.bradguard.common.AlertSource
import com.bradguard.common.KeywordCategory
import com.bradguard.common.MessageDirection

@Entity(tableName = "alerts")
data class AlertEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val source: AlertSource,
    val contact: String,
    val excerpt: String,
    val keyword: String,
    val category: KeywordCategory,
    val timestampMillis: Long,
    val receivedAtMillis: Long,
)

@Entity(tableName = "summaries")
data class SummaryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateIso: String,
    val messageCount: Int,
    val incomingCount: Int,
    val outgoingCount: Int,
    val flaggedCount: Int,
    val contacts: String,
    val generatedAtMillis: Long,
    val receivedAtMillis: Long,
)

/** A snapshot of "today's" messages as last fetched from the child device - replaced on every refresh. */
@Entity(tableName = "cached_messages")
data class CachedMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val remoteId: Long,
    val contact: String,
    val body: String,
    val direction: MessageDirection,
    val timestampMillis: Long,
    val flagged: Boolean,
    val matchedKeywords: String,
)
