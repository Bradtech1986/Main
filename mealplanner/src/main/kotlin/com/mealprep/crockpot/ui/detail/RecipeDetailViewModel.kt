package com.mealprep.crockpot.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mealprep.crockpot.data.RecipeCatalog
import com.mealprep.crockpot.data.model.Recipe
import com.mealprep.crockpot.data.repo.MealPlanRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RecipeDetailUiState(val recipe: Recipe?, val inPlan: Boolean)

class RecipeDetailViewModel(
    private val repository: MealPlanRepository,
    private val recipeId: String,
) : ViewModel() {

    private val recipe: Recipe? = RecipeCatalog.all.firstOrNull { it.id == recipeId }

    val uiState: StateFlow<RecipeDetailUiState> = repository.isPlanned(recipeId)
        .map { inPlan -> RecipeDetailUiState(recipe, inPlan) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RecipeDetailUiState(recipe, false))

    fun toggle() {
        val current = recipe ?: return
        viewModelScope.launch {
            if (uiState.value.inPlan) {
                repository.removeFromPlan(current.id)
            } else {
                repository.addToPlan(current)
            }
        }
    }
}
