package com.bradguard.parent.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.bradguard.parent.BradGuardParentApp
import com.bradguard.parent.client.ApiResult
import kotlinx.coroutines.launch

private enum class PendingAction { NONE, KILL, RESTORE }

@Composable
fun DashboardScreen(
    onOpenTextSummary: () -> Unit,
    onOpenFullTexts: () -> Unit,
    onOpenAlertLog: () -> Unit,
    onOpenSetup: () -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as BradGuardParentApp
    val scope = rememberCoroutineScope()

    var pendingAction by remember { mutableStateOf(PendingAction.NONE) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("BradGuard", style = MaterialTheme.typography.headlineMedium)

        Button(onClick = onOpenTextSummary, modifier = Modifier.fillMaxWidth()) { Text("Text Summary") }
        Button(onClick = onOpenFullTexts, modifier = Modifier.fillMaxWidth()) { Text("Full Texts") }
        Button(
            onClick = { pendingAction = PendingAction.KILL },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) { Text("Kill Internet") }
        Button(onClick = onOpenAlertLog, modifier = Modifier.fillMaxWidth()) { Text("Alert Log") }
        Button(
            onClick = { pendingAction = PendingAction.RESTORE },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Re-enable Internet") }

        OutlinedButton(onClick = onOpenSetup, modifier = Modifier.fillMaxWidth()) { Text("Device settings") }

        statusMessage?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
    }

    if (pendingAction != PendingAction.NONE) {
        val killing = pendingAction == PendingAction.KILL
        AlertDialog(
            onDismissRequest = { pendingAction = PendingAction.NONE },
            title = { Text(if (killing) "Kill internet on Caleb's phone?" else "Re-enable internet?") },
            text = {
                Text(
                    if (killing) "This immediately cuts all internet access on the child device until you re-enable it."
                    else "This restores internet access on the child device.",
                )
            },
            confirmButton = {
                Button(onClick = {
                    val action = pendingAction
                    pendingAction = PendingAction.NONE
                    scope.launch {
                        val result = if (action == PendingAction.KILL) {
                            app.graph.childApiClient.killInternet()
                        } else {
                            app.graph.childApiClient.restoreInternet()
                        }
                        statusMessage = when (result) {
                            is ApiResult.Success -> if (action == PendingAction.KILL) "Internet killed." else "Internet restored."
                            is ApiResult.Failure -> "Failed: ${result.message}"
                        }
                    }
                }) { Text("Confirm") }
            },
            dismissButton = {
                OutlinedButton(onClick = { pendingAction = PendingAction.NONE }) { Text("Cancel") }
            },
        )
    }
}
