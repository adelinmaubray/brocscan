# Brocscan

Brocscan is a cross-platform app for checking entry tickets at a second-hand goods event. Each spot has a printed QR code. Staff import the list of spots,
select the entry they are working on, and then scan each QR code, or type the spot number and the last two characters of its code. All data is stored in a local
SQLite database, and the app keeps a running count of scanned spots per entry.

It runs on **Android**, **iOS** and **desktop (JVM)** from one shared Compose Multiplatform codebase. The canonical application version is **3.0.1-SNAPSHOT**, defined in `version.xcconfig` and used by Android, the iOS bundle's `BrocscanAppVersion` key, and the desktop JAR. iOS marketing metadata and desktop installer metadata use the numeric version **3.0.1**, as required by those formats.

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
| Android       | `androidApp/` (`MainActivity`), minSdk 24, targetSdk 36 | `AndroidSqliteDriver`            | APK and App Bundle via Kotlin Toolchain |
| iOS           | `iosApp/` (SwiftUI host for `MainViewController`)       | `NativeSqliteDriver`             | Toolchain-managed Xcode project         |
| Desktop (JVM) | `desktopApp/` (`main`)                                  | `JdbcSqliteDriver` (SQLite file) | JAR, app image, DMG, MSI, DEB           |

### Modules

```text
brocscan/
├── kotlin, kotlin.bat  Pinned Kotlin Toolchain wrappers
├── project.yaml        Root module and local-plugin registry
├── androidApp/         Android app module, manifest, resources and `module.yaml`
├── desktopApp/         JVM app module, `src/main.kt`, icons and `module.yaml`
├── iosApp/             SwiftUI host, `src/`, Xcode project and `module.yaml`
├── plugins/            SQLDelight codegen and desktop packaging plugins
└── shared/             KMP module, `module.yaml`, `composeResources/`, `sqldelight/`
    ├── src/             Common Kotlin sources
    ├── src@android/     Android actuals and SQLite driver
    ├── src@ios/         iOS actuals, SQLite driver and `MainViewController`
    └── src@jvm/         Desktop actuals and SQLite driver
```

The main packages under `shared/src/be/ami/maubray/brocscan/` are:

| Package       | Purpose                                                                                                                                                              |
|---------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `singleton/`  | App-wide services: `EntryService` (entries and current selection), `SpotScanner` (scan validation), `FileManagement` (import and export), `ModalManager`, `Snackbar` |
| `database/`   | `BrocDatabase` (SQLDelight wiring), `EntryRepository`, `SpotRepository`                                                                                              |
| `utils/`      | Import parsing, export formatting and entry aggregation                                                                                                              |
| `composable/` | Compose UI, including the `layout/` screens and components                                                                                                           |
| `di/`         | Koin application and modules                                                                                                                                         |
| `style/`      | Colours and typography                                                                                                                                               |

### Data model

The schema is defined in `shared/sqldelight/`:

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
| Kotlin Toolchain CLI                   | 0.13.0              |
| Kotlin                                 | 2.4.10              |
| Compose Multiplatform                  | 1.12.2 (Material 3) |
| SQLDelight runtime                     | 2.3.2               |
| SQLDelight code generator              | 2.4.0               |
| Koin (Annotations and Compiler Plugin) | 4.2.2 / 1.2.3       |
| FileKit (file picker and saver)        | 0.17.1              |
| qr-kit (QR scanner)                    | 3.1.3               |
| kotlinx-datetime                       | 0.8.0               |

Library versions are defined in `gradle/libs.versions.toml`. Application, iOS marketing and platform build versions are defined in `version.xcconfig`; the wrapper synchronizes Android's literal `module.yaml` values before running the Toolchain.

## Getting started

### Prerequisites

- **JDK 25**: required by the pinned Kotlin Toolchain wrapper and `jpackage` packaging tasks.
- **Python 3**: the wrapper uses `tools/sync-version.py` to copy version values into Android's `module.yaml`.
- **Android**: an installed Android SDK and platform tools; Android Studio can install them.
- **iOS**: macOS with Xcode. The iOS app uses the Toolchain-managed project at `iosApp/module.xcodeproj`.
- **Desktop installers**: build each installer on its target OS; DEB packaging also requires `dpkg-deb`.

Use the pinned wrapper (`./kotlin`, or `kotlin.bat` on Windows). It downloads the Kotlin Toolchain distribution on first use; no Gradle installation is needed.

### Android

Build the Android app with `./kotlin build --module androidApp --variant debug`. To create a Play Store bundle, use `./kotlin package --module androidApp --format aab`.

### iOS

1. Open `iosApp/module.xcodeproj` in Xcode.
2. To run on a physical device, set your development team (`TEAM_ID`) in `iosApp/Configuration/Config.xcconfig`.
3. Run the `iosApp` scheme. Its build phase calls the pinned wrapper's `toolxcode-integration` command to build and embed the shared framework.

### Desktop

```bash
./kotlin run --module desktopApp
```

The desktop window is always on top. To build installable files, see [Building artifacts](#building-artifacts).

## Bumping application versions

`version.xcconfig` is the canonical version source. Update these values together when preparing a release:

```properties
APP_VERSION=3.0.2-SNAPSHOT
MARKETING_VERSION=3.0.2
CURRENT_PROJECT_VERSION=2
ANDROID_VERSION_CODE=2
```

`APP_VERSION` is the full version used by Android, the iOS `BrocscanAppVersion` key, and the desktop JAR. `MARKETING_VERSION` must be numeric for iOS and native installers. The wrapper runs `tools/sync-version.py` before every Toolchain command to synchronize `APP_VERSION` and `ANDROID_VERSION_CODE` into Android's literal `module.yaml`; do not edit those copied values directly. `CURRENT_PROJECT_VERSION` and `ANDROID_VERSION_CODE` are independent store build numbers.

## Building artifacts

Run commands from the repository root with `./kotlin` (or `kotlin.bat` on Windows). Build outputs are under the root `build/tasks/` directory.

| Platform | Artifact | Command | Output |
|---|---|---|---|
| Android | Debug APK | `./kotlin build -m androidApp -v debug` | `build/tasks/_androidApp_buildAndroidDebug/gradle-project-debug.apk` |
| Android | Release APK | `./kotlin build -m androidApp -v release` | `build/tasks/_androidApp_buildAndroidRelease/gradle-project-release-unsigned.apk` |
| Android | Release App Bundle | `./kotlin package -m androidApp -f aab` | `build/tasks/_androidApp_bundleAndroid/gradle-project-release.aab` |
| iOS | Simulator app | `xcodebuild` (see below) | `build/Build/Products/Debug-iphonesimulator/brocscan.app` |
| iOS | Device or App Store archive | Xcode: **Product → Archive** | `.xcarchive` in the Xcode Organizer |
| Desktop (JVM) | Runnable JAR | `./kotlin do runnableJar` | `build/tasks/_desktopApp_runnableJar@desktop-packaging/be.ami.maubray.brocscan-linux-x64-3.0.1-SNAPSHOT.jar` |
| Desktop (JVM) | App image | `./kotlin do appImage` | `build/tasks/_desktopApp_appImage@desktop-packaging/be.ami.maubray.brocscan/` |
| Desktop (JVM) | DMG, MSI or DEB | `./kotlin do dmg`, `msi` or `deb` on the matching host | `build/tasks/_desktopApp_<format>@desktop-packaging/` |

### Android

```bash
./kotlin build -m androidApp -v debug    # debug APK
./kotlin build -m androidApp -v release  # release APK
./kotlin package -m androidApp -f aab    # release App Bundle
```

- Install the debug build with `adb install build/tasks/_androidApp_buildAndroidDebug/gradle-project-debug.apk`.
- **Release signing**: copy `androidApp/keystore.properties.example` to `androidApp/keystore.properties` and fill in the keystore path, passwords and alias. The file and keystore are git-ignored. Without credentials, both release outputs are unsigned. With credentials, the App Bundle is signed; this pinned Toolchain release still emits the release APK unsigned.
- Debug and release builds share application ID `be.ami.maubray.brocscan`. Release shrinking and obfuscation are disabled by the ProGuard rules.

### iOS

iOS builds require macOS and Xcode. Set `TEAM_ID` in `iosApp/Configuration/Config.xcconfig` for device and archive builds. For a simulator build, run:

```bash
xcodebuild build \
  -project iosApp/module.xcodeproj \
  -scheme iosApp \
  -configuration Debug \
  -sdk iphonesimulator \
  -destination 'generic/platform=iOS Simulator' \
  CODE_SIGNING_ALLOWED=NO \
  -derivedDataPath build
```

The project build phase invokes `kotlin toolxcode-integration` through the pinned wrapper; it does not call Gradle. Device and App Store builds use the `iosApp` scheme and Xcode's **Product → Archive** flow.

### Desktop (JVM)

```bash
./kotlin run -m desktopApp
./kotlin do runnableJar
./kotlin do appImage
./kotlin do deb  # Debian/Ubuntu with dpkg-deb
./kotlin do dmg  # macOS
./kotlin do msi  # Windows with WiX available to jpackage
```

The JAR uses the full `APP_VERSION` and needs a Java runtime. The app image bundles a runtime. Installers use numeric `MARKETING_VERSION`, the package identity `be.ami.maubray.brocscan`, and the matching `icon.icns`, `icon.ico` or `icon.png`; each native installer must be built on its target operating system.

## CI

`.github/workflows/build.yml` uses the pinned wrapper, JDK 25 and Python 3. It tests SQLDelight code generation, builds Android debug/release outputs and an App Bundle, builds the iOS simulator app on macOS, and packages DEB, DMG and MSI artifacts on Linux, macOS and Windows runners respectively.

## Permissions

- **Android**: `CAMERA` (QR scanning) and `VIBRATE` (feedback).
- **iOS**: camera access, described by `NSCameraUsageDescription` in `iosApp/src/Info.plist`.

