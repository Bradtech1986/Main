package com.bradguard.parent.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.bradguard.common.Protocol
import com.bradguard.parent.BradGuardParentApp
import com.bradguard.parent.service.ParentForegroundService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun SetupScreen(onDone: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as BradGuardParentApp
    val scope = rememberCoroutineScope()

    var label by remember { mutableStateOf("") }
    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf(Protocol.CHILD_DEFAULT_PORT.toString()) }
    var token by remember { mutableStateOf("") }
    var notificationsGranted by remember { mutableStateOf(hasNotificationPermission(context)) }
    var batteryExempted by remember { mutableStateOf(isIgnoringBatteryOptimizations(context)) }

    LaunchedEffect(Unit) {
        label = app.graph.settingsStore.childLabelFlow.first()
        host = app.graph.settingsStore.childHostFlow.first()
        port = app.graph.settingsStore.childPortFlow.first().toString()
        token = app.graph.settingsStore.tokenFlow.first()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { notificationsGranted = hasNotificationPermission(context) }

    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("BradGuard setup", style = MaterialTheme.typography.headlineSmall)
        Text("Pair with Caleb's phone over Tailscale. Enter the exact pairing token shown in BradGuard Child's setup screen.")

        OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Child device label") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = host, onValueChange = { host = it }, label = { Text("Child's Tailscale IP or hostname") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = port, onValueChange = { port = it }, label = { Text("Child port") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = token, onValueChange = { token = it }, label = { Text("Pairing token") }, modifier = Modifier.fillMaxWidth())

        Divider()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsGranted) {
            Button(onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                Text("Allow alert notifications")
            }
        }

        if (!batteryExempted) {
            Button(onClick = {
                context.startActivity(
                    Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}")),
                )
            }) {
                Text("Ignore battery optimizations")
            }
        }

        Button(
            onClick = {
                val parsedPort = port.toIntOrNull() ?: Protocol.CHILD_DEFAULT_PORT
                scope.launch {
                    app.graph.settingsStore.setChildDevice(label.trim(), host.trim(), parsedPort)
                    app.graph.settingsStore.setToken(token.trim())
                    app.graph.settingsStore.setOnboarded(true)
                    ContextCompat.startForegroundService(context, Intent(context, ParentForegroundService::class.java))
                    onDone()
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Save & start listening") }
    }

    LaunchedEffect(Unit) {
        notificationsGranted = hasNotificationPermission(context)
        batteryExempted = isIgnoringBatteryOptimizations(context)
    }
}

private fun hasNotificationPermission(context: android.content.Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
    return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
}

private fun isIgnoringBatteryOptimizations(context: android.content.Context): Boolean {
    val pm = context.getSystemService(android.content.Context.POWER_SERVICE) as PowerManager
    return pm.isIgnoringBatteryOptimizations(context.packageName)
}
