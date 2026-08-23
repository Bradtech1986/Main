package com.bradguard.parent.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.bradguard.parent.BradGuardParentApp
import com.bradguard.parent.data.db.AlertEntity
import java.text.DateFormat
import java.util.Date

@Composable
fun AlertLogScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as BradGuardParentApp
    val alerts by app.graph.database.alertDao().observeAll().collectAsState(initial = emptyList())

    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Text("Alert Log", style = MaterialTheme.typography.headlineSmall)
        Text("${alerts.size} keyword hits total", style = MaterialTheme.typography.bodySmall)

        LazyColumn(modifier = Modifier.padding(top = 8.dp)) {
            items(alerts, key = { it.id }) { alert ->
                AlertRow(alert)
                Divider()
            }
        }
    }
}

@Composable
private fun AlertRow(alert: AlertEntity) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text("${alert.contact} — ${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(alert.timestampMillis))}")
        Text("Keyword: \"${alert.keyword}\" (${alert.category.name.lowercase()})", style = MaterialTheme.typography.bodyMedium)
        Text(alert.excerpt, style = MaterialTheme.typography.bodySmall)
        Text(alert.source.name.lowercase(), style = MaterialTheme.typography.labelSmall)
    }
}
