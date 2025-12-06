package com.bpmrun.feature.music.presentation.playlist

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bpmrun.core.ui.components.TrackListItem
import com.bpmrun.feature.music.domain.model.MusicTrack

/**
 * Screen for creating a new playlist.
 *
 * Allows the user to enter a name, optional description, and select
 * tracks to include in the playlist.
 *
 * @param viewModel ViewModel providing state and event handlers.
 * @param onNavigateBack Callback to navigate back.
 * @param onPlaylistCreated Callback with playlist ID when created successfully.
 */
@Composable
fun CreatePlaylistScreen(
    viewModel: CreatePlaylistViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit = {},
    onPlaylistCreated: (Long) -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Show error messages
    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    CreatePlaylistContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onNameChange = viewModel::setPlaylistName,
        onDescriptionChange = viewModel::setDescription,
        onToggleTrack = viewModel::toggleTrackSelection,
        onSelectAll = viewModel::selectAllTracks,
        onDeselectAll = viewModel::deselectAllTracks,
        onCreatePlaylist = { viewModel.createPlaylist(onPlaylistCreated) }
    )
}

/**
 * Content composable for the create playlist screen.
 *
 * @param state Current UI state.
 * @param snackbarHostState State for snackbar display.
 * @param onNavigateBack Callback to navigate back.
 * @param onNameChange Callback when name changes.
 * @param onDescriptionChange Callback when description changes.
 * @param onToggleTrack Callback to toggle track selection.
 * @param onSelectAll Callback to select all tracks.
 * @param onDeselectAll Callback to deselect all tracks.
 * @param onCreatePlaylist Callback to create the playlist.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePlaylistContent(
    state: CreatePlaylistState,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onNameChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onToggleTrack: (Long) -> Unit,
    onSelectAll: () -> Unit,
    onDeselectAll: () -> Unit,
    onCreatePlaylist: () -> Unit
) {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                ),
                title = { Text("Create Playlist") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    // Select all / deselect all toggle
                    if (state.availableTracks.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                if (state.selectedTrackIds.size == state.availableTracks.size) {
                                    onDeselectAll()
                                } else {
                                    onSelectAll()
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (state.selectedTrackIds.size == state.availableTracks.size) {
                                    Icons.Default.CheckBox
                                } else {
                                    Icons.Default.CheckBoxOutlineBlank
                                },
                                contentDescription = "Toggle select all"
                            )
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            // Create button
            Button(
                onClick = onCreatePlaylist,
                enabled = state.canSubmit,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                if (state.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.height(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.padding(4.dp))
                    Text("Create Playlist (${state.selectedCount} tracks)")
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Playlist details input
            PlaylistDetailsForm(
                name = state.playlistName,
                nameError = state.nameError,
                description = state.description,
                onNameChange = onNameChange,
                onDescriptionChange = onDescriptionChange,
                modifier = Modifier.padding(16.dp)
            )

            // Divider with track selection header
            TrackSelectionHeader(
                selectedCount = state.selectedCount,
                totalCount = state.availableTracks.size,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            // Track list
            when {
                state.isLoadingTracks -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                state.availableTracks.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No tracks available",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                else -> {
                    TrackSelectionList(
                        tracks = state.availableTracks,
                        selectedTrackIds = state.selectedTrackIds,
                        onToggleTrack = onToggleTrack,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/**
 * Form for entering playlist name and description.
 *
 * @param name Current name value.
 * @param nameError Error message for name field.
 * @param description Current description value.
 * @param onNameChange Callback when name changes.
 * @param onDescriptionChange Callback when description changes.
 * @param modifier Modifier for the container.
 */
@Composable
private fun PlaylistDetailsForm(
    name: String,
    nameError: String?,
    description: String,
    onNameChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text("Playlist Name") },
            placeholder = { 
                Text(
                    text = "My Running Playlist",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                ) 
            },
            isError = nameError != null,
            supportingText = nameError?.let { { Text(it) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = description,
            onValueChange = onDescriptionChange,
            label = { Text("Description (optional)") },
            placeholder = { 
                Text(
                    text = "High energy tracks for fast runs",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                ) 
            },
            singleLine = false,
            maxLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Header showing track selection count.
 *
 * @param selectedCount Number of selected tracks.
 * @param totalCount Total number of available tracks.
 * @param modifier Modifier for the container.
 */
@Composable
private fun TrackSelectionHeader(
    selectedCount: Int,
    totalCount: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Select Tracks",
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = "$selectedCount of $totalCount selected",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * List of tracks with selection checkboxes.
 *
 * @param tracks Available tracks to display.
 * @param selectedTrackIds Set of selected track IDs.
 * @param onToggleTrack Callback to toggle track selection.
 * @param modifier Modifier for the list.
 */
@Composable
private fun TrackSelectionList(
    tracks: List<MusicTrack>,
    selectedTrackIds: Set<Long>,
    onToggleTrack: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        items(tracks, key = { it.id }) { track ->
            SelectableTrackItem(
                track = track,
                isSelected = track.id in selectedTrackIds,
                onToggle = { onToggleTrack(track.id) }
            )
        }
    }
}

/**
 * Track item with checkbox for selection.
 *
 * @param track Track to display.
 * @param isSelected Whether the track is selected.
 * @param onToggle Callback to toggle selection.
 */
@Composable
private fun SelectableTrackItem(
    track: MusicTrack,
    isSelected: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = isSelected,
            onCheckedChange = { onToggle() },
            modifier = Modifier.padding(start = 8.dp)
        )
        TrackListItem(
            title = track.title,
            artist = track.artist,
            duration = formatDuration(track.duration),
            bpm = track.bpm,
            onClick = onToggle,
            showPlayButton = false,
            selected = isSelected,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * Formats duration in milliseconds to a human-readable string.
 *
 * @param durationMs Duration in milliseconds.
 * @return Formatted string in "m:ss" format.
 */
private fun formatDuration(durationMs: Long): String {
    val totalSeconds = durationMs / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format("%d:%02d", minutes, seconds)
}
