# KMP Mobile Template

A Kotlin Multiplatform template for **Android + iOS** with a shared Compose Multiplatform UI. It aims to be a reusable, scalable and maintainable starting point for new apps: feature-layered modules, Clean Architecture, MVI, offline-first data, Koin and Navigation 3.

[![CI](https://github.com/muhrafitriandi/kmp-mobile-template/actions/workflows/ci.yml/badge.svg)](https://github.com/muhrafitriandi/kmp-mobile-template/actions/workflows/ci.yml)

> **Status:** the core modules, the design system and the reference feature `articles` are in place; CI/CD is being set up. See the [roadmap](docs/ROADMAP.md) for what's done and what's next.

## Documentation

- [Architecture](docs/ARCHITECTURE.md): target module structure, layers, cross-cutting concerns
- [Roadmap](docs/ROADMAP.md): phases and checklists
- [Architecture decisions](docs/adr/README.md)
- [Skills index](.claude/skills/README.md): coding rules for engineers and AI agents (the stack is in `kmp-mobile-app-template`)

## CI

GitHub Actions runs three jobs on every pull request and on `main` (`.github/workflows/ci.yml`): `check` (Linux: ktlint, Detekt, Lint, host tests, dependency rules, Konsist, Kover, a debug build and an unsigned prod release build), `android-device-tests` (emulator) and `ios` (simulator tests and an Xcode build of every scheme). release-please keeps a release PR with the next version and `CHANGELOG.md` from Conventional Commits; Renovate opens dependency updates.

One-time repo setup:

1. **Settings → Secrets and variables → Actions → Variables:** add every key from your `env.properties` (`DEV_`/`QA_`/`PROD_` × `CORE_NETWORK_BASE_URL_STRING`, `CORE_NETWORK_CLIENT_ID_STRING`, `CORE_NETWORK_HTTP_LOG_LEVEL_STRING`, `CORE_OBSERVABILITY_MIN_LOG_SEVERITY_STRING`). They are not secrets: they end up in the app.
2. Install the [Renovate GitHub App](https://github.com/apps/renovate) on the repository.
3. **Settings → Actions → General:** allow GitHub Actions to create and approve pull requests (release-please).
4. **Settings → Branches:** protect `main` and require the `check`, `android-device-tests` and `ios` checks. This is what blocks a merge when a test or lint fails.

## Current layout

* [/androidApp](./androidApp): the Android application.
* [/composeApp](./composeApp/src): the shared Compose Multiplatform app entry (`App()`, iOS `MainViewController`). Built with the `cmp.application` convention plugin.
* [/iosApp](./iosApp/iosApp): the iOS application entry point (Xcode).

### Running the apps

Every build targets one environment: **DEV**, **QA** or **PROD**. A single Gradle property, `buildkonfig.flavor=dev|qa|prod` (default `dev` in `gradle.properties`), selects it for every module and both apps. Each environment installs as its own app (`com.yandey.kmplate.dev` "KMPlate Dev", `com.yandey.kmplate.qa` "KMPlate QA", `com.yandey.kmplate` "KMPlate"), so all three can sit side by side.

| | DEV | QA | PROD |
| --- | --- | --- | --- |
| Android Studio (run widget, folder *Environments*) | `androidApp DEV` | `androidApp QA` | `androidApp PROD` |
| Terminal (build, install, launch) | `./gradlew :androidApp:runDebug -Pbuildkonfig.flavor=dev` | `… =qa` | `… =prod` |
| Xcode ([/iosApp](./iosApp)) | scheme `KMPlate Dev` | scheme `KMPlate QA` | scheme `KMPlate Prod` |

The Build Variants panel only switches debug/release: environments aren't Android flavors (the KMP library modules can't have flavors). Per-environment values (base URL, log levels, …) live in your local, git-ignored `env.properties`. How it all fits together, and how to add an environment: `kmp-build-logic` §Environments.

Other commands:

- Android app APK: `./gradlew :androidApp:assembleDebug -Pbuildkonfig.flavor=qa`
- Quality gate: `./gradlew check` (lint, tests, module dependency rules, architecture tests, coverage floor), auto-format: `./gradlew ktlintFormat`
- Coverage report: `./gradlew :coverage:koverHtmlReport`
- Git hooks: install [Lefthook](https://lefthook.dev) once, then run `lefthook install` in the repo (format + Detekt before a commit, Conventional Commits message check, `./gradlew check` before a push)
- iOS app: open [/iosApp](./iosApp) in Xcode, pick a `KMPlate <Env>` scheme and run.

### Running tests

Use the run button in your IDE's editor gutter, or run tests using Gradle tasks:

- All tests: `./gradlew :composeApp:allTests`
- Android tests: `./gradlew :composeApp:testAndroidHostTest`
- iOS tests: `./gradlew :composeApp:iosSimulatorArm64Test`

---

Learn more about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html)…