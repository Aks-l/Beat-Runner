package com.bpmrun.app.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.NavType
import com.bpmrun.core.ui.components.AnimatedBackground
import com.bpmrun.core.ui.theme.LocalAppColors
import com.bpmrun.feature.running.presentation.RunningScreen
import com.bpmrun.feature.running.presentation.RunningViewModel
import com.bpmrun.feature.music.presentation.MusicSelectionScreen
import com.bpmrun.feature.music.presentation.playlist.CreatePlaylistScreen
import com.bpmrun.feature.music.presentation.playlist.PlaylistDetailScreen
import com.bpmrun.feature.history.presentation.HistoryScreen
import com.bpmrun.feature.settings.presentation.SettingsScreen

private const val TRANSITION_DURATION = 300

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BpmRunNavGraph(
    navController: NavHostController = rememberNavController()
) {
    val runningViewModel: RunningViewModel = hiltViewModel()
    val appColors = LocalAppColors.current
    
    AnimatedBackground {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                NavigationBar(
                    containerColor = if (appColors.isDark) {
                        Color.Black.copy(alpha = 0.3f)
                    } else {
                        Color.White.copy(alpha = 0.7f)
                    }
                ) {
                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val currentDestination = navBackStackEntry?.destination
                    
                    bottomNavItems.forEach { screen ->
                        NavigationBarItem(
                            icon = { Icon(screen.icon, contentDescription = screen.label) },
                            label = { Text(screen.label) },
                            selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Screen.Running.route,
                modifier = Modifier.padding(innerPadding),
                enterTransition = {
                    fadeIn(tween(TRANSITION_DURATION)) + scaleIn(
                        initialScale = 0.95f,
                        animationSpec = tween(TRANSITION_DURATION)
                    )
                },
                exitTransition = {
                    fadeOut(tween(TRANSITION_DURATION)) + scaleOut(
                        targetScale = 1.05f,
                        animationSpec = tween(TRANSITION_DURATION)
                    )
                },
                popEnterTransition = {
                    fadeIn(tween(TRANSITION_DURATION)) + scaleIn(
                        initialScale = 1.05f,
                        animationSpec = tween(TRANSITION_DURATION)
                    )
                },
                popExitTransition = {
                    fadeOut(tween(TRANSITION_DURATION)) + scaleOut(
                        targetScale = 0.95f,
                        animationSpec = tween(TRANSITION_DURATION)
                    )
                }
            ) {
                composable(Screen.Running.route) {
                    RunningScreen(
                    viewModel = runningViewModel,
                    onNavigateToSummary = { sessionId -> 
                        navController.navigate(Screen.Summary.createRoute(sessionId)) 
                    }
                )
            }
            
            composable(Screen.Music.route) {
                MusicSelectionScreen(
                    onTrackSelected = { uri ->
                        // Load the track into the running session
                        runningViewModel.loadMusic(uri)
                        // Navigate back to running screen
                        navController.popBackStack()
                    },
                    onPlaylistSelected = {
                        // Navigate back to running
                        navController.popBackStack()
                    },
                    onNavigateToCreatePlaylist = {
                        navController.navigate(Screen.CreatePlaylist.route)
                    },
                    onNavigateToPlaylistDetail = { playlistId ->
                        navController.navigate(Screen.PlaylistDetail.createRoute(playlistId))
                    }
                )
            }

            composable(Screen.CreatePlaylist.route) {
                CreatePlaylistScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onPlaylistCreated = { navController.popBackStack() }
                )
            }

            composable(
                route = Screen.PlaylistDetail.route,
                arguments = listOf(navArgument("playlistId") { type = NavType.LongType })
            ) {
                PlaylistDetailScreen(
                    onNavigateBack = { navController.popBackStack() }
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
            
            composable(Screen.Settings.route) {
                SettingsScreen()
            }
        }
    }
    }
}

/**
 * Sealed class defining navigation destinations in the app.
 *
 * Each screen has a route pattern, display label, and icon for the bottom nav.
 *
 * @property route Navigation route pattern.
 * @property label Display label for bottom navigation.
 * @property icon Icon to display in bottom navigation.
 */
sealed class Screen(val route: String, val label: String, val icon: ImageVector) {
    object Running : Screen("running", "Run", Icons.Default.PlayArrow)
    object Music : Screen("music", "Music", Icons.Default.Search)
    object History : Screen("history", "History", Icons.AutoMirrored.Filled.List)
    object Settings : Screen("settings", "Settings", Icons.Default.Settings)
    object Summary : Screen("summary/{sessionId}", "Summary", Icons.AutoMirrored.Filled.List) {
        fun createRoute(sessionId: String) = "summary/$sessionId"
    }
    object CreatePlaylist : Screen("playlist/create", "Create Playlist", Icons.AutoMirrored.Filled.List)
    object PlaylistDetail : Screen("playlist/{playlistId}", "Playlist", Icons.AutoMirrored.Filled.List) {
        fun createRoute(playlistId: Long) = "playlist/$playlistId"
    }
}

/** List of screens to show in the bottom navigation bar. */
private val bottomNavItems = listOf(
    Screen.Running,
    Screen.Music,
    Screen.History,
    Screen.Settings
)
