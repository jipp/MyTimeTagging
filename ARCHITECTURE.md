# MyTimeTagging Project Architecture

## Structure
```
shared/src/
├── commonMain/kotlin/de/wobilix/
│   ├── ui/                       # Merged UI library (GlassSurface, WobilixTheme, etc.)
│   └── mytimetagging/
│       ├── di/Koin.kt            # Koin DI modules (DatabaseHelper, HttpClient, ViewModels)
│       ├── model/TimeEntryDto.kt # Serializable DTOs for data import/export
│       ├── App.kt                # Root composable with NavHost and NavigationSuite
│       ├── Action.kt             # Action constants (CLOCK_IN, CLOCK_OUT, etc.)
│       ├── TimeTaggingViewModel.kt # Main logic for entries, filters, and guards
│       ├── DataInputScreen.kt    # Clock-in/out and Special action buttons
│       ├── DataShowScreen.kt     # Week-grouped entry display
│       ├── EditDataScreen.kt     # Entry management (Add/Edit/Delete)
│       ├── StatisticsScreen.kt   # Monthly performance breakdown
│       ├── DatabaseHelper.kt     # SQLDelight wrapper with Serialization-based import
│       ├── Settings.kt           # expect/actual persistent storage
│       └── Platform.kt           # expect/actual time and UI utilities
├── commonMain/sqldelight/.../db/
│   ├── TimeEntry.sq              # Schema + queries
│   └── [1..N].sqm                # SQLDelight migrations
├── commonMain/composeResources/  # Multiplatform resources (Strings, Icons)
├── androidMain/                  # Platform DI, HapticEngine, Settings
├── iosMain/                      # platform DI, HapticEngine, Settings
├── jvmMain/                      # Desktop implementation
└── jvmTest/                      # Unit tests (MockSettings, TestDatabaseHelper)

androidApp/src/main/
├── kotlin/.../MainApplication.kt  # Koin initialization
└── kotlin/.../MainActivity.kt     # Intent handling + compose entry

desktopApp/src/main/
└── kotlin/.../main.kt             # Window + CLI + Koin init

iosApp/MyTimeTagging/
└── TimeTaggingIntents.swift       # Swift-based AppIntents using KoinHelper
```

## Key Patterns

### Architecture
- **Dependency Injection (Koin)**: All core components (`DatabaseHelper`, `Settings`, `HttpClient`) and ViewModels are managed by Koin.
  - Common initialization in `de.wobilix.mytimetagging.di.initKoin`.
  - Platform-specific overrides (e.g., `DriverFactory`, `Settings`) provided at start.
- **Navigation**: Uses **Jetpack Navigation Compose for Multiplatform**.
  - Type-safe routes via `@Serializable` objects (`Route.DataInput`, etc.).
  - Proper backstack management and transition support.
- **Reactive State**: `TimeTaggingViewModel` holds state as `StateFlows`, observing SQLDelight queries reactively.
  - Uses `flatMapLatest` for dynamic filtering (e.g., year filter changes).
- **Adaptive UI**: Uses `NavigationSuiteScaffold` and `currentWindowAdaptiveInfo()` to adapt layout (Rail vs. Bottom Bar) and show a supporting pane on large screens.

### Data Handling
- **Serialization**: Uses `kotlinx-serialization` for all JSON operations.
  - Brittle Regex parsing has been replaced by type-safe DTOs.
  - `TimeEntryDto` serves as the standard format for backups and migrations.
- **Database (SQLDelight)**: Single table `TimeEntry` with versioned migrations (`.sqm`).
  - Baseline established at Version 3.
  - Primary key auto-increment with unique constraints on action + timestamp.
  - Order-deterministic queries (sorted by timestamp + ID).

### Automation and Localization
- **Automation IDs**: Technical identifiers (`clock-in`, `ONCL`, etc.) are used for CLI, Shortcuts, and Database, ensuring consistency across all supported languages.
- **Normalization**: `Action.normalize(raw: String)` is the single source of truth for mapping input strings to database technical keys.
- **Platform Integrations**:
    - **Android**: Intent handling in `MainActivity` with Koin dependency resolution.
    - **iOS**: `StampTimeIntent` (AppIntents) powered by `KoinHelper` to access shared logic from Swift.
    - **Desktop**: CLI arguments handled in `main.kt` before UI launch.

### Business Rules
- **Session Pairing**: Clock-in/out and Travel-in/out pairing enforces same-day boundaries.
- **Once-per-day Guards**: ONCL/ILL/VAC/FLX actions are limited to a single entry per calendar day.
- **Weekend Block**: ILL, VAC, and FLX are blocked on Saturdays and Sundays.
- **Lunch Deduction**: Optional 45-min deduction (12:00-12:45) applied reactively to weekday work sessions.

## Tech Stack
- Kotlin 2.4.10, Compose Multiplatform 1.11.1
- SQLDelight 2.3.2 (with versioned migrations)
- Koin 4.2.2 (Dependency Injection)
- Jetpack Navigation 2.9.2 (Multiplatform)
- kotlinx-serialization 1.11.0
- Ktor 3.5.2 (HTTP client)
- BuildKonfig 0.22.0

## Testing
- **JVM Tests**: Fast tests using `JdbcSqliteDriver(IN_MEMORY)` and `MockSettings`.
- **Coverage**: Covers action normalization, pairing logic, guards, and JSON serialization.

## Build and Packaging
Refer to [README.md](README.md) for platform-specific build instructions.
