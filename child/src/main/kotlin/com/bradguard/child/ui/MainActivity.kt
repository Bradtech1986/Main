package com.bradguard.child.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.bradguard.child.ui.theme.BradGuardChildTheme

private object Routes {
    const val SETUP = "setup"
    const val KEYWORDS = "keywords"
    const val PARENTS = "parents"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BradGuardChildTheme {
                Surface(modifier = Modifier) {
                    ChildApp()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChildApp() {
    val navController = rememberNavController()
    Scaffold(topBar = { TopBar(navController) }) { padding ->
        Surface(modifier = Modifier.padding(padding)) {
            NavHost(navController = navController, startDestination = Routes.SETUP) {
                composable(Routes.SETUP) {
                    SetupScreen(
                        onOpenKeywords = { navController.navigate(Routes.KEYWORDS) },
                        onOpenParents = { navController.navigate(Routes.PARENTS) },
                    )
                }
                composable(Routes.KEYWORDS) { KeywordSettingsScreen() }
                composable(Routes.PARENTS) { ParentDevicesScreen() }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopBar(navController: NavHostController) {
    val entry = navController.currentBackStackEntryAsStateSafe()
    val title = when (entry) {
        Routes.KEYWORDS -> "Keyword watch-list"
        Routes.PARENTS -> "Parent devices"
        else -> "BradGuard Child"
    }
    TopAppBar(title = { Text(title) })
}

@Composable
private fun NavHostController.currentBackStackEntryAsStateSafe(): String? {
    val entry = this.currentBackStackEntryAsState().value
    return entry?.destination?.route
}
