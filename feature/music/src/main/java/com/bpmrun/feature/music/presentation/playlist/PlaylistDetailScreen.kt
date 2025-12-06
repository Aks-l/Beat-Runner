package com.bpmrun.feature.music.presentation.playlist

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bpmrun.core.audio.RepeatMode
import com.bpmrun.feature.music.domain.model.MusicTrack

/**
 * Screen for viewing and playing a playlist.
 *
 * Displays playlist information, track list, and playback controls.
 * Supports playing individual tracks, shuffle, and repeat modes.
 *
 * @param onNavigateBack Callback when back navigation is requested.
 * @param viewModel ViewModel managing the screen state.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(
    onNavigateBack: () -> Unit,
    viewModel: PlaylistDetailViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Show error messages
    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearError()
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                ),
                title = {
                    Text(
                        text = state.playlist?.name ?: "Playlist",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (state.playlist == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Playlist not found",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error
                )
            }
        } else {
            PlaylistDetailContent(
                state = state,
                onPlayPlaylist = { viewModel.playPlaylist() },
                onPlayTrack = viewModel::playTrack,
                onRemoveTrack = viewModel::removeTrack,
                onToggleShuffle = viewModel::toggleShuffle,
                onCycleRepeat = viewModel::cycleRepeatMode,
                onSkipPrevious = viewModel::skipToPrevious,
                onSkipNext = viewModel::skipToNext,
                modifier = Modifier.padding(paddingValues)
            )
        }
    }
}

/**
 * Content for the playlist detail screen.
 * 
 * @param state Current UI state.
 * @param onPlayPlaylist Callback to play the entire playlist.
 * @param onPlayTrack Callback to play a specific track.
 * @param onRemoveTrack Callback to remove a track from the playlist.
 * @param onToggleShuffle Callback to toggle shuffle mode.
 * @param onCycleRepeat Callback to cycle repeat modes.
 * @param onSkipPrevious Callback to skip to the previous track.
 * @param onSkipNext Callback to skip to the next track.
 * @param modifier Modifier for styling.
 */
@Composable
private fun PlaylistDetailContent(
    state: PlaylistDetailState,
    onPlayPlaylist: () -> Unit,
    onPlayTrack: (Int) -> Unit,
    onRemoveTrack: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        // Playlist header
        PlaylistHeader(
            playlist = state.playlist!!,
            trackCount = state.tracks.size,
            isPlaying = state.isPlaying,
            isLoading = state.isPlaybackLoading,
            onPlay = onPlayPlaylist,
            modifier = Modifier.padding(16.dp)
        )

        // Playback controls
        PlaybackControls(
            queueState = state.queueState,
            onToggleShuffle = onToggleShuffle,
            onCycleRepeat = onCycleRepeat,
            onSkipPrevious = onSkipPrevious,
            onSkipNext = onSkipNext,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Track list
        if (state.tracks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No tracks in this playlist",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(
                    items = state.tracks,
                    key = { index, track -> "${track.id}_$index" }
                ) { index, track ->
                    val isCurrentTrack = state.queueState.currentIndex == index &&
                            state.queueState.tracks.isNotEmpty()

                    PlaylistTrackItem(
                        track = track,
                        trackNumber = index + 1,
                        isCurrentTrack = isCurrentTrack,
                        onClick = { onPlayTrack(index) },
                        onRemove = { onRemoveTrack(track.id) }
                    )
                }
            }
        }
    }
}

/**
 * Header section showing playlist info and play button.
 * 
 * @param playlist The playlist being displayed.
 * @param trackCount Number of tracks in the playlist.
 * @param isPlaying Whether playback is currently active.
 * @param isLoading Whether playback is being initialized.
 * @param onPlay Callback when play button is clicked.
 * @param modifier Modifier for styling.
 */
@Composable
private fun PlaylistHeader(
    playlist: com.bpmrun.feature.music.domain.model.Playlist,
    trackCount: Int,
    isPlaying: Boolean,
    isLoading: Boolean,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )

                if (!playlist.description.isNullOrEmpty()) {
                    Text(
                        text = playlist.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "$trackCount tracks",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            FilledIconButton(
                onClick = onPlay,
                enabled = trackCount > 0 && !isLoading,
                modifier = Modifier.size(56.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }
    }
}

/**
 * Playback control bar with shuffle, skip, and repeat buttons.
 * 
 * @param queueState Current state of the playback queue.
 * @param onToggleShuffle Callback to toggle shuffle mode.
 * @param onCycleRepeat Callback to cycle repeat modes.
 * @param onSkipPrevious Callback to skip to the previous track.
 * @param onSkipNext Callback to skip to the next track.
 * @param modifier Modifier for styling.
 */
@Composable
private fun PlaybackControls(
    queueState: com.bpmrun.core.audio.QueueState,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Shuffle button
        IconButton(
            onClick = onToggleShuffle,
            colors = IconButtonDefaults.iconButtonColors(
                contentColor = if (queueState.shuffleEnabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                }
            )
        ) {
            Icon(
                imageVector = Icons.Default.Shuffle,
                contentDescription = if (queueState.shuffleEnabled) "Shuffle on" else "Shuffle off"
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Previous button
        IconButton(onClick = onSkipPrevious) {
            Icon(
                imageVector = Icons.Default.SkipPrevious,
                contentDescription = "Previous track"
            )
        }

        // Next button
        IconButton(onClick = onSkipNext) {
            Icon(
                imageVector = Icons.Default.SkipNext,
                contentDescription = "Next track"
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Repeat button
        IconButton(
            onClick = onCycleRepeat,
            colors = IconButtonDefaults.iconButtonColors(
                contentColor = when (queueState.repeatMode) {
                    RepeatMode.NONE -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    else -> MaterialTheme.colorScheme.primary
                }
            )
        ) {
            Icon(
                imageVector = when (queueState.repeatMode) {
                    RepeatMode.ONE -> Icons.Default.RepeatOne
                    else -> Icons.Default.Repeat
                },
                contentDescription = when (queueState.repeatMode) {
                    RepeatMode.NONE -> "Repeat off"
                    RepeatMode.ALL -> "Repeat all"
                    RepeatMode.ONE -> "Repeat one"
                }
            )
        }
    }
}

/**
 * Individual track item in the playlist.
 * 
 * @param track The music track to display.
 * @param trackNumber The track's number in the playlist.
 * @param isCurrentTrack Whether this track is currently playing.
 * @param onClick Callback when the track is clicked.
 * @param onRemove Callback when the remove button is clicked.
 * @param modifier Modifier for styling.
 */
@Composable
private fun PlaylistTrackItem(
    track: MusicTrack,
    trackNumber: Int,
    isCurrentTrack: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = if (isCurrentTrack) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        shape = MaterialTheme.shapes.small
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Track number
            Text(
                text = trackNumber.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = if (isCurrentTrack) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                },
                modifier = Modifier.width(32.dp)
            )

            // Music icon
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = null,
                tint = if (isCurrentTrack) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(24.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Track info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (isCurrentTrack) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // BPM if available
            if (track.bpm != null) {
                Text(
                    text = "${track.bpm?.toInt()} BPM",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.width(8.dp))
            }

            // Duration
            Text(
                text = formatDuration(track.duration),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.width(8.dp))

            // Remove button
            IconButton(
                onClick = onRemove,
                modifier = Modifier
                    .size(32.dp)
                    .alpha(0.6f)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Remove from playlist",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Formats duration in milliseconds to MM:SS format.
 * 
 * @param durationMs Duration in milliseconds.
 * @return Formatted duration string.
 */
private fun formatDuration(durationMs: Long): String {
    val totalSeconds = durationMs / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}
