# KMP Mobile Template

A Kotlin Multiplatform template for **Android + iOS** with a shared Compose Multiplatform UI. It aims to be a reusable, scalable and maintainable starting point for new apps: feature-layered modules, Clean Architecture, MVI, offline-first data, Koin and Navigation 3.

> **Status:** foundation in progress. The repo is still close to the KMP wizard output. See the [roadmap](docs/ROADMAP.md) for what's done and what's next.

## Documentation

- [Architecture](docs/ARCHITECTURE.md): target module structure, layers, cross-cutting concerns
- [Roadmap](docs/ROADMAP.md): phases and checklists
- [Architecture decisions](docs/adr/README.md)
- [Skills index](.claude/skills/README.md): coding rules for engineers and AI agents (the stack is in `kmp-mobile-app-template`)

## Current layout

* [/androidApp](./androidApp): the Android application.
* [/shared](./shared/src): shared Compose Multiplatform code (`commonMain`, `androidMain`, `iosMain`). It becomes `:composeApp` in roadmap Phase 2.
* [/iosApp](./iosApp/iosApp): the iOS application entry point (Xcode).

### Running the apps

Use the run configurations provided by the run widget in your IDE's toolbar. You can also use these commands and options:

- Android app: `./gradlew :androidApp:assembleDebug`
- iOS app: open the [/iosApp](./iosApp) directory in Xcode and run it from there.

### Running tests

Use the run button in your IDE's editor gutter, or run tests using Gradle tasks:

- Android tests: `./gradlew :shared:testAndroidHostTest`
- iOS tests: `./gradlew :shared:iosSimulatorArm64Test`

---

Learn more about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html)…