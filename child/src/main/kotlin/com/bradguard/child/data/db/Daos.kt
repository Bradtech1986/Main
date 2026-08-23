package com.bradguard.child.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageDao {
    @Insert
    suspend fun insert(message: MessageEntity): Long

    @Query("SELECT * FROM messages WHERE timestampMillis >= :sinceMillis ORDER BY timestampMillis DESC")
    suspend fun getSince(sinceMillis: Long): List<MessageEntity>

    @Query("SELECT * FROM messages ORDER BY timestampMillis DESC LIMIT 1")
    suspend fun getLatest(): MessageEntity?

    @Query("SELECT COUNT(*) FROM messages WHERE timestampMillis >= :sinceMillis")
    suspend fun countSince(sinceMillis: Long): Int

    @Query("SELECT * FROM messages ORDER BY timestampMillis DESC LIMIT :limit")
    fun observeRecent(limit: Int = 200): Flow<List<MessageEntity>>
}

@Dao
interface AlertDao {
    @Insert
    suspend fun insert(alert: AlertEntity): Long

    @Update
    suspend fun update(alert: AlertEntity)

    @Query("SELECT * FROM alerts ORDER BY timestampMillis DESC")
    suspend fun getAll(): List<AlertEntity>

    @Query("SELECT * FROM alerts WHERE timestampMillis >= :sinceMillis ORDER BY timestampMillis DESC")
    suspend fun getSince(sinceMillis: Long): List<AlertEntity>

    @Query("SELECT * FROM alerts WHERE pushed = 0 ORDER BY timestampMillis ASC")
    suspend fun getUnpushed(): List<AlertEntity>

    @Query("SELECT * FROM alerts ORDER BY timestampMillis DESC LIMIT 200")
    fun observeRecent(): Flow<List<AlertEntity>>
}

@Dao
interface KeywordDao {
    @Insert
    suspend fun insert(keyword: KeywordEntity): Long

    @Update
    suspend fun update(keyword: KeywordEntity)

    @Delete
    suspend fun delete(keyword: KeywordEntity)

    @Query("SELECT * FROM keywords WHERE enabled = 1")
    suspend fun getEnabled(): List<KeywordEntity>

    @Query("SELECT * FROM keywords ORDER BY category, term")
    fun observeAll(): Flow<List<KeywordEntity>>

    @Query("SELECT COUNT(*) FROM keywords")
    suspend fun count(): Int
}

@Dao
interface ParentEndpointDao {
    @Insert
    suspend fun insert(endpoint: ParentEndpointEntity): Long

    @Update
    suspend fun update(endpoint: ParentEndpointEntity)

    @Delete
    suspend fun delete(endpoint: ParentEndpointEntity)

    @Query("SELECT * FROM parent_endpoints")
    suspend fun getAll(): List<ParentEndpointEntity>

    @Query("SELECT * FROM parent_endpoints")
    fun observeAll(): Flow<List<ParentEndpointEntity>>
}
