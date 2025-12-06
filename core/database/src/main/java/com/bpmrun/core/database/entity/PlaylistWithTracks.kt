package com.bpmrun.core.database.entity

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation

/**
 * Data class representing a playlist with its associated tracks.
 *
 * Uses Room's [Relation] annotation to automatically fetch
 * track cross-references when querying playlists.
 *
 * @property playlist The playlist entity.
 * @property trackRefs List of track cross-references with position info.
 *
 * @see PlaylistEntity
 * @see PlaylistTrackCrossRef
 */
data class PlaylistWithTracks(
    @Embedded
    val playlist: PlaylistEntity,

    @Relation(
        parentColumn = "id",
        entityColumn = "playlistId"
    )
    val trackRefs: List<PlaylistTrackCrossRef>
) {
    /**
     * Returns track IDs sorted by their position in the playlist.
     */
    val orderedTrackIds: List<Long>
        get() = trackRefs.sortedBy { it.position }.map { it.trackId }

    /**
     * Number of tracks in this playlist.
     */
    val trackCount: Int
        get() = trackRefs.size
}
