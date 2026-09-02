package com.mealprep.crockpot.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PlannedMealDao {
    @Query("SELECT * FROM planned_meals ORDER BY addedAtMillis ASC")
    fun observeAll(): Flow<List<PlannedMealEntity>>

    @Upsert
    suspend fun upsert(entity: PlannedMealEntity)

    @Query("DELETE FROM planned_meals WHERE recipeId = :recipeId")
    suspend fun delete(recipeId: String)

    @Query("DELETE FROM planned_meals")
    suspend fun clear()
}

@Dao
interface GroceryCheckDao {
    @Query("SELECT * FROM grocery_checks")
    fun observeAll(): Flow<List<GroceryCheckEntity>>

    @Upsert
    suspend fun upsert(entity: GroceryCheckEntity)

    @Query("DELETE FROM grocery_checks WHERE checked = 1")
    suspend fun clearChecked()

    @Query("DELETE FROM grocery_checks")
    suspend fun clearAll()
}

@Dao
interface CustomGroceryItemDao {
    @Query("SELECT * FROM custom_grocery_items ORDER BY createdAtMillis ASC")
    fun observeAll(): Flow<List<CustomGroceryItemEntity>>

    @Upsert
    suspend fun upsert(entity: CustomGroceryItemEntity)

    @Delete
    suspend fun delete(entity: CustomGroceryItemEntity)

    @Query("DELETE FROM custom_grocery_items WHERE checked = 1")
    suspend fun clearChecked()

    @Query("DELETE FROM custom_grocery_items")
    suspend fun clearAll()
}
