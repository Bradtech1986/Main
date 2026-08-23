package com.bradguard.parent.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.bradguard.common.MessageDirection
import com.bradguard.parent.BradGuardParentApp
import com.bradguard.parent.client.ApiResult
import com.bradguard.parent.data.db.CachedMessageEntity
import com.bradguard.parent.data.db.toCachedEntity
import java.text.DateFormat
import java.util.Date

private val FlaggedRow = Color(0xFFFFCDD2)

@Composable
fun FullTextsScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as BradGuardParentApp

    var error by remember { mutableStateOf<String?>(null) }
    var refreshTrigger by remember { mutableStateOf(0) }
    val messages by app.graph.database.cachedMessageDao().observeAll().collectAsState(initial = emptyList())

    LaunchedEffect(refreshTrigger) {
        error = null
        when (val result = app.graph.childApiClient.getMessagesToday()) {
            is ApiResult.Success -> app.graph.database.cachedMessageDao().replaceAll(result.value.map { it.toCachedEntity() })
            is ApiResult.Failure -> error = result.message
        }
    }

    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Text("Full Texts (today)", style = MaterialTheme.typography.headlineSmall)
        error?.let { Text("Couldn't reach the child device: $it (showing last fetched)", color = MaterialTheme.colorScheme.error) }
        Button(onClick = { refreshTrigger++ }, modifier = Modifier.padding(vertical = 8.dp)) { Text("Refresh") }

        LazyColumn {
            items(messages, key = { it.id }) { message -> MessageRow(message) }
        }
    }
}

@Composable
private fun MessageRow(message: CachedMessageEntity) {
    val background = if (message.flagged) FlaggedRow else MaterialTheme.colorScheme.surface
    Column(
        modifier = Modifier.fillMaxWidth().background(background).padding(vertical = 6.dp, horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        val arrow = if (message.direction == MessageDirection.INCOMING) "←" else "→"
        Text("$arrow ${message.contact}  ${DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(message.timestampMillis))}")
        Text(message.body)
        if (message.flagged && message.matchedKeywords.isNotBlank()) {
            Text("Flagged: ${message.matchedKeywords}", style = MaterialTheme.typography.labelSmall)
        }
    }
}
