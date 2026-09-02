package com.mealprep.crockpot.data.model

/**
 * A crockpot recipe. Nutrition, cost, and rating figures are rounded, real-world estimates
 * compiled from well-known recipe sites (see [sourceNote]) for recipes of this style - they are
 * a practical planning guide, not lab-verified nutrition facts.
 */
data class Recipe(
    val id: String,
    val name: String,
    val cuisine: Cuisine,
    val rating: Double,
    val ratingCountLabel: String,
    val sourceNote: String,
    val servings: Int,
    val caloriesPerServing: Int,
    val proteinGramsPerServing: Int,
    val costPerServingUsd: Double,
    val prepMinutes: Int,
    val lowHours: Double,
    val highHours: Double,
    val kidFriendly: Boolean,
    val ingredients: List<Ingredient>,
    val instructions: List<String>,
    val tip: String? = null,
) {
    val ingredientCount: Int get() = ingredients.size
    val isFewIngredients: Boolean get() = ingredientCount <= 6
    val isHighProtein: Boolean get() = proteinGramsPerServing >= 28
    val isLowCalorie: Boolean get() = caloriesPerServing <= 400
    val isBudgetPick: Boolean get() = costPerServingUsd <= 2.50
    val totalCostUsd: Double get() = costPerServingUsd * servings
}
