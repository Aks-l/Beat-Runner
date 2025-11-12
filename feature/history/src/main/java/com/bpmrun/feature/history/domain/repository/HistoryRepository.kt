package com.bpmrun.feature.history.domain.repository

import com.bpmrun.core.common.result.Result
import com.bpmrun.feature.history.domain.model.HistoricalRun
import com.bpmrun.feature.history.domain.model.RunStatistics
import kotlinx.coroutines.flow.Flow
import java.time.Instant

/**
 * Repository for accessing run history
 */
interface HistoryRepository {
    /**
     * Get all historical runs
     */
    fun getAllRuns(): Flow<List<HistoricalRun>>
    
    /**
     * Get runs within a time range
     */
    suspend fun getRunsInRange(start: Instant, end: Instant): Result<List<HistoricalRun>>
    
    /**
     * Get a specific run by ID
     */
    suspend fun getRunById(id: String): Result<HistoricalRun>
    
    /**
     * Get statistics for all time
     */
    suspend fun getAllTimeStatistics(): Result<RunStatistics>
    
    /**
     * Get statistics for a specific time range
     */
    suspend fun getStatisticsInRange(start: Instant, end: Instant): Result<RunStatistics>
    
    /**
     * Delete a run by ID
     */
    suspend fun deleteRun(id: String): Result<Unit>
}
