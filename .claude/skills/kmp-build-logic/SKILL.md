---
name: kmp-build-logic
description: |
  Gradle build plumbing for this KMP (Android + iOS) project - the build-logic included build and its convention plugins (base, opt-in, quality), module build file shape, no hardcoded values in build logic, host/device test source sets, environments (dev/qa/prod as Android flavors and Xcode schemes, module-scoped env keys given to Koin at runtime, generated iOS xcconfigs), release signing and R8, ktlint/Detekt/Lefthook, and libs.versions.toml naming plus adding a library. Use it when creating or editing a convention plugin or a module's build.gradle.kts, adding or upgrading a dependency, touching settings.gradle.kts, adding an environment or env key, or fixing a Gradle/AGP/KMP problem. Not for which libraries are allowed (kmp-project-conventions) or which modules may depend on which (kmp-module-structure). Trigger on "convention plugin", "build-logic", "buildSrc", "version catalog", "add a dependency", "build.gradle.kts", "productFlavors", "env.properties", "xcconfig", "signing", "R8", "ktlint", or "Detekt".
---

# KMP Build Logic

This skill owns **how modules are built**: the `build-logic/` included build with its convention plugins, `gradle/libs.versions.toml`, `settings.gradle.kts`, the environment setup (`env.properties`, the `:androidApp` flavors, `iosApp/Configuration/`), and the style tools (`.editorconfig`, `config/detekt/`, `lefthook.yml`). The targets are `android` plus `iosArm64` and `iosSimulatorArm64`; there is no desktop or web target.

> For which libraries are allowed, see **kmp-project-conventions** [Approved stack](../kmp-project-conventions/SKILL.md#7-approved-stack); for which modules exist and who may depend on whom, **kmp-module-structure**; for what the `koin` plugin enables, **kmp-di-koin**; for the coverage floor, **kmp-kover-setup**; for who reads the env values (`NetworkConfig`), **kmp-network**; for what runs in which test source set, **kmp-unit-testing**, **kmp-integration-testing** and **kmp-ui-testing**. The file map, what each plugin applies, and the API facts the real build forced: [references/convention-plugins.md](references/convention-plugins.md).

Rules in this skill carry a level, so you know which ones are negotiable:

| Tag | Meaning |
|---|---|
| **[Gradle]** | General Gradle / AGP practice: true in any build |
| **[KMP]** | What changes because the modules are Kotlin Multiplatform (AGP's KMP library plugin, iOS targets, Xcode) |
| **[Project]** | A mandatory rule of this project, often enforced by the build (the catalog failing an unknown alias on sync, `EnvironmentConfigResolver` failing configuration, `checkIosEnvironmentConfigs` and `checkModuleDependencies` in `check`, ktlint, Detekt, Lefthook, `FAIL_ON_PROJECT_REPOS`), otherwise checked in review |

How to read its examples:
- **`(live code)`** marks `build-logic/`, module build files and config files that every project keeps. In code, `<base package>` stands for your project's root package.
- **`articles`** modules (`feature/articles/*`) are the reference feature. A project builds its first feature from them, then deletes them; the examples stay valid as the shape to copy.
- Every other name (a `staging` environment, `CORE_NETWORK_DB_VERSION_INT`, `…_PINNING_ENABLED_BOOLEAN`, `:core:network:mock`) is **illustrative**. `<base package>` (also the app id) and `<App name>` stand for your project's root package and display name.

Versions in use when this skill was last checked: Gradle 9.9.3, AGP 9.5.3, Kotlin 2.4.21, KSP 2.3.14, Compose Multiplatform 1.12.2, Koin compiler plugin 1.2.3, ktlint 1.8.0 (ktlint-gradle 14.2.0), Detekt 2.0.0-alpha.7, Kover 0.9.11, Dokka 2.3.0. Your project's `gradle/libs.versions.toml` and `gradle/wrapper/gradle-wrapper.properties` are authoritative; never trust a version number from this text.

---

## Principles

- **[Project] Module build files stay tiny.** A module applies one base convention plugin plus the opt-in capability plugins it uses, and declares only its own `project(...)` dependencies and the libraries that belong to that module ([Module build files](#module-build-files)).
- **[Project] Shared only when truly common.** A base plugin (`kmp.library`, `cmp.library`) only contains what *every* module of that kind needs (targets, tests, ktlint, Detekt). Everything else is an opt-in plugin (`serialization`, `android.device.test`, `room`, `koin`, `environment`) or a dependency the module declares itself. No module gets a plugin, dependency or config value it doesn't use.
- **[Project] One place for versions.** Every version is declared in `gradle/libs.versions.toml`. Build files and convention plugins never hard-code a version or coordinate (plugins read the catalog through `libs.findLibrary(...)`).
- **[Project] No hardcoded values in build logic** ([No hardcoded values in build logic](#no-hardcoded-values-in-build-logic)).
- **[KMP] Android + iOS only.** The targets are `android` plus `iosArm64` and `iosSimulatorArm64`.
- **[KMP] Gradle 9 / AGP 9 rules.** KMP modules use `com.android.kotlin.multiplatform.library`: the old `com.android.library` plugin no longer works together with `kotlin-multiplatform` in AGP 9. Its Android config is the `KotlinMultiplatformAndroidLibraryTarget` extension on the `kotlin` extension (build-logic's `androidLibraryTarget { }` helper), not a `LibraryExtension` `android { }` block, and it is single-variant (no build types or flavors; [Compose previews](#compose-previews-in-kmp-modules), [Environments](#environments-dev--qa--prod)). Android-only Gradle plugins (`com.android.application`, Google Services, Firebase Crashlytics, …) are only allowed in `:androidApp`, which is why `:composeApp` and `:androidApp` are separate modules.

---

## Convention plugins

```text
Base plugins (one per module):
kmp.library            KMP + android target + iOS targets + Android host tests + kotlin.test + Kotest assertions + kotest-property + ktlint + detekt
                       + Kover (per-module report) + Dokka (public API, `.internal` suppressed, GitHub source links)
                       + in a shipped core module: KDoc required (detekt-core.yml), Dokka reports undocumented API
                       + checkModuleDependencies (also writes the module's edges for the module graph and its
                         test info for affectedModules)
  └── cmp.library      + Compose compiler, Compose runtime, @Preview support (android resources on)
        ├── cmp.feature        + koin, compose.ui.test, compose-ui bundle, Lifecycle ViewModel, Navigation 3,
        │                        auto-depends on core:presentation, core:designsystem, core:navigation
        └── cmp.application    + static iOS framework (:composeApp → ComposeApp)
android.application    :androidApp (app id + name per environment, SDK levels, build types, R8, signing) + ktlint + detekt
                       + checkModuleDependencies
  └── android.application.compose  + Compose for :androidApp

Opt-in capability plugins (only modules that use the capability):
serialization          kotlinx.serialization plugin + JSON (DTOs, routes, stores)
android.device.test    androidDeviceTest compilation + runner (integration / UI tests on a device)
compose.ui.test        android.device.test + Compose ui-test in commonTest + ui-test-junit4/manifest/Espresso on the device
room                   Room 3 + KSP2 + bundled SQLite (only core:database)
koin                   Koin Compiler Plugin + koin-annotations (modules that declare Koin definitions; KMP modules and :androidApp)
environment            this module's env keys, validated, as a generated typed <Scope>Environment class (see "Environments")
spec.parity            parameter names in bytecode + JSON parser for the design-system parity tests (only core:designsystem)

Quality modules (one each):
konsist                :architecture-test: kotlin-jvm + Konsist tests over every app source file (all of them are test inputs)
coverage               :coverage: merged Kover report + coverage floors per layer, verifyLayerCoverage and koverVerify in check (kmp-kover-setup)
documentation          :documentation: Dokka site of every shipped library (dokkaGenerate) + generateModuleGraph /
                       checkModuleGraph (Mermaid graph in docs/ARCHITECTURE.md, checked in check). It finds the modules
                       from their paths (ModuleKind), so a new module needs no edit there; + affectedModules (see
                       "Affected modules")

Applied by the base plugins:
ktlint, detekt         code style and static analysis (every module)
```

- **[Project]** Plugin ids are `<base package>.convention.<name>`; catalog aliases are `convention-<name>` with `version = "unspecified"`. The id is declared **only** in the catalog: `build-logic/convention/build.gradle.kts` registers each plugin with `libs.plugins.convention.<name>`, and plugins apply each other through `applyPlugins(CatalogAliases.Plugins.…)`.
- **[Gradle]** build-logic has the external plugins as `compileOnly`, so the root `build.gradle.kts` declares each one with `apply false` (references [API facts](references/convention-plugins.md#api-facts-the-real-build-forced)).

---

## No hardcoded values in build logic

**[Project]** Plugin bodies contain no string, number or id literals. Every value has one named home in `<base package>.convention.model`, grouped by domain:

| Kind of value | Home | Example |
| --- | --- | --- |
| Versions, SDK levels, app id, app name, JVM target | `gradle/libs.versions.toml` (`project-*`), read with `libs.version(CatalogAliases.Versions.…)` | `libs.intVersion(Versions.MIN_SDK)` |
| Library / plugin aliases | `CatalogAliases.Libraries` / `.Plugins` | `libs.library(Libraries.KOIN_CORE)` |
| Environments | `enum class AppEnvironment` | `AppEnvironment.of(project).applicationIdSuffix` |
| Build types | `sealed class AppBuildType` (`Debug`, `Release`) | `AppBuildType.all.forEach { … }` |
| Env key types | `enum class EnvValueType` (`STRING`/`BOOLEAN`/`INT`/`LONG`) | `EnvValueType.ofKey(key)` |
| Env-var names, file paths, configuration names, compiler flags | small `object`s (`ReleaseSigning`, `QualityConfig`, `GradleConfigurations`, `KotlinCompilerFlags`, …) | `QualityConfig.DETEKT_CONFIG` |

- **[Project]** Group by domain, never one big `Constant` object. A new value goes into the matching model, or a new small one.
- **[Gradle]** Prefer a **typed model** (enum or sealed class) when values travel together (an environment has a key, an id suffix and a name suffix). Use a plain `const val` for a single name.
- **[Gradle]** Values that Gradle or a plugin already models stay typed (`JvmTarget`, `KotlinPlatformType`, `KotlinSourceSetTree`). Don't wrap them in strings.
- **[Gradle]** Catalog aliases are strings because Gradle's typed `libs` accessors aren't available inside a plugin's code. We deliberately don't use the unofficial classpath hack (gradle#15383). A wrong alias fails on the first sync with a clear message from `VersionCatalog.kt`.

### Which plugin per module

| Module | Plugins |
| --- | --- |
| `:androidApp` | `android.application.compose` + `koin` (Android-shell bindings only, ADR 0006: `debugImplementation(libs.chucker)` with `NetworkInspectionModule` in `src/debug` and an empty one in `src/release`). Debug-only code follows the same split: a declaration in `src/debug` and a no-op twin in `src/release` (`enableDebugChecks()`: StrictMode) |
| `:baselineprofile` | `baselineprofile` (`com.android.test` + the baseline-profile producer, `targetProjectPath = :androidApp`, minSdk 28; ADR 0006). `:androidApp` declares `baselineProfile(projects.baselineprofile)` |
| `:composeApp` | `cmp.application` + `koin` (Koin starts here; the full graph is checked here) + `compose.ui.test` (app UI tests, `KoinGraphTest`) |
| `core:common` | `kmp.library` + `koin` |
| `core:observability` | `kmp.library` + `koin` + `environment` (log severity per environment) |
| `core:security` | `kmp.library` + `koin` + `environment` + `android.device.test` (Keystore tests need a device) |
| `core:network` | `kmp.library` + `serialization` + `koin` + `environment` |
| `core:webview` | `cmp.library` + `serialization` + `koin` + `environment` (the allowed sites) + `compose.ui.test` |
| `core:database` | `kmp.library` + `room` + `koin` (`AppDatabase` + DAOs) + `android.device.test` (DAO and migration tests) |
| `core:datastore` | `kmp.library` + `serialization` + `android.device.test` (real-file tests); no `koin`: features create their stores |
| `core:navigation` | `cmp.library` + `serialization` (every route) |
| `core:presentation` | `cmp.library` |
| `core:designsystem` | `cmp.library` + `compose.ui.test` + `spec.parity` (keeps parameter names in the Android bytecode and adds a JSON parser, so the parity tests can compare the code with `docs/design-system`; the spec file is a test input) |
| `core:testing`, `feature:<name>:testing` | `kmp.library` (test-only; `core:testing` exposes coroutines-test, Turbine, Kotest, MockEngine and Room via `api`) |
| `feature:<name>:domain` | `kmp.library` + `koin` (annotations only) |
| `feature:<name>:data` | `kmp.library` + `serialization` + `koin` (+ `android.device.test` for integration tests) |
| `feature:<name>:presentation` | `cmp.feature` (brings `compose.ui.test`: every screen has UI tests) |
| `:architecture-test` | `konsist` |
| `:coverage` | `coverage` (+ one `kover(projects.…)` line per shipped module) |
| `:documentation` | `documentation` (no module list: it finds the modules from their paths) |

- **[Project]** This table is the starting point, not a rule: a module adds an opt-in plugin when it starts using the capability, and drops it when it stops. `koin` is applied only to a module that binds something (**kmp-di-koin**).
- **[Project]** `cmp.library` sets each module's Compose resources package from its path (`:core:presentation` → `<base package>.core.presentation.generated.resources`), so imports never depend on the root project name.
- **[Project]** `cmp.library` serves each module's `commonMain` Compose resources from a synced copy (`syncComposeResourcesWithLegacyLocales`, `customDirectory`) that adds the old language codes Android still reports: `values-in/` from `values-id/`, `iw` from `he`, `ji` from `yi` (`ComposeResourcesConfig.LEGACY_LOCALE_CODES`). Modules and generators write the new code only.

---

## Module build files

**[Project]** A module build file has two blocks and nothing else:

```kotlin
// core/network/build.gradle.kts (live code)
plugins {
    alias(libs.plugins.convention.kmp.library)
    alias(libs.plugins.convention.serialization)
    alias(libs.plugins.convention.koin)
    alias(libs.plugins.convention.environment)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.common)
            // api: HttpClient, LogLevel and BearerTokens are part of this module's public API.
            api(libs.bundles.ktor.common)
            implementation(libs.kermit)
        }
        androidMain.dependencies {
            implementation(libs.ktor.client.okhttp)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
    }
}
```

- **[Project]** No `android { }`, `namespace`, SDK levels, JVM target or targets in a module: the base plugin owns them, and the namespace is derived from the module path. The same goes for `:androidApp`: `defaultConfig`, `buildTypes`, `compileOptions`, `packaging` and `buildFeatures` come from `android.application(.compose)`, so its build file is the plugin plus `implementation(projects.composeApp)`.
- **[Project]** `project(...)` dependencies are written in each module (`projects.core.common`), never hidden in a helper, so the module graph stays visible and `checkModuleDependencies` can check it. `api` only when the dependency's types are part of the module's public API (with a one-line reason, as above).
- **[Gradle]** Libraries that are always added together are a **catalog bundle** (`libs.bundles.ktor.common`, `libs.bundles.compose.ui`), not a helper function.
- **[Gradle]** ktlint and Detekt come with every base plugin. Never apply them (or anything else) from `allprojects {}` / `subprojects {}` in the root build file: cross-project config breaks project isolation and hides where config comes from.
- **[Project]** Copy-pasting the same 3+ lines of config into a second module means it belongs in a convention plugin; the same group of libraries means a bundle.

---

## Compose previews in KMP modules

**[KMP]** `com.android.kotlin.multiplatform.library` has no build types, so `debugImplementation` does not exist in KMP modules. `cmp.library` adds the Compose UI tooling artifact to `androidRuntimeClasspath` (`GradleConfigurations.ANDROID_RUNTIME_CLASSPATH`), as the KMP wizard does, so `@Preview` renders in Android Studio; `cmp.feature` and `cmp.application` inherit it. `ui-tooling-preview` (the annotation) goes to `commonMain`. `:androidApp` is a normal Android module and keeps using `debugImplementation`.

---

## Compose compiler reports

**[Project]** `cmp.library` (and so `cmp.feature` and `cmp.application`) and `android.application.compose` call `configureComposeCompilerReports()`. It is off by default. With `-Pcompose.reports=true` (`ComposeCompilerReports.GRADLE_PROPERTY`), every Compose module writes its reports and metrics to `build/compose-compiler/`, and its Kotlin compile tasks re-run and skip the build cache: the report folders are not task outputs, so an up-to-date compile would write nothing. What to do with the reports: **kmp-compose-architecture** [Stability & recomposition](../kmp-compose-architecture/SKILL.md#stability--recomposition).

---

## Baseline profiles

**[Project]** ADR 0006. `android.application` applies the baseline-profile consumer plugin and adds `profileinstaller`; `:baselineprofile` (`baselineprofile` convention plugin) holds the Macrobenchmark journeys:
- `BaselineProfileGenerator`: start-up, then scrolling the article list. `./gradlew :androidApp:generateBaselineProfile` with a device or emulator (API 28+) connected writes `androidApp/src/main/generated/baselineProfiles/`, which is committed and compiled into the release build.
- `StartupBenchmarks`: cold start-up without and with the profile (`timeToInitialDisplayMs`). The profile stays only while it measurably helps.
- `ScrollBenchmarks`: how long each frame takes while the article list scrolls (`frameDurationCpuMs`, `frameOverrunMs`), so "it stutters" becomes a number to compare before and after a change. Compare P95 and P99, not the median.
- **[Project]** One command runs them on the connected phone and prints the table: `bash scripts/benchmark.sh startup|scroll|all`. A new benchmark is a `<Name>Benchmarks` class in `:baselineprofile`, and the script finds it by that name. Scrolling isn't measured on CI: an emulator without a GPU says little about it.
- CI: `.github/workflows/baseline-profile.yml`, by hand or on a PR labelled `baseline-profile`. It generates the profile on an emulator, commits it to the PR branch, starts `ci` for that commit (a commit made by a workflow starts no checks), and writes the benchmark table to the run summary (`scripts/benchmark-summary.mjs`). Re-run it after a big UI or dependency change.
- **[Project]** The plugin adds the `benchmarkRelease` and `nonMinifiedRelease` build types to `:androidApp`. They don't get `src/release`, so the convention plugin adds the release-only sources to them (`BaselineProfileConfig`).
- **[Project]** A new user journey worth profiling (a second start route, a heavy screen) gets a step in the generator, not a second generator.

---

## Test source sets

**[KMP]** AGP's KMP plugin has no Android test compilations by default. `kmp.library` turns on **host tests** (every module has unit tests) and adds `kotlin-test`, Kotest assertions and `kotest-property` (without `kotlinx-coroutines-debug`, a desktop JVM agent whose JNA jars break a device-test APK) to `commonTest`. Async helpers (coroutines-test, Turbine, test `AppDispatchers`, `TestClock`, `TestServer`, `inMemoryDatabaseBuilder`) come from `commonTest { implementation(projects.core.testing) }`. **Device tests** are opt-in through `android.device.test` (integration tests) or `compose.ui.test` (UI tests, applies `android.device.test`):

| Source set | Holds | Gradle task |
| --- | --- | --- |
| `commonTest` | all shared tests | runs inside each task below |
| `androidHostTest` | Android-only JVM tests | `testAndroidHostTest` |
| `androidDeviceTest` | tests that need a device or a `Context` | `connectedAndroidDeviceTest` |
| `iosTest` | iOS-only tests | `iosSimulatorArm64Test` |

- **[KMP]** Device tests use `withDeviceTestBuilder { sourceSetTreeName = "test" }`, so `commonTest` gets compiled into them.
- **[Project]** Host JVM test tasks filter out `*UiTest` and `*IntegrationTest` classes, because those need a device or simulator (the testing skills explain why).
- **[KMP]** `room` also runs KSP on every test compilation (`kspAndroidDeviceTest`, `kspIosSimulatorArm64Test`, …), so a test-only `@Database` in `commonTest` works.
- **[Project]** `room` also writes the committed `schemas/<database>/<version>.json` as Kotlin into a generated `commonTest` directory (`generateExportedSchemas`, `ExportedSchemas` in `room/`, unit-tested in build-logic), so migration tests build an old version from what Room exported (**kmp-integration-testing** [Migration tests](../kmp-integration-testing/SKILL.md#migration-tests)).

---

## Environments (dev / qa / prod)

**[Project]** An environment is `dev`, `qa` or `prod`, defined once in `AppEnvironment` (build-logic) and selected per platform ([ADR 0024](../../../docs/adr/0024-environment-values-at-runtime.md)):
- **Android:** a product flavor of `:androidApp` (dimension `environment`): `devDebug`, `qaDebug`, `prodRelease`, … Android Studio's Build Variants panel and Run button pick it, like any Android app. `dev` is the default variant.
- **iOS:** the Xcode scheme (`<App name> Dev|QA|Prod`). Its configuration passes the environment to Gradle as `-Papp.environment=<key>`, which builds the framework with that environment's values.
- **The property `app.environment`** (default `dev` in `gradle.properties`) is what iOS builds and `:composeApp`'s tests use, and the environment whose keys every module's accessor is checked against while the build is configured. An Android build takes its values from its flavor, not from the property.

**[KMP]** The KMP library modules have no flavors: the AGP KMP library plugin is single-variant by design (no build types, no flavors), which is why they only show `androidMain` in Build Variants. That's why no module holds its values: a module reads them at runtime from the `EnvironmentConfig` the app passes to Koin, so one compiled library serves every flavor.

### How the pieces fit

```text
AppEnvironment (build-logic/.../model/AppEnvironment.kt)   ← the only place environments are defined
   │  key (dev/qa/prod), Xcode name (Dev/QA/Prod), app id suffix (.dev/.qa/none), name suffix (" Dev"/" QA"/"")
   │
   ├── each KMP module with `environment` → <Scope>Environment: its keys' names and types (no values)
   ├── :androidApp (android.application)  → a flavor per key: applicationIdSuffix + app_name + buildEnvironment (that key's values)
   │                                         → <AppName>Application: initKoin(buildEnvironment)
   ├── :composeApp (cmp.application)      → for -Papp.environment=<key>: buildEnvironment in iosMain (initKoin() on iOS)
   │                                         and testEnvironment in commonTest (the app tests' Koin)
   └── generateIosEnvironmentConfigs      → iosApp/Configuration/{Dev,QA,Prod}.xcconfig (committed)
            └── Xcode configurations Debug-<Env>/Release-<Env> → build phase runs Gradle with -Papp.environment=$(<APP_NAME>_ENVIRONMENT)
```

- **[Project]** The values are generated per environment and only when a build needs them (`generate<Variant>EnvironmentValues`), so `qaDebug` needs only `QA_` (and global) keys. An unknown or wrongly cased property value (`staging`, `QA`) fails configuration with the allowed keys and where to set them (`AppEnvironment.parse`).
- **[Project]** Same identity on both platforms: `<base package>.dev` / "<App name> Dev", `<base package>.qa` / "<App name> QA", `<base package>` / "<App name>", so dev, qa and prod can be installed side by side. The base id and name come from the catalog (`project-application-id`, `project-app-name`). The iOS xcconfigs are generated from the same values, and `checkIosEnvironmentConfigs` (in `check`) fails if a committed file differs, so iOS can't drift from Android.
- **[Project]** `:androidApp` runs host tests on the `dev` flavor only (it has the same code in every flavor), and `:baselineprofile` targets the dev APK; the one baseline profile is merged into `src/main` and serves every flavor.

### Running an environment

| Where | DEV | QA | PROD |
| --- | --- | --- | --- |
| Android Studio | Build Variants: **devDebug**, then Run | **qaDebug** | **prodDebug** (or **prodRelease**, signed) |
| Terminal | `./gradlew :androidApp:installDevDebug` | `:androidApp:installQaDebug` | `:androidApp:installProdDebug` |
| Xcode | scheme **<App name> Dev** | scheme **<App name> QA** | scheme **<App name> Prod** |
| CI / release | Android: the flavor's task (`assembleDevDebug`, `bundleProdRelease`); Xcode: `-scheme "<App name> <Env>"` |  |  |

- **[Project] CI** (`.github/workflows/ci.yml`) writes no `env.properties`: every key comes from a GitHub repo Variable (or, failing that, a Secret) of the same name, mapped into the workflow's `env` (env vars win over the file). A new env key is added there and as a repo Variable or Secret, or the build fails with the error below. One job, `ci`: `./gradlew check :androidApp:assembleDevDebug --continue`, the whole JVM gate. A second job, `app size`, builds the dev release APK (`assembleDevRelease`) and reports its size and dex method count against the last `main` build (`scripts/app-size.mjs`); it reports, it doesn't gate. Device tests, iOS and prod release builds are not part of `ci`: `check` also runs on pre-push, the rest by hand. Versions: release-please bumps `project-version-name` and `MARKETING_VERSION` (the `x-release-please-version` markers); version codes stay manual.
- **[Project] Android Studio:** pick the variant in Build Variants (`:androidApp`) and press Run: the device picker, the debugger and Apply Changes work as in any Android app. `gradle.properties` is never edited for Android. `:androidApp:assembleDebug` builds every flavor, so it needs every environment's values; use the flavor's task (`assembleQaDebug`).
- **[KMP] Xcode:** each scheme uses `Debug-<Env>` for Run/Test/Analyze and `Release-<Env>` for Profile/Archive. Each configuration's base file is the generated `<Env>.xcconfig` (includes `Config.xcconfig`), which sets `<APP_NAME>_ENVIRONMENT`, `APP_BUNDLE_ID` and `APP_DISPLAY_NAME`. `KOTLIN_FRAMEWORK_BUILD_TYPE` (debug/release) is set per configuration because the Kotlin task can't infer it from custom configuration names. The "Compile Kotlin Framework" build phase refuses to build without `<APP_NAME>_ENVIRONMENT`.
- **[Project] Changing an app id, name or suffix:** edit the catalog or `AppEnvironment`, run `./gradlew generateIosEnvironmentConfigs`, commit the regenerated xcconfigs.
- **[Project] Adding an environment** (e.g. `staging`): add it to `AppEnvironment` (the Android flavor follows), run `generateIosEnvironmentConfigs`, add its keys to `env.properties` for every module that applies `environment` (the build lists the missing ones), and add `Debug-<Env>`/`Release-<Env>` in Xcode (duplicate an existing pair and set the base xcconfig) plus a `<App name> <Env>` scheme.

### Keys are scoped to one module

**[Project]** A module opts in by applying `convention.environment`; it then gets **only its own keys**, as a generated `internal class <Scope>Environment(config: EnvironmentConfig)` in its `commonMain` (`CoreNetworkEnvironment`), one typed property per key. Adding a key never exposes it to another module.

**[Project] How the values arrive (ADR 0024):** the values aren't compiled into the module. The app generates `buildEnvironment`, every module's values for its environment (per flavor on Android, per scheme on iOS), and passes it to `initKoin`, which declares it as `EnvironmentConfig` (`core:common`). A module's Koin provider takes it as `@Provided environment: EnvironmentConfig` (supplied at start-up, like `Context`) and reads its own class: `NetworkConfig.from(CoreNetworkEnvironment(environment))`. Key strings exist only in generated code, so a misspelled property doesn't compile.

| Kind | Format | Example → field |
| --- | --- | --- |
| Environment-specific | `<ENV>_<MODULE_SCOPE>_<NAME>_<TYPE>` | `DEV_CORE_NETWORK_BASE_URL_STRING=https://…` → `CoreNetworkEnvironment.baseUrl: String` |
| Global (same in every environment) | `<MODULE_SCOPE>_<NAME>_<TYPE>` | `CORE_NETWORK_DB_VERSION_INT=1` → `CoreNetworkEnvironment.dbVersion: Int` (illustrative) |

- **[Project]** `MODULE_SCOPE` = module path in UPPER_SNAKE_CASE (`:core:network` → `CORE_NETWORK`, `:composeApp` → `COMPOSE_APP`). The full path is used, so two `data` modules never collide, and a key goes to the **longest** matching scope (`:core:network` never sees `:core:network:mock` keys).
- **[Project]** `TYPE` is **required**: `_STRING`, `_BOOLEAN`, `_INT`, `_LONG`. It is removed from the field name. There is no default type and nothing is guessed from the value.
- **[Project]** A name is either global or environment-specific, never both. If one environment needs a different value, make it environment-specific in all of them.
- **[Project]** `DEV_`, `QA_`, `PROD_` are reserved, so a module scope can't start with them.
- **[Project]** The environment's name (`dev`, `qa`, `prod`) is `EnvironmentConfig.name`, without a key, and no key may be named `ENVIRONMENT`. It is for display and crash reports (`AppInfo` in `core:observability`, the one place that reads it), never for branching: behavior differs through keys.

### Where values come from

1. **Environment variable** with the exact key name (CI, release builds). It wins over the file.
2. **`env.properties`** at the repo root: a real, **git-ignored** local file (no example file). Every developer keeps their own; CI sets env vars. A literal `\` in a value is written `\\` (standard `.properties` escaping).

### Validation: the build fails, never a silent fallback

**[Project]** Rules live in `EnvironmentConfigResolver` (pure, unit-tested in `build-logic/convention/src/test`). The plugin collects **every** problem and fails configuration once with the full list, naming the module and the environment:

| Case | Result |
| --- | --- |
| No or unknown type suffix (`…_BASE_URL`, `…_URL_STR`) | error |
| Blank value (in the file or an env var) | error. "Off" is written explicitly (`…_PINNING_ENABLED_BOOLEAN=false`) |
| Value doesn't parse (`_INT=abc`, `_INT` overflow, `_LONG=1.5`, `_BOOLEAN=yes`/`TRUE`) | error |
| Key exists for another environment but not the active one | error: `QA is missing 'QA_CORE_NETWORK_BASE_URL_STRING' (defined in DEV, PROD)` |
| Different types for one name across environments | error |
| Same name global and environment-specific | error |
| Two keys becoming one field (`X_STRING` + `X_INT`) | error |
| Invalid field name | error |
| Key in `env.properties` that matches no module (typo `CORE_NETWROK`, deleted module) | error |
| Module applies `environment` but has no keys | error |

```text
> Invalid environment config for scope CORE_NETWORK (DEV, env.properties / env vars):
   - 'DEV_CORE_NETWROK_X_STRING' does not start with a module scope. …
   - 'DEV_CORE_NETWORK_BASE_URL_STRING' is blank. …
   - 'CORE_NETWORK_DB_VERSION' has no type suffix. End it with one of: _STRING, _BOOLEAN, _INT, _LONG.
```

- **[Project]** Only the environment being built is checked for completeness (the property's while configuring, the flavor's when its values are generated), so a dev build doesn't need prod values on your machine. CI builds only dev, so check prod locally with `:androidApp:assembleProdRelease` before a release.
- **[Project] Build config is not a secret store.** Every env value ends up in the app binary. Client ids, base URLs and pins are fine. API secrets are not: they belong on a backend.
- **[Project]** Only Koin provider functions read a `<Scope>Environment` (for example `NetworkConfig` in `core:network`, **kmp-network**). Feature code never does.

### Per-platform app identity

| | Android (`:androidApp`, `android.application` plugin) | iOS (`iosApp`) |
| --- | --- | --- |
| App id | base id from the catalog + the flavor's `applicationIdSuffix` `.dev` / `.qa` / none | `PRODUCT_BUNDLE_IDENTIFIER = $(APP_BUNDLE_ID)` in `Config.xcconfig`; the full id comes from the generated `<Env>.xcconfig` |
| App name | the flavor's `resValue("string", "app_name", …)` with " Dev" / " QA" | `INFOPLIST_KEY_CFBundleDisplayName = $(APP_DISPLAY_NAME)`, from the generated `<Env>.xcconfig` (`PRODUCT_NAME` stays the fixed target name) |
| Selecting the env | the product flavor (`dev`, `qa`, `prod`): Build Variants, or the flavor's Gradle task | the Xcode configuration (`Debug-QA`, `Release-Prod`, …) sets `<APP_NAME>_ENVIRONMENT`; the build phase passes `-Papp.environment=$(<APP_NAME>_ENVIRONMENT)` |

### Android release build

- **[Project]** `release` (`AppBuildType.Release`) has `isMinifyEnabled = true` and `isShrinkResources = true`. `android.application` adds `getDefaultProguardFile("proguard-android-optimize.txt")` plus the build type's `proguard-rules.pro` (`androidApp/proguard-rules.pro`). KMP library modules don't minify themselves. A rule a module needs goes into its own `consumer-rules.pro`, next to its build file: `kmp.library` publishes it, so it applies in the app and leaves with the module (live: `core/navigation`, the route names in breadcrumbs).
- **[Project]** The app's rules also move every renamed class into one unnamed package and remove `Log.v` / `Log.d` calls. `check<Variant>ReadableClasses` reads R8's `mapping.txt` with every release APK and AAB and fails when a class of the app kept its name without a reason in `androidApp/readable-classes.txt`. Add a line there only for a class something looks up by name, never to get the build through.
- **[Project]** Release signing comes from environment variables (`ANDROID_KEYSTORE_PATH`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`; `ReleaseSigning`) or, locally, the same names in `env.properties`, where they are build-only keys: `envFileValues()` leaves them out, so they are never validated as app values or generated into the app. A relative keystore path is resolved from the project root. If none is set, `devRelease` and `qaRelease` are signed with the debug key, so they run from Android Studio; `prodRelease` (`AppEnvironment.releaseNeedsUploadKey`) is never packaged with it: `verifyProdReleaseUploadKey` fails its APK and AAB packaging, not the sync or `check`; some but not all fails the build, naming the missing ones (`ReleaseSigning.key`). Play rejects a debug-signed upload, and `release-android.yml` fails without its secrets. Keystores and passwords are never committed.
- **[Project]** `versionCode` is derived, never set by hand: `AppVersion.code(versionName)` = `major * 1_000_000 + minor * 1_000 + patch` (minor and patch below 1000). release-please bumps `project-version-name` in the catalog; the code follows. `./gradlew -q :androidApp:printAppVersion` prints `<name> <code>` for scripts.
- **[Project]** CI release: `release-please.yml` calls `release-android.yml` when a release is created (a tag pushed with the workflow token starts no workflow). It builds the prod AAB signed with the upload key from the repo secrets `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`, passes the passwords to the build step only (step env, never `$GITHUB_ENV`), verifies the signature, fails if the AAB carries the debug key, removes the keystore, and attaches the AAB and the R8 `mapping.txt` to the GitHub release. The `release-dry-run` PR label runs the same build with a throwaway key, then installs it with bundletool on an emulator and starts it.
- **[Project]** Crash reports (ADR 0051): `configureCrashReporting()` applies the `google-services` and Crashlytics plugins only when an environment has `androidApp/src/<env>/google-services.json` (git-ignored; CI writes it from the secret `<ENV>_GOOGLE_SERVICES_JSON`). Without any file nothing changes. A release build with the file uploads its `mapping.txt`. Setup: `docs/RELEASE.md`, "Crash reports".
- **[Project]** `debug` keeps `applicationIdSuffix` from the environment only. Don't add a second `.debug` suffix unless debug and release must be installed side by side.

### iOS release build

Secrets, the checklist and rollback: `docs/RELEASE.md`.

- **[Project]** `release-please.yml` also calls `release-ios.yml`: `xcodebuild archive` of scheme `<AppName> Prod` (`Release-Prod`) on macOS, signed manually with the distribution certificate and App Store profile from the repo secrets `IOS_CERTIFICATE_P12_BASE64`, `IOS_CERTIFICATE_PASSWORD`, `IOS_PROVISIONING_PROFILE_BASE64` and the variable `IOS_TEAM_ID`, then `-exportArchive` (`app-store-connect`); the `.ipa` and the dSYMs go to the GitHub release.
- **[Project]** Crash reports (ADR 0051): the last Xcode build phase copies `iosApp/Firebase/<env>/GoogleService-Info.plist` into the app if it is there, and hands the dSYM to Crashlytics in the background. The workflow writes the file from the secret `<ENV>_GOOGLE_SERVICE_INFO_PLIST` and uploads the archive's dSYMs in a step of its own, which fails when the upload does. Swift packages have exact versions in `project.pbxproj`, and `Package.resolved` is committed; `nsexception-kt` in the version catalog must be the version of its Swift package (`CrashReportingTest`).
- **[Project]** Versions: `MARKETING_VERSION` in `Config.xcconfig` is bumped by release-please and must equal `project-version-name` (the workflow fails otherwise). `CURRENT_PROJECT_VERSION` is passed on the command line as the Android `versionCode`, so both stores get the same build number; the `1` in `Config.xcconfig` is for local builds only.
- **[Project]** The release overrides `PRODUCT_BUNDLE_IDENTIFIER` with the plain `APP_BUNDLE_ID` (no `TEAM_ID` suffix, which only exists so local builds work without a team).
- **[Project]** The `release-dry-run` label archives `<AppName> Dev` unsigned, checks the version numbers and bundle id in the archive's `Info.plist`, and uploads the archive as a workflow artifact.

---

## Repositories and settings

```kotlin
// settings.gradle.kts (live code, abridged: the same google { } block is in pluginManagement)
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}
```

- **[Project]** `FAIL_ON_PROJECT_REPOS`: modules can't add repositories.
- **[Gradle]** The `google()` repository only serves `androidx`, `com.android` and `com.google` (and their subgroups), in `pluginManagement` and `dependencyResolutionManagement` alike, which speeds up resolution and stops dependency confusion. `build-logic/settings.gradle.kts` uses the same filter.
- **[Gradle]** `TYPESAFE_PROJECT_ACCESSORS` is on, so build files write `projects.core.common`.

---

## Affected modules

**[Project]** `:documentation:affectedModules` picks the modules a change can break, so a PR runs the slow device tests only there:

```bash
git diff --name-only origin/main...HEAD > build/changed-files.txt
./gradlew :documentation:affectedModules -Paffected.changedFiles=build/changed-files.txt -Paffected.testTask=iosSimulatorArm64Test
```

It writes `build/affected/<testTask>.txt`, one module path per line (empty: nothing to run). `scripts/affected-modules.sh <testTask> [<base>]` does both steps and prints the list; on a PR, `ios.yml` and `android-device.yml` run the test task (and `assembleAndroidDeviceTest`) only in those modules and skip the simulator or emulator when the list is empty. Nightly and manual runs still test every module, and `ios.yml` always runs the Xcode build. In `ios.yml` a Linux job picks the modules, and `scripts/ios-shards.mjs` splits a heavy selection (every module, a `core` change) across two macOS runners by a rough weight per module; a light one stays on one runner, since a second costs about 7 minutes of set-up (numbers in `docs/BUILD_TIMES.md`). Each runner calls `scripts/ios-simulator-tests.sh`, which links every test binary before any test runs: tests that share the 3-CPU runner with Kotlin/Native compile and link tasks overran the 60 s `runComposeUiTest` timeout on their first UI test. A failed shard also prints the simulator's errors and faults (step `Simulator log`, the whole log in the `ios-reports-<shard>` artifact), for a stall that happens with no compile beside it. The rules live in the pure `AffectedModules` object (unit-tested in build-logic):

- A changed file belongs to the module with the deepest folder that contains it. That module and every module that depends on it, through any configuration (test-only dependencies included), are affected.
- Paths that can't change a test result select nothing: `docs/`, `.claude/`, `iosApp/` (the Xcode build always runs anyway), `scripts/`, the other workflows and root text files (`AffectedModules.IGNORED_PATHS`).
- Any other file outside a module (build logic, the catalog, `gradle/`, root build files, `ios.yml` / `android-device.yml` themselves) selects every module. When unsure, everything runs: a missed test is worse than a slow run.
- Only modules that have the test task are listed (`AffectedConfig.TEST_TASKS`). Each module writes its dependencies and test tasks with `writeModuleTestInfo` (registered with `checkModuleDependencies`) under the root `build/module-info/`, and the aggregator reads those files, so it stays project-isolation safe.

---

## Code style and static analysis

- **[Project] `.editorconfig`** at the root is the single style config for ktlint and the IDE:
  - `ktlint_code_style = intellij_idea`: the same style as Android Studio's formatter, so "Reformat Code" and ktlint agree. Trailing commas allowed (`ij_kotlin_allow_trailing_comma*`), star imports off.
  - Expressions stay on the `=` line: `modifier = Modifier` followed by the chained calls, `compileSdk = libs.versions.….get().toInt()`, `override fun apply(target: Project) = with(target) {`. Chains wrap only when they pass `max_line_length = 180` (`multiline-expression-wrapping` disabled, chain-method forcing `unset`, body-expression wrapping `default`).
  - **No final newline** in any file (`insert_final_newline = false`; Detekt's `NewLineAtEndOfFile` is off to match).
  - Multiline function signatures from 3 parameters and class signatures from 2; `@Composable` functions may be PascalCase; no wildcard imports.
  - ktlint never joins lines it wrapped before. After changing these rules, join leftover wrapped assignments by hand once.
- **[Project] ktlint** runs through the `ktlint` convention plugin (ktlint-gradle, engine version from the catalog). `./gradlew ktlintFormat` fixes what it can. Generated sources under `build/` are excluded. build-logic lints itself too (`:build-logic:convention:ktlintCheck`).
- **[Project] Detekt** (2.x, the K2 line) runs through the `detekt` convention plugin: `buildUponDefaultConfig = true`, overrides only in `config/detekt/detekt.yml`, the whole `src/` tree (all KMP source sets) as source, HTML/SARIF reports. Baselines stay empty: `detekt` fails when a module's `detekt-baseline.xml` lists a finding, so a finding is fixed at the source, or suppressed where it is wanted with `@Suppress("Rule") // reason`. The complexity thresholds are Detekt's defaults, reviewed against the code in Phase 31 (the measured maxima are in `detekt.yml`), plus `CognitiveComplexMethod` at 15 outside the design-system components. `ForbiddenComment` rejects `FIXME`, `STOPSHIP` and any `TODO` that doesn't name its issue: `// TODO(https://github.com/<owner>/<repo>/issues/<n>): …`, the same link a quarantined test carries. `detekt.yml` adds AGP's `androidHostTest`/`androidDeviceTest` to the test excludes, because Detekt's defaults predate them. A shipped core module (`ModuleKind.isShippedCore`: every `core:*` but the test-only `core:testing`) also gets `config/detekt/detekt-core.yml`, which requires a KDoc on every public class, function and property (enum entries excepted; a constructor property is documented with `@property`) ([ADR 0018](../../../docs/adr/0018-public-api-surface.md)). There is no explicit-API mode: `public` is Kotlin's default and never written, and one that changes nothing fails `check` (Konsist `CodingRulesTest.visibilityModifiers_onlyNarrow_neverARedundantPublic` everywhere in the app, Detekt `RedundantVisibilityModifier` on class members, build-logic included); write a modifier only to narrow (`internal`, `private`, `protected`). Dokka reports the same gaps (`reportUndocumented`) without failing, because an external package list it can't download is a warning too; Detekt is the gate.
- **[Project]** Suppress a rule only on the declaration that needs it, with a one-line reason, using both ids (`@Suppress("FunctionNaming", "ktlint:standard:function-naming")`).
- **[Gradle]** Both run as part of **`./gradlew check`**, in the Lefthook git hooks and in CI (which runs all of `check`). **[Project]** `build-logic` is an included build, so the root `build.gradle.kts` makes `check` also run `:build-logic:convention:check` (its ktlint and unit tests); without that, violations in the convention plugins reached `main` unnoticed. **Never** hook formatting or Detekt into `preBuild`: that rewrites sources during a build, slows every build down and breaks the configuration cache.
- **[Project] `./gradlew check`** is the one quality gate: ktlint, Detekt, Android Lint, host tests, `checkModuleDependencies` (**kmp-module-structure**), the Konsist tests in `:architecture-test`, `:coverage:koverVerify` (**kmp-kover-setup**), `:documentation:checkModuleGraph` and `checkIosEnvironmentConfigs`.
- **[Project] Detekt custom rules: none.** The rules a custom Detekt rule would add (no `Dispatchers.*`/`Clock.System`, no `GlobalScope`/`runCatching`, `…Impl` naming, layer imports) are Konsist tests in `:architecture-test`, which read the whole repo in one place. Add a Detekt rule only for something Konsist can't express.
- **[Project] Lefthook** (`lefthook.yml`, install once per clone with `lefthook install`): `pre-commit` runs `ktlintFormat` (re-stages fixed staged files) then `detekt`; `commit-msg` runs `config/git/check-commit-msg.sh` (Conventional Commits; merge/revert/fixup messages allowed); `pre-push` runs `./gradlew check`.
- **[Project]** Library versions are updated by hand in `gradle/libs.versions.toml`; there is no versions plugin in the build.

---

## Version catalog rules

Names follow [Naming](#naming).

- **[Gradle]** Never put a version inline in `[libraries]` or `[plugins]`; always use `version.ref`.
- **[Gradle]** Build files use typed accessors: `libs.<alias>`, `libs.bundles.<alias>`, `libs.plugins.<alias>`, and `projects.<path>` (type-safe project accessors).
- **[Project]** A bundle only when 2+ artifacts are always added together.
- **[Project]** Prefer the latest **stable** version. A pre-release is allowed only when the approved stack's KMP artifact has no stable alternative (currently Detekt 2 for Kotlin 2.4 and CMP Material 3). Mark it in the report when you add it.

---

## Workflow: adding a library

1. **Check the approved stack** in **kmp-project-conventions**. If the library is not listed, stop and write an ADR (`docs/adr/`) first.
2. **Confirm it supports KMP** for Android and iOS. An Android-only or iOS-only artifact is allowed only in `androidMain`/`iosMain`, behind a `commonMain` interface.
3. **Look up the latest stable version** on Maven Central. Never trust version numbers from memory or from skill examples.
4. **Check related toolchain versions**: KSP must match Kotlin, the Compose compiler is tied to Kotlin, the Koin compiler plugin is verified per Kotlin version, and Room needs KSP2.
5. Add the version key, the library alias and, if needed, a bundle and a plugin entry ([Naming](#naming)).
6. **Needs real Gradle config** (KSP, a compiler plugin, per-target setup, or config copied into 2+ modules)? Put that config in a convention plugin, not in module build files.
7. Sync and build the affected module.
8. **A toolchain upgrade** (Kotlin, AGP, Compose, Gradle, KSP) or a build-logic change: re-measure the table in `docs/BUILD_TIMES.md` the way it describes and update it. Look into anything that got much worse before accepting it.

---

## Coming from another style

| Elsewhere | Here |
| --- | --- |
| `buildSrc` with `implementationNetwork()`, `implementationDI()` … helpers | Version-catalog bundles (`libs.bundles.ktor.common`): native Gradle, typed accessor |
| `implementationAuthModule()` hiding `project(...)` deps | `project` deps written in each module, visible and checked by `checkModuleDependencies` |
| One `MainGradlePlugin` applied to every module | Layered base plugins + opt-in capability plugins ([Convention plugins](#convention-plugins)) |
| `namespace = "…"` in each module | Namespace derived from the module path |
| Plugin ids as constants in `buildSrc` | Plugin ids only in the catalog |
| `com.android.library` + `kotlin-multiplatform` | `com.android.kotlin.multiplatform.library` |
| `android { }` / `LibraryExtension` in a KMP module | `androidLibraryTarget { }` inside the base plugin; nothing in the module |
| `debugImplementation(ui-tooling)` in a KMP module | `androidRuntimeClasspath` from `cmp.library` ([Compose previews](#compose-previews-in-kmp-modules)) |
| `productFlavors` in a KMP library module | Flavors only in `:androidApp`, from `AppEnvironment`; modules read their values at runtime ([Environments](#environments-dev--qa--prod)) |
| `buildConfigField` per flavor | Module-scoped, typed `env.properties` keys → a generated `<Scope>Environment` per module |
| `allprojects {}` / `subprojects {}` config | Convention plugins |
| ktlint / Detekt wired into `preBuild` | `./gradlew check` + Lefthook |
| Detekt 1.23 (`io.gitlab.arturbosch.detekt`) | Detekt 2 (`dev.detekt`), the K2 line |
| Room `androidx.room` | Room 3: `androidx.room3` (references [API facts](references/convention-plugins.md#api-facts-the-real-build-forced)) |
| Custom Detekt rules for architecture | Konsist tests in `:architecture-test` |
| `includeGroupByRegex(...)` content filters | `includeGroupAndSubgroups(...)` |

---

## Naming

| Thing | Format | Example |
| --- | --- | --- |
| Version key | shortest unambiguous kebab-case | `ktor`, `room`, `compose-multiplatform` |
| Library alias | kebab-case from the artifactId (add part of the group if two would clash) | `ktor-client-core`, `room-runtime` |
| Bundle | named dependency group | `ktor-common`, `compose-ui` |
| External plugin | kebab-case plugin name, `version.ref` | `kotlin-serialization`, `ksp` |
| Convention plugin alias | `convention-<name>`, `version = "unspecified"` | `convention-cmp-feature` |
| Convention plugin id / class | `<base package>.convention.<name>` / `<Name>ConventionPlugin` | `CmpFeatureConventionPlugin` |
| Project config | `project-*` version keys | `project-min-sdk`, `project-compile-sdk` |
| Gradle plugin artifact (compileOnly in build-logic) | `<name>-gradle-plugin` | `android-gradle-plugin` |
| Env key | `[<ENV>_]<MODULE_SCOPE>_<NAME>_<TYPE>` | `DEV_CORE_NETWORK_BASE_URL_STRING` |
| iOS environment config | `iosApp/Configuration/<Env>.xcconfig` (generated) | `QA.xcconfig` |
| Android variant | `<env><BuildType>` | `qaDebug` |

---

## Checklist: new convention plugin

- [ ] The class `<Name>ConventionPlugin` implements `Plugin<Project>` and pulls every dependency and value from the catalog or the `model` package ([No hardcoded values in build logic](#no-hardcoded-values-in-build-logic)).
- [ ] It is registered in `build-logic/convention/build.gradle.kts` under the `<base package>.convention.*` id, with a `convention-<name>` alias and `version = "unspecified"` ([Naming](#naming)).
- [ ] It builds on the existing layer (apply `kmp.library` / `cmp.library`) instead of copying config ([Convention plugins](#convention-plugins)).
- [ ] A base plugin only gets the change if **every** module of that kind needs it; otherwise it's an opt-in plugin ([Principles](#principles)).
- [ ] An external Gradle plugin it applies is `compileOnly` in build-logic and declared `apply false` in the root `build.gradle.kts`.
- [ ] Non-trivial logic (parsing, validation) is a pure class with unit tests in `build-logic/convention/src/test`.
- [ ] [Which plugin per module](#which-plugin-per-module) and `references/convention-plugins.md` are updated; `./gradlew check` passes.
