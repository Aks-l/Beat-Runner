package com.bpmrun.feature.music.presentation.playlist

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bpmrun.core.audio.AudioEngine
import com.bpmrun.core.audio.QueueState
import com.bpmrun.core.audio.RepeatMode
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
 * ViewModel for the playlist detail screen.
 *
 * Manages state for viewing and playing a single playlist.
 * Supports track playback, shuffle, and repeat modes.
 *
 * @property playlistRepository Repository for playlist operations.
 * @property musicRepository Repository for loading track details.
 * @property audioEngine Audio engine for playback.
 * @property savedStateHandle Handle for navigation arguments.
 *
 * @see PlaylistDetailState
 */
@HiltViewModel
class PlaylistDetailViewModel @Inject constructor(
    private val playlistRepository: PlaylistRepository,
    private val musicRepository: MusicRepository,
    private val audioEngine: AudioEngine,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val playlistId: Long = savedStateHandle.get<Long>("playlistId") ?: 0L

    private val _state = MutableStateFlow(PlaylistDetailState())
    val state: StateFlow<PlaylistDetailState> = _state.asStateFlow()

    init {
        loadPlaylist()
        observeQueueState()
    }

    /**
     * Loads the playlist and its tracks.
     */
    private fun loadPlaylist() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }

            try {
                // Load playlist
                val playlist = playlistRepository.getPlaylistById(playlistId)
                if (playlist == null) {
                    _state.update { it.copy(
                        isLoading = false,
                        errorMessage = "Playlist not found"
                    )}
                    return@launch
                }

                // Load tracks for the playlist
                val allTracksResult = musicRepository.getAllTracks()
                val allTracks = when (allTracksResult) {
                    is com.bpmrun.core.common.result.Result.Success -> allTracksResult.data
                    else -> emptyList()
                }

                // Filter to playlist tracks and maintain order
                val playlistTracks = playlist.trackIds.mapNotNull { trackId ->
                    allTracks.find { it.id == trackId }
                }

                _state.update { it.copy(
                    isLoading = false,
                    playlist = playlist,
                    tracks = playlistTracks
                )}
            } catch (e: Exception) {
                _state.update { it.copy(
                    isLoading = false,
                    errorMessage = "Failed to load playlist: ${e.message}"
                )}
            }
        }
    }

    /**
     * Observes the audio engine's queue state.
     */
    private fun observeQueueState() {
        viewModelScope.launch {
            audioEngine.queueState.collect { queueState ->
                _state.update { it.copy(queueState = queueState) }
            }
        }
    }

    /**
     * Plays the entire playlist from the beginning or a specific track.
     *
     * @param startIndex Index of track to start from (default 0).
     */
    fun playPlaylist(startIndex: Int = 0) {
        viewModelScope.launch {
            val tracks = _state.value.tracks
            if (tracks.isEmpty()) return@launch

            _state.update { it.copy(isPlaybackLoading = true) }

            val uris = tracks.map { it.uri }
            val result = audioEngine.loadPlaylist(uris)

            if (result is com.bpmrun.core.common.result.Result.Success) {
                if (startIndex > 0) {
                    audioEngine.skipToQueuePosition(startIndex)
                }
                audioEngine.play()
            }

            _state.update { it.copy(isPlaybackLoading = false) }
        }
    }

    /**
     * Plays a specific track from the playlist.
     *
     * @param trackIndex Index of the track to play.
     */
    fun playTrack(trackIndex: Int) {
        val currentQueue = _state.value.queueState
        
        // If queue is already loaded with this playlist, just skip
        if (currentQueue.tracks.isNotEmpty() && 
            currentQueue.tracks.size == _state.value.tracks.size) {
            audioEngine.skipToQueuePosition(trackIndex)
            audioEngine.play()
        } else {
            // Load playlist and play from track
            playPlaylist(startIndex = trackIndex)
        }
    }

    /**
     * Toggles shuffle mode.
     */
    fun toggleShuffle() {
        val currentState = _state.value.queueState
        audioEngine.setShuffleEnabled(!currentState.shuffleEnabled)
    }

    /**
     * Cycles through repeat modes: NONE -> ALL -> ONE -> NONE.
     */
    fun cycleRepeatMode() {
        val currentMode = _state.value.queueState.repeatMode
        val newMode = when (currentMode) {
            RepeatMode.NONE -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.NONE
        }
        audioEngine.setRepeatMode(newMode)
    }

    /**
     * Skips to the next track.
     */
    fun skipToNext() {
        audioEngine.skipToNext()
    }

    /**
     * Skips to the previous track.
     */
    fun skipToPrevious() {
        audioEngine.skipToPrevious()
    }

    /**
     * Removes a track from the playlist.
     *
     * @param trackId ID of the track to remove.
     */
    fun removeTrack(trackId: Long) {
        viewModelScope.launch {
            playlistRepository.removeTrackFromPlaylist(playlistId, trackId)
            // Reload to reflect changes
            loadPlaylist()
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
 * UI state for the playlist detail screen.
 *
 * @property isLoading Whether the playlist is being loaded.
 * @property isPlaybackLoading Whether playback is being initialized.
 * @property playlist The playlist being displayed.
 * @property tracks Tracks in the playlist with full metadata.
 * @property queueState Current playback queue state.
 * @property errorMessage Error message to display.
 */
data class PlaylistDetailState(
    val isLoading: Boolean = false,
    val isPlaybackLoading: Boolean = false,
    val playlist: Playlist? = null,
    val tracks: List<MusicTrack> = emptyList(),
    val queueState: QueueState = QueueState(),
    val errorMessage: String? = null
) {
    /** Whether this playlist is currently playing. */
    val isPlaying: Boolean
        get() = queueState.tracks.isNotEmpty() &&
                tracks.isNotEmpty() &&
                queueState.tracks.firstOrNull()?.id == tracks.firstOrNull()?.uri?.toString()
}
