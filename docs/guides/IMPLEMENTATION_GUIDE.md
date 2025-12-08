# BeatRunner - Implementation Examples & Best Practices

This document provides concrete implementation examples and best practices for developing the BeatRunner app.

---

## Table of Contents

1. [Compose Best Practices](#compose-best-practices)
2. [ViewModel Patterns](#viewmodel-patterns)
3. [Repository Implementation](#repository-implementation)
4. [Testing Examples](#testing-examples)
5. [Performance Tips](#performance-tips)
6. [Common Patterns](#common-patterns)

---

## Compose Best Practices

### 1. State Hoisting

**❌ Bad: State in Composable**
```kotlin
@Composable
fun CadenceDisplay() {
    var cadence by remember { mutableStateOf(0) }
    
    // Hard to test, tightly coupled
    LaunchedEffect(Unit) {
        // Fetch cadence...
    }
    
    Text("$cadence SPM")
}
```

**✅ Good: State Hoisted**
```kotlin
@Composable
fun CadenceDisplay(
    cadence: Int,
    modifier: Modifier = Modifier
) {
    Text(
        text = "$cadence SPM",
        modifier = modifier
    )
}

@Composable
fun RunningScreen(viewModel: RunningViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    
    CadenceDisplay(cadence = state.cadence)
}
```

### 2. Recomposition Optimization

**❌ Bad: Unstable Parameters**
```kotlin
data class Stats(
    val distance: Double,
    val pace: Double,
    val calories: Int
)

@Composable
fun StatsDisplay(stats: Stats) {
    // Will recompose even if stats values haven't changed
    Column {
        Text("Distance: ${stats.distance}")
        Text("Pace: ${stats.pace}")
    }
}
```

**✅ Good: Stable or Immutable Parameters**
```kotlin
@Immutable
data class Stats(
    val distance: Double,
    val pace: Double,
    val calories: Int
)

// Or use individual parameters
@Composable
fun StatsDisplay(
    distance: Double,
    pace: Double,
    calories: Int,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text("Distance: $distance")
        Text("Pace: $pace")
    }
}
```

### 3. Side Effects

**❌ Bad: Side Effect in Composition**
```kotlin
@Composable
fun RunningScreen(viewModel: RunningViewModel) {
    val state by viewModel.state.collectAsState()
    
    // Called on every recomposition!
    viewModel.startTracking()
    
    RunningContent(state)
}
```

**✅ Good: Use LaunchedEffect**
```kotlin
@Composable
fun RunningScreen(viewModel: RunningViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    
    LaunchedEffect(Unit) {
        viewModel.startTracking()
    }
    
    RunningContent(state)
}
```

### 4. Event Handling

**✅ Good: Event Channel Pattern**
```kotlin
sealed interface RunningEvent {
    data class ShowToast(val message: String) : RunningEvent
    data object NavigateToSummary : RunningEvent
    data class PlaySound(val soundId: Int) : RunningEvent
}

@Composable
fun RunningScreen(
    viewModel: RunningViewModel,
    onNavigateToSummary: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is RunningEvent.ShowToast -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                }
                is RunningEvent.NavigateToSummary -> {
                    onNavigateToSummary()
                }
                is RunningEvent.PlaySound -> {
                    // Play sound
                }
            }
        }
    }
    
    RunningContent(
        state = state,
        onStartClick = viewModel::startRun,
        onStopClick = viewModel::stopRun
    )
}
```

---

## ViewModel Patterns

### 1. State Management

**✅ Complete ViewModel Example**
```kotlin
@HiltViewModel
class RunningViewModel @Inject constructor(
    private val startRunUseCase: StartRunUseCase,
    private val stopRunUseCase: StopRunUseCase,
    private val cadenceDetector: CadenceDetector,
    private val audioEngine: AudioEngine
) : ViewModel() {
    
    // UI State
    private val _state = MutableStateFlow(RunningScreenState())
    val state: StateFlow<RunningScreenState> = _state.asStateFlow()
    
    // One-time events
    private val _events = Channel<RunningEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()
    
    private var currentSessionId: String? = null
    
    init {
        observeCadence()
        observeAudioState()
    }
    
    private fun observeCadence() {
        cadenceDetector.getCadenceFlow()
            .onEach { cadenceData ->
                _state.update { currentState ->
                    currentState.copy(
                        cadence = cadenceData.cadence,
                        stepCount = cadenceData.stepCount
                    )
                }
                syncMusicTempo(cadenceData.cadence)
            }
            .catch { error ->
                handleError(error)
            }
            .launchIn(viewModelScope)
    }
    
    private fun observeAudioState() {
        audioEngine.getPlaybackState()
            .onEach { playbackState ->
                _state.update { it.copy(playbackState = playbackState) }
            }
            .launchIn(viewModelScope)
    }
    
    fun startRun() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            
            startRunUseCase(selectedPlaylist = _state.value.selectedTracks)
                .onSuccess { session ->
                    currentSessionId = session.id
                    _state.update { 
                        it.copy(
                            isLoading = false,
                            isRunning = true,
                            sessionStartTime = session.startTime.toEpochMilli()
                        )
                    }
                    cadenceDetector.startDetection()
                    _events.send(RunningEvent.ShowToast("Run started!"))
                }
                .onFailure { error ->
                    _state.update { it.copy(isLoading = false) }
                    handleError(error)
                }
        }
    }
    
    fun stopRun() {
        viewModelScope.launch {
            val sessionId = currentSessionId ?: return@launch
            
            _state.update { it.copy(isLoading = true) }
            
            val summary = createSessionSummary(_state.value)
            
            stopRunUseCase(sessionId, summary)
                .onSuccess { session ->
                    _state.update { it.copy(isLoading = false, isRunning = false) }
                    cadenceDetector.stopDetection()
                    _events.send(RunningEvent.NavigateToSummary(session.id))
                }
                .onFailure { error ->
                    _state.update { it.copy(isLoading = false) }
                    handleError(error)
                }
        }
    }
    
    fun pauseRun() {
        audioEngine.pause()
        _state.update { it.copy(isPaused = true) }
    }
    
    fun resumeRun() {
        audioEngine.play()
        _state.update { it.copy(isPaused = false) }
    }
    
    private fun syncMusicTempo(cadence: Int) {
        val playbackState = _state.value.playbackState
        if (playbackState is PlaybackState.Playing) {
            val trackBpm = playbackState.track.bpm ?: 120
            val tempoMultiplier = calculateTempoMultiplier(cadence, trackBpm)
            audioEngine.setTempo(tempoMultiplier)
        }
    }
    
    private fun calculateTempoMultiplier(cadence: Int, trackBpm: Int): Float {
        // Assume 2 steps per beat
        val targetBpm = cadence / 2f
        return (targetBpm / trackBpm).coerceIn(0.8f, 1.3f)
    }
    
    private fun createSessionSummary(state: RunningScreenState): SessionSummary {
        return SessionSummary(
            finalDistance = state.distance,
            finalDuration = state.duration,
            averageCadence = state.cadence,
            maxCadence = state.maxCadence,
            caloriesBurned = state.caloriesBurned
        )
    }
    
    private fun handleError(error: Throwable) {
        viewModelScope.launch {
            val message = when (error) {
                is SensorNotAvailableException -> "Sensor not available"
                is PermissionDeniedException -> "Permission required: ${error.permission}"
                else -> "An error occurred: ${error.message}"
            }
            _events.send(RunningEvent.ShowError(message))
        }
    }
    
    override fun onCleared() {
        super.onCleared()
        cadenceDetector.stopDetection()
        audioEngine.stop()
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
    val caloriesBurned: Int = 0,
    val sessionStartTime: Long = 0,
    val selectedTracks: List<Track> = emptyList(),
    val playbackState: PlaybackState = PlaybackState.Idle
)
```

---

## Repository Implementation

### 1. Repository Pattern with Result Wrapper

**✅ Complete Repository Example**
```kotlin
class RunRepositoryImpl @Inject constructor(
    private val runDao: RunDao,
    private val cadenceDao: CadenceDao,
    private val mapper: RunSessionMapper,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : RunRepository {
    
    override suspend fun createSession(): Result<RunSession> = withContext(ioDispatcher) {
        try {
            val entity = RunSessionEntity(
                id = UUID.randomUUID().toString(),
                startTimeMillis = System.currentTimeMillis(),
                endTimeMillis = null,
                distanceMeters = 0.0,
                durationMillis = 0,
                averageCadence = 0,
                maxCadence = 0,
                minCadence = 0,
                caloriesBurned = 0,
                trackIds = emptyList()
            )
            
            runDao.insert(entity)
            Result.success(mapper.toDomain(entity))
        } catch (e: Exception) {
            Result.failure(DatabaseException("Failed to create session", e))
        }
    }
    
    override suspend fun updateSession(session: RunSession): Result<Unit> = 
        withContext(ioDispatcher) {
            try {
                val entity = mapper.toEntity(session)
                runDao.update(entity)
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(DatabaseException("Failed to update session", e))
            }
        }
    
    override suspend fun endSession(
        sessionId: String,
        finalData: SessionSummary
    ): Result<Unit> = withContext(ioDispatcher) {
        try {
            runDao.updateSessionEnd(
                id = sessionId,
                endTimeMillis = System.currentTimeMillis(),
                distanceMeters = finalData.finalDistance,
                durationMillis = finalData.finalDuration,
                averageCadence = finalData.averageCadence,
                maxCadence = finalData.maxCadence,
                caloriesBurned = finalData.caloriesBurned
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(DatabaseException("Failed to end session", e))
        }
    }
    
    override suspend fun getActiveSession(): RunSession? = withContext(ioDispatcher) {
        try {
            runDao.getActiveSession()?.let { mapper.toDomain(it) }
        } catch (e: Exception) {
            null
        }
    }
    
    override suspend fun getSessions(
        filters: SessionFilters
    ): Result<List<RunSession>> = withContext(ioDispatcher) {
        try {
            val entities = when {
                filters.startDate != null && filters.endDate != null -> {
                    runDao.getSessionsInRange(
                        filters.startDate.toEpochMilli(),
                        filters.endDate.toEpochMilli()
                    )
                }
                else -> runDao.getAllSessions()
            }
            
            val sessions = entities.map { mapper.toDomain(it) }
                .filter { session ->
                    filters.minDistance?.let { session.distance >= it } ?: true &&
                    filters.maxDistance?.let { session.distance <= it } ?: true
                }
            
            Result.success(sessions)
        } catch (e: Exception) {
            Result.failure(DatabaseException("Failed to get sessions", e))
        }
    }
    
    override suspend fun getSessionById(id: String): Result<RunSession> = 
        withContext(ioDispatcher) {
            try {
                val entity = runDao.getSessionById(id)
                    ?: return@withContext Result.failure(
                        DatabaseException("Session not found: $id")
                    )
                Result.success(mapper.toDomain(entity))
            } catch (e: Exception) {
                Result.failure(DatabaseException("Failed to get session", e))
            }
        }
    
    override suspend fun deleteSession(id: String): Result<Unit> = 
        withContext(ioDispatcher) {
            try {
                runDao.deleteById(id)
                cadenceDao.deleteBySessionId(id)
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(DatabaseException("Failed to delete session", e))
            }
        }
    
    override suspend fun addCadencePoint(
        sessionId: String,
        point: CadencePoint
    ): Result<Unit> = withContext(ioDispatcher) {
        try {
            val entity = CadencePointEntity(
                id = UUID.randomUUID().toString(),
                sessionId = sessionId,
                timestampMillis = point.timestamp,
                cadence = point.cadence,
                latitude = point.location?.latitude,
                longitude = point.location?.longitude
            )
            cadenceDao.insert(entity)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(DatabaseException("Failed to add cadence point", e))
        }
    }
    
    override suspend fun getStatistics(period: TimePeriod): Result<RunStatistics> = 
        withContext(ioDispatcher) {
            try {
                val startTime = calculateStartTime(period)
                val sessions = runDao.getSessionsAfter(startTime)
                
                val statistics = RunStatistics(
                    totalDistance = sessions.sumOf { it.distanceMeters },
                    totalDuration = sessions.sumOf { it.durationMillis },
                    totalRuns = sessions.size,
                    averageCadence = sessions.mapNotNull { it.averageCadence }
                        .average().toInt(),
                    averagePace = calculateAveragePace(sessions),
                    totalCalories = sessions.sumOf { it.caloriesBurned }
                )
                
                Result.success(statistics)
            } catch (e: Exception) {
                Result.failure(DatabaseException("Failed to get statistics", e))
            }
        }
    
    private fun calculateStartTime(period: TimePeriod): Long {
        val now = Instant.now()
        return when (period) {
            TimePeriod.WEEK -> now.minus(7, ChronoUnit.DAYS).toEpochMilli()
            TimePeriod.MONTH -> now.minus(30, ChronoUnit.DAYS).toEpochMilli()
            TimePeriod.YEAR -> now.minus(365, ChronoUnit.DAYS).toEpochMilli()
            TimePeriod.ALL_TIME -> 0L
        }
    }
    
    private fun calculateAveragePace(sessions: List<RunSessionEntity>): Double {
        val totalDistance = sessions.sumOf { it.distanceMeters }
        val totalTime = sessions.sumOf { it.durationMillis }
        
        if (totalDistance == 0.0) return 0.0
        
        // Return min/km
        return (totalTime / 1000.0 / 60.0) / (totalDistance / 1000.0)
    }
}

// Mapper
class RunSessionMapper @Inject constructor() {
    
    fun toDomain(entity: RunSessionEntity): RunSession {
        return RunSession(
            id = entity.id,
            startTime = Instant.ofEpochMilli(entity.startTimeMillis),
            endTime = entity.endTimeMillis?.let { Instant.ofEpochMilli(it) },
            distance = entity.distanceMeters,
            duration = entity.durationMillis,
            averageCadence = entity.averageCadence,
            averagePace = calculatePace(entity.distanceMeters, entity.durationMillis),
            maxCadence = entity.maxCadence,
            minCadence = entity.minCadence,
            caloriesBurned = entity.caloriesBurned,
            trackIds = entity.trackIds
        )
    }
    
    fun toEntity(domain: RunSession): RunSessionEntity {
        return RunSessionEntity(
            id = domain.id,
            startTimeMillis = domain.startTime.toEpochMilli(),
            endTimeMillis = domain.endTime?.toEpochMilli(),
            distanceMeters = domain.distance,
            durationMillis = domain.duration,
            averageCadence = domain.averageCadence,
            maxCadence = domain.maxCadence,
            minCadence = domain.minCadence,
            caloriesBurned = domain.caloriesBurned,
            trackIds = domain.trackIds
        )
    }
    
    private fun calculatePace(distanceMeters: Double, durationMillis: Long): Double {
        if (distanceMeters == 0.0) return 0.0
        val distanceKm = distanceMeters / 1000.0
        val durationMin = durationMillis / 1000.0 / 60.0
        return durationMin / distanceKm
    }
}
```

---

## Testing Examples

### 1. Use Case Testing

**✅ Complete Use Case Test**
```kotlin
@OptIn(ExperimentalCoroutinesApi::class)
class StartRunUseCaseTest {
    
    private val testDispatcher = StandardTestDispatcher()
    
    private lateinit var fakeRunRepository: FakeRunRepository
    private lateinit var fakeCadenceDetector: FakeCadenceDetector
    private lateinit var fakeAudioEngine: FakeAudioEngine
    private lateinit var fakeLocationTracker: FakeLocationTracker
    
    private lateinit var useCase: StartRunUseCase
    
    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        
        fakeRunRepository = FakeRunRepository()
        fakeCadenceDetector = FakeCadenceDetector()
        fakeAudioEngine = FakeAudioEngine()
        fakeLocationTracker = FakeLocationTracker()
        
        useCase = StartRunUseCase(
            runRepository = fakeRunRepository,
            cadenceDetector = fakeCadenceDetector,
            audioEngine = fakeAudioEngine,
            locationTracker = fakeLocationTracker
        )
    }
    
    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }
    
    @Test
    fun `should create session and start sensors on success`() = runTest {
        // Given
        val playlist = listOf(
            Track(id = "1", uri = Uri.EMPTY, title = "Test", artist = "Test", 
                  albumArt = null, duration = 180000)
        )
        
        // When
        val result = useCase(playlist)
        testDispatcher.scheduler.advanceUntilIdle()
        
        // Then
        assertTrue(result.isSuccess)
        assertTrue(fakeCadenceDetector.isDetecting)
        assertTrue(fakeLocationTracker.isTracking)
        assertTrue(fakeAudioEngine.isPlaying)
        assertEquals(1, fakeRunRepository.sessions.size)
    }
    
    @Test
    fun `should return failure when repository fails`() = runTest {
        // Given
        fakeRunRepository.shouldFail = true
        
        // When
        val result = useCase(emptyList())
        testDispatcher.scheduler.advanceUntilIdle()
        
        // Then
        assertTrue(result.isFailure)
        assertFalse(fakeCadenceDetector.isDetecting)
    }
    
    @Test
    fun `should not start audio when playlist is empty`() = runTest {
        // When
        val result = useCase(emptyList())
        testDispatcher.scheduler.advanceUntilIdle()
        
        // Then
        assertTrue(result.isSuccess)
        assertFalse(fakeAudioEngine.isPlaying)
    }
}

// Test Doubles
class FakeRunRepository : RunRepository {
    val sessions = mutableListOf<RunSession>()
    var shouldFail = false
    
    override suspend fun createSession(): Result<RunSession> {
        return if (shouldFail) {
            Result.failure(Exception("Test failure"))
        } else {
            val session = RunSession(
                id = UUID.randomUUID().toString(),
                startTime = Instant.now(),
                endTime = null,
                distance = 0.0,
                duration = 0,
                averageCadence = 0,
                averagePace = 0.0,
                maxCadence = 0,
                minCadence = 0,
                caloriesBurned = 0,
                trackIds = emptyList()
            )
            sessions.add(session)
            Result.success(session)
        }
    }
    
    // Implement other methods...
}
```

### 2. ViewModel Testing

**✅ ViewModel Test with Turbine**
```kotlin
@OptIn(ExperimentalCoroutinesApi::class)
class RunningViewModelTest {
    
    private val testDispatcher = StandardTestDispatcher()
    
    private lateinit var mockStartRunUseCase: StartRunUseCase
    private lateinit var mockStopRunUseCase: StopRunUseCase
    private lateinit var fakeCadenceDetector: FakeCadenceDetector
    private lateinit var fakeAudioEngine: FakeAudioEngine
    
    private lateinit var viewModel: RunningViewModel
    
    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        
        mockStartRunUseCase = mockk()
        mockStopRunUseCase = mockk()
        fakeCadenceDetector = FakeCadenceDetector()
        fakeAudioEngine = FakeAudioEngine()
        
        viewModel = RunningViewModel(
            startRunUseCase = mockStartRunUseCase,
            stopRunUseCase = mockStopRunUseCase,
            cadenceDetector = fakeCadenceDetector,
            audioEngine = fakeAudioEngine
        )
    }
    
    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }
    
    @Test
    fun `should update state when run starts successfully`() = runTest {
        // Given
        val session = createTestSession()
        coEvery { mockStartRunUseCase(any()) } returns Result.success(session)
        
        // When
        viewModel.startRun()
        testDispatcher.scheduler.advanceUntilIdle()
        
        // Then
        val state = viewModel.state.value
        assertTrue(state.isRunning)
        assertFalse(state.isLoading)
        assertEquals(session.startTime.toEpochMilli(), state.sessionStartTime)
    }
    
    @Test
    fun `should emit error event when start fails`() = runTest {
        // Given
        coEvery { mockStartRunUseCase(any()) } returns 
            Result.failure(SensorNotAvailableException())
        
        // When & Then
        viewModel.events.test {
            viewModel.startRun()
            testDispatcher.scheduler.advanceUntilIdle()
            
            val event = awaitItem()
            assertTrue(event is RunningEvent.ShowError)
            assertTrue((event as RunningEvent.ShowError).message.contains("Sensor"))
        }
    }
    
    @Test
    fun `should update cadence when detector emits new value`() = runTest {
        // When
        fakeCadenceDetector.emitCadence(175)
        testDispatcher.scheduler.advanceUntilIdle()
        
        // Then
        assertEquals(175, viewModel.state.value.cadence)
    }
    
    @Test
    fun `should sync music tempo when cadence changes`() = runTest {
        // Given
        fakeAudioEngine.loadAndPlayTrack(
            Track(id = "1", uri = Uri.EMPTY, title = "Test", artist = "Test",
                  albumArt = null, duration = 180000, bpm = 120)
        )
        
        // When
        fakeCadenceDetector.emitCadence(180) // 180 SPM = 90 BPM
        testDispatcher.scheduler.advanceUntilIdle()
        
        // Then
        // 90 / 120 = 0.75, but clamped to 0.8
        assertEquals(0.8f, fakeAudioEngine.currentTempo, 0.01f)
    }
}
```

---

## Performance Tips

### 1. Lazy Column Optimization

**✅ Optimized List**
```kotlin
@Composable
fun RunHistoryList(
    runs: List<RunSession>,
    onRunClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(modifier = modifier) {
        items(
            items = runs,
            key = { it.id } // Stable key for better performance
        ) { run ->
            RunHistoryItem(
                run = run,
                onClick = { onRunClick(run.id) }
            )
        }
    }
}

@Composable
fun RunHistoryItem(
    run: RunSession,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(run.startTime.formatDate())
                Text("${run.distance.toDistanceString()}")
            }
            Text("${run.duration.toDurationString()}")
        }
    }
}
```

### 2. Flow Operators for Performance

**✅ Optimized Flow Collection**
```kotlin
class RunningViewModel(...) : ViewModel() {
    
    init {
        // Debounce rapid updates
        cadenceDetector.getCadenceFlow()
            .debounce(300)
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default) // Process on background thread
            .onEach { cadenceData ->
                _state.update { it.copy(cadence = cadenceData.cadence) }
            }
            .launchIn(viewModelScope)
            
        // Sample location less frequently
        locationTracker.getLocationFlow()
            .sample(5000) // Every 5 seconds
            .onEach { location ->
                updateLocation(location)
            }
            .launchIn(viewModelScope)
    }
}
```

---

## Common Patterns

### 1. Loading States

**✅ Comprehensive Loading Pattern**
```kotlin
sealed interface UiState<out T> {
    object Idle : UiState<Nothing>
    object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String, val throwable: Throwable? = null) : UiState<Nothing>
}

@Composable
fun <T> UiStateHandler(
    state: UiState<T>,
    onRetry: () -> Unit = {},
    content: @Composable (T) -> Unit
) {
    when (state) {
        is UiState.Idle -> {
            // Show empty state
            EmptyState()
        }
        is UiState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }
        is UiState.Success -> {
            content(state.data)
        }
        is UiState.Error -> {
            ErrorState(
                message = state.message,
                onRetry = onRetry
            )
        }
    }
}
```

### 2. Permission Handling

**✅ Permission Request Pattern**
```kotlin
@Composable
fun PermissionRequest(
    permission: String,
    rationale: String,
    onGranted: () -> Unit,
    onDenied: () -> Unit
) {
    val permissionState = rememberPermissionState(permission)
    
    LaunchedEffect(permissionState.status) {
        when {
            permissionState.status.isGranted -> {
                onGranted()
            }
            permissionState.status.shouldShowRationale -> {
                // Show rationale dialog
            }
            else -> {
                permissionState.launchPermissionRequest()
            }
        }
    }
    
    if (permissionState.status.shouldShowRationale) {
        AlertDialog(
            onDismissRequest = onDenied,
            title = { Text("Permission Required") },
            text = { Text(rationale) },
            confirmButton = {
                Button(onClick = { permissionState.launchPermissionRequest() }) {
                    Text("Grant")
                }
            },
            dismissButton = {
                TextButton(onClick = onDenied) {
                    Text("Cancel")
                }
            }
        )
    }
}
```
---
