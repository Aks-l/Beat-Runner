package com.bpmrun.feature.running.domain.usecase

import com.bpmrun.core.audio.AudioEngine
import com.bpmrun.core.common.result.Result
import com.bpmrun.core.sensors.cadence.CadenceDetector
import com.bpmrun.feature.running.domain.model.RunSession
import com.bpmrun.feature.running.domain.model.SessionSummary
import com.bpmrun.feature.running.domain.repository.RunRepository
import javax.inject.Inject

/**
 * Use case for stopping an active run session.
 *
 * Coordinates the cleanup of a running session:
 * 1. Stops cadence detection sensors
 * 2. Stops music playback
 * 3. Saves final session summary to database
 *
 * @property runRepository Repository for session persistence.
 * @property cadenceDetector Sensor interface for step detection.
 * @property audioEngine Audio interface for music playback.
 *
 * @see StartRunUseCase
 * @see SessionSummary
 */
class StopRunUseCase @Inject constructor(
    private val runRepository: RunRepository,
    private val cadenceDetector: CadenceDetector,
    private val audioEngine: AudioEngine
) {

    /**
     * Stops a run session and saves the summary data.
     *
     * @param sessionId The ID of the session to stop.
     * @param summary Final metrics from the run (distance, duration, cadence, etc.).
     * @return [Result.Success] with the final [RunSession] data, or
     *         [Result.Error] if persistence fails.
     */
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
