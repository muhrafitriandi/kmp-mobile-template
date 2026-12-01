# Architecture Decision Records

Decisions that shape this template, written in the [MADR](https://adr.github.io/madr/) format.

| # | Title | Status |
| --- | --- | --- |
| [0001](0001-feature-layered-modularization.md) | Feature-layered modularization with `:composeApp` + `:androidApp` | Proposed |
| [0002](0002-single-source-of-truth-for-stack-and-conventions.md) | Single source of truth for stack and conventions | Proposed |
| [0003](0003-result-type-and-implementation-naming.md) | `Result` type and `…Impl` implementation naming | Proposed |
| [0004](0004-patterns-adopted-from-advanced-multi-modular-architecture.md) | Patterns adopted from the AdvancedMultiModularArchitecture project | Proposed |

## Writing an ADR

1. Copy the structure of an existing ADR into `NNNN-short-title.md`, using the next number.
2. Status starts as `Proposed`. Change it to `Accepted` once approved, or to `Superseded by NNNN` later.
3. Never edit an accepted decision. Write a new ADR that supersedes it.
4. Add it to the table above.

An ADR is required to add a library that isn't in the approved stack, to make an exception to a module dependency rule, or to disable a quality gate.
