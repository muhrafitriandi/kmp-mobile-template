# 0040. `core:platform` may use `core:datastore`

- Status: Proposed
- Date: 2026-12-26
- Builds on: [ADR 0021](0021-core-background-dependencies.md) (the first such exception), [ADR 0039](0039-app-language.md) (the app's language)

## Context and problem statement

A core module may depend only on `core:common`, and each exception needs its own ADR. On Android 8 to 12 the app itself has to keep the language the user picked, and `LanguageSetting` is in `core:platform`.

It first used `SharedPreferences`, because an activity asked for the language before anything could wait. Now the app gives an activity its language after it is created, so the file can be read in the background like every other one.

## Considered options

1. **`SharedPreferences` in `core:platform`.** No new dependency, but a second way to store a setting, and a read on the main thread at every start.
2. **`core:platform` depends on `core:datastore`.**
3. **A storage interface in `core:platform`, bound in `:composeApp`.** Keeps the rule, but adds an interface and an adapter that only forward calls.

## Decision

Option 2, in `androidMain` only. `core:platform` may depend on `core:common` and `core:datastore` (`CoreModules.FOR_PLATFORM` in build-logic) and no other core. `DependencyRulesTest` checks both sides.

## Consequences

- Good: every setting the app keeps is a `KeyValueStore`, and nothing reads a file on the main thread.
- Bad: a second exception to "a core depends on `core:common` only".
