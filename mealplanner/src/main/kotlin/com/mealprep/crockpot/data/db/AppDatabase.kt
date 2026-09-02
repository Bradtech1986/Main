package com.mealprep.crockpot.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [PlannedMealEntity::class, GroceryCheckEntity::class, CustomGroceryItemEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun plannedMealDao(): PlannedMealDao
    abstract fun groceryCheckDao(): GroceryCheckDao
    abstract fun customGroceryItemDao(): CustomGroceryItemDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "crockpot-planner.db",
                ).build().also { instance = it }
            }
    }
}
