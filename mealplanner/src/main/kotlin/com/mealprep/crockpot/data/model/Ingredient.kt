package com.mealprep.crockpot.data.model

/**
 * One recipe ingredient. [quantity]/[unit] are structured so the grocery-list generator can
 * combine matching ingredients across recipes; null means "to taste" / not a countable amount.
 */
data class Ingredient(
    val name: String,
    val quantity: Double?,
    val unit: String?,
    val category: GroceryCategory,
)
