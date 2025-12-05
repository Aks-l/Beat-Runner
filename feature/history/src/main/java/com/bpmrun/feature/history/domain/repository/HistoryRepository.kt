package com.bpmrun.feature.history.domain.repository

import com.bpmrun.core.common.result.Result
import com.bpmrun.feature.history.domain.model.HistoricalRun
import com.bpmrun.feature.history.domain.model.RunStatistics
import kotlinx.coroutines.flow.Flow
import java.time.Instant

/**
 * Repository interface for accessing run history.
 *
 * Provides methods for querying historical runs and aggregating statistics.
 * Only returns completed runs (those with an end time).
 *
 * @see HistoryRepositoryImpl
 * @see HistoricalRun
 * @see RunStatistics
 */
interface HistoryRepository {

    /**
     * Gets all completed historical runs.
     *
     * @return Flow emitting runs ordered by date, updating on changes.
     */
    fun getAllRuns(): Flow<List<HistoricalRun>>

    /**
     * Gets runs within a specific time range.
     *
     * @param start Start of the time range (inclusive).
     * @param end End of the time range (inclusive).
     * @return [Result.Success] with matching runs, or [Result.Error] on failure.
     */
    suspend fun getRunsInRange(start: Instant, end: Instant): Result<List<HistoricalRun>>

    /**
     * Gets a specific run by ID.
     *
     * @param id The run session ID.
     * @return [Result.Success] with the run, or [Result.Error] if not found.
     */
    suspend fun getRunById(id: String): Result<HistoricalRun>

    /**
     * Calculates all-time aggregate statistics.
     *
     * @return [Result.Success] with aggregated stats across all runs.
     */
    suspend fun getAllTimeStatistics(): Result<RunStatistics>

    /**
     * Gets all-time aggregate statistics as a Flow.
     *
     * Automatically recalculates and emits new statistics whenever runs change.
     *
     * @return Flow emitting updated statistics on any database change.
     */
    fun getAllTimeStatisticsFlow(): Flow<RunStatistics>

    /**
     * Calculates statistics for a specific time range.
     *
     * @param start Start of the time range (inclusive).
     * @param end End of the time range (inclusive).
     * @return [Result.Success] with aggregated stats for the period.
     */
    suspend fun getStatisticsInRange(start: Instant, end: Instant): Result<RunStatistics>

    /**
     * Deletes a run from history.
     *
     * @param id The run session ID to delete.
     * @return [Result.Success] on success, [Result.Error] on failure.
     */
    suspend fun deleteRun(id: String): Result<Unit>
}
