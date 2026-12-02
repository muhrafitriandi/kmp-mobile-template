# Convention plugins: map of the live code

The code lives in `build-logic/` and was verified in roadmap Phase 1 (Gradle 9.9, AGP 9.5, Kotlin 2.4). **Read the code, not a copy of it.** This file only says where things are and records the API facts that aren't obvious from the code.

## Layout

```text
build-logic/
├── settings.gradle.kts            # reads ../gradle/libs.versions.toml as `libs`, same google() content filter
├── gradle.properties
└── convention/
    ├── build.gradle.kts           # kotlin-dsl, compileOnly *-gradle-plugin artifacts, plugin registrations, ktlint, JUnit 5 tests
    ├── src/main/kotlin/com/yandey/kmplate/convention/
    │   ├── VersionCatalog.kt      # Project.libs, library(), bundle(), version(), intVersion(), pluginId(), applyPlugins()
    │   ├── ProjectNaming.kt       # pathToPackageName(), pathToEnvScope(), pathToFrameworkName()
    │   ├── KotlinMultiplatform.kt # kotlinMultiplatform {}, androidLibraryTarget {}, configureKotlinMultiplatform()
    │   ├── env/
    │   │   └── EnvironmentConfigResolver.kt  # pure: picks + validates one module's env keys (no Gradle types)
    │   ├── model/                 # every constant and typed model (see "No hardcoded values" in SKILL.md)
    │   │   ├── CatalogAliases.kt  # Versions / Libraries / Bundles / Plugins alias constants
    │   │   ├── AppEnvironment.kt  # dev/qa/prod: key, applicationIdSuffix, appNameSuffix, keyPrefix, of(project)
    │   │   ├── AppBuildType.kt    # sealed Debug/Release + ProguardFiles
    │   │   ├── ReleaseSigning.kt  # signing env-var names
    │   │   ├── EnvValueType.kt    # _STRING/_BOOLEAN/_INT/_LONG + value check, env.properties name
    │   │   └── GradleNames.kt     # configuration names, Android resources/testing, compiler flags, Room/Detekt paths, core project paths
    │   └── plugin/                # one class per plugin: <Name>ConventionPlugin
    └── src/test/kotlin/…/env/EnvironmentConfigResolverTest.kt  # one test per validation rule
```

## Plugin → what it does

| Plugin | Applies | Adds |
| --- | --- | --- |
| `kmp.library` | kotlin-multiplatform, android-kotlin-multiplatform-library, `ktlint`, `detekt`, kover | android target (namespace from path, SDKs, JVM target, host tests), `iosArm64` + `iosSimulatorArm64`, kotlin-test + kotest-assertions-core in `commonTest`, host-test filter, Kover exclusions (`CoverageConfig`), `checkModuleDependencies` in `check` |
| `konsist` | kotlin-jvm, `ktlint`, `detekt` | JVM toolchain, JUnit Platform, kotlin-test + Kotest + Konsist for `test`, every app `src/**/*.kt` (`ArchitectureScope`) as test input |
| `coverage` | base, kover | merged report with the same exclusions, `koverVerify` line floor `CoverageConfig.MIN_LINE_COVERAGE_PERCENT`, wired into `check` |
| `cmp.library` | `kmp.library`, compose-multiplatform, compose-compiler | Android resources on, Compose runtime + ui-tooling-preview, `androidRuntimeClasspath` ui-tooling |
| `cmp.feature` | `cmp.library`, `koin`, `compose.ui.test` | `:core:presentation`, `:core:designsystem`, `:core:navigation`, `compose-ui` bundle, koin-compose-viewmodel, lifecycle (viewmodel, runtime, savedstate), navigation3-ui |
| `serialization` | kotlin-serialization | kotlinx-serialization-json |
| `android.device.test` | — (needs `kmp.library` first) | device-test compilation (`sourceSetTreeName = test`), AndroidJUnitRunner, androidx-test-runner |
| `compose.ui.test` | `android.device.test` (needs `cmp.library` first) | `compose-ui-test` in `commonTest`; ui-test-junit4-android, ui-test-manifest and espresso-core 3.7 (API 36) in `androidDeviceTest` |
| `cmp.application` | `cmp.library` | static iOS framework named after the module (`:composeApp` → `ComposeApp`) |
| `android.application` | android-application, `ktlint`, `detekt` | `checkModuleDependencies`, namespace/app id from the catalog, `applicationIdSuffix` + `app_name` from `AppEnvironment`, SDKs, JVM target, build types from `AppBuildType`, R8 for release, env-var signing |
| `android.application.compose` | `android.application`, compose-compiler | `buildFeatures.compose`, activity-compose, ui-tooling-preview, `debugImplementation` ui-tooling |
| `room` | ksp, androidx.room3 | `-Xexpect-actual-classes`, schema dir `schemas/`, `api` room3-runtime + sqlite-bundled, `ksp<Target><Compilation>` room3-compiler for every compilation of every non-common target (main and tests) |
| `koin` | io.insert-koin.compiler.plugin | koin-core, koin-annotations |
| `buildkonfig` | com.codingfeline.buildkonfig | `BuildKonfig` with this module's keys for the active environment, validated by `EnvironmentConfigResolver` (SKILL.md §Environments) |
| `ktlint` | org.jlleitschuh.gradle.ktlint | ktlint version from the catalog, generated sources excluded |
| `detekt` | dev.detekt | default config + `config/detekt/detekt.yml`, `src/` as source, optional `detekt-baseline.xml`, HTML + SARIF |

## API facts the real build forced

- **AGP 9.5 needs Gradle ≥ 9.6.** The wrapper is on 9.9.
- **AGP 9 turns `buildFeatures.resValues` off by default.** `android.application` turns it on for the per-environment `app_name`.
- **AGP KMP android target type** is `com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget`, registered as an extension on the `kotlin` extension (`androidLibraryTarget {}` helper).
- **Room 3** has its own coordinates and package: group `androidx.room3`, artifacts `room3-*`, plugin id `androidx.room3`, extension `androidx.room3.gradle.RoomExtension`, annotations in `androidx.room3.*`. The generated `expect object …Constructor` needs `-Xexpect-actual-classes`.
- **KSP2** is versioned separately from Kotlin since 2.3 (`ksp = "2.3.x"`).
- **Koin Compiler Plugin**: plugin id `io.insert-koin.compiler.plugin`, artifact `io.insert-koin:koin-compiler-gradle-plugin`, versioned separately from Koin. It warns when Kotlin is newer than the versions it has verified, so upgrade it together with Kotlin.
- **Detekt 2** (`dev.detekt`) is the line that supports Kotlin 2.4 (K2). Package `dev.detekt.gradle`. Detekt 1.23 is K1-only.
- **BuildKonfig**: `packageName` is a `Property<String>` (use `.set`). We only fill `defaultConfigs` with the active environment's fields (resolved by us from `buildkonfig.flavor`), so BuildKonfig's own flavor configs are unused. String values are escaped correctly by its generator (`"`, `$`).
- **`.properties` escaping**: `\` is an escape character, so a literal backslash in `env.properties` is `\\`.
- **Module scopes**: the plugin reads the paths of all projects with a build file (`rootProject.allprojects`) only to match keys to the longest scope and to reject keys of unknown modules. It doesn't configure other projects.
- **Configuration cache**: env vars and `env.properties` are read through `providers.environmentVariable(…)`, `environmentVariablesPrefixedBy(…)` and `providers.fileContents(…)`, so changing them invalidates the cache correctly.
- **Plugin classloading**: build-logic has the external plugins as `compileOnly`, so the root `build.gradle.kts` must declare each one with `apply false`.

## Module build files

Once Phase 2 and later phases apply the plugins, a module build file only has plugin aliases and its own dependencies:

```kotlin
// core/database/build.gradle.kts
plugins {
    alias(libs.plugins.convention.kmp.library)
    alias(libs.plugins.convention.room)
    alias(libs.plugins.convention.koin)
    alias(libs.plugins.convention.android.device.test)
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(projects.core.common)
    }
}
```
