package com.mealprep.crockpot.ui.plan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mealprep.crockpot.data.grocery.PlannedRecipe
import com.mealprep.crockpot.data.repo.MealPlanRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MealPlanUiState(val planned: List<PlannedRecipe> = emptyList()) {
    val totalCostUsd: Double get() = planned.sumOf { it.recipe.costPerServingUsd * it.servings }
    val totalServings: Int get() = planned.sumOf { it.servings }
}

class MealPlanViewModel(private val repository: MealPlanRepository) : ViewModel() {

    val uiState: StateFlow<MealPlanUiState> = repository.plannedRecipes
        .map { MealPlanUiState(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MealPlanUiState())

    fun remove(recipeId: String) {
        viewModelScope.launch { repository.removeFromPlan(recipeId) }
    }

    fun setServings(recipeId: String, servings: Int) {
        viewModelScope.launch { repository.setServings(recipeId, servings) }
    }

    fun clearPlan() {
        viewModelScope.launch { repository.clearPlan() }
    }
}
