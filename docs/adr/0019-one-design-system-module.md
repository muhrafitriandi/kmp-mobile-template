# 0019. One design-system module: every shared component in `core:designsystem`

- Status: Accepted (by the owner, 2026-12-13)
- Date: 2026-12-13
- Supersedes: [0014](0014-design-system-scope.md)

## Context and problem statement

ADR 0014 split the design system in two: a foundation kit in `core:designsystem`, and 14 business-specific components (`ReceiptSummary`, `ChatBubble`, `Timeline`, …) in a compiled, optional `core:designsystem-catalog`. Phase 30 built the split (KMP-3002, #119), and the same ticket reversed it after review.

Built, it showed costs that 0014 did not weigh:

- **Two homes for a component.** A developer adding one has to judge "every app needs it" against "business-specific", and 0014's rule for moving between them ("when two features use it") is one more judgment. In a template, every such judgment is repeated by each team that adopts it.
- **Kit internals became public API** so the catalog could share them (`StatusTone.colors`, `ComponentSize.avatarSize`, `Dp.fixedSp`, the step markers), widening the core API that ADR 0018 keeps small.
- **The spec and its parity tests were split by module** (`"module": "kit" | "catalog"`, shared checks moved to `core:testing`).

And its main benefit is smaller than it looked: unused components never reach the shipped app, because R8 (Android) and the Kotlin/Native compiler (iOS) drop code nothing calls. What the 14 cost an app is build and test time and some maintenance.

## Decision

1. **All 59 components stay in `core:designsystem`**, the one module for shared UI. The rule is the one `kmp-compose-components` already states: a component used by two features moves to `core:designsystem` (and into the spec, `scripts/spec.js`); a component used by one feature stays `internal` in that feature.
2. `core:designsystem-catalog` is removed. The 14 components, their strings and tests move back, the helpers 0014 made public are `internal` again, and the spec has no `"module"` field.
3. An app that never uses some components may delete them, with their spec entries, in one change; the parity tests then check the rest.

## Consequences

- Good: one place for a shared component, no rule to apply, nothing to move later.
- Good: the kit's internals are internal again; one spec, one parity test.
- Bad: every app compiles and tests the 14 business components until it deletes them (not shipped: removed by R8 and Kotlin/Native).
