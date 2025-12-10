package com.example.campus360

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.campus360.ui.home.HomeScreen
import com.example.campus360.ui.search.SearchScreen

// Define your screens/routes here
sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object Search : Screen("search")
    data object Map : Screen("map/{floorId}") { // Dynamic route for passing floor IDs
        fun createRoute(floorId: String) = "map/$floorId"
    }
}

@Composable
fun Campus360NavHost(
    navController: NavHostController,
    innerPadding: PaddingValues
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Home.route,
        modifier = Modifier.padding(innerPadding)
    ) {
        // 1. HOME SCREEN
        composable(Screen.Home.route) {
            HomeScreen(
                onNavigateToSearch = {
                    navController.navigate(Screen.Search.route)
                },
                // THIS WAS MISSING: Pass the logic to open the map
                onNavigateToMap = { floorId ->
                    navController.navigate(Screen.Map.createRoute(floorId))
                }
            )
        }

        // 2. SEARCH SCREEN
        composable(Screen.Search.route) {
            SearchScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // 3. MAP SCREEN
        composable(
            route = Screen.Map.route,
            arguments = listOf(navArgument("floorId") { type = NavType.StringType })
        ) { backStackEntry ->
            val floorId = backStackEntry.arguments?.getString("floorId") ?: "Unknown"
        }
    }
}