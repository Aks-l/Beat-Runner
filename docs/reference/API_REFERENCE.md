# BPM Run - API Reference

This document provides detailed API specifications for core modules and interfaces.

---

## Core Modules

### 1. CadenceDetector

**Package:** `com.bpmrun.core.sensors`

#### Interface
```kotlin
interface CadenceDetector {
    /**
     * Start detecting steps and calculating cadence.
     */
    fun startDetection()
    
    /**
     * Stop cadence detection and release sensor resources.
     */
    fun stopDetection()
    
    /**
     * Get a flow of cadence updates.
     * Emits new CadenceData when cadence changes significantly.
     * 
     * @return Flow of cadence data with timestamp, SPM, and confidence
     */
    fun getCadenceFlow(): Flow<CadenceData>
    
    /**
     * Check if required sensors are available on this device.
     */
    fun isAvailable(): Boolean
}

data class CadenceData(
    val timestamp: Long,        // Unix timestamp in milliseconds
    val cadence: Int,           // Steps per minute (SPM)
    val confidence: Float,      // 0.0 to 1.0
    val stepCount: Int = 0      // Total steps since start
)
```

#### Implementation Details
```kotlin
class CadenceDetectorImpl @Inject constructor(
    private val sensorManager: SensorManager,
    @ApplicationContext private val context: Context
) : CadenceDetector {
    
    private val stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    
    private val _cadenceFlow = MutableStateFlow(CadenceData(0, 0, 0f))
    
    private val stepTimestamps = ArrayDeque<Long>(WINDOW_SIZE)
    private var isDetecting = false
    private var previousStepCount: Int = -1
    
    override fun startDetection() {
        if (isDetecting) return
        isDetecting = true
        
        when {
            stepSensor != null -> useStepCounter()
            accelSensor != null -> useAccelerometer()
            else -> throw SensorNotAvailableException()
        }
    }
    
    private fun useStepCounter() {
        sensorManager.registerListener(
            stepListener,
            stepSensor,
            SensorManager.SENSOR_DELAY_NORMAL
        )
    }
    
    private val stepListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            when (event.sensor.type) {
                Sensor.TYPE_STEP_COUNTER -> {
                    // Step counter returns cumulative steps since last reboot
                    val currentStepCount = event.values[0].toInt()
                    
                    if (previousStepCount == -1) {
                        previousStepCount = currentStepCount
                        return
                    }
                    
                    val stepsSinceLastEvent = currentStepCount - previousStepCount
                    previousStepCount = currentStepCount
                    
                    if (stepsSinceLastEvent > 0) {
                        val timestamp = System.currentTimeMillis()
                        repeat(stepsSinceLastEvent) {
                            addStep(timestamp)
                        }
                        calculateCadence()
                    }
                }
                Sensor.TYPE_ACCELEROMETER -> {
                    // Accelerometer-based detection
                    val timestamp = System.currentTimeMillis()
                    addStep(timestamp)
                    calculateCadence()
                }
            }
        }
        
        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }
    
    private fun calculateCadence() {
        if (stepTimestamps.size < 2) return
        
        val timeWindow = stepTimestamps.last() - stepTimestamps.first()
        val stepsInWindow = stepTimestamps.size
        
        // Convert to steps per minute
        val cadence = ((stepsInWindow - 1) * 60000.0 / timeWindow).toInt()
        
        // Calculate confidence based on window fullness
        val confidence = min(1f, stepTimestamps.size / WINDOW_SIZE.toFloat())
        
        _cadenceFlow.value = CadenceData(
            timestamp = System.currentTimeMillis(),
            cadence = cadence.coerceIn(MIN_CADENCE, MAX_CADENCE),
            confidence = confidence,
            stepCount = totalSteps
        )
    }
    
    companion object {
        private const val WINDOW_SIZE = 10
        private const val MIN_CADENCE = 120
        private const val MAX_CADENCE = 220
    }
}
```

---

### 2. AudioEngine

**Package:** `com.bpmrun.core.audio`

#### Interface
```kotlin
interface AudioEngine {
    /**
     * Load an audio track from URI.
     * 
     * @param uri Content URI or file path to audio file
     * @return Result containing Track metadata or error
     */
    suspend fun loadTrack(uri: Uri): Result<Track>
    
    /**
     * Set playback tempo multiplier.
     * 
     * @param multiplier Speed factor (0.5 = half speed, 2.0 = double speed)
     * @throws IllegalArgumentException if multiplier out of range [0.5, 2.0]
     */
    fun setTempo(multiplier: Float)
    
    /**
     * Start or resume playback.
     */
    fun play()
    
    /**
     * Pause playback.
     */
    fun pause()
    
    /**
     * Stop playback and release resources.
     */
    fun stop()
    
    /**
     * Seek to position in track.
     * 
     * @param positionMs Position in milliseconds
     */
    fun seekTo(positionMs: Long)
    
    /**
     * Get current playback state as Flow.
     */
    fun getPlaybackState(): Flow<PlaybackState>
    
    /**
     * Get current position in track.
     * 
     * @return Current position in milliseconds
     */
    fun getCurrentPosition(): Long
    
    /**
     * Detect BPM of loaded track.
     * May take several seconds for accurate detection.
     */
    suspend fun detectBpm(): Result<Int>
}

data class Track(
    val id: String,
    val uri: Uri,
    val title: String,
    val artist: String,
    val albumArt: Uri?,
    val duration: Long,         // milliseconds
    val bpm: Int? = null        // beats per minute if known
)

sealed interface PlaybackState {
    object Idle : PlaybackState
    object Loading : PlaybackState
    data class Playing(
        val track: Track,
        val position: Long,
        val tempo: Float
    ) : PlaybackState
    data class Paused(
        val track: Track,
        val position: Long
    ) : PlaybackState
    data class Error(val message: String) : PlaybackState
}
```

---

### 3. RunRepository

**Package:** `com.bpmrun.feature.running.domain.repository`

#### Interface
```kotlin
interface RunRepository {
    /**
     * Create a new run session.
     * 
     * @return Newly created RunSession
     */
    suspend fun createSession(): Result<RunSession>
    
    /**
     * Update an existing run session.
     * 
     * @param session Updated session data
     */
    suspend fun updateSession(session: RunSession): Result<Unit>
    
    /**
     * End a run session with final data.
     * 
     * @param sessionId ID of session to end
     * @param finalData Final statistics
     */
    suspend fun endSession(
        sessionId: String,
        finalData: SessionSummary
    ): Result<Unit>
    
    /**
     * Get current active run session.
     * 
     * @return Active session or null if none
     */
    suspend fun getActiveSession(): RunSession?
    
    /**
     * Get all run sessions with optional filters.
     * 
     * @param filters Optional date range, distance, etc.
     * @return List of run sessions
     */
    suspend fun getSessions(
        filters: SessionFilters = SessionFilters()
    ): Result<List<RunSession>>
    
    /**
     * Get session by ID.
     */
    suspend fun getSessionById(id: String): Result<RunSession>
    
    /**
     * Delete a session.
     */
    suspend fun deleteSession(id: String): Result<Unit>
    
    /**
     * Add cadence data point to active session.
     */
    suspend fun addCadencePoint(
        sessionId: String,
        point: CadencePoint
    ): Result<Unit>
    
    /**
     * Get aggregated statistics.
     */
    suspend fun getStatistics(
        period: TimePeriod
    ): Result<RunStatistics>
}

data class RunSession(
    val id: String,
    val startTime: Instant,
    val endTime: Instant?,
    val distance: Double,           // meters
    val duration: Long,             // milliseconds
    val averageCadence: Int,        // SPM
    val averagePace: Double,        // min/km
    val maxCadence: Int,
    val minCadence: Int,
    val caloriesBurned: Int,
    val trackIds: List<String>,
    val route: List<Location>? = null
)

data class SessionSummary(
    val finalDistance: Double,
    val finalDuration: Long,
    val averageCadence: Int,
    val maxCadence: Int,
    val caloriesBurned: Int
)

data class CadencePoint(
    val timestamp: Long,
    val cadence: Int,
    val location: Location? = null
)

data class SessionFilters(
    val startDate: Instant? = null,
    val endDate: Instant? = null,
    val minDistance: Double? = null,
    val maxDistance: Double? = null
)

data class RunStatistics(
    val totalDistance: Double,
    val totalDuration: Long,
    val totalRuns: Int,
    val averageCadence: Int,
    val averagePace: Double,
    val totalCalories: Int
)

enum class TimePeriod {
    WEEK, MONTH, YEAR, ALL_TIME
}

data class Location(
    val latitude: Double,
    val longitude: Double,
    val altitude: Double? = null,
    val accuracy: Float? = null
)
```

---

### 4. MusicRepository

**Package:** `com.bpmrun.feature.music.domain.repository`

#### Interface
```kotlin
interface MusicRepository {
    /**
     * Scan device for audio files.
     * This may be a long-running operation.
     */
    suspend fun scanMusicLibrary(): Result<Unit>
    
    /**
     * Get all available tracks.
     */
    fun getTracks(): Flow<List<Track>>
    
    /**
     * Search tracks by query.
     */
    suspend fun searchTracks(query: String): Result<List<Track>>
    
    /**
     * Get track by ID.
     */
    suspend fun getTrackById(id: String): Result<Track>
    
    /**
     * Create a new playlist.
     */
    suspend fun createPlaylist(
        name: String,
        trackIds: List<String>
    ): Result<Playlist>
    
    /**
     * Get all playlists.
     */
    fun getPlaylists(): Flow<List<Playlist>>
    
    /**
     * Update playlist.
     */
    suspend fun updatePlaylist(playlist: Playlist): Result<Unit>
    
    /**
     * Delete playlist.
     */
    suspend fun deletePlaylist(id: String): Result<Unit>
    
    /**
     * Get tracks filtered by BPM range.
     */
    suspend fun getTracksByBpmRange(
        minBpm: Int,
        maxBpm: Int
    ): Result<List<Track>>
}

data class Playlist(
    val id: String,
    val name: String,
    val trackIds: List<String>,
    val createdAt: Instant,
    val updatedAt: Instant
)
```

---

## Use Cases

### StartRunUseCase

```kotlin
class StartRunUseCase @Inject constructor(
    private val runRepository: RunRepository,
    private val cadenceDetector: CadenceDetector,
    private val audioEngine: AudioEngine,
    private val locationTracker: LocationTracker
) {
    suspend operator fun invoke(
        playlist: List<Track>
    ): Result<RunSession> {
        return try {
            // Create session
            val session = runRepository.createSession()
                .getOrThrow()
            
            // Start sensors
            cadenceDetector.startDetection()
            locationTracker.startTracking()
            
            // Start music
            if (playlist.isNotEmpty()) {
                audioEngine.loadTrack(playlist.first().uri)
                audioEngine.play()
            }
            
            Result.success(session)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
```

### SyncMusicTempoUseCase

```kotlin
class SyncMusicTempoUseCase @Inject constructor(
    private val cadenceDetector: CadenceDetector,
    private val audioEngine: AudioEngine
) {
    operator fun invoke(): Flow<TempoSyncResult> = flow {
        cadenceDetector.getCadenceFlow()
            .collect { cadenceData ->
                val playbackState = audioEngine.getPlaybackState().first()
                
                if (playbackState is PlaybackState.Playing) {
                    val trackBpm = playbackState.track.bpm ?: 120
                    val targetTempo = calculateTempoMultiplier(
                        currentCadence = cadenceData.cadence,
                        trackBpm = trackBpm
                    )
                    
                    audioEngine.setTempo(targetTempo)
                    
                    emit(TempoSyncResult.Success(
                        cadence = cadenceData.cadence,
                        tempo = targetTempo
                    ))
                }
            }
    }
    
    private fun calculateTempoMultiplier(
        currentCadence: Int,
        trackBpm: Int
    ): Float {
        // Cadence is steps per minute, BPM is beats per minute
        // Assume 2 steps per beat for running
        val targetBpm = currentCadence / 2f
        val multiplier = targetBpm / trackBpm
        
        // Clamp to prevent audio distortion
        return multiplier.coerceIn(0.8f, 1.3f)
    }
}

sealed interface TempoSyncResult {
    data class Success(
        val cadence: Int,
        val tempo: Float
    ) : TempoSyncResult
    
    data class Error(val message: String) : TempoSyncResult
}
```

### StopRunUseCase

```kotlin
class StopRunUseCase @Inject constructor(
    private val runRepository: RunRepository,
    private val cadenceDetector: CadenceDetector,
    private val audioEngine: AudioEngine,
    private val locationTracker: LocationTracker
) {
    suspend operator fun invoke(
        sessionId: String,
        summary: SessionSummary
    ): Result<RunSession> {
        return try {
            // Stop sensors
            cadenceDetector.stopDetection()
            locationTracker.stopTracking()
            
            // Stop audio
            audioEngine.stop()
            
            // Save session
            runRepository.endSession(sessionId, summary)
            
            // Get final session data
            runRepository.getSessionById(sessionId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
```

---

## Extension Functions

### Common Extensions

```kotlin
// Distance formatting
fun Double.toDistanceString(): String {
    return when {
        this < 1000 -> "%.0f m".format(this)
        else -> "%.2f km".format(this / 1000)
    }
}

// Duration formatting
fun Long.toDurationString(): String {
    val seconds = (this / 1000) % 60
    val minutes = (this / (1000 * 60)) % 60
    val hours = this / (1000 * 60 * 60)
    
    return when {
        hours > 0 -> "%d:%02d:%02d".format(hours, minutes, seconds)
        else -> "%d:%02d".format(minutes, seconds)
    }
}

// Pace formatting (min/km)
fun Double.toPaceString(): String {
    val minutes = this.toInt()
    val seconds = ((this - minutes) * 60).toInt()
    return "%d:%02d".format(minutes, seconds)
}

// Cadence validation
fun Int.isValidCadence(): Boolean {
    return this in 120..220
}

// Flow utilities
fun <T> Flow<T>.throttleFirst(periodMillis: Long): Flow<T> {
    return flow {
        var lastEmitTime = 0L
        collect { value ->
            val currentTime = System.currentTimeMillis()
            if (currentTime - lastEmitTime >= periodMillis) {
                lastEmitTime = currentTime
                emit(value)
            }
        }
    }
}
```

---

## Constants

```kotlin
object BpmRunConstants {
    // Cadence
    const val MIN_CADENCE = 120
    const val MAX_CADENCE = 220
    const val OPTIMAL_CADENCE_MIN = 170
    const val OPTIMAL_CADENCE_MAX = 180
    
    // Tempo
    const val MIN_TEMPO_MULTIPLIER = 0.5f
    const val MAX_TEMPO_MULTIPLIER = 2.0f
    const val SAFE_MIN_TEMPO = 0.8f
    const val SAFE_MAX_TEMPO = 1.3f
    
    // Sensors
    const val CADENCE_WINDOW_SIZE = 10
    const val SENSOR_UPDATE_INTERVAL_MS = 500L
    const val GPS_UPDATE_INTERVAL_MS = 5000L
    
    // Database
    const val DATABASE_NAME = "bpmrun_database"
    const val DATABASE_VERSION = 1
    
    // Notifications
    const val NOTIFICATION_CHANNEL_ID = "running_channel"
    const val NOTIFICATION_ID = 1001
    
    // Permissions
    val REQUIRED_PERMISSIONS = arrayOf(
        android.Manifest.permission.ACTIVITY_RECOGNITION,
        android.Manifest.permission.READ_EXTERNAL_STORAGE,
        android.Manifest.permission.FOREGROUND_SERVICE,
        android.Manifest.permission.POST_NOTIFICATIONS
    )
}
```

---

This API reference provides the core interfaces and implementations needed to build the BPM Run app. All interfaces follow SOLID principles and are designed for testability and maintainability.
