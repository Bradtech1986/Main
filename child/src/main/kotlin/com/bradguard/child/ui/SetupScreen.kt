package com.bradguard.child.ui

import android.Manifest
import android.app.Activity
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
import androidx.compose.material3.OutlinedButton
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
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.bradguard.child.BradGuardChildApp
import com.bradguard.child.service.MonitorForegroundService
import com.bradguard.child.vpn.VpnController
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private val runtimePermissions = buildList {
    add(Manifest.permission.READ_SMS)
    add(Manifest.permission.RECEIVE_SMS)
    add(Manifest.permission.READ_CONTACTS)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
}

@Composable
fun SetupScreen(onOpenKeywords: () -> Unit, onOpenParents: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as BradGuardChildApp
    val scope = rememberCoroutineScope()

    var smsGranted by remember { mutableStateOf(hasAllPermissions(context)) }
    var notificationAccessGranted by remember { mutableStateOf(hasNotificationAccess(context)) }
    var batteryExempted by remember { mutableStateOf(isIgnoringBatteryOptimizations(context)) }
    var vpnConsented by remember { mutableStateOf(false) }
    var onboarded by remember { mutableStateOf(false) }
    var token by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        onboarded = app.graph.settingsStore.onboardedFlow.first()
        token = app.graph.settingsStore.ensureToken()
        vpnConsented = VpnController.prepareIntent(context) == null
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { smsGranted = hasAllPermissions(context) }

    val vpnConsentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result -> vpnConsented = result.resultCode == Activity.RESULT_OK }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("BradGuard Child setup", style = androidx.compose.material3.MaterialTheme.typography.headlineSmall)
        Text("Complete each step below, then start monitoring.")

        SetupStep(
            title = "SMS & contacts access",
            done = smsGranted,
            actionLabel = "Grant",
        ) { permissionLauncher.launch(runtimePermissions.toTypedArray()) }

        SetupStep(
            title = "Notification access (for other apps)",
            done = notificationAccessGranted,
            actionLabel = "Open settings",
        ) {
            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }

        SetupStep(
            title = "Ignore battery optimizations",
            done = batteryExempted,
            actionLabel = "Open settings",
        ) {
            val intent = Intent(
                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:${context.packageName}"),
            )
            context.startActivity(intent)
        }

        SetupStep(
            title = "Allow the kill-switch VPN",
            done = vpnConsented,
            actionLabel = "Allow",
        ) {
            val intent = VpnController.prepareIntent(context)
            if (intent != null) vpnConsentLauncher.launch(intent) else vpnConsented = true
        }

        Divider()

        Text("Pairing token (enter this in BradGuard on each parent phone):")
        Text(token, style = androidx.compose.material3.MaterialTheme.typography.titleMedium)

        OutlinedButton(onClick = onOpenKeywords, modifier = Modifier.fillMaxWidth()) {
            Text("Keyword watch-list")
        }
        OutlinedButton(onClick = onOpenParents, modifier = Modifier.fillMaxWidth()) {
            Text("Parent devices")
        }

        Button(
            onClick = {
                scope.launch {
                    app.graph.settingsStore.setOnboarded(true)
                    onboarded = true
                }
                ContextCompat.startForegroundService(
                    context,
                    Intent(context, MonitorForegroundService::class.java),
                )
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (onboarded) "Monitoring active" else "Start monitoring")
        }
    }

    // Re-check permission-derived state whenever the screen recomposes after returning from Settings.
    LaunchedEffect(Unit) {
        notificationAccessGranted = hasNotificationAccess(context)
        batteryExempted = isIgnoringBatteryOptimizations(context)
    }
}

@Composable
private fun SetupStep(title: String, done: Boolean, actionLabel: String, onClick: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text((if (done) "✓ " else "○ ") + title)
        if (!done) {
            Button(onClick = onClick) { Text(actionLabel) }
        }
    }
}

private fun hasAllPermissions(context: android.content.Context): Boolean =
    runtimePermissions.all {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

private fun hasNotificationAccess(context: android.content.Context): Boolean =
    NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

private fun isIgnoringBatteryOptimizations(context: android.content.Context): Boolean {
    val pm = context.getSystemService(android.content.Context.POWER_SERVICE) as PowerManager
    return pm.isIgnoringBatteryOptimizations(context.packageName)
}
