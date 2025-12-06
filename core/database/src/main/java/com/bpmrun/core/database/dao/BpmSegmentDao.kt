package com.bpmrun.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.bpmrun.core.database.entity.BpmSegmentEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for [BpmSegmentEntity] operations.
 *
 * Provides methods for storing and retrieving BPM segments for tracks.
 * Segments represent portions of a track with consistent tempo.
 *
 * @see BpmSegmentEntity
 * @see com.bpmrun.core.database.entity.TrackEntity
 */
@Dao
interface BpmSegmentDao {

    /**
     * Retrieves all BPM segments for a specific track.
     *
     * Segments are ordered by start time (ascending).
     *
     * @param trackId The ID of the track to query.
     * @return A [Flow] emitting the list of segments, updating when data changes.
     */
    @Query("SELECT * FROM bpm_segments WHERE trackId = :trackId ORDER BY startMs ASC")
    fun getSegmentsForTrack(trackId: String): Flow<List<BpmSegmentEntity>>

    /**
     * Retrieves all BPM segments for a track as a one-shot query.
     *
     * Use this when you need segments immediately without observing changes.
     *
     * @param trackId The ID of the track to query.
     * @return List of segments ordered by start time.
     */
    @Query("SELECT * FROM bpm_segments WHERE trackId = :trackId ORDER BY startMs ASC")
    suspend fun getSegmentsForTrackOnce(trackId: String): List<BpmSegmentEntity>

    /**
     * Gets the BPM at a specific position in a track.
     *
     * @param trackId The ID of the track.
     * @param positionMs The playback position in milliseconds.
     * @return The BPM at that position, or null if no segment covers it.
     */
    @Query("SELECT bpm FROM bpm_segments WHERE trackId = :trackId AND startMs <= :positionMs AND endMs > :positionMs LIMIT 1")
    suspend fun getBpmAtPosition(trackId: String, positionMs: Long): Int?

    /**
     * Inserts a single BPM segment.
     *
     * @param segment The segment to insert.
     * @return The row ID of the inserted segment.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(segment: BpmSegmentEntity): Long

    /**
     * Inserts multiple BPM segments in a single transaction.
     *
     * Use this after BPM analysis to store all detected segments.
     *
     * @param segments The list of segments to insert.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(segments: List<BpmSegmentEntity>)

    /**
     * Deletes all BPM segments for a track.
     *
     * Call this before inserting new segments after re-analysis.
     * Note: Segments are also deleted automatically via CASCADE when
     * the parent track is deleted.
     *
     * @param trackId The ID of the track whose segments should be deleted.
     */
    @Query("DELETE FROM bpm_segments WHERE trackId = :trackId")
    suspend fun deleteByTrackId(trackId: String)

    /**
     * Checks if a track has any BPM segments stored.
     *
     * @param trackId The ID of the track to check.
     * @return True if at least one segment exists.
     */
    @Query("SELECT EXISTS(SELECT 1 FROM bpm_segments WHERE trackId = :trackId LIMIT 1)")
    suspend fun hasSegments(trackId: String): Boolean
}
