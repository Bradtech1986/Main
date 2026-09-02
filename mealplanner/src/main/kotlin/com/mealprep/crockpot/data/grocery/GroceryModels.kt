package com.mealprep.crockpot.data.grocery

import com.mealprep.crockpot.data.model.GroceryCategory

/** One line on the shopping list - either merged from one or more recipes, or user-added. */
data class GroceryLine(
    val key: String,
    val displayName: String,
    val quantityLabel: String?,
    val fromRecipes: List<String>,
    val checked: Boolean,
    val isCustom: Boolean = false,
)

data class GrocerySection(
    val category: GroceryCategory,
    val lines: List<GroceryLine>,
)

data class CustomGroceryItem(
    val id: String,
    val label: String,
    val category: GroceryCategory,
    val checked: Boolean,
)
