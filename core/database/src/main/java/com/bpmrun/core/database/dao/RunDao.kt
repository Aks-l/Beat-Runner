package com.bpmrun.core.database.dao

import androidx.room.*
import com.bpmrun.core.database.entity.RunSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RunDao {
    
    @Query("SELECT * FROM run_sessions ORDER BY startTimeMillis DESC")
    fun getAllSessions(): Flow<List<RunSessionEntity>>
    
    @Query("SELECT * FROM run_sessions WHERE id = :id")
    suspend fun getSessionById(id: String): RunSessionEntity?
    
    @Query("SELECT * FROM run_sessions WHERE endTimeMillis IS NULL LIMIT 1")
    suspend fun getActiveSession(): RunSessionEntity?
    
    @Query("SELECT * FROM run_sessions WHERE startTimeMillis >= :startTime AND startTimeMillis <= :endTime ORDER BY startTimeMillis DESC")
    suspend fun getSessionsInRange(startTime: Long, endTime: Long): List<RunSessionEntity>
    
    @Query("SELECT * FROM run_sessions WHERE startTimeMillis >= :startTime ORDER BY startTimeMillis DESC")
    suspend fun getSessionsAfter(startTime: Long): List<RunSessionEntity>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: RunSessionEntity)
    
    @Update
    suspend fun update(session: RunSessionEntity)
    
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
    
    @Query("DELETE FROM run_sessions WHERE id = :id")
    suspend fun deleteById(id: String)
}
