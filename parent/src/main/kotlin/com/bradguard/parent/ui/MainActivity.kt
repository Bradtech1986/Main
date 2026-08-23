package com.bradguard.parent.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.bradguard.parent.BradGuardParentApp
import com.bradguard.parent.ui.theme.BradGuardParentTheme
import kotlinx.coroutines.flow.first

private object Routes {
    const val SETUP = "setup"
    const val DASHBOARD = "dashboard"
    const val TEXT_SUMMARY = "text_summary"
    const val FULL_TEXTS = "full_texts"
    const val ALERT_LOG = "alert_log"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BradGuardParentTheme {
                Surface(modifier = Modifier) {
                    ParentApp()
                }
            }
        }
    }
}

@Composable
private fun ParentApp() {
    val context = LocalContext.current
    val app = context.applicationContext as BradGuardParentApp
    val navController = rememberNavController()

    var onboardingChecked by remember { mutableStateOf(false) }
    var startDestination by remember { mutableStateOf(Routes.SETUP) }

    LaunchedEffect(Unit) {
        startDestination = if (app.graph.settingsStore.onboardedFlow.first()) Routes.DASHBOARD else Routes.SETUP
        onboardingChecked = true
    }

    if (!onboardingChecked) {
        CircularProgressIndicator()
        return
    }

    NavHost(navController = navController, startDestination = startDestination) {
        composable(Routes.SETUP) {
            SetupScreen(onDone = {
                navController.navigate(Routes.DASHBOARD) { popUpTo(Routes.SETUP) { inclusive = true } }
            })
        }
        composable(Routes.DASHBOARD) {
            DashboardScreen(
                onOpenTextSummary = { navController.navigate(Routes.TEXT_SUMMARY) },
                onOpenFullTexts = { navController.navigate(Routes.FULL_TEXTS) },
                onOpenAlertLog = { navController.navigate(Routes.ALERT_LOG) },
                onOpenSetup = { navController.navigate(Routes.SETUP) },
            )
        }
        composable(Routes.TEXT_SUMMARY) { TextSummaryScreen() }
        composable(Routes.FULL_TEXTS) { FullTextsScreen() }
        composable(Routes.ALERT_LOG) { AlertLogScreen() }
    }
}
