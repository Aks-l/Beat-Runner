package com.bpmrun.feature.running.domain.repository

import com.bpmrun.core.common.result.Result
import com.bpmrun.feature.running.domain.model.RunSession
import com.bpmrun.feature.running.domain.model.SessionSummary
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for managing running sessions.
 *
 * Provides CRUD operations for [RunSession] data, abstracting the underlying
 * data source (Room database). Implementations should handle entity mapping
 * between domain models and database entities.
 *
 * @see RunRepositoryImpl for the default implementation.
 */
interface RunRepository {
    /**
     * Creates a new running session.
     *
     * Generates a new UUID, sets the start time to now, and persists to database.
     *
     * @return [Result.Success] with the newly created [RunSession],
     *         or [Result.Error] if database insertion fails.
     */
    suspend fun createSession(): Result<RunSession>

    /**
     * Updates an existing session with new data.
     *
     * @param session The session with updated values to persist.
     * @return [Result.Success] if update succeeds, or [Result.Error] on failure.
     */
    suspend fun updateSession(session: RunSession): Result<Unit>

    /**
     * Ends a session and saves final statistics.
     *
     * Sets the end time, marks the session as inactive, and persists
     * the final summary data.
     *
     * @param sessionId ID of the session to end.
     * @param finalData Summary containing final distance, duration, and cadence stats.
     * @return [Result.Success] if the session was ended successfully,
     *         or [Result.Error] if the session wasn't found or update fails.
     */
    suspend fun endSession(sessionId: String, finalData: SessionSummary): Result<Unit>

    /**
     * Retrieves the currently active (in-progress) session, if any.
     *
     * @return The active [RunSession], or `null` if no session is active.
     */
    suspend fun getActiveSession(): RunSession?

    /**
     * Retrieves a session by its ID.
     *
     * @param id The unique session ID to look up.
     * @return [Result.Success] with the session if found,
     *         or [Result.Error] if not found or query fails.
     */
    suspend fun getSessionById(id: String): Result<RunSession>

    /**
     * Returns a [Flow] of all sessions ordered by start time (newest first).
     *
     * The flow emits a new list whenever the underlying data changes.
     *
     * @return A flow of all persisted run sessions.
     */
    fun getAllSessions(): Flow<List<RunSession>>
}
