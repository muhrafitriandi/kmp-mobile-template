# 0028. Property-based tests with `kotest-property`

- Status: Proposed
- Date: 2026-12-21
- Decided by: Phase 47 in `docs/ROADMAP.md` (KMP-4701)
- Builds on: the approved stack in `kmp-project-conventions` (Kotest assertions), `kmp-unit-testing` (the break-vector method)

## Context and problem statement

Unit tests here are example-based: a person picks the inputs. The break-vector method in `kmp-unit-testing` makes those picks
adversarial (emoji, overflow, leap days), but it still only checks the inputs someone thought of. Some code has a rule that
holds for *every* input, and an example table can't cover all of them:
- `MoneyFormat`: an amount shown and typed back in is the same amount, for every currency and setting;
- `LocaleFormat`: two different dates never look the same, in any locale;
- the validation rules: `Rules.int()` reads back any `Int`, and never wraps around past it;
- `PagedSearch`: whatever the user types and however slow the server is, only the last query's results land;
- `Outbox`: writes are sent in order, and every write is sent or refused exactly once.

Phase 47 asks for tests that state those rules and check them on random input. That needs a generator library with
shrinking (a failure is reduced to the smallest input that still fails) and a printed seed (the failure can be repeated).

## Considered options

1. **Hand-written loops over `Random`.** No new library, but no shrinking, no edge cases (`Long.MIN_VALUE`, an empty string,
   `NaN`) unless each test adds them, and a failure is a 40-character string nobody can read.
2. **`kotest-property`.** From Kotest, whose assertions the project already uses at the same version. It is multiplatform
   (JVM and iOS), its `checkAll` runs inside `kotlin.test`'s `@Test` with `runTest` (no Kotest runner or spec classes),
   and it shrinks and prints the seed.
3. **Another property library** (jqwik, `kotlinx-fuzz`). jqwik is JVM-only, so it can't run on the iOS simulator. A fuzzer
   finds crashes, not broken rules, and needs its own runner.

## Decision

Option 2. `io.kotest:kotest-property`, version `kotest` in `gradle/libs.versions.toml`, is added to every module's
`commonTest` by `kmp.library`, next to the assertions.

- A property test is named `<Subject>PropertyTest` and sits next to the example test (`MoneyFormatTest`,
  `MoneyFormatPropertyTest`). It is a unit test: no I/O, virtual time only.
- Each test is `@Test fun … = runTest { checkAll(arbs…) { … } }` with the default 1,000 inputs, and each states one rule,
  in its name.
- A property test doesn't replace the example test. When it finds a bug, the fix comes with an example test of the shrunk
  input, so the case is pinned, it reads clearly, and it doesn't depend on the seed.
- Generators describe the input the code really gets. When a property fails on input the code never gets (two hour fields
  in a time pattern), the generator is fixed, not the code.

## Consequences

- Good:
  - The first run found a real bug: `MoneyConfig.of` let the grouping separator equal the decimal separator, so
    `R$ 1,463,64` was typed back as `146`. `of` now drops a grouping separator equal to the decimal one (Kotlin and the
    spec's `moneyConfig`), with a regression test in `MoneyFormatTest`.
  - Rules hold for every currency, locale, query order and server answer, not only the examples.
  - A failure prints the smallest input and a seed.
- Bad:
  - A property test takes longer than an example test (the slowest, `PagedSearchPropertyTest`, takes about 2.5 seconds on the
    host). Keep the generators small: a few locales, short lists.
  - A seed is random on every run, so a property that fails one time in many may pass on CI and fail later. The printed seed
    repeats it; then pin the input with an example test.
  - Another library to upgrade. It shares Kotest's version, so Renovate bumps both together.

## Validation

- `MoneyFormatPropertyTest`, `LocaleFormatPropertyTest` (`core:designsystem`), `RulesPropertyTest`, `OutboxPropertyTest`
  (`core:common`) and `PagedSearchPropertyTest` (`core:presentation`) run in `./gradlew check` on the host, and in
  `allTests` on the iOS simulator.
- `PagedSearchPropertyTest` fails within a few inputs when `PagedSearch` no longer cancels the previous search.
