# BPM Run - Project Summary

## 📱 What We're Building

An Android app that automatically syncs music tempo with your running pace using device sensors - helping runners maintain optimal cadence and enjoy a more immersive workout experience.

---

## 🎯 Core Features

### MVP (Version 1.0)
✅ **Real-time Cadence Detection** - Uses accelerometer/step counter  
✅ **Automatic Music Sync** - Adjusts playback speed to match pace  
✅ **Run Tracking** - Distance, duration, pace, calories  
✅ **Run History** - Save and review past workouts  
✅ **Local Music Playback** - Play from device library  

### Future Enhancements
🔮 Spotify/Streaming integration  
🔮 Training programs & coaching  
🔮 Social features & challenges  
🔮 Wearable device support  
🔮 Advanced analytics  

---

## Architecture

### Clean Architecture + MVVM + Multi-Module

```
┌──────────────────────────────────────────────┐
│           PRESENTATION LAYER                 │
│  ┌─────────────────────────────────────┐    │
│  │  Jetpack Compose UI + ViewModels    │    │
│  └─────────────────────────────────────┘    │
└────────────────┬─────────────────────────────┘
                 │ Uses
                 ▼
┌──────────────────────────────────────────────┐
│             DOMAIN LAYER                     │
│  ┌─────────────────────────────────────┐    │
│  │  Use Cases + Models + Interfaces    │    │
│  └─────────────────────────────────────┘    │
└────────────────┬─────────────────────────────┘
                 │ Implements
                 ▼
┌──────────────────────────────────────────────┐
│              DATA LAYER                      │
│  ┌─────────────────────────────────────┐    │
│  │  Repositories + Room + Sensors      │    │
│  └─────────────────────────────────────┘    │
└──────────────────────────────────────────────┘
```

### Module Organization

```
app/                    → Main application & navigation
├── feature/
│   ├── running/        → Running session feature
│   ├── music/          → Music player & library
│   └── history/        → Run history & stats
└── core/
    ├── common/         → Shared utilities
    ├── database/       → Room persistence
    ├── sensors/        → Cadence detection
    ├── audio/          → Audio engine
    └── ui/             → Design system
```

---

## Technology Stack

### Core Technologies
- **Language:** Kotlin 1.9+
- **UI Framework:** Jetpack Compose
- **Min SDK:** 26 (Android 8.0)
- **Target SDK:** 34 (Android 14)

### Key Libraries
| Purpose | Library |
|---------|---------|
| UI | Jetpack Compose + Material 3 |
| Architecture | ViewModel + Lifecycle |
| DI | Hilt |
| Async | Coroutines + Flow |
| Database | Room |
| Audio | ExoPlayer / Superpowered |
| Testing | JUnit5 + MockK + Turbine |

---

## Key Components

### 1. CadenceDetector
**Purpose:** Detect runner's steps per minute

```kotlin
interface CadenceDetector {
    fun startDetection()
    fun stopDetection()
    fun getCadenceFlow(): Flow<CadenceData>
}
```

**How it works:**
1. Uses hardware step counter (preferred)
2. Falls back to accelerometer peak detection
3. Calculates SPM over sliding 10-15 second window
4. Applies smoothing filter for stability

**Accuracy Target:** ±2 SPM

---

### 2. AudioEngine
**Purpose:** Play music with tempo adjustment

```kotlin
interface AudioEngine {
    suspend fun loadTrack(uri: Uri): Result<Track>
    fun setTempo(multiplier: Float)  // 0.5x - 2.0x
    fun play()
    fun pause()
}
```

**How it works:**
1. Load track from device storage
2. Detect original BPM (or use metadata)
3. Calculate tempo multiplier: `targetCadence / (trackBPM * 2)`
4. Apply speed adjustment (clamped to 0.8x - 1.3x)
5. Smooth transitions to avoid audio glitches

---

### 3. RunTracker
**Purpose:** Track workout metrics

**Metrics Tracked:**
- Distance (GPS + cadence estimation)
- Duration (real-time)
- Pace (min/km)
- Cadence (current, avg, max)
- Calories (estimated from distance/weight)
- Route (optional GPS tracking)

---

## User Interface

### Screen Flow
```
Home Screen
    ↓
Music Selection
    ↓
Running Screen ← (Main Activity)
    ↓
Summary Screen
    ↓
History Screen
```

### Running Screen (Primary UI)

```
┌─────────────────────────────────────┐
│     🎵 Track Name - Artist          │
├─────────────────────────────────────┤
│                                     │
│       ┌─────────────────┐           │
│       │                 │           │
│       │    175 SPM      │  ← Large  │
│       │                 │           │
│       └─────────────────┘           │
│                                     │
│   ⏱️ 12:34      📏 2.4 km           │
│   ⚡ 5:15/km    🔥 185 cal          │
│                                     │
├─────────────────────────────────────┤
│      [⏮️] [⏸️] [⏭️]                 │
│        [🛑 Stop Run]                │
└─────────────────────────────────────┘
```

### Design System
- **Color Scheme:** Dark theme with electric blue accents
- **Typography:** Roboto family
- **Components:** Material 3 design system
- **Animations:** Smooth transitions, real-time updates

---

## Testing Strategy

### Coverage Goals
- **Unit Tests:** >80% coverage
- **Integration Tests:** Critical paths
- **UI Tests:** Key user flows
- **Manual Tests:** Real device running

### Test Pyramid
```
        /\
       /  \     UI Tests (10%)
      /────\
     /      \   Integration Tests (20%)
    /────────\
   /          \ Unit Tests (70%)
  /────────────\
```

### Example Test
```kotlin
@Test
fun `should calculate correct cadence from step events`() = runTest {
    // Given: Known step timestamps
    val detector = CadenceDetectorImpl(sensorManager)
    
    // When: Steps at 175 SPM
    repeat(10) { 
        detector.addStep(System.currentTimeMillis())
        delay(343) // 175 SPM = 343ms per step
    }
    
    // Then: Cadence should be approximately 175
    val cadence = detector.getCadenceFlow().first()
    assertEquals(175, cadence.cadence, delta = 2)
}
```

---

## Performance Requirements

### Technical KPIs
| Metric | Target | Critical |
|--------|--------|----------|
| Cadence Accuracy | ±2 SPM | ✅ Yes |
| Battery (30min) | <5% drain | ✅ Yes |
| Cold Start | <2 seconds | ⚠️ Important |
| Frame Rate | 60 FPS | ⚠️ Important |
| Crash Rate | <1% | ✅ Yes |

### Optimization Strategies
- Use hardware sensors when available
- Efficient sensor polling rates
- Background processing with foreground service
- Minimal GPS usage (5-10 second intervals)
- Compose recomposition optimization

---

## Permissions

### Required
```xml
<uses-permission android:name="android.permission.ACTIVITY_RECOGNITION" />
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
```

### Optional
```xml
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
```

### Handling Strategy
- Request at appropriate time (just-in-time)
- Show rationale dialogs
- Graceful degradation if denied
- Settings deep-link for manual grant

---

## Development Timeline

### Phase 1: Foundation (Week 1-2)
- [x] Project structure setup
- [x] Module configuration
- [x] Database schema
- [x] Base classes

### Phase 2: Core Logic (Week 3-4)
- [ ] Sensor management
- [ ] Audio engine
- [ ] Use cases
- [ ] Repositories

### Phase 3: UI Development (Week 5-6)
- [ ] Compose screens
- [ ] Navigation
- [ ] ViewModels
- [ ] Design system

### Phase 4: Integration (Week 7)
- [ ] End-to-end integration
- [ ] Background service
- [ ] Permissions
- [ ] Data persistence

### Phase 5: Testing & Polish (Week 8)
- [ ] Comprehensive testing
- [ ] Performance optimization
- [ ] Bug fixes
- [ ] Accessibility

### Phase 6: Launch (Week 9-10)
- [ ] Beta testing
- [ ] Play Store assets
- [ ] Documentation
- [ ] Release

**Total Duration:** 10 weeks for MVP

---

## Success Metrics

### Technical Metrics
✅ App crash rate < 1%  
✅ ANR rate < 0.5%  
✅ Cold start < 2 seconds  
✅ 80%+ test coverage  

### Business Metrics
🎯 1000+ downloads (Month 1)  
🎯 4.0+ star rating  
🎯 40%+ D7 retention  
🎯 25+ min avg session  

---

## Getting Started

### Quick Setup (5 minutes)

1. **Clone & Open**
   ```powershell
   git clone <repo-url>
   cd BPM_RUN
   # Open in Android Studio
   ```

2. **Sync Dependencies**
   - Android Studio will auto-sync Gradle
   - Wait for downloads to complete

3. **Run on Device/Emulator**
   - Click Run (▶️)
   - Select target device
   - App launches!

### Next Steps
1. Read [ARCHITECTURE.md](ARCHITECTURE.md) for detailed design
2. Review [API_REFERENCE.md](API_REFERENCE.md) for interfaces
3. Check [IMPLEMENTATION_GUIDE.md](IMPLEMENTATION_GUIDE.md) for examples
4. Follow [QUICK_START.md](QUICK_START.md) for setup details

---

## Documentation Index

| Document | Purpose |
|----------|---------|
| **README.md** | Project overview & getting started |
| **PROJECT_PLAN.md** | Comprehensive planning & design |
| **ARCHITECTURE.md** | Technical architecture details |
| **API_REFERENCE.md** | Interface specifications |
| **IMPLEMENTATION_GUIDE.md** | Code examples & patterns |
| **QUICK_START.md** | Setup instructions |
| **PROJECT_SUMMARY.md** | This document! |

---

## Key Concepts

### Clean Architecture Benefits
✅ **Testability** - Easy to write unit tests  
✅ **Maintainability** - Clear separation of concerns  
✅ **Scalability** - Add features without breaking existing code  
✅ **Reusability** - Share code across modules  

### MVVM Pattern
```
View (Compose) → ViewModel → Use Case → Repository → Data Source
     ↑──────────────┘
  (observes State)
```

### Unidirectional Data Flow
```
User Action → Intent → State Update → UI Render
```

---

## Development Best Practices

### Code Quality
- Follow Kotlin coding conventions
- Use meaningful variable names
- Write self-documenting code
- Add comments for complex logic
- Keep functions small (<20 lines)

### Git Workflow
```
main (production)
  ↑
develop (integration)
  ↑
feature/xyz (development)
```

### Testing Approach
1. Write failing test
2. Implement minimal code
3. Make test pass
4. Refactor
5. Repeat (TDD)

---

## Contributing Guidelines

### Before Starting
1. Check existing issues
2. Create feature branch
3. Follow code style
4. Write tests
5. Update docs

### Pull Request Process
1. Ensure tests pass
2. Add description
3. Link related issues
4. Request review
5. Address feedback

---

## Support & Contact

- **Issues:** GitHub Issues
- **Discussions:** GitHub Discussions
- **Email:** your.email@example.com
- **Docs:** `/docs` folder

---

## Project Goals

### Primary Goals
1. ✅ Accurate cadence detection (±2 SPM)
2. ✅ Smooth music synchronization
3. ✅ Intuitive, beautiful UI
4. ✅ Reliable data persistence
5. ✅ Battery-efficient operation

### Secondary Goals
1. Wearable integration
2. Streaming service support
3. Training programs
4. Advanced analytics
5. Social features

---

## Innovation Points

### What Makes This Special?
1. **Real-time Sync** - Instant music adjustment
2. **Smart Algorithm** - Learns your running style
3. **Battery Optimized** - Won't drain your phone
4. **Offline First** - Works without internet
5. **Privacy Focused** - Your data stays local

### Technical Challenges
1. Accurate step detection across devices
2. Audio tempo without quality loss
3. Battery optimization
4. Real-time UI updates
5. Comprehensive testing

---

## Project Status

### Current Phase
**Phase 1: Foundation** ✅ Documentation Complete

### Next Milestones
- [ ] Module setup complete
- [ ] Core sensors implemented
- [ ] Audio engine working
- [ ] First screen rendered
- [ ] Alpha release

---

## Learning Resources

### Android Development
- [Android Developers](https://developer.android.com/)
- [Jetpack Compose Pathway](https://developer.android.com/courses/jetpack-compose/course)
- [Kotlin Documentation](https://kotlinlang.org/docs/home.html)

### Architecture
- [Clean Architecture (Uncle Bob)](https://blog.cleancoder.com/uncle-bob/2012/08/13/the-clean-architecture.html)
- [Guide to App Architecture](https://developer.android.com/topic/architecture)
- [Now in Android App](https://github.com/android/nowinandroid)

### Audio Processing
- [Superpowered SDK](https://superpowered.com/)
- [ExoPlayer Guide](https://exoplayer.dev/)
- [Android Audio Focus](https://developer.android.com/guide/topics/media-apps/audio-focus)

---

