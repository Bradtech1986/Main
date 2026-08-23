package com.bradguard.child.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.bradguard.common.AlertSource
import com.bradguard.common.KeywordCategory
import com.bradguard.common.MessageDirection

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val contact: String,
    val body: String,
    val direction: MessageDirection,
    val timestampMillis: Long,
    val flagged: Boolean,
    /** Comma-separated matched keyword terms, empty when not flagged. */
    val matchedKeywords: String,
)

@Entity(tableName = "alerts")
data class AlertEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val source: AlertSource,
    val contact: String,
    val excerpt: String,
    val keyword: String,
    val category: KeywordCategory,
    val timestampMillis: Long,
    val pushed: Boolean = false,
)

@Entity(tableName = "keywords")
data class KeywordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val term: String,
    val category: KeywordCategory,
    val enabled: Boolean = true,
)

@Entity(tableName = "parent_endpoints")
data class ParentEndpointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val host: String,
    val port: Int,
)
