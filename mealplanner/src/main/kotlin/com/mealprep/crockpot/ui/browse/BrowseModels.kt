package com.mealprep.crockpot.ui.browse

import com.mealprep.crockpot.data.model.Cuisine
import com.mealprep.crockpot.data.model.Recipe

enum class SortOption(val label: String) {
    RATING("Top rated"),
    PROTEIN("Highest protein"),
    CALORIES("Lowest calories"),
    COST("Cheapest"),
}

data class BrowseFilters(
    val query: String = "",
    val kidFriendlyOnly: Boolean = false,
    val highProteinOnly: Boolean = false,
    val lowCalorieOnly: Boolean = false,
    val fewIngredientsOnly: Boolean = false,
    val budgetOnly: Boolean = false,
    val sort: SortOption = SortOption.RATING,
) {
    val hasActiveToggle: Boolean
        get() = kidFriendlyOnly || highProteinOnly || lowCalorieOnly || fewIngredientsOnly || budgetOnly

    fun matches(recipe: Recipe): Boolean {
        if (query.isNotBlank() && !recipe.name.contains(query, ignoreCase = true)) return false
        if (kidFriendlyOnly && !recipe.kidFriendly) return false
        if (highProteinOnly && !recipe.isHighProtein) return false
        if (lowCalorieOnly && !recipe.isLowCalorie) return false
        if (fewIngredientsOnly && !recipe.isFewIngredients) return false
        if (budgetOnly && !recipe.isBudgetPick) return false
        return true
    }

    fun comparator(): Comparator<Recipe> = when (sort) {
        SortOption.RATING -> compareByDescending { it.rating }
        SortOption.PROTEIN -> compareByDescending { it.proteinGramsPerServing }
        SortOption.CALORIES -> compareBy { it.caloriesPerServing }
        SortOption.COST -> compareBy { it.costPerServingUsd }
    }
}

data class RecipeCardState(val recipe: Recipe, val inPlan: Boolean)

data class CuisineSection(val cuisine: Cuisine, val recipes: List<RecipeCardState>)

data class BrowseUiState(
    val filters: BrowseFilters = BrowseFilters(),
    val sections: List<CuisineSection> = emptyList(),
    val planCount: Int = 0,
    val totalMatching: Int = 0,
)
