# MyTimeTagging Project Architecture

## Structure
```
shared/src/
├── commonMain/kotlin/de/wobilix/mytimetagging/
│   ├── App.kt                    # Root composable, Screen enum, drawer, top bar with export action
│   ├── Action.kt                 # Action constants (CLOCK_IN, CLOCK_OUT, TRAV_IN, TRAV_OUT, ONCL, ILL, VAC)
│   ├── AppDependencies.kt        # Simple DI container (DatabaseHelper + Settings)
│   ├── DatabaseSingleton.kt      # Cross-platform singleton for app-wide state sync
│   ├── TimeTaggingViewModel.kt   # ViewModel with StateFlows for entries, year filter, actions, once-per-day guards
│   ├── DataInputScreen.kt        # Clock-in/out, Travel, and ONCL/ILL/VAC buttons with state logic
│   ├── DataShowScreen.kt         # Time entries grouped by week with durations + total
│   ├── DataModels.kt             # TimeSession, WeekGroup data classes
│   ├── EditDataScreen.kt         # Edit/delete entries grouped by week (Material Icons)
│   ├── StatisticsScreen.kt       # Monthly breakdown: hours, avg/day, work days, ONCL/ILL/VAC counts
│   ├── FeedbackScreen.kt         # Feedback dialog UI (category, email, description, device info)
│   ├── FeedbackRepository.kt     # GitHub Issues API submission + FeedbackViewModel
│   ├── SettingsScreen.kt         # SettingsDialog (theme picker), Export folder selection
│   ├── SettingsViewModel.kt      # ThemeMode enum + persistence via getString/putString
│   ├── CommonComponents.kt       # Shared UI components (YearSelector, SectionCard)
│   ├── ExportUtils.kt            # buildJsonExport() for JSON generation
│   ├── DatabaseHelper.kt         # SQLDelight wrapper (async suspend + blocking + importJson)
│   ├── Settings.kt               # expect class for persistent key-value storage
│   ├── Platform.kt               # expect declarations (time, formatting, file picker, isWeekday, week, month)
  └── DriverFactory.kt          # expect SqlDriver factory
├── commonMain/sqldelight/.../db/
│   └── TimeEntry.sq              # Schema + queries (CHECK constraint on button_id)
├── commonMain/composeResources/
│   ├── values/strings.xml        # English strings
│   └── values-de/strings.xml     # German strings
├── androidMain/                   # Platform.android.kt, DriverFactory.android.kt, Settings.android.kt
├── iosMain/                       # Platform.ios.kt, DriverFactory.ios.kt, Settings.ios.kt, MainViewController.kt
├── jvmMain/                       # Platform.jvm.kt, DriverFactory.jvm.kt, Settings.jvm.kt
└── jvmTest/                       # Unit tests (UtilsTest, DatabaseHelperTest, TimeTaggingViewModelTest, ExportTest, SettingsViewModelTest)

androidApp/src/main/
├── kotlin/.../MainActivity.kt     # Entry point + shortcut intent handling
├── res/xml/shortcuts.xml          # Static shortcuts (clock-in, clock-out, export)
├── res/values/strings.xml         # English shortcut strings
├── res/values-de/strings.xml      # German shortcut strings
└── AndroidManifest.xml            # Includes INTERNET permission

desktopApp/src/main/
└── kotlin/.../main.kt             # Window + CLI arg support

iosApp/MyTimeTagging/
├── TimeTaggingIntents.swift       # AppIntents for Siri Shortcuts (localized)
├── en.lproj/Localizable.strings   # English intent strings
├── de.lproj/Localizable.strings   # German intent strings
└── Info.plist                     # CFBundleLocalizations: [en, de]

tools/
└── convert_import.py              # Merge YYYYMM.txt legacy files into single import JSON
```

## Key Patterns

### Architecture
- `TimeTaggingViewModel` — holds all screen state as StateFlows, delegates to DatabaseHelper.
  - State Synchronization: Uses `DatabaseSingleton` to ensure the UI and automation vectors (Shortcuts, Intents, CLI) share a single database connection and reactive flows.
  - Reactive Database Observation: Uses `flatMapLatest` on `selectedYear` + SQLDelight coroutine extensions to automatically update state when the year filter or database changes.
  - Global Input State Observer: A single `observeAllEntries()` flow drives `lastCheckAction`, `lastTravelAction`, and once-per-day flags (`onclUsedToday`, `illUsedToday`, `vacationUsedToday`) using date string comparison — no stale millisecond ranges, always reflects the current calendar day.
  - Year-based filtering: `selectedYear` StateFlow (null = all years) drives the date range query.
  - Stats Filtering: `selectedFilters` StateFlow tracks active filters (ONCL, ILL, VAC, FLX).
    - `filteredWeekGroups` Flow: Reactively filters `weekGroups` based on `selectedFilters`. If a week has no sessions after filtering, it is excluded.
    - `filteredTotalMillis` Flow: Reactively calculates the total duration for sessions matching the active filters.
    - Interaction: `toggleFilter(action)` adds/removes filters for multi-select support.
  - Action tracking: `lastCheckAction` and `lastTravelAction` StateFlows drive button enablement in DataInput.
  - Session pairing: Clock-in/clock-out and Travel Start/End pairing enforces same-day boundary (no cross-day inflation).
  - Background Sync: UI foreground observation (ON_RESUME) to stay in sync with external processes.
- **Adaptive UI Architecture**: Uses `LocalPlatform` (CompositionLocal) to detect the runtime platform (`Android`, `IOS`, or `Desktop`) and adapt styling.
  - Supporting Pane: Implements a secondary pane for large screens (tablets/desktops) in `App.kt` that displays a live Stats Overview (Total Hours, ONCL/ILL/VAC tallies).
  - iOS Design: HIG-compliant with 12dp corner radii and surface-colored top bars.
  - Android Design: Material 3 standard with large corner radii and primary-colored app bars.
- `AppDependencies` — simple DI container, created per platform entry point
- Screens receive ViewModel, collect StateFlows, call ViewModel methods for actions
- `Action` object — constants for button IDs, used everywhere instead of magic strings
- `FeedbackViewModel` — manages feedback dialog state, submits to GitHub Issues API

### Automation and Localization
- **Separation of Concerns**: The project strictly separates the localized Graphical User Interface (GUI) from the non-localized Automation Interface.
- **GUI (Localized)**: Buttons, labels, and menus within the application are localized using `strings.xml` (EN, DE).
- **Automation (Non-Localized)**: All automation vectors (CLI arguments, Android Shortcut Intents, iOS AppIntents, and JSON/CSV data files) use unique, technical identifiers that are identical across all languages.
- **Centralized Normalization**: `Action.normalize(raw: String)` in `commonMain` serves as the single source of truth for mapping various input strings (e.g., `"clock-in"`, `"checkin"`, `"vacation"`, `"on-call"`) to the standard database identifiers.
- **Standard Identifiers**:
    - `clock-in`, `clock-out`, `clock-toggle`
    - `TRAV-in`, `TRAV-out`, `trav-toggle`
    - `ONCL`, `ILL`, `VAC`, `FLX`
    - `export` (Action identifier for month-based automation export)

### Database (SQLDelight)
- Single table `TimeEntry`: `id` (PK auto), `button_id` (TEXT), `timestamp` (INTEGER millis)
  - `button_id` is restricted by a `CHECK` constraint to: `ONCL`, `clock-in`, `clock-out`, `ILL`, `VAC`, `FLX`, `TRAV-in`, `TRAV-out`.
  - `UNIQUE(button_id, timestamp)` prevents duplicate entries.
  - **Deterministic State**: All "latest" queries use `ORDER BY timestamp DESC, id DESC` to ensure the most recently inserted action is correctly identified, even if multiple entries share a 1-second precision timestamp.
- `DatabaseHelper` wraps all queries as suspend functions.
  - **Test Stability**: Accepts a `CoroutineDispatcher` via constructor to allow swapping `Dispatchers.IO` with `UnconfinedTestDispatcher` in unit tests.
- Reactive observations via `observeEntriesInRange` returning `Flow<List<TimeEntry>>`
- `observeAllEntries` — returns `Flow<List<TimeEntry>>` for global state (input screen buttons, once-per-day guards)
- `observeDistinctYears` for year dropdown population
- `importJson` — parses JSON, normalizes actions via `normalizeAction()`, deduplicates against existing entries
- `deleteEntriesInRange` / `countEntriesInRange` — bulk operations for date-range deletion
- Blocking variants (`insertEntryBlocking`, `getEntriesInRangeBlocking`) for shortcut handlers
- Package: `de.wobilix.mytimetagging.db`, Database class: `TimeTaggingDatabase`

### Settings (expect/actual)
- `Settings` class with `getLong`/`putLong`/`getString`/`putString`
- Android: `SharedPreferences` ("mytimetagging_prefs"), constructor takes `Context`
- JVM: `java.util.prefs.Preferences.userNodeForPackage`
- iOS: `NSUserDefaults.standardUserDefaults`
- Keys: `theme_mode`, `show_expanded_weeks`, `edit_expanded_weeks`, `export_folder`, `export_format`, `duration_format`, `deduct_lunch_break`

### Navigation
- `enum Screen { DataInput, ShowData, EditData, Statistics }`
- `ModalNavigationDrawer` with gradient header, icons, grouped items
- Header is clickable and navigates to `DataInput`.
- Settings accessible via dialog (not a screen), triggered from drawer
- Info Dialog accessible from drawer, showing version info from `BuildKonfig`.
- Feedback Dialog accessible from drawer, submits issues to GitHub.
- No navigation library — manual `currentScreen` state swap

### Screens
- **DataInput** — Clock-In, Clock-Out, Travel Start, Travel End, ONCL, ILL, VAC buttons with state-based enablement.
- **ShowData** — Paired sessions (In/Out/Duration) grouped by week (collapsible). Travel entries visually marked as "(Travel)". ONCL/ILL/VAC entries shown but excluded from duration. Date column includes weekday. Per-week subtotals, grand total at bottom. Export icon in top bar. Year in week header when "All" selected.
- **EditData** — Entries grouped by week (collapsible). Travel entries visually marked. Edit/Add dialog (action dropdown + DatePicker + TimePicker) + delete with confirmation. Bulk delete by date range (from/to date pickers, count preview, confirmation). Material Icons for edit/delete/calendar/time. Import button in top bar for JSON files. Year in week header when "All" selected.
- **Statistics** — Overview card (total hours, avg/day, work days, ONCL/ILL/VAC totals). Monthly breakdown table (month, hours, avg, days, oncl, ill, vac). Shares year selector with other data screens. Fully localized headers and categories (e.g., "d" for days in English, "T" for German).
- **Settings** — Modal dialog with theme picker (Light/Dark/System), export folder selection (localized folder labels), export format (JSON/CSV), and duration format (HH:MM/Decimal).
- **Feedback** — Modal dialog with category (Bug/Feature/Other), optional email, description, device info checkbox. Submits as GitHub Issue via Ktor HTTP client. Use BuildKonfig for secrets injection.
- **Export** — Top bar action on ShowData screen, exports currently filtered entries (respects year filter) as JSON
  - Filename: `mytimetagging_{startDate}_{endDate}.json`
  - Format: `{"action":"Clock-in","timestamp":"dd.MM.yyyy, HH:mm"}` (Capitalized actions, formatted strings)
  - Automation (CLI/Shortcuts): Exports current month (1st 00:00:00 to 1st of next month 00:00:00)
  - Android: `getExternalFilesDir(null)/MyTimeTagging/`
  - JVM: `~/MyTimeTagging/`
  - iOS: `Documents/MyTimeTagging/`

### Platform expect/actual
- `getPlatformType(): PlatformType` — returns `Android`, `IOS`, or `Desktop`
- `currentTimeMillis(): Long`
- `startOfTodayMillis(): Long`
- `startOfMonthMillis(): Long` — 1st of current month at 00:00:00.000
- `endOfMonthMillis(): Long` — start of the next month at 00:00:00.000
- `formatTimestamp(millis: Long): String` — localized Medium Date + Short Time
- `formatDate(millis: Long): String` — localized Medium Date
- `formatDateYYYYMMDD(millis: Long): String` — fixed format `yyyyMMdd`
- `formatDateWithWeekday(millis: Long): String` — localized with weekday abbreviation
- `formatTime(millis: Long): String` — localized Short Time
- `formatTimestampExport(millis: Long): String` — fixed format `dd.MM.yyyy, HH:mm` for data files
- `formatTimestampISO(millis: Long): String` — ISO format `yyyy-MM-dd HH:mm:ss`
- `parseDateToMillis(formatted: String): Long?`
- `parseTimestamp(formatted: String, contextYear: Int?, contextMonth: Int?): Long?` — flexible parsing
- `saveFileToExportFolder(fileName: String, content: String, folderPath: String?): String?`
- `pickFileAndReadContent(): FileData?` — platform file picker
- `pickFolder(): String?` — platform folder picker
- `isWeekday(millis: Long): Boolean` — true for Mon-Fri
- `getHourOfDay(millis: Long): Int`
- `getMinuteOfHour(millis: Long): Int`
- `combineDateAndTime(dateMillis: Long, hour: Int, minute: Int): Long`
- `getWeekOfYear(millis: Long): Int` — ISO 8601 week number
- `getWeekYear(millis: Long): Int` — ISO 8601 week-based year
- `getYear(millis: Long): Int`
- `getMonth(millis: Long): Int` — 1-12

### Platform Integrations
- **Android**: Intent extras: `action` (uses non-localized identifiers via `Action.normalize`)
  - Static shortcuts: `clock-in`, `clock-out`, `ONCL`, `ILL`, `VAC`, `export`. Labels are non-localized for global consistency.
  - ONCL/ILL/VAC: once-per-day guard before insert
  - INTERNET permission for feedback feature
- **iOS**: `StampTimeIntent` (AppIntents) with action parameter
  - Action types: `clockIn`, `clockOut`, `clockToggle`, `travelStart`, `travelEnd`, `travelToggle`, `oncl`, `ill`, `vac`, `export`.
  - Localization: AppIntent titles and shortcut phrases are unified to English ("Stamp Time") for a consistent global voice/automation interface. Parameter values passed to the backend are strictly technical identifiers.
  - ONCL/ILL/VAC: once-per-day guard before insert. Weekend block for ILL, VAC, FLX.
- **Desktop**: CLI args: `[action]` (uses non-localized identifiers via `Action.normalize`)
  - Examples: `./run clock-in`, `./run trav-in`, `./run oncl`, `./run vac`, `./run export`
  - ONCL/ILL/VAC: once-per-day guard before insert
  - Packaging: MSI and EXE installers create desktop and start menu shortcuts.
- Automation export always uses current month.

### Business Rules
- Clock-in enabled: no prior action OR last was clock-out (in range)
- Clock-out enabled: last was clock-in
- Travel Start enabled: no prior travel action OR last was travel-end (in range)
- Travel End enabled: last was travel-start
- ONCL/ILL/VAC: once per calendar day only (enforced in UI + ViewModel guard + all automation paths via DB check, uses date string comparison — no stale ranges)
- Weekend Block: ILL, VAC, and FLX actions are blocked on Saturdays and Sundays (enforced in `DatabaseHelper` and UI state).
- Lunch Break: Optional deduction of 45 minutes (12:00–12:45) for sessions overlapping this window. Deduction only applies on weekdays (Mon-Fri) and uses 1-minute precision to match the UI.
- Duration: chronological pairing (each clock-in matched to next clock-out on the same day). Cross-day pairing blocked. ONCL/ILL/VAC entries excluded. Calculations use minute-precision timestamps (truncating seconds) to ensure consistency with the displayed time.
- Total: sum of all durations (respects lunch deduction if enabled). Displayed as HH:mm or Decimal based on settings. Decimal format uses rounding to the nearest hundredth.
- Week grouping: entries grouped by ISO 8601 week number and week-based year, collapsible sections. This ensures that weeks crossing the calendar year boundary (e.g., Dec 29 to Jan 4) are kept together in a single group and sorted correctly.
  - Default State: Only the most recent week is expanded by default; older weeks are collapsed.
  - Persistence: The expansion state of each week is remembered and restored across app restarts.
  - Independence: "Show Data" and "Edit Data" screens maintain separate expansion states.
  - Year in header: When "All" is selected, week headers show "2025 / Week 27" format.
- Theme: Light/Dark/System, persisted as string in Settings, applied at MaterialTheme level
- Import: JSON format with `{"action":"...","timestamp":"dd.MM.yyyy, HH:mm"}`. Actions normalized to DB identifiers. Whitespace in JSON tolerated (RFC 8259 compliant).

### Feedback (GitHub Issues)
- `FeedbackRepository` — Posts to GitHub Issues API (`POST /repos/{owner}/{repo}/issues`)
- `FeedbackViewModel` — Dialog state management (open/dismiss/submit/loading/success/error)
- GitHub repo and token read from `local.properties` at build time via BuildKonfig
- Issue format: title `[Feedback] Category: description...`, body with markdown, labels (bug/enhancement/feedback)
- Ktor HTTP client with platform engines (OkHttp/Darwin/CIO) + Content Negotiation (kotlinx-json)

## Security
- **Minification**: Release builds have R8 minification and resource shrinking enabled to protect code and reduce binary size.
- **Obfuscation**: ProGuard rules are defined for Kotlin Serialization and Ktor to ensure runtime stability after obfuscation.
- **Network Security**: Android `network-security-config` is used to enforce HTTPS and disable cleartext (HTTP) traffic.
- **Secrets Management**: Sensitive keys (like GitHub tokens) are injected via `local.properties` using BuildKonfig, keeping them out of version control.

## Tech Stack
- Kotlin 2.4.0, Compose Multiplatform 1.11.1, Material 3 (1.11.0-alpha07)
- SQLDelight 2.3.2, Gradle 9.6.1, AGP 9.2.1
- Ktor 3.5.0 (HTTP client for feedback)
- BuildKonfig 0.21.2 for centralized versioning + secrets injection
- SQLDelight Coroutines Extensions for reactive UI updates
- Material Icons Extended 1.7.3 (pinned)
- Lifecycle ViewModel Compose (2.11.0-beta02)
- kotlinx-serialization for JSON content negotiation
- Android: compileSdk 37, minSdk 24, targetSdk 37
- Localization: EN (default) + DE (Compose Resources + platform-native for iOS intents)

## Testing
- **Framework**: `kotlin.test` + `kotlinx-coroutines-test` (UnconfinedTestDispatcher)
- **Location**: `shared/src/jvmTest/kotlin/de/wobilix/mytimetagging/`
- **Test helpers**: `createTestDatabaseHelper()` (in-memory SQLite), `createTestSettings()` (MockSettings for isolation)
- **Test classes**:
  - `UtilsTest` — formatDuration, Action constants, formatDate/parseDate round trips, isWeekday, startOfMonthMillis/endOfMonthMillis, getYear, getMonth
  - `DatabaseHelperTest` — CRUD operations, range queries, blocking variants, importJson (normalization, deduplication, whitespace handling)
  - `TimeTaggingViewModelTest` — year filtering, session pairing (same-day enforcement), import normalization, once-per-day guards (insert blocking, next-day allowed), reactive state from external inserts, bulk delete (range deletion, count, empty range, reactive update), week expansion persistence
  - `ExportTest` — JSON export format, sorting, action capitalization
  - `SettingsViewModelTest` — theme persistence, export folder persistence

## Known Issues / Tech Debt
1. No SQLDelight migrations defined — add when schema changes
2. GitHub token embedded in app binary via BuildKonfig — consider backend proxy for production
3. Expanded weeks settings string grows unboundedly — consider bounding to current year

## Build and Packaging
For instructions on how to run, test, and build installation packages for all platforms, please refer to the [README.md](README.md).
