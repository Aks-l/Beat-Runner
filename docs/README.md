# BPM Run Documentation

**Last Updated**: November 5, 2025  
**Project Status**: 35% Complete | Running in Android Studio

Welcome to the BPM Run documentation. This guide will help you navigate all project documentation.

---

## Quick Navigation

### Getting Started
- **[README](../README.md)** - Project overview and quick setup
- **[Quick Start Guide](guides/QUICK_START.md)** - Detailed setup instructions
- **[Checklist](../CHECKLIST.md)** - Current implementation status and roadmap

### Design & Architecture
- **[Architecture](design/ARCHITECTURE.md)** - System design and patterns
- **[Project Plan](design/PROJECT_PLAN.md)** - Feature specifications and planning
- **[Project Summary](design/PROJECT_SUMMARY.md)** - High-level overview

### Development Guides
- **[Implementation Guide](guides/IMPLEMENTATION_GUIDE.md)** - Development patterns and practices
- **[Quick Start](guides/QUICK_START.md)** - Step-by-step setup

### Reference
- **[API Reference](reference/API_REFERENCE.md)** - Interface specifications
- **[File Structure](reference/FILE_STRUCTURE.md)** - Project organization
- **[Skeleton Summary](reference/SKELETON_SUMMARY.md)** - Initial implementation details

---

## Documentation Structure

```
docs/
├── README.md                    # This file - documentation index
├── design/                      # Architecture & planning documents
│   ├── ARCHITECTURE.md         # System design patterns
│   ├── PROJECT_PLAN.md         # Feature specifications
│   └── PROJECT_SUMMARY.md      # High-level overview
├── guides/                      # How-to guides
│   ├── QUICK_START.md          # Setup instructions
│   └── IMPLEMENTATION_GUIDE.md # Development patterns
└── reference/                   # Technical reference
    ├── API_REFERENCE.md        # Interface specs
    ├── FILE_STRUCTURE.md       # Project organization
    └── SKELETON_SUMMARY.md     # Initial implementation
```

---

## Documentation by Audience

### For New Developers
1. Start with [README](../README.md) for project overview
2. Follow [Quick Start Guide](guides/QUICK_START.md) for setup
3. Review [Architecture](design/ARCHITECTURE.md) for system design
4. Check [CHECKLIST](../CHECKLIST.md) for current status

### For Contributors
1. Read [Implementation Guide](guides/IMPLEMENTATION_GUIDE.md)
2. Review [API Reference](reference/API_REFERENCE.md)
3. Check [CHECKLIST](../CHECKLIST.md) for what needs work
4. Follow [Architecture](design/ARCHITECTURE.md) patterns

### For Project Managers
1. See [Project Summary](design/PROJECT_SUMMARY.md)
2. Review [CHECKLIST](../CHECKLIST.md) for progress
3. Check [Project Plan](design/PROJECT_PLAN.md) for roadmap

### For Architects
1. Review [Architecture](design/ARCHITECTURE.md)
2. Check [API Reference](reference/API_REFERENCE.md)
3. See [File Structure](reference/FILE_STRUCTURE.md)

---

## Current Status

### Implementation Progress
- **Foundation**: 100% Complete (Phase 1)
- **Core Functionality**: 30% Complete (Phase 2 - In Progress)
- **Feature Development**: 15% Complete (Phase 3)
- **Integration & Services**: 5% Complete (Phase 4)
- **Overall**: **~35% Complete**

See [CHECKLIST.md](../CHECKLIST.md) for detailed tracking.

### Technology Stack
- **Language**: Kotlin 1.9.22
- **UI**: Jetpack Compose with Material 3
- **Architecture**: Clean Architecture + MVVM
- **DI**: Hilt 2.50
- **Database**: Room 2.6.1
- **Build**: Gradle 8.6, AGP 8.3.0

---

## Documentation Maintenance

### When to Update Documentation

**After implementing a feature**:
- Update [CHECKLIST.md](../CHECKLIST.md) (mark items complete)
- Update [API Reference](reference/API_REFERENCE.md) (if interfaces changed)

**After architectural changes**:
- Update [Architecture](design/ARCHITECTURE.md)
- Update [File Structure](reference/FILE_STRUCTURE.md)

**After adding dependencies**:
- Update [Quick Start](guides/QUICK_START.md) (version catalog)
- Update [Skeleton Summary](reference/SKELETON_SUMMARY.md) (tech stack)

### Version Control
All documentation is version-controlled with the code. When updating docs:
1. Keep docs in sync with code
2. Update "Last Updated" dates
3. Use clear, concise language
4. Include code examples where helpful

---

## Documentation Feedback

Found an error or outdated info? Please update the relevant document or note it in the project tracker.

---

## External Resources

### Android Development
- [Android Developer Documentation](https://developer.android.com)
- [Jetpack Compose](https://developer.android.com/jetpack/compose)
- [Kotlin Documentation](https://kotlinlang.org/docs)

### Libraries
- [Hilt (Dependency Injection)](https://dagger.dev/hilt/)
- [Room (Database)](https://developer.android.com/training/data-storage/room)
- [Coroutines & Flow](https://kotlinlang.org/docs/coroutines-overview.html)
- [ExoPlayer (Media3)](https://developer.android.com/media/media3)

### Architecture
- [Guide to App Architecture](https://developer.android.com/topic/architecture)
- [Clean Architecture by Robert Martin](https://blog.cleancoder.com/uncle-bob/2012/08/13/the-clean-architecture.html)
