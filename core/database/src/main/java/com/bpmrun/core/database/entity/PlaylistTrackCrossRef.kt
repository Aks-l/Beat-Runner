package com.bpmrun.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * Cross-reference entity linking playlists to tracks.
 *
 * Implements a many-to-many relationship between playlists and tracks
 * with position ordering support.
 *
 * @property playlistId Foreign key to [PlaylistEntity].
 * @property trackId ID of the track (matches MediaStore ID).
 * @property position Zero-based position in the playlist for ordering.
 *
 * @see PlaylistEntity
 * @see com.bpmrun.core.database.dao.PlaylistDao
 */
@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["playlistId"]),
        Index(value = ["trackId"])
    ]
)
data class PlaylistTrackCrossRef(
    val playlistId: Long,
    val trackId: Long,
    val position: Int
)
