package com.bpmrun.feature.music.presentation

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bpmrun.feature.music.domain.model.MusicTrack
import com.bpmrun.core.ui.util.LocalWindowSize
import com.bpmrun.core.ui.util.WindowWidthSizeClass

/**
 * Music selection screen for browsing and selecting tracks.
 *
 * Displays the device's music library with search functionality.
 * When a track is selected, it triggers the callback to load it
 * in the audio engine.
 *
 * @param viewModel ViewModel providing state and event handlers.
 * @param onTrackSelected Callback invoked with the selected track's URI.
 */
@Composable
fun MusicSelectionScreen(
    viewModel: MusicSelectionViewModel = hiltViewModel(),
    onTrackSelected: (Uri) -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    
    MusicSelectionContent(
        state = state,
        onSearchQueryChange = viewModel::searchTracks,
        onTrackClick = { track ->
            viewModel.selectTrack(track)
            onTrackSelected(track.uri)
        },
        onRetry = viewModel::loadTracks
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicSelectionContent(
    state: MusicSelectionState,
    onSearchQueryChange: (String) -> Unit,
    onTrackClick: (MusicTrack) -> Unit,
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
        topBar = {
            TopAppBar(
                title = { Text("Select Music") }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Search bar
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = if (windowSize.shouldUseCompactVerticalLayout) 8.dp else 16.dp),
                placeholder = { Text("Search music...") },
                leadingIcon = { Icon(Icons.Default.Search, "Search") },
                singleLine = true
            )
            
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
                                compact = windowSize.shouldUseCompactVerticalLayout
                            )
                        }
                    }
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

