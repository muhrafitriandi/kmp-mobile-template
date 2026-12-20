# 0024. Environment values reach the shared code at runtime

- Status: Proposed
- Date: 2026-12-19
- Decided by: the owner approved the design with Cycle 5, Phase 40, on 2026-12-19, after a QA run from Android Studio failed (`adb: more than one device/emulator`); this ADR records it for acceptance
- Amends: ADR 0004, "Environments + `env.properties`" and its addendum "running an environment" (the single Gradle property that picked the environment)

## Context and problem statement

Each environment (`dev`, `qa`, `prod`) has values: the API base URL, the client id, the log levels, the certificate pins. They live in `env.properties` (or environment variables) as `<ENV>_<SCOPE>_<NAME>_<TYPE>` keys. Until now a Gradle plugin compiled them into constants in each module that reads them (`core:network`, `core:observability`), for the environment named by one Gradle property.

That ties the environment to one Gradle invocation, and Android Studio doesn't work that way.
- The `.run/` configurations (`androidApp DEV|QA|PROD`) are Gradle task configurations. Android Studio's device picker doesn't apply to them, and their `runDebug` task starts the app through `adb` without choosing a device, so it fails as soon as two are connected.
- The environment isn't an Android build variant. QA builds as `androidApp-debug.apk`. A build that Android Studio starts its own way, with the Run button or Build Variants, compiles the shared modules for `dev`, whatever was meant.

ADR 0004's addendum kept the single property because the KMP library modules are single-variant: Android product flavors can't reach them, so flavors would have added a second switch that drifts from the first. That is still true at compile time. It stops mattering once the shared modules don't hold the values at all.

## Considered options

1. **Keep the property, improve the tooling** (pass a device serial to `runDebug`, read the property from Android Studio's task names): the build variant still doesn't exist, and guessing the environment from task names breaks with every IDE change.
2. **Android product flavors, with the values still compiled into each library**: impossible, because a library module has one variant.
3. **Product flavors in the app, values handed to the shared code at runtime.** The app, which does have variants, holds the values for its environment. It passes them to Koin once, at start-up. Each module reads its own values from that object through a generated, typed class.

## Decision

Option 3. It lands in steps (Phase 40):

- **`EnvironmentConfig`** (`core:common`, `environment`) holds the environment's name and its values. The platform's app passes it to `initKoin`, which declares it in Koin; a module's provider takes it as `@Provided`, like Android's `Context`.
- **A module never reads a value by its key.** A module with env keys applies `convention.environment`. Its keys are validated while the build is configured, as before (for the environment of the property), and it gets `<Scope>Environment` in its `commonMain` (`CoreNetworkEnvironment`, `CoreObservabilityEnvironment`): one typed property per key, read from the `EnvironmentConfig`.
  - Adding a key is still one line in `env.properties`; the property appears in the module's class.
  - The module's DI provider is the only place that reads it, as it was for the compiled constants (`NetworkConfig.from(CoreNetworkEnvironment(environment))`).
- **The app's values are generated as well:** `buildEnvironment`, every module's values for one environment, in the app's code. The key strings live only in generated code, on both sides.
- **Where the values come from:**
  - KMP-4002: `:composeApp` generates `buildEnvironment` for the environment of the Gradle property (`app.environment` since KMP-4004), for both platforms. Nothing changes for the person running the app yet.
  - KMP-4003: Android gets product flavors `dev`, `qa` and `prod` in `:androidApp`, each generating its own values (`generate<Variant>EnvironmentValues`, resolved only when that variant is built); the `.run/` Gradle configurations and `runDebug` are removed. iOS keeps passing the environment of the Xcode scheme to Gradle: `:composeApp` generates its values in `iosMain` only, so no Android build carries them, and `testEnvironment` in `commonTest` for the app tests. `:androidApp` runs host tests on `dev` only, and the baseline profile is generated from the dev APK and merged into `src/main`, so CI still needs only dev's values.
  - KMP-4004: the compile-time constants leave the project, with the plugin that generated them, its catalog entries and its convention plugin. The property that picks the environment of an iOS build and of the app tests is renamed to `app.environment`. The `ENVIRONMENT` key name is no longer reserved: it was the plugin's generated field, and `EnvironmentConfig.name` replaces it.
- **`AppEnvironment` in build-logic stays the only definition of the environments**, for the app ids, the names, the Xcode configurations and the values.

## Consequences

- Good: an environment is an Android build variant. Android Studio's Run button, device picker and Build Variants work, and QA can't be built with `dev` values by mistake.
- Good: module code stays typed. A misspelled property doesn't compile, and a key missing from one environment still fails the build with the key named.
- Good: one library fewer once the compile-time constants are gone (KMP-4004).
- Bad: the values are read at start-up instead of being compile-time constants. They are read once, in DI providers, so the cost is a map lookup per key.
- Bad: a module that needs env values gets them through Koin, so it needs a provider; plain top-level code can't read them. Every current reader is already a provider.
- Neutral: the values are in the app binary, as they were in each module's compiled constants. Secrets still don't belong in `env.properties` values the app ships.
