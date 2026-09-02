package com.mealprep.crockpot.ui.grocery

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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.mealprep.crockpot.data.grocery.GroceryLine
import com.mealprep.crockpot.data.model.GroceryCategory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroceryListScreen(
    uiState: GroceryListUiState,
    onSetChecked: (String, Boolean) -> Unit,
    onAddCustomItem: (String, GroceryCategory) -> Unit,
    onClearChecked: () -> Unit,
    onClearAll: () -> Unit,
) {
    var newItemText by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        if (uiState.totalCount > 0) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${uiState.checkedCount} of ${uiState.totalCount} checked", style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = onClearChecked) { Text("Clear checked") }
                }
                LinearProgressIndicator(
                    progress = uiState.checkedCount.toFloat() / uiState.totalCount,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newItemText,
                onValueChange = { newItemText = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Add an item, e.g. paper towels") },
                singleLine = true,
            )
            Spacer(Modifier.size(8.dp))
            TextButton(onClick = {
                onAddCustomItem(newItemText, GroceryCategory.OTHER)
                newItemText = ""
            }) { Text("Add") }
        }

        if (uiState.sections.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Your grocery list is empty.", style = MaterialTheme.typography.titleMedium)
                    Text("Add recipes to your meal plan first.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                uiState.sections.forEach { section ->
                    item {
                        Text(
                            section.category.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                    items(section.lines, key = { it.key }) { line ->
                        GroceryRow(line = line, onCheckedChange = { checked -> onSetChecked(line.key, checked) })
                    }
                }
            }

            Surface(shadowElevation = 8.dp) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(onClick = onClearAll) { Text("Clear entire list") }
                }
            }
        }
    }
}

@Composable
private fun GroceryRow(line: GroceryLine, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = line.checked, onCheckedChange = onCheckedChange)
        Column(modifier = Modifier.weight(1f).padding(vertical = 6.dp)) {
            val label = if (line.quantityLabel != null) "${line.quantityLabel} ${line.displayName}" else line.displayName
            Text(
                text = label,
                textDecoration = if (line.checked) TextDecoration.LineThrough else TextDecoration.None,
                color = if (line.checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
            if (line.fromRecipes.isNotEmpty()) {
                Text(
                    line.fromRecipes.joinToString(", "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
