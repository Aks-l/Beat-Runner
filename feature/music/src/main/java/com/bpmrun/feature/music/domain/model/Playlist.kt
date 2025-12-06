package com.bpmrun.feature.music.domain.model

/**
 * Domain model representing a user-created playlist.
 *
 * Playlists group music tracks together for sequential playback
 * during running sessions. Users can create, edit, and delete playlists.
 *
 * @property id Unique identifier for the playlist.
 * @property name User-defined name for the playlist.
 * @property description Optional description of the playlist.
 * @property trackIds Ordered list of track IDs in this playlist.
 * @property trackCount Number of tracks in the playlist.
 * @property totalDurationMs Total duration of all tracks in milliseconds.
 * @property createdAt Timestamp when playlist was created (epoch millis).
 * @property updatedAt Timestamp when playlist was last modified (epoch millis).
 *
 * @see MusicTrack
 */
data class Playlist(
    val id: Long = 0,
    val name: String,
    val description: String? = null,
    val trackIds: List<Long> = emptyList(),
    val trackCount: Int = 0,
    val totalDurationMs: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    /**
     * Returns true if the playlist has no tracks.
     */
    val isEmpty: Boolean
        get() = trackIds.isEmpty()

    /**
     * Returns a formatted duration string (e.g., "1h 23m" or "45m").
     */
    val formattedDuration: String
        get() {
            val totalMinutes = totalDurationMs / 60_000
            val hours = totalMinutes / 60
            val minutes = totalMinutes % 60
            return when {
                hours > 0 -> "${hours}h ${minutes}m"
                else -> "${minutes}m"
            }
        }
}
