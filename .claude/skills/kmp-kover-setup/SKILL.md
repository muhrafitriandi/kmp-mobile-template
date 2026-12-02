---
name: kmp-kover-setup
description: |
  Code coverage with Kover in this Kotlin Multiplatform (Android + iOS) template - what is measured (Android host tests only), the single merged 70% line-coverage floor verified by `:coverage:koverVerify` inside `./gradlew check`, per-module reports for monitoring only, the documented exclusions (generated code, device-only Android framework code, test-support modules, composables, Koin modules), how cross-module tests count, and how to add a module to the merged report. Use this skill whenever coverage drops below the floor, a new module is added, a class seems wrongly excluded or uncovered, or someone asks how coverage works here. Trigger on phrases like "Kover", "coverage", "code coverage", "koverVerify", "koverHtmlReport", "coverage report", "coverage floor", "minimum coverage", "exclude from coverage", or "coverage dropped".
---

# Coverage with Kover

Coverage here answers one question: **how much shipped logic do the tests run?** It's one number for the whole app, plus per-module numbers to show where tests are thin. Related skills:
- `kmp-mobile-app-template` §5: which tests each layer needs. Coverage doesn't replace that list.
- `kmp-build-logic`: where the Kover plugins are applied.
- `kmp-unit-testing` / `kmp-integration-testing` / `kmp-ui-testing`: how to write the tests.

## Global enforcement vs per-module reporting

| | Where | Fails the build? |
| --- | --- | --- |
| **Merged report** of every shipped module | `:coverage` (`coverage` convention plugin) | **Yes**: `:coverage:koverVerify` runs in `./gradlew check` and requires **70% line coverage** (`CoverageConfig.MIN_LINE_COVERAGE_PERCENT`) |
| **Per-module report** | every KMP module (`kmp.library` applies Kover) | **No**: for monitoring, to find modules that need tests |

Why one merged floor (owner decision 2026-12-02): in a modular KMP app, a lot of code is tested from another module. For example, `DataError` in `core:common` is exercised by `core:presentation`'s mapper tests. A per-module floor would count that as uncovered and push people to write tests just for the number. The merged report unions every module's test runs, so a class counts as covered when any module's tests run it.

**No double counting:** each class belongs to exactly one module and appears once in the merged report (by class name). Hits from several modules' tests are merged into that one entry; they're never added twice.

`:coverage` is a tiny aggregation-only module, not the root project: a build-logic plugin applied in the root build file lands on the root classpath, and then Gradle refuses every module's `alias(libs.plugins.convention.…)` request for it.

## What is measured

- **Android host tests** (`testAndroidHostTest`): `commonTest` + `androidHostTest`, run on the JVM.
- **Not measured:** iOS (Kover is JVM-only), and device tests (`*UiTest`, `*IntegrationTest`, `androidDeviceTest`). Those still have to pass, they just don't add to the number.

## Exclusions

All exclusions live in one place, `CoverageConfig` (`build-logic/.../model/GradleNames.kt`), and are the same for per-module and merged reports:

| Category | Rule | Why |
| --- | --- | --- |
| Generated code | `*.generated.resources.*`, `*.BuildKonfig`, Room `*_Impl`, `*ComposableSingletons*` | Not written by us |
| Device-only code | `DEVICE_ONLY_CLASSES`: named classes only | androidMain code that calls Android framework APIs at runtime (Keystore, SharedPreferences, `Context`, `ConnectivityManager`, `android.os.Build`). The host JVM's stubbed `android.jar` can't run it, so it's covered by device tests. |
| Test-support modules | packages `core.testing`, `feature.*.testing` | Not shipped. They're also left out of `:coverage`'s module list. |
| Annotated | `@Composable`, `@Preview`, Koin `@Module` | Composables are verified by device UI tests, previews never run, and Koin modules are wiring that the compiler plugin checks |
| Design-system component files | `COMPONENT_FILES`: `core.designsystem.component.*Kt` | Composable lambdas inside a component compile to unannotated methods that only run in device UI tests. The token classes next to them (`ButtonSizeTokens`, `StyleColors`, …) stay measured, covered by `TokensParityTest`. |

Rules for adding an exclusion:
- **Never exclude a whole shipped module.** Exclude only the specific classes that can't run on the host, each with a one-line reason comment.
- androidMain code that only uses JVM APIs (the OkHttp engine, `platformNetworkError`) **stays measured**: it runs on the host.
- commonMain code that's only exercised by device integration tests (e.g. `buildAppDatabase`) **stays measured** and simply shows as uncovered. Prefer a host test if one is possible.
- Adding an exclusion just to get over the floor is not allowed. Write the test instead.

## Commands

| Goal | Command |
| --- | --- |
| Check the floor (also part of `check`) | `./gradlew :coverage:koverVerify` |
| Merged HTML report | `./gradlew :coverage:koverHtmlReport` → `coverage/build/reports/kover/html/index.html` |
| Merged total in the console | `./gradlew :coverage:koverLog` |
| One module's report | `./gradlew :core:network:koverHtmlReport` |
| Every module's total | `./gradlew koverLog` |

## Adding a module

A new shipped KMP module gets Kover automatically from `kmp.library`. Add one line to `coverage/build.gradle.kts` so it counts in the merged report:

```kotlin
dependencies {
    kover(projects.feature.articles.data)
}
```

Test-support modules (`feature:<name>:testing`) are not added.

## When the floor fails

1. Run `./gradlew :coverage:koverHtmlReport` and open the merged report. Sort by missed lines.
2. Use the per-module reports to find the module that dropped.
3. Write the missing tests (`kmp-unit-testing` first: most uncovered logic needs only fakes). Only device-only framework code may be excluded, following the rules above.
4. Raising or lowering the floor is an owner decision. Change `MIN_LINE_COVERAGE_PERCENT` only with their approval.