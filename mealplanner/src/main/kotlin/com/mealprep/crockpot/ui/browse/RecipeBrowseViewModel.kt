package com.mealprep.crockpot.ui.browse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mealprep.crockpot.data.RecipeCatalog
import com.mealprep.crockpot.data.model.Cuisine
import com.mealprep.crockpot.data.repo.MealPlanRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class RecipeBrowseViewModel(private val repository: MealPlanRepository) : ViewModel() {

    private val filters = MutableStateFlow(BrowseFilters())

    val uiState: StateFlow<BrowseUiState> = combine(filters, repository.plannedRecipes) { currentFilters, planned ->
        val plannedIds = planned.map { it.recipe.id }.toSet()
        val matching = RecipeCatalog.all.filter { currentFilters.matches(it) }
        val sections = Cuisine.entries.mapNotNull { cuisine ->
            val recipes = matching.filter { it.cuisine == cuisine }.sortedWith(currentFilters.comparator())
            if (recipes.isEmpty()) null else CuisineSection(cuisine, recipes.map { RecipeCardState(it, it.id in plannedIds) })
        }
        BrowseUiState(
            filters = currentFilters,
            sections = sections,
            planCount = planned.size,
            totalMatching = matching.size,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BrowseUiState())

    fun setQuery(query: String) {
        filters.value = filters.value.copy(query = query)
    }

    fun toggleKidFriendly() = updateFilters { it.copy(kidFriendlyOnly = !it.kidFriendlyOnly) }
    fun toggleHighProtein() = updateFilters { it.copy(highProteinOnly = !it.highProteinOnly) }
    fun toggleLowCalorie() = updateFilters { it.copy(lowCalorieOnly = !it.lowCalorieOnly) }
    fun toggleFewIngredients() = updateFilters { it.copy(fewIngredientsOnly = !it.fewIngredientsOnly) }
    fun toggleBudget() = updateFilters { it.copy(budgetOnly = !it.budgetOnly) }

    fun setSort(sort: SortOption) = updateFilters { it.copy(sort = sort) }

    private inline fun updateFilters(transform: (BrowseFilters) -> BrowseFilters) {
        filters.value = transform(filters.value)
    }

    fun togglePlanned(recipeId: String, currentlyPlanned: Boolean) {
        viewModelScope.launch {
            if (currentlyPlanned) {
                repository.removeFromPlan(recipeId)
            } else {
                RecipeCatalog.all.firstOrNull { it.id == recipeId }?.let { repository.addToPlan(it) }
            }
        }
    }
}
