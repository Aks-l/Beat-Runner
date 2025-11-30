package com.bpmrun.core.database.dao

import androidx.room.*
import com.bpmrun.core.database.entity.TrackEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for [TrackEntity] operations.
 *
 * Provides methods for managing the music track library, including
 * CRUD operations and search/filter capabilities by title, artist, or BPM.
 *
 * @see TrackEntity
 */
@Dao
interface TrackDao {

    /**
     * Retrieves all tracks in the library.
     *
     * Tracks are ordered alphabetically by title.
     *
     * @return A [Flow] emitting the list of all tracks, updating when data changes.
     */
    @Query("SELECT * FROM tracks ORDER BY title ASC")
    fun getAllTracks(): Flow<List<TrackEntity>>

    /**
     * Retrieves a single track by its ID.
     *
     * @param id The unique identifier of the track.
     * @return The [TrackEntity] if found, or null if no track exists with that ID.
     */
    @Query("SELECT * FROM tracks WHERE id = :id")
    suspend fun getTrackById(id: String): TrackEntity?

    /**
     * Searches for tracks matching a query string.
     *
     * Performs a case-insensitive search on both title and artist fields.
     *
     * @param query The search string to match against title or artist.
     * @return A list of matching tracks.
     */
    @Query("SELECT * FROM tracks WHERE title LIKE '%' || :query || '%' OR artist LIKE '%' || :query || '%'")
    suspend fun searchTracks(query: String): List<TrackEntity>

    /**
     * Retrieves tracks within a specified BPM range.
     *
     * Useful for finding tracks that match a target running cadence.
     * Only returns tracks with detected BPM values.
     *
     * @param minBpm The minimum BPM (inclusive).
     * @param maxBpm The maximum BPM (inclusive).
     * @return A list of tracks within the BPM range.
     */
    @Query("SELECT * FROM tracks WHERE dominantBpm >= :minBpm AND dominantBpm <= :maxBpm")
    suspend fun getTracksByBpmRange(minBpm: Int, maxBpm: Int): List<TrackEntity>

    /**
     * Retrieves all tracks that haven't been analyzed for BPM yet.
     *
     * @return List of tracks where dominantBpm is null.
     */
    @Query("SELECT * FROM tracks WHERE dominantBpm IS NULL")
    suspend fun getTracksWithoutBpm(): List<TrackEntity>

    /**
     * Updates the BPM information for a track.
     *
     * @param trackId The track ID to update.
     * @param dominantBpm The primary BPM value.
     * @param bpmSource Source of the BPM ("METADATA" or "ANALYZED").
     * @param hasVariableBpm Whether the track has variable tempo.
     * @param bpmConfidence Confidence level of detection.
     */
    @Query("""
        UPDATE tracks 
        SET dominantBpm = :dominantBpm, 
            bpmSource = :bpmSource, 
            hasVariableBpm = :hasVariableBpm, 
            bpmConfidence = :bpmConfidence 
        WHERE id = :trackId
    """)
    suspend fun updateBpmInfo(
        trackId: String,
        dominantBpm: Int,
        bpmSource: String,
        hasVariableBpm: Boolean,
        bpmConfidence: Float?
    )

    /**
     * Inserts a single track into the library.
     *
     * If a track with the same ID already exists, it will be replaced.
     *
     * @param track The [TrackEntity] to insert.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(track: TrackEntity)

    /**
     * Inserts multiple tracks into the library in a single transaction.
     *
     * Use this for batch imports (e.g., scanning device music library).
     * If any tracks have conflicting IDs, they will be replaced.
     *
     * @param tracks The list of [TrackEntity] objects to insert.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tracks: List<TrackEntity>)

    /**
     * Deletes a track from the library.
     *
     * @param track The [TrackEntity] to delete (matched by primary key).
     */
    @Delete
    suspend fun delete(track: TrackEntity)

    /**
     * Deletes a track by its ID.
     *
     * @param trackId The ID of the track to delete.
     */
    @Query("DELETE FROM tracks WHERE id = :trackId")
    suspend fun deleteById(trackId: String)
}
