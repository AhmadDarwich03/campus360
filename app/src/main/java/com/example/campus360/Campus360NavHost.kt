package com.example.campus360.util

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
import com.example.campus360.ui.home.LocationDetailScreen
import com.example.campus360.ui.search.SearchScreen

// Define your screens here (or import them if defined elsewhere)
sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object Search : Screen("search")
    data object Detail : Screen("detail/{locationId}") {
        fun createRoute(locationId: Int) = "detail/$locationId"
    }
    data object Map : Screen("map/{targetName}") {
        fun createRoute(targetName: String) = "map/$targetName"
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
                onLocationClick = { locationId ->
                    navController.navigate(Screen.Detail.createRoute(locationId))
                }
            )
        }

        // 2. SEARCH SCREEN (FIXED)
        composable(Screen.Search.route) {
            SearchScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                // --- ADDED THIS PARAMETER ---
                onLocationClick = { locationId ->
                    navController.navigate(Screen.Detail.createRoute(locationId))
                }
            )
        }

        // 3. DETAIL SCREEN
        composable(
            route = Screen.Detail.route,
            arguments = listOf(navArgument("locationId") { type = NavType.IntType })
        ) { backStackEntry ->
            val locationId = backStackEntry.arguments?.getInt("locationId") ?: 0

            LocationDetailScreen(
                locationId = locationId,
                onNavigateBack = { navController.popBackStack() },
                onStartNavigation = { targetName ->
                    navController.navigate(Screen.Map.createRoute(targetName)) {
                        popUpTo(Screen.Home.route)
                    }
                }
            )
        }

        // 4. MAP SCREEN (Placeholder)
        // Note: In Hybrid mode, the Map is usually handled by the Activity/Fragment,
        // but this route keeps the Compose navigation valid.
        composable(
            route = Screen.Map.route,
            arguments = listOf(navArgument("targetName") { type = NavType.StringType })
        ) {
            // Map logic handled externally or via ViewModel
        }
    }
}