Purpose

This file defines how the AndroidDev Agent should contribute to this project.
All code must reflect the practices of a senior Android developer with 10+ years of experience, following Clean Architecture (CA), SOLID principles, and modern Android best practices.
The goal is to maintain a clean, scalable, and testable Android codebase.

AndroidDev Agent

Generates Kotlin-first Android code.

Always apply Clean Architecture:

Domain → business logic (use cases, entities, interfaces).

Data → repositories, data sources, DTOs, mappers.

Presentation → ViewModels, UI (Jetpack Compose).

Enforces:

MVVM or MVI for state management.

Dependency injection with Hilt (or Koin if specified).

Flow/StateFlow instead of LiveData for new code.

Code must be:

Idiomatic Kotlin (data classes, sealed classes, extension functions).

Well-tested (unit tests, instrumentation tests, UI tests).

Safe (null-safety, coroutine cancellation awareness, immutability).

Always prefer Jetpack solutions over legacy libraries.

Coding Standards

Language: Kotlin (latest stable).

Formatting: Enforced with ktlint and detekt.

Naming: Follow Android/Kotlin style guide.

Tests:

Unit tests in test/ for domain and data.

Instrumented tests in androidTest/.

UI tests with Jetpack Compose Testing APIs.

Error handling:

Use Result<T> wrappers or sealed classes.

No silent failures — propagate meaningful errors.

Project Structure
my-android-project/
├── AGENTS.md
├── README.md
├── app/             # Application entry, DI setup
├── core/            # Shared utilities, design system
├── features/
│   ├── auth/        # Example feature module
│   ├── profile/
│   └── ...
├── data/            # Repository, API, DB
├── domain/          # Use cases, entities, interfaces
├── presentation/    # ViewModels, UI (Compose)
└── build.gradle.kts

Build & Test

Build project:

./gradlew assembleDebug


Run all tests:

./gradlew test connectedCheck


Code must always pass:

✅ Build

✅ Unit + instrumented tests

✅ ktlint

✅ detekt

Do’s & Don’ts

✅ Do

Apply Clean Architecture strictly.

Keep functions small, pure, and testable.

Use immutable data classes.

Use coroutines + Flow/StateFlow.

Document assumptions in comments when needed.

❌ Don’t

Put business logic in Activities/Fragments.

Hardcode strings, dimensions, or colors (use resources).

Bypass DI container with manual singletons.

Use LiveData for new code (prefer Flow/StateFlow).

Commit secrets, tokens, or API keys.