This is a Kotlin Multiplatform project targeting Android, iOS, Desktop (JVM).

* [/iosApp](./iosApp/MyTimeTagging) contains an iOS application. Even if you're sharing your UI with Compose Multiplatform,
  you need this entry point for your iOS app. This is also where you should add SwiftUI code for your project.

* [/shared](./shared/src) is for code that will be shared across your Compose Multiplatform applications.
  It contains several subfolders:
  - [commonMain](./shared/src/commonMain/kotlin) is for code that's common for all targets.
  - Other folders are for Kotlin code that will be compiled for only the platform indicated in the folder name.
    For example, if you want to use Apple's CoreCrypto for the iOS part of your Kotlin app,
    the [iosMain](./shared/src/iosMain/kotlin) folder would be the right place for such calls.
    Similarly, if you want to edit the Desktop (JVM) specific part, the [jvmMain](./shared/src/jvmMain/kotlin)
    folder is the appropriate location.

### Running the apps

Use the run configurations provided by the run widget in your IDE's toolbar. You can also use these commands and options:

- Android app: `./gradlew :androidApp:assembleDebug`
- Desktop app:
  - Hot reload: `./gradlew :desktopApp:hotRun --auto`
  - Standard run: `./gradlew :desktopApp:run`
  - CLI usage: `./run [action]` (e.g., `./run clock-in`)
- iOS app: open [MyTimeTagging.xcodeproj](./iosApp/MyTimeTagging.xcodeproj) in Xcode and run it from there.

### Building Packages

To create installation packages for different platforms, use the following commands. Note that for Desktop, you must run the command on the target operating system (e.g., build MSI on Windows).

| Platform | Format | Build Type | Command | Output Location |
| :--- | :--- | :--- | :--- | :--- |
| **Android** | APK | **Debug** | `./gradlew :androidApp:assembleDebug` | `androidApp/build/outputs/apk/debug/` |
| | APK | Release | `./gradlew :androidApp:assembleRelease` | `androidApp/build/outputs/apk/release/` |
| | AAB | Release | `./gradlew :androidApp:bundleRelease` | `androidApp/build/outputs/bundle/release/` |
| **Desktop** | EXE | Release | `./gradlew :desktopApp:packageExe` | `desktopApp/build/compose/binaries/main/exe/` |
| | MSI | Release | `./gradlew :desktopApp:packageMsi` | `desktopApp/build/compose/binaries/main/msi/` |
| | DMG | Release | `./gradlew :desktopApp:packageDmg` | `desktopApp/build/compose/binaries/main/dmg/` |
| | DEB | Release | `./gradlew :desktopApp:packageDeb` | `desktopApp/build/compose/binaries/main/deb/` |
| **iOS** | IPA | Release | Xcode: **Product > Archive** | Xcode Organizer / Distribution Wizard |

*Note: Debug APKs are signed with a default debug key and can be installed directly. Release APKs/Bundles require a signing configuration to be installed on physical devices.*

### Versioning (Centralized)

App name and versions are managed centrally in `gradle/libs.versions.toml`:
- `app-name`
- `app-versionName`
- `app-versionCode`

These values are automatically injected into the Android, iOS, and Desktop build processes.

### Information Dialog

The app includes an **Info** screen accessible from the navigation drawer. It displays:
- App Name
- Version Name and Code
- A brief description of the application.

This ensures version transparency across all platforms.

### CLI Automation (Desktop)

The desktop app supports command-line actions:

```
./MyTimeTagging clock-in
./MyTimeTagging clock-out
./MyTimeTagging trav-in
./MyTimeTagging trav-out
./MyTimeTagging oncl
./MyTimeTagging ill
./MyTimeTagging vac
./MyTimeTagging export
```

ONCL, ILL and VAC are limited to once per day — the CLI will print an error if already used today.
Travel actions (`trav-in`/`trav-out`) are paired into sessions and included in total duration.

### App Intents (iOS)

The iOS app supports App Intents for automation with Shortcuts and Siri.
- **Action Types**: Clock In, Clock Out, Clock Toggle, Travel Start, Travel End, Travel Toggle, ONCL, Ill, Vac, Export.
- **Once-per-day guard**: ONCL, ILL and VAC actions are rejected if already stamped today.
- **Weekend guard**: ILL, VAC, and FLX actions are blocked on Saturdays and Sundays.
- **Export**: Generates a JSON file of time entries for the current month.
- **Automation**: You can use the "Stemple MyTimeTagging" action in the Shortcuts app.

### Android Shortcuts

Static shortcuts for Clock-In, Clock-Out, and Export are available via long-press on the app icon.
Intent-based automation supports all actions (`clock-in`, `clock-out`, `trav-in`, `trav-out`, `oncl`, `ill`, `vac`, `export`) via the `action` extra.
The UI automatically reloads when you open the app if shortcuts were used while it was in the background.

### Real-time Automation Sync

The app UI stays in sync with external automation (CLI, Intents, Shortcuts) through:
- **Reactive Database Observation**: SQLDelight coroutines automatically update all screens when the database changes.
- **Global Input State Observer**: A single observer watches all entries and uses calendar-day date comparison to keep button states (clock in/out, travel, ONCL/ILL/VAC) accurate — even across midnight without restarting the app.
- **Foreground Refresh**: The app re-fetches data whenever it is brought back to the foreground.

### User Interface Features

- **Smart Week Grouping**: Entries are grouped by week. By default, only the most recent week is expanded, while older weeks are collapsed to keep the view clean.
- **Persistent Layout**: Manual changes to which weeks are expanded/collapsed are remembered and restored when the app restarts.
- **Independent Views**: The "Show Data" and "Edit Data" screens maintain their own independent expansion states.
- **Year Selector**: A dropdown in the top bar lets you filter data by year or select "All" to view everything. When "All" is selected, week headers include the year (e.g., "2025 / Week 27").
- **Travel Tracking**: Dedicated buttons for starting and ending travel. Travel entries are visually marked in data lists and included in work duration calculations.
- **Filter Chips (Show Data)**: The "Show Data" screen displays interactive filter chips for ONCL, ILL, VAC, FLX, and Travel. Each chip shows the count (or total hours for Travel). Tapping a chip filters the list to show only matching sessions. Multiple chips can be active simultaneously (OR logic).
- **Weekend Restrictions**: Special actions for "Illness" (ILL), "Vacation" (VAC), and "Flex" (FLX) are automatically disabled on weekends to prevent accidental stamps. "On-Call" (ONCL) remains available.
- **Lunch Break Deduction**: Optional automatic deduction of 45 minutes (12:00–12:45) from work sessions. This only applies on weekdays; no deduction is made on weekends. Calculations use 1-minute precision to match the displayed time.
- **Bulk Delete**: In the "Edit Data" screen, a date-range delete function allows removing all entries between a selected start and end date, with a confirmation step showing the number of affected entries.
- **Statistics Screen**: Accessible from the navigation drawer, provides a monthly breakdown with total hours, average hours/day, work days count, and ONCL/ILL/VAC tallies per month. Labels and categories are fully localized (EN, DE).
- **Supporting Pane**: On large screens (tablets/desktops), a secondary pane provides a quick stats overview (Total Hours, ONCL, ILL, VAC counts) next to the main content.
- **Localization**: The app is fully localized in **English** (default) and **German**, including all screens, settings, and platform-specific elements (Shortcuts, App Intents).
- **Feedback**: Send feedback (bug reports, feature requests) directly from the app via the navigation drawer. Submissions are created as GitHub Issues.
- **Accessibility**: All interactive icons have content descriptions for screen readers.

### Settings

The app includes a settings dialog (accessible from the navigation drawer) with:
- **Theme**: Light, Dark, or System (follows device setting). Persisted across sessions.
- **Lunch Break**: Toggle automatic deduction of lunch breaks (45 min on weekdays).
- **Duration Format**: Choose between HH:MM (e.g., 08:30) or Decimal (e.g., 8.50) display for all durations. Decimal format uses rounding to the nearest hundredth for better precision.
- **Export Format**: Toggle between JSON and CSV (Excel) formats for data exports.
- **Export Folder**: Select a specific folder (like iCloud or Google Drive) to store and sync your JSON exports.

### Security

- **Code Protection**: Release builds are minified and obfuscated via R8/ProGuard.
- **Secure Network**: Encrypted communication (HTTPS) is enforced through Android Network Security Configuration.
- **Secret Handling**: API tokens are injected at build time and not stored in the repository.

### Data Import

The app supports JSON and CSV import via the "Edit Data" screen (upload icon in top bar). 
For JSON, the format matches the export format:
```json
[
    {"action": "clock-in", "timestamp": "14.07.2026, 09:00"},
    {"action": "clock-out", "timestamp": "14.07.2026, 17:30"}
]
```
For CSV, use a semicolon-delimited file with a `timestamp;action` header.

A Python conversion tool is available at `tools/convert_import.py` to merge legacy `YYYYMM.txt` files into a single importable JSON:
```bash
python tools/convert_import.py <folder_with_YYYYMM_files> [output_file]
```

### Running tests

You can run tests using the IDE's gutter icons (green arrows) or via the command line:

#### Run all tests
To run all unit tests for all platforms at once:
```bash
./gradlew test
```
To run tests along with additional checks (like Linting):
```bash
./gradlew check
```

#### Run tests for specific platforms
- **Android**: `./gradlew :shared:testAndroidHostTest`
- **Desktop (JVM)**: `./gradlew :shared:jvmTest`
- **iOS**: `./gradlew :shared:iosSimulatorArm64Test` (requires macOS and a running simulator)

#### IDE Integration
In Android Studio, you can right-click the `shared/src/commonTest` folder and select **Run 'Tests in...'** to run common tests across all supported local platforms.

---

Learn more about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html)…
