package com.bpmrun.feature.history.data.repository

import com.bpmrun.core.common.result.Result
import com.bpmrun.core.database.dao.RunDao
import com.bpmrun.core.database.entity.RunSessionEntity
import com.bpmrun.feature.history.domain.model.HistoricalRun
import com.bpmrun.feature.history.domain.repository.HistoryRepository
import com.bpmrun.feature.history.domain.model.RunStatistics
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementation of [HistoryRepository] using Room database.
 *
 * Queries run sessions from the database and maps them to domain models.
 * Filters out incomplete sessions (those without end times).
 *
 * @property runDao DAO for accessing run session data.
 *
 * @see HistoryRepository
 * @see HistoricalRun
 */
@Singleton
class HistoryRepositoryImpl @Inject constructor(
    private val runDao: RunDao
) : HistoryRepository {
    
    override fun getAllRuns(): Flow<List<HistoricalRun>> {
        return runDao.getAllSessions().map { entities ->
            entities
                .filter { it.endTimeMillis != null }
                .map { it.toDomain() }
        }
    }
    
    override suspend fun getRunsInRange(start: Instant, end: Instant): Result<List<HistoricalRun>> {
        return try {
            val runs = runDao.getSessionsInRange(
                start.toEpochMilli(),
                end.toEpochMilli()
            ).filter { it.endTimeMillis != null }
             .map { it.toDomain() }
            
            Result.Success(runs)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    override suspend fun getRunById(id: String): Result<HistoricalRun> {
        return try {
            val entity = runDao.getSessionById(id)
            if (entity != null && entity.endTimeMillis != null) {
                Result.Success(entity.toDomain())
            } else {
                Result.Error(Exception("Run not found"))
            }
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    override suspend fun getAllTimeStatistics(): Result<RunStatistics> {
        return try {
            val allSessions = runDao.getSessionsAfter(0)
                .filter { it.endTimeMillis != null }
            
            val stats = calculateStatistics(allSessions)
            Result.Success(stats)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    override fun getAllTimeStatisticsFlow(): Flow<RunStatistics> {
        return runDao.getSessionsAfterFlow(0).map { entities ->
            val completedSessions = entities.filter { it.endTimeMillis != null }
            calculateStatistics(completedSessions)
        }
    }
    
    override suspend fun getStatisticsInRange(start: Instant, end: Instant): Result<RunStatistics> {
        return try {
            val sessions = runDao.getSessionsInRange(
                start.toEpochMilli(),
                end.toEpochMilli()
            ).filter { it.endTimeMillis != null }
            
            val stats = calculateStatistics(sessions)
            Result.Success(stats)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    override suspend fun deleteRun(id: String): Result<Unit> {
        return try {
            runDao.deleteById(id)
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    /**
     * Calculates aggregate statistics from a list of sessions.
     *
     * @param sessions The sessions to aggregate.
     * @return [RunStatistics] with computed totals and averages.
     */
    private fun calculateStatistics(sessions: List<RunSessionEntity>): RunStatistics {
        if (sessions.isEmpty()) {
            return RunStatistics(
                totalRuns = 0,
                totalDistance = 0.0,
                totalDuration = 0,
                averageCadence = 0.0,
                totalCalories = 0.0,
                averagePace = 0.0
            )
        }
        
        val totalDistance = sessions.sumOf { it.distanceMeters } / 1000.0 // Convert to km
        val totalDuration = sessions.sumOf { it.durationMillis }
        val avgCadence = sessions.map { it.averageCadence }.average()
        val totalCalories = sessions.sumOf { it.caloriesBurned }
        
        // Calculate average pace (min/km)
        val avgPace = if (totalDistance > 0) {
            (totalDuration / 60000.0) / totalDistance
        } else {
            0.0
        }
        
        return RunStatistics(
            totalRuns = sessions.size,
            totalDistance = totalDistance,
            totalDuration = totalDuration,
            averageCadence = avgCadence,
            totalCalories = totalCalories,
            averagePace = avgPace
        )
    }
    
    /**
     * Maps a database entity to the domain model.
     *
     * Calculates average pace from distance and duration.
     * 
     * @param entity The [RunSessionEntity] to map.
     * @return The corresponding [HistoricalRun].
     */
    private fun RunSessionEntity.toDomain(): HistoricalRun {
        val pace = if (distanceMeters > 0) {
            (durationMillis / 60000.0) / (distanceMeters / 1000.0)
        } else {
            0.0
        }
        
        return HistoricalRun(
            id = id,
            startTime = Instant.ofEpochMilli(startTimeMillis),
            endTime = endTimeMillis?.let { Instant.ofEpochMilli(it) },
            distance = distanceMeters,
            duration = durationMillis,
            averageCadence = averageCadence,
            maxCadence = maxCadence,
            caloriesBurned = caloriesBurned,
            averagePace = pace
        )
    }
}
