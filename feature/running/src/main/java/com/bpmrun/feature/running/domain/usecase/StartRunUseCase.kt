package com.bpmrun.feature.running.domain.usecase

import com.bpmrun.core.audio.AudioEngine
import com.bpmrun.core.common.result.Result
import com.bpmrun.core.sensors.cadence.CadenceDetector
import com.bpmrun.feature.running.domain.model.RunSession
import com.bpmrun.feature.running.domain.repository.RunRepository
import javax.inject.Inject

/**
 * Use case for starting a new run session.
 *
 * Coordinates the initialization of a running session:
 * 1. Creates a new session in the database
 * 2. Starts cadence detection sensors
 * 3. Begins music playback if a track is loaded
 *
 * This follows the single-responsibility principle - the ViewModel
 * delegates session startup logic to this use case.
 *
 * @property runRepository Repository for session persistence.
 * @property cadenceDetector Sensor interface for step detection.
 * @property audioEngine Audio interface for music playback.
 *
 * @see StopRunUseCase
 * @see RunSession
 */
class StartRunUseCase @Inject constructor(
    private val runRepository: RunRepository,
    private val cadenceDetector: CadenceDetector,
    private val audioEngine: AudioEngine
) {

    /**
     * Starts a new run session.
     *
     * @return [Result.Success] with the created [RunSession], or
     *         [Result.Error] if session creation or sensor start fails.
     */
    suspend operator fun invoke(): Result<RunSession> {
        return try {
            // Create session
            val sessionResult = runRepository.createSession()
            if (sessionResult is Result.Error) {
                return sessionResult
            }
            
            val session = (sessionResult as Result.Success).data
            
            // Start sensors
            cadenceDetector.startDetection()
            
            // Start music playback if available
            audioEngine.play()
            
            Result.Success(session)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
}
