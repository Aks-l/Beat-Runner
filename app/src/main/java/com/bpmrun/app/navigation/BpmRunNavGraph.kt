package com.bpmrun.app.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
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
import com.bpmrun.feature.running.presentation.RunningScreen
import com.bpmrun.feature.running.presentation.RunningViewModel
import com.bpmrun.feature.music.presentation.MusicSelectionScreen
import com.bpmrun.feature.music.presentation.playlist.CreatePlaylistScreen
import com.bpmrun.feature.music.presentation.playlist.PlaylistDetailScreen
import com.bpmrun.feature.history.presentation.HistoryScreen

/**
 * Main navigation graph for the BPM Run app.
 *
 * Sets up bottom navigation with three tabs (Run, Music, History)
 * and handles navigation between screens. Shares the [RunningViewModel]
 * across destinations so music selection can update the running session.
 *
 * @param navController The navigation controller to use. Defaults to new instance.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BpmRunNavGraph(
    navController: NavHostController = rememberNavController()
) {
    // Shareing RunningViewModel across destinations, ensuring music selection can update it 
    val runningViewModel: RunningViewModel = hiltViewModel()
    
    Scaffold(
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination
                
                bottomNavItems.forEach { screen ->
                    NavigationBarItem(
                        icon = { Icon(screen.icon, contentDescription = screen.label) },
                        label = { Text(screen.label) },
                        selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                        onClick = {
                            navController.navigate(screen.route) {
                                // Pop up to the start destination of the graph to
                                // avoid building up a large stack of destinations
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                // Avoid multiple copies of the same destination
                                launchSingleTop = true
                                // Restore state when reselecting a previously selected item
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
            modifier = Modifier.padding(innerPadding)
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

    /** Main running session screen. */
    object Running : Screen("running", "Run", Icons.Default.PlayArrow)

    /** Music library and selection screen. */
    object Music : Screen("music", "Music", Icons.Default.Search)

    /** Run history and statistics screen. */
    object History : Screen("history", "History", Icons.Default.List)

    /** Post-run summary screen (with session ID argument). */
    object Summary : Screen("summary/{sessionId}", "Summary", Icons.Default.List) {
        /** Creates a route to the summary screen for a specific session. */
        fun createRoute(sessionId: String) = "summary/$sessionId"
    }

    /** Create new playlist screen. */
    object CreatePlaylist : Screen("playlist/create", "Create Playlist", Icons.Default.List)

    /** Playlist detail/playback screen. */
    object PlaylistDetail : Screen("playlist/{playlistId}", "Playlist", Icons.Default.List) {
        /** Creates a route to the playlist detail screen for a specific playlist. */
        fun createRoute(playlistId: Long) = "playlist/$playlistId"
    }
}

/** List of screens to show in the bottom navigation bar. */
private val bottomNavItems = listOf(
    Screen.Running,
    Screen.Music,
    Screen.History
)
