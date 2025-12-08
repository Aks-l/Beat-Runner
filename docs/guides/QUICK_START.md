# BeatRunner - Quick Start Guide

This guide will help you set up and start developing the BeatRunner app quickly.

## Table of Contents

1. [Environment Setup](#environment-setup)
2. [Project Setup](#project-setup)
3. [Running the App](#running-the-app)
4. [Making Your First Change](#making-your-first-change)
5. [Common Tasks](#common-tasks)
6. [Troubleshooting](#troubleshooting)

---

## Environment Setup

### 1. Install Required Software

#### Android Studio
Download and install Android Studio Hedgehog or newer:
- Visit: https://developer.android.com/studio
- Download the appropriate version for Windows
- Run the installer and follow the setup wizard

#### JDK 17 (Required)
> **Important:** This project requires JDK 17 specifically.
- Android Studio includes embedded JDK which will be used automatically
- For command-line builds, set JAVA_HOME to JDK 17
- Go to `File > Project Structure > SDK Location`
- Ensure JDK version is 17

#### Git
If not already installed:
- Download from: https://git-scm.com/download/win
- Install with default options

### 2. Configure Android Studio

1. **Install SDK Tools**
   - Open Android Studio
   - Go to `Tools > SDK Manager`
   - In "SDK Platforms", install:
     - Android 15 (API 35) - Target SDK
     - Android 8.0 (API 26) - Minimum SDK
   - In "SDK Tools", ensure these are installed:
     - Android SDK Build-Tools
     - Android Emulator
     - Android SDK Platform-Tools
     - Google Play Services

2. **Configure Kotlin**
   - Go to `Settings > Plugins`
   - Ensure "Kotlin" plugin is enabled
   - Update to latest version if needed

---

## Project Setup

### Step 1: Create Project Structure

Open PowerShell in your project directory and run:

```powershell
# Navigate to project directory
```bash
cd path/to/BPM_RUN
```

# Create initial module structure
mkdir app, buildSrc, core, feature

# Create core modules
mkdir core\common, core\database, core\sensors, core\audio, core\ui, core\testing

# Create feature modules
mkdir feature\running, feature\music, feature\history

# Create standard Android directories in app
mkdir app\src\main\java\com\bpmrun\app
mkdir app\src\main\res
mkdir app\src\test\java
mkdir app\src\androidTest\java
```

### Step 2: Create Build Files

Create the root `build.gradle.kts`:

```kotlin
// File: build.gradle.kts
// Note: Actual versions are managed in gradle/libs.versions.toml
plugins {
    id("com.android.application") version "8.7.3" apply false
    id("com.android.library") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
    id("com.google.dagger.hilt.android") version "2.53.1" apply false
    id("com.google.devtools.ksp") version "2.0.21-1.0.28" apply false
}

tasks.register("clean", Delete::class) {
    delete(layout.buildDirectory)
}
```

Create `settings.gradle.kts`:

```kotlin
// File: settings.gradle.kts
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

rootProject.name = "BeatRunner"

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

Create `gradle.properties`:

```properties
# File: gradle.properties
org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
android.useAndroidX=true
android.nonTransitiveRClass=true
kotlin.code.style=official
org.gradle.parallel=true
org.gradle.caching=true

# SDK Versions (centralized)
compileSdk=35
minSdk=26
targetSdk=35

# Java/JVM Version
javaVersion=17
```

### Step 3: Create Version Catalog

Create `gradle/libs.versions.toml`:

```toml
[versions]
agp = "8.7.3"
kotlin = "2.0.21"
compose = "1.7.5"
composeBom = "2024.11.00"
hilt = "2.53.1"
room = "2.6.1"
coroutines = "1.9.0"
lifecycle = "2.8.7"
ksp = "2.0.21-1.0.28"

[libraries]
# Compose
compose-bom = { group = "androidx.compose", name = "compose-bom", version.ref = "composeBom" }
compose-ui = { group = "androidx.compose.ui", name = "ui" }
compose-material3 = { group = "androidx.compose.material3", name = "material3" }
compose-ui-tooling = { group = "androidx.compose.ui", name = "ui-tooling" }
compose-ui-tooling-preview = { group = "androidx.compose.ui", name = "ui-tooling-preview" }

# Hilt
hilt-android = { group = "com.google.dagger", name = "hilt-android", version.ref = "hilt" }
hilt-compiler = { group = "com.google.dagger", name = "hilt-android-compiler", version.ref = "hilt" }

# Room
room-runtime = { group = "androidx.room", name = "room-runtime", version.ref = "room" }
room-ktx = { group = "androidx.room", name = "room-ktx", version.ref = "room" }
room-compiler = { group = "androidx.room", name = "room-compiler", version.ref = "room" }

# Coroutines
coroutines-core = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-core", version.ref = "coroutines" }
coroutines-android = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-android", version.ref = "coroutines" }

# Lifecycle
lifecycle-viewmodel = { group = "androidx.lifecycle", name = "lifecycle-viewmodel-ktx", version.ref = "lifecycle" }
lifecycle-runtime = { group = "androidx.lifecycle", name = "lifecycle-runtime-compose", version.ref = "lifecycle" }

# Testing
junit = { group = "junit", name = "junit", version = "4.13.2" }
mockk = { group = "io.mockk", name = "mockk", version = "1.13.8" }
turbine = { group = "app.cash.turbine", name = "turbine", version = "1.0.0" }

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
android-library = { id = "com.android.library", version.ref = "agp" }
kotlin-android = { id = "org.jetbrains.kotlin.android", version.ref = "kotlin" }
hilt = { id = "com.google.dagger.hilt.android", version.ref = "hilt" }
ksp = { id = "com.google.devtools.ksp", version = "1.9.20-1.0.14" }
```

### Step 4: Create App Module Build File

Create `app/build.gradle.kts`:

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.bpmrun.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.bpmrun.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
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
        compose = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.8"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    // Modules
    implementation(project(":core:common"))
    implementation(project(":core:ui"))
    implementation(project(":feature:running"))
    implementation(project(":feature:music"))
    implementation(project(":feature:history"))

    // Compose
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    // Lifecycle
    implementation(libs.lifecycle.runtime)
    implementation(libs.lifecycle.viewmodel)

    // Core Android
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.activity:activity-compose:1.8.1")
    implementation("androidx.navigation:navigation-compose:2.7.5")

    // Testing
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
}
```

---

## Running the App

### Using Android Emulator

1. **Create an Emulator**
   - In Android Studio, go to `Tools > Device Manager`
   - Click "Create Device"
   - Select a device (e.g., Pixel 6)
   - Select a system image (Android 14 recommended)
   - Click "Finish"

2. **Start the Emulator**
   - Click the play button next to your emulator in Device Manager
   - Wait for it to boot completely

3. **Run the App**
   - Click the Run button (▶️) in Android Studio
   - Select your emulator from the list
   - Wait for the app to build and install

### Using Physical Device

1. **Enable Developer Options**
   - On your Android device, go to Settings
   - About Phone > Tap "Build Number" 7 times
   - Developer Options is now enabled

2. **Enable USB Debugging**
   - In Developer Options, enable "USB Debugging"
   - Connect your device via USB
   - Accept the debugging authorization prompt

3. **Run the App**
   - Click Run in Android Studio
   - Select your device from the list

---

## Making Your First Change

### Example: Add a New Composable Component

1. **Create a new file** in `core/ui/src/main/java/com/bpmrun/core/ui/components/`:

```kotlin
package com.bpmrun.core.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun CadenceDisplay(
    cadence: Int,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "$cadence",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = "SPM",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}
```

2. **Use it in a screen:**

```kotlin
@Composable
fun RunningScreen() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CadenceDisplay(cadence = 175)
    }
}
```

3. **Preview your changes:**
   - Use `@Preview` annotation to see your component in Android Studio

```kotlin
@Preview
@Composable
fun CadenceDisplayPreview() {
    BpmRunTheme {
        CadenceDisplay(cadence = 175)
    }
}
```

---

## Common Tasks

### Run Tests

```powershell
# Run unit tests
./gradlew test

# Run tests for specific module
./gradlew :core:sensors:test

# Run with coverage
./gradlew testDebugUnitTest jacocoTestReport
```

### Format Code

```powershell
# Check formatting
./gradlew ktlintCheck

# Auto-format
./gradlew ktlintFormat
```

### Clean Build

```powershell
./gradlew clean build
```

### Generate APK

```powershell
# Debug APK
./gradlew assembleDebug

# Release APK
./gradlew assembleRelease
```

### View Dependencies

```powershell
./gradlew :app:dependencies
```

---

## Troubleshooting

### Build Fails

**Problem:** "Could not resolve dependencies"
```powershell
# Solution: Clear Gradle cache
./gradlew clean
./gradlew build --refresh-dependencies
```

### Emulator Won't Start

**Problem:** Emulator crashes on startup
- Solution: Increase RAM allocation in AVD settings
- Allocate at least 2GB RAM
- Enable hardware acceleration in BIOS

### App Crashes on Device

**Problem:** App crashes immediately after install
1. Check Logcat in Android Studio
2. Look for stack traces
3. Verify all permissions are granted
4. Check minimum SDK version compatibility

### Compose Preview Not Working

**Problem:** Preview not showing or showing error
1. Ensure `@Preview` annotation is present
2. Check that function has no parameters
3. Rebuild project: `Build > Rebuild Project`
4. Invalidate caches: `File > Invalidate Caches > Invalidate and Restart`

### Gradle Sync Issues

**Problem:** "Gradle sync failed"
```powershell
# Delete .gradle folder and retry
Remove-Item -Recurse -Force .gradle
# Restart Android Studio
```

### Hilt Errors

**Problem:** "Dagger/Hilt component not found"
- Ensure `@HiltAndroidApp` is on Application class
- Verify `@AndroidEntryPoint` is on Activities/Fragments
- Check that Hilt Gradle plugin is applied
- Rebuild project

---

## Next Steps

Once you have the basic setup working:

1. ✅ Review the [Architecture Documentation](ARCHITECTURE.md)
2. ✅ Read the [Project Plan](PROJECT_PLAN.md)
3. ✅ Check the [API Reference](API_REFERENCE.md)
4. 🚀 Start implementing features from Phase 1
5. 📝 Write tests for your code
6. 🎨 Follow the design system guidelines

---

## Getting Help

- **Documentation:** Check the `/docs` folder
- **Issues:** Create an issue on GitHub
- **Discussions:** Use GitHub Discussions
- **Stack Overflow:** Tag questions with `beatrunner` and `android`

---
