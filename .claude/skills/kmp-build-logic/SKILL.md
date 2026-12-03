---
name: kmp-build-logic
description: |
  Gradle build plumbing for this KMP template - the `build-logic` included build, the layered convention plugins (base: kmp.library, cmp.library, cmp.feature, cmp.application, android.application; opt-in: serialization, android.device.test, room, koin, buildkonfig, spec.parity; ktlint, detekt), the "shared only when truly common" rule, module build file shape (bundles, explicit project deps), the no-hardcoded-values rule (typed models and constants in build-logic), module-scoped validated env keys, which plugin each module applies, Compose previews in KMP modules, Android host/device test source sets, and the `gradle/libs.versions.toml` naming rules plus the workflow for adding a library, environments (dev/qa/prod via BuildKonfig flavors, env vars and env.properties), Android release signing and R8, repository settings, and the code-style/static-analysis setup (.editorconfig, ktlint, Detekt). Use this skill whenever creating or editing a convention plugin, writing a module's build.gradle.kts, adding or upgrading a dependency or Gradle plugin, touching settings.gradle.kts, or fixing a Gradle/AGP/KMP configuration problem. Trigger on phrases like "convention plugin", "build-logic", "version catalog", "libs.versions.toml", "add a dependency", "add a library", "upgrade a version", "Gradle 9", "AGP", "build.gradle.kts", "Android preview in KMP", "withHostTest", "withDeviceTestBuilder", "environment", "flavor", "dev/qa/prod", "BuildKonfig", "env.properties", "base URL per environment", "signing", "R8", "proguard", ".editorconfig", "ktlint", or "Detekt".
---

# KMP Build Logic

Owns **how modules are built**. It does not own:
- which libraries are allowed → `kmp-mobile-app-template` §Approved stack
- which modules exist and who may depend on whom → `kmp-module-structure`

The code lives in `build-logic/`. Map of the files, what each plugin applies, and the API facts the real build forced: [`references/convention-plugins.md`](references/convention-plugins.md).

---

## Principles

- **Module build files stay tiny.** A module applies one base convention plugin plus the opt-in capability plugins it uses, and declares only its own `project(...)` dependencies and the libraries that belong to that module (§Module build files).
- **Shared only when truly common.** A base plugin (`kmp.library`, `cmp.library`) only contains what *every* module of that kind needs (targets, tests, ktlint, Detekt). Everything else is an opt-in plugin (`serialization`, `android.device.test`, `room`, `koin`, `buildkonfig`) or a dependency the module declares itself. No module gets a plugin, dependency or config value it doesn't use.
- **One place for versions.** Every version is declared in `gradle/libs.versions.toml`. Build files and convention plugins never hard-code a version or coordinate (plugins read the catalog through `libs.findLibrary(...)`).
- **No hardcoded values in build logic.** See below.
- **Android + iOS only.** The targets are `android` plus `iosArm64` and `iosSimulatorArm64`. There is no desktop or web target.
- **Gradle 9 / AGP 9 rules.** KMP modules use `com.android.kotlin.multiplatform.library`: the old `com.android.library` plugin no longer works together with `kotlin-multiplatform` in AGP 9. Its Android config is the `KotlinMultiplatformAndroidLibraryTarget` extension on the `kotlin` extension (build-logic's `androidLibraryTarget { }` helper), not a `LibraryExtension` `android { }` block, and it is single-variant (no build types or flavors; see §Compose previews and §Environments). Android-only Gradle plugins (`com.android.application`, Google Services, Firebase Crashlytics, …) are only allowed in `:androidApp`, which is why `:composeApp` and `:androidApp` are separate modules.

---

## Convention plugins

```text
Base plugins (one per module):
kmp.library            KMP + android target + iOS targets + Android host tests + kotlin.test + Kotest assertions + ktlint + detekt
                       + Kover (per-module report) + Dokka (public API, `.internal` suppressed, GitHub source links)
                       + checkModuleDependencies (also writes the module's edges for the module graph)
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
koin                   Koin Compiler Plugin + koin-annotations (modules that declare Koin definitions)
buildkonfig            BuildKonfig with only this module's keys (§Environments)
spec.parity            parameter names in bytecode + JSON parser for the design-system parity tests (only core:designsystem)

Quality modules (one each):
konsist                :architecture-test: kotlin-jvm + Konsist tests over every app source file (all of them are test inputs)
coverage               :coverage: merged Kover report + the one coverage floor, koverVerify in check (kmp-kover-setup)
documentation          :documentation: Dokka site of every shipped library (dokkaGenerate) + generateModuleGraph /
                       checkModuleGraph (Mermaid graph in docs/ARCHITECTURE.md, checked in check). It finds the modules
                       from their paths (ModuleKind), so a new module needs no edit there

Applied by the base plugins:
ktlint, detekt         code style and static analysis (every module)
```

Plugin IDs are `com.yandey.kmplate.convention.<name>`. Catalog aliases are `convention-<name>` with `version = "unspecified"`. The id is declared **only** in the catalog: `build-logic/convention/build.gradle.kts` registers each plugin with `libs.plugins.convention.<name>`, and plugins apply each other through `applyPlugins(CatalogAliases.Plugins.…)`.

---

## No hardcoded values in build logic

Plugin bodies contain no string, number or id literals. Every value has one named home in `com.yandey.kmplate.convention.model`, grouped by domain:

| Kind of value | Home | Example |
| --- | --- | --- |
| Versions, SDK levels, app id, app name, JVM target | `gradle/libs.versions.toml` (`project-*`), read with `libs.version(CatalogAliases.Versions.…)` | `libs.intVersion(Versions.MIN_SDK)` |
| Library / plugin aliases | `CatalogAliases.Libraries` / `.Plugins` | `libs.library(Libraries.KOIN_CORE)` |
| Environments | `enum class AppEnvironment` | `AppEnvironment.of(project).applicationIdSuffix` |
| Build types | `sealed class AppBuildType` (`Debug`, `Release`) | `AppBuildType.all.forEach { … }` |
| Env key types | `enum class EnvValueType` (`STRING`/`BOOLEAN`/`INT`/`LONG`) | `EnvValueType.ofKey(key)` |
| Env-var names, file paths, configuration names, compiler flags | small `object`s (`ReleaseSigning`, `QualityConfig`, `GradleConfigurations`, `KotlinCompilerFlags`, …) | `QualityConfig.DETEKT_CONFIG` |

- Group by domain, never one big `Constant` object. A new value goes into the matching model, or a new small one.
- Prefer a **typed model** (enum or sealed class) when values travel together (an environment has a key, an id suffix and a name suffix). Use a plain `const val` for a single name.
- Values that Gradle or a plugin already models stay typed (`JvmTarget`, `KotlinPlatformType`, `KotlinSourceSetTree`). Don't wrap them in strings.
- Catalog aliases are strings because Gradle's typed `libs` accessors aren't available inside a plugin's code. We deliberately don't use the unofficial classpath hack (gradle#15383). A wrong alias fails on the first sync with a clear message from `VersionCatalog.kt`.

### Which plugin per module

| Module | Plugins |
| --- | --- |
| `:androidApp` | `android.application.compose` |
| `:composeApp` | `cmp.application` + `koin` (Koin starts here; the full graph is checked here) + `compose.ui.test` (app UI tests, `KoinGraphTest`) |
| `core:common` | `kmp.library` + `koin` |
| `core:observability` | `kmp.library` + `koin` + `buildkonfig` (log severity per environment) |
| `core:security` | `kmp.library` + `koin` + `android.device.test` (Keystore tests need a device) |
| `core:network` | `kmp.library` + `serialization` + `koin` + `buildkonfig` |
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

This table is the starting point, not a rule: a module adds an opt-in plugin when it starts using the capability, and drops it when it stops. `koin` is applied only to a module that binds something (`kmp-di-koin`).

`cmp.library` sets each module's Compose resources package from its path (`:core:presentation` → `com.yandey.kmplate.core.presentation.generated.resources`), so imports never depend on the root project name.

---

## Module build files

Studied against `AdvancedMultiModularArchitecture` (`buildSrc` + `implementationNetwork()`-style helpers + one `MainGradlePlugin` for every module). What we kept and changed:

| Reference repo | Here | Why |
| --- | --- | --- |
| `implementationNetwork()`, `implementationDI()` … group functions in `buildSrc` | **Version-catalog bundles** (`libs.bundles.ktor.common`, `libs.bundles.compose.ui`) | Same one-line grouping, but native Gradle: no code, typed accessor, Renovate understands it |
| `implementationAuthModule()` hides `project(...)` deps | `project` deps written in each module (`projects.core.common`) | The module graph stays visible where it's declared and checkable by the dependency-rule check |
| One `MainGradlePlugin` applied to every module | Layered base plugins + opt-in capability plugins | A module only gets what it uses |
| `namespace = "com.yandey.auth"` in each module | Namespace derived from the module path | One line less per module, no drift |
| Plugin ids as constants in `buildSrc` | Plugin ids only in the catalog | One source of truth for ids and versions |

A module build file has two blocks and nothing else:

```kotlin
// core/network/build.gradle.kts
plugins {
    alias(libs.plugins.convention.kmp.library)
    alias(libs.plugins.convention.serialization)
    alias(libs.plugins.convention.koin)
    alias(libs.plugins.convention.buildkonfig)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.common)
            implementation(libs.bundles.ktor.common)
        }
        androidMain.dependencies { implementation(libs.ktor.client.okhttp) }
        iosMain.dependencies { implementation(libs.ktor.client.darwin) }
    }
}
```

- No `android { }`, `namespace`, SDK levels, JVM target or targets in a module: the base plugin owns them. The same goes for `:androidApp`: `defaultConfig`, `buildTypes`, `compileOptions`, `packaging` and `buildFeatures` come from `android.application(.compose)`, so its build file is the plugin plus `implementation(projects.composeApp)`.
- ktlint and Detekt come with every base plugin. Never apply them (or anything else) from `allprojects {}` / `subprojects {}` in the root build file: cross-project config breaks project isolation and hides where config comes from.
- Copy-pasting the same 3+ lines of config into a second module means it belongs in a convention plugin; the same group of libraries means a bundle.

---

## Compose previews in KMP modules

`com.android.kotlin.multiplatform.library` has no build types, so `debugImplementation` does not exist in KMP modules. `cmp.library` and `cmp.application` add the Compose UI tooling artifact to `androidMain` (or `androidRuntimeClasspath`, as the wizard does) so that `@Preview` renders in Android Studio. `:androidApp` is a normal Android module and keeps using `debugImplementation`.

---

## Test source sets

AGP's KMP plugin has no Android test compilations by default. `kmp.library` turns on **host tests** (every module has unit tests) and adds `kotlin-test` + Kotest assertions to `commonTest`. Async helpers (coroutines-test, Turbine, test `AppDispatchers`, `TestClock`, `TestServer`, `inMemoryDatabaseBuilder`) come from `commonTest { implementation(projects.core.testing) }`. **Device tests** are opt-in through `android.device.test` (integration tests) or `compose.ui.test` (UI tests, applies `android.device.test`):

| Source set | Holds | Gradle task |
| --- | --- | --- |
| `commonTest` | all shared tests | runs inside each task below |
| `androidHostTest` | Android-only JVM tests | `testAndroidHostTest` |
| `androidDeviceTest` | tests that need a device or a `Context` | `connectedAndroidDeviceTest` |
| `iosTest` | iOS-only tests | `iosSimulatorArm64Test` |

Device tests use `withDeviceTestBuilder { sourceSetTreeName = "test" }`, so `commonTest` gets compiled into them. Host JVM test tasks filter out `*UiTest` and `*IntegrationTest` classes, because those need a device or simulator. The testing skills explain why. `room` also runs KSP on every test compilation (`kspAndroidDeviceTest`, `kspIosSimulatorArm64Test`, …), so a test-only `@Database` in `commonTest` works.

---

## Environments (dev / qa / prod)

One Gradle property selects the environment for **both** platforms and every module: `buildkonfig.flavor` (`dev`, `qa` or `prod`). `gradle.properties` sets `buildkonfig.flavor=dev`. Release builds pass `-Pbuildkonfig.flavor=prod`. There are no Android `productFlavors`: the AGP KMP library plugin is single-variant by design (no build types, no flavors), which is why the KMP modules only show `androidMain` in Build Variants. A flavor in `:androidApp` couldn't reach them and would be a second switch that can disagree with what they were compiled with. Decision: [ADR 0004](../../../docs/adr/0004-patterns-adopted-from-advanced-multi-modular-architecture.md).

### How the pieces fit

```text
AppEnvironment (build-logic/.../model/AppEnvironment.kt)   ← the only place environments are defined
   │  key (dev/qa/prod), Xcode name (Dev/QA/Prod), app id suffix (.dev/.qa/none), name suffix (" Dev"/" QA"/"")
   │
   │  -Pbuildkonfig.flavor=<key>          (default: gradle.properties)
   ├── each KMP module with `buildkonfig` → BuildKonfig with that module's keys for <key>
   ├── :androidApp (android.application)  → applicationIdSuffix + app_name
   └── generateIosEnvironmentConfigs      → iosApp/Configuration/{Dev,QA,Prod}.xcconfig (committed)
            └── Xcode configurations Debug-<Env>/Release-<Env> → build phase runs Gradle with -Pbuildkonfig.flavor=$(KMPLATE_ENVIRONMENT)
```

- Every module sees the same value because it's one Gradle build with one property. An unknown or wrongly cased value (`staging`, `QA`) fails configuration with the allowed keys and where to set them (`AppEnvironment.parse`).
- Same identity on both platforms: `com.yandey.kmplate.dev` / "KMPlate Dev", `com.yandey.kmplate.qa` / "KMPlate QA", `com.yandey.kmplate` / "KMPlate". The base id and name come from the catalog (`project-application-id`, `project-app-name`). The iOS xcconfigs are generated from the same values, and `checkIosEnvironmentConfigs` (in `check`) fails if a committed file differs, so iOS can't drift from Android.
- Switching environments is always a full, consistent rebuild: the property is an input of BuildKonfig generation and of the Android app config, so no module keeps stale values.

### Running an environment

| Where | DEV | QA | PROD |
| --- | --- | --- | --- |
| Android Studio | run config **androidApp DEV**, or the normal app run config (uses `gradle.properties`) | run config **androidApp QA** | run config **androidApp PROD** |
| Terminal | `./gradlew :androidApp:runDebug -Pbuildkonfig.flavor=dev` | `… -Pbuildkonfig.flavor=qa` | `… -Pbuildkonfig.flavor=prod` |
| Xcode | scheme **KMPlate Dev** | scheme **KMPlate QA** | scheme **KMPlate Prod** |
| CI / release | `-Pbuildkonfig.flavor=<env>` on every Gradle call; Xcode: `-scheme "KMPlate <Env>"` |  |  |

- **CI** (`.github/workflows/ci.yml`) writes no `env.properties`: every key comes from a GitHub repo Variable (or, failing that, a Secret) of the same name, mapped into the workflow's `env` (env vars win over the file). A new env key is added there and as a repo Variable or Secret, or the build fails with the error below. One lightweight job, `ci` (owner decision): `testAndroidHostTest detekt :androidApp:assembleDebug --continue` (dev flavor). The full gate (ktlint, Lint, Konsist, Kover, device, iOS and prod release builds) runs locally: `check` on pre-push, the rest by hand. Versions: release-please bumps `project-version-name` and `MARKETING_VERSION` (the `x-release-please-version` markers); version codes stay manual.

- **Android Studio:** the shared Gradle run configurations in `.run/` (folder "Environments") run `:androidApp:runDebug -Pbuildkonfig.flavor=<env>`: build, install, launch. `gradle.properties` is never edited. `runDebug` (registered by `android.application`) launches with the SDK's adb; with several devices, set `ANDROID_SERIAL`. To debug QA or PROD, start the config, then use *Attach Debugger to Android Process*. The standard *app* run configuration keeps working with the `gradle.properties` environment (DEV) and the debugger attached. Build Variants still only switches debug/release; that's expected.
- **Xcode:** each scheme uses `Debug-<Env>` for Run/Test/Analyze and `Release-<Env>` for Profile/Archive. Each configuration's base file is the generated `<Env>.xcconfig` (includes `Config.xcconfig`), which sets `KMPLATE_ENVIRONMENT`, `APP_BUNDLE_ID` and `APP_DISPLAY_NAME`. `KOTLIN_FRAMEWORK_BUILD_TYPE` (debug/release) is set per configuration because the Kotlin task can't infer it from custom configuration names. The "Compile Kotlin Framework" build phase refuses to build without `KMPLATE_ENVIRONMENT`.
- **Changing an app id, name or suffix:** edit the catalog or `AppEnvironment`, run `./gradlew generateIosEnvironmentConfigs`, commit the regenerated xcconfigs.
- **Adding an environment** (e.g. `staging`): add it to `AppEnvironment`, run `generateIosEnvironmentConfigs`, add its keys to `env.properties` for every module that uses `buildkonfig` (the build lists the missing ones), add `Debug-<Env>`/`Release-<Env>` in Xcode (duplicate an existing pair and set the base xcconfig) plus a `KMPlate <Env>` scheme, and a `.run/androidApp <ENV>.run.xml`.

### Keys are scoped to one module

A module opts in by applying `convention.buildkonfig`; it then gets **only its own keys, only for the active environment**. Adding a key never exposes it to another module.

| Kind | Format | Example → field |
| --- | --- | --- |
| Environment-specific | `<ENV>_<MODULE_SCOPE>_<NAME>_<TYPE>` | `DEV_CORE_NETWORK_BASE_URL_STRING=https://…` → `BuildKonfig.BASE_URL: String` |
| Global (same in every environment) | `<MODULE_SCOPE>_<NAME>_<TYPE>` | `CORE_NETWORK_DB_VERSION_INT=1` → `BuildKonfig.DB_VERSION: Int` |

- `MODULE_SCOPE` = module path in UPPER_SNAKE_CASE (`:core:network` → `CORE_NETWORK`, `:composeApp` → `COMPOSE_APP`). The full path is used, so two `data` modules never collide, and a key goes to the **longest** matching scope (`:core:network` never sees `:core:network:mock` keys).
- `TYPE` is **required**: `_STRING`, `_BOOLEAN`, `_INT`, `_LONG`. It is removed from the field name. There is no default type and nothing is guessed from the value.
- A name is either global or environment-specific, never both. If one environment needs a different value, make it environment-specific in all of them.
- `DEV_`, `QA_`, `PROD_` are reserved, so a module scope can't start with them.

### Where values come from

1. **Environment variable** with the exact key name (CI, release builds). It wins over the file.
2. **`env.properties`** at the repo root: a real, **git-ignored** local file (no example file). Every developer keeps their own; CI sets env vars. A literal `\` in a value is written `\\` (standard `.properties` escaping).

### Validation: the build fails, never a silent fallback

Rules live in `EnvironmentConfigResolver` (pure, unit-tested in `build-logic/convention/src/test`). The plugin collects **every** problem and fails configuration once with the full list, naming the module and the environment:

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
| Module applies `buildkonfig` but has no keys | error |

```text
> Invalid environment config for :core:network (DEV, env.properties / env vars):
   - 'DEV_CORE_NETWROK_X_STRING' does not start with a module scope. …
   - 'DEV_CORE_NETWORK_BASE_URL_STRING' is blank. …
   - 'CORE_NETWORK_DB_VERSION' has no type suffix. End it with one of: _STRING, _BOOLEAN, _INT, _LONG.
```

- Only the active environment is checked for completeness, so a dev build doesn't need prod values on your machine. CI builds only dev, so check prod locally with `:androidApp:assembleRelease -Pbuildkonfig.flavor=prod` before a release.
- **Build config is not a secret store.** Anything in `BuildKonfig` ends up in the app binary. Client ids, base URLs and pins are fine. API secrets are not: they belong on a backend.
- Only Koin provider functions read `BuildKonfig` (for example `NetworkConfig` in `core:network`, `kmp-network`). Feature code never does.

### Per-platform app identity

| | Android (`:androidApp`, `android.application` plugin) | iOS (`iosApp`) |
| --- | --- | --- |
| App id | `applicationIdSuffix` `.dev` / `.qa` / none, from `buildkonfig.flavor` | bundle id suffix in `Config/<Env>.xcconfig` |
| App name | `resValue("string", "app_name", …)` with " Dev"/" QA" | `PRODUCT_NAME` in the xcconfig |
| Selecting the env | `-Pbuildkonfig.flavor=…` (Android Studio: set it in `gradle.properties` or the run configuration) | each Xcode configuration (`Debug-Dev`, `Release-Prod`, …) sets `APP_ENV`; the Gradle build phase passes `-Pbuildkonfig.flavor=$APP_ENV` |

So dev, qa and prod builds can be installed side by side.

### Android release build

- `release` has `isMinifyEnabled = true` and `isShrinkResources = true`, with `proguard-android-optimize.txt` + `androidApp/proguard-rules.pro`. KMP library modules don't minify themselves. Keep rules that a library module needs ship as consumer rules from that module.
- Release signing comes from environment variables (`ANDROID_KEYSTORE_PATH`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`). If they are missing, the release build stays unsigned. Keystores and passwords are never committed.
- `debug` keeps `applicationIdSuffix` from the environment only. Don't add a second `.debug` suffix unless debug and release must be installed side by side.

---

## Repositories and settings

`settings.gradle.kts` uses `repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)`, so modules can't add repositories. The `google()` repository is restricted with `content { includeGroupByRegex("com\\.android.*"); includeGroupByRegex("com\\.google.*"); includeGroupByRegex("androidx.*") }`, which speeds up resolution and stops dependency confusion.

---

## Code style and static analysis

- **`.editorconfig`** at the root is the single style config for ktlint and the IDE:
  - `ktlint_code_style = intellij_idea`: the same style as Android Studio's formatter, so "Reformat Code" and ktlint agree. Trailing commas allowed (`ij_kotlin_allow_trailing_comma*`), star imports off.
  - Expressions stay on the `=` line: `modifier = Modifier` followed by the chained calls, `compileSdk = libs.versions.….get().toInt()`, `override fun apply(target: Project) = with(target) {`. Chains wrap only when they pass `max_line_length = 180` (`multiline-expression-wrapping` disabled, chain-method forcing `unset`, body-expression wrapping `default`).
  - **No final newline** in any file (`insert_final_newline = false`; Detekt's `NewLineAtEndOfFile` is off to match).
  - Multiline function signatures from 3 parameters and class signatures from 2; `@Composable` functions may be PascalCase; no wildcard imports.
  - ktlint never joins lines it wrapped before. After changing these rules, join leftover wrapped assignments by hand once.
- **ktlint** runs through the `ktlint` convention plugin (ktlint-gradle, engine version from the catalog). `./gradlew ktlintFormat` fixes what it can. Generated sources under `build/` are excluded. build-logic lints itself too (`:build-logic:convention:ktlintCheck`).
- **Detekt** (2.x, the K2 line) runs through the `detekt` convention plugin: `buildUponDefaultConfig = true`, overrides only in `config/detekt/detekt.yml`, the whole `src/` tree (all KMP source sets) as source, HTML/SARIF reports. A module gets a baseline only if it has a `detekt-baseline.xml`. Fix findings at the source first; a baseline is a last resort. `detekt.yml` adds AGP's `androidHostTest`/`androidDeviceTest` to the test excludes, because Detekt's defaults predate them.
- Suppress a rule only on the declaration that needs it, with a one-line reason, using both ids (`@Suppress("FunctionNaming", "ktlint:standard:function-naming")`).
- Both run as part of **`./gradlew check`**, in the Lefthook git hooks; CI runs Detekt (not ktlint). **Never** hook formatting or Detekt into `preBuild`: that rewrites sources during a build, slows every build down and breaks the configuration cache.
- **`./gradlew check`** is the one quality gate: ktlint, Detekt, Android Lint, host tests, `checkModuleDependencies` (`kmp-module-structure`), the Konsist tests in `:architecture-test`, `:coverage:koverVerify` (`kmp-kover-setup`) and `:documentation:checkModuleGraph`.
- **Detekt custom rules: none.** The rules a custom Detekt rule would add (no `Dispatchers.*`/`Clock.System`, no `GlobalScope`/`runCatching`, `…Impl` naming, layer imports) are Konsist tests in `:architecture-test`, which read the whole repo in one place. Add a Detekt rule only for something Konsist can't express.
- **Lefthook** (`lefthook.yml`, install once per clone with `lefthook install`): `pre-commit` runs `ktlintFormat` (re-stages fixed staged files) then `detekt`; `commit-msg` runs `config/git/check-commit-msg.sh` (Conventional Commits; merge/revert/fixup messages allowed); `pre-push` runs `./gradlew check`.
- Dependency updates come from Renovate, so there is no versions plugin in the build.

---

## Version catalog rules

| Thing | Format | Example |
| --- | --- | --- |
| Version key | shortest unambiguous kebab-case | `ktor`, `room`, `compose-multiplatform` |
| Library alias | kebab-case from the artifactId (add part of the group if two would clash) | `ktor-client-core`, `room-runtime` |
| Bundle | named dependency group, only when 2+ artifacts are always added together | `ktor-common`, `compose-ui` |
| External plugin | kebab-case plugin name, `version.ref` | `kotlin-serialization`, `ksp` |
| Convention plugin | `convention-<name>`, `version = "unspecified"` | `convention-cmp-feature` |
| Project config | `project-*` version keys | `project-min-sdk`, `project-compile-sdk` |
| Gradle plugin artifact (compileOnly in build-logic) | `<name>-gradle-plugin` | `android-gradle-plugin` |

- Never put a version inline in `[libraries]` or `[plugins]`; always use `version.ref`.
- Build files use typed accessors: `libs.<alias>`, `libs.bundles.<alias>`, `libs.plugins.<alias>`, and `projects.<path>` (type-safe project accessors).
- Prefer the latest **stable** version. A pre-release is allowed only when the approved stack's KMP artifact has no stable alternative (currently Detekt 2 for Kotlin 2.4 and CMP Material 3). Mark it in the report when you add it.

---

## Workflow: adding a library

1. **Check the approved stack** in `kmp-mobile-app-template`. If the library is not listed, stop and write an ADR (`docs/adr/`) first.
2. **Confirm it supports KMP** for Android and iOS. An Android-only or iOS-only artifact is allowed only in `androidMain`/`iosMain`, behind a `commonMain` interface.
3. **Look up the latest stable version** on Maven Central. Never trust version numbers from memory or from skill examples.
4. **Check related toolchain versions**: KSP must match Kotlin, the Compose compiler is tied to Kotlin, and Room needs KSP2.
5. Add the version key, the library alias and, if needed, a bundle and a plugin entry.
6. **Needs real Gradle config** (KSP, a compiler plugin, per-target setup, or config copied into 2+ modules)? Put that config in a convention plugin, not in module build files.
7. Sync and build the affected module.

## Checklist: new convention plugin

- [ ] The class implements `Plugin<Project>` and pulls every dependency from the catalog.
- [ ] It is registered in `build-logic/convention/build.gradle.kts` under the `com.yandey.kmplate.convention.*` id.
- [ ] It has a `convention-<name>` alias with `version = "unspecified"`.
- [ ] It builds on the existing layer (apply `kmp.library` / `cmp.library`) instead of copying config.
- [ ] A base plugin only gets the change if **every** module of that kind needs it; otherwise it's an opt-in plugin.
- [ ] Non-trivial logic (parsing, validation) is a pure class with unit tests in `build-logic/convention/src/test`.
- [ ] The table above and `references/convention-plugins.md` are updated.
