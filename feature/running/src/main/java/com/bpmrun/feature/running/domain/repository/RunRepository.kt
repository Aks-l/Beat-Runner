package com.bpmrun.feature.running.domain.repository

import com.bpmrun.core.common.result.Result
import com.bpmrun.feature.running.domain.model.RunSession
import com.bpmrun.feature.running.domain.model.SessionSummary
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for run session management
 */
interface RunRepository {
    suspend fun createSession(): Result<RunSession>
    suspend fun updateSession(session: RunSession): Result<Unit>
    suspend fun endSession(sessionId: String, finalData: SessionSummary): Result<Unit>
    suspend fun getActiveSession(): RunSession?
    suspend fun getSessionById(id: String): Result<RunSession>
    fun getAllSessions(): Flow<List<RunSession>>
}
