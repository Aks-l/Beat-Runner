package com.bpmrun.core.audio

import android.net.Uri
import com.bpmrun.core.common.result.Result
import kotlinx.coroutines.flow.Flow

/**
 * Interface for audio playback with tempo adjustment
 */
interface AudioEngine {
    /**
     * Load an audio track from URI
     */
    suspend fun loadTrack(uri: Uri): Result<Track>
    
    /**
     * Set playback tempo multiplier (0.5 = half speed, 2.0 = double speed)
     */
    fun setTempo(multiplier: Float)
    
    /**
     * Start or resume playback
     */
    fun play()
    
    /**
     * Pause playback
     */
    fun pause()
    
    /**
     * Stop playback and release resources
     */
    fun stop()
    
    /**
     * Seek to position in track
     */
    fun seekTo(positionMs: Long)
    
    /**
     * Get current playback state as Flow
     */
    fun getPlaybackState(): Flow<PlaybackState>
    
    /**
     * Get current position in track
     */
    fun getCurrentPosition(): Long
}

data class Track(
    val id: String,
    val uri: Uri,
    val title: String,
    val artist: String,
    val albumArt: Uri? = null,
    val duration: Long,         // milliseconds
    val bpm: Int? = null        // beats per minute if known
)

sealed interface PlaybackState {
    object Idle : PlaybackState
    object Loading : PlaybackState
    data class Playing(
        val track: Track,
        val position: Long,
        val tempo: Float
    ) : PlaybackState
    data class Paused(
        val track: Track,
        val position: Long
    ) : PlaybackState
    data class Error(val message: String) : PlaybackState
}
