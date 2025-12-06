package com.bpmrun.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.bpmrun.core.database.entity.PlaylistEntity
import com.bpmrun.core.database.entity.PlaylistTrackCrossRef
import com.bpmrun.core.database.entity.PlaylistWithTracks
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for playlist operations.
 *
 * Provides CRUD operations for playlists and their track associations.
 * Uses Room's transaction support for complex operations involving
 * multiple tables.
 *
 * @see PlaylistEntity
 * @see PlaylistTrackCrossRef
 * @see PlaylistWithTracks
 */
@Dao
interface PlaylistDao {

    // ============================================================
    // Playlist CRUD Operations
    // ============================================================

    /**
     * Inserts a new playlist and returns its generated ID.
     *
     * @param playlist The playlist to insert.
     * @return The auto-generated ID of the inserted playlist.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    /**
     * Updates an existing playlist.
     *
     * @param playlist The playlist with updated values.
     */
    @Update
    suspend fun updatePlaylist(playlist: PlaylistEntity)

    /**
     * Deletes a playlist. Associated tracks are removed via CASCADE.
     *
     * @param playlist The playlist to delete.
     */
    @Delete
    suspend fun deletePlaylist(playlist: PlaylistEntity)

    /**
     * Deletes a playlist by its ID.
     *
     * @param playlistId The ID of the playlist to delete.
     */
    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylistById(playlistId: Long)

    /**
     * Gets a playlist by ID without track associations.
     *
     * @param playlistId The ID of the playlist.
     * @return The playlist entity, or null if not found.
     */
    @Query("SELECT * FROM playlists WHERE id = :playlistId")
    suspend fun getPlaylistById(playlistId: Long): PlaylistEntity?

    /**
     * Gets all playlists ordered by last updated time.
     *
     * @return Flow emitting list of playlists.
     */
    @Query("SELECT * FROM playlists ORDER BY updatedAt DESC")
    fun getAllPlaylists(): Flow<List<PlaylistEntity>>

    // ============================================================
    // Playlist with Tracks Operations
    // ============================================================

    /**
     * Gets a playlist with all its track associations.
     *
     * @param playlistId The ID of the playlist.
     * @return The playlist with track refs, or null if not found.
     */
    @Transaction
    @Query("SELECT * FROM playlists WHERE id = :playlistId")
    suspend fun getPlaylistWithTracks(playlistId: Long): PlaylistWithTracks?

    /**
     * Gets all playlists with their track associations as a reactive Flow.
     *
     * @return Flow emitting list of playlists with tracks.
     */
    @Transaction
    @Query("SELECT * FROM playlists ORDER BY updatedAt DESC")
    fun getAllPlaylistsWithTracks(): Flow<List<PlaylistWithTracks>>

    // ============================================================
    // Track Association Operations
    // ============================================================

    /**
     * Adds a track to a playlist at the specified position.
     *
     * @param crossRef The playlist-track association.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrackToPlaylist(crossRef: PlaylistTrackCrossRef)

    /**
     * Adds multiple tracks to a playlist.
     *
     * @param crossRefs List of playlist-track associations.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTracksToPlaylist(crossRefs: List<PlaylistTrackCrossRef>)

    /**
     * Removes a track from a playlist.
     *
     * @param playlistId The playlist ID.
     * @param trackId The track ID to remove.
     */
    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long)

    /**
     * Removes all tracks from a playlist.
     *
     * @param playlistId The playlist ID.
     */
    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun clearPlaylistTracks(playlistId: Long)

    /**
     * Gets the current maximum position for tracks in a playlist.
     *
     * @param playlistId The playlist ID.
     * @return The maximum position, or null if playlist is empty.
     */
    @Query("SELECT MAX(position) FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun getMaxTrackPosition(playlistId: Long): Int?

    /**
     * Updates track positions after a reorder operation.
     *
     * @param playlistId The playlist ID.
     * @param trackId The track ID.
     * @param newPosition The new position for the track.
     */
    @Query("UPDATE playlist_tracks SET position = :newPosition WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun updateTrackPosition(playlistId: Long, trackId: Long, newPosition: Int)

    /**
     * Gets track IDs for a playlist ordered by position.
     *
     * @param playlistId The playlist ID.
     * @return List of track IDs in order.
     */
    @Query("SELECT trackId FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position ASC")
    suspend fun getPlaylistTrackIds(playlistId: Long): List<Long>

    /**
     * Gets the count of tracks in a playlist.
     *
     * @param playlistId The playlist ID.
     * @return Number of tracks.
     */
    @Query("SELECT COUNT(*) FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun getPlaylistTrackCount(playlistId: Long): Int
}
