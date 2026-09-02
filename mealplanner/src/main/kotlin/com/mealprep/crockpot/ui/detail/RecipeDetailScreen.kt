package com.mealprep.crockpot.ui.detail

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mealprep.crockpot.data.model.Recipe

@Composable
fun RecipeDetailScreen(uiState: RecipeDetailUiState, onTogglePlanned: () -> Unit) {
    val recipe = uiState.recipe
    if (recipe == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Recipe not found.")
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 96.dp),
        ) {
            item { Header(recipe) }
            item { NutritionRow(recipe) }
            item { IngredientsCard(recipe) }
            item { InstructionsCard(recipe) }
            recipe.tip?.let { tip -> item { TipCard(tip) } }
            item { SourceNote(recipe) }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
            shadowElevation = 8.dp,
        ) {
            Box(modifier = Modifier.padding(16.dp)) {
                if (uiState.inPlan) {
                    OutlinedButton(onClick = onTogglePlanned, modifier = Modifier.fillMaxWidth()) {
                        Text("Remove from meal plan")
                    }
                } else {
                    Button(onClick = onTogglePlanned, modifier = Modifier.fillMaxWidth()) {
                        Text("Add to meal plan")
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(recipe: Recipe) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text("${recipe.cuisine.emoji} ${recipe.cuisine.displayName}", color = MaterialTheme.colorScheme.secondary)
        Text(recipe.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.size(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Star, contentDescription = null, tint = Color(0xFFF5A623))
            Spacer(Modifier.size(4.dp))
            Text("${recipe.rating}  ·  ${recipe.ratingCountLabel}")
        }
        Spacer(Modifier.size(4.dp))
        Text(
            "Serves ${recipe.servings} · Prep ${recipe.prepMinutes} min · Low ${recipe.lowHours}h / High ${recipe.highHours}h",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun NutritionRow(recipe: Recipe) {
    Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Stat("${recipe.caloriesPerServing}", "calories")
            Stat("${recipe.proteinGramsPerServing}g", "protein")
            Stat("${recipe.ingredientCount}", "ingredients")
            Stat("$%.2f".format(recipe.costPerServingUsd), "per serving")
        }
    }
}

@Composable
private fun Stat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun IngredientsCard(recipe: Recipe) {
    Card(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Ingredients", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.size(8.dp))
            recipe.ingredients.forEach { ingredient ->
                val amount = listOfNotNull(ingredient.quantity?.let { formatAmount(it) }, ingredient.unit).joinToString(" ")
                Text(
                    text = if (amount.isBlank()) "•  ${ingredient.name}" else "•  $amount ${ingredient.name}",
                    modifier = Modifier.padding(vertical = 3.dp),
                )
            }
        }
    }
}

@Composable
private fun InstructionsCard(recipe: Recipe) {
    Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Instructions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.size(8.dp))
            recipe.instructions.forEachIndexed { index, step ->
                Row(modifier = Modifier.padding(vertical = 6.dp)) {
                    Text("${index + 1}.", fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 8.dp))
                    Text(step)
                }
            }
        }
    }
}

@Composable
private fun TipCard(tip: String) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("Kitchen tip", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
            Text(tip)
        }
    }
}

@Composable
private fun SourceNote(recipe: Recipe) {
    Text(
        text = "Ratings and nutrition are rounded estimates for this style of recipe. ${recipe.sourceNote}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    )
}

private fun formatAmount(value: Double): String {
    val rounded = Math.round(value * 100) / 100.0
    return if (rounded == rounded.toLong().toDouble()) rounded.toLong().toString() else rounded.toString()
}
