package com.bpmrun.feature.running.domain.usecase

import com.bpmrun.core.audio.AudioEngine
import com.bpmrun.core.common.result.Result
import com.bpmrun.core.sensors.cadence.CadenceDetector
import com.bpmrun.feature.running.domain.model.RunSession
import com.bpmrun.feature.running.domain.model.SessionSummary
import com.bpmrun.feature.running.domain.repository.RunRepository
import javax.inject.Inject

/**
 * Use case for stopping a run session
 */
class StopRunUseCase @Inject constructor(
    private val runRepository: RunRepository,
    private val cadenceDetector: CadenceDetector,
    private val audioEngine: AudioEngine
) {
    suspend operator fun invoke(sessionId: String, summary: SessionSummary): Result<RunSession> {
        return try {
            // Stop sensors
            cadenceDetector.stopDetection()
            
            // Stop audio
            audioEngine.stop()
            
            // Save session
            runRepository.endSession(sessionId, summary)
            
            // Get final session data
            runRepository.getSessionById(sessionId)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
}
