package com.bradguard.child.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [MessageEntity::class, AlertEntity::class, KeywordEntity::class, ParentEndpointEntity::class],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun messageDao(): MessageDao
    abstract fun alertDao(): AlertDao
    abstract fun keywordDao(): KeywordDao
    abstract fun parentEndpointDao(): ParentEndpointDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "bradguard-child.db",
                ).build().also { instance = it }
            }
    }
}
