package com.bpmrun.feature.music.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bpmrun.feature.music.domain.model.MusicTrack
import com.bpmrun.feature.music.domain.repository.MusicRepository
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
 * Manages loading and filtering of the device's music library.
 * Tracks can be searched by title, artist, or album.
 *
 * @property musicRepository Repository for accessing music tracks.
 *
 * @see MusicSelectionState
 * @see MusicTrack
 */
@HiltViewModel
class MusicSelectionViewModel @Inject constructor(
    private val musicRepository: MusicRepository
) : ViewModel() {
    
    private val _state = MutableStateFlow(MusicSelectionState())
    val state: StateFlow<MusicSelectionState> = _state.asStateFlow()
    
    init {
        loadTracks()
    }
    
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
    
    fun selectTrack(track: MusicTrack) {
        _state.update { it.copy(selectedTrack = track) }
    }
    
    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }
}

/**
 * UI state for the music selection screen.
 *
 * @property isLoading Whether tracks are being loaded.
 * @property tracks Complete list of available tracks.
 * @property filteredTracks Tracks matching the current search query.
 * @property selectedTrack Currently selected track, or null.
 * @property searchQuery Current search query string.
 * @property errorMessage Error message to display, or null.
 */
data class MusicSelectionState(
    val isLoading: Boolean = false,
    val tracks: List<MusicTrack> = emptyList(),
    val filteredTracks: List<MusicTrack> = emptyList(),
    val selectedTrack: MusicTrack? = null,
    val searchQuery: String = "",
    val errorMessage: String? = null
)
