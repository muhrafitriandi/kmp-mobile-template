# 0018. Public API surface: documented API in core, `internal` by default in features

- Status: Accepted (by the owner, 2026-12-09); amended by the owner on 2026-12-13: no explicit-API mode (see [Amendment](#amendment-2026-12-13-no-explicit-api-mode)); amended by [ADR 0025](0025-one-app-koin-module.md): features have no Koin `@Module` class, and the public exception is now a binding function in the module's `di` package
- Date: 2026-12-09

## Context and problem statement

In `core`, a declaration is public unless someone remembered `internal`. Helpers that are implementation details are public today: `toNetworkError()`, `envelopeErrorOrNull()`, `ApiErrorCodes`, `createOkHttpEngine` (review X-7). Everything public in a core module is something every feature may start to depend on, and something Dokka documents. Features mostly use `internal` already (data sources, mappers, screens), but nothing checks it.

## Decision

1. **`core:*`: ~~Kotlin explicit-API mode, strict~~ every public declaration is intended and documented** (amended 2026-12-13).
   - ~~Every public declaration needs an explicit visibility and type, and a KDoc.~~ Every public declaration needs a KDoc. Implementation details are `internal`; `public`, Kotlin's default, is never written.
   - ~~It is enabled by the library convention plugin for `core` modules.~~ The KDoc rule applies to the shipped `core` modules. `core:testing` is excluded, because it is test-only.
   - Undocumented public API in `core` fails `check` (Detekt) and is reported by Dokka. The first text said "Dokka fails"; see [Implementation](#implementation-phase-31-kmp-3101) for why Detekt is the gate.

   This is enabled in Phase 31, after Phases 26–30 have changed the core APIs.
2. **Features: `internal` by default**, enforced by Konsist. Public is allowed only for:
   - what other modules must see: the Koin `@Module` class, `<feature>Entries`, deep-link parsers, the `testing` module's fakes and builders, and everything in `domain` (presentation and data use it);
   - ~~ViewModels, for now: they are public today. Phase 31 tries `internal` ViewModels with the Koin compiler plugin and its generated code, and tightens the rule if that works.~~ It worked (KMP-3102): ViewModels are `internal`, and so are their contracts and forms.

   Data sources, DTOs, mappers, repository implementations, ViewModels, contracts, forms, screens and UI models are `internal`.
3. **Inline functions** in core that must reach internals (`safeApiCall`, `safeDbCall`) keep using `@PublishedApi internal`, which is already the pattern.

## Implementation (Phase 31, KMP-3101)

- ~~`KotlinMultiplatform.kt` turns on `explicitApi()` for every module where `ModuleKind.isShippedCore` is true: each `core:*` but `core:testing`.~~ Removed by the amendment.
- The KDoc requirement is enforced by Detekt, in `check`: `config/detekt/detekt-core.yml` (`UndocumentedPublicClass`, `UndocumentedPublicFunction`, `UndocumentedPublicProperty`; enum entries excepted) is added for those modules only.
- Dokka reports undocumented public API in those modules (`reportUndocumented`) but doesn't fail on it. Its `failOnWarning` also fails when an external package list (kotlinlang.org, developer.android.com) can't be downloaded, which would make the docs task depend on those sites. Detekt catches the same gap first. `./gradlew :documentation:dokkaGenerate` reported no undocumented `core` declaration when this was set up.
- Implementation details named in the context became `internal`: `createOkHttpEngine` and `createPlatformEngine`, and `@PublishedApi internal` for what the public inline `safeApiCall` / `safeRawApiCall` reach (`envelopeErrorOrNull`, `toNetworkError`, `platformNetworkError`, `ApiErrorCodes`).
- The scaffold scripts write a KDoc where they generate public code in a core module (routes, the shell route, the placeholder entity, a new core module's Koin class).

## Implementation (Phase 31, KMP-3102)

- The feature presentation modules are `internal` but for the Koin `@Module` class, `<feature>Entries` and `<feature>DeepLinks`. `@KoinViewModel internal class` works with the Koin compiler plugin: the generated bindings live in the same module. Android, iOS and the host, device and simulator test compilations all build.
- Konsist (`PublicApiTest`, in `check`):
  - `features_areInternalByDefault`: a top-level declaration in a feature's `data` or `presentation` module is public only if it is a Koin `@Module` class, an `…Entries` function or a `…DeepLinks` parser. `domain` and `testing` are public by design.
  - `publicApi_neverTakesOrReturnsACollectionOfAny`: no effectively public function, property or constructor parameter has a `List`, `Map`, `Set`, `Array`, `Sequence` or `Flow` of `Any`. The one exception is `UiText`'s format arguments, because Compose's `stringResource` takes `vararg Any`.
- `new-feature.sh` and `new-screen.sh` generate `internal` contracts, ViewModels, forms and UI models.

## Consequences

- Good: each public declaration in `core` is a decision with documentation. The API a feature can use is the API that was meant to be used.
- Good: Konsist keeps feature internals from leaking into other modules.
- ~~Bad: explicit API adds `public` keywords across core, a one-time mechanical change in Phase 31.~~

## Amendment (2026-12-13): no explicit-API mode

The owner reviewed the result of KMP-3101: explicit-API mode put `public` on about 800 declarations, a keyword that only restates Kotlin's default and makes the code harder to read. Its benefit is a library's: `core` is never published as a binary; it is used only inside this build.

- Explicit-API mode is off. A visibility modifier is written only when it does something: `internal`, `private` or `protected` to narrow, `@PublishedApi internal` for what a inline function reaches.
- A `public` that changes nothing fails `check`: Konsist (`CodingRulesTest.visibilityModifiers_onlyNarrow_neverARedundantPublic`, every app source set) and Detekt's `RedundantVisibilityModifier` (class members, build-logic included).
- What still makes each public `core` declaration a decision: the KDoc rule above, `DeadCodeTest` (a public `core` declaration must be used or tested, Phase 31) and review. What is no longer checked: an explicit return type on public API.
- The `internal` and `@PublishedApi internal` changes of KMP-3101 stay: they narrow what features can reach.
