# 0018. Public API surface: explicit API in core, `internal` by default in features

- Status: Accepted (by the owner, 2026-12-09)
- Date: 2026-12-09

## Context and problem statement

In `core`, a declaration is public unless someone remembered `internal`. Helpers that are implementation details are public today: `toNetworkError()`, `envelopeErrorOrNull()`, `ApiErrorCodes`, `createOkHttpEngine` (review X-7). Everything public in a core module is something every feature may start to depend on, and something Dokka documents. Features mostly use `internal` already (data sources, mappers, screens), but nothing checks it.

## Decision

1. **`core:*`: Kotlin explicit-API mode, strict.**
   - Every public declaration needs an explicit visibility and type, and a KDoc.
   - It is enabled by the library convention plugin for `core` modules. `core:testing` is excluded, because it is test-only.
   - Dokka fails on undocumented public API in `core`.

   This is enabled in Phase 31, after Phases 26–30 have changed the core APIs.
2. **Features: `internal` by default**, enforced by Konsist. Public is allowed only for:
   - what other modules must see: the Koin `@Module` class, `<feature>Entries`, deep-link parsers, the `testing` module's fakes and builders, and everything in `domain` (presentation and data use it);
   - ViewModels, for now: they are public today. Phase 31 tries `internal` ViewModels with the Koin compiler plugin and its generated code, and tightens the rule if that works.

   Data sources, DTOs, mappers, repository implementations, screens and UI models are `internal`.
3. **Inline functions** in core that must reach internals (`safeApiCall`, `safeDbCall`) keep using `@PublishedApi internal`, which is already the pattern.

## Consequences

- Good: each public declaration in `core` is a decision with documentation. The API a feature can use is the API that was meant to be used.
- Good: Konsist keeps feature internals from leaking into other modules.
- Bad: explicit API adds `public` keywords across core, a one-time mechanical change in Phase 31.
