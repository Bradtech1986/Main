package com.mealprep.crockpot.ui.grocery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mealprep.crockpot.data.grocery.GrocerySection
import com.mealprep.crockpot.data.model.GroceryCategory
import com.mealprep.crockpot.data.repo.MealPlanRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class GroceryListUiState(val sections: List<GrocerySection> = emptyList()) {
    private val allLines get() = sections.flatMap { it.lines }
    val totalCount: Int get() = allLines.size
    val checkedCount: Int get() = allLines.count { it.checked }
}

class GroceryListViewModel(private val repository: MealPlanRepository) : ViewModel() {

    val uiState: StateFlow<GroceryListUiState> = repository.groceryList
        .map { GroceryListUiState(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GroceryListUiState())

    fun setChecked(itemKey: String, checked: Boolean) {
        viewModelScope.launch { repository.setChecked(itemKey, checked) }
    }

    fun addCustomItem(label: String, category: GroceryCategory) {
        if (label.isBlank()) return
        viewModelScope.launch { repository.addCustomItem(label.trim(), category) }
    }

    fun clearChecked() {
        viewModelScope.launch { repository.clearCheckedItems() }
    }

    fun clearAll() {
        viewModelScope.launch { repository.clearGroceryList() }
    }
}
