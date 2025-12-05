package com.bpmrun.core.database.dao

import androidx.room.*
import com.bpmrun.core.database.entity.RunSessionEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for [RunSessionEntity] operations.
 *
 * Provides CRUD operations and queries for the `run_sessions` table.
 * All suspend functions are safe to call from coroutines; Flow-returning
 * functions provide reactive updates when data changes.
 */
@Dao
interface RunDao {

    /**
     * Returns all sessions ordered by start time (newest first).
     *
     * @return A [Flow] that emits the full list whenever the table changes.
     */
    @Query("SELECT * FROM run_sessions ORDER BY startTimeMillis DESC")
    fun getAllSessions(): Flow<List<RunSessionEntity>>

    /**
     * Retrieves a single session by its ID.
     *
     * @param id The session's unique identifier.
     * @return The session entity, or `null` if not found.
     */
    @Query("SELECT * FROM run_sessions WHERE id = :id")
    suspend fun getSessionById(id: String): RunSessionEntity?

    /**
     * Retrieves the currently active (in-progress) session.
     *
     * An active session has a null [RunSessionEntity.endTimeMillis].
     *
     * @return The active session, or `null` if no session is active.
     */
    @Query("SELECT * FROM run_sessions WHERE endTimeMillis IS NULL LIMIT 1")
    suspend fun getActiveSession(): RunSessionEntity?

    /**
     * Retrieves sessions within a time range.
     *
     * @param startTime Lower bound timestamp (inclusive) in milliseconds.
     * @param endTime Upper bound timestamp (inclusive) in milliseconds.
     * @return List of sessions with start time in the specified range.
     */
    @Query("SELECT * FROM run_sessions WHERE startTimeMillis >= :startTime AND startTimeMillis <= :endTime ORDER BY startTimeMillis DESC")
    suspend fun getSessionsInRange(startTime: Long, endTime: Long): List<RunSessionEntity>

    /**
     * Retrieves all sessions started after a given timestamp.
     *
     * @param startTime Lower bound timestamp (inclusive) in milliseconds.
     * @return List of sessions ordered by start time (newest first).
     */
    @Query("SELECT * FROM run_sessions WHERE startTimeMillis >= :startTime ORDER BY startTimeMillis DESC")
    suspend fun getSessionsAfter(startTime: Long): List<RunSessionEntity>

    /**
     * Returns all sessions started after a given timestamp as a Flow.
     *
     * Emits a new list whenever sessions are added, updated, or deleted.
     *
     * @param startTime Lower bound timestamp (inclusive) in milliseconds.
     * @return A [Flow] that emits the list whenever the table changes.
     */
    @Query("SELECT * FROM run_sessions WHERE startTimeMillis >= :startTime ORDER BY startTimeMillis DESC")
    fun getSessionsAfterFlow(startTime: Long): Flow<List<RunSessionEntity>>

    /**
     * Inserts a new session or replaces an existing one with the same ID.
     *
     * @param session The session entity to insert.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: RunSessionEntity)

    /**
     * Updates an existing session.
     *
     * @param session The session entity with updated values.
     */
    @Update
    suspend fun update(session: RunSessionEntity)

    /**
     * Updates session end data in a single query.
     *
     * Used when ending a session to efficiently update multiple fields at once.
     *
     * @param id The session ID to update.
     * @param endTimeMillis The end timestamp in milliseconds.
     * @param distanceMeters Final distance in meters.
     * @param durationMillis Final duration in milliseconds.
     * @param averageCadence Calculated average cadence.
     * @param maxCadence Maximum cadence recorded.
     * @param caloriesBurned Total calories burned.
     */
    @Query("UPDATE run_sessions SET endTimeMillis = :endTimeMillis, distanceMeters = :distanceMeters, durationMillis = :durationMillis, averageCadence = :averageCadence, maxCadence = :maxCadence, caloriesBurned = :caloriesBurned WHERE id = :id")
    suspend fun updateSessionEnd(
        id: String,
        endTimeMillis: Long,
        distanceMeters: Double,
        durationMillis: Long,
        averageCadence: Int,
        maxCadence: Int,
        caloriesBurned: Double
    )

    /**
     * Deletes a session by its ID.
     *
     * @param id The session ID to delete.
     */
    @Query("DELETE FROM run_sessions WHERE id = :id")
    suspend fun deleteById(id: String)
}
