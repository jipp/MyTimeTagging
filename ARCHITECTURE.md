# MyTimeTagging Project Architecture

## Structure
```
shared/src/
├── commonMain/kotlin/de/wobilix/mytimetagging/
│   ├── App.kt                    # Root composable, Screen enum, drawer, top bar with export action
│   ├── Action.kt                 # Action constants (CHECK_IN, CHECK_OUT, ONCL, ILL, VAC)
│   ├── AppDependencies.kt        # Simple DI container (DatabaseHelper + Settings)
│   ├── TimeTaggingViewModel.kt   # ViewModel with StateFlows for entries, dates, actions, once-per-day guards
│   ├── DataInputScreen.kt        # Check-in/out + ONCL/ILL/VACATION buttons with state logic
│   ├── DataShowScreen.kt         # Time entries grouped by week with durations + total
│   ├── EditDataScreen.kt         # Edit/delete entries grouped by week (icons on the left)
│   ├── SettingsScreen.kt         # SettingsDialog (theme picker + date pickers), DatePickerField
│   ├── SettingsViewModel.kt      # ThemeMode enum + persistence via getString/putString
│   ├── CommonComponents.kt       # Shared UI components like SectionCard
│   ├── DatabaseHelper.kt         # SQLDelight wrapper (async suspend + blocking variants)
│   ├── Settings.kt               # expect class for persistent key-value storage
│   ├── Platform.kt               # expect declarations (time, formatting, file picker, isWeekday, week)
│   └── DriverFactory.kt          # expect SqlDriver factory
├── commonMain/sqldelight/.../db/
│   └── TimeEntry.sq              # Schema + queries
├── commonMain/composeResources/
│   ├── values/strings.xml        # English strings
│   └── values-de/strings.xml     # German strings
├── androidMain/                   # Platform.android.kt, DriverFactory.android.kt, Settings.android.kt
├── iosMain/                       # Platform.ios.kt, DriverFactory.ios.kt, Settings.ios.kt, MainViewController.kt
├── jvmMain/                       # Platform.jvm.kt, DriverFactory.jvm.kt, Settings.jvm.kt
└── jvmTest/                       # Unit tests (UtilsTest, DatabaseHelperTest, TimeTaggingViewModelTest)

androidApp/src/main/
├── kotlin/.../MainActivity.kt     # Entry point + shortcut intent handling
├── res/xml/shortcuts.xml          # Static shortcuts (check-in, check-out, export)
├── res/values/strings.xml         # English shortcut strings
├── res/values-de/strings.xml      # German shortcut strings
└── AndroidManifest.xml

desktopApp/src/main/
└── kotlin/.../main.kt             # Window + CLI arg support

iosApp/iosApp/
├── TimeTaggingIntents.swift       # AppIntents for Siri Shortcuts (localized)
├── en.lproj/Localizable.strings   # English intent strings
├── de.lproj/Localizable.strings   # German intent strings
└── Info.plist                     # CFBundleLocalizations: [en, de]
```

## Key Patterns

### Architecture
- `TimeTaggingViewModel` — holds all screen state as StateFlows, delegates to DatabaseHelper.
  - Reactive Database Observation: Uses SQLDelight coroutine extensions to automatically update state when the database changes (e.g. from background automation or CLI).
  - Background Sync: Implements a periodic background refresh (10s) and UI foreground observation (ON_RESUME) to stay in sync with external processes.
- `AppDependencies` — simple DI container, created per platform entry point
- Screens receive ViewModel, collect StateFlows, call ViewModel methods for actions
- `Action` object — constants for button IDs, used everywhere instead of magic strings

### Database (SQLDelight)
- Single table `TimeEntry`: `id` (PK auto), `button_id` (TEXT), `timestamp` (INTEGER millis)
  - `button_id` is restricted by a `CHECK` constraint to: `ONCL`, `check-in`, `check-out`, `ILL`, `VAC`.
- `DatabaseHelper` wraps all queries as suspend functions (Dispatchers.IO)
- Reactive observations via `observeEntriesInRange` returning `Flow<List<TimeEntry>>`
- Blocking variants (`insertEntryBlocking`, `getEntriesInRangeBlocking`) for shortcut handlers
- Package: `de.wobilix.mytimetagging.db`, Database class: `TimeTaggingDatabase`

### Settings (expect/actual)
- `Settings` class with `getLong`/`putLong`/`getString`/`putString`
- Android: `SharedPreferences` ("mytimetagging_prefs"), constructor takes `Context`
- JVM: `java.util.prefs.Preferences.userNodeForPackage`
- iOS: `NSUserDefaults.standardUserDefaults`
- Keys: `start_date_millis`, `end_date_millis`, `theme_mode`, `show_expanded_weeks`, `edit_expanded_weeks`

### Navigation
- `enum Screen { DataInput, ShowData, EditData }`
- `ModalNavigationDrawer` with gradient header, icons, grouped items
- Header is clickable and navigates to `DataInput`.
- Settings accessible via dialog (not a screen), triggered from drawer
- Info Dialog accessible from drawer, showing version info from `BuildKonfig`.
- No navigation library — manual `currentScreen` state swap

### Screens
- **DataInput** — 5 buttons: Check-In, Check-Out (state-based enable/disable), ONCL, ILL, VAC (once-per-day enable/disable)
- **ShowData** — Paired sessions (In/Out/Duration) grouped by week (collapsible). ONCL/ILL/VAC entries shown but excluded from duration. Date column includes weekday. Per-week subtotals, grand total at bottom. Export icon in top bar.
- **EditData** — Entries grouped by week (collapsible). Edit/Add dialog (action dropdown + DatePicker + TimePicker) + delete with confirmation. Duration column removed for space; edit/delete icons positioned left of the time values. Import button in top bar for JSON files.
- **Settings** — Modal dialog with theme picker (Light/Dark/System) and start/end DatePicker for configuring the global date range. Default range is the full year 2026 (Jan 1 to Dec 31). End date is inclusive of the full day (23:59:59).
- **Export** — Top bar action on ShowData screen, exports currently displayed entries as JSON to platform export folder
  - Filename: `timetagging_{startDate}_{endDate}.json`
  - Format: `{"action":"Check-in","timestamp":"dd.MM.yyyy, HH:mm"}` (Capitalized actions, formatted strings)
  - Default date range for CLI/shortcuts: current month (1st 00:00:00 to last day 23:59:59) when no dates provided
  - Android: `getExternalFilesDir(null)/MyTimeTagging/`
  - JVM: `~/MyTimeTagging/`
  - iOS: `Documents/MyTimeTagging/`

### Platform expect/actual
- `currentTimeMillis(): Long`
- `startOfTodayMillis(): Long`
- `startOfMonthMillis(): Long` — 1st of current month at 00:00:00.000
- `endOfMonthMillis(): Long` — last day of current month at 23:59:59.999
- `formatTimestamp(millis: Long): String` — localized Medium Date + Short Time (System settings)
- `formatDate(millis: Long): String` — localized Medium Date (System settings)
- `formatDateWithWeekday(millis: Long): String` — localized Full Date (with weekday) (System settings)
- `formatTime(millis: Long): String` — localized Short Time (System settings)
- `formatTimestampExport(millis: Long): String` — fixed format `dd.MM.yyyy, HH:mm` for data files
- `parseDateToMillis(formatted: String): Long?`
- `parseTimestamp(formatted: String, contextYear: Int? = null, contextMonth: Int? = null): Long?` — flexible parsing (ISO, Euro, raw millis). Supports fixed export format and partial inputs like "Mo. 02. 08:59".
- `saveFileToExportFolder(fileName: String, content: String): String?` — saves to fixed export dir, returns path
- `pickFileAndReadContent(): FileData?` — triggers platform file picker and returns name/content
- `isWeekday(millis: Long): Boolean` — true for Mon-Fri
- `getHourOfDay(millis: Long): Int`
- `getMinuteOfHour(millis: Long): Int`
- `combineDateAndTime(dateMillis: Long, hour: Int, minute: Int): Long`
- `getWeekOfYear(millis: Long): Int` — ISO 8601 week number (Monday first day, 4 minimal days)
- `getYear(millis: Long): Int`

### Platform Integrations
- **Android**: Intent extras: `action` (check-in/check-out/oncl/ill/vac/export), `from` (yyyy-MM-dd), `to` (yyyy-MM-dd)
  - Static shortcuts: check-in, check-out, export
  - ONCL/ILL/VAC: once-per-day guard before insert
- **iOS**: `StampTimeIntent` (AppIntents) with action, fromDate, toDate parameters
  - Action types: checkIn, checkOut, oncl, ill, vac, export
  - ONCL/ILL/VAC: once-per-day guard before insert
  - Localized via `Localizable.strings` (EN + DE) for Siri/Shortcuts responses
- **Desktop**: CLI args: `[action] [--from yyyy-MM-dd] [--to yyyy-MM-dd]`
  - Examples: `./run check-in`, `./run oncl`, `./run vac`, `./run export --from 2026-06-01 --to 2026-06-30`
  - ONCL/ILL/VAC: once-per-day guard before insert
- Date params override the default month range for export; override persisted settings for other actions

### Business Rules
- Check-in enabled: no prior action OR last was check-out (in range)
- Check-out enabled: last was check-in
- ONCL/ILL/VAC: once per day only (enforced in UI + all automation paths via DB check)
- Duration: chronological pairing (each check-in matched to next check-out, once). ONCL/ILL/VAC entries excluded.
- Total: sum of all durations (no deductions). Displayed as HH:mm (seconds hidden).
- Week grouping: entries grouped by ISO 8601 week number, collapsible sections.
  - Default State: Only the most recent week is expanded by default; older weeks are collapsed.
  - Persistence: The expansion state of each week is remembered and restored across app restarts.
  - Independence: "Show Data" and "Edit Data" screens maintain separate expansion states.
- Theme: Light/Dark/System, persisted as string in Settings, applied at MaterialTheme level

## Tech Stack
- Kotlin 2.4.0, Compose Multiplatform 1.11.1, Material 3 (1.11.0-alpha07)
- SQLDelight 2.3.2, Gradle 9.6.1, AGP 9.2.1
- BuildKonfig 0.21.2 for centralized versioning
- SQLDelight Coroutines Extensions for reactive UI updates
- Material Icons Extended 1.7.3 (pinned)
- Lifecycle ViewModel Compose (2.11.0-beta02)
- Android: compileSdk 37, minSdk 24, targetSdk 37
- Localization: EN (default) + DE (Compose Resources + platform-native for iOS intents)

## Testing
- **Framework**: `kotlin.test` + `kotlinx-coroutines-test` (UnconfinedTestDispatcher)
- **Location**: `shared/src/jvmTest/kotlin/de/wobilix/mytimetagging/`
- **Test helpers**: `createTestDatabaseHelper()` (in-memory SQLite), `createTestSettings()` (MockSettings for isolation)
- **Test classes**:
  - `UtilsTest` — formatDuration, Action constants, formatDate/parseDate round trips, isWeekday, startOfMonthMillis/endOfMonthMillis
  - `DatabaseHelperTest` — CRUD operations, range queries, blocking variants
  - `TimeTaggingViewModelTest` — initial state, date range persistence, entries filtering, lastAction logic, getEntriesForRange

## Known Issues / Tech Debt
1. No SQLDelight migrations defined — add when schema changes

## Build Commands
```
./gradlew :androidApp:assembleDebug
./gradlew :desktopApp:run
./gradlew :desktopApp:hotRun --auto
./gradlew :shared:testAndroidHostTest
./gradlew :shared:jvmTest
./gradlew :shared:iosSimulatorArm64Test
```
