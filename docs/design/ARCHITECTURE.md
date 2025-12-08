# BeatRunner - Architecture Documentation

## Overview

This document provides detailed architectural decisions and patterns used in the BeatRunner application.

---

## 1. Clean Architecture Layers

### 1.1 Presentation Layer
**Responsibility:** UI rendering and user interaction handling

**Components:**
- **Composable Functions:** UI components built with Jetpack Compose
- **ViewModels:** State holders that survive configuration changes
- **UI State:** Immutable data classes representing screen state
- **UI Events:** Sealed classes for one-time events (navigation, snackbars)

**Example Structure:**
```kotlin
// UI State
data class RunningScreenState(
    val cadence: Int = 0,
    val distance: Double = 0.0,
    val duration: Long = 0,
    val isRunning: Boolean = false,
    val currentTrack: Track? = null
)

// ViewModel
class RunningViewModel @Inject constructor(
    private val startRunUseCase: StartRunUseCase,
    private val stopRunUseCase: StopRunUseCase,
    private val cadenceFlow: Flow<CadenceData>
) : ViewModel() {
    
    private val _state = MutableStateFlow(RunningScreenState())
    val state: StateFlow<RunningScreenState> = _state.asStateFlow()
    
    fun startRun() {
        viewModelScope.launch {
            startRunUseCase()
            collectCadenceData()
        }
    }
}

// Composable
@Composable
fun RunningScreen(
    viewModel: RunningViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    
    RunningContent(
        state = state,
        onStartClick = viewModel::startRun,
        onStopClick = viewModel::stopRun
    )
}
```

### 1.2 Domain Layer
**Responsibility:** Business logic and use cases

**Components:**
- **Use Cases:** Single-responsibility business operations
- **Domain Models:** Core business entities
- **Repository Interfaces:** Contracts for data access

**Principles:**
- No Android framework dependencies
- Pure Kotlin code
- Easily testable
- Framework-agnostic

**Example:**
```kotlin
// Domain Model
data class RunSession(
    val id: String,
    val startTime: Instant,
    val endTime: Instant?,
    val distance: Distance,
    val cadence: Cadence,
    val tracks: List<TrackId>
)

// Use Case
class StartRunUseCase @Inject constructor(
    private val runRepository: RunRepository,
    private val sensorRepository: SensorRepository,
    private val audioRepository: AudioRepository
) {
    suspend operator fun invoke(): Result<RunSession> {
        return try {
            val session = runRepository.createSession()
            sensorRepository.startCadenceDetection()
            audioRepository.startPlayback()
            Result.success(session)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

// Repository Interface
interface RunRepository {
    suspend fun createSession(): RunSession
    suspend fun updateSession(session: RunSession)
    suspend fun endSession(sessionId: String)
    fun getActiveSessions(): Flow<List<RunSession>>
    suspend fun getSessionById(id: String): RunSession?
}
```

### 1.3 Data Layer
**Responsibility:** Data access and persistence

**Components:**
- **Repository Implementations:** Concrete implementations of domain interfaces
- **Data Sources:** Local (Room, DataStore) and Remote (API) sources
- **Data Models:** DTOs and entity classes
- **Mappers:** Convert between data and domain models

**Example:**
```kotlin
// Entity (Room)
@Entity(tableName = "run_sessions")
data class RunSessionEntity(
    @PrimaryKey val id: String,
    val startTimeMillis: Long,
    val endTimeMillis: Long?,
    val distanceMeters: Double,
    val averageCadence: Int
)

// Repository Implementation
class RunRepositoryImpl @Inject constructor(
    private val runDao: RunDao,
    private val mapper: RunSessionMapper
) : RunRepository {
    
    override suspend fun createSession(): RunSession {
        val entity = RunSessionEntity(
            id = UUID.randomUUID().toString(),
            startTimeMillis = System.currentTimeMillis(),
            endTimeMillis = null,
            distanceMeters = 0.0,
            averageCadence = 0
        )
        runDao.insert(entity)
        return mapper.toDomain(entity)
    }
    
    override fun getActiveSessions(): Flow<List<RunSession>> {
        return runDao.getActiveSessions()
            .map { entities -> entities.map(mapper::toDomain) }
    }
}
```

---

## 2. Module Structure

### 2.1 App Module
**Package:** `com.bpmrun.app`

**Responsibilities:**
- Application initialization
- Dependency injection setup
- Navigation graph
- Main activity

**Key Files:**
- `BpmRunApplication.kt`
- `MainActivity.kt`
- `MainNavigation.kt`
- `di/AppModule.kt`

### 2.2 Feature Modules

#### feature:running
**Package:** `com.bpmrun.feature.running`

```
feature/running/
├── presentation/
│   ├── RunningScreen.kt
│   ├── RunningViewModel.kt
│   ├── RunningState.kt
│   └── components/
│       ├── CadenceDisplay.kt
│       ├── StatCard.kt
│       └── RunControls.kt
├── domain/
│   ├── model/
│   │   ├── RunSession.kt
│   │   └── CadenceData.kt
│   ├── repository/
│   │   └── RunRepository.kt
│   └── usecase/
│       ├── StartRunUseCase.kt
│       ├── StopRunUseCase.kt
│       └── UpdateCadenceUseCase.kt
└── data/
    ├── repository/
    │   └── RunRepositoryImpl.kt
    ├── local/
    │   ├── RunDao.kt
    │   └── RunSessionEntity.kt
    └── mapper/
        └── RunSessionMapper.kt
```

#### feature:music
**Package:** `com.bpmrun.feature.music`

**Responsibilities:**
- Music library browsing
- Playlist management
- Audio playback control
- Tempo synchronization

#### feature:history
**Package:** `com.bpmrun.feature.history`

**Responsibilities:**
- Display past runs
- Statistics and charts
- Export functionality

### 2.3 Core Modules

#### core:common
**Package:** `com.bpmrun.core.common`

**Contents:**
- Extension functions
- Constants
- Utilities (date, math, formatting)
- Result wrappers

```kotlin
// Example
object Constants {
    const val MIN_CADENCE = 120
    const val MAX_CADENCE = 200
    const val CADENCE_WINDOW_SIZE = 10
}

// Extensions
fun Double.toDistanceString(): String {
    return "%.2f km".format(this / 1000)
}
```

#### core:database
**Package:** `com.bpmrun.core.database`

**Contents:**
- Room database
- DAOs
- Database migrations
- Type converters

```kotlin
@Database(
    entities = [
        RunSessionEntity::class,
        CadencePointEntity::class,
        TrackEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class BpmRunDatabase : RoomDatabase() {
    abstract fun runDao(): RunDao
    abstract fun cadenceDao(): CadenceDao
    abstract fun trackDao(): TrackDao
}
```

#### core:sensors
**Package:** `com.bpmrun.core.sensors`

**Contents:**
- Sensor management
- Cadence detection algorithms
- Location tracking
- Sensor data models

```kotlin
interface CadenceDetector {
    fun startDetection()
    fun stopDetection()
    fun getCadenceFlow(): Flow<CadenceData>
    suspend fun calibrate()
}

data class CadenceData(
    val timestamp: Long,
    val cadence: Int,
    val confidence: Float
)
```

#### core:audio
**Package:** `com.bpmrun.core.audio`

**Contents:**
- Audio engine
- Tempo adjustment
- Media session handling
- BPM detection

```kotlin
interface AudioEngine {
    suspend fun loadTrack(uri: Uri): Result<Track>
    fun setTempo(multiplier: Float)
    fun play()
    fun pause()
    fun stop()
    fun getPlaybackState(): Flow<PlaybackState>
}
```

#### core:ui
**Package:** `com.bpmrun.core.ui`

**Contents:**
- Shared composables
- Theme definitions
- Design system components
- Custom modifiers

```kotlin
// Theme
@Composable
fun BpmRunTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = BpmRunTypography,
        content = content
    )
}

// Shared Component
@Composable
fun StatCard(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null)
            Text(label, style = MaterialTheme.typography.labelSmall)
            Text(value, style = MaterialTheme.typography.headlineMedium)
        }
    }
}
```

---

## 3. Dependency Injection

### 3.1 Hilt Setup

**Application Class:**
```kotlin
@HiltAndroidApp
class BpmRunApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        Timber.plant(Timber.DebugTree())
    }
}
```

**Module Examples:**

```kotlin
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): BpmRunDatabase {
        return Room.databaseBuilder(
            context,
            BpmRunDatabase::class.java,
            "bpmrun_database"
        ).build()
    }
    
    @Provides
    fun provideRunDao(database: BpmRunDatabase): RunDao {
        return database.runDao()
    }
}

@Module
@InstallIn(SingletonComponent::class)
object SensorModule {
    
    @Provides
    @Singleton
    fun provideSensorManager(@ApplicationContext context: Context): SensorManager {
        return context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }
    
    @Provides
    @Singleton
    fun provideCadenceDetector(
        sensorManager: SensorManager
    ): CadenceDetector {
        return CadenceDetectorImpl(sensorManager)
    }
}
```

### 3.2 Dependency Graph

```
Application
    ├── Database (Singleton)
    │   ├── RunDao
    │   ├── CadenceDao
    │   └── TrackDao
    │
    ├── Sensors (Singleton)
    │   ├── CadenceDetector
    │   └── LocationTracker
    │
    ├── Audio (Singleton)
    │   └── AudioEngine
    │
    └── Repositories (Singleton)
        ├── RunRepository
        ├── MusicRepository
        └── HistoryRepository
            ↓
        ViewModels (ViewModelScoped)
            ↓
        Composables
```

---

## 4. State Management

### 4.1 Unidirectional Data Flow (UDF)

```
User Action → ViewModel → Use Case → Repository → Data Source
                ↓
            State Update
                ↓
            UI Recomposition
```

### 4.2 State vs Events

**State:** Persistent UI data that represents current screen
```kotlin
data class RunningScreenState(
    val cadence: Int = 0,
    val distance: Double = 0.0,
    val isLoading: Boolean = false,
    val error: String? = null
)
```

**Events:** One-time actions (navigation, toasts)
```kotlin
sealed interface RunningEvent {
    data class ShowToast(val message: String) : RunningEvent
    data object NavigateToSummary : RunningEvent
    data class ShowError(val error: Throwable) : RunningEvent
}
```

### 4.3 ViewModel Pattern

```kotlin
class RunningViewModel @Inject constructor(
    private val startRunUseCase: StartRunUseCase,
    private val stopRunUseCase: StopRunUseCase,
    cadenceFlow: Flow<CadenceData>
) : ViewModel() {
    
    private val _state = MutableStateFlow(RunningScreenState())
    val state: StateFlow<RunningScreenState> = _state.asStateFlow()
    
    private val _events = Channel<RunningEvent>()
    val events = _events.receiveAsFlow()
    
    init {
        collectCadence()
    }
    
    private fun collectCadence() {
        viewModelScope.launch {
            cadenceFlow.collect { data ->
                _state.update { it.copy(cadence = data.cadence) }
            }
        }
    }
    
    fun startRun() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            startRunUseCase()
                .onSuccess { session ->
                    _state.update { it.copy(isLoading = false, isRunning = true) }
                }
                .onFailure { error ->
                    _state.update { it.copy(isLoading = false) }
                    _events.send(RunningEvent.ShowError(error))
                }
        }
    }
}
```

---

## 5. Navigation

### 5.1 Navigation Graph

```kotlin
sealed class Screen(val route: String) {
    object Home : Screen("home")
    object Music : Screen("music")
    object Running : Screen("running")
    object Summary : Screen("summary/{sessionId}") {
        fun createRoute(sessionId: String) = "summary/$sessionId"
    }
    object History : Screen("history")
}

@Composable
fun BpmRunNavGraph(
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Home.route
    ) {
        composable(Screen.Home.route) {
            HomeScreen(
                onNavigateToMusic = { navController.navigate(Screen.Music.route) },
                onNavigateToRunning = { navController.navigate(Screen.Running.route) }
            )
        }
        
        composable(Screen.Running.route) {
            RunningScreen(
                onNavigateToSummary = { sessionId ->
                    navController.navigate(Screen.Summary.createRoute(sessionId))
                }
            )
        }
        
        // ... other destinations
    }
}
```

---

## 6. Background Processing

### 6.1 Foreground Service

```kotlin
@HiltAndroidApp
class RunningService : Service() {
    
    @Inject
    lateinit var cadenceDetector: CadenceDetector
    
    @Inject
    lateinit var audioEngine: AudioEngine
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, createNotification())
        
        cadenceDetector.startDetection()
        // Handle sync logic
        
        return START_STICKY
    }
    
    private fun createNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("BeatRunner")
            .setContentText("Running session in progress")
            .setSmallIcon(R.drawable.ic_running)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
}
```

---

## 7. Error Handling

### 7.1 Result Wrapper

```kotlin
sealed interface Result<out T> {
    data class Success<T>(val data: T) : Result<T>
    data class Error(val exception: Throwable) : Result<Nothing>
    object Loading : Result<Nothing>
}

// Extension functions
inline fun <T> Result<T>.onSuccess(action: (T) -> Unit): Result<T> {
    if (this is Result.Success) action(data)
    return this
}

inline fun <T> Result<T>.onError(action: (Throwable) -> Unit): Result<T> {
    if (this is Result.Error) action(exception)
    return this
}
```

### 7.2 Exception Hierarchy

```kotlin
sealed class BpmRunException(message: String) : Exception(message)

class SensorNotAvailableException : BpmRunException("Required sensor not available")
class AudioLoadException : BpmRunException("Failed to load audio track")
class PermissionDeniedException(val permission: String) : BpmRunException("Permission denied: $permission")
class DatabaseException : BpmRunException("Database operation failed")
```

---

## 8. Testing Strategy

### 8.1 Test Doubles

```kotlin
// Fake Repository
class FakeRunRepository : RunRepository {
    private val sessions = mutableListOf<RunSession>()
    
    override suspend fun createSession(): RunSession {
        val session = RunSession(/* test data */)
        sessions.add(session)
        return session
    }
    
    override fun getActiveSessions(): Flow<List<RunSession>> {
        return flowOf(sessions)
    }
}

// Use in tests
class StartRunUseCaseTest {
    private val fakeRunRepository = FakeRunRepository()
    private lateinit var useCase: StartRunUseCase
    
    @Before
    fun setup() {
        useCase = StartRunUseCase(fakeRunRepository, ...)
    }
    
    @Test
    fun `should create new session when starting run`() = runTest {
        val result = useCase()
        
        assertTrue(result.isSuccess)
        assertEquals(1, fakeRunRepository.getSessions().size)
    }
}
```

### 8.2 ViewModel Testing

```kotlin
@OptIn(ExperimentalCoroutinesApi::class)
class RunningViewModelTest {
    
    private val testDispatcher = StandardTestDispatcher()
    
    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }
    
    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }
    
    @Test
    fun `should update state when run starts`() = runTest {
        val viewModel = RunningViewModel(...)
        
        viewModel.startRun()
        testDispatcher.scheduler.advanceUntilIdle()
        
        assertTrue(viewModel.state.value.isRunning)
    }
}
```

---

## 9. Performance Optimization

### 9.1 Compose Best Practices

```kotlin
// ✅ Good: Stable parameters
@Composable
fun CadenceDisplay(
    cadence: Int,  // Primitive, stable
    modifier: Modifier = Modifier
) {
    Text(
        text = "$cadence SPM",
        modifier = modifier
    )
}

// ❌ Bad: Unstable parameters cause unnecessary recomposition
@Composable
fun CadenceDisplay(
    data: CadenceData  // Class without @Stable annotation
) {
    Text(text = "${data.cadence} SPM")
}

// ✅ Fix: Mark as stable
@Stable
data class CadenceData(val cadence: Int)
```

### 9.2 Flow Optimization

```kotlin
// Debounce rapid updates
val cadenceFlow: Flow<Int> = sensorFlow
    .debounce(300)
    .distinctUntilChanged()
    .flowOn(Dispatchers.Default)
```

---

## 10. Security Considerations

### 10.1 Data Privacy
- Store sensitive data using EncryptedSharedPreferences
- No personally identifiable information (PII) logged
- Clear data on user request

### 10.2 Permissions
- Request permissions at appropriate times
- Handle denied permissions gracefully
- Use permission rationale dialogs

---

This architecture ensures:
- **Separation of Concerns:** Each layer has clear responsibilities
- **Testability:** Pure functions, dependency injection, fake implementations
- **Scalability:** Modular structure allows easy feature additions
- **Maintainability:** Clear patterns and conventions
- **Performance:** Optimized data flow and UI rendering
