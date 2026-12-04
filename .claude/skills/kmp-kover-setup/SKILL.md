---
name: kmp-kover-setup
description: |
  Code coverage with Kover in this Kotlin Multiplatform (Android + iOS) template - what is measured (Android host tests only), the single merged 70% line-coverage floor verified by `:coverage:koverVerify` inside `./gradlew check`, per-module reports for monitoring only, the documented exclusions in CoverageConfig (generated code, DEVICE_ONLY_CLASSES, test-support modules, composables, previews, Koin modules, design-system component files), how cross-module tests count, and how to add a module to the merged report. Use this skill whenever coverage drops below the floor, a new module is added, a class seems wrongly excluded or uncovered, or someone asks how coverage works here. Trigger on phrases like "Kover", "coverage", "code coverage", "JaCoCo", "koverVerify", "koverHtmlReport", "koverLog", "coverage report", "coverage floor", "minimum coverage", "per-module coverage floor", "exclude from coverage", "CoverageConfig", "DEVICE_ONLY_CLASSES", "coverage of iOS", or "coverage dropped".
---

# Coverage with Kover

Coverage here answers one question: **how much shipped logic do the tests run?** It's one number for the whole app, plus per-module numbers that show where tests are thin. It measures the Android host tests of every shipped KMP module. The setup lives in `build-logic` (`CoverageConfig` in `model/GradleNames.kt`, `Coverage.kt`, the `coverage` convention plugin) and in `coverage/build.gradle.kts`.

> For which tests each layer needs (coverage doesn't replace that list), see **kmp-mobile-app-template** [Testing requirements](../kmp-mobile-app-template/SKILL.md#5-testing-requirements); for where the Kover plugins are applied, **kmp-build-logic**; for how to write the tests, **kmp-unit-testing**, **kmp-integration-testing** and **kmp-ui-testing**; for which modules are shipped, **kmp-module-structure**.

Rules in this skill carry a level, so you know which ones are negotiable:

| Tag | Meaning |
|---|---|
| **[Kover]** | How Kover works: true in any Kover setup |
| **[KMP]** | What changes because the code also runs on iOS and on Android devices |
| **[Project]** | A mandatory rule of this template, enforced by `:coverage:koverVerify` in `./gradlew check` and by `CoverageConfig` being the only place exclusions live, otherwise checked in review |

This skill applies to the template and to every project created from it (`docs/NEW_PROJECT.md`). How to read its examples:
- **`(live code)`** marks `CoverageConfig` and `coverage/build.gradle.kts`, which every project keeps; `<base package>` stands for your project's root package.
- The `kover(projects.feature.articles.*)` lines belong to the template's reference feature (`articles`); a new project replaces them with its own features.

Versions the template had when this skill was last checked: Kover 0.9.11. Your project's `gradle/libs.versions.toml` is authoritative; never trust a version number from this text.

---

## Principles

- **[Project] One merged floor; per-module numbers are for monitoring only** ([Global enforcement vs per-module reporting](#global-enforcement-vs-per-module-reporting)).
- **[Kover] Only Android host tests count** ([What is measured](#what-is-measured)).
- **[Project] Exclude only what can't run on the host,** never to reach the floor ([Exclusions](#exclusions)).
- **[Project] Changing the floor is an owner decision** ([When the floor fails](#when-the-floor-fails)).

---

## Global enforcement vs per-module reporting

| | Where | Fails the build? |
| --- | --- | --- |
| **Merged report** of every shipped module | `:coverage` (`coverage` convention plugin) | **Yes**: `:coverage:koverVerify` runs in `./gradlew check` and requires **70% line coverage** (`CoverageConfig.MIN_LINE_COVERAGE_PERCENT`) |
| **Per-module report** | every KMP module (`kmp.library` applies Kover) | **No**: for monitoring, to find modules that need tests |

- **[Project] Why one merged floor** (owner decision 2026-12-02): in a modular KMP app, a lot of code is tested from another module. For example, `DataError` in `core:common` is exercised by `core:presentation`'s mapper tests. A per-module floor would count that as uncovered and push people to write tests just for the number. The merged report unions every module's test runs, so a class counts as covered when any module's tests run it.
- **[Kover] No double counting:** each class belongs to exactly one module and appears once in the merged report (by class name). Hits from several modules' tests are merged into that one entry; they're never added twice.
- **[Project]** `:coverage` is a tiny aggregation-only module, not the root project: a build-logic plugin applied in the root build file lands on the root classpath, and then Gradle refuses every module's `alias(libs.plugins.convention.…)` request for it.

---

## What is measured

- **[Kover]** **Android host tests** (`testAndroidHostTest`): `commonTest` + `androidHostTest`, run on the JVM.
- **[KMP] Not measured:** iOS (Kover is JVM-only), and device tests (`*UiTest`, `*IntegrationTest`, `androidDeviceTest`). Those still have to pass; they just don't add to the number.

---

## Exclusions

**[Project]** All exclusions live in one place, `CoverageConfig` (`build-logic/.../model/GradleNames.kt`), and are the same for per-module and merged reports:

| Category | Rule | Why |
| --- | --- | --- |
| Generated code | `GENERATED_CLASSES`: `*.generated.resources.*`, `*.BuildKonfig`, Room `*_Impl` / `*_Impl$*`, `*ComposableSingletons*` | Not written by us |
| Device-only code | `DEVICE_ONLY_CLASSES`: named classes only | androidMain code that calls Android framework APIs at runtime (Keystore, SharedPreferences, `Context`, `ConnectivityManager`, `android.os.Build`). The host JVM's stubbed `android.jar` can't run it, so it's covered by device tests. |
| Test-support modules | `TEST_SUPPORT_PACKAGES`: `core.testing`, `feature.*.testing` | Not shipped. They're also left out of `:coverage`'s module list. |
| Annotated | `EXCLUDED_ANNOTATIONS`: `@Composable`, `@Preview`, Koin `@Module` | Composables are verified by device UI tests, previews never run, and Koin modules are wiring that the compiler plugin checks |
| Design-system component files | `COMPONENT_FILES`: `core.designsystem.component.*Kt` (and `*Kt$*`) | Composable lambdas inside a component compile to unannotated methods that only run in device UI tests. The token classes next to them (`ButtonSizeTokens`, `StyleColors`, …) stay measured, covered by `TokensParityTest`. |

```kotlin
// build-logic — model/GradleNames.kt, CoverageConfig (live code, abridged: the other lists)
val DEVICE_ONLY_CLASSES = listOf(
    // Android Keystore + SharedPreferences: SecureStoreTest on a device.
    "<base package>.core.security.KeystoreCipher*",
    "<base package>.core.security.KeystoreConfig",
    "<base package>.core.security.SecureStoreImpl*",
    // ConnectivityManager callbacks.
    "<base package>.core.network.connectivity.ConnectivityObserverImpl*",
    // android.os.Build fields are null on the host.
    "<base package>.core.network.header.PlatformInfo_androidKt",
    // Context-based paths and bindings.
    "<base package>.core.network.di.PlatformNetworkBindings_androidKt",
    "<base package>.core.database.DatabaseBuilder_androidKt",
    "<base package>.core.datastore.DataStorePath_androidKt",
)
```

Rules for adding an exclusion:
- **[Project] Never exclude a whole shipped module.** Exclude only the specific classes that can't run on the host, each with a one-line reason comment, as above.
- **[Kover]** androidMain code that only uses JVM APIs (the OkHttp engine, `platformNetworkError`) **stays measured**: it runs on the host.
- **[Project]** commonMain code that's only exercised by device integration tests (e.g. `buildAppDatabase`) **stays measured** and simply shows as uncovered. Prefer a host test if one is possible.
- **[Project]** Adding an exclusion just to get over the floor is not allowed. Write the test instead.

---

## Commands

| Goal | Command |
| --- | --- |
| Check the floor (also part of `check`) | `./gradlew :coverage:koverVerify` |
| Merged HTML report | `./gradlew :coverage:koverHtmlReport` → `coverage/build/reports/kover/html/index.html` |
| Merged total in the console | `./gradlew :coverage:koverLog` |
| One module's report | `./gradlew :core:network:koverHtmlReport` |
| Every module's total | `./gradlew koverLog` |

---

## Adding a module

**[Project]** A new shipped KMP module gets Kover automatically from `kmp.library`. Add one line to `coverage/build.gradle.kts` so it counts in the merged report:

```kotlin
// coverage/build.gradle.kts (live code, abridged: one line per shipped module, :composeApp included)
dependencies {
    kover(projects.feature.articles.data)
}
```

- **[Project]** Every shipped module is listed, including `:composeApp` and every `core:*` module. Test-support modules (`core:testing`, `feature:<name>:testing`) are not added.

---

## When the floor fails

1. Run `./gradlew :coverage:koverHtmlReport` and open the merged report. Sort by missed lines.
2. Use the per-module reports to find the module that dropped.
3. Write the missing tests (**kmp-unit-testing** first: most uncovered logic needs only fakes). Only device-only framework code may be excluded, following the rules above.
4. **[Project]** Raising or lowering the floor is an owner decision. Change `MIN_LINE_COVERAGE_PERCENT` only with their approval.

---

## Coming from another style

| Elsewhere | Here |
| --- | --- |
| JaCoCo | Kover, applied by `kmp.library` and `coverage` |
| A coverage floor per module | One merged floor in `:coverage` ([Global enforcement vs per-module reporting](#global-enforcement-vs-per-module-reporting)) |
| `koverVerify` configured in every module | Only `:coverage:koverVerify`, inside `check` |
| Kover applied in the root build file | The `:coverage` module (root classpath problem) |
| Excluding a whole module or package to pass | Named device-only classes only, each with a reason ([Exclusions](#exclusions)) |
| Counting iOS or device tests | Host tests only ([What is measured](#what-is-measured)) |
| Exclusion annotations sprinkled over the code | All rules in `CoverageConfig` |

---

## Naming

| Thing | Pattern | Example |
| --- | --- | --- |
| Exclusion list | `CoverageConfig.<CATEGORY>` | `DEVICE_ONLY_CLASSES` |
| androidMain top-level file class | `<File>_androidKt` | `DatabaseBuilder_androidKt` |
| Design-system component file class | `<Component>Kt` | `PillButtonKt` |

---

## Checklist: adding a module or an exclusion

- [ ] A new shipped module has a `kover(projects.…)` line in `coverage/build.gradle.kts`; a test-support module doesn't ([Adding a module](#adding-a-module)).
- [ ] Any new exclusion is a named class in `CoverageConfig` with a one-line reason, and truly can't run on the host ([Exclusions](#exclusions)).
- [ ] No exclusion was added to get over the floor; missing tests were written instead.
- [ ] `./gradlew check` passes (`:coverage:koverVerify`).
