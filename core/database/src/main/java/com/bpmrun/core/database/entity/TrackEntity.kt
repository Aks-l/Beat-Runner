package com.bpmrun.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity representing a music track in the user's library.
 *
 * Stores metadata about tracks that can be played during running sessions.
 * The BPM value may be detected automatically or set manually by the user.
 *
 * @property id Unique auto-generated identifier for this track.
 * @property uri Content URI string pointing to the audio file on the device.
 * @property title Display title of the track.
 * @property artist Artist name, or "Unknown Artist" if not available.
 * @property albumArtUri Optional content URI string for the album artwork.
 * @property durationMs Duration of the track in milliseconds.
 * @property bpm Beats per minute of the track, or null if not yet detected.
 *
 * @see com.bpmrun.core.database.dao.TrackDao
 */
@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey val id: String,
    val uri: String,
    val title: String,
    val artist: String,
    val albumArt: String? = null,
    val durationMillis: Long,
    val bpm: Int? = null
)
