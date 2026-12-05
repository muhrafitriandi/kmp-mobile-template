# 0001. Feature-layered modularization with `:composeApp` + `:androidApp`

- Status: Accepted
- Date: 2026-11-30

## Context and problem statement

The project must stay reusable and scale to many features and contributors, on Android and iOS. The KMP wizard output is a single `:shared` module plus `:androidApp`, which gives no isolation between features or layers. We need a module structure that:

- enforces Clean Architecture boundaries at compile time,
- keeps features independent, so they can be built, tested and removed on their own,
- works with Gradle 9 / AGP 9, which no longer lets `com.android.application` be applied in a Kotlin Multiplatform module.

## Considered options

1. Keep a single shared module and separate layers by package.
2. Feature-first modules, each with `domain` / `data` / `presentation` (+ test-only `testing`), shared `core:*` modules, and app modules `:composeApp` (KMP library) + `:androidApp` (thin shell).
3. Layer-first modules (`:domain`, `:data`, `:presentation` for the whole app).

## Decision

**Option 2.** The module set and dependency matrix are defined in the `kmp-module-structure` skill.

- `:composeApp` is a KMP library. It holds the shared app (`App()`, root navigation, the `@KoinApplication`) and is exported to iOS as the `ComposeApp` framework.
- `:androidApp` holds only the Android application pieces (`Application`, `Activity`, manifest, Android-only Gradle plugins).
- Features never depend on each other. They share through `core:navigation` routes and `domain:*` modules.
- Targets are Android + iOS only.

## Consequences

- Good: boundaries are enforced by the compiler and a dependency-rule check, not by discipline.
- Good: build caching and parallelism improve as features grow, and a feature can be removed by deleting its folder.
- Good: it matches the Gradle 9 / AGP 9 requirements and the convention used across the KMP community.
- Bad: more modules mean more Gradle configuration. This is mitigated by convention plugins (`kmp-build-logic`) and a feature checklist.
- Bad: renaming `:shared` → `:composeApp` touches the iOS project setup (the Xcode build phase and framework name).
