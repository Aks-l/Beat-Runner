# BPM Run - Project File Structure

This document shows the complete file structure for the BPM Run project.

---

## 📁 Complete Directory Structure

```
BPM_RUN/
│
├── 📄 README.md                          # Project overview
├── 📄 PROJECT_PLAN.md                    # Comprehensive planning
├── 📄 ARCHITECTURE.md                    # Architecture documentation
├── 📄 API_REFERENCE.md                   # API specifications
├── 📄 IMPLEMENTATION_GUIDE.md            # Implementation examples
├── 📄 QUICK_START.md                     # Setup guide
├── 📄 PROJECT_SUMMARY.md                 # Visual summary
├── 📄 CHECKLIST.md                       # Implementation checklist
├── 📄 .gitignore                         # Git ignore rules
├── 📄 settings.gradle.kts                # Gradle settings
├── 📄 build.gradle.kts                   # Root build file
├── 📄 gradle.properties                  # Gradle properties
│
├── 📁 gradle/
│   └── 📄 libs.versions.toml             # Version catalog
│
├── 📁 docs/                              # Additional documentation
│   ├── 📄 TESTING.md                     # Testing guide
│   ├── 📄 DEVELOPMENT.md                 # Development workflow
│   └── 📄 DEPLOYMENT.md                  # Deployment guide
│
├── 📁 buildSrc/                          # Build configuration
│   ├── 📄 build.gradle.kts
│   └── 📁 src/main/kotlin/
│       ├── 📄 AndroidLibraryPlugin.kt
│       └── 📄 Dependencies.kt
│
├── 📁 app/                               # Main application module
│   ├── 📄 build.gradle.kts
│   ├── 📄 proguard-rules.pro
│   └── 📁 src/
│       ├── 📁 main/
│       │   ├── 📄 AndroidManifest.xml
│       │   ├── 📁 java/com/bpmrun/app/
│       │   │   ├── 📄 BpmRunApplication.kt
│       │   │   ├── 📄 MainActivity.kt
│       │   │   ├── 📁 di/
│       │   │   │   ├── 📄 AppModule.kt
│       │   │   │   └── 📄 ViewModelModule.kt
│       │   │   └── 📁 navigation/
│       │   │       ├── 📄 BpmRunNavGraph.kt
│       │   │       └── 📄 Screen.kt
│       │   └── 📁 res/
│       │       ├── 📁 values/
│       │       │   ├── 📄 strings.xml
│       │       │   ├── 📄 themes.xml
│       │       │   └── 📄 colors.xml
│       │       ├── 📁 drawable/
│       │       └── 📁 mipmap/
│       ├── 📁 test/
│       │   └── 📁 java/com/bpmrun/app/
│       │       └── 📄 ExampleUnitTest.kt
│       └── 📁 androidTest/
│           └── 📁 java/com/bpmrun/app/
│               └── 📄 ExampleInstrumentedTest.kt
│
├── 📁 core/
│   │
│   ├── 📁 common/                        # Shared utilities
│   │   ├── 📄 build.gradle.kts
│   │   └── 📁 src/main/java/com/bpmrun/core/common/
│   │       ├── 📁 util/
│   │       │   ├── 📄 Extensions.kt
│   │       │   ├── 📄 DateUtils.kt
│   │       │   └── 📄 FormatUtils.kt
│   │       ├── 📁 result/
│   │       │   └── 📄 Result.kt
│   │       ├── 📁 exception/
│   │       │   └── 📄 BpmRunException.kt
│   │       └── 📁 constants/
│   │           └── 📄 Constants.kt
│   │
│   ├── 📁 database/                      # Room database
│   │   ├── 📄 build.gradle.kts
│   │   └── 📁 src/main/java/com/bpmrun/core/database/
│   │       ├── 📄 BpmRunDatabase.kt
│   │       ├── 📁 dao/
│   │       │   ├── 📄 RunDao.kt
│   │       │   ├── 📄 CadenceDao.kt
│   │       │   └── 📄 TrackDao.kt
│   │       ├── 📁 entity/
│   │       │   ├── 📄 RunSessionEntity.kt
│   │       │   ├── 📄 CadencePointEntity.kt
│   │       │   └── 📄 TrackEntity.kt
│   │       ├── 📁 converter/
│   │       │   └── 📄 Converters.kt
│   │       └── 📁 migration/
│   │           └── 📄 Migrations.kt
│   │
│   ├── 📁 sensors/                       # Sensor management
│   │   ├── 📄 build.gradle.kts
│   │   └── 📁 src/
│   │       ├── 📁 main/java/com/bpmrun/core/sensors/
│   │       │   ├── 📁 cadence/
│   │       │   │   ├── 📄 CadenceDetector.kt
│   │       │   │   ├── 📄 CadenceDetectorImpl.kt
│   │       │   │   ├── 📄 StepCounterDetector.kt
│   │       │   │   ├── 📄 AccelerometerDetector.kt
│   │       │   │   └── 📄 CadenceData.kt
│   │       │   ├── 📁 location/
│   │       │   │   ├── 📄 LocationTracker.kt
│   │       │   │   └── 📄 LocationTrackerImpl.kt
│   │       │   └── 📁 di/
│   │       │       └── 📄 SensorModule.kt
│   │       └── 📁 test/java/com/bpmrun/core/sensors/
│   │           └── 📄 CadenceDetectorTest.kt
│   │
│   ├── 📁 audio/                         # Audio engine
│   │   ├── 📄 build.gradle.kts
│   │   └── 📁 src/
│   │       ├── 📁 main/java/com/bpmrun/core/audio/
│   │       │   ├── 📄 AudioEngine.kt
│   │       │   ├── 📄 AudioEngineImpl.kt
│   │       │   ├── 📄 BpmDetector.kt
│   │       │   ├── 📄 PlaybackState.kt
│   │       │   ├── 📄 Track.kt
│   │       │   └── 📁 di/
│   │       │       └── 📄 AudioModule.kt
│   │       └── 📁 test/java/com/bpmrun/core/audio/
│   │           └── 📄 AudioEngineTest.kt
│   │
│   ├── 📁 ui/                            # Shared UI components
│   │   ├── 📄 build.gradle.kts
│   │   └── 📁 src/main/java/com/bpmrun/core/ui/
│   │       ├── 📁 theme/
│   │       │   ├── 📄 Color.kt
│   │       │   ├── 📄 Typography.kt
│   │       │   ├── 📄 Theme.kt
│   │       │   └── 📄 Shape.kt
│   │       ├── 📁 components/
│   │       │   ├── 📄 CadenceDisplay.kt
│   │       │   ├── 📄 StatCard.kt
│   │       │   ├── 📄 RunControls.kt
│   │       │   ├── 📄 MusicPlayer.kt
│   │       │   ├── 📄 EmptyState.kt
│   │       │   ├── 📄 ErrorState.kt
│   │       │   └── 📄 LoadingState.kt
│   │       ├── 📁 icons/
│   │       │   └── 📄 BpmRunIcons.kt
│   │       └── 📁 util/
│   │           ├── 📄 Modifiers.kt
│   │           └── 📄 PreviewData.kt
│   │
│   └── 📁 testing/                       # Test utilities
│       ├── 📄 build.gradle.kts
│       └── 📁 src/main/java/com/bpmrun/core/testing/
│           ├── 📄 FakeRepository.kt
│           ├── 📄 TestData.kt
│           └── 📄 CoroutineTestRule.kt
│
├── 📁 feature/
│   │
│   ├── 📁 running/                       # Running feature
│   │   ├── 📄 build.gradle.kts
│   │   └── 📁 src/
│   │       ├── 📁 main/java/com/bpmrun/feature/running/
│   │       │   ├── 📁 presentation/
│   │       │   │   ├── 📄 RunningScreen.kt
│   │       │   │   ├── 📄 RunningViewModel.kt
│   │       │   │   ├── 📄 RunningState.kt
│   │       │   │   ├── 📄 RunningEvent.kt
│   │       │   │   └── 📁 components/
│   │       │   │       ├── 📄 RunningHeader.kt
│   │       │   │       ├── 📄 StatsSection.kt
│   │       │   │       └── 📄 ControlsSection.kt
│   │       │   ├── 📁 domain/
│   │       │   │   ├── 📁 model/
│   │       │   │   │   ├── 📄 RunSession.kt
│   │       │   │   │   ├── 📄 SessionSummary.kt
│   │       │   │   │   └── 📄 RunStatistics.kt
│   │       │   │   ├── 📁 repository/
│   │       │   │   │   └── 📄 RunRepository.kt
│   │       │   │   └── 📁 usecase/
│   │       │   │       ├── 📄 StartRunUseCase.kt
│   │       │   │       ├── 📄 StopRunUseCase.kt
│   │       │   │       ├── 📄 UpdateCadenceUseCase.kt
│   │       │   │       └── 📄 SyncMusicTempoUseCase.kt
│   │       │   ├── 📁 data/
│   │       │   │   ├── 📁 repository/
│   │       │   │   │   └── 📄 RunRepositoryImpl.kt
│   │       │   │   └── 📁 mapper/
│   │       │   │       └── 📄 RunSessionMapper.kt
│   │       │   ├── 📁 service/
│   │       │   │   └── 📄 RunningService.kt
│   │       │   └── 📁 di/
│   │       │       └── 📄 RunningModule.kt
│   │       └── 📁 test/java/com/bpmrun/feature/running/
│   │           ├── 📄 RunningViewModelTest.kt
│   │           ├── 📄 StartRunUseCaseTest.kt
│   │           └── 📄 RunRepositoryTest.kt
│   │
│   ├── 📁 music/                         # Music feature
│   │   ├── 📄 build.gradle.kts
│   │   └── 📁 src/
│   │       ├── 📁 main/java/com/bpmrun/feature/music/
│   │       │   ├── 📁 presentation/
│   │       │   │   ├── 📄 MusicSelectionScreen.kt
│   │       │   │   ├── 📄 MusicViewModel.kt
│   │       │   │   ├── 📄 MusicState.kt
│   │       │   │   └── 📁 components/
│   │       │   │       ├── 📄 TrackList.kt
│   │       │   │       ├── 📄 TrackItem.kt
│   │       │   │       └── 📄 PlaylistEditor.kt
│   │       │   ├── 📁 domain/
│   │       │   │   ├── 📁 model/
│   │       │   │   │   ├── 📄 Playlist.kt
│   │       │   │   │   └── 📄 MusicLibrary.kt
│   │       │   │   ├── 📁 repository/
│   │       │   │   │   └── 📄 MusicRepository.kt
│   │       │   │   └── 📁 usecase/
│   │       │   │       ├── 📄 ScanMusicLibraryUseCase.kt
│   │       │   │       ├── 📄 CreatePlaylistUseCase.kt
│   │       │   │       └── 📄 SearchTracksUseCase.kt
│   │       │   ├── 📁 data/
│   │       │   │   ├── 📁 repository/
│   │       │   │   │   └── 📄 MusicRepositoryImpl.kt
│   │       │   │   ├── 📁 scanner/
│   │       │   │   │   └── 📄 MusicScanner.kt
│   │       │   │   └── 📁 mapper/
│   │       │   │       └── 📄 TrackMapper.kt
│   │       │   └── 📁 di/
│   │       │       └── 📄 MusicModule.kt
│   │       └── 📁 test/java/com/bpmrun/feature/music/
│   │           └── 📄 MusicViewModelTest.kt
│   │
│   └── 📁 history/                       # History feature
│       ├── 📄 build.gradle.kts
│       └── 📁 src/
│           ├── 📁 main/java/com/bpmrun/feature/history/
│           │   ├── 📁 presentation/
│           │   │   ├── 📄 HistoryScreen.kt
│           │   │   ├── 📄 HistoryViewModel.kt
│           │   │   ├── 📄 HistoryState.kt
│           │   │   ├── 📄 SummaryScreen.kt
│           │   │   ├── 📄 SummaryViewModel.kt
│           │   │   └── 📁 components/
│           │   │       ├── 📄 RunHistoryItem.kt
│           │   │       ├── 📄 StatisticsCard.kt
│           │   │       └── 📄 RunDetailsCard.kt
│           │   ├── 📁 domain/
│           │   │   ├── 📁 model/
│           │   │   │   └── 📄 SessionFilters.kt
│           │   │   └── 📁 usecase/
│           │   │       ├── 📄 GetRunHistoryUseCase.kt
│           │   │       ├── 📄 GetStatisticsUseCase.kt
│           │   │       └── 📄 DeleteSessionUseCase.kt
│           │   └── 📁 di/
│           │       └── 📄 HistoryModule.kt
│           └── 📁 test/java/com/bpmrun/feature/history/
│               └── 📄 HistoryViewModelTest.kt
│
└── 📁 .github/                           # GitHub workflows
    └── 📁 workflows/
        ├── 📄 ci.yml                     # Continuous Integration
        └── 📄 release.yml                # Release workflow

```

---

## 📝 Key Files to Create First

### 1. Root Configuration Files

**settings.gradle.kts**
```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "BPM Run"

include(":app")
include(":core:common")
include(":core:database")
include(":core:sensors")
include(":core:audio")
include(":core:ui")
include(":core:testing")
include(":feature:running")
include(":feature:music")
include(":feature:history")
```

**build.gradle.kts (root)**
```kotlin
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.ksp) apply false
}

tasks.register("clean", Delete::class) {
    delete(rootProject.buildDir)
}
```

**.gitignore**
```
# Built application files
*.apk
*.aar
*.ap_
*.aab

# Files for the ART/Dalvik VM
*.dex

# Java class files
*.class

# Generated files
bin/
gen/
out/
release/

# Gradle files
.gradle/
build/

# Local configuration file (sdk path, etc)
local.properties

# Proguard folder generated by Eclipse
proguard/

# Log Files
*.log

# Android Studio Navigation editor temp files
.navigation/

# Android Studio captures folder
captures/

# IntelliJ
*.iml
.idea/
misc.xml
deploymentTargetDropDown.xml
render.experimental.xml

# Keystore files
*.jks
*.keystore

# External native build folder generated in Android Studio 2.2 and later
.externalNativeBuild
.cxx/

# Google Services (e.g. APIs or Firebase)
google-services.json

# Freeline
freeline.py
freeline/
freeline_project_description.json

# fastlane
fastlane/report.xml
fastlane/Preview.html
fastlane/screenshots
fastlane/test_output
fastlane/readme.md

# Version control
vcs.xml

# lint
lint/intermediates/
lint/generated/
lint/outputs/
lint/tmp/

# Mac
.DS_Store
```

**gradle.properties**
```properties
# Project-wide Gradle settings
org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
android.useAndroidX=true
android.nonTransitiveRClass=true

# Kotlin code style
kotlin.code.style=official

# Gradle optimization
org.gradle.parallel=true
org.gradle.caching=true
org.gradle.configureondemand=true

# AndroidX package structure
android.enableJetifier=false

# Kotlin
kotlin.mpp.stability.nowarn=true
```

---

## 🎯 Module Build Files Template

Each module should have a `build.gradle.kts` file. Here's a template:

**For Library Modules (core/feature):**
```kotlin
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.bpmrun.core.MODULE_NAME" // Change per module
    compileSdk = 34

    defaultConfig {
        minSdk = 26
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true // Only if using Compose
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.4"
    }
}

dependencies {
    // Add module-specific dependencies
}
```

---

## 📋 Creation Order

Create files in this order for best results:

1. ✅ **Root configuration**
   - settings.gradle.kts
   - build.gradle.kts
   - gradle.properties
   - .gitignore

2. ✅ **Version catalog**
   - gradle/libs.versions.toml

3. ✅ **Core modules** (in order)
   - core:common
   - core:database
   - core:sensors
   - core:audio
   - core:ui
   - core:testing

4. ✅ **Feature modules**
   - feature:running
   - feature:music
   - feature:history

5. ✅ **App module**
   - app/

6. ✅ **Source files**
   - Start with domain layer
   - Then data layer
   - Finally presentation layer

---

## 🔍 Quick Navigation

Use this guide to quickly find files:

- **Configuration:** Root directory
- **Database:** `core/database/`
- **Sensors:** `core/sensors/`
- **Audio:** `core/audio/`
- **UI Components:** `core/ui/`
- **Running Logic:** `feature/running/domain/`
- **Screens:** `feature/*/presentation/`
- **Tests:** Each module's `test/` directory

---
