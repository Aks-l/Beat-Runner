# BPM Run - Project Plan & Design Document

## 1. Executive Summary

**App Name:** BPM Run  
**Platform:** Android (API 26+)  
**Tech Stack:** Kotlin, Jetpack Compose, Coroutines, Flow  
**Architecture:** Clean Architecture + MVVM + Multi-Module  

### Core Concept
An Android application that automatically adjusts music playback speed to match the user's running cadence (steps per minute) using device sensors, creating a synchronized running experience.

---

## 2. Features & Requirements

### 2.1 Core Features (MVP)
- **Cadence Detection:** Real-time step counting using accelerometer/step counter sensors
- **Music Playback:** Play music from local storage with tempo adjustment
- **BPM Synchronization:** Automatically adjust music tempo to match running cadence
- **Run Tracking:** Display current pace, distance, duration, and cadence
- **Run History:** Save and view past runs with statistics

### 2.2 Future Features (Post-MVP)
- Spotify/streaming service integration
- Custom workout programs
- Heart rate monitor integration
- Audio coaching
- Social features and challenges
- Route mapping with GPS

### 2.3 Non-Functional Requirements
- Smooth UI with <16ms frame time (60 FPS)
- Accurate cadence detection (±2 SPM)
- Low battery consumption (<5% per 30 min run)
- Responsive touch interactions (<100ms)
- Offline-first capability
- Unit test coverage >80%

---

## 3. Architecture Overview

### 3.1 Architecture Pattern
**Clean Architecture** with the following layers:

```
┌─────────────────────────────────────────┐
│         Presentation Layer              │
│  (Jetpack Compose UI + ViewModels)     │
└────────────────┬────────────────────────┘
                 │
┌────────────────▼────────────────────────┐
│          Domain Layer                   │
│  (Use Cases + Domain Models + Repos)   │
└────────────────┬────────────────────────┘
                 │
┌────────────────▼────────────────────────┐
│            Data Layer                   │
│  (Repositories + Data Sources + APIs)  │
└─────────────────────────────────────────┘
```

### 3.2 Module Structure

```
app/                          # Main application module
├── ui/                       # Compose screens
├── navigation/               # Navigation graph
└── di/                       # Dependency injection

feature/
├── running/                  # Running feature module
│   ├── presentation/         # ViewModels, UI states
│   ├── domain/              # Use cases, models
│   └── data/                # Repository implementations
├── music/                    # Music player feature
│   ├── presentation/
│   ├── domain/
│   └── data/
└── history/                  # Run history feature
    ├── presentation/
    ├── domain/
    └── data/

core/
├── common/                   # Shared utilities
├── database/                 # Room database
├── sensors/                  # Sensor management
├── audio/                    # Audio processing
├── ui/                      # Shared UI components
└── testing/                 # Test utilities

buildSrc/                     # Build configuration
```

---

## 4. Technical Design

### 4.1 Sensor Management

#### Cadence Detection Strategy
1. **Primary:** Use `TYPE_STEP_COUNTER` sensor (hardware-based)
2. **Fallback:** Use `TYPE_ACCELEROMETER` with peak detection algorithm

```kotlin
// Simplified approach
class CadenceDetector {
    - detectSteps(): Flow<StepEvent>
    - calculateCadence(): Flow<Int> // Steps per minute
    - startDetection()
    - stopDetection()
}
```

**Algorithm:**
- Collect step timestamps over a sliding window (10-15 seconds)
- Calculate average time between steps
- Convert to SPM (Steps Per Minute)
- Apply smoothing filter to reduce jitter

### 4.2 Audio Processing

#### Tempo Adjustment
Use **SoundTouch** library or **Android MediaPlayer** with speed adjustment:

```kotlin
class AudioEngine {
    - loadTrack(uri: Uri)
    - setTempo(bpm: Float) // 0.5x to 2.0x
    - play()
    - pause()
    - getCurrentPosition(): Long
}
```

**Tempo Mapping:**
- Detect original track BPM (use external library or metadata)
- Calculate speed multiplier: `target_cadence / track_bpm`
- Clamp to reasonable range (0.8x - 1.3x) to avoid distortion
- Apply smooth transitions when adjusting

### 4.3 Data Layer

#### Database Schema (Room)

**RunSession Entity:**
```kotlin
@Entity(tableName = "run_sessions")
data class RunSession(
    @PrimaryKey val id: String,
    val startTime: Long,
    val endTime: Long?,
    val distance: Double,        // meters
    val averageCadence: Int,     // SPM
    val averagePace: Double,     // min/km
    val duration: Long,          // milliseconds
    val caloriesBurned: Int,
    val trackIds: List<String>   // JSON array
)
```

**CadencePoint Entity:**
```kotlin
@Entity(tableName = "cadence_points")
data class CadencePoint(
    @PrimaryKey val id: String,
    val sessionId: String,
    val timestamp: Long,
    val cadence: Int,
    val latitude: Double?,
    val longitude: Double?
)
```

### 4.4 Key Use Cases

#### Domain Layer Use Cases:

1. **StartRunUseCase**
   - Initialize sensor monitoring
   - Start GPS tracking (if enabled)
   - Create new run session

2. **UpdateCadenceUseCase**
   - Process sensor data
   - Calculate current cadence
   - Emit cadence updates

3. **SyncMusicTempoUseCase**
   - Receive cadence updates
   - Calculate target tempo
   - Adjust audio playback speed

4. **StopRunUseCase**
   - Stop sensors and GPS
   - Save run session to database
   - Calculate final statistics

5. **GetRunHistoryUseCase**
   - Retrieve past runs from database
   - Calculate aggregated statistics

---

## 5. UI/UX Design

### 5.1 Screen Flow

```
Splash → Home → Running Session → Summary → History
                   ↓
              Music Selection
```

### 5.2 Key Screens

#### Home Screen
- Start Run button (prominent)
- Current stats widget (distance this week, total runs)
- Quick access to music library
- Recent runs list

#### Music Selection Screen
- Browse local music files
- Create/edit playlists
- Search functionality
- BPM display for each track

#### Running Screen (Main)
**Layout:**
```
┌─────────────────────────────────┐
│         🎵 Track Name           │
│         Artist Name             │
├─────────────────────────────────┤
│                                 │
│     [Large Cadence Display]     │
│          175 SPM                │
│                                 │
│    ⏱️ Time      📏 Distance     │
│    12:34        2.4 km          │
│                                 │
│    ⚡ Pace      🔥 Calories     │
│    5:15/km      185 kcal        │
│                                 │
├─────────────────────────────────┤
│    [◀◀]  [⏸️]  [▶▶]            │
│         [Stop Run]              │
└─────────────────────────────────┘
```

#### Run Summary Screen
- Completion celebration animation
- Key statistics
- Route map (if GPS enabled)
- Share functionality
- Save/discard options

#### History Screen
- Calendar view
- List of past runs
- Filters (date, distance, duration)
- Statistics charts
- Weekly/monthly aggregates

### 5.3 Design System

**Colors:**
- Primary: Electric Blue (#2196F3)
- Secondary: Neon Green (#4CAF50)
- Background: Dark (#121212)
- Surface: Dark Gray (#1E1E1E)
- Error: Red (#F44336)

**Typography:**
- Display: Roboto Bold (Cadence numbers)
- Headings: Roboto Medium
- Body: Roboto Regular
- Monospace: Roboto Mono (timers)

**Components:**
- Material 3 Design System
- Custom running-themed icons
- Animated transitions between screens
- Bottom sheet for music player controls

---

## 6. Technology Stack

### 6.1 Core Libraries

**UI & Presentation:**
- Jetpack Compose (UI framework)
- Material 3 (design system)
- Compose Navigation
- Accompanist (additional Compose utilities)

**Architecture:**
- Kotlin Coroutines (async operations)
- Kotlin Flow (reactive streams)
- Hilt (dependency injection)
- ViewModel (state management)

**Data & Storage:**
- Room (local database)
- DataStore (preferences)
- Gson/Kotlinx Serialization (JSON parsing)

**Sensors & Hardware:**
- Android Sensor Framework
- Location Services (Google Play Services)
- WorkManager (background tasks)

**Audio:**
- ExoPlayer or MediaPlayer (playback)
- Superpowered SDK or SoundTouch (tempo adjustment)
- Media Session (media controls)

**Testing:**
- JUnit 5 (unit tests)
- MockK (mocking)
- Turbine (Flow testing)
- Compose UI Test (UI tests)
- Truth (assertions)

**Quality & Tools:**
- Ktlint (code style)
- Detekt (static analysis)
- LeakCanary (memory leak detection)
- Timber (logging)

### 6.2 Gradle Plugins
- Android Gradle Plugin 8.3.0
- Kotlin 1.9.22
- Hilt 2.50
- KSP 1.9.22-1.0.17
- Gradle 8.6

---

## 7. Implementation Phases

### Phase 1: Foundation (Week 1-2)
- [ ] Set up multi-module project structure
- [ ] Configure Gradle with version catalog
- [ ] Set up Hilt dependency injection
- [ ] Implement database schema with Room
- [ ] Create base classes and utilities
- [ ] Set up CI/CD pipeline

### Phase 2: Core Functionality (Week 3-4)
- [ ] Implement sensor management (CadenceDetector)
- [ ] Build audio engine with tempo adjustment
- [ ] Create running session state machine
- [ ] Implement data repositories
- [ ] Build domain use cases
- [ ] Write unit tests for core logic

### Phase 3: UI Development (Week 5-6)
- [ ] Design and implement Compose screens
- [ ] Create navigation graph
- [ ] Build shared UI components
- [ ] Implement ViewModels with state management
- [ ] Add animations and transitions
- [ ] Implement music selection UI

### Phase 4: Integration (Week 7)
- [ ] Integrate sensors with audio engine
- [ ] Connect all features end-to-end
- [ ] Implement background service for running
- [ ] Add foreground notification
- [ ] Handle permissions properly
- [ ] Implement data persistence

### Phase 5: Polish & Testing (Week 8)
- [ ] Comprehensive testing (unit + integration + UI)
- [ ] Performance optimization
- [ ] Battery optimization
- [ ] Accessibility improvements
- [ ] Error handling and edge cases
- [ ] User feedback implementation

### Phase 6: Beta & Launch (Week 9-10)
- [ ] Internal testing
- [ ] Beta testing with target users
- [ ] Bug fixes and refinements
- [ ] App store assets preparation
- [ ] Documentation
- [ ] Release to Play Store

---

## 8. Testing Strategy

### 8.1 Unit Tests (>80% coverage)
- Domain layer (use cases, business logic)
- Data layer (repositories, data sources)
- ViewModels (state management)
- Utilities and helpers

```kotlin
// Example
class CalculateCadenceUseCaseTest {
    @Test
    fun `should calculate correct cadence from step events`() {
        // Given: steps at known intervals
        // When: calculate cadence
        // Then: assert expected SPM value
    }
}
```

### 8.2 Integration Tests
- Database operations
- Sensor data flow
- Audio engine integration
- Repository implementations

### 8.3 UI Tests
- Navigation flows
- User interactions
- Screen state rendering
- Error state handling

```kotlin
// Example
@Test
fun running_screen_displays_cadence() {
    composeTestRule.setContent {
        RunningScreen(viewModel)
    }
    composeTestRule
        .onNodeWithText("175 SPM")
        .assertIsDisplayed()
}
```

### 8.4 Manual Testing Checklist
- [ ] Real device running tests
- [ ] Different Android versions (API 26-34)
- [ ] Various screen sizes and densities
- [ ] Battery consumption monitoring
- [ ] Sensor accuracy verification
- [ ] Audio quality at different tempos
- [ ] Background service reliability

---

## 9. Performance Considerations

### 9.1 Optimization Strategies

**Sensor Processing:**
- Use hardware step counter when available
- Batch sensor events to reduce wake-ups
- Implement intelligent sampling rates
- Cache calculations in sliding window

**Audio Processing:**
- Preload next track for seamless playback
- Use efficient tempo adjustment algorithms
- Implement audio buffer management
- Offload processing to background thread

**UI Performance:**
- Minimize recomposition in Compose
- Use `remember` and `derivedStateOf` appropriately
- Lazy load lists and images
- Implement pagination for history

**Battery Optimization:**
- Use SensorManager.SENSOR_DELAY_NORMAL for step detection
- Reduce GPS frequency (every 5-10 seconds)
- Stop sensors when app is in background (except during active run)
- Use WorkManager for scheduled tasks

### 9.2 Memory Management
- Use weak references for listeners
- Clean up resources in ViewModel.onCleared()
- Implement proper lifecycle awareness
- Profile with Android Studio Profiler

---

## 10. Security & Permissions

### Required Permissions:
```xml
<!-- Essential -->
<uses-permission android:name="android.permission.ACTIVITY_RECOGNITION" />
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />

<!-- Optional -->
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
```

### Permission Handling:
- Request permissions at appropriate times
- Explain why permissions are needed
- Graceful degradation if denied
- Follow runtime permission best practices

---

## 11. Accessibility

- Screen reader support (TalkBack)
- Content descriptions for all UI elements
- Minimum touch target size (48dp)
- High contrast mode support
- Adjustable text sizes
- Audio feedback for running milestones

---

## 12. Risks & Mitigations

| Risk | Impact | Likelihood | Mitigation |
|------|--------|------------|------------|
| Inaccurate cadence detection | High | Medium | Implement fallback algorithms, calibration feature |
| Audio distortion at high tempo changes | Medium | High | Limit tempo range, use quality audio library |
| High battery drain | High | Medium | Optimize sensor usage, background processing |
| Device compatibility issues | Medium | Medium | Test on multiple devices, implement feature detection |
| Music licensing concerns | High | Low | Start with local files only, add streaming later |
| GPS accuracy in urban areas | Low | Medium | Use network location fallback |

---

## 13. Success Metrics

### Technical KPIs:
- App crash rate < 1%
- ANR (Application Not Responding) rate < 0.5%
- Cold start time < 2 seconds
- Cadence detection accuracy ±2 SPM
- Battery drain < 5% per 30 min run

### Business KPIs:
- 1000+ downloads in first month
- 4.0+ star rating on Play Store
- 40%+ day-7 retention rate
- Average session duration > 25 minutes
- 70%+ of users complete first run

---

## 14. Future Enhancements

1. **Smart Playlists:** AI-generated playlists based on preferred cadence
2. **Coaching:** Virtual coach with audio cues and training plans
3. **Social Features:** Challenge friends, share achievements
4. **Wearables:** Android Wear support, heart rate monitoring
5. **Streaming Integration:** Spotify, Apple Music, YouTube Music
6. **Advanced Analytics:** VO2 max estimation, training load analysis
7. **Gamification:** Badges, achievements, leaderboards
8. **Custom Sensors:** Connect to external foot pods, heart rate monitors

---

## 15. Resources & References

### Documentation:
- [Android Sensors Overview](https://developer.android.com/guide/topics/sensors/sensors_overview)
- [Jetpack Compose Documentation](https://developer.android.com/jetpack/compose)
- [Android Audio Focus](https://developer.android.com/guide/topics/media-apps/audio-focus)
- [Clean Architecture Blog](https://blog.cleancoder.com/uncle-bob/2012/08/13/the-clean-architecture.html)

### Libraries to Explore:
- [Superpowered Audio](https://superpowered.com/)
- [Tarsos DSP](https://github.com/JorenSix/TarsosDSP) (BPM detection)
- [ExoPlayer](https://github.com/google/ExoPlayer)
- [Accompanist](https://github.com/google/accompanist)

### Inspiration Apps:
- Strava (run tracking)
- Spotify Running (tempo matching - deprecated)
- Nike Run Club (coaching)
- RockMyRun (beat matching)

---

## 16. Team & Timeline

**Recommended Team:**
- 1-2 Android Developers
- 1 UX/UI Designer
- 1 QA Engineer (part-time)

**Timeline:** 10 weeks for MVP

**Budget Considerations:**
- Developer time: 400-500 hours
- Design: 80-100 hours
- Testing: 100-120 hours
- Audio library licenses (if commercial)
- Play Store developer account: $25

---

## Conclusion

BPM Run is a technically challenging but achievable project that combines sensor processing, audio manipulation, and modern Android development practices. By following Clean Architecture principles and maintaining a modular, testable codebase, the app will be maintainable and scalable for future enhancements.

The phased approach allows for iterative development, early testing, and user feedback incorporation. Focus on delivering a solid MVP with accurate cadence detection and smooth audio synchronization before adding advanced features.

**Next Steps:**
1. Review and approve this design document
2. Set up the development environment
3. Begin Phase 1: Foundation implementation
4. Schedule weekly progress reviews

---

