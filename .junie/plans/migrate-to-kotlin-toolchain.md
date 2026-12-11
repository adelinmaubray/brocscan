---
sessionId: session-261205-190644-85sz
---

# Requirements

### Overview & goals
Migrate Brocscan’s three Gradle modules and Gradle-driven iOS build to Kotlin Toolchain while preserving the Android, iOS, and desktop app behavior and distribution formats. The Kotlin sources, SQLDelight schema, assets, and shared Compose UI remain functionally unchanged apart from build-layout or native-host integration adjustments.

### Scope
- Replace Gradle configuration with a pinned Kotlin Toolchain wrapper, `project.yaml`, and module configuration for `shared`, `androidApp`, `desktopApp`, and `iosApp`.
- Preserve dependency versions, platform-specific source-set dependencies, Android release-signing behavior, app versions, iOS metadata, and desktop package identity/icons.
- Replace unsupported Gradle build-time behavior—especially SQLDelight generation and desktop packaging—with Toolchain-native configuration or local plugins.
- Update CI, `README.md`, and ignore rules; remove Gradle build logic after migration validation while retaining the version catalog for `$libs.*` references.
- Make Kotlin Toolchain responsible for generating/building the iOS app project, as selected; retire the existing Gradle-invoking Xcode project setup.

### Acceptance criteria
- All four modules load in Kotlin Toolchain and their dependencies match the current Gradle source sets.
- SQLDelight still generates the same `AppDatabase` API from the existing `.sq` files, and the shared module builds for Android, iOS, and JVM.
- Android debug and release outputs retain package ID, SDK levels, resource exclusions, `versionCode`, and the current rule that release builds are unsigned without `androidApp/keystore.properties` and signed when credentials are present.
- The iOS app builds with its SwiftUI entry point, assets, permissions, bundle metadata, version values, and SQLite linker requirement intact.
- Desktop retains the runnable JAR/app image and DMG, MSI, and DEB installer options with existing package name, icons, and version formatting.
- CI uses Kotlin Toolchain commands and platform-native SDKs, and no active build path invokes Gradle.

# Technical Design

### Current implementation
- `settings.gradle.kts` includes `:shared`, `:androidApp`, and `:desktopApp`; root `build.gradle.kts` reads `APP_VERSION` from `version.xcconfig` and applies it to every Gradle project.
- `shared/build.gradle.kts` defines Android, iOS arm64/simulator, and JVM targets, Compose Multiplatform, Koin’s compiler plugin, and SQLDelight code generation. Its source dependencies are split across `commonMain`, `androidMain`, `iosMain`, `jvmMain`, and `commonTest`.
- `androidApp/build.gradle.kts` configures SDK 37/36/24, app ID, JVM 11, resource exclusions, and optional release signing. `desktopApp/build.gradle.kts` configures the Compose entry point and DMG/MSI/DEB metadata.
- `iosApp/iosApp.xcodeproj/project.pbxproj` invokes Gradle to embed the static `Shared` framework. `iosApp/iosApp/iOSApp.swift`, `ContentView.swift`, `Info.plist`, `Assets.xcassets`, and `Configuration/Config.xcconfig` provide the SwiftUI host, app assets, permissions, bundle settings, and SQLite linker flag.
- `gradle/libs.versions.toml` has version and library aliases plus Gradle plugin aliases, but no bundles. There is no `buildSrc` or convention-plugin layer. `.github/workflows/build.yml` currently builds Android debug and an iOS simulator app; no `*Test.kt` files were found.

### Key decisions
- Use `kmp/lib` for `shared`, `android/app` for `androidApp`, `jvm/app` for `desktopApp`, and `ios/app` for `iosApp`; use Toolchain’s platform-qualified dependency sections and source layout (`src`, `src@android`, `src@ios`, `src@jvm`) rather than assuming Gradle source-set directories are understood directly.
- Keep `gradle/libs.versions.toml` as the dependency catalog and translate every source-set dependency, BOM/API scope, and Compose setting. Remove Gradle-only plugin aliases after their replacements are established.
- Prefer native Toolchain support for Compose, Android, Kotlin compiler plugins, and platform app configuration. For SQLDelight generation and Compose desktop installer behavior, search JetBrains’ Toolchain plugin sources and GitHub first; vendor a suitable implementation or author isolated local plugins if none matches.
- Generate/manage the iOS app project through Kotlin Toolchain. Reapply the current SwiftUI host, assets, plist values, signing settings, and `-lsqlite3` requirement to the Toolchain-managed project; do not assume the old `.xcodeproj` or its build phase will be consumed.
- Resolve version propagation early: Gradle currently injects `APP_VERSION` project-wide, while Toolchain module YAML does not support `${...}` interpolation. Preserve the canonical `3.0.1-SNAPSHOT` version, numeric iOS/installer version, and separate build numbers using a Toolchain-supported configuration or an explicit migration of the canonical version source—avoid silently diverging copies.

### Proposed files and responsibilities
- Add root `kotlin`, `kotlin.bat`, `.sdkmanrc`, and `project.yaml`; add `module.yaml` files in `shared/`, `androidApp/`, `desktopApp/`, and `iosApp/`.
- Reorganize shared Kotlin and resource inputs into Toolchain-recognized common/platform locations without changing package names; keep the SQLDelight schemas as generator inputs.
- Add `plugins/sqldelight/` for schema generation and generated-source wiring if no compatible existing plugin is available; add a desktop packaging plugin under `plugins/` to wrap `jpackage` where Toolchain does not reproduce the current Compose packaging tasks.
- Keep/adapt `version.xcconfig`, `iosApp/Configuration/Config.xcconfig`, and the iOS plist/assets as required by the chosen version and generated-project configuration. The existing plist is partial, so supply required `CFBundle*` keys when it is used verbatim.
- Update `.github/workflows/build.yml`, `README.md`, and `.gitignore`; remove Gradle scripts, wrapper files, and wrapper-only properties only after equivalent Toolchain builds work. Retain `gradle/libs.versions.toml` for catalog access.

### Risks and mitigations
- The supplied `/dev/` documentation explicitly includes unreleased features. Pin a Toolchain release and verify that the same release supports all chosen KMP, Android, and iOS settings before committing to the migration.
- SQLDelight generation is a build-time contract, not just a runtime dependency; validate generated output and all platform compilation before removing Gradle.
- Native installer formats require matching operating systems and packaging tools; run DMG, MSI, and DEB packaging on their supported hosts and preserve current output metadata.
- Toolchain-generated iOS projects do not automatically complete a migrated partial `Info.plist`; explicitly verify bundle ID, app version, assets, and SQLite linking.

# Validation

### Validation approach
- Confirm the pinned CLI accepts the project with `kotlin show modules`; compare `kotlin show dependencies` for each module against the Gradle dependency/source-set inventory before deleting Gradle files.
- Run clean Toolchain builds and checks, including the SQLDelight generation task and the local desktop packaging tasks. Since the repository currently has no `*Test.kt` files, treat compilation and artifact checks as essential rather than assuming `kotlin test` provides behavioral coverage.
- On Android-capable CI, verify debug build and release behavior both without signing credentials and with a configured keystore; inspect package ID, SDK levels, version, and APK/AAB outputs.
- On macOS, build the Toolchain-managed iOS simulator app and verify required bundle keys, camera/photo permissions, `BrocscanAppVersion`, assets, and SQLite linkage; retain a device/archive build path for signing.
- On matching desktop hosts, verify runnable JAR/app image launch and the DMG/MSI/DEB artifact names, icons, and numeric/full version rules.
- Run the updated `.github/workflows/build.yml` jobs and check that no build or documentation command still depends on `gradlew`.

# Delivery Steps

### ✓ Step 1: Inventory the Gradle build and bootstrap Kotlin Toolchain
The repository has a pinned Toolchain wrapper and a complete Gradle-to-Toolchain migration inventory.
- Inventory plugins and behavior in `build.gradle.kts`, `settings.gradle.kts`, `shared/build.gradle.kts`, `androidApp/build.gradle.kts`, and `desktopApp/build.gradle.kts`; record dependency scopes, source sets, versions, generated files, signing, packaging, and CI commands.
- Confirm the pinned Toolchain release supports the project’s KMP targets, Compose version, Android SDK settings, and iOS app workflow; treat `/dev/`-only features as compatibility risks.
- Add the Toolchain wrapper, `.sdkmanrc`, and root `project.yaml`; declare the `shared`, `androidApp`, `desktopApp`, and `iosApp` modules.
- Retain `gradle/libs.versions.toml` for `$libs.*`; identify each Gradle plugin as native, replaced by a local plugin, or removable.

### ! Step 2: Migrate shared KMP sources and SQLDelight generation
The shared module compiles for Android, iOS, and JVM with its existing generated database API.
- Add `shared/module.yaml` as `kmp/lib` and map common and platform dependencies/settings from `shared/build.gradle.kts` without dropping test or runtime-classpath dependencies.
- Move/rehome `commonMain`, `androidMain`, `iosMain`, and `jvmMain` sources/resources into Toolchain’s common and platform-specific layout while retaining package names and Compose resources.
- Configure Compose and Koin’s compile-time plugin using supported Toolchain configuration; preserve Koin 4.2.2/compiler 1.2.3 alignment.
- Search for a compatible SQLDelight Toolchain plugin; otherwise add a local plugin under `plugins/sqldelight/` that generates from `Entry.sq` and `Spot.sq`, wires generated Kotlin sources, and preserves the `be.ami.maubray.brocscan.AppDatabase` contract.
- Verify generated sources and compile the shared module for every target before moving on.

### ! Step 3: Port Android application configuration and signing
The Android Toolchain module produces equivalent debug and release artifacts with the current signing contract.
- Add `androidApp/module.yaml` as `android/app` and connect it to `//shared`.
- Translate manifest, app resources, Compose configuration, application ID, namespace, SDK levels, JVM target, resource exclusions, and version/build-number settings from `androidApp/build.gradle.kts` and `androidApp/src/`.
- Preserve the optional `androidApp/keystore.properties` behavior: unsigned release output when absent and configured signing when present; keep release shrinking disabled to match the current build.
- Build and inspect debug, unsigned release, signed release, and App Bundle outputs using the supported Toolchain workflow.

### ! Step 4: Migrate iOS app ownership to Kotlin Toolchain
The iOS app is built from a Toolchain-managed iOS app module instead of an Xcode build phase that invokes Gradle.
- Add `iosApp/module.yaml` as `ios/app`, connect it to `//shared`, and adapt `iOSApp.swift` and `ContentView.swift` to the generated module/framework import and source layout.
- Use the Toolchain-generated Xcode project; transfer the app icon, launch assets, SwiftUI entry point, `Config.xcconfig` values, team/signing settings, and `-lsqlite3` linker requirement rather than retaining the Gradle embed phase.
- Make the plist self-contained with required `CFBundle*` keys while retaining camera/photo descriptions, `BrocscanAppVersion`, fonts, status bar, and launch-screen metadata.
- Reconcile `APP_VERSION`, numeric `MARKETING_VERSION`, and `CURRENT_PROJECT_VERSION` with the selected single-source version strategy; build the simulator app and verify its bundle metadata.

### ! Step 5: Port desktop app and native installers
The JVM app retains its launcher behavior and produces the existing desktop distribution formats.
- Add `desktopApp/module.yaml` as `jvm/app`, depend on `//shared`, and preserve `be.ami.maubray.brocscan.MainKt`, Compose UI tooling, SLF4J, and the current-OS desktop runtime dependency.
- Search for a matching Toolchain packaging plugin; otherwise add a local plugin that stages the runnable JAR/app image and invokes `jpackage` for the current host.
- Preserve package name, `icons/icon.icns`, `icons/icon.ico`, `icons/icon.png`, full JAR version, and numeric DMG/MSI version; document the host-specific DEB/MSI/DMG build requirements.
- Verify the runnable output and build each installer on its supported operating system.

### ! Step 6: Switch CI and documentation, then remove Gradle
CI and developer instructions use Kotlin Toolchain exclusively after all platform outputs pass validation.
- Update `.github/workflows/build.yml` to use the pinned wrapper and Toolchain build commands, retain Android and iOS simulator coverage, and configure platform SDKs/caches without Gradle setup.
- Update `README.md` module layout, prerequisites, build/run commands, version bumping, signing, iOS setup, and artifact paths to the migrated workflows.
- Run Toolchain module/dependency inspection, clean build, checks, SQLDelight generation, Android artifact checks, iOS simulator build, and desktop packaging checks.
- Remove Gradle build scripts, `gradlew`/`gradlew.bat`, wrapper configuration, and obsolete Gradle properties only after no active workflow needs them; keep `gradle/libs.versions.toml` and update `.gitignore` to ignore Toolchain build outputs.