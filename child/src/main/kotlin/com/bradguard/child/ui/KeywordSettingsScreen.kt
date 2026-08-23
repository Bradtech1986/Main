package com.bradguard.child.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.bradguard.child.BradGuardChildApp
import com.bradguard.child.data.db.KeywordEntity
import com.bradguard.common.KeywordCategory
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeywordSettingsScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as BradGuardChildApp
    val dao = app.graph.database.keywordDao()
    val scope = rememberCoroutineScope()

    val keywords by dao.observeAll().collectAsState(initial = emptyList())

    var newTerm by remember { mutableStateOf("") }
    var newCategory by remember { mutableStateOf(KeywordCategory.CUSTOM) }
    var categoryMenuExpanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Text("Keyword watch-list", style = androidx.compose.material3.MaterialTheme.typography.headlineSmall)
        Text("Messages and notifications are checked against these terms.")

        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = newTerm,
                onValueChange = { newTerm = it },
                label = { Text("New term or phrase") },
                modifier = Modifier.weight(1f),
            )
        }

        ExposedDropdownMenuBox(
            expanded = categoryMenuExpanded,
            onExpandedChange = { categoryMenuExpanded = it },
        ) {
            OutlinedTextField(
                value = newCategory.name,
                onValueChange = {},
                readOnly = true,
                label = { Text("Category") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryMenuExpanded) },
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            )
            DropdownMenu(expanded = categoryMenuExpanded, onDismissRequest = { categoryMenuExpanded = false }) {
                KeywordCategory.values().forEach { category ->
                    DropdownMenuItem(
                        text = { Text(category.name) },
                        onClick = { newCategory = category; categoryMenuExpanded = false },
                    )
                }
            }
        }

        Button(
            onClick = {
                val term = newTerm.trim()
                if (term.isNotEmpty()) {
                    scope.launch {
                        dao.insert(KeywordEntity(term = term, category = newCategory, enabled = true))
                        newTerm = ""
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Add keyword") }

        LazyColumn(modifier = Modifier.padding(top = 12.dp)) {
            items(keywords, key = { it.id }) { keyword ->
                KeywordRow(
                    keyword = keyword,
                    onToggle = { enabled -> scope.launch { dao.update(keyword.copy(enabled = enabled)) } },
                    onDelete = { scope.launch { dao.delete(keyword) } },
                )
            }
        }
    }
}

@Composable
private fun KeywordRow(keyword: KeywordEntity, onToggle: (Boolean) -> Unit, onDelete: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(keyword.term)
            Text(keyword.category.name, style = androidx.compose.material3.MaterialTheme.typography.labelSmall)
        }
        Switch(checked = keyword.enabled, onCheckedChange = onToggle)
        IconButton(onClick = onDelete) { Text("✕") }
    }
}
