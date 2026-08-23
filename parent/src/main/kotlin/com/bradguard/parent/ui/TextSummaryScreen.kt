package com.bradguard.parent.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.bradguard.common.SummaryDto
import com.bradguard.parent.BradGuardParentApp
import com.bradguard.parent.client.ApiResult
import com.bradguard.parent.data.db.toEntity

@Composable
fun TextSummaryScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as BradGuardParentApp

    var loading by remember { mutableStateOf(true) }
    var summary by remember { mutableStateOf<SummaryDto?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var refreshTrigger by remember { mutableStateOf(0) }

    LaunchedEffect(refreshTrigger) {
        loading = true
        error = null
        when (val result = app.graph.childApiClient.getSummaryToday()) {
            is ApiResult.Success -> {
                summary = result.value
                app.graph.database.summaryDao().insert(result.value.toEntity(System.currentTimeMillis()))
            }
            is ApiResult.Failure -> error = result.message
        }
        loading = false
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Text Summary", style = MaterialTheme.typography.headlineSmall)

        if (loading) CircularProgressIndicator()
        error?.let { Text("Couldn't reach the child device: $it", color = MaterialTheme.colorScheme.error) }

        summary?.let { s ->
            Text("${s.messageCount} messages today (${s.incomingCount} in / ${s.outgoingCount} out)")
            if (s.flaggedCount > 0) {
                Text("${s.flaggedCount} flagged", color = MaterialTheme.colorScheme.error)
            }
            Text("Contacts:", style = MaterialTheme.typography.titleSmall)
            s.contacts.forEach { Text("- $it") }
        }

        Button(onClick = { refreshTrigger++ }) { Text("Refresh") }
    }
}
