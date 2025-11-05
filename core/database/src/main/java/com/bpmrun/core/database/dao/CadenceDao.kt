package com.bpmrun.core.database.dao

import androidx.room.*
import com.bpmrun.core.database.entity.CadencePointEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CadenceDao {
    
    @Query("SELECT * FROM cadence_points WHERE sessionId = :sessionId ORDER BY timestampMillis ASC")
    fun getPointsForSession(sessionId: String): Flow<List<CadencePointEntity>>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(point: CadencePointEntity)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(points: List<CadencePointEntity>)
    
    @Query("DELETE FROM cadence_points WHERE sessionId = :sessionId")
    suspend fun deleteBySessionId(sessionId: String)
}
