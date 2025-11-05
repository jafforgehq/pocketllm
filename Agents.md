# Repository Guidelines

## Project Structure & Module Organization
The Android app lives in `app/`. Source is organized under `app/src/main/java/com/jafforge/pocketllm`, split into `data`, `domain`, and `presentation` layers plus supporting `di`, `service`, and `ui` packages. Jetpack Compose themes sit in `ui/theme`, and navigation flows live in `presentation/*`. Unit tests belong in `app/src/test`, instrumented tests in `app/src/androidTest`, and resources in `app/src/main/res`. Keep new utilities modular—prefer `data/<feature>` and `domain/<feature>` packages over monolith folders.

### Multi-module Structure (recommended as the app grows)
- `core:ui` — shared Compose components, themes, design tokens
- `core:common` — utils, result types, coroutines/dispatchers, annotations
- `core:data` — shared networking, database, serialization, mappers
- `core:domain` — pure Kotlin use cases & models
- `feature:<name>` — per-feature modules (with their own data/domain/presentation)
- `benchmark` / `baselineprofile` — performance tooling (optional but encouraged)

**Example Feature Layout:**
feature/awesome/
└─ src/main/java/.../awesome/
├─ data/ (repos, sources, dto)
├─ domain/ (models, usecases, repo contracts)
├─ presentation/
│ ├─ AwesomeRoute.kt
│ ├─ AwesomeScreen.kt
│ ├─ AwesomeViewModel.kt
│ └─ AwesomeUiState.kt
└─ di/ (Hilt modules)


---

## Build, Test, and Development Commands
- `./gradlew assembleDebug` — build debug APK (run before PRs)
- `./gradlew test` — JVM unit tests in `app/src/test`
- `./gradlew connectedCheck` — instrumented & Compose UI tests
- `./gradlew ktlintCheck detekt` — lint & static analysis
- `./gradlew lint` — optional Android Lint
- `./gradlew koverXmlReport` — coverage (if Kover enabled)
- `./gradlew :baselineprofile:connectedAndroidTest` — baseline profiles

**Dev Tips:**
- Use *Apply Changes* for Compose.
- Run `./gradlew --stop` if Gradle hangs.
- Manage memory in `gradle.properties`.

---

## Coding Style & Naming Conventions
- Idiomatic Kotlin (4-space indentation, trailing commas allowed).
- Immutable by default: use `val`, `data class`, `sealed` for results.
- Use `Flow` / `StateFlow` for reactivity (no LiveData).

**Compose Guidelines:**
- Composables in `PascalCase` (`SettingsScreen`, `ProfileCard`).
- Stateless by default; one `state` parameter + callbacks.
- Use `remember` only for UI logic, not data.
- `Preview` functions: `Preview<Thing>` (light/dark/fontScale variants).

**DI & Layers:**
- Hilt: interfaces in `domain`, implementations in `data`.
- Scopes: `@Singleton` (app), `@ViewModelScoped` (presentation).
- All strings, dimens, colors in `res/` — no literals in Compose.

**File Naming:**
`FooRepository`, `GetFooUseCase`, `FooDto`, `FooEntity`, `FooMapper`.  
Extension files in `util/` or `presentation/util/`.

---

## Testing Guidelines
- Unit tests: use cases, mappers, repositories.
- Compose UI tests: `createAndroidComposeRule`, assert semantics.
- ViewModel tests: logic-focused, use `Turbine` for Flows.
- Naming:
    - Class → `<ClassName>Test`
    - Function → ``shouldDo_WhenCondition()``
- Prefer fakes over mocks; mockito only if unavoidable.
- Ensure coverage of domain logic and DI graph.

---

## Commit & Pull Request Guidelines
- Commit subjects: short, imperative (e.g., `Add offline cache`).
- One logical concern per commit.
- PRs include:
    - Summary & reasoning
    - Test evidence (`./gradlew test`, emulator results)
    - Screenshots/recordings (for UI changes)
    - Linked issues / breaking changes

**PR Size:** aim <400 lines net diff.

---

## Architecture & Agent Expectations
- **Domain** — pure Kotlin (no Android imports).
- **Data** — persistence & remote logic.
- **Presentation** — MVVM/MVI + Compose UI.
- Use Jetpack (Compose, WorkManager, Room).
- Coroutines must be cancellation-safe.
- Document non-obvious behavior; leave `TODO(username, date)` for follow-ups.

---

## UI/UX Principles (Compose-First)
- **Minimal, beautiful, functional.**
- Use a `core:ui` design system: typography, spacing, shapes, colors.
- Components: `AppScaffold`, `PrimaryButton`, `SurfaceSection`, etc.

**Accessibility:**
- Touch targets ≥ 48dp.
- Add `contentDescription` & semantics.
- Respect font scale and contrast.

**Performance:**
- Use `Lazy*` components, `derivedStateOf`, `rememberSaveable`.
- Avoid deep `fillMaxSize()` hierarchies.
- Prefer `Immutable`/`Stable` UI models.

**State & Navigation:**
- One `UiState` per screen.
- Routes as sealed classes in `presentation/navigation`.

---

## Networking, Caching, and Data
- Retrofit/OkHttp or Ktor + Kotlinx Serialization.
- Unified `Result` / `Either` for error handling.
- Caching tiers: Memory → Disk (Room) → Network.
- DTO ↔ Domain via mappers only.

---

## Concurrency & Coroutines
- Inject `CoroutineDispatchers` via DI.
- Use structured concurrency; no global scopes.
- `runBlocking` only in tests.

---

## Logging, Telemetry, and Privacy
- Minimal logging; no PII.
- Centralized analytics interface.
- Remote config + feature flags unified.
- Collect only necessary data.

---

## Error Handling & UX
- Map exceptions to domain errors.
- User-facing errors = actionable messages.
- Background tasks expose progress via WorkManager.

---

## Dependency & Version Management
- Centralize in `libs.versions.toml`.
- Incrementally upgrade Compose, Kotlin, AGP.
- New libs require 1-page ADR in `docs/adr/`.

---

## Security & Secrets
- No secrets in VCS.
- Use `local.properties`, Gradle vars, or encrypted files.
- Minimize ProGuard rules; scope tightly.

---

## Internationalization
- All strings in resources; use `plurals`.
- Short, clear copy; placeholders as `%1$s`.

---

## Performance & Baseline Profiles
- Use a baseline profile module for startup optimization.
- Use `macrobenchmark` for CI tests (optional).

---

## Branching, Versioning, and Releases
- Branches: `main` (stable), `develop`, `feat/<name>`, `fix/<name>`.
- Versioning: Semantic (`vX.Y.Z`).
- Tag releases and maintain changelog.

---

## CI/CD Expectations
- CI runs: assemble, test, detekt, ktlint, lint, UI tests.
- Fail build on detekt/ktlint warnings.
- Upload coverage reports (85%+ domain).

---

## Review Checklist
- [ ] Clean Architecture respected
- [ ] UI is Compose-first, minimal, accessible
- [ ] No hardcoded strings/colors
- [ ] DI scoped properly
- [ ] Tests updated (domain/data/UI)
- [ ] Lint/detekt/ktlint pass
- [ ] Screenshots for UI changes
- [ ] No secrets or PII
- [ ] Typed & stable navigation args

---

## Non-Negotiables
- **Always create awesome UI using Compose.**  
  Clean, minimal, purposeful.
- **Follow Clean Architecture.**  
  Domain is pure; data interchangeable; presentation thin.
- **Test behavior, not implementation.**
- **Prefer clarity over cleverness.**

> When in doubt: keep it simple, compose it beautifully, and respect the boundaries.
