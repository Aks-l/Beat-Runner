package com.bpmrun.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room entity representing a BPM segment within a track.
 *
 * A track may have multiple segments if its tempo varies. Each segment
 * represents a continuous portion of the track with a consistent BPM.
 * Most tracks will have a single segment covering the entire duration.
 *
 * @property id Auto-generated unique identifier.
 * @property trackId Reference to the parent [TrackEntity].
 * @property startMs Start time of this segment in milliseconds from track start.
 * @property endMs End time of this segment in milliseconds (exclusive).
 * @property bpm The tempo in beats per minute for this segment.
 *
 * @see TrackEntity
 * @see com.bpmrun.core.database.dao.BpmSegmentDao
 */
@Entity(
    tableName = "bpm_segments",
    foreignKeys = [
        ForeignKey(
            entity = TrackEntity::class,
            parentColumns = ["id"],
            childColumns = ["trackId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("trackId")]
)
data class BpmSegmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trackId: String,
    val startMs: Long,
    val endMs: Long,
    val bpm: Int
) {
    /**
     * Duration of this segment in milliseconds.
     */
    val durationMs: Long
        get() = endMs - startMs
}
