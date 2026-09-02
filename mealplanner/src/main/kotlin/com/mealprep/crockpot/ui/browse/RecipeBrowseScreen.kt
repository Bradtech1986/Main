package com.mealprep.crockpot.ui.browse

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.stickyHeader
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mealprep.crockpot.data.model.Recipe

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeBrowseScreen(
    uiState: BrowseUiState,
    onQueryChange: (String) -> Unit,
    onToggleKidFriendly: () -> Unit,
    onToggleHighProtein: () -> Unit,
    onToggleLowCalorie: () -> Unit,
    onToggleFewIngredients: () -> Unit,
    onToggleBudget: () -> Unit,
    onSortChange: (SortOption) -> Unit,
    onTogglePlanned: (String, Boolean) -> Unit,
    onOpenRecipe: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = uiState.filters.query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            placeholder = { Text("Search recipes") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = uiState.filters.kidFriendlyOnly,
                onClick = onToggleKidFriendly,
                label = { Text("Kid-friendly") },
            )
            FilterChip(
                selected = uiState.filters.highProteinOnly,
                onClick = onToggleHighProtein,
                label = { Text("High protein") },
            )
            FilterChip(
                selected = uiState.filters.lowCalorieOnly,
                onClick = onToggleLowCalorie,
                label = { Text("Lower calorie") },
            )
            FilterChip(
                selected = uiState.filters.fewIngredientsOnly,
                onClick = onToggleFewIngredients,
                label = { Text("≤6 ingredients") },
            )
            FilterChip(
                selected = uiState.filters.budgetOnly,
                onClick = onToggleBudget,
                label = { Text("Budget pick") },
            )
        }

        Spacer(Modifier.size(4.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SortOption.entries.forEach { option ->
                FilterChip(
                    selected = uiState.filters.sort == option,
                    onClick = { onSortChange(option) },
                    label = { Text(option.label) },
                )
            }
        }

        if (uiState.sections.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No recipes match those filters yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
            ) {
                uiState.sections.forEach { section ->
                    stickyHeader {
                        CuisineHeader(title = "${section.cuisine.emoji}  ${section.cuisine.displayName}", count = section.recipes.size)
                    }
                    items(section.recipes, key = { it.recipe.id }) { card ->
                        RecipeRow(
                            recipe = card.recipe,
                            inPlan = card.inPlan,
                            onTogglePlanned = { onTogglePlanned(card.recipe.id, card.inPlan) },
                            onClick = { onOpenRecipe(card.recipe.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CuisineHeader(title: String, count: Int) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("$count recipe${if (count == 1) "" else "s"}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun RecipeRow(recipe: Recipe, inPlan: Boolean, onTogglePlanned: () -> Unit, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(recipe.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.size(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = Color(0xFFF5A623), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("${recipe.rating}  (${recipe.ratingCountLabel})", style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.size(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Badge("${recipe.caloriesPerServing} cal")
                    Badge("${recipe.proteinGramsPerServing}g protein")
                    Badge("$%.2f".format(recipe.costPerServingUsd) + "/serving")
                }
                Spacer(Modifier.size(4.dp))
                Text(
                    "${recipe.ingredientCount} ingredients · Low ${formatHours(recipe.lowHours)} / High ${formatHours(recipe.highHours)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onTogglePlanned) {
                Icon(
                    imageVector = if (inPlan) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                    contentDescription = if (inPlan) "Remove from meal plan" else "Add to meal plan",
                    tint = if (inPlan) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun Badge(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
}

private fun formatHours(hours: Double): String =
    if (hours == hours.toInt().toDouble()) "${hours.toInt()}h" else "${hours}h"
