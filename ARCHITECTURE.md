# MyTimeTagging Project Architecture

## Structure
```
shared/src/
├── commonMain/kotlin/de/wobilix/mytimetagging/
│   ├── App.kt                    # Root composable, Screen enum, drawer, shared utilities
│   ├── Action.kt                 # Action constants (CHECK_IN, CHECK_OUT, ONCL)
│   ├── AppDependencies.kt        # Simple DI container (DatabaseHelper + Settings)
│   ├── TimeTaggingViewModel.kt   # ViewModel with StateFlows for entries, dates, actions
│   ├── DataInputScreen.kt        # Check-in/out/oncl buttons with state logic
│   ├── DataShowScreen.kt         # Time entries table with duration + total (lunch subtracted)
│   ├── EditDataScreen.kt         # Edit/delete entries with confirmation dialog
│   ├── SettingsScreen.kt         # Date pickers, lunch minutes, DatePickerField
│   ├── DatabaseHelper.kt         # SQLDelight wrapper (async suspend + blocking variants)
│   ├── Settings.kt               # expect class for persistent key-value storage
│   ├── Platform.kt               # expect declarations (time, formatting, file picker, isWeekday)
│   └── DriverFactory.kt          # expect SqlDriver factory
├── commonMain/sqldelight/.../db/
│   └── TimeEntry.sq              # Schema + queries
├── commonMain/composeResources/
│   ├── values/strings.xml        # English strings
│   └── values-de/strings.xml     # German strings
├── androidMain/                   # Platform.android.kt, DriverFactory.android.kt, Settings.android.kt
├── iosMain/                       # Platform.ios.kt, DriverFactory.ios.kt, Settings.ios.kt, MainViewController.kt
└── jvmMain/                       # Platform.jvm.kt, DriverFactory.jvm.kt, Settings.jvm.kt

androidApp/src/main/
├── kotlin/.../MainActivity.kt     # Entry point + shortcut intent handling
├── res/xml/shortcuts.xml          # Static shortcuts (check-in/out/oncl)
└── AndroidManifest.xml

desktopApp/src/main/
└── kotlin/.../main.kt             # Window + CLI arg support

iosApp/iosApp/
└── TimeTaggingIntents.swift       # AppIntents for Siri Shortcuts
```

## Key Patterns

### Architecture
- `TimeTaggingViewModel` — holds all screen state as StateFlows, delegates to DatabaseHelper
- `AppDependencies` — simple DI container, created per platform entry point
- Screens receive ViewModel, collect StateFlows, call ViewModel methods for actions
- `Action` object — constants for button IDs, used everywhere instead of magic strings

### Database (SQLDelight)
- Single table `TimeEntry`: `id` (PK auto), `button_id` (TEXT), `timestamp` (INTEGER millis)
- `DatabaseHelper` wraps all queries as suspend functions (Dispatchers.IO)
- Blocking variants (`insertEntryBlocking`, `hasOnclInRangeBlocking`) for shortcut handlers
- Package: `de.wobilix.mytimetagging.db`, Database class: `TimeTaggingDatabase`

### Settings (expect/actual)
- `Settings` class with `getLong`/`putLong`/`getInt`/`putInt`
- Android: `SharedPreferences` ("mytimetagging_prefs"), constructor takes `Context`
- JVM: `java.util.prefs.Preferences.userNodeForPackage`
- iOS: `NSUserDefaults.standardUserDefaults`
- Keys: `start_date_millis`, `end_date_millis`, `lunch_minutes` (default: 30)
- Lunch minutes subtracted from total only on weekday check-outs

### Navigation
- `enum Screen { DataInput, ShowData, EditData, Settings }`
- `ModalNavigationDrawer` with gradient header, icons, grouped items
- No navigation library — manual `currentScreen` state swap

### Screens
- **DataInput** — 3 buttons with state-based enable/disable via ViewModel flows
- **ShowData** — Entries table + total row (chronological pairing, lunch deducted per weekday)
- **EditData** — Edit dialog (action dropdown + DatePicker + TimePicker) + delete with confirmation
- **Settings** — Start/end DatePicker + lunch minutes input
- **Export** — Nav drawer action, auto-saves JSON to platform export folder (no picker)
  - Filename: `timetagging_{startDate}_{endDate}.json`
  - Android: `getExternalFilesDir(null)/MyTimeTagging/`
  - JVM: `~/MyTimeTagging/`
  - iOS: `Documents/MyTimeTagging/`

### Platform expect/actual
- `currentTimeMillis(): Long`
- `startOfTodayMillis(): Long`
- `formatTimestamp(millis: Long): String` — `"yyyy-MM-dd HH:mm:ss"` (Locale.ROOT / en_US_POSIX)
- `formatDate(millis: Long): String` — `"yyyy-MM-dd"`
- `parseTimestamp(formatted: String): Long?`
- `saveFileToExportFolder(fileName: String, content: String): String?` — saves to fixed export dir, returns path
- `isWeekday(millis: Long): Boolean` — true for Mon-Fri
- `getHourOfDay(millis: Long): Int`
- `getMinuteOfHour(millis: Long): Int`
- `combineDateAndTime(dateMillis: Long, hour: Int, minute: Int): Long`

### Platform Integrations
- **Android**: Intent extras: `action` (check-in/check-out/oncl/export), `from` (yyyy-MM-dd), `to` (yyyy-MM-dd)
- **iOS**: `StampTimeIntent` (AppIntents) with action, fromDate, toDate parameters
- **Desktop**: CLI args: `[action] [--from yyyy-MM-dd] [--to yyyy-MM-dd]`
  - Examples: `./run check-in`, `./run export --from 2026-06-01 --to 2026-06-30`
- Date params override persisted settings when provided

### Business Rules
- Check-in enabled: no prior action OR last was check-out (in range)
- Check-out enabled: last was check-in OR oncl
- Oncl: once per configured date range (unified across app + shortcuts)
- Duration: chronological pairing (each check-in matched to next check-out, once)
- Total: sum of durations minus (lunch × weekday check-outs)

## Tech Stack
- Kotlin 2.4.0, Compose Multiplatform 1.11.1, Material 3 (1.11.0-alpha07)
- SQLDelight 2.0.2, Gradle 9.6.1, AGP 9.2.1
- Material Icons Extended 1.7.3 (pinned)
- Lifecycle ViewModel Compose (2.11.0-beta02)
- Android: compileSdk 37, minSdk 24, targetSdk 37
- Localization: EN (default) + DE

## Known Issues / Tech Debt
1. No SQLDelight migrations defined — add when schema changes
2. No unit tests yet — ViewModel is now testable with fake DatabaseHelper

## Build Commands
```
./gradlew :androidApp:assembleDebug
./gradlew :desktopApp:run
./gradlew :desktopApp:hotRun --auto
./gradlew :shared:testAndroidHostTest
./gradlew :shared:jvmTest
./gradlew :shared:iosSimulatorArm64Test
```
