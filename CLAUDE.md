# brocscan — Agent Coding Guidelines

## Project Overview

**brocscan** is a Kotlin Multiplatform (KMP) application for scanning tickets to enter a second-hand goods event. It imports a list of spots from a tab-separated `.txt` file into a local SQLite database, lets the user select an entry (gate), then validates each spot's QR code (or a typed number plus check code) against the selected entry. It targets **Android**, **iOS**, and **Desktop (JVM)** using Compose Multiplatform for a shared UI.

- **Package**: `be.ami.maubray.brocscan`
- **Application version**: `3.0.1-SNAPSHOT` from `version.xcconfig`, used by Android, the iOS bundle's `BrocscanAppVersion`, and the desktop JAR; iOS marketing and desktop installer metadata use numeric `3.0.1`
- **Build system**: Kotlin Toolchain 0.13.0 (`kotlin`, `kotlin.bat`, `project.yaml`, and module `module.yaml` files); the version catalog remains at `gradle/libs.versions.toml`
- **UI framework**: Compose Multiplatform 1.12.2 (Material 3)
- **Database**: SQLDelight 2.3.2 runtime with the Toolchain code generator on 2.4.0 (SQLite on every platform)
- **Dependency injection**: Koin 4.2.2 with the Koin Compiler Plugin 1.2.3 (Annotations style)
- **Android**: minSdk 24, targetSdk 36, compileSdk 37
- **JVM**: bytecode target 11 in `shared` and `androidApp`; the Toolchain wrapper and CI use JDK 25
- **Language**: user-facing strings are in French; code comments and identifiers are in English

## Module Structure

```
brocscan/
├── kotlin, kotlin.bat    # Pinned Kotlin Toolchain wrappers
├── project.yaml          # App modules and local plugins
├── androidApp/           # Android app, resources and module.yaml
├── desktopApp/           # JVM app, src/main.kt, icons and module.yaml
├── iosApp/               # SwiftUI host, src/, module.xcodeproj and module.yaml
├── plugins/              # SQLDelight code generation and desktop packaging
├── shared/               # Shared KMP logic, UI, database and DI
│   ├── src/              # Common Kotlin sources
│   ├── src@android/      # Android actuals and SQLite driver
│   ├── src@ios/          # iOS actuals, SQLite driver and MainViewController.kt
│   ├── src@jvm/          # JVM actuals and SQLite driver
│   ├── composeResources/ # Shared Compose resources
│   └── sqldelight/       # Entry.sq and Spot.sq
├── gradle/               # Dependency version catalog only
└── version.xcconfig      # Canonical app, marketing and build versions
```

### Shared Module Source Sets

`shared/module.yaml` configures Android, JVM, `iosArm64`, and `iosSimulatorArm64` targets.

- **`shared/src`** — All common code (package `be.ami.maubray.brocscan`):
  - `App.kt` — Main `@Composable` entry point `App(contentPadding)`: top bar, snackbar host, global `Modal()`, screen layout
  - `Platform.kt`, `DeviceVibrator.kt`, `SoundPlayer.kt` — `expect` declarations: `getPlatform()`, `createDeviceVibrator()`, `createSoundPlayer()`
  - `di/Koin.kt` — Koin setup: `AppModule`, `@KoinApplication BrocKoinApp`, `initKoin()`
  - `database/` — `BrocDatabase` (wraps the generated `AppDatabase`, defines column adapters), `EntryRepository`, `SpotRepository`, `DATABASE_NAME`
  - `singleton/` — App-wide `@Singleton` services: `EntryService`, `SpotScanner`, `ModalManager`, `Snackbar`, `FileManagement`
  - `utils/` — Pure helpers: `SpotParser` (import), `SpotExporter` (export), `EntryComposer` (derives entries from spots)
  - `composable/` — Reusable components: `Modal.kt`, `RadioGroup.kt`
  - `composable/layout/` — Screen sections: `TopBar`, `EntryHeader`, `QrCodeScannerIcon`, `QrCodeReader`, `ManualEntry`, `DataActions`
  - `style/` — `ColorScheme.kt` (`appColorScheme`, `RED`, `GREEN`), `Font.kt` (`appTypography()`, bundled Baloo Chettan 2)
  - `shared/composeResources/` — Compose resources (`drawable/`, `font/`, `files/sounds/`), accessed through `brocscan.shared.generated.resources.Res`
  - `shared/sqldelight/be/ami/maubray/brocscan/` — SQLDelight schemas and queries (`Entry.sq`, `Spot.sq`)
- **`shared/src@android`** — Android actuals, `AndroidVibratorContext`, `AndroidSqliteDriver`, and Android sound playback
- **`shared/src@ios`** — iOS actuals, `NativeSqliteDriver`, and `MainViewController.kt`
- **`shared/src@jvm`** — JVM actuals, `JdbcSqliteDriver`, and desktop sound playback

There are only three `expect` declarations (`getPlatform`, `createDeviceVibrator`, `createSoundPlayer`). Database drivers are not expect/actual: each platform provides its own `@Configuration` Koin module (see Dependency Injection).

## Domain Model

- **Entry** (`Entry.sq`, table `entry`): an entrance (*Entrée*) with `total` spots and a `scanned` counter.
- **Spot** (`Spot.sq`, table `spot`): a numbered place (*emplacement*) that belongs to an entry. Fields: `number`, `user`, `entry`, unique QR `code`, `scanned` (`LocalDateTime`, null until scanned), `refusal` (count of rejected re-scans).
- **Import** (`SpotParser`): each line is `number<TAB>code<TAB>entry<TAB>user`. A line with any other field count aborts the whole import.
- **Export** (`SpotExporter`): tab-separated, with header `N°  QRCode  Heure  Refus  User`.
- **Validation** (`SpotScanner`): the spot must exist, belong to the selected entry, and not have been scanned yet. A repeated scan increments `refusal`. Manual entry is the spot number followed by the last two characters of its code.
- **Reset** (`DataActions`): deletes all spots and entries, guarded by a confirmation code.

## Key Dependencies

Resolved through the retained version catalog (`gradle/libs.versions.toml`).

- **Compose** (`shared/src`): runtime, foundation, material3, material-icons-extended, UI, components-resources, ui-tooling-preview; `ui-tooling` in `shared/src@android`
- **DI**: Koin BOM, `koin-core`, `koin-annotations`, `koin-compose` (`shared/src`); `koin-android` (`shared/src@android`); Koin Compiler Plugin (applied in `shared` only)
- **Database**: SQLDelight `runtime`, `primitive-adapters`, `coroutines-extensions` (`shared/src`); `android-driver` (`shared/src@android`), `native-driver` (`shared/src@ios`), `sqlite-driver` (`shared/src@jvm`)
- **Files**: FileKit `filekit-dialogs` and `filekit-dialogs-compose` (exposed as `api` from `shared`)
- **QR code scanning**: `qr-kit` (`qrscanner.QrScanner`, exposed as `api` from `shared`)
- **Audio (JVM only)**: `mp3spi`, so `javax.sound` can play MP3
- **Logging (desktop only)**: `slf4j-nop` silences SLF4J
- **Utilities**: `kotlinx-datetime`
- **Testing**: SQLDelight plugin code generation has JVM tests; application domain/UI tests are not present

## Dependency Injection (Koin)

Current setup (verified in the code):

- The Koin Compiler Plugin is configured in `shared/module.yaml`. `androidApp` and `desktopApp` don't apply it, and all Koin definitions live in `shared`.
- `di/Koin.kt` holds:
  - `AppModule` (`@Module @ComponentScan("be.ami.maubray.brocscan")`): provides the `DeviceVibrator` and `SoundPlayer` singletons through `createDeviceVibrator()` and `createSoundPlayer()`.
  - `BrocKoinApp` (`@KoinApplication(modules = [AppModule::class])`).
  - `initKoin(appDeclaration)`: idempotent (returns early if Koin is already started). It calls `startKoin<BrocKoinApp>` from `org.koin.plugin.module.dsl`.
- Platform SQL drivers come from `@Configuration` modules in each platform's `database/` package: `JvmDatabaseModule`, `AndroidDatabaseModule` (takes the Android `Context` via `@Provided`), and `IosDatabaseModule`.
- Entry points call `initKoin()`: `MainActivity` (passes `androidContext`), `desktopApp/.../main.kt`, and `MainViewController.kt` on iOS.
- Composables get services with `koinInject<T>()` from `org.koin.compose`. Singletons receive dependencies through their constructors. `@Provided` is used only for values Koin can't create: the SQL driver in `BrocDatabase`, and the Android `Context`.

Guidelines:

- Before changing dependency injection, inspect module dependencies and existing definitions to confirm the setup; don't assume.
- Use Koin Annotations style, not the DSL, for Koin definitions. The one DSL call, `startKoin`, comes from the Compiler Plugin's DSL. Don't mix styles or migrate existing code unless requested.
- New services: annotate with `@Singleton` in their package (`singleton/` or `database/`). `@ComponentScan` picks them up. Platform-only bindings go in a `@Configuration` module in the corresponding `shared/src@...` directory.
- Prefer constructor injection and keep definitions with their owning feature or Toolchain module. Use the Koin API appropriate to each entry point rather than `KoinComponent`.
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
  Check https://filekit.mintlify.app/platform-support before using an API in `shared/src`.
- Project usage: `singleton/FileManagement.kt`. The import uses `rememberFilePickerLauncher(type = FileKitType.File(extensions = listOf("txt")), onError = …)`. The export uses `FileKit.openFileSaver` with `writeString`.
- Init calls: `FileKit.init(this)` in `MainActivity`; `FileKit.init(appId = "be.ami.maubray.brocscan")` in `desktopApp/.../main.kt`. There is no init call on iOS.

## Coding Conventions

### Kotlin Style

- **Indentation**: 4 spaces per the standard. Match the formatting of the common or platform source file you're editing.
- **Naming**: camelCase for functions/variables, PascalCase for classes/composables
- **Imports**: Grouped and sorted (standard library → third-party → project)
- **Composables**: Function-style composables with `@Composable` annotation, PascalCase names
- **Expect/Actual**: Use `expect` in `shared/src` and `actual` in the matching `shared/src@...` directory for platform behavior

### Compose Guidelines

- Use Material 3 components (`MaterialTheme`, `Scaffold`, etc.)
- Define app-specific color scheme and typography in `style/` package
- Use `Modifier` chaining for layout adjustments
- Keep composables focused and single-purpose
- Composables inject what they need with `koinInject<T>()`
- User feedback goes through singletons, not ad-hoc state in screens: `Snackbar.show(message)` for snackbars, and `ModalManager.showSuccess` / `showError` / `showModal` for dialogs. The modal helpers also vibrate and play a sound.

### SQLDelight

- Schema files live in `shared/sqldelight/be/ami/maubray/brocscan/` (`Entry.sq`, `Spot.sq`). The generated database class is `AppDatabase` in package `be.ami.maubray.brocscan`.
- The local `plugins/sqldelight` plugin generates the Kotlin sources and wires them into `shared`; regenerate them with the Kotlin Toolchain build.
- Use typed queries defined in `.sq` files. Call them only through the repositories in `database/`.
- Custom column types are mapped in `database/BrocDatabase.kt`: `Int` columns use `IntColumnAdapter`, and `Spot.scanned` is a `LocalDateTime` stored as an ISO-8601 string.
- There are no migrations yet (no `.sqm` files). The desktop driver creates the schema only when the DB file is missing and never migrates an existing file. Installed apps keep their existing schema too. Add a migration before changing a table that already shipped.

### Git

- Commit subjects use `type(scope): subject`. History uses `feat`, `fix`, `refacto`, `chore`, and `ci`, for example `feat(qr-code): allow manual entry`.

## Building & Running

### Build commands

```bash
# List modules and local plugin commands
./kotlin show modules

# Build Android debug APK
./kotlin build -m androidApp -v debug

# Build Android release APK and App Bundle
./kotlin build -m androidApp -v release
./kotlin package -m androidApp -f aab

# Run Desktop app
./kotlin run -m desktopApp

# Package a Desktop distribution (run on the matching host OS)
./kotlin do runnableJar
./kotlin do appImage
./kotlin do deb   # Debian/Ubuntu with dpkg-deb
./kotlin do dmg   # macOS
./kotlin do msi   # Windows with WiX available to jpackage

# Test the SQLDelight local plugin
./kotlin test --include-module sqldelight --platform jvm

# Run iOS (requires Xcode)
open iosApp/module.xcodeproj
```

### CI

`.github/workflows/build.yml` runs on every push except `release/**`:

- **Android**: Toolchain debug/release builds and App Bundle packaging on Ubuntu with JDK 25.
- **iOS**: `xcodebuild` of the Toolchain-managed `iosApp` scheme for `iphonesimulator` on macOS.
- **Desktop**: DEB, DMG and MSI installer commands on Linux, macOS and Windows hosts.

The wrappers require JDK 25 and Python 3; native iOS builds require macOS/Xcode, and each installer must be built on its target OS.

## Adding New Features

1. **Shared logic/UI**: Add files in `shared/src/be/ami/maubray/brocscan/`, in the package that matches the role (see Shared Module Source Sets).
2. **Platform-specific code**: Use `expect` in `shared/src` and `actual` in `shared/src@android`, `shared/src@ios` or `shared/src@jvm`. For platform-only bindings (for example, a new SQL driver), add a `@Configuration` Koin module in that platform's source directory.
3. **New composables**: Reusable pieces go in `composable/`; screen sections go in `composable/layout/`.
4. **New services or state**: Add a `@Singleton` class in `singleton/`. Put data access in a repository under `database/`.
5. **New models**: There is no `model/` package. Table types are generated by SQLDelight from the `.sq` files (`Entry`, `Spot`). Add a `model/` package only for types that aren't database rows.
6. **Database changes**: Update the `.sq` files in `shared/sqldelight/`, build to regenerate, and add a migration for any change to an existing table (see SQLDelight).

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

- **No application tests**: SQLDelight plugin code generation has JVM tests, but the app's domain/UI code has no tests yet.
- **No SQLDelight migrations**: see the SQLDelight section before changing a table.

## Important Notes

- Version catalog references use `$libs.*`; `version.xcconfig` is the canonical source for app, iOS marketing and platform build versions. `tools/sync-version.py` updates the Android module's literal version settings before every wrapper command.
- The iOS app lives in `iosApp/module.xcodeproj`; its SwiftUI `ContentView` imports `KotlinModules` and hosts `MainViewControllerKt.MainViewController()`.
- Desktop app main class: `be.ami.maubray.brocscan.MainKt` (`desktopApp/src/main.kt`). The local packaging plugin supports the runnable JAR, app image, DMG, MSI and DEB.
- Desktop database: `brocscan.db`, a relative path resolved from the working directory; it is gitignored.
- Android: `androidApp` is an `android/app` module with namespace and application ID `be.ami.maubray.brocscan`.
- Release AABs can use optional `androidApp/keystore.properties`; this pinned Toolchain release leaves release APKs unsigned even when signing is configured.
