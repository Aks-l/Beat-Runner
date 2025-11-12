# The Garden - Documentation Guide

This folder contains design and implementation documentation for The Garden Android application.

---

## Available Documents

### Implementation Guides (Start Here)

**QUICK_START.md**
- Get started in 5 minutes
- Essential first steps for development
- Quick reference for daily workflow

**14_DEVELOPMENT_ROADMAP.md**
- Complete 8-phase development plan
- Week-by-week task breakdown
- Task dependencies and ordering
- Success criteria for each phase

**15_LLM_IMPLEMENTATION_GUIDE.md**
- Step-by-step implementation tasks
- Code templates and examples
- Context for LLM-assisted development
- Validation steps for each task

**PROGRESS_TRACKER.md**
- Checklist for all phases and tasks
- Track completion status
- Log blockers and decisions

---

### Design Reference Documents

**Architecture & Structure**
- `00_INDEX.md` - Master navigation index
- `01_ARCHITECTURE.md` - Clean Architecture + MVVM patterns, SOLID principles
- `02_PROJECT_STRUCTURE.md` - Complete folder hierarchy and file organization
- `03_SCREENS_NAVIGATION.md` - All screens, navigation flows, UI/UX specifications
- `04_REQUIRED_COMPONENTS.md` - Complete component checklist and implementation order

**Layer Specifications**
- `05_DATA_LAYER.md` - Database schema, DAOs, repositories, sensors, API
- `06_DOMAIN_LAYER.md` - Domain models, use cases, business logic, interfaces
- `07_PRESENTATION_LAYER.md` - ViewModels, UI state, Compose screens, theming

**Feature Integration**
- `08_SENSOR_INTEGRATION.md` - Light sensor, location services, validation algorithms
- `09_API_INTEGRATION.md` - Weather API, DTOs, networking, offline-first strategy

**Quality & Configuration**
- `10_TESTING.md` - Testing strategy, unit/integration/UI tests, coverage goals
- `11_SECURITY_PRIVACY.md` - Data privacy, permissions, local-first approach
- `12_PERFORMANCE.md` - Optimization strategies, memory, battery, database
- `13_BUILD_CONFIG.md` - Gradle setup, dependencies, build variants

---

## How to Use These Documents

### For Initial Setup
1. Read **QUICK_START.md** for immediate next steps
2. Review **14_DEVELOPMENT_ROADMAP.md** to understand the 8-phase plan
3. Reference **01_ARCHITECTURE.md** for architectural principles
4. Check **02_PROJECT_STRUCTURE.md** for folder organization

### During Development
1. Follow the current phase in **14_DEVELOPMENT_ROADMAP.md**
2. Implement tasks from **15_LLM_IMPLEMENTATION_GUIDE.md**
3. Reference layer documents (05-07) for technical specifications
4. Update **PROGRESS_TRACKER.md** as you complete tasks

### For Specific Features
- **Database work** → `05_DATA_LAYER.md`
- **Business logic** → `06_DOMAIN_LAYER.md`
- **UI components** → `07_PRESENTATION_LAYER.md` + `04_REQUIRED_COMPONENTS.md`
- **Sensor integration** → `08_SENSOR_INTEGRATION.md`
- **API integration** → `09_API_INTEGRATION.md`
- **Testing** → `10_TESTING.md`

### For LLM-Assisted Development
- **Primary**: Use `15_LLM_IMPLEMENTATION_GUIDE.md` for step-by-step tasks
- **Context**: Include specific layer docs (05-07) as needed for implementation details
- **Reference**: Use architecture (01) and component lists (04) for validation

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
- **DI**: Hilt for dependency injection
- **Database**: Room with Flow-based reactive queries
- **Async**: Coroutines and Flow
- **Patterns**: Repository pattern, MVVM, Use Cases

### Code Quality
- Package-by-feature and package-by-layer hybrid structure
- Consistent naming conventions
- Comprehensive KDoc documentation
- 80%+ test coverage goal

---

## Quick Reference Table

| Need | Document |
|------|----------|
| Get started now | QUICK_START.md |
| Implementation plan | 14_DEVELOPMENT_ROADMAP.md |
| Step-by-step tasks | 15_LLM_IMPLEMENTATION_GUIDE.md |
| Track progress | PROGRESS_TRACKER.md |
| Architecture overview | 01_ARCHITECTURE.md |
| File locations | 02_PROJECT_STRUCTURE.md |
| Screen designs | 03_SCREENS_NAVIGATION.md |
| Component list | 04_REQUIRED_COMPONENTS.md |
| Database & sensors | 05_DATA_LAYER.md |
| Business logic | 06_DOMAIN_LAYER.md |
| UI implementation | 07_PRESENTATION_LAYER.md |
| Light sensor & GPS | 08_SENSOR_INTEGRATION.md |
| Weather API | 09_API_INTEGRATION.md |
| Testing strategy | 10_TESTING.md |
| Security & privacy | 11_SECURITY_PRIVACY.md |
| Performance | 12_PERFORMANCE.md |
| Build configuration | 13_BUILD_CONFIG.md |

---
