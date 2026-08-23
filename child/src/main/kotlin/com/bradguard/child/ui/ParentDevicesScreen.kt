package com.bradguard.child.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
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
import com.bradguard.child.data.db.ParentEndpointEntity
import com.bradguard.common.Protocol
import kotlinx.coroutines.launch

@Composable
fun ParentDevicesScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as BradGuardChildApp
    val dao = app.graph.database.parentEndpointDao()
    val scope = rememberCoroutineScope()

    val endpoints by dao.observeAll().collectAsState(initial = emptyList())

    var label by remember { mutableStateOf("") }
    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf(Protocol.PARENT_DEFAULT_PORT.toString()) }

    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Text("Parent devices", style = androidx.compose.material3.MaterialTheme.typography.headlineSmall)
        Text("Add each parent phone's Tailscale IP or MagicDNS hostname (e.g. dads-pixel).")

        OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label (e.g. Dad)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = host, onValueChange = { host = it }, label = { Text("Tailscale IP or hostname") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = port, onValueChange = { port = it }, label = { Text("Port") }, modifier = Modifier.fillMaxWidth())

        Button(
            onClick = {
                val parsedPort = port.toIntOrNull() ?: Protocol.PARENT_DEFAULT_PORT
                if (label.isNotBlank() && host.isNotBlank()) {
                    scope.launch {
                        dao.insert(ParentEndpointEntity(label = label.trim(), host = host.trim(), port = parsedPort))
                        label = ""
                        host = ""
                        port = Protocol.PARENT_DEFAULT_PORT.toString()
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        ) { Text("Add parent device") }

        LazyColumn(modifier = Modifier.padding(top = 12.dp)) {
            items(endpoints, key = { it.id }) { endpoint ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(endpoint.label)
                        Text("${endpoint.host}:${endpoint.port}", style = androidx.compose.material3.MaterialTheme.typography.labelSmall)
                    }
                    IconButton(onClick = { scope.launch { dao.delete(endpoint) } }) { Text("✕") }
                }
            }
        }
    }
}
