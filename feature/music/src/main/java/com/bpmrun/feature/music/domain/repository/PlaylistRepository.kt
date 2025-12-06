package com.bpmrun.feature.music.domain.repository

import com.bpmrun.feature.music.domain.model.Playlist
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for playlist operations.
 *
 * Provides methods for CRUD operations on playlists and managing
 * track associations within playlists.
 *
 * @see Playlist
 */
interface PlaylistRepository {

    // ============================================================
    // Playlist CRUD Operations
    // ============================================================

    /**
     * Gets all playlists as a reactive flow.
     *
     * @return Flow emitting list of playlists ordered by last updated.
     */
    fun getAllPlaylists(): Flow<List<Playlist>>

    /**
     * Gets a single playlist by ID.
     *
     * @param playlistId The playlist ID.
     * @return The playlist, or null if not found.
     */
    suspend fun getPlaylistById(playlistId: Long): Playlist?

    /**
     * Creates a new playlist.
     *
     * @param name The playlist name.
     * @param description Optional description.
     * @return The ID of the created playlist.
     */
    suspend fun createPlaylist(name: String, description: String? = null): Long

    /**
     * Updates a playlist's metadata.
     *
     * @param playlistId The playlist ID.
     * @param name New name for the playlist.
     * @param description New description.
     */
    suspend fun updatePlaylist(playlistId: Long, name: String, description: String? = null)

    /**
     * Deletes a playlist and all its track associations.
     *
     * @param playlistId The playlist ID.
     */
    suspend fun deletePlaylist(playlistId: Long)

    // ============================================================
    // Track Management
    // ============================================================

    /**
     * Adds a track to a playlist at the end.
     *
     * @param playlistId The playlist ID.
     * @param trackId The track ID to add.
     */
    suspend fun addTrackToPlaylist(playlistId: Long, trackId: Long)

    /**
     * Adds multiple tracks to a playlist.
     *
     * @param playlistId The playlist ID.
     * @param trackIds List of track IDs to add.
     */
    suspend fun addTracksToPlaylist(playlistId: Long, trackIds: List<Long>)

    /**
     * Removes a track from a playlist.
     *
     * @param playlistId The playlist ID.
     * @param trackId The track ID to remove.
     */
    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long)

    /**
     * Reorders tracks within a playlist.
     *
     * @param playlistId The playlist ID.
     * @param trackIds New ordered list of track IDs.
     */
    suspend fun reorderTracks(playlistId: Long, trackIds: List<Long>)

    /**
     * Gets ordered track IDs for a playlist.
     *
     * @param playlistId The playlist ID.
     * @return List of track IDs in playlist order.
     */
    suspend fun getPlaylistTrackIds(playlistId: Long): List<Long>
}
