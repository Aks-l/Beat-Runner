# BeatRunner - Implementation Checklist

**Project Status**: Core Features Complete (~75% overall) | Running in Android Studio ✅

Use this checklist to track implementation progress. Items marked ✅ are complete.

**Last Updated**: December 8, 2025

**Tech Stack**: Kotlin 2.0.21 | Compose BOM 2024.11.00 | Hilt 2.53.1 | Room 2.6.1 | Media3 1.5.0 | Gradle 8.9 | AGP 8.7.3 | API 35 | Java 17

---

## Phase 1: Foundation ✅ COMPLETE

### Project Setup ✅
- ✅ Create Android Studio project
- ✅ Configure multi-module structure (10 modules)
- ✅ Set up version catalog (`gradle/libs.versions.toml`)
- ✅ Configure root `build.gradle.kts`
- ✅ Configure `settings.gradle.kts`
- ✅ Add `.gitignore` file
- ✅ Initialize Git repository
- ✅ Create Gradle wrapper files
- ✅ Configure JDK (using embedded JDK 21)

### Module Structure ✅
- ✅ Create `app` module with navigation
- ✅ Create `core:common` module
- ✅ Create `core:database` module
- ✅ Create `core:sensors` module
- ✅ Create `core:audio` module
- ✅ Create `core:ui` module
- ✅ Create `core:testing` module
- ✅ Create `feature:running` module
- ✅ Create `feature:music` module
- ✅ Create `feature:history` module

### Dependency Injection ✅
- ✅ Add Hilt dependencies (v2.53.1)
- ✅ Create `@HiltAndroidApp` application class
- ✅ Set up Hilt modules structure
- ✅ Configure Hilt in each module
- ✅ Create `DatabaseModule`
- ✅ Create `SensorModule`
- ✅ Create `AudioModule`
- ✅ Create `AppModule`
- ✅ Create `RunningModule`
- ✅ Create `MusicModule`
- ✅ Create `HistoryModule`

### Database ✅
- ✅ Design database schema
- ✅ Create `RunSessionEntity`
- ✅ Create `CadencePointEntity`
- ✅ Create `TrackEntity`
- ✅ Create DAOs (RunDao, CadenceDao, TrackDao)
- ✅ Set up Room database (BpmRunDatabase)
- ✅ Add type converters (Instant, List)
- ⚠️ Write database tests (TODO)

### Base Classes ✅
- ✅ Create base `Result` sealed class
- ✅ Create exception hierarchy
- ✅ Add common extension functions (formatting)
- ✅ Create constants object
- ✅ Set up logging (Timber)

### UI Foundation ✅
- ✅ Create Material 3 theme (BpmRunTheme)
- ✅ Define color palette (ElectricBlue, NeonGreen)
- ✅ Configure typography
- ✅ Create reusable components (CadenceDisplay, StatCard)
- ✅ Build RunningScreen UI
- ✅ Set up navigation graph with bottom nav
- ✅ Create launcher icon (placeholder)

---

## Phase 2: Core Functionality - IN PROGRESS (~70% complete)

### ✅ Audio Engine (core:audio) - IMPLEMENTED
**Status**: Fully implemented with ExoPlayer + BPM Detection
**Files**: `AudioEngine.kt`, `AudioEngineImpl.kt`, `bpm/BpmAnalyzer.kt`, `bpm/BeatDetector.kt`

- ✅ Create `AudioEngine` interface
- ✅ Create `PlaybackState` sealed interface
- ✅ Add Hilt module
- ✅ Implement `AudioEngineImpl` with ExoPlayer
  - ✅ Initialize ExoPlayer instance
  - ✅ Implement `loadTrack()` with MediaMetadataRetriever
  - ✅ Implement `setTempo()` using PlaybackParameters
  - ✅ Implement `play()`, `pause()`, `stop()`
  - ✅ Implement `seekTo()` and `getCurrentPosition()`
  - ✅ Add playback state listeners
  - ✅ Implement `release()` for cleanup
- ✅ BPM Detection implemented
  - ✅ `MetadataReader` - reads BPM from ID3/MP4 tags (JAudioTagger)
  - ✅ `BeatDetector` - energy-based audio analysis (MediaCodec)
  - ✅ `BpmAnalyzer` - metadata-first with audio analysis fallback
  - ✅ `BpmCache` interface for database caching
  - ✅ `RoomBpmCache` - Room database implementation
  - ✅ Variable tempo detection (change-point detection)
  - ✅ `BpmSegmentEntity` and `BpmSegmentDao` for segments
- ✅ Instrumentation tests for BPM detection
- ⚠️ Pitch correction TODO in `setTempo()`
- ⚠️ Audio focus handling not implemented
- ❌ Test audio quality at various speeds
- ❌ Write audio engine unit tests

---

### CRITICAL: Location Tracking - Priority 2
**Status**: ✅ COMPLETE (100% complete)
**Library**: `com.google.android.gms:play-services-location`

- ✅ Create `LocationTracker` interface
- ✅ Define `LocationData` model
- ✅ Add play-services-location dependency
- ✅ Create `LocationTrackerImpl`
  - ✅ Initialize FusedLocationProviderClient
  - ✅ Implement `startTracking()` - request location updates
  - ✅ Implement `stopTracking()` - remove updates
  - ✅ Implement `getLocationFlow()` - emit location updates
  - ✅ Implement `isAvailable()` - check GPS availability
  - ✅ Calculate distance between coordinates (Location.distanceBetween)
  - ✅ Calculate pace (min/km)
- ✅ Handle location permissions (ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
- ✅ Update RunningViewModel to use LocationTracker
- ⚠️ Update RunningScreen to display distance/pace (ViewModel ready, UI needs update)
- ❌ Write location tests

---

### ✅ Cadence Detection - IMPLEMENTED
**Status**: Full implementation with step detector + accelerometer fallback (90% complete)
**Files**: `CadenceDetector.kt`, `CadenceDetectorImpl.kt`
**Cadence Range**: 60-220 SPM (defined in `Constants.kt`)

- ✅ Create `CadenceDetector` interface
- ✅ Create `CadenceData` model (with confidence score)
- ✅ Implement `CadenceDetectorImpl`
  - ✅ Step detector sensor (TYPE_STEP_DETECTOR)
  - ✅ Step counter sensor fallback (TYPE_STEP_COUNTER)
  - ✅ Accelerometer fallback with peak detection
- ✅ Add sliding window algorithm (Constants.CADENCE_WINDOW_SIZE)
- ✅ Add Hilt binding as Singleton
- ✅ Centralized cadence ranges via Constants (MIN_CADENCE=60, MAX_CADENCE=220)
- ⚠️ Accelerometer detection needs calibration/testing
- ⚠️ Step threshold hardcoded (12.0f)
- ❌ Write comprehensive sensor tests

---

### ✅ BPM Synchronization Algorithm - IMPLEMENTED
**Status**: Implemented in RunningViewModel (95% complete)
**Location**: `RunningViewModel.kt`

- ✅ Tempo sync algorithm implemented
  - ✅ Calculate tempo multiplier (cadence / trackBpm)
  - ✅ Configurable min/max tempo (0.5x - 1.2x)
  - ✅ Default tempo when stopped (0.5x)
- ✅ Smooth tempo transitions via `startTempoSmoother()`
  - ✅ Exponential smoothing (alpha = 0.15)
  - ✅ 100ms update interval
- ✅ User toggle for tempo match on/off
- ✅ Uses actual detected track BPM (not hardcoded 120)
- ⚠️ Should be extracted to `TempoSyncManager` class
- ⚠️ Min/max tempo hardcoded - should be user configurable
- ❌ Fine-tune responsiveness vs stability

---

### ✅ Foreground Service - IMPLEMENTED
**Status**: Fully implemented (95% complete)
**Files**: `RunningService.kt`

- ✅ Create `RunningService` with @AndroidEntryPoint
- ✅ Implement foreground service type (HEALTH)
- ✅ Notification channel and persistent notification
- ✅ Service actions (START, PAUSE, RESUME, STOP)
- ✅ Integrate CadenceDetector (observes cadence flow)
- ✅ Update notification with real-time cadence
- ✅ Companion object helper methods
- ✅ Service declared in AndroidManifest.xml
- ⚠️ Missing notification icon (uses system placeholder)
- ⚠️ No wake lock management
- ❌ Add distance to notification when LocationTracker ready

---

## Phase 3: Feature Development - IN PROGRESS (~40% complete)

### ⚠️ Music Library (feature:music) - PARTIAL
**Status**: ViewModel + Screen structure exists, repository incomplete (40% complete)
**Files**: `MusicSelectionScreen.kt`, `MusicSelectionViewModel.kt`, `MusicRepository.kt`

- ✅ Create `MusicSelectionScreen` composable
- ✅ Create `MusicSelectionViewModel` with state management
- ✅ Create `MusicRepository` interface
- ✅ Create `MusicTrack` domain model
- ✅ Create `MusicRepositoryImpl` (basic structure)
- ✅ Create `MusicModule` for DI
- ✅ Wire navigation (track selection → RunningViewModel)
- ⚠️ `MusicRepositoryImpl` returns empty/mock data
- ❌ MediaStore scanning not implemented
- ❌ BPM detection not implemented
- ❌ Storage permission handling
- ❌ Search functionality

---

### ✅ Playlist Management - IMPLEMENTED
**Status**: Full playlist creation and playback (95% complete)
**Files**: `Playlist.kt`, `PlaylistRepository.kt`, `CreatePlaylistScreen.kt`, `PlaylistDetailScreen.kt`

- ✅ Create `Playlist` domain model
- ✅ Create `PlaylistEntity`, `PlaylistTrackCrossRef` entities
- ✅ Create `PlaylistDao` with full CRUD operations
- ✅ Update `BpmRunDatabase` (v3) with playlist tables
- ✅ Create `PlaylistRepository` interface and implementation
- ✅ Create `CreatePlaylistScreen` with track selection
- ✅ Create `CreatePlaylistViewModel`
- ✅ Update `MusicSelectionScreen` with Tracks/Playlists tabs
- ✅ Create `PlaylistDetailScreen` with playback controls
- ✅ Create `PlaylistDetailViewModel`
- ✅ Extend `AudioEngine` with queue management
  - ✅ `loadPlaylist()`, `skipToNext()`, `skipToPrevious()`
  - ✅ Shuffle and repeat mode support
  - ✅ Auto-advance on track completion
- ✅ Add navigation routes for playlist screens
- ⚠️ Playlist reordering not implemented
- ⚠️ Playlist export/import not implemented

---

### ⚠️ History Screen (feature:history) - PARTIAL
**Status**: ViewModel + Screen structure exists (40% complete)
**Files**: `HistoryScreen.kt`, `HistoryViewModel.kt`, `HistoryRepository.kt`

- ✅ Create `HistoryScreen` composable
- ✅ Create `HistoryViewModel` with state management
- ✅ Create `HistoryRepository` interface
- ✅ Create `HistoricalRun` and `RunStatistics` models
- ✅ Create `HistoryRepositoryImpl` (basic structure)
- ✅ Delete run functionality in ViewModel
- ⚠️ `HistoryRepositoryImpl` needs proper implementation
- ❌ Run list UI (LazyColumn)
- ❌ Statistics cards
- ❌ Charts integration (Vico library)
- ❌ RunDetailScreen

---

### ❌ Run Summary Screen - NOT STARTED
**Status**: Navigation route exists, no implementation (5% complete)

- ✅ Navigation route defined (`summary/{sessionId}`)
- ❌ Create `SummaryScreen` composable
- ❌ Create `SummaryViewModel`
- ❌ Load session data from database
- ❌ Display final statistics
- ❌ Share functionality
- ❌ Celebration animation

---

### ✅ Running Screen - COMPLETE
**Status**: Full UI with music controls (95% complete)
**Files**: `RunningScreen.kt`, `RunningViewModel.kt`

- ✅ Screen layout with sections
- ✅ Large cadence display (CadenceDisplay component)
- ✅ Statistics cards (Time, Distance, Pace, Calories)
- ✅ Music player controls (prev, play/pause, next)
- ✅ Track progress bar
- ✅ Tempo match toggle switch
- ✅ Start/Stop/Pause buttons
- ✅ Real-time timer (1-second updates)
- ✅ Session lifecycle (create, pause, stop)
- ✅ Distance/pace from LocationTracker
- ✅ Calorie calculation (movement-based)
- ❌ UI animations

---

### ✅ Navigation - COMPLETE
**Status**: Bottom navigation with 3 tabs (100% complete)
**Files**: `BpmRunNavGraph.kt`

- ✅ Screen sealed class with routes
- ✅ Bottom navigation bar (Run, Music, History)
- ✅ NavHost with all destinations
- ✅ Shared RunningViewModel across destinations
- ✅ Track selection → loadMusic integration
- ✅ Summary route with sessionId argument

---

## Phase 4: Integration & Services - IN PROGRESS (~30% complete)

### ⚠️ Permission Handling - MOSTLY COMPLETE
**Status**: Runtime permissions requested on app start

- ✅ ACTIVITY_RECOGNITION declared and requested
- ✅ READ_EXTERNAL_STORAGE (maxSdk 32)
- ✅ READ_MEDIA_AUDIO (Android 13+) requested
- ✅ FOREGROUND_SERVICE + FOREGROUND_SERVICE_HEALTH
- ✅ POST_NOTIFICATIONS requested
- ✅ ACCESS_FINE_LOCATION declared and requested
- ✅ ACCESS_COARSE_LOCATION declared and requested
- ✅ Runtime permission requests in MainActivity
- ✅ Permission status checked on app resume
- ⚠️ No permission rationale dialogs
- ⚠️ Basic graceful degradation (error messages shown)

---

### ✅ Settings/Preferences - IMPLEMENTED
**Status**: Complete with DataStore (100% complete)
**Files**: `SettingsScreen.kt`, `SettingsViewModel.kt`, `SettingsRepository.kt`, `UserSettings.kt`

- ✅ DataStore integration for persistence
- ✅ SettingsScreen with full UI
- ✅ SettingsViewModel with state management
- ✅ SettingsRepository for data access
- ✅ User configurable options:
  - ✅ Theme mode (System/Light/Dark)
  - ✅ Default target BPM
  - ✅ Tempo match enabled by default
  - ✅ Keep screen on during runs
- ✅ Settings flow integrated with app theme
- ✅ Navigation to settings from bottom bar

---

## Phase 5: Polish & Advanced - NOT STARTED

### UI/UX Polish
- ❌ Proper launcher icon
- ❌ Splash screen
- ❌ Animations and transitions
- ❌ Empty/Loading/Error states
- ❌ Accessibility improvements
- ✅ Landscape mode support (responsive layouts)

---

## Phase 6: Testing & Release - IN PROGRESS

### Unit Tests
- ✅ BPM Analyzer tests (metadata reading, audio analysis fallback, error handling)
- ✅ Location Tracker tests (availability, distance tracking, pace calculation)
- ⚠️ Unit tests for ViewModels (partial)
- ❌ Unit tests for repositories
- ❌ Integration tests for database
- ❌ UI tests for screens

### Test Infrastructure
- ✅ Robolectric for Android unit tests
- ✅ MockK for mocking dependencies
- ✅ Coroutines test support
- ✅ `returnDefaultValues = true` for Android stubs

### Test Coverage by Module
| Module | Tests | Status |
|--------|-------|--------|
| `core:audio` | 7 tests | ✅ Passing |
| `core:sensors` | 15 tests | ✅ Passing |
| `core:database` | - | ❌ Not implemented |
| `feature:running` | - | ❌ Not implemented |
| `feature:music` | - | ❌ Not implemented |

---

## Overall Progress Summary

### Completion by Phase
- ✅ **Phase 1: Foundation** - 100% Complete
- ✅ **Phase 2: Core Functionality** - 95% Complete
- ⚠️ **Phase 3: Feature Development** - 70% Complete
- ✅ **Phase 4: Integration & Services** - 85% Complete
- ⚠️ **Phase 5: Polish & Advanced** - 15% Complete
- ⚠️ **Phase 6: Testing & Release** - 40% Complete

**Overall Completion**: ~75%

### What's Working Now
1. ✅ App builds and runs
2. ✅ Navigation between screens (4 tabs: Run, Music, History, Settings)
3. ✅ Cadence detection (step sensors + accelerometer fallback)
4. ✅ Audio playback with tempo adjustment (0.5x-2.0x)
5. ✅ Tempo sync to cadence (with smooth transitions)
6. ✅ BPM detection (metadata + audio analysis)
7. ✅ Foreground service for background operation
8. ✅ Session persistence to database
9. ✅ Music file selection from device
10. ✅ Location tracking (distance, pace)
11. ✅ Calorie calculation
12. ✅ Playlist creation and playback
13. ✅ Shuffle and repeat modes
14. ✅ Settings with theme selection
15. ✅ Runtime permission handling
16. ✅ Responsive layouts (portrait/landscape)

### Critical Gaps for MVP
1. ❌ Run summary screen
2. ❌ History display with real data
3. ⚠️ Unit test coverage

---

## Recommended Next Steps (Priority Order)

### Sprint 1: MVP Completion (1 week)
1. Create Summary screen
2. Complete History screen with real data
3. Final UI polish

### Sprint 2: Testing & Release (1 week)
1. Core unit tests
2. Manual device testing
3. Bug fixes
4. Documentation cleanup

---

## Resources & Libraries to Add

```kotlin
// Add to gradle/libs.versions.toml

[versions]
accompanist = "0.32.0"
playServicesLocation = "21.0.1"
vico = "1.13.1"

[libraries]
# Location
play-services-location = { group = "com.google.android.gms", name = "play-services-location", version.ref = "playServicesLocation" }

# Permissions (Compose-friendly)
accompanist-permissions = { group = "com.google.accompanist", name = "accompanist-permissions", version.ref = "accompanist" }

# Charts (optional, for history)
vico-compose = { group = "com.patrykandpatrick.vico", name = "compose", version.ref = "vico" }
```

---

## Related Documents

- **GITHUB_ISSUES.md** - Detailed issue descriptions for GitHub issue board
- **.github/copilot-instructions.md** - AI coding agent instructions
- **docs/design/ARCHITECTURE.md** - Architecture documentation
- **docs/guides/IMPLEMENTATION_GUIDE.md** - Implementation patterns

---

## Known Issues

| Priority | Issue | Status |
|----------|-------|--------|
| Low | Notification uses placeholder icon | Needs design |
| Low | Accelerometer threshold hardcoded | Needs calibration |
| Low | No permission rationale dialogs | Could improve UX |

---

**Document Version**: 4.0  
**Last Updated**: December 8, 2025
