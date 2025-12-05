package com.bpmrun.feature.running.presentation

import android.app.Application
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bpmrun.core.audio.AudioEngine
import com.bpmrun.core.sensors.cadence.CadenceDetector
import com.bpmrun.feature.running.domain.model.SessionSummary
import com.bpmrun.feature.running.domain.usecase.StartRunUseCase
import com.bpmrun.feature.running.domain.usecase.StopRunUseCase
import com.bpmrun.feature.running.service.RunningService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

/**
 * ViewModel for the running session screen.
 *
 * Manages the state of an active running session, including:
 * - Starting/stopping/pausing run sessions
 * - Real-time cadence monitoring from sensors
 * - Music playback with tempo synchronization
 * - Duration timer with pause support
 *
 * Uses smooth tempo transitions via exponential smoothing to avoid
 * jarring audio changes when cadence fluctuates.
 *
 * @property application Application context for starting foreground service.
 * @property startRunUseCase Use case for creating new run sessions.
 * @property stopRunUseCase Use case for ending run sessions with summary data.
 * @property cadenceDetector Sensor interface for step cadence detection.
 * @property audioEngine Audio interface for music playback with tempo control.
 *
 * @see RunningScreenState
 * @see RunningService
 */
@HiltViewModel
class RunningViewModel @Inject constructor(
    private val application: Application,
    private val startRunUseCase: StartRunUseCase,
    private val stopRunUseCase: StopRunUseCase,
    private val cadenceDetector: CadenceDetector,
    private val audioEngine: AudioEngine,
    private val locationTracker: com.bpmrun.core.sensors.location.LocationTracker
) : ViewModel() {
    
    private val _state = MutableStateFlow(RunningScreenState())
    val state: StateFlow<RunningScreenState> = _state.asStateFlow()
    
    private var currentSessionId: String? = null
    private var pausedDuration: Long = 0 // Track total paused time
    private var targetTempo: Float = 1.0f // Target tempo to smoothly transition to
    private var currentSmoothedTempo: Float = 1.0f // Current smoothed tempo value
    
    // Configuration for tempo matching
    private val minTempo = 0.5f // Minimum tempo (50% speed) TODO: make configurable
    private val maxTempo = 1.2f // Maximum tempo (120% speed) TODO: make configurable
    private val defaultTempoWhenStopped = 0.5f // Tempo when cadence = 0 (50% speed)
    
    init {
        observeCadence()
        observeAudioPlayback()
        observeAudioPosition()
        observeLocation()
        startTimer()
        startTempoSmoother()
    }
    
    private fun observeCadence() {
        cadenceDetector.getCadenceFlow()
            .onEach { cadenceData ->
                _state.update { currentState ->
                    currentState.copy(
                        cadence = cadenceData.cadence,
                        stepCount = cadenceData.stepCount,
                        maxCadence = maxOf(currentState.maxCadence, cadenceData.cadence)
                    )
                }
                
                // Automatically sync music tempo to cadence if running
                if (_state.value.isRunning && !_state.value.isPaused) {
                    if (cadenceData.cadence > 0) {
                        syncMusicToCadence(cadenceData.cadence)
                    } else {
                        // When stopped/walking slowly, drop to minimum tempo instead of full speed
                        if (_state.value.isTempoMatchEnabled) {
                            targetTempo = defaultTempoWhenStopped
                        }
                    }
                }
            }
            .launchIn(viewModelScope)
    }
    
    private fun observeLocation() {
        Log.d("RunningViewModel", "observeLocation() - Setting up location flow collection")
        
        locationTracker.getLocationFlow()
            .catch { exception ->
                Log.e("RunningViewModel", "Location flow error: ${exception.message}", exception)
                Log.e("RunningViewModel", "Exception stack trace:", exception)
            }
            .onEach { locationData ->
                Log.d("RunningViewModel", "Location flow onEach - Received location data")
                
                // Get the LocationTrackerImpl instance to access distance/pace methods
                val tracker = locationTracker as? com.bpmrun.core.sensors.location.LocationTrackerImpl
                
                val distance = tracker?.getTotalDistance() ?: 0.0
                val pace = tracker?.getCurrentPace(_state.value.duration) ?: 0.0
                
                _state.update { currentState ->
                    currentState.copy(
                        distance = distance,
                        pace = pace,
                        latitude = locationData.latitude,
                        longitude = locationData.longitude,
                        locationAccuracy = locationData.accuracy
                    )
                }
                
                Log.d("RunningViewModel", "Location update - distance: ${distance}m, pace: ${pace} min/km, lat: ${locationData.latitude}, lng: ${locationData.longitude}")
            }
            .launchIn(viewModelScope)
        
        Log.d("RunningViewModel", "observeLocation() - Flow collection launched")
    }
    
    private fun observeAudioPlayback() {
        audioEngine.getPlaybackState()
            .onEach { playbackState ->
                _state.update { 
                    it.copy(
                        currentTrack = when (playbackState) {
                            is com.bpmrun.core.audio.PlaybackState.Playing -> playbackState.track.title
                            is com.bpmrun.core.audio.PlaybackState.Paused -> playbackState.track.title
                            else -> null
                        },
                        trackDuration = when (playbackState) {
                            is com.bpmrun.core.audio.PlaybackState.Playing -> playbackState.track.duration
                            is com.bpmrun.core.audio.PlaybackState.Paused -> playbackState.track.duration
                            else -> 0L
                        },
                        isPlaying = playbackState is com.bpmrun.core.audio.PlaybackState.Playing,
                        currentTempo = when (playbackState) {
                            is com.bpmrun.core.audio.PlaybackState.Playing -> playbackState.tempo
                            else -> it.currentTempo // Keep current tempo when not playing
                        }
                    )
                }
            }
            .launchIn(viewModelScope)
    }
    
    /**
     * Continuously poll audio position while playing
     * This is necessary because tempo can vary, making timer-based tracking inaccurate
     */
    private fun observeAudioPosition() {
        viewModelScope.launch {
            while (true) {
                delay(500) // Poll twice per second for smooth progress
                
                if (_state.value.isPlaying) {
                    val position = audioEngine.getCurrentPosition()
                    _state.update { it.copy(trackPosition = position) }
                }
            }
        }
    }
    
    /**
     * Smoothly interpolate tempo changes to avoid jarring transitions
     * Updates at 100ms intervals with exponential smoothing
     */
    private fun startTempoSmoother() {
        viewModelScope.launch {
            while (true) {
                delay(100) // Update 10 times per second for smooth transitions
                
                if (_state.value.isTempoMatchEnabled) {
                    // Exponential smoothing: gradually approach target tempo
                    val alpha = 0.15f // Smoothing factor (lower = smoother but slower)
                    val diff = targetTempo - currentSmoothedTempo
                    
                    // Only update if there's a meaningful difference (avoid unnecessary updates)
                    if (kotlin.math.abs(diff) > 0.001f) {
                        currentSmoothedTempo += diff * alpha
                        audioEngine.setTempo(currentSmoothedTempo)
                        _state.update { it.copy(currentTempo = currentSmoothedTempo) }
                    }
                }
            }
        }
    }
    
    /**
     * Timer that updates duration every second while running
     */
    private fun startTimer() {
        viewModelScope.launch {
            while (true) {
                delay(1000) // Update every second
                
                val currentState = _state.value
                if (currentState.isRunning && !currentState.isPaused && currentState.sessionStartTime > 0) {
                    val elapsedMillis = System.currentTimeMillis() - currentState.sessionStartTime - pausedDuration
                    
                    Log.d("RunningViewModel", "Timer update - elapsed: ${elapsedMillis / 1000} seconds, isRunning: ${currentState.isRunning}, isPaused: ${currentState.isPaused}")
                    
                    // Store duration in MILLISECONDS (toDurationString expects milliseconds)
                    _state.update { it.copy(duration = elapsedMillis) }
                }
            }
        }
    }
    
    /**
     * Sync music tempo to running cadence
     * Formula: tempo multiplier = cadence / track BPM
     */
    private fun syncMusicToCadence(cadence: Int) {
        // Only sync if tempo matching is enabled
        if (!_state.value.isTempoMatchEnabled) return
        
        val trackBpm = _state.value.trackBpm ?: return
        if (trackBpm == 0) return
        
        // Calculate tempo multiplier to match cadence
        val tempoMultiplier = cadence.toFloat() / trackBpm.toFloat()
        
        // Apply with constraints (min to max tempo)
        val constrainedTempo = tempoMultiplier.coerceIn(minTempo, maxTempo)
        
        // Set as target - the smoother will gradually transition to it
        targetTempo = constrainedTempo
    }
    
    fun toggleTempoMatch() {
        val newValue = !_state.value.isTempoMatchEnabled
        
        Log.d("RunningViewModel", "Toggle tempo match: $newValue, current cadence: ${_state.value.cadence}")
        
        _state.update { it.copy(isTempoMatchEnabled = newValue) }
        
        if (newValue) {
            // Enabling tempo match
            if (_state.value.cadence > 0) {
                // If running, sync to current cadence
                syncMusicToCadence(_state.value.cadence)
            } else {
                // If stopped (cadence = 0), set to minimum tempo
                targetTempo = defaultTempoWhenStopped
                currentSmoothedTempo = defaultTempoWhenStopped
                audioEngine.setTempo(defaultTempoWhenStopped)
                
                Log.d("RunningViewModel", "Setting tempo to default (stopped): $defaultTempoWhenStopped")
                
                _state.update { it.copy(currentTempo = defaultTempoWhenStopped) }
            }
        } else {
            // Disabling tempo match - reset to normal speed
            targetTempo = 1.0f
            currentSmoothedTempo = 1.0f
            audioEngine.setTempo(1.0f)
            
            Log.d("RunningViewModel", "Resetting tempo to normal: 1.0")
            
            _state.update { it.copy(currentTempo = 1.0f) }
        }
        
        Log.d("RunningViewModel", "After toggle - currentTempo in state: ${_state.value.currentTempo}")
    }
    
    fun playPauseMusic() {
        if (_state.value.isPlaying) {
            audioEngine.pause()
        } else {
            audioEngine.play()
        }
    }
    
    fun skipToNext() {
        // TODO: Implement playlist functionality
        // For now, just restart the current track
        audioEngine.seekTo(0)
    }
    
    fun skipToPrevious() {
        // If more than 3 seconds in, restart current track
        // Otherwise go to previous track (TODO: implement playlist)
        if (_state.value.trackPosition > 3000) {
            audioEngine.seekTo(0)
        } else {
            // TODO: Previous track in playlist
            audioEngine.seekTo(0)
        }
    }
    
    fun startRun() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            
            Log.d("RunningViewModel", "Starting run...")
            
            // Check if location services are available
            if (!locationTracker.isAvailable()) {
                Log.w("RunningViewModel", "Location services not available")
                // TODO: Show user message about GPS being unavailable
            }
            
            // Start location tracking
            locationTracker.startTracking()
            
            // Start foreground service for background operation
            RunningService.startService(application)
            
            startRunUseCase().let { result ->
                when (result) {
                    is com.bpmrun.core.common.result.Result.Success -> {
                        currentSessionId = result.data.id
                        val startTime = result.data.startTime.toEpochMilli()
                        
                        Log.d("RunningViewModel", "Run started - sessionId: ${result.data.id}, startTime: $startTime")
                        
                        _state.update {
                            it.copy(
                                isLoading = false,
                                isRunning = true,
                                sessionStartTime = startTime
                            )
                        }
                    }
                    is com.bpmrun.core.common.result.Result.Error -> {
                        _state.update { it.copy(isLoading = false) }
                        // Stop service and tracking if start failed
                        locationTracker.stopTracking()
                        RunningService.stopService(application)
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
            
            // Reset location tracking (completely stop, not just pause)
            (locationTracker as? com.bpmrun.core.sensors.location.LocationTrackerImpl)?.reset()
            
            // Stop foreground service
            RunningService.stopService(application)
            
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
                        _state.update { it.copy(
                            isLoading = false,
                            isRunning = false,
                            sessionStartTime = 0
                        )}
                        // Reset paused duration for next run
                        pausedDuration = 0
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
        val wasPaused = _state.value.isPaused
        _state.update { it.copy(isPaused = !it.isPaused) }
        
        if (_state.value.isPaused) {
            // Record pause start time
            _state.update { it.copy(pauseStartTime = System.currentTimeMillis()) }
            locationTracker.stopTracking() // Stop tracking distance while paused
            RunningService.pauseService(application)
        } else {
            // Add to total paused duration
            val pauseStart = _state.value.pauseStartTime
            if (pauseStart > 0) {
                pausedDuration += System.currentTimeMillis() - pauseStart
                _state.update { it.copy(pauseStartTime = 0) }
            }
            locationTracker.startTracking() // Resume tracking distance
            RunningService.resumeService(application)
        }
    }
    
    fun loadMusic(uri: android.net.Uri) {
        viewModelScope.launch {
            Log.d("RunningViewModel", "Loading music from URI: $uri")
            
            val result = audioEngine.loadTrack(uri)
            
            Log.d("RunningViewModel", "Load result: $result")
            
            when (result) {
                is com.bpmrun.core.common.result.Result.Success -> {
                    Log.d("RunningViewModel", "Successfully loaded track: ${result.data.title}, BPM: ${result.data.bpm}")
                    _state.update { it.copy(
                        currentTrack = result.data.title,
                        // TODO: Implement BPM detection in AudioEngineImpl
                        trackBpm = result.data.bpm ?: 120 // Default to 120 BPM if unknown
                    )}
                    
                    // Start playing the track if running
                    if (_state.value.isRunning) {
                        audioEngine.play()
                    }
                }
                is com.bpmrun.core.common.result.Result.Error -> {
                    Log.e("RunningViewModel", "Failed to load track: ${result.exception.message}")
                }
                else -> {
                    Log.w("RunningViewModel", "Unexpected result type")
                }
            }
        }
    }
    
    override fun onCleared() {
        super.onCleared()
        // Flow collections in viewModelScope are automatically cancelled here
        // Service continues independently - it manages sensor/audio lifecycle
        // This ensures UI can be destroyed without stopping an active run
    }
}

/**
 * UI state for the running screen.
 *
 * Immutable state class following the single-state-holder pattern.
 * Updated via `_state.update { it.copy(...) }` in the ViewModel.
 *
 * @property isLoading Whether an async operation is in progress.
 * @property isRunning Whether a run session is currently active.
 * @property isPaused Whether the active run is paused.
 * @property cadence Current step cadence in steps per minute.
 * @property stepCount Total steps counted in this session.
 * @property maxCadence Maximum cadence reached during this session.
 * @property distance Distance covered in meters.
 * @property duration Session duration in milliseconds.
 * @property pace Current pace (time per distance unit).
 * @property caloriesBurned Estimated calories burned.
 * @property sessionStartTime Unix timestamp when session started.
 * @property pauseStartTime Unix timestamp when pause started (0 if not paused).
 * @property currentTrack Title of currently loaded track, or null.
 * @property trackBpm BPM of current track for tempo sync calculation.
 * @property currentTempo Current playback tempo multiplier (1.0 = normal).
 * @property trackPosition Current playback position in milliseconds.
 * @property trackDuration Total track duration in milliseconds.
 * @property isTempoMatchEnabled Whether tempo automatically syncs to cadence.
 * @property isPlaying Whether music is currently playing.
 */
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
    val sessionStartTime: Long = 0,
    val pauseStartTime: Long = 0, // Track when pause started
    val currentTrack: String? = null,
    val trackBpm: Int? = null,
    val currentTempo: Float = 1.0f,
    val trackPosition: Long = 0L, // Current position in track (milliseconds)
    val trackDuration: Long = 0L, // Total track duration (milliseconds)
    val isTempoMatchEnabled: Boolean = true, // Whether to match tempo to cadence
    val isPlaying: Boolean = false, // Whether music is currently playing
    val latitude: Double? = null, // Current latitude
    val longitude: Double? = null, // Current longitude
    val locationAccuracy: Float? = null // Location accuracy in meters
)
