package com.bpmrun.feature.music.domain.model

import android.net.Uri

/**
 * Domain model representing a music track from the device library.
 *
 * Used for displaying tracks in the music selection UI and loading
 * them into the audio engine for playback.
 *
 * @property id Unique identifier from MediaStore.
 * @property uri Content URI for audio playback.
 * @property title Track title from metadata.
 * @property artist Artist name from metadata.
 * @property album Album name from metadata.
 * @property duration Track duration in milliseconds.
 * @property albumArtUri Optional URI to album artwork.
 * @property bpm Beats per minute if detected, or null.
 *
 * @see com.bpmrun.core.audio.Track
 */
data class MusicTrack(
    val id: Long,
    val uri: Uri,
    val title: String,
    val artist: String,
    val album: String,
    val duration: Long,          // milliseconds
    val albumArtUri: Uri? = null,
    val bpm: Int? = null
)
