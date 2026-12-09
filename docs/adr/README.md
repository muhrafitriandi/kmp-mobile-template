# Architecture Decision Records

Decisions that shape this project, written in the [MADR](https://adr.github.io/madr/) format.

| # | Title | Status |
| --- | --- | --- |
| [0001](0001-feature-layered-modularization.md) | Feature-layered modularization with `:composeApp` + `:androidApp` | Accepted |
| [0002](0002-single-source-of-truth-for-stack-and-conventions.md) | Single source of truth for stack and conventions | Accepted |
| [0003](0003-result-type-and-implementation-naming.md) | `Result` type and `…Impl` implementation naming | Accepted |
| [0004](0004-network-config-and-storage-patterns.md) | Network, configuration, storage and UI patterns | Accepted |
| [0005](0005-koin-annotations-including-networking.md) | Koin annotations stay, including for networking | Accepted |
| [0006](0006-android-only-libraries-in-the-android-shell.md) | Android-only libraries in the Android shell | Accepted |
| [0007](0007-android-test-libraries-in-test-code.md) | Android-only test libraries in test code | Proposed |
| [0008](0008-flaky-tests-retry-on-ci-and-quarantine.md) | Flaky tests: one retry on CI, quarantine with an issue | Proposed |
| [0009](0009-koin-compiler-plugin-on-an-unverified-kotlin-patch.md) | Koin compiler plugin on an unverified Kotlin patch release | Proposed |

## Writing an ADR

1. Copy the structure of an existing ADR into `NNNN-short-title.md`, using the next number.
2. Status starts as `Proposed`. Change it to `Accepted` once approved, or to `Superseded by NNNN` later.
3. Never edit an accepted decision. Write a new ADR that supersedes it.
4. Add it to the table above.

An ADR is required to add a library that isn't in the approved stack, to make an exception to a module dependency rule, or to disable a quality gate.
