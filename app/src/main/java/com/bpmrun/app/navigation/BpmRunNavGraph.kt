package com.bpmrun.app.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.NavType
import com.bpmrun.feature.running.presentation.RunningScreen
import com.bpmrun.feature.music.presentation.MusicSelectionScreen
import com.bpmrun.feature.history.presentation.HistoryScreen

@Composable
fun BpmRunNavGraph(
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Running.route
    ) {
        composable(Screen.Home.route) {
            RunningScreen(
                onNavigateToSummary = { sessionId -> 
                    navController.navigate(Screen.Summary.createRoute(sessionId)) 
                }
            )
        }
        
        composable(Screen.Music.route) {
            MusicSelectionScreen()
        }
        
        composable(Screen.Running.route) {
            RunningScreen(
                onNavigateToSummary = { sessionId -> 
                    navController.navigate(Screen.Summary.createRoute(sessionId)) 
                }
            )
        }
        
        composable(
            route = Screen.Summary.route,
            arguments = listOf(navArgument("sessionId") { type = NavType.StringType })
        ) { backStackEntry ->
            // TODO: SummaryScreen(sessionId = backStackEntry.arguments?.getString("sessionId"))
        }
        
        composable(Screen.History.route) {
            HistoryScreen()
        }
    }
}

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object Music : Screen("music")
    object Running : Screen("running")
    object Summary : Screen("summary/{sessionId}") {
        fun createRoute(sessionId: String) = "summary/$sessionId"
    }
    object History : Screen("history")
}
