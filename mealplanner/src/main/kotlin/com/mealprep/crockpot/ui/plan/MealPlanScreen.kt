package com.mealprep.crockpot.ui.plan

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mealprep.crockpot.data.grocery.PlannedRecipe

@Composable
fun MealPlanScreen(
    uiState: MealPlanUiState,
    onRemove: (String) -> Unit,
    onServingsChange: (String, Int) -> Unit,
    onClearPlan: () -> Unit,
    onOpenRecipe: (String) -> Unit,
    onBuildGroceryList: () -> Unit,
) {
    if (uiState.planned.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Your meal plan is empty.", style = MaterialTheme.typography.titleMedium)
                Text("Browse recipes and tap the circle icon to add them here.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(uiState.planned, key = { it.recipe.id }) { planned ->
                PlannedRow(
                    planned = planned,
                    onRemove = { onRemove(planned.recipe.id) },
                    onServingsChange = { servings -> onServingsChange(planned.recipe.id, servings) },
                    onClick = { onOpenRecipe(planned.recipe.id) },
                )
            }
        }

        Surface(shadowElevation = 8.dp) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Estimated total", fontWeight = FontWeight.Bold)
                    Text("$%.2f".format(uiState.totalCostUsd), fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.size(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = onClearPlan) { Text("Clear plan") }
                    Button(onClick = onBuildGroceryList, modifier = Modifier.weight(1f)) { Text("Build grocery list") }
                }
            }
        }
    }
}

@Composable
private fun PlannedRow(planned: PlannedRecipe, onRemove: () -> Unit, onServingsChange: (Int) -> Unit, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(planned.recipe.name, fontWeight = FontWeight.SemiBold)
                Text(
                    "$%.2f/serving · %s".format(planned.recipe.costPerServingUsd, planned.recipe.cuisine.displayName),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.size(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onServingsChange((planned.servings - 1).coerceAtLeast(1)) }) {
                        Icon(Icons.Filled.Remove, contentDescription = "Fewer servings")
                    }
                    Text("${planned.servings} servings", style = MaterialTheme.typography.bodyMedium)
                    IconButton(onClick = { onServingsChange((planned.servings + 1).coerceAtMost(24)) }) {
                        Icon(Icons.Filled.Add, contentDescription = "More servings")
                    }
                }
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Filled.Delete, contentDescription = "Remove from plan")
            }
        }
    }
}
