package com.bpmrun.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity representing a music track in the user's library.
 *
 * Stores metadata about tracks that can be played during running sessions.
 * BPM information can come from metadata tags or audio analysis.
 *
 * @property id Unique auto-generated identifier for this track.
 * @property uri Content URI string pointing to the audio file on the device.
 * @property title Display title of the track.
 * @property artist Artist name, or "Unknown Artist" if not available.
 * @property albumArt Optional content URI string for the album artwork.
 * @property durationMillis Duration of the track in milliseconds.
 * @property dominantBpm Primary BPM of the track (most common tempo), null if not analyzed.
 * @property bpmSource Source of BPM data: "METADATA" or "ANALYZED", null if not analyzed.
 * @property hasVariableBpm True if the track has multiple tempo sections.
 * @property bpmConfidence Confidence level of BPM detection (0.0 to 1.0), null for metadata.
 *
 * @see com.bpmrun.core.database.dao.TrackDao
 * @see BpmSegmentEntity for per-segment BPM data.
 */
@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey val id: String,
    val uri: String,
    val title: String,
    val artist: String,
    val albumArt: String? = null,
    val durationMillis: Long,
    val dominantBpm: Int? = null,
    val bpmSource: String? = null,
    val hasVariableBpm: Boolean = false,
    val bpmConfidence: Float? = null
) {
    /**
     * Legacy property for backward compatibility.
     * Use [dominantBpm] instead.
     */
    val bpm: Int?
        get() = dominantBpm
}
