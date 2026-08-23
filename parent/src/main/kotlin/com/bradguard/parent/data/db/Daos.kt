package com.bradguard.parent.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface AlertDao {
    @Insert
    suspend fun insert(alert: AlertEntity): Long

    @Query("SELECT * FROM alerts ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<AlertEntity>>

    @Query("SELECT COUNT(*) FROM alerts")
    suspend fun count(): Int
}

@Dao
interface SummaryDao {
    @Insert
    suspend fun insert(summary: SummaryEntity): Long

    @Query("SELECT * FROM summaries ORDER BY receivedAtMillis DESC")
    fun observeAll(): Flow<List<SummaryEntity>>

    @Query("SELECT * FROM summaries ORDER BY receivedAtMillis DESC LIMIT 1")
    suspend fun getLatest(): SummaryEntity?
}

@Dao
interface CachedMessageDao {
    @Query("DELETE FROM cached_messages")
    suspend fun clear()

    @Insert
    suspend fun insertAll(messages: List<CachedMessageEntity>)

    @Transaction
    suspend fun replaceAll(messages: List<CachedMessageEntity>) {
        clear()
        insertAll(messages)
    }

    @Query("SELECT * FROM cached_messages ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<CachedMessageEntity>>
}
