package com.bpmrun.core.audio

import android.net.Uri
import com.bpmrun.core.common.result.Result
import kotlinx.coroutines.flow.Flow

/**
 * Interface for audio playback with tempo (speed) adjustment.
 *
 * Provides music playback functionality with real-time tempo control to synchronize
 * music speed with running cadence. Implementations should use a media player that
 * supports time-stretching (e.g., ExoPlayer with PlaybackParameters).
 *
 * @see AudioEngineImpl for the ExoPlayer-based implementation.
 * @see PlaybackState for the possible playback states.
 */
interface AudioEngine {
    /**
     * Loads an audio track from the given [uri].
     *
     * Extracts metadata (title, artist, duration) and prepares the track for playback.
     * Does not automatically start playback - call [play] after loading.
     *
     * @param uri Content URI of the audio file to load.
     * @return [Result.Success] with [Track] metadata if loaded successfully,
     *         or [Result.Error] if loading fails.
     */
    suspend fun loadTrack(uri: Uri): Result<Track>

    /**
     * Sets the playback tempo (speed) multiplier.
     *
     * Adjusts playback speed in real-time without stopping playback.
     * Values are clamped to the valid range defined in [Constants].
     *
     * @param multiplier Speed multiplier where 1.0 is normal speed,
     *                   0.5 is half speed, and 2.0 is double speed.
     */
    fun setTempo(multiplier: Float)

    /**
     * Starts or resumes audio playback.
     *
     * If a track is loaded and paused, resumes from the current position.
     * Has no effect if no track is loaded or already playing.
     */
    fun play()

    /**
     * Pauses audio playback.
     *
     * Maintains the current position for later resumption with [play].
     * Has no effect if not currently playing.
     */
    fun pause()

    /**
     * Stops playback and releases resources.
     *
     * Resets position to the beginning. The track remains loaded and can be
     * played again with [play].
     */
    fun stop()

    /**
     * Seeks to a specific position in the current track.
     *
     * @param positionMs Target position in milliseconds from the start of the track.
     */
    fun seekTo(positionMs: Long)

    /**
     * Returns a [Flow] that emits the current [PlaybackState].
     *
     * Observe this flow to update UI in response to playback changes.
     * Emits immediately with the current state upon collection.
     *
     * @return A flow of playback state updates.
     */
    fun getPlaybackState(): Flow<PlaybackState>

    /**
     * Returns the current playback position in milliseconds.
     *
     * @return Current position in the track, or 0 if no track is loaded.
     */
    fun getCurrentPosition(): Long
}

/**
 * Represents metadata for a loaded audio track.
 *
 * @property id Unique identifier for the track.
 * @property uri Content URI of the audio file.
 * @property title Track title from metadata, or filename if unavailable.
 * @property artist Artist name from metadata, or "Unknown" if unavailable.
 * @property albumArt URI to album artwork image, if available.
 * @property duration Track duration in milliseconds.
 * @property bpm Beats per minute if known (from metadata or detection), or null.
 */
data class Track(
    val id: String,
    val uri: Uri,
    val title: String,
    val artist: String,
    val albumArt: Uri? = null,
    val duration: Long,
    val bpm: Int? = null
)

/**
 * Sealed interface representing the possible states of audio playback.
 *
 * Use exhaustive `when` to handle all states in UI code.
 */
sealed interface PlaybackState {
    /** No track is loaded. Initial state. */
    object Idle : PlaybackState

    /** A track is being loaded and prepared for playback. */
    object Loading : PlaybackState

    /**
     * Audio is currently playing.
     *
     * @property track The track being played.
     * @property position Current playback position in milliseconds.
     * @property tempo Current tempo multiplier.
     */
    data class Playing(
        val track: Track,
        val position: Long,
        val tempo: Float
    ) : PlaybackState

    /**
     * Playback is paused.
     *
     * @property track The track that is paused.
     * @property position Position where playback was paused, in milliseconds.
     */
    data class Paused(
        val track: Track,
        val position: Long
    ) : PlaybackState

    /**
     * An error occurred during playback.
     *
     * @property message Human-readable error description.
     */
    data class Error(val message: String) : PlaybackState
}
