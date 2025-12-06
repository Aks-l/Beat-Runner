package com.bpmrun.feature.music.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bpmrun.core.audio.AudioEngine
import com.bpmrun.feature.music.domain.model.MusicTrack
import com.bpmrun.feature.music.domain.model.Playlist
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
 * ViewModel for the music selection screen.
 *
 * Manages loading and filtering of the device's music library and playlists.
 * Tracks can be searched by title, artist, or album.
 * Supports tabbed view for switching between playlists and all tracks.
 *
 * @property musicRepository Repository for accessing music tracks.
 * @property playlistRepository Repository for accessing playlists.
 *
 * @see MusicSelectionState
 * @see MusicTrack
 * @see Playlist
 */
@HiltViewModel
class MusicSelectionViewModel @Inject constructor(
    private val musicRepository: MusicRepository,
    private val playlistRepository: PlaylistRepository,
    private val audioEngine: AudioEngine
) : ViewModel() {

    private val _state = MutableStateFlow(MusicSelectionState())
    val state: StateFlow<MusicSelectionState> = _state.asStateFlow()

    init {
        loadTracks()
        loadPlaylists()
    }

    /**
     * Loads all music tracks from the device.
     * 
     * @see MusicRepository.getAllTracks
     * @see MusicSelectionState.tracks
     * @see Result
     */
    fun loadTracks() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }

            when (val result = musicRepository.getAllTracks()) {
                is com.bpmrun.core.common.result.Result.Success -> {
                    _state.update { it.copy(
                        isLoading = false,
                        tracks = result.data,
                        filteredTracks = result.data
                    )}
                }
                is com.bpmrun.core.common.result.Result.Error -> {
                    _state.update { it.copy(
                        isLoading = false,
                        errorMessage = result.exception.message
                    )}
                }
                else -> {}
            }
        }
    }

    /**
     * Loads all user playlists.
     *
     * @see PlaylistRepository.getAllPlaylists
     */
    private fun loadPlaylists() {
        viewModelScope.launch {
            playlistRepository.getAllPlaylists().collect { playlists ->
                _state.update { it.copy(playlists = playlists) }
            }
        }
    }

    /**
     * Searches tracks by query string.
     *
     * @param query Search query for title, artist, or album.
     */
    fun searchTracks(query: String) {
        viewModelScope.launch {
            _state.update { it.copy(searchQuery = query) }

            if (query.isBlank()) {
                _state.update { it.copy(filteredTracks = it.tracks) }
                return@launch
            }

            when (val result = musicRepository.searchTracks(query)) {
                is com.bpmrun.core.common.result.Result.Success -> {
                    _state.update { it.copy(filteredTracks = result.data) }
                }
                is com.bpmrun.core.common.result.Result.Error -> {
                    _state.update { it.copy(errorMessage = result.exception.message) }
                }
                else -> {}
            }
        }
    }

    /**
     * Selects a track for playback.
     *
     * @param track Track to select.
     */
    fun selectTrack(track: MusicTrack) {
        _state.update { it.copy(selectedTrack = track) }
    }

    /**
     * Selects a playlist.
     *
     * @param playlist Playlist to select.
     */
    fun selectPlaylist(playlist: Playlist) {
        _state.update { it.copy(selectedPlaylist = playlist) }
    }

    /**
     * Changes the active tab.
     *
     * @param tab The tab to switch to.
     */
    fun setActiveTab(tab: MusicTab) {
        _state.update { it.copy(activeTab = tab) }
    }

    /**
     * Deletes a playlist.
     *
     * @param playlistId ID of the playlist to delete.
     */
    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            playlistRepository.deletePlaylist(playlistId)
        }
    }

    /**
     * Plays a playlist by loading all its tracks into the audio engine.
     *
     * @param playlist The playlist to play.
     * @param onSuccess Callback invoked when playlist is loaded successfully.
     */
    fun playPlaylist(playlist: Playlist, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            // Load tracks for the playlist
            val allTracks = _state.value.tracks
            val playlistTracks = playlist.trackIds.mapNotNull { trackId ->
                allTracks.find { it.id == trackId }
            }

            if (playlistTracks.isEmpty()) {
                _state.update { it.copy(errorMessage = "Playlist has no tracks") }
                return@launch
            }

            val uris = playlistTracks.map { it.uri }
            val result = audioEngine.loadPlaylist(uris)

            if (result is com.bpmrun.core.common.result.Result.Success) {
                audioEngine.play()
                onSuccess()
            } else {
                _state.update { it.copy(errorMessage = "Failed to load playlist") }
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
 * Tab options for music selection screen.
 */
enum class MusicTab {
    /** Shows user-created playlists. */
    PLAYLISTS,
    /** Shows all individual tracks. */
    TRACKS
}

/**
 * UI state for the music selection screen.
 *
 * @property isLoading Whether tracks are being loaded.
 * @property tracks Complete list of available tracks.
 * @property filteredTracks Tracks matching the current search query.
 * @property playlists User-created playlists.
 * @property selectedTrack Currently selected track, or null.
 * @property selectedPlaylist Currently selected playlist, or null.
 * @property activeTab Currently active tab (Playlists or Tracks).
 * @property searchQuery Current search query string.
 * @property errorMessage Error message to display, or null.
 */
data class MusicSelectionState(
    val isLoading: Boolean = false,
    val tracks: List<MusicTrack> = emptyList(),
    val filteredTracks: List<MusicTrack> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val selectedTrack: MusicTrack? = null,
    val selectedPlaylist: Playlist? = null,
    val activeTab: MusicTab = MusicTab.PLAYLISTS,
    val searchQuery: String = "",
    val errorMessage: String? = null
)
