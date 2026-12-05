# 0002. Single source of truth for stack and conventions

- Status: Accepted
- Date: 2026-11-30

## Context and problem statement

The project's AI-agent skills grew from several sources and contradicted each other:
- **Errors:** `Result` vs `Outcome` (settled on `Result` in [ADR 0003](0003-result-type-and-implementation-naming.md)).
- **Presentation naming:** `Action`/`Event` vs `UiEvent`/`UiEffect`, and `Root` vs `Entry`.
- **Koin:** DSL vs annotations.
- **Navigation:** type-safe Navigation Compose vs Navigation 3.
- **Test assertions:** AssertK vs Kotest.
- **Module names:** `app/shared` vs `:composeApp`.

Nineteen skills were Android-only, and eleven of them duplicated a KMP counterpart. An agent or a new contributor could not tell which rule applied.

## Decision

- **`kmp-project-conventions` is the single source of truth** for the approved tech stack, golden rules, the feature checklist, naming and the definition of done. Where skills disagree, it wins.
- Each other topic has **exactly one owner skill**, listed in `.claude/skills/README.md`. Other skills link to the owner instead of restating it, and none of them lists the stack.
- **Only Kotlin Multiplatform skills and libraries** are kept. Android-only and iOS-only skills were removed, and platform APIs are allowed only behind `commonMain` interfaces.
- The stack is limited to the **foundation**. Product capabilities are added one at a time, each with its own ADR.
- App module naming follows `kmp-module-structure`: `:androidApp` + `:composeApp`.

## Consequences

- Good: one answer per question. Agents and people get consistent guidance.
- Good: smaller skills that are easier to keep current.
- Bad: library versions and API details in the skills can drift from the code. Each skill has a "Versions in use when this skill was last checked" line, and `scripts/check-skills.mjs` checks every live-code excerpt against the sources.
