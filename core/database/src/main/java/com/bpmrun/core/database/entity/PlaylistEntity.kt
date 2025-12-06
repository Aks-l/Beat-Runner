package com.bpmrun.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity representing a user-created playlist.
 *
 * Playlists group tracks together for sequential playback during runs.
 * Track associations are stored in [PlaylistTrackCrossRef].
 *
 * @property id Unique auto-generated identifier.
 * @property name User-defined playlist name.
 * @property description Optional description.
 * @property createdAt Epoch timestamp of creation.
 * @property updatedAt Epoch timestamp of last modification.
 *
 * @see PlaylistTrackCrossRef
 * @see com.bpmrun.core.database.dao.PlaylistDao
 */
@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val description: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
