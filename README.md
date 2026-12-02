# KMP Mobile Template

A Kotlin Multiplatform template for **Android + iOS** with a shared Compose Multiplatform UI. It aims to be a reusable, scalable and maintainable starting point for new apps: feature-layered modules, Clean Architecture, MVI, offline-first data, Koin and Navigation 3.

> **Status:** foundation in progress. The app modules and build logic are in place; the core and feature modules are not yet. See the [roadmap](docs/ROADMAP.md) for what's done and what's next.

## Documentation

- [Architecture](docs/ARCHITECTURE.md): target module structure, layers, cross-cutting concerns
- [Roadmap](docs/ROADMAP.md): phases and checklists
- [Architecture decisions](docs/adr/README.md)
- [Skills index](.claude/skills/README.md): coding rules for engineers and AI agents (the stack is in `kmp-mobile-app-template`)

## Current layout

* [/androidApp](./androidApp): the Android application.
* [/composeApp](./composeApp/src): the shared Compose Multiplatform app entry (`App()`, iOS `MainViewController`). Built with the `cmp.application` convention plugin.
* [/iosApp](./iosApp/iosApp): the iOS application entry point (Xcode).

### Running the apps

Use the run configurations provided by the run widget in your IDE's toolbar. You can also use these commands and options:

- Android app: `./gradlew :androidApp:assembleDebug` (environment: `-Pbuildkonfig.flavor=dev|qa|prod`)
- Quality gate: `./gradlew check` (lint, tests, module dependency rules, architecture tests, coverage floor), auto-format: `./gradlew ktlintFormat`
- Coverage report: `./gradlew :coverage:koverHtmlReport`
- Git hooks: install [Lefthook](https://lefthook.dev) once, then run `lefthook install` in the repo (format + Detekt before a commit, Conventional Commits message check, `./gradlew check` before a push)
- iOS app: open the [/iosApp](./iosApp) directory in Xcode and run it from there.

### Running tests

Use the run button in your IDE's editor gutter, or run tests using Gradle tasks:

- All tests: `./gradlew :composeApp:allTests`
- Android tests: `./gradlew :composeApp:testAndroidHostTest`
- iOS tests: `./gradlew :composeApp:iosSimulatorArm64Test`

---

Learn more about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html)…