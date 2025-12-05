package com.bpmrun.feature.running.data.repository

import com.bpmrun.core.common.exception.DatabaseException
import com.bpmrun.core.common.result.Result
import com.bpmrun.core.database.dao.RunDao
import com.bpmrun.core.database.entity.RunSessionEntity
import com.bpmrun.feature.running.domain.model.RunSession
import com.bpmrun.feature.running.domain.model.SessionSummary
import com.bpmrun.feature.running.domain.repository.RunRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.util.UUID
import javax.inject.Inject

/**
 * Implementation of [RunRepository] using Room database.
 *
 * Handles persistence and retrieval of running sessions, mapping between
 * database entities and domain models. All operations that can fail return
 * [Result] for proper error handling.
 *
 * @property runDao The DAO for run session database operations.
 *
 * @see RunRepository
 * @see RunSessionEntity
 * @see RunSession
 */
class RunRepositoryImpl @Inject constructor(
    private val runDao: RunDao
) : RunRepository {
    
    override suspend fun createSession(): Result<RunSession> {
        return try {
            val entity = RunSessionEntity(
                id = UUID.randomUUID().toString(),
                startTimeMillis = System.currentTimeMillis()
            )
            runDao.insert(entity)
            Result.Success(entity.toDomain())
        } catch (e: Exception) {
            Result.Error(DatabaseException("Failed to create session", e))
        }
    }
    
    override suspend fun updateSession(session: RunSession): Result<Unit> {
        return try {
            runDao.update(session.toEntity())
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(DatabaseException("Failed to update session", e))
        }
    }
    
    override suspend fun endSession(sessionId: String, finalData: SessionSummary): Result<Unit> {
        return try {
            runDao.updateSessionEnd(
                id = sessionId,
                endTimeMillis = System.currentTimeMillis(),
                distanceMeters = finalData.finalDistance,
                durationMillis = finalData.finalDuration,
                averageCadence = finalData.averageCadence,
                maxCadence = finalData.maxCadence,
                caloriesBurned = finalData.caloriesBurned
            )
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(DatabaseException("Failed to end session", e))
        }
    }
    
    override suspend fun getActiveSession(): RunSession? {
        return runDao.getActiveSession()?.toDomain()
    }
    
    override suspend fun getSessionById(id: String): Result<RunSession> {
        return try {
            val entity = runDao.getSessionById(id)
                ?: return Result.Error(DatabaseException("Session not found"))
            Result.Success(entity.toDomain())
        } catch (e: Exception) {
            Result.Error(DatabaseException("Failed to get session", e))
        }
    }
    
    override fun getAllSessions(): Flow<List<RunSession>> {
        return runDao.getAllSessions().map { entities ->
            entities.map { it.toDomain() }
        }
    }
    
    /**
     * Maps a database entity to a domain model.
     *
     * Converts timestamps from millis to [Instant] and determines active state
     * based on whether endTime is null.
     */
    private fun RunSessionEntity.toDomain() = RunSession(
        id = id,
        startTime = Instant.ofEpochMilli(startTimeMillis),
        endTime = endTimeMillis?.let { Instant.ofEpochMilli(it) },
        distance = distanceMeters,
        duration = durationMillis,
        averageCadence = averageCadence,
        maxCadence = maxCadence,
        minCadence = minCadence,
        caloriesBurned = caloriesBurned,
        trackIds = trackIds,
        isActive = endTimeMillis == null
    )
    
    /**
     * Maps a domain model to a database entity.
     *
     * Converts [Instant] timestamps to millis for database storage.
     */
    private fun RunSession.toEntity() = RunSessionEntity(
        id = id,
        startTimeMillis = startTime.toEpochMilli(),
        endTimeMillis = endTime?.toEpochMilli(),
        distanceMeters = distance,
        durationMillis = duration,
        averageCadence = averageCadence,
        maxCadence = maxCadence,
        minCadence = minCadence,
        caloriesBurned = caloriesBurned,
        trackIds = trackIds
    )
}
