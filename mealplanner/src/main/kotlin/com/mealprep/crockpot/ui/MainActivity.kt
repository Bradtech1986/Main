package com.mealprep.crockpot.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Badge
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mealprep.crockpot.MealPlannerApp
import com.mealprep.crockpot.data.repo.MealPlanRepository
import com.mealprep.crockpot.ui.browse.RecipeBrowseScreen
import com.mealprep.crockpot.ui.browse.RecipeBrowseViewModel
import com.mealprep.crockpot.ui.detail.RecipeDetailScreen
import com.mealprep.crockpot.ui.detail.RecipeDetailViewModel
import com.mealprep.crockpot.ui.grocery.GroceryListScreen
import com.mealprep.crockpot.ui.grocery.GroceryListViewModel
import com.mealprep.crockpot.ui.plan.MealPlanScreen
import com.mealprep.crockpot.ui.plan.MealPlanViewModel
import com.mealprep.crockpot.ui.theme.CrockpotPlannerTheme

private object Routes {
    const val BROWSE = "browse"
    const val PLAN = "plan"
    const val GROCERY = "grocery"
    const val DETAIL = "detail/{recipeId}"
    fun detail(recipeId: String) = "detail/$recipeId"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = (application as MealPlannerApp).graph.mealPlanRepository
        setContent {
            CrockpotPlannerTheme {
                Surface(modifier = Modifier) {
                    CrockpotPlannerApp(repository)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CrockpotPlannerApp(repository: MealPlanRepository) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val browseViewModel: RecipeBrowseViewModel = viewModel(factory = ViewModelFactory { RecipeBrowseViewModel(repository) })
    val planViewModel: MealPlanViewModel = viewModel(factory = ViewModelFactory { MealPlanViewModel(repository) })
    val planUiState by planViewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(titleFor(currentRoute)) },
                navigationIcon = {
                    if (currentRoute != null && currentRoute != Routes.BROWSE && currentRoute != Routes.PLAN) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (currentRoute == Routes.BROWSE || currentRoute == Routes.PLAN) {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentRoute == Routes.BROWSE,
                        onClick = { navController.navigateSingleTop(Routes.BROWSE) },
                        icon = { Icon(Icons.Filled.RestaurantMenu, contentDescription = null) },
                        label = { Text("Recipes") },
                    )
                    NavigationBarItem(
                        selected = currentRoute == Routes.PLAN,
                        onClick = { navController.navigateSingleTop(Routes.PLAN) },
                        icon = {
                            BadgedBox(badge = { if (planUiState.planned.isNotEmpty()) Badge { Text("${planUiState.planned.size}") } }) {
                                Icon(Icons.Filled.ListAlt, contentDescription = null)
                            }
                        },
                        label = { Text("Meal Plan") },
                    )
                }
            }
        },
    ) { padding ->
        Surface(modifier = Modifier.padding(padding)) {
            NavHost(navController = navController, startDestination = Routes.BROWSE) {
                composable(Routes.BROWSE) {
                    val uiState by browseViewModel.uiState.collectAsState()
                    RecipeBrowseScreen(
                        uiState = uiState,
                        onQueryChange = browseViewModel::setQuery,
                        onToggleKidFriendly = browseViewModel::toggleKidFriendly,
                        onToggleHighProtein = browseViewModel::toggleHighProtein,
                        onToggleLowCalorie = browseViewModel::toggleLowCalorie,
                        onToggleFewIngredients = browseViewModel::toggleFewIngredients,
                        onToggleBudget = browseViewModel::toggleBudget,
                        onSortChange = browseViewModel::setSort,
                        onTogglePlanned = browseViewModel::togglePlanned,
                        onOpenRecipe = { id -> navController.navigate(Routes.detail(id)) },
                    )
                }
                composable(
                    Routes.DETAIL,
                    arguments = listOf(navArgument("recipeId") { type = NavType.StringType }),
                ) { entry ->
                    val recipeId = entry.arguments?.getString("recipeId").orEmpty()
                    val detailViewModel: RecipeDetailViewModel = viewModel(
                        key = recipeId,
                        factory = ViewModelFactory { RecipeDetailViewModel(repository, recipeId) },
                    )
                    val uiState by detailViewModel.uiState.collectAsState()
                    RecipeDetailScreen(uiState = uiState, onTogglePlanned = detailViewModel::toggle)
                }
                composable(Routes.PLAN) {
                    MealPlanScreen(
                        uiState = planUiState,
                        onRemove = planViewModel::remove,
                        onServingsChange = planViewModel::setServings,
                        onClearPlan = planViewModel::clearPlan,
                        onOpenRecipe = { id -> navController.navigate(Routes.detail(id)) },
                        onBuildGroceryList = { navController.navigate(Routes.GROCERY) },
                    )
                }
                composable(Routes.GROCERY) {
                    val groceryViewModel: GroceryListViewModel = viewModel(factory = ViewModelFactory { GroceryListViewModel(repository) })
                    val uiState by groceryViewModel.uiState.collectAsState()
                    GroceryListScreen(
                        uiState = uiState,
                        onSetChecked = groceryViewModel::setChecked,
                        onAddCustomItem = groceryViewModel::addCustomItem,
                        onClearChecked = groceryViewModel::clearChecked,
                        onClearAll = groceryViewModel::clearAll,
                    )
                }
            }
        }
    }
}

private fun titleFor(route: String?): String = when {
    route == Routes.BROWSE -> "Crockpot Planner"
    route == Routes.PLAN -> "Meal Plan"
    route == Routes.GROCERY -> "Grocery List"
    route?.startsWith("detail/") == true -> "Recipe"
    else -> "Crockpot Planner"
}

private fun NavHostController.navigateSingleTop(route: String) {
    navigate(route) {
        popUpTo(graph.startDestinationId) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
