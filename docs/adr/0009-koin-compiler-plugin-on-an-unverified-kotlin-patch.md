# 0009. Koin compiler plugin on an unverified Kotlin patch release

- Status: Proposed; decision 1 superseded by [ADR 0025](0025-koin-module-classes-and-class-bindings.md) (the plugin is 1.2.4, checked by the runtime graph test)
- Date: 2026-12-09

## Context and problem statement

The build uses Kotlin 2.4.21 and the Koin compiler plugin 1.2.3. Every Kotlin compilation prints:

> w: Koin compiler plugin: Kotlin 2.4.21 is newer than the newest verified version (2.4.20) — proceeding with the 2.4.20 adapter.

A Kotlin version counts as "verified" for the plugin only when its authors have checked that exact version with their ABI check. An unverified version gets a warning, and the build goes on with the closest adapter. It is never blocked. The project does not compile with `allWarningsAsErrors`, so the warning does not fail the build. It does add noise to every build log, and it could hide a real incompatibility.

The options on 2026-12-09:

| Option | Verdict |
| --- | --- |
| Koin compiler plugin 1.2.4 (stable, [release](https://github.com/InsertKoinIO/koin-compiler-plugin/releases/tag/1.2.4)) | Does not help. Its verified list still ends at 2.4.20. It also changes compile-safety rules (`KOIN-D001` for unregistered top-level functions, new warnings `KOIN-W016`/`W017`), which needs its own review |
| Koin compiler plugin 1.3.0-Beta1 ([releases](https://github.com/InsertKoinIO/koin-compiler-plugin/releases)) | Verifies 2.4.21, but it is a beta. The approved stack uses stable releases only |
| Kotlin back to 2.4.20 | Gives up a Kotlin bug-fix release to silence a warning. The whole toolchain (KSP, Compose compiler) moves with Kotlin |
| Accept the warning until a stable plugin verifies the Kotlin in use | Chosen |

## Decision

1. Keep Kotlin 2.4.21 and the Koin compiler plugin 1.2.3. The warning is accepted, and this ADR is its record.
2. The plugin's adapter is checked by what already runs on every PR: the compile-time-checked Koin graph, `KoinGraphTest`, and the host, Android device and iOS simulator test suites. A real incompatibility shows up there as a failure, not as a warning.
3. **Upgrade trigger:** the first stable plugin release whose verified list includes the Kotlin version in use (expected: 1.3.0). Renovate's "Kotlin toolchain" group already raises Kotlin and the plugin together. That upgrade PR reviews the rule changes from 1.2.4 onwards, and changes this ADR's status to "Superseded".
4. **Rule from now on:** a Kotlin upgrade that leaves the plugin unverified is allowed only with a green full test run. The PR names the warning in its description.

## Consequences

- Good: no beta in the build, and no Kotlin downgrade.
- Good: the decision and the way out are written down, so nobody has to re-investigate the warning.
- Bad: the warning stays in build logs until the upgrade.
