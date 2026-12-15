# 0021. `core:background` may use `core:observability` and `core:datastore`

- Status: Proposed
- Date: 2026-12-15
- Builds on: [ADR 0017](0017-background-work.md) (background work)

## Context and problem statement

A core module may depend only on `core:common` (`kmp-module-structure`). That keeps the cores independent: `core:network` keeps its own log tag, and `core:security` doesn't report to `CrashReporter` yet.

The background-work design that the owner approved ([docs/plans/background-work-foundation.md](../plans/background-work-foundation.md) §3) gives `core:background` two more dependencies:
- `core:observability`: the runner logs every run under `LogTags.BACKGROUND` and reports unexpected exceptions with `CrashReporter.recordException`. A worker is a process boundary: an exception there must reach the crash reporter instead of crashing the background process unseen.
- `core:datastore`: the iOS task queue is a typed JSON store with atomic replaces (`KeyValueStore`), which `core:datastore` already provides and tests.

ADR 0017 records the module and its callers, but not these two edges, and the dependency check rejects them.

## Decision

1. `core:background` may depend on `core:common`, `core:observability` and `core:datastore` (`CoreModules.FOR_BACKGROUND` in build-logic). It may use no other core, and no other core gains anything.
2. `DependencyRulesTest` checks both sides: the three edges allowed, `core:network` / `core:database` / `core:presentation` / `core:security` refused, and `core:network` still refused `core:observability`.

## Considered alternatives

- **A port in `core:background`** (its own reporter interface, bound to `CrashReporter` in `:composeApp`) and the iOS queue written with kotlinx-io. This keeps the rule without exceptions, but adds an interface and an adapter that only forward calls, and a second hand-written atomic file store next to `core:datastore`.
- **Moving `CrashReporter` and `LogTags` into `core:common`.** This would put the logging setup into the module that must stay free of platform libraries.

## Consequences

- Good: the runner reports bugs the same way as the rest of the app, and the iOS queue reuses a tested store.
- Bad: one exception to "core depends on `core:common` only", fenced in build-logic and its test. A second exception needs its own ADR.
