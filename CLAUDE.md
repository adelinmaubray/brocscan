# brocscan — Agent Coding Guidelines

## Project Overview

**brocscan** is a Kotlin Multiplatform (KMP) application for scanning tickets to enter a second-hand goods event. It imports a list of spots from a tab-separated `.txt` file into a local SQLite database, lets the user select an entry (gate), then validates each spot's QR code (or a typed number plus check code) against the selected entry. It targets **Android**, **iOS**, and **Desktop (JVM)** using Compose Multiplatform for a shared UI.

- **Package**: `be.ami.maubray.brocscan`
- **Application version**: `3.0.1-SNAPSHOT` from `version.xcconfig`, used by Android, the iOS bundle's `BrocscanAppVersion`, and the JVM project; iOS marketing and desktop installer metadata use numeric `3.0.1`
- **Build system**: Gradle 9.3.1 (Kotlin DSL) with Version Catalogs (`libs.*`); AGP 9.1.1; Kotlin 2.4.10
- **UI framework**: Compose Multiplatform 1.12.2 (Material 3)
- **Database**: SQLDelight 2.3.2 (SQLite on every platform)
- **Dependency injection**: Koin 4.2.2 with the Koin Compiler Plugin 1.2.3 (Annotations style)
- **Android**: minSdk 24, targetSdk 36, compileSdk 37
- **JVM**: bytecode target 11 (`jvmTarget = JVM_11` in `shared` and `androidApp`); Gradle runs on JDK 21 (`gradle/gradle-daemon-jvm.properties`); CI builds with JDK 25
- **Language**: user-facing strings are in French; code comments and identifiers are in English

## Module Structure

```
brocscan/
├── androidApp/          # Android application module (com.android.application)
├── desktopApp/          # Desktop (JVM) application module (Compose Desktop)
├── iosApp/              # Xcode project (SwiftUI host for the Shared framework)
├── shared/              # Shared KMP module (core logic + UI + DB + DI)
│   └── src/
│       ├── commonMain/  # Shared code across all platforms
│       ├── androidMain/ # Android actuals + Android SQLite driver
│       ├── iosMain/     # iOS actuals + Native SQLite driver + MainViewController.kt
│       └── jvmMain/     # JVM/Desktop actuals + JDBC SQLite driver
├── .github/workflows/   # CI: Android debug build + iOS simulator build
├── gradle/              # Gradle wrapper + version catalog (libs.versions.toml)
├── build.gradle.kts     # Root build file (plugins only)
└── settings.gradle.kts  # Project settings; includes androidApp, desktopApp, shared
```

### Shared Module Source Sets

`shared` uses the `com.android.kotlin.multiplatform.library` plugin (namespace `be.ami.maubray.brocscan.shared`). Its targets are Android, JVM, `iosArm64`, and `iosSimulatorArm64` (static framework named `Shared`).

- **`commonMain`** — All shared code (package `be.ami.maubray.brocscan`):
  - `App.kt` — Main `@Composable` entry point `App(contentPadding)`: top bar, snackbar host, global `Modal()`, screen layout
  - `Platform.kt`, `DeviceVibrator.kt`, `SoundPlayer.kt` — `expect` declarations: `getPlatform()`, `createDeviceVibrator()`, `createSoundPlayer()`
  - `di/Koin.kt` — Koin setup: `AppModule`, `@KoinApplication BrocKoinApp`, `initKoin()`
  - `database/` — `BrocDatabase` (wraps the generated `AppDatabase`, defines column adapters), `EntryRepository`, `SpotRepository`, `DATABASE_NAME`
  - `singleton/` — App-wide `@Singleton` services: `EntryService`, `SpotScanner`, `ModalManager`, `Snackbar`, `FileManagement`
  - `utils/` — Pure helpers: `SpotParser` (import), `SpotExporter` (export), `EntryComposer` (derives entries from spots)
  - `composable/` — Reusable components: `Modal.kt`, `RadioGroup.kt`
  - `composable/layout/` — Screen sections: `TopBar`, `EntryHeader`, `QrCodeScannerIcon`, `QrCodeReader`, `ManualEntry`, `DataActions`
  - `style/` — `ColorScheme.kt` (`appColorScheme`, `RED`, `GREEN`), `Font.kt` (`appTypography()`, bundled Baloo Chettan 2)
  - `sqldelight/be/ami/maubray/brocscan/` — SQLDelight schema and queries (`Entry.sq`, `Spot.sq`)
  - `composeResources/` — Compose Multiplatform resources (`drawable/`, `font/`, `files/sounds/`), accessed through the generated `brocscan.shared.generated.resources.Res`
- **`androidMain`** — `Platform.android.kt`; `DeviceVibrator.android.kt` (`AndroidVibratorContext`, set in `MainActivity`); `SoundPlayer.android.kt` (`MediaPlayer` reading the compose resources from assets); `database/DatabaseDriver.android.kt` (`AndroidSqliteDriver`)
- **`iosMain`** — `Platform.ios.kt`; `DeviceVibrator.ios.kt`; `SoundPlayer.ios.kt` (`AVAudioPlayer`); `database/DatabaseDriver.ios.kt` (`NativeSqliteDriver`); `MainViewController.kt` (calls `initKoin()`, then `App()`)
- **`jvmMain`** — `Platform.jvm.kt`; `DeviceVibrator.jvm.kt` (no-op); `SoundPlayer.jvm.kt` (`javax.sound.sampled` Clip, MP3 decoded via `mp3spi`); `database/DatabaseDriver.jvm.kt` (`JdbcSqliteDriver`, creates the schema when the DB file is new)

There are only three `expect` declarations (`getPlatform`, `createDeviceVibrator`, `createSoundPlayer`). Database drivers are not expect/actual: each platform provides its own `@Configuration` Koin module (see Dependency Injection).

## Domain Model

- **Entry** (`Entry.sq`, table `entry`): an entrance (*Entrée*) with `total` spots and a `scanned` counter.
- **Spot** (`Spot.sq`, table `spot`): a numbered place (*emplacement*) that belongs to an entry. Fields: `number`, `user`, `entry`, unique QR `code`, `scanned` (`LocalDateTime`, null until scanned), `refusal` (count of rejected re-scans).
- **Import** (`SpotParser`): each line is `number<TAB>code<TAB>entry<TAB>user`. A line with any other field count aborts the whole import.
- **Export** (`SpotExporter`): tab-separated, with header `N°  QRCode  Heure  Refus  User`.
- **Validation** (`SpotScanner`): the spot must exist, belong to the selected entry, and not have been scanned yet. A repeated scan increments `refusal`. Manual entry is the spot number followed by the last two characters of its code.
- **Reset** (`DataActions`): deletes all spots and entries, guarded by a confirmation code.

## Key Dependencies

Managed via Gradle Version Catalog (`gradle/libs.versions.toml`). Versions are declared only there.

- **Compose** (`commonMain`): runtime, foundation, material3, material-icons-extended, UI, components-resources, ui-tooling-preview; `ui-tooling` in `androidMain`
- **DI**: Koin BOM, `koin-core`, `koin-annotations`, `koin-compose` (`commonMain`); `koin-android` (`androidMain`); Koin Compiler Plugin (applied in `shared` only)
- **Database**: SQLDelight `runtime`, `primitive-adapters`, `coroutines-extensions` (`commonMain`); `android-driver` (Android), `native-driver` (iOS), `sqlite-driver` (JVM)
- **Files**: FileKit `filekit-dialogs` and `filekit-dialogs-compose` (exposed as `api` from `shared`)
- **QR code scanning**: `qr-kit` (`qrscanner.QrScanner`, exposed as `api` from `shared`)
- **Audio (JVM only)**: `mp3spi`, so `javax.sound` can play MP3
- **Logging (desktop only)**: `slf4j-nop` silences SLF4J
- **Utilities**: `kotlinx-datetime`
- **Testing**: `kotlin-test` is declared for `commonTest`, but no test sources exist yet

## Dependency Injection (Koin)

Current setup (verified in the code):

- The Koin Compiler Plugin is applied in `shared/build.gradle.kts` (alias `koinCompiler`, declared `apply false` in the root build). `androidApp` and `desktopApp` don't apply it, and all Koin definitions live in `shared`.
- `di/Koin.kt` holds:
  - `AppModule` (`@Module @ComponentScan("be.ami.maubray.brocscan")`): provides the `DeviceVibrator` and `SoundPlayer` singletons through `createDeviceVibrator()` and `createSoundPlayer()`.
  - `BrocKoinApp` (`@KoinApplication(modules = [AppModule::class])`).
  - `initKoin(appDeclaration)`: idempotent (returns early if Koin is already started). It calls `startKoin<BrocKoinApp>` from `org.koin.plugin.module.dsl`.
- Platform SQL drivers come from `@Configuration` modules in each platform's `database/` package: `JvmDatabaseModule`, `AndroidDatabaseModule` (takes the Android `Context` via `@Provided`), and `IosDatabaseModule`.
- Entry points call `initKoin()`: `MainActivity` (passes `androidContext`), `desktopApp/.../main.kt`, and `MainViewController.kt` on iOS.
- Composables get services with `koinInject<T>()` from `org.koin.compose`. Singletons receive dependencies through their constructors. `@Provided` is used only for values Koin can't create: the SQL driver in `BrocDatabase`, and the Android `Context`.

Guidelines:

- Before changing dependency injection, inspect Gradle dependencies and existing definitions to confirm the setup; don't assume.
- Use Koin Annotations style, not the DSL, for Koin definitions. The one DSL call, `startKoin`, comes from the Compiler Plugin's DSL. Don't mix styles or migrate existing code unless requested.
- New services: annotate with `@Singleton` in their package (`singleton/` or `database/`). `@ComponentScan` picks them up. Platform-only bindings go in a `@Configuration` module in the platform source set.
- Prefer constructor injection and keep definitions with their owning feature or Gradle module. Use the Koin API appropriate to each entry point rather than `KoinComponent`.
- Don't add Koin KSP artifacts; the Compiler Plugin provides the compile-time checks. Consult the matching Koin skill below for setup, migrations, implementation, or diagnosis.

## FileKit (Kotlin Multiplatform file APIs)

- Docs: https://filekit.mintlify.app (MCP server: https://filekit.mintlify.app/mcp, full text: https://filekit.mintlify.app/llms-full.txt).
- Modules: `filekit-core` (PlatformFile, read/write, file system), `filekit-dialogs` (suspend pickers/saver),
  `filekit-dialogs-compose` (`remember…Launcher` for Compose), `filekit-coil` (Coil 3 support). Group `io.github.vinceglb`. The project uses core, dialogs, and dialogs-compose.
- Most APIs are extension functions: import them from `io.github.vinceglb.filekit` (core),
  `io.github.vinceglb.filekit.dialogs`, `io.github.vinceglb.filekit.dialogs.compose`, or `io.github.vinceglb.filekit.coil`.
- Use `PlatformFile`, not `java.io.File` or `NSURL`, in shared code. Reading and writing (`readBytes()`, `readString()`,
  `write()`, `writeString()`) are `suspend` functions.
- Pickers return `null` when the user cancels, except `SingleWithState`/`MultipleWithState`, which emit
  `FileKitPickerState.Cancelled`. Prefer Compose launcher overloads that take `onError`.
- Platform setup: `FileKit.init(appId = ...)` on JVM desktop, Linux native, and Windows native before using app
  directories. On Android, `FileKit.init(activity)` before calling suspend dialog APIs (Compose launchers do it for you).
- Some APIs are platform-specific (for example, the file saver is not available on JS/Wasm; use `FileKit.download`).
  Check https://filekit.mintlify.app/platform-support before using an API in `commonMain`.
- Project usage: `singleton/FileManagement.kt`. The import uses `rememberFilePickerLauncher(type = FileKitType.File(extensions = listOf("txt")), onError = …)`. The export uses `FileKit.openFileSaver` with `writeString`.
- Init calls: `FileKit.init(this)` in `MainActivity`; `FileKit.init(appId = "be.ami.maubray.brocscan")` in `desktopApp/.../main.kt`. There is no init call on iOS.

## Coding Conventions

### Kotlin Style

- **Indentation**: 4 spaces per the standard. The existing code mixes tabs and spaces (most `commonMain` files use tabs), so match the file you're editing.
- **Naming**: camelCase for functions/variables, PascalCase for classes/composables
- **Imports**: Grouped and sorted (standard library → third-party → project)
- **Composables**: Function-style composables with `@Composable` annotation, PascalCase names
- **Expect/Actual**: Use `expect` in `commonMain` and `actual` in platform-specific source sets for platform-specific behavior

### Compose Guidelines

- Use Material 3 components (`MaterialTheme`, `Scaffold`, etc.)
- Define app-specific color scheme and typography in `style/` package
- Use `Modifier` chaining for layout adjustments
- Keep composables focused and single-purpose
- Composables inject what they need with `koinInject<T>()`
- User feedback goes through singletons, not ad-hoc state in screens: `Snackbar.show(message)` for snackbars, and `ModalManager.showSuccess` / `showError` / `showModal` for dialogs. The modal helpers also vibrate and play a sound.

### SQLDelight

- Schema files live in `shared/src/commonMain/sqldelight/be/ami/maubray/brocscan/` (`Entry.sq`, `Spot.sq`). The generated database class is `AppDatabase` in package `be.ami.maubray.brocscan`.
- Generated code is in `shared/build/generated/sqldelight/` and is regenerated on build.
- Use typed queries defined in `.sq` files. Call them only through the repositories in `database/`.
- Custom column types are mapped in `database/BrocDatabase.kt`: `Int` columns use `IntColumnAdapter`, and `Spot.scanned` is a `LocalDateTime` stored as an ISO-8601 string.
- There are no migrations yet (no `.sqm` files). The desktop driver creates the schema only when the DB file is missing and never migrates an existing file. Installed apps keep their existing schema too. Add a migration before changing a table that already shipped.

### Git

- Commit subjects use `type(scope): subject`. History uses `feat`, `fix`, `refacto`, `chore`, and `ci`, for example `feat(qr-code): allow manual entry`.

## Building & Running

### Build commands

```bash
# Build all platforms
./gradlew assemble

# Build Android debug APK
./gradlew :androidApp:assembleDebug

# Run Desktop app
./gradlew :desktopApp:run

# Run Desktop app with hot reload
./gradlew :desktopApp:hotRun

# Package a Desktop distribution (run on the matching host OS)
./gradlew :desktopApp:packageDistributionForCurrentOS
./gradlew :desktopApp:packageDmg   # macOS: DMG
./gradlew :desktopApp:packageMsi   # Windows: MSI
./gradlew :desktopApp:packageDeb   # Linux: DEB
./gradlew :desktopApp:packageUberJarForCurrentOS

# Run iOS (requires Xcode)
open iosApp/iosApp.xcodeproj
```

### CI

`.github/workflows/build.yml` runs on every push except `release/**`:

- **Android**: `./gradlew :androidApp:assembleDebug` on Ubuntu with JDK 25.
- **iOS**: `xcodebuild` of the `iosApp` scheme for `iphonesimulator` on macOS, with the Kotlin/Native cache (`~/.konan`).

Reproduce these commands locally before pushing when you change build files.

### Gradle wrapper

- Use `./gradlew` (Unix) or `gradlew.bat` (Windows). The wrapper is Gradle 9.3.1.
- JVM toolchain is resolved via `foojay-resolver-convention` (toolchain 21, vendor Azul, in `gradle/gradle-daemon-jvm.properties`).
- The configuration cache and build cache are enabled (`gradle.properties`). Keep build logic configuration-cache compatible.

## Adding New Features

1. **Shared logic/UI**: Add files in `shared/src/commonMain/kotlin/be/ami/maubray/brocscan/`, in the package that matches the role (see Shared Module Source Sets).
2. **Platform-specific code**: Use `expect` in `commonMain` and `actual` in the platform source sets. For platform-only bindings (for example, a new SQL driver), add a `@Configuration` Koin module in that platform's source set.
3. **New composables**: Reusable pieces go in `composable/`; screen sections go in `composable/layout/`.
4. **New services or state**: Add a `@Singleton` class in `singleton/`. Put data access in a repository under `database/`.
5. **New models**: There is no `model/` package. Table types are generated by SQLDelight from the `.sq` files (`Entry`, `Spot`). Add a `model/` package only for types that aren't database rows.
6. **Database changes**: Update the `.sq` files in `sqldelight/`, build to regenerate, and add a migration for any change to an existing table (see SQLDelight).

## Agent Skills

This project has agent skills installed in `.agents/skills/` (tracked in `skills-lock.json`). `.claude/settings.json` enables the `koin@koin-skills` plugin.
When working on tasks that match their domain, consult the corresponding skill before generating code or advice.

| Skill                                                  | When to Use                                                                                   |
|--------------------------------------------------------|-----------------------------------------------------------------------------------------------|
| `di-migration`                                         | Migrating to Koin 4 and its Compiler Plugin from another DI framework, Koin 3, or Koin KSP    |
| `koin`                                                 | Implementing or changing Koin dependency injection in the project's existing setup            |
| `koin-diagnose`                                        | Diagnosing Koin errors, runtime behavior, startup, performance, or memory issues               |
| `koin-setup`                                           | Adding Koin dependency injection to a project or setting up its first modules                  |
| `kotlin-backend-jpa-entity-mapping`                    | JPA entity design, identity/equality, relationships, N+1 queries, Kotlin-specific ORM traps   |
| `kotlin-tooling-agp9-migration`                        | Migrating to Android Gradle Plugin 9.0+ (plugin replacement, DSL migration, module splitting) |
| `kotlin-tooling-cocoapods-spm-migration`               | Migrating KMP projects from CocoaPods to Swift Package Manager                                |
| `kotlin-tooling-gradle-to-kotlin-toolchain-plugin`     | Porting a Gradle plugin to a Kotlin Toolchain local plugin                                    |
| `kotlin-tooling-gradle-to-kotlin-toolchain-project`    | Migrating an entire Gradle project to the Kotlin Toolchain                                    |
| `kotlin-tooling-immutable-collections-0-5-x-migration` | Migrating `kotlinx.collections.immutable` from 0.3.x/0.4.x to 0.5.x                           |
| `kotlin-tooling-java-to-kotlin`                        | Converting Java source files to idiomatic Kotlin                                              |
| `kotlin-tooling-kotlin-toolchain`                      | Building, running, or configuring projects with the Kotlin Toolchain                          |
| `kotlin-tooling-kotlin-toolchain-plugin-authoring`     | Authoring Kotlin Toolchain local plugins                                                      |
| `kotlin-tooling-native-build-performance`              | Diagnosing and fixing slow Kotlin/Native compilation and linking for iOS targets              |

## Known Gaps

- **No tests**: `kotlin-test` is declared for `commonTest`, but there are no test sources.
- **No SQLDelight migrations**: see the SQLDelight section before changing a table.

## Important Notes

- The root `build.gradle.kts` only declares plugins (`apply false`); all logic is in module-level build files
- Version catalog aliases are accessed via `libs.*` (e.g., `libs.plugins.composeMultiplatform`)
- iOS app is configured in `iosApp/` (Xcode project). It embeds the `Shared` framework and shows `MainViewControllerKt.MainViewController()` through `ComposeView` in `ContentView.swift`.
- Desktop app main class: `be.ami.maubray.brocscan.MainKt` (`desktopApp/src/main/kotlin/be/ami/maubray/brocscan/main.kt`). Desktop packaging targets DMG, MSI, and DEB.
- Desktop database: `brocscan.db`, a relative path resolved from the working directory. It is gitignored; `desktopApp/brocscan.db` exists locally.
- Android: `androidApp` uses `com.android.application` (namespace and applicationId `be.ami.maubray.brocscan`).
- Application version: `3.0.1-SNAPSHOT` from `version.xcconfig`; iOS marketing and desktop installer metadata use numeric `3.0.1`.
