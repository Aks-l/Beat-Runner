package com.bpmrun.feature.running.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bpmrun.core.audio.AudioEngine
import com.bpmrun.core.sensors.cadence.CadenceDetector
import com.bpmrun.feature.running.domain.model.SessionSummary
import com.bpmrun.feature.running.domain.usecase.StartRunUseCase
import com.bpmrun.feature.running.domain.usecase.StopRunUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RunningViewModel @Inject constructor(
    private val startRunUseCase: StartRunUseCase,
    private val stopRunUseCase: StopRunUseCase,
    private val cadenceDetector: CadenceDetector,
    private val audioEngine: AudioEngine
) : ViewModel() {
    
    private val _state = MutableStateFlow(RunningScreenState())
    val state: StateFlow<RunningScreenState> = _state.asStateFlow()
    
    private var currentSessionId: String? = null
    
    init {
        observeCadence()
    }
    
    private fun observeCadence() {
        cadenceDetector.getCadenceFlow()
            .onEach { cadenceData ->
                _state.update { it.copy(
                    cadence = cadenceData.cadence,
                    stepCount = cadenceData.stepCount
                )}
            }
            .launchIn(viewModelScope)
    }
    
    fun startRun() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            
            startRunUseCase().let { result ->
                when (result) {
                    is com.bpmrun.core.common.result.Result.Success -> {
                        currentSessionId = result.data.id
                        _state.update {
                            it.copy(
                                isLoading = false,
                                isRunning = true,
                                sessionStartTime = result.data.startTime.toEpochMilli()
                            )
                        }
                    }
                    is com.bpmrun.core.common.result.Result.Error -> {
                        _state.update { it.copy(isLoading = false) }
                    }
                    else -> {}
                }
            }
        }
    }
    
    fun stopRun() {
        viewModelScope.launch {
            val sessionId = currentSessionId ?: return@launch
            _state.update { it.copy(isLoading = true) }
            
            val summary = SessionSummary(
                finalDistance = _state.value.distance,
                finalDuration = _state.value.duration,
                averageCadence = _state.value.cadence,
                maxCadence = _state.value.maxCadence,
                caloriesBurned = _state.value.caloriesBurned
            )
            
            stopRunUseCase(sessionId, summary).let { result ->
                when (result) {
                    is com.bpmrun.core.common.result.Result.Success -> {
                        _state.update { it.copy(isLoading = false, isRunning = false) }
                    }
                    is com.bpmrun.core.common.result.Result.Error -> {
                        _state.update { it.copy(isLoading = false) }
                    }
                    else -> {}
                }
            }
        }
    }
    
    fun pauseRun() {
        _state.update { it.copy(isPaused = !it.isPaused) }
        if (_state.value.isPaused) {
            audioEngine.pause()
        } else {
            audioEngine.play()
        }
    }
    
    override fun onCleared() {
        super.onCleared()
        cadenceDetector.stopDetection()
    }
}

data class RunningScreenState(
    val isLoading: Boolean = false,
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val cadence: Int = 0,
    val stepCount: Int = 0,
    val maxCadence: Int = 0,
    val distance: Double = 0.0,
    val duration: Long = 0,
    val pace: Double = 0.0,
    val caloriesBurned: Int = 0,
    val sessionStartTime: Long = 0
)
