package com.bpmrun.feature.music.presentation

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bpmrun.core.ui.components.EmptyPlaylistState
import com.bpmrun.core.ui.components.PlaylistCard
import com.bpmrun.core.ui.util.LocalWindowSize
import com.bpmrun.core.ui.util.WindowWidthSizeClass
import com.bpmrun.feature.music.domain.model.MusicTrack
import com.bpmrun.feature.music.domain.model.Playlist

/**
 * Music selection screen for browsing playlists and tracks.
 *
 * Displays playlists and the device's music library with search functionality.
 * Supports tabbed navigation between playlists and individual tracks.
 *
 * @param viewModel ViewModel providing state and event handlers.
 * @param onTrackSelected Callback invoked with the selected track's URI.
 * @param onPlaylistSelected Callback invoked when a playlist starts playing.
 * @param onNavigateToCreatePlaylist Callback to navigate to playlist creation.
 * @param onNavigateToPlaylistDetail Callback to navigate to playlist detail screen.
 */
@Composable
fun MusicSelectionScreen(
    viewModel: MusicSelectionViewModel = hiltViewModel(),
    onTrackSelected: (Uri) -> Unit = {},
    onPlaylistSelected: () -> Unit = {},
    onNavigateToCreatePlaylist: () -> Unit = {},
    onNavigateToPlaylistDetail: (Long) -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    MusicSelectionContent(
        state = state,
        onSearchQueryChange = viewModel::searchTracks,
        onTrackClick = { track ->
            viewModel.selectTrack(track)
            onTrackSelected(track.uri)
        },
        onPlaylistClick = { playlist ->
            viewModel.selectPlaylist(playlist)
            onNavigateToPlaylistDetail(playlist.id)
        },
        onPlayPlaylist = { playlist ->
            viewModel.playPlaylist(playlist) {
                onPlaylistSelected()
            }
        },
        onDeletePlaylist = viewModel::deletePlaylist,
        onTabChange = viewModel::setActiveTab,
        onCreatePlaylist = onNavigateToCreatePlaylist,
        onRetry = viewModel::loadTracks
    )
}

/**
 * Content composable for the music selection screen.
 *
 * @param state Current UI state.
 * @param onSearchQueryChange Callback when search query changes.
 * @param onTrackClick Callback when a track is clicked.
 * @param onPlaylistClick Callback when a playlist is clicked.
 * @param onPlayPlaylist Callback to play a playlist.
 * @param onDeletePlaylist Callback to delete a playlist.
 * @param onTabChange Callback when tab changes.
 * @param onCreatePlaylist Callback to create a new playlist.
 * @param onRetry Callback to retry loading.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicSelectionContent(
    state: MusicSelectionState,
    onSearchQueryChange: (String) -> Unit,
    onTrackClick: (MusicTrack) -> Unit,
    onPlaylistClick: (Playlist) -> Unit,
    onPlayPlaylist: (Playlist) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onTabChange: (MusicTab) -> Unit,
    onCreatePlaylist: () -> Unit,
    onRetry: () -> Unit
) {
    val windowSize = LocalWindowSize.current

    // Determine grid columns based on window width
    val columns = when (windowSize.widthSizeClass) {
        WindowWidthSizeClass.Compact -> 1
        WindowWidthSizeClass.Medium -> 2
        WindowWidthSizeClass.Expanded -> 3
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Music") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        },
        floatingActionButton = {
            // Show FAB only on playlists tab
            if (state.activeTab == MusicTab.PLAYLISTS) {
                FloatingActionButton(
                    onClick = onCreatePlaylist,
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Create playlist"
                    )
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Tab row
            MusicTabRow(
                activeTab = state.activeTab,
                onTabChange = onTabChange
            )

            // Search bar (only for tracks tab)
            if (state.activeTab == MusicTab.TRACKS) {
                val isCompact = windowSize.shouldUseCompactVerticalLayout || windowSize.isSmallScreen
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (isCompact) 12.dp else 16.dp,
                            vertical = if (isCompact) 8.dp else 16.dp
                        ),
                    placeholder = { Text("Search music...") },
                    leadingIcon = { Icon(Icons.Default.Search, "Search") },
                    singleLine = true
                )
            }

            // Content based on active tab
            when (state.activeTab) {
                MusicTab.PLAYLISTS -> {
                    PlaylistsContent(
                        playlists = state.playlists,
                        selectedPlaylist = state.selectedPlaylist,
                        onPlaylistClick = onPlaylistClick,
                        onPlayPlaylist = onPlayPlaylist,
                        onDeletePlaylist = onDeletePlaylist
                    )
                }

                MusicTab.TRACKS -> {
                    TracksContent(
                        state = state,
                        columns = columns,
                        compact = windowSize.shouldUseCompactVerticalLayout || windowSize.isSmallScreen,
                        onTrackClick = onTrackClick,
                        onRetry = onRetry
                    )
                }
            }
        }
    }
}

/**
 * Tab row for switching between Playlists and Tracks.
 *
 * @param activeTab Currently active tab.
 * @param onTabChange Callback when tab is changed.
 */
@Composable
private fun MusicTabRow(
    activeTab: MusicTab,
    onTabChange: (MusicTab) -> Unit
) {
    TabRow(
        selectedTabIndex = activeTab.ordinal
    ) {
        Tab(
            selected = activeTab == MusicTab.PLAYLISTS,
            onClick = { onTabChange(MusicTab.PLAYLISTS) },
            text = { Text("Playlists") }
        )
        Tab(
            selected = activeTab == MusicTab.TRACKS,
            onClick = { onTabChange(MusicTab.TRACKS) },
            text = { Text("Tracks") }
        )
    }
}

/**
 * Content for the playlists tab.
 *
 * @param playlists List of playlists to display.
 * @param selectedPlaylist Currently selected playlist.
 * @param onPlaylistClick Callback when a playlist is clicked.
 * @param onPlayPlaylist Callback to play a playlist.
 * @param onDeletePlaylist Callback to delete a playlist.
 */
@Composable
private fun PlaylistsContent(
    playlists: List<Playlist>,
    selectedPlaylist: Playlist?,
    onPlaylistClick: (Playlist) -> Unit,
    onPlayPlaylist: (Playlist) -> Unit,
    onDeletePlaylist: (Long) -> Unit
) {
    if (playlists.isEmpty()) {
        EmptyPlaylistState(
            message = "No playlists yet\nTap + to create one",
            modifier = Modifier.fillMaxSize()
        )
    } else {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(playlists, key = { it.id }) { playlist ->
                PlaylistCard(
                    name = playlist.name,
                    trackCount = playlist.trackCount,
                    duration = playlist.formattedDuration.takeIf { playlist.totalDurationMs > 0 },
                    onClick = { onPlaylistClick(playlist) },
                    onPlayClick = { onPlayPlaylist(playlist) },
                    onDeleteClick = { onDeletePlaylist(playlist.id) },
                    selected = playlist.id == selectedPlaylist?.id
                )
            }
        }
    }
}

/**
 * Content for the tracks tab.
 *
 * @param state Current UI state.
 * @param columns Number of grid columns.
 * @param compact Whether to use compact styling.
 * @param onTrackClick Callback when a track is clicked.
 * @param onRetry Callback to retry loading.
 */
@Composable
private fun TracksContent(
    state: MusicSelectionState,
    columns: Int,
    compact: Boolean,
    onTrackClick: (MusicTrack) -> Unit,
    onRetry: () -> Unit
) {
    when {
        state.isLoading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }

        state.errorMessage != null -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = state.errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onRetry) {
                    Text("Retry")
                }
            }
        }

        state.filteredTracks.isEmpty() -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (state.searchQuery.isNotEmpty())
                        "No tracks found"
                    else
                        "No music available",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        else -> {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.filteredTracks, key = { it.id }) { track ->
                    MusicTrackItem(
                        track = track,
                        isSelected = track == state.selectedTrack,
                        onClick = { onTrackClick(track) },
                        compact = compact
                    )
                }
            }
        }
    }
}

/**
 * Individual track item in the music list.
 *
 * Displays track title, artist, duration, and BPM if available.
 * Shows selection state through container color.
 * Adapts to compact mode when vertical space is limited.
 *
 * @param track The track data to display.
 * @param isSelected Whether this track is currently selected.
 * @param onClick Callback when the item is clicked.
 * @param compact Whether to use compact styling.
 */
@Composable
fun MusicTrackItem(
    track: MusicTrack,
    isSelected: Boolean,
    onClick: () -> Unit,
    compact: Boolean = false
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) 
                MaterialTheme.colorScheme.primaryContainer 
            else 
                MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 12.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Album art placeholder
            Surface(
                modifier = Modifier.size(if (compact) 40.dp else 48.dp),
                shape = androidx.compose.foundation.shape.CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                // Placeholder for album art
            }
            
            Spacer(modifier = Modifier.width(if (compact) 12.dp else 16.dp))
            
            // Track info
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = track.title,
                    style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                if (track.bpm != null) {
                    Text(
                        text = "${track.bpm} BPM",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            
            // Duration
            Text(
                text = formatDuration(track.duration),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
    }
}

/**
 * Formats a duration in milliseconds to a human-readable string.
 *
 * @param durationMs Duration in milliseconds.
 * @return Formatted string in "m:ss" format (e.g., "3:45").
 */
private fun formatDuration(durationMs: Long): String {
    val totalSeconds = durationMs / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format("%d:%02d", minutes, seconds)
}

