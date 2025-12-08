package com.bpmrun.feature.running.presentation

import android.app.Application
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bpmrun.core.audio.AudioEngine
import com.bpmrun.core.common.constants.Constants
import com.bpmrun.core.sensors.cadence.CadenceDetector
import com.bpmrun.core.ui.components.TempoMode
import com.bpmrun.feature.running.domain.model.SessionSummary
import com.bpmrun.feature.running.domain.usecase.StartRunUseCase
import com.bpmrun.feature.running.domain.usecase.StopRunUseCase
import com.bpmrun.feature.running.service.RunningService
import com.bpmrun.core.common.util.calculateCalories
import com.bpmrun.feature.settings.data.SettingsRepository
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
    private val locationTracker: com.bpmrun.core.sensors.location.LocationTracker,
    private val settingsRepository: SettingsRepository
) : ViewModel() {
    
    private val _state = MutableStateFlow(RunningScreenState())
    val state: StateFlow<RunningScreenState> = _state.asStateFlow()
    
    private var currentSessionId: String? = null
    private var pausedDuration: Long = 0 // Track total paused time
    private var targetTempo: Float = 1.0f // Target tempo to smoothly transition to
    private var currentSmoothedTempo: Float = 1.0f // Current smoothed tempo value
    private var lastDistance: Double = 0.0 // Track last distance to detect movement
    private var lastCalorieUpdateTime: Long = 0L // Track when we last updated calories
    private var smoothedPace: Double = 0.0 // Smoothed pace for stable calorie calculation
    
    // Configuration for tempo matching - uses global constants
    private val minTempo = Constants.MIN_TEMPO_MULTIPLIER
    private val maxTempo = Constants.MAX_TEMPO_MULTIPLIER
    private val minCadenceForTempoSync = 40 // Don't adjust tempo below this cadence
    
    init {
        loadUserSettings()
        observeCadence()
        observeAudioPlayback()
        observeAudioPosition()
        observeLocation()
        startTimer()
        startTempoSmoother()
        startPaceUpdater()
        startCalorieUpdater()
    }
    
    /**
     * Loads user settings and applies them to the initial state.
     */
    private fun loadUserSettings() {
        viewModelScope.launch {
            settingsRepository.settingsFlow.first().let { settings ->
                _state.update { state ->
                    state.copy(
                        targetBpm = settings.defaultTargetBpm,
                        isTempoMatchEnabled = settings.tempoMatchEnabledByDefault,
                        keepScreenOn = settings.keepScreenOn
                    )
                }
            }
        }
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

                // If running and in Auto mode with tempo match enabled, sync music tempo to cadence
                if (_state.value.isRunning && !_state.value.isPaused && 
                    _state.value.tempoMode == TempoMode.AUTO &&
                    _state.value.isTempoMatchEnabled && cadenceData.cadence >= minCadenceForTempoSync) {
                    syncMusicToCadence(cadenceData.cadence)
                }
            }
            .launchIn(viewModelScope)
    }
    
    /** Job for location observation, can be cancelled and restarted */
    private var locationJob: kotlinx.coroutines.Job? = null
    
    /**
     * Called when location permissions are granted to clear error and restart location tracking.
     */
    fun onLocationPermissionGranted() {
        Log.d("RunningViewModel", "onLocationPermissionGranted() - Clearing error and restarting location tracking")
        _state.update { it.copy(errorMessage = null) }
        locationJob?.cancel()
        observeLocation()
    }
    
    private fun observeLocation() {
        Log.d("RunningViewModel", "observeLocation() - Setting up location flow collection")
        
        locationJob = locationTracker.getLocationFlow()
            .catch { exception ->
                Log.e("RunningViewModel", "Location flow error: ${exception.message}", exception)
                
                when (exception) {
                    is SecurityException -> {
                        Log.e("RunningViewModel", "Location permission not granted")
                        _state.update { it.copy(
                            errorMessage = "Location permission required. Please enable in Settings."
                        )}
                    }
                    else -> {
                        Log.e("RunningViewModel", "Location tracking error: ${exception.message}")
                        _state.update { it.copy(
                            errorMessage = "Location tracking unavailable"
                        )}
                    }
                }
            }
            .onEach { locationData ->
                Log.d("RunningViewModel", "Location flow onEach - Received location data")
                
                // Clear any previous error
                if (_state.value.errorMessage != null) {
                    _state.update { it.copy(errorMessage = null) }
                }
                
                // Get the LocationTrackerImpl instance to access distance
                val tracker = locationTracker as? com.bpmrun.core.sensors.location.LocationTrackerImpl
                
                val distance = tracker?.getTotalDistance() ?: 0.0
                
                _state.update { currentState ->
                    currentState.copy(
                        distance = distance,
                        latitude = locationData.latitude,
                        longitude = locationData.longitude,
                        locationAccuracy = locationData.accuracy
                    )
                }
                
                Log.d("RunningViewModel", "Location update - distance: ${distance}m, lat: ${locationData.latitude}, lng: ${locationData.longitude}")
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
                        // Update track BPM if available
                        trackBpm = when (playbackState) {
                            is com.bpmrun.core.audio.PlaybackState.Playing -> playbackState.track.bpm ?: it.trackBpm
                            is com.bpmrun.core.audio.PlaybackState.Paused -> playbackState.track.bpm ?: it.trackBpm
                            else -> it.trackBpm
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
     * Smoothly interpolate tempo changes to avoid jarring transitions.
     * Updates at 350ms intervals with exponential smoothing.
     * Slower update rate helps avoid ExoPlayer's SonicAudioProcessor crashes.
     */
    private fun startTempoSmoother() {
        viewModelScope.launch {
            while (true) {
                delay(350) // Update every 350ms
                
                // Determine if we should apply tempo adjustment
                val shouldApplyTempo = (_state.value.tempoMode == TempoMode.AUTO && _state.value.isTempoMatchEnabled) ||
                                       _state.value.tempoMode == TempoMode.MANUAL
                
                if (shouldApplyTempo) {
                    // Exponential smoothing: gradually approach target tempo
                    val alpha = 0.25f // Smoothing factor (0 < alpha < 1)
                    val diff = targetTempo - currentSmoothedTempo
                    
                    // Only update if there's a meaningful difference (avoid unnecessary updates)
                    // Increased threshold to reduce frequency of tempo changes
                    if (kotlin.math.abs(diff) > 0.025f) {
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
                    
                    Log.d("RunningViewModel", "Timer update - elapsed: ${elapsedMillis / 1000} seconds")
                    
                    // Just update duration
                    _state.update { it.copy(duration = elapsedMillis) }
                }
            }
        }
    }
    
    /**
     * Updates calories every 5 seconds based on recent movement
     */
    private fun startCalorieUpdater() {
        viewModelScope.launch {
            while (true) {
                delay(5000) // Update every 5 seconds
                
                val currentState = _state.value
                if (currentState.isRunning && !currentState.isPaused) {
                    // Check if distance increased in last 5 seconds
                    val isMoving = currentState.distance > lastDistance
                    lastDistance = currentState.distance
                    
                    // Initialize last update time if first iteration
                    if (lastCalorieUpdateTime == 0L) {
                        lastCalorieUpdateTime = System.currentTimeMillis()
                    }
                    
                    val calories = if (isMoving) {
                        // Get current instantaneous pace
                        val tracker = locationTracker as? com.bpmrun.core.sensors.location.LocationTrackerImpl
                        val currentInstantaneousPace = tracker?.getCurrentInstantaneousPace() ?: 0.0
                        
                        Log.d("RunningViewModel", "CalorieUpdater - isMoving: $isMoving, instantPace: $currentInstantaneousPace, distance: ${currentState.distance}")
                        
                        if (currentInstantaneousPace > 0) {
                            // Smooth the pace to avoid wild fluctuations (exponential moving average)
                            smoothedPace = if (smoothedPace == 0.0) {
                                currentInstantaneousPace // First value
                            } else {
                                // 30% new value, 70% old value for smooth transitions
                                (currentInstantaneousPace * 0.3) + (smoothedPace * 0.7)
                            }
                            
                            // Calculate time elapsed since last calorie update (in milliseconds)
                            val now = System.currentTimeMillis()
                            val timeSinceLastUpdate = now - lastCalorieUpdateTime
                            lastCalorieUpdateTime = now
                            
                            // Calculate calorie increment for this 5-second period
                            val calorieIncrement = calculateCalories(
                                pace = smoothedPace,
                                durationMillis = timeSinceLastUpdate, // 5 seconds
                                weightKg = 70.0
                            )
                            
                            // Cap maximum increment (max 5.0 kcal per 5 seconds = 1 kcal/sec)
                            val cappedIncrement = calorieIncrement.coerceAtMost(5.0)
                            
                            Log.d("RunningViewModel", "Calorie increment: +${String.format("%.2f", cappedIncrement)} (smoothed pace: ${String.format("%.1f", smoothedPace)} min/km, time: ${timeSinceLastUpdate}ms)")
                            
                            currentState.caloriesBurned + cappedIncrement
                        } else {
                            Log.d("RunningViewModel", "No pace data available")
                            currentState.caloriesBurned
                        }
                    } else {
                        // Not moving - keep current calories, don't accumulate
                        lastCalorieUpdateTime = System.currentTimeMillis() // Update time to avoid large jump when resuming
                        Log.d("RunningViewModel", "Not moving - no calorie increment")
                        currentState.caloriesBurned
                    }
                    
                    _state.update { it.copy(caloriesBurned = calories) }
                }
            }
        }
    }
    
    /**
     * Updates pace every 2 seconds based on total distance and duration
     * Pace includes all time (including breaks) - true average pace
     */
    private fun startPaceUpdater() {
        viewModelScope.launch {
            while (true) {
                delay(2000) // Update every 2 seconds
                
                val currentState = _state.value
                if (currentState.isRunning && !currentState.isPaused) {
                    val tracker = locationTracker as? com.bpmrun.core.sensors.location.LocationTrackerImpl
                    val averagePace = tracker?.getCurrentPace(currentState.duration) ?: 0.0
                    val instantaneousPace = tracker?.getCurrentInstantaneousPace() ?: 0.0
                    
                    _state.update { it.copy(
                        pace = averagePace,
                        currentPace = instantaneousPace
                    ) }
                }
            }
        }
    }
    
    /**
     * Sync music tempo to running cadence
     * Formula: tempo multiplier = cadence / track BPM
     * 
     * @param cadence Current running cadence in SPM
     * 
     * @see TempoMode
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
    

    /**
     * Toggle tempo matching on/off in Auto mode.
     * When enabling, immediately sync to current cadence if running.
     * When disabling, reset tempo to normal speed (1.0x).
     * 
     * @see TempoMode
     * @see syncMusicToCadence
     */
    fun toggleTempoMatch() {
        val newValue = !_state.value.isTempoMatchEnabled
        
        Log.d("RunningViewModel", "Toggle tempo match: $newValue, current cadence: ${_state.value.cadence}")
        
        _state.update { it.copy(isTempoMatchEnabled = newValue) }
        
        if (newValue) {
            // Enabling tempo match
            if (_state.value.cadence >= minCadenceForTempoSync) {
                // If running, sync to current cadence
                syncMusicToCadence(_state.value.cadence)
            }
            // If not running, keep current tempo, syncs on restart
            Log.d("RunningViewModel", "Tempo match enabled, current tempo: ${_state.value.currentTempo}")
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
    
    /**
     * Toggle between Auto and Manual tempo modes.
     * Auto mode syncs tempo to detected cadence.
     * Manual mode uses the user-specified target BPM.
     * 
     * @see TempoMode
     * @see syncMusicToCadence
     * @see applyManualBpmTempo
     */
    fun toggleTempoMode() {
        val newMode = if (_state.value.tempoMode == TempoMode.AUTO) TempoMode.MANUAL else TempoMode.AUTO
        
        Log.d("RunningViewModel", "Toggle tempo mode: ${_state.value.tempoMode} -> $newMode")
        
        _state.update { it.copy(tempoMode = newMode) }
        
        if (newMode == TempoMode.MANUAL) {
            // Switching to manual mode
            applyManualBpmTempo()
        } else {
            // Switching to auto mode
            if (_state.value.isRunning && _state.value.cadence >= minCadenceForTempoSync) {
                syncMusicToCadence(_state.value.cadence)
            }
        }
    }
    
    /**
     * Set the target BPM for manual mode.
     * @param bpm Target BPM value (clamped to valid range 60-220)
     * 
     * @see TempoMode
     * @see applyManualBpmTempo
     */
    fun setTargetBpm(bpm: Int) {
        val clampedBpm = bpm.coerceIn(60, 220)
        
        Log.d("RunningViewModel", "Set target BPM: $bpm (clamped to $clampedBpm)")
        
        _state.update { it.copy(targetBpm = clampedBpm) }
        
        // If in manual mode, apply immediately
        if (_state.value.tempoMode == TempoMode.MANUAL) {
            applyManualBpmTempo()
        }
    }
    
    /**
     * Apply tempo adjustment based on manual target BPM.
     * Calculates tempo multiplier from track BPM and target BPM.
     */
    private fun applyManualBpmTempo() {
        val trackBpm = _state.value.trackBpm ?: return
        val targetBpm = _state.value.targetBpm
        
        if (trackBpm <= 0) return
        
        // Calculate tempo multiplier
        val tempoMultiplier = targetBpm.toFloat() / trackBpm.toFloat()
        val constrainedTempo = tempoMultiplier.coerceIn(minTempo, maxTempo)
        
        Log.d("RunningViewModel", "Manual BPM tempo: target=$targetBpm, track=$trackBpm, multiplier=$constrainedTempo")
        
        targetTempo = constrainedTempo
    }
    
    /**     
     * Play or pause music playback
     */
    fun playPauseMusic() {
        if (_state.value.isPlaying) {
            audioEngine.pause()
        } else {
            audioEngine.play()
        }
    }
    
    /**     
     * Skip to next track in playlist
     */
    fun skipToNext() {
        audioEngine.skipToNext()
    }
    
    /**     
     * Skip to previous track or restart current track
     */
    fun skipToPrevious() {
        audioEngine.skipToPrevious()
    }
    
    /**     
     * Starts a new running session
     */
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
                        
                        // Reset distance tracking
                        lastDistance = 0.0
                        lastCalorieUpdateTime = 0L
                        smoothedPace = 0.0
                        
                        _state.update {
                            it.copy(
                                isLoading = false,
                                isRunning = true,
                                sessionStartTime = startTime,
                                caloriesBurned = 0.0 // Reset calories visually when starting new run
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
    
    /**     
     * Stops the active running session
     */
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
                            sessionStartTime = 0,
                            // Reset all session data
                            distance = 0.0,
                            duration = 0,
                            pace = 0.0,
                            currentPace = 0.0,
                            caloriesBurned = 0.0,
                            cadence = 0,
                            stepCount = 0,
                            maxCadence = 0
                        )}
                        // Reset session variables
                        pausedDuration = 0
                        lastDistance = 0.0
                        lastCalorieUpdateTime = 0L
                        smoothedPace = 0.0
                    }
                    is com.bpmrun.core.common.result.Result.Error -> {
                        _state.update { it.copy(isLoading = false) }
                    }
                    else -> {}
                }
            }
        }
    }
    
    /**     
     * Pauses or resumes the active running session
     */
    fun pauseRun() {
        val wasPaused = _state.value.isPaused
        _state.update { it.copy(isPaused = !it.isPaused) }
        
        if (_state.value.isPaused) {
            // Record pause start time
            _state.update { it.copy(pauseStartTime = System.currentTimeMillis()) }
            locationTracker.stopTracking() // Pause tracking distance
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
    
    /**     
     * Toggle between average pace and current pace display
     */
    fun togglePaceDisplay() {
        _state.update { it.copy(showAveragePace = !it.showAveragePace) }
    }
    
    /**     
     * Load a music track from the given URI
     * 
     * @param uri URI of the audio track to load
     */
    fun loadMusic(uri: android.net.Uri) {
        viewModelScope.launch {
            Log.d("RunningViewModel", "Loading music from URI: $uri")
            
            val result = audioEngine.loadTrack(uri)
            
            Log.d("RunningViewModel", "Load result: $result")
            
            when (result) {
                is com.bpmrun.core.common.result.Result.Success -> {
                    val trackBpm = result.data.bpm
                    Log.d("RunningViewModel", "Successfully loaded track: ${result.data.title}")
                    Log.d("RunningViewModel", "  Track BPM: ${trackBpm ?: "not detected"}")
                    Log.d("RunningViewModel", "  Duration: ${result.data.duration}ms")
                    
                    _state.update { it.copy(
                        currentTrack = result.data.title,
                        trackBpm = trackBpm ?: 120 // Default to 120 BPM if not detected
                    )}
                    
                    if (trackBpm == null) {
                        Log.w("RunningViewModel", "BPM not detected, using default 120 BPM for tempo sync")
                    }
                    
                    // If running, start playback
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
 * @property tempoMode Current tempo mode (Auto syncs to cadence, Manual uses target BPM).
 * @property targetBpm User-specified target BPM for manual mode.
 * @property keepScreenOn Whether to keep the screen on during runs.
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
    val pace: Double = 0.0, // Average pace for entire run
    val currentPace: Double = 0.0, // Current instantaneous pace (last 30 seconds)
    val caloriesBurned: Double = 0.0, // Calories burned (accumulated as double for precision)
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
    val locationAccuracy: Float? = null, // Location accuracy in meters
    val errorMessage: String? = null, // Error message to display to user
    val showAveragePace: Boolean = true, // Toggle between average and current pace display
    val tempoMode: TempoMode = TempoMode.AUTO, // Auto (cadence-based) or Manual (user BPM)
    val targetBpm: Int = 160, // User-specified target BPM for manual mode (default from settings)
    val keepScreenOn: Boolean = true // Whether to keep screen on during runs
)
