package com.bpmrun.feature.running.domain.usecase

import com.bpmrun.core.audio.AudioEngine
import com.bpmrun.core.common.result.Result
import com.bpmrun.core.sensors.cadence.CadenceDetector
import com.bpmrun.feature.running.domain.model.RunSession
import com.bpmrun.feature.running.domain.repository.RunRepository
import javax.inject.Inject

/**
 * Use case for starting a run session
 */
class StartRunUseCase @Inject constructor(
    private val runRepository: RunRepository,
    private val cadenceDetector: CadenceDetector,
    private val audioEngine: AudioEngine
) {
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
