package com.mealprep.crockpot.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A recipe the user has added to their current meal plan, with a per-plan servings override. */
@Entity(tableName = "planned_meals")
data class PlannedMealEntity(
    @PrimaryKey val recipeId: String,
    val servings: Int,
    val addedAtMillis: Long,
)

/** Checked/unchecked state for one merged grocery-list line, keyed by [GroceryListGenerator]'s line key. */
@Entity(tableName = "grocery_checks")
data class GroceryCheckEntity(
    @PrimaryKey val itemKey: String,
    val checked: Boolean,
)

/** A user-added item that isn't part of any recipe (e.g. "paper towels"). */
@Entity(tableName = "custom_grocery_items")
data class CustomGroceryItemEntity(
    @PrimaryKey val id: String,
    val label: String,
    val category: String,
    val checked: Boolean,
    val createdAtMillis: Long,
)
