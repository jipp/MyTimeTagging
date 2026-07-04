This is a Kotlin Multiplatform project targeting Android, iOS, Desktop (JVM).

* [/iosApp](./iosApp/iosApp) contains an iOS application. Even if you're sharing your UI with Compose Multiplatform,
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
- iOS app: open the [/iosApp](./iosApp) directory in Xcode and run it from there.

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
./MyTimeTagging check-in
./MyTimeTagging check-out
./MyTimeTagging oncl
./MyTimeTagging ill
./MyTimeTagging vac
./MyTimeTagging export --from 2026-06-01 --to 2026-06-30
```

ONCL, ILL and VAC are limited to once per day — the CLI will print an error if already used today.

It also supports **JSON Import** via the GUI's "Edit Data" screen.

### App Intents (iOS)

The iOS app supports App Intents for automation with Shortcuts and Siri.
- **Action Types**: Check In, Check Out, ONCL, Ill, Vac, Export.
- **Once-per-day guard**: ONCL, ILL and VAC actions are rejected if already stamped today.
- **Export**: Generates a JSON file of time entries for a given date range (defaults to current month).
- **Automation**: You can use the "Stemple MyTimeTagging" action in the Shortcuts app.

### Android Shortcuts

Static shortcuts for Check-In, Check-Out, and Export are available via long-press on the app icon.
Intent-based automation supports all actions (`check-in`, `check-out`, `oncl`, `ill`, `vac`, `export`) via the `action` extra.
The UI automatically reloads when you open the app if shortcuts were used while it was in the background.

### Real-time Automation Sync

The app UI stays in sync with external automation (CLI, Intents, Shortcuts) through:
- **Reactive Database Observation**: SQLDelight coroutines automatically update the screen when the database changes.
- **Foreground Refresh**: The app re-fetches data whenever it is brought back to the foreground.
- **Background Sync**: A 10-second polling interval ensures the UI reflects changes from CLI commands even while the app is open.

### User Interface Features

- **Smart Week Grouping**: Entries are grouped by week. By default, only the most recent week is expanded, while older weeks are collapsed to keep the view clean.
- **Persistent Layout**: Manual changes to which weeks are expanded/collapsed are remembered and restored when the app restarts.
- **Independent Views**: The "Show Data" and "Edit Data" screens maintain their own independent expansion states.

### Settings

The app includes a settings dialog (accessible from the navigation drawer) with:
- **Theme**: Light, Dark, or System (follows device setting). Persisted across sessions.
- **Date Range**: Start/end date pickers for filtering displayed entries and exports. Default range is the full year 2026.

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
