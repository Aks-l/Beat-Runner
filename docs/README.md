# BeatRunner - Documentation Guide

This folder contains design and implementation documentation for the BeatRunner Android application.

**Project Status**: ~75% Complete | Core features working  
**Tech Stack**: Kotlin 2.0.21 | Compose BOM 2024.11.00 | Hilt 2.53.1 | Room 2.6.1 | Media3 1.5.0 | Gradle 8.9 | AGP 8.7.3 | API 35 | Java 17

---

## Current State (December 2025)

### ✅ Working Features
- Cadence detection with sensor fallback
- Music playback with tempo synchronization
- BPM detection (metadata + audio analysis)
- Playlist creation and management
- GPS tracking (distance, pace, calories)
- Settings with theme selection
- Foreground service for background operation
- Runtime permission handling

### 🚧 In Progress
- Run summary screen
- History screen with real data

---

## Available Documents

### Quick Links (Start Here)

| Need | Document |
|------|----------|
| **Get started now** | [QUICK_START.md](guides/QUICK_START.md) |
| **Implementation status** | [../CHECKLIST.md](../CHECKLIST.md) |
| **GitHub issues** | [../GITHUB_ISSUES.md](../GITHUB_ISSUES.md) |
| **Architecture overview** | [ARCHITECTURE.md](design/ARCHITECTURE.md) |
| **API Reference** | [API_REFERENCE.md](reference/API_REFERENCE.md) |

---

## Document Structure

```
docs/
├── README.md                    # This file - documentation index
├── design/
│   ├── ARCHITECTURE.md          # Clean Architecture + MVVM patterns
│   ├── PROJECT_PLAN.md          # Project planning and milestones
│   └── PROJECT_SUMMARY.md       # High-level project overview
├── guides/
│   ├── QUICK_START.md           # Setup and getting started
│   └── IMPLEMENTATION_GUIDE.md  # Development patterns and examples
└── reference/
    ├── API_REFERENCE.md         # Core interfaces and APIs
    ├── FILE_STRUCTURE.md        # Module and file organization
    └── SKELETON_SUMMARY.md      # Project structure overview
```

---

## How to Use These Documents

### For Initial Setup
1. Read **[QUICK_START.md](guides/QUICK_START.md)** for environment setup
2. Review **[ARCHITECTURE.md](design/ARCHITECTURE.md)** for architectural principles
3. Check **[../CHECKLIST.md](../CHECKLIST.md)** for current implementation status

### During Development
1. Reference **[API_REFERENCE.md](reference/API_REFERENCE.md)** for core interfaces
2. Follow patterns in **[IMPLEMENTATION_GUIDE.md](guides/IMPLEMENTATION_GUIDE.md)**
3. Update **[../CHECKLIST.md](../CHECKLIST.md)** as you complete tasks

### For AI-Assisted Development
- **Primary**: Use **[../.github/copilot-instructions.md](../.github/copilot-instructions.md)** for AI agent context
- **Reference**: Include API_REFERENCE.md for interface specifications
- **Status**: Check CHECKLIST.md before assuming implementation status

---

## Design Principles

All documentation follows Android best practices to ensure modular, maintainable code:

### Clean Architecture
- Clear separation of concerns (Data, Domain, Presentation layers)
- Dependency Inversion (interfaces over implementations)
- Single Responsibility Principle for all components
- Testable, scalable, maintainable code

### Modern Android Stack
- **UI**: Jetpack Compose with Material Design 3
- **DI**: Hilt 2.53.1 for dependency injection
- **Database**: Room 2.6.1 with Flow-based reactive queries
- **Audio**: Media3/ExoPlayer 1.5.0 with tempo adjustment
- **Async**: Coroutines 1.9.0 and Flow
- **Patterns**: Repository pattern, MVVM, Use Cases

### Code Quality
- Package-by-feature and package-by-layer hybrid structure
- Consistent naming conventions
- KDoc documentation for public APIs
- Constants centralized in `Constants.kt`
- SDK versions centralized in `gradle.properties`

---

## Current Implementation Status

See **[../CHECKLIST.md](../CHECKLIST.md)** for detailed status. Summary:

- ✅ **Phase 1: Foundation** - 100% Complete
- ⚠️ **Phase 2: Core Functionality** - 70% Complete
- ⚠️ **Phase 3: Feature Development** - 40% Complete
- ⚠️ **Phase 4: Integration & Services** - 30% Complete
- ❌ **Phase 5: Polish & Advanced** - 0% Complete
- ❌ **Phase 6: Testing & Release** - 0% Complete

**Overall**: ~55% complete

---
