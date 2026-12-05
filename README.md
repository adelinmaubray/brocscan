# Brocscan

Brocscan is a cross-platform app for checking entry tickets at a second-hand goods event. Each spot has a printed QR code. Staff import the list of spots,
select the entry they are working on, and then scan each QR code, or type the spot number and the last two characters of its code. All data is stored in a local
SQLite database, and the app keeps a running count of scanned spots per entry.

It runs on **Android**, **iOS** and **desktop (JVM)** from one shared Compose Multiplatform codebase. The canonical application version is **3.0.1-SNAPSHOT**, defined in `version.xcconfig` and used by Android, the iOS bundle's `BrocscanAppVersion` key, and the JVM project version. iOS marketing metadata and desktop installer metadata use the numeric version **3.0.1**, as required by those formats.

> The user interface is in French. The examples below quote the UI text as it appears in the app.

## Features

- **Import** spots from a plain-text, tab-separated file. Re-importing the same file is safe: spots are de-duplicated by QR code, and existing entries keep
  their scan progress.
- **Entry selection**, with a live `scanned/total` counter for each entry.
- **Camera QR scanning**, plus **manual entry** of the spot number and the last two characters of its code.
- **Feedback on every scan**: a modal, vibration and a sound for success or error.
- **Export** of all spots, with their scan time and refusal count, to a `.txt` file.
- **Delete all data**, protected by a secret numeric code.

## How a scan is validated

| Situation                         | Result                                                                                             |
|-----------------------------------|----------------------------------------------------------------------------------------------------|
| The code matches no spot          | Error: "Donnée invalide"                                                                           |
| The spot belongs to another entry | Error: "Mauvaise entrée", which tells the visitor which entry to go to                             |
| The spot was already scanned      | Error showing the first scan time. The spot's refusal counter goes up by one.                      |
| Otherwise                         | Success. The spot is stamped with the current time and the entry's scanned counter goes up by one. |

## Data files

### Import

The import reads a `.txt` file with one spot per line, four tab-separated columns and no header row:

| Column | Field    | Description                                                   |
|--------|----------|---------------------------------------------------------------|
| 1      | `number` | Spot number, used for manual entry. Should be unique.         |
| 2      | `code`   | Content of the spot's QR code. Must be unique.                |
| 3      | `entry`  | Entry the spot belongs to. Entries are created automatically. |
| 4      | `user`   | Id of the spot's holder.                                      |

Example (the columns are separated by tab characters):

```text
A12	179596828060039	1	843
B07	177351299079737	2	1057
```

Rules:

- Blank lines are skipped.
- A line that does not have exactly four fields aborts the whole import before anything is written. The error message names the line number.
- Spots whose QR code is already in the database are skipped.

### Export

The export writes every spot to a tab-separated `.txt` file, with a header row:

```text
N°	QRCode	Heure	Refus	User
A12	179596828060039	14:05:31	0	843
```

The columns are the spot number, the QR code, the scan time (`HH:mm:ss`), the refusal count and the holder. The default file name is
`qr_code_export_<date>_<time>.txt`.

The export is a report, not a backup. See [Known limitations](#known-limitations).

## Usage

On the main screen:

1. **Import**: tap the download icon and pick a `.txt` file.
2. **Choose an entry**: tap the entry you are working on in the list. Each row shows `scanned/total`.
3. **Scan**: tap the QR icon and point the camera at the code. Or type the spot number followed by the last two characters of its code in the **n° + code**
   field, then press Done or tap the check icon.
4. **Export**: tap the upload icon and choose where to save the file.
5. **Delete**: tap the trash icon and enter the secret code. This removes every entry and every spot.

## Architecture

### Platforms

| Platform      | Host                                                    | Database driver                  | Distribution                            |
|---------------|---------------------------------------------------------|----------------------------------|-----------------------------------------|
| Android       | `androidApp/` (`MainActivity`), minSdk 24, targetSdk 36 | `AndroidSqliteDriver`            | APK and App Bundle via Gradle           |
| iOS           | `iosApp/` (SwiftUI host for `MainViewController`)       | `NativeSqliteDriver`             | Xcode project                           |
| Desktop (JVM) | `desktopApp/` (`main`)                                  | `JdbcSqliteDriver` (SQLite file) | DMG (macOS), MSI (Windows), DEB (Linux) |

### Modules

```text
brocscan/
├── androidApp/   Android application (MainActivity, manifest, resources)
├── desktopApp/   Desktop application (main(), packaging config, icons)
├── iosApp/       Xcode project that hosts the shared Compose UI
└── shared/       Kotlin Multiplatform module with the app logic and UI
    └── src/
        ├── commonMain/   UI, domain logic, SQLDelight schema, Koin setup
        ├── androidMain/  Android implementations (SQLite driver, vibration, sound)
        ├── iosMain/      iOS implementations and MainViewController
        └── jvmMain/      Desktop implementations (SQLite driver, sound)
```

The main packages under `shared/src/commonMain/kotlin/be/ami/maubray/brocscan/` are:

| Package       | Purpose                                                                                                                                                              |
|---------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `singleton/`  | App-wide services: `EntryService` (entries and current selection), `SpotScanner` (scan validation), `FileManagement` (import and export), `ModalManager`, `Snackbar` |
| `database/`   | `BrocDatabase` (SQLDelight wiring), `EntryRepository`, `SpotRepository`                                                                                              |
| `utils/`      | Import parsing, export formatting and entry aggregation                                                                                                              |
| `composable/` | Compose UI, including the `layout/` screens and components                                                                                                           |
| `di/`         | Koin application and modules                                                                                                                                         |
| `style/`      | Colours and typography                                                                                                                                               |

### Data model

The schema is defined in `shared/src/commonMain/sqldelight/`:

- **`entry`**: `id`, `total` (number of spots in the entry) and `scanned` (number of spots scanned so far).
- **`spot`**: `number`, `user`, `entry` (foreign key to `entry`, deleted with it), `code` (unique), `scanned` (timestamp, `NULL` until the spot is scanned) and
  `refusal` (number of rejected re-scans).

### Dependency injection

The app uses Koin Annotations with the Koin Compiler Plugin, so the dependency graph is checked at compile time. `initKoin()` in `di/Koin.kt` is called from
each platform's entry point: `MainActivity` on Android, `main()` on desktop and `MainViewController()` on iOS. Platform-specific code is either an `expect`/
`actual` pair (vibration and sound) or a per-platform Koin module (the SQLite driver).

### Tech stack

| Component                              | Version             |
|----------------------------------------|---------------------|
| Kotlin                                 | 2.4.10              |
| Compose Multiplatform                  | 1.12.2 (Material 3) |
| Android Gradle Plugin                  | 9.1.1               |
| Gradle wrapper                         | 9.3.1               |
| SQLDelight                             | 2.3.2               |
| Koin (Annotations and Compiler Plugin) | 4.2.2 / 1.2.3       |
| FileKit (file picker and saver)        | 0.17.1              |
| qr-kit (QR scanner)                    | 3.1.3               |
| kotlinx-datetime                       | 0.8.0               |

Versions are defined in `gradle/libs.versions.toml`.

## Getting started

### Prerequisites

- **JDK**: the Gradle daemon is pinned to JDK 21 in `gradle/gradle-daemon-jvm.properties`, and Gradle downloads it if needed. CI builds with JDK 25.
- **Android**: an Android SDK. Android Studio installs one. Gradle reads its location from `local.properties`, which is not committed.
- **iOS**: macOS with Xcode. Gradle downloads the Kotlin/Native toolchain on the first build.
- **Desktop installers**: build each installer on the operating system it targets.

Use the included Gradle wrapper (`./gradlew`, or `gradlew.bat` on Windows). No separate Gradle install is needed.

### Android

Open the project in Android Studio and run the `androidApp` configuration. To build installable files, see [Building artifacts](#building-artifacts).

### iOS

1. Open `iosApp/iosApp.xcodeproj` in Xcode.
2. To run on a physical device, set your development team (`TEAM_ID`) in `iosApp/Configuration/Config.xcconfig`.
3. Run the `iosApp` scheme. A build phase runs `./gradlew :shared:embedAndSignAppleFrameworkForXcode` to build the `Shared` framework.

### Desktop

```bash
./gradlew :desktopApp:run
```

The desktop window is always on top. To build installable files, see [Building artifacts](#building-artifacts).

## Bumping application versions

There is no dedicated version-bump command. Update the shared version configuration and the iOS numeric marketing version:

1. Set `APP_VERSION` in the root `version.xcconfig` to the new version, including any suffix, for example `APP_VERSION=3.0.2-SNAPSHOT`. The root `build.gradle.kts` reads this value and assigns it to every Gradle project, so Android's `versionName` and the desktop JVM project/JAR version follow it automatically.
2. Update `MARKETING_VERSION` in `iosApp/Configuration/Config.xcconfig` to the corresponding numeric version without a suffix, for example `3.0.2`. iOS reads `APP_VERSION` from the included `version.xcconfig` for the `BrocscanAppVersion` bundle key; keep `MARKETING_VERSION` numeric for Apple tooling.
3. For store submissions, also increment Android's `versionCode` in `androidApp/build.gradle.kts` and iOS's `CURRENT_PROJECT_VERSION` in `iosApp/Configuration/Config.xcconfig` as required by the respective stores. These are build numbers, separate from the user-facing version.
4. Do not edit the platform version values in other places: Android and the JVM inherit the Gradle project version. Desktop JARs use the full version, while DMG and MSI metadata use its numeric part (before any `-` suffix).
5. Verify the Android and desktop builds with `./gradlew :androidApp:assembleDebug :desktopApp:packageUberJarForCurrentOS`. On macOS, build the iOS scheme in Xcode and confirm its marketing version and `BrocscanAppVersion` bundle value.

## Building artifacts

Run every command from the repository root with the Gradle wrapper. Outputs are written under each module's `build/` directory.

| Platform | Artifact | Command | Output |
|---|---|---|---|
| Android | Debug APK (signed with the debug key) | `./gradlew :androidApp:assembleDebug` | `androidApp/build/outputs/apk/debug/androidApp-debug.apk` |
| Android | Release APK (signed when `androidApp/keystore.properties` is set up) | `./gradlew :androidApp:assembleRelease` | `androidApp/build/outputs/apk/release/androidApp-release.apk` |
| Android | Release App Bundle (signed when `androidApp/keystore.properties` is set up) | `./gradlew :androidApp:bundleRelease` | `androidApp/build/outputs/bundle/release/androidApp-release.aab` |
| iOS | Simulator app | `xcodebuild` (see below) | `build/Build/Products/Debug-iphonesimulator/brocscan.app` |
| iOS | Device or App Store archive | Xcode: **Product → Archive** | `.xcarchive` in the Xcode Organizer |
| Desktop (JVM) | Runnable JAR | `./gradlew :desktopApp:packageUberJarForCurrentOS` | `desktopApp/build/compose/jars/be.ami.maubray.brocscan-<os>-<arch>-3.0.1-SNAPSHOT.jar` |
| Desktop (JVM) | App image (bundled runtime) | `./gradlew :desktopApp:createDistributable` | `desktopApp/build/compose/binaries/main/app/be.ami.maubray.brocscan/` |
| Desktop (JVM) | Installer: DMG, MSI or DEB | `packageDmg`, `packageMsi` or `packageDeb` on the matching OS | `desktopApp/build/compose/binaries/main/<format>/` |

### Android

```bash
./gradlew :androidApp:assembleDebug     # debug APK
./gradlew :androidApp:assembleRelease   # release APK
./gradlew :androidApp:bundleRelease     # release App Bundle for the Play Console
```

- Install a debug build on a connected device with `adb install androidApp/build/outputs/apk/debug/androidApp-debug.apk`.
- **Release signing**: copy `androidApp/keystore.properties.example` to `androidApp/keystore.properties` and fill in your keystore path, passwords and key alias as plain `key=value` lines. A relative `storeFile` is resolved from `androidApp/`. Both the properties file and keystore files (`*.jks`) are git-ignored. Without the properties file, release artifacts are unsigned and must be signed before installing or uploading.
- Debug and release builds share the application ID `be.ami.maubray.brocscan`. Android won't install a release build over a debug build because the signatures differ, so uninstall the debug build first.
- Release builds are not minified (`isMinifyEnabled = false`).

### iOS

iOS artifacts require macOS and Xcode.

1. Set your development team (`TEAM_ID`) in `iosApp/Configuration/Config.xcconfig`. This is required for device and archive builds.
2. For a simulator build, run the same command as CI:

   ```bash
   xcodebuild build \
     -project iosApp/iosApp.xcodeproj \
     -scheme iosApp \
     -configuration Debug \
     -sdk iphonesimulator \
     -destination 'generic/platform=iOS Simulator' \
     CODE_SIGNING_ALLOWED=NO \
     -derivedDataPath build
   ```

3. For a device or App Store build, select the `iosApp` scheme and a destination in Xcode, then choose **Product → Archive**. Distribute the archive from the Organizer.

The Xcode build phase calls `./gradlew :shared:embedAndSignAppleFrameworkForXcode` to build the `Shared` framework. That task reads environment variables that Xcode sets, so build the app through Xcode rather than running the task by hand.

### Desktop (JVM)

```bash
./gradlew :desktopApp:packageUberJarForCurrentOS   # single runnable JAR
./gradlew :desktopApp:createDistributable          # app image with a bundled runtime
./gradlew :desktopApp:packageDistributionForCurrentOS  # installer for the current OS
```

- **JAR**: run it with `java -jar desktopApp/build/compose/jars/be.ami.maubray.brocscan-<os>-<arch>-3.0.1-SNAPSHOT.jar`. This needs an installed Java runtime. The build uses JDK 21.
- **App image**: the folder `desktopApp/build/compose/binaries/main/app/be.ami.maubray.brocscan/` includes its own runtime (`lib/runtime`). Launch the executable in its `bin/` folder; no Java installation is needed.
- **Installers** are created by `packageDmg` (macOS), `packageMsi` (Windows) and `packageDeb` (Linux). Run each one on the operating system it targets. `packageDeb` needs `dpkg-deb`, so build the DEB on a Debian or Ubuntu system. On Fedora it fails with `Invalid or unsupported type: [deb]`, and `packageDistributionForCurrentOS` fails there for the same reason. Use the app image or the JAR instead.
- Add `Release` to a task name for release variants, for example `packageReleaseUberJarForCurrentOS` or `packageReleaseDmg`.

## Permissions

- **Android**: `CAMERA` (QR scanning) and `VIBRATE` (feedback).
- **iOS**: camera access, described by `NSCameraUsageDescription` in `Info.plist`.

