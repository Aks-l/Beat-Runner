package com.bpmrun.feature.music.presentation.playlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bpmrun.feature.music.domain.model.MusicTrack
import com.bpmrun.feature.music.domain.repository.MusicRepository
import com.bpmrun.feature.music.domain.repository.PlaylistRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for the playlist creation screen.
 *
 * Manages state for creating new playlists including name input,
 * track selection, and submission.
 *
 * @property playlistRepository Repository for playlist operations.
 * @property musicRepository Repository for loading available tracks.
 *
 * @see CreatePlaylistState
 */
@HiltViewModel
class CreatePlaylistViewModel @Inject constructor(
    private val playlistRepository: PlaylistRepository,
    private val musicRepository: MusicRepository
) : ViewModel() {

    private val _state = MutableStateFlow(CreatePlaylistState())
    val state: StateFlow<CreatePlaylistState> = _state.asStateFlow()

    init {
        loadAvailableTracks()
    }

    /**
     * Loads all available tracks for selection.
     */
    private fun loadAvailableTracks() {
        viewModelScope.launch {
            _state.update { it.copy(isLoadingTracks = true) }

            when (val result = musicRepository.getAllTracks()) {
                is com.bpmrun.core.common.result.Result.Success -> {
                    _state.update { it.copy(
                        isLoadingTracks = false,
                        availableTracks = result.data
                    )}
                }
                is com.bpmrun.core.common.result.Result.Error -> {
                    _state.update { it.copy(
                        isLoadingTracks = false,
                        errorMessage = "Failed to load tracks: ${result.exception.message}"
                    )}
                }
                else -> {}
            }
        }
    }

    /**
     * Updates the playlist name.
     *
     * @param name New playlist name.
     */
    fun setPlaylistName(name: String) {
        _state.update { it.copy(
            playlistName = name,
            nameError = null
        )}
    }

    /**
     * Updates the playlist description.
     *
     * @param description New playlist description.
     */
    fun setDescription(description: String) {
        _state.update { it.copy(description = description) }
    }

    /**
     * Toggles selection state of a track.
     *
     * @param trackId ID of the track to toggle.
     */
    fun toggleTrackSelection(trackId: Long) {
        _state.update { currentState ->
            val newSelection = currentState.selectedTrackIds.toMutableSet()
            if (trackId in newSelection) {
                newSelection.remove(trackId)
            } else {
                newSelection.add(trackId)
            }
            currentState.copy(selectedTrackIds = newSelection)
        }
    }

    /**
     * Selects all available tracks.
     */
    fun selectAllTracks() {
        _state.update { it.copy(
            selectedTrackIds = it.availableTracks.map { track -> track.id }.toSet()
        )}
    }

    /**
     * Deselects all tracks.
     */
    fun deselectAllTracks() {
        _state.update { it.copy(selectedTrackIds = emptySet()) }
    }

    /**
     * Creates the playlist with current state.
     *
     * @param onSuccess Callback invoked with the new playlist ID on success.
     */
    fun createPlaylist(onSuccess: (Long) -> Unit) {
        val currentState = _state.value

        // Validate name
        if (currentState.playlistName.isBlank()) {
            _state.update { it.copy(nameError = "Playlist name is required") }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true) }

            try {
                // Create playlist
                val playlistId = playlistRepository.createPlaylist(
                    name = currentState.playlistName.trim(),
                    description = currentState.description.takeIf { it.isNotBlank() }
                )

                // Add selected tracks
                if (currentState.selectedTrackIds.isNotEmpty()) {
                    playlistRepository.addTracksToPlaylist(
                        playlistId = playlistId,
                        trackIds = currentState.selectedTrackIds.toList()
                    )
                }

                _state.update { it.copy(
                    isSaving = false,
                    isSuccess = true
                )}

                onSuccess(playlistId)
            } catch (e: Exception) {
                _state.update { it.copy(
                    isSaving = false,
                    errorMessage = "Failed to create playlist: ${e.message}"
                )}
            }
        }
    }

    /**
     * Clears any error message.
     */
    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }
}

/**
 * UI state for playlist creation screen.
 *
 * @property playlistName Current playlist name input.
 * @property description Current description input.
 * @property nameError Error message for name validation.
 * @property availableTracks All tracks available for selection.
 * @property selectedTrackIds Set of selected track IDs.
 * @property isLoadingTracks Whether tracks are being loaded.
 * @property isSaving Whether the playlist is being saved.
 * @property isSuccess Whether creation was successful.
 * @property errorMessage Error message to display.
 */
data class CreatePlaylistState(
    val playlistName: String = "",
    val description: String = "",
    val nameError: String? = null,
    val availableTracks: List<MusicTrack> = emptyList(),
    val selectedTrackIds: Set<Long> = emptySet(),
    val isLoadingTracks: Boolean = false,
    val isSaving: Boolean = false,
    val isSuccess: Boolean = false,
    val errorMessage: String? = null
) {
    /** Number of tracks selected. */
    val selectedCount: Int get() = selectedTrackIds.size

    /** Whether the form can be submitted. */
    val canSubmit: Boolean get() = playlistName.isNotBlank() && !isSaving
}
