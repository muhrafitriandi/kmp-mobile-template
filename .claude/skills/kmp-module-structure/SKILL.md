---
name: kmp-module-structure
description: |
  Gradle module layout and module dependency rules for this Kotlin Multiplatform (Android + iOS) template - the :androidApp / :composeApp split, the core:* modules, feature:<name>:{domain,data,presentation,testing}, shared domain:/data: modules, the allowed-dependency matrix, and deciding where new code or a new module belongs. Use this skill whenever adding a module, creating a feature's modules, deciding "where does X live", adding a project(...) dependency, splitting or merging modules, or reviewing a dependency-rule violation. Trigger on phrases like "add a module", "create a feature", "new core module", "where does X live", "how should I structure", "project structure", "module dependency", "composeApp", "androidApp", "dependency rule", or "can module A depend on B".
---

# KMP Module Structure

Owns **which Gradle modules exist and who may depend on whom**. Related skills:
- `kmp-clean-architecture`: what goes *inside* each layer
- `kmp-build-logic`: how modules are built (convention plugins, catalog)
- `kmp-mobile-app-template`: approved stack and feature checklist

Root package: `com.yandey.kmplate`. A module's package mirrors its path, so `:feature:articles:data` uses `com.yandey.kmplate.feature.articles.data`.

---

## Module map

```text
:androidApp                    thin Android shell: Application (starts Koin with androidContext), MainActivity, manifest, launcher resources
:composeApp                    shared KMP app (library, not application): @KoinApplication, App() (theme + NavigationHost with the start key), iOS MainViewController
iosApp/                        Xcode project; calls the :composeApp framework (not a Gradle module)

:core:common                   Result, Error, DataError, validation rules, AppDispatchers, Clock binding, small pure helpers
:core:network                  HttpClient factory, BaseResponse envelope, safeApiCall, CommonHeaders + HeaderProviders, ConnectivityObserver, NetworkConfig (BuildKonfig), optional pinning
:core:database                 AppDatabase, every entity and DAO (one package per feature), migrations, safeDbCall
:core:datastore                typed DataStore factory, JsonDataStoreSerializer, safeDataStoreCall (one file per concern)
:core:security                 SecureStore (Keychain / Keystore) behind a common interface
:core:observability            Kermit logger setup, CrashReporter / Analytics interfaces (no vendor SDKs yet)
:core:navigation               NavRoute, every route (one sealed group per feature), Navigator, NavigationHost (back stack, restoration)
:core:presentation             MviViewModel, ObserveEffects, UiText, FormField, DataError.toMessage(), shared strings
:core:designsystem             AppTheme (ThemeMode, dynamic color), tokens, components from the spec in docs/design-system (incl. LoadingOverlay), icons
:core:testing                  TestAppDispatchers, TestClock, TestServer (MockEngine), in-memory Room builder (test source sets only)

:feature:<name>:domain         models, repository interfaces, use cases, <Name>Error (pure Kotlin)
:feature:<name>:data           repository implementations, remote/local data sources, DTOs, mappers
:feature:<name>:presentation   screens, ViewModels, UI models, nav entries, strings
:feature:<name>:testing        fakes + builders for the feature's domain contracts (test source sets only)

:domain:<name>, :data:<name>   shared business domain used by 2+ features (created only when needed)
:build-logic                   included build with the convention plugins
:architecture-test             Konsist rules over every source file (JVM, test only)
:coverage                      merged Kover report + the coverage floor
:documentation                 Dokka site of every shipped library + the generated module graph in docs/ARCHITECTURE.md
```

The real graph (main dependencies only) is generated into `docs/ARCHITECTURE.md` by `./gradlew generateModuleGraph`, and `check` fails when it's out of date.

### Why `:composeApp` + `:androidApp`
AGP 9 doesn't allow `com.android.application` inside a Kotlin Multiplatform module. So the shared app code goes in `:composeApp`, a KMP library, and `:androidApp` is a thin application module that depends on it. iOS consumes `:composeApp` as a framework. See [ADR 0001](../../../docs/adr/0001-feature-layered-modularization.md).

---

## Allowed dependencies

| Module | May depend on | Must never depend on |
| --- | --- | --- |
| `feature:x:domain` | `core:common`, shared `domain:*` | any data or presentation module, Ktor, Room, DataStore, Compose, Android/iOS APIs |
| `feature:x:data` | `feature:x:domain`, shared `domain:*`/`data:*`, `core:common`, `core:network`, `core:database`, `core:datastore`, `core:security`, `core:observability` | any presentation module, other features' `data`, Compose |
| `feature:x:presentation` | `feature:x:domain`, shared `domain:*`, `core:common`, `core:navigation`, `core:presentation`, `core:designsystem`, `core:observability` | any `data` module, `core:network`, `core:database`, `core:datastore`, other features' modules |
| `feature:x:testing` | `feature:x:domain`, `core:common` | anything else; only test source sets may depend on it |
| `domain:x` | `core:common`, other shared `domain:*` | everything else |
| `data:x` | `domain:x`, the same `core:*` set as `feature:x:data` | presentation, features |
| `core:*` | `core:common`; UI cores (`navigation`, `presentation`, `designsystem`) may use each other and `core:designsystem` | feature, `domain:*`, `data:*` modules |
| `core:testing` | `core:common`, `core:network`, `core:database` (its MockEngine and Room helpers; owner decision 2026-12-02) | production code: only test source sets may depend on it |
| `:composeApp` | everything: every feature's `domain`, `data` and `presentation`, plus the cores it wires | `:androidApp` |
| `:androidApp` | `:composeApp` (and Android-only libraries) | features or cores directly |

Every module may use `core:common`. **Features never depend on each other.** A feature reaches another feature's screens only through the routes in `core:navigation`, and shares business logic only through a shared `domain:*` module.

These rules are enforced by the build: every module's `checkModuleDependencies` task (in `./gradlew check`, added by `kmp.library` and `android.application`) reads its own `project(...)` dependencies and fails on any pair this matrix forbids, listing all of them at once. A module path that fits none of the shapes above also fails. The matrix lives in code in `build-logic/.../dependency/DependencyRules.kt` (unit-tested in `DependencyRulesTest`): change the table here and the code together. An exception needs an ADR.

Konsist tests in `:architecture-test` add what a module dependency can't express: framework imports in `domain`, `internal` network models, packages that mirror the module path.

---

## Where does X live?

| You're adding… | Put it in |
| --- | --- |
| Something only one feature uses | that feature's modules (the layer comes from `kmp-clean-architecture`) |
| A domain model or rule needed by 2+ features | a new `:domain:<name>` (plus `:data:<name>` if it needs storage) |
| A Room entity or DAO | `core:database`, in the feature's package |
| Any route (a screen destination) | `core:navigation` (`route/<Feature>Route.kt`, one sealed group per feature) |
| Navigation mechanics (back stack, restoration, ViewModel scoping, routes without an entry) | `core:navigation` (`NavigationHost`); only the start route, the `<feature>Entries` calls and what to do with a refused route (`onRefusedRoute`, logged) are in `:composeApp` |
| A reusable composable, color or icon, or a string a shared component shows | `core:designsystem` |
| A shared message string (`error_*`, `common_*`) and its mapper (`DataError.toMessage()`) | `core:presentation` |
| A ViewModel base or effect-collection helper | `core:presentation` |
| A platform capability (secure storage, logging) | the matching `core:*` module: interface in `commonMain`, `actual` code in `androidMain`/`iosMain` |
| A header every request needs, the API envelope, connectivity | `core:network` (`kmp-network`) |
| An endpoint path or a request/response model | the feature's `data` module (`remote/`) |
| A generic validation rule (`requireNotBlank`) | `core:common`; a form's validator goes in the feature's `domain` |
| App settings (theme mode, onboarding flag) | a `settings` feature: typed DataStore store in its `data`, read by `:composeApp` through a use case |
| App startup, DI root, root navigation | `:composeApp` |
| Activity, manifest, splash-screen setup, Android-only Gradle plugins (Google Services, Firebase Crashlytics) | `:androidApp`: AGP 9 refuses them in a KMP module, so they can't go in `:composeApp` |

### Why there is no `feature:<name>:database`
Other KMP layouts give a feature its own Room database module when only that feature stores data. Here every entity and DAO lives in the one `AppDatabase` in `core:database`, under the feature's package. Reasons: one database file and one schema history (`core/database/schemas`), one migration chain with one migration test suite, one Room/KSP setup (`room` plugin on one module), and a cross-feature query or transaction never needs two databases. The path shape doesn't exist in the dependency matrix, so `checkModuleDependencies` fails on a `:feature:<name>:database` module. A feature that truly needs its own database (a separate encrypted store, a downloadable dataset) needs an ADR first.

### When to create a new `core:*` module
Create one only for a self-contained concern with real surface area: several classes, its own configuration, and a clear API. A single class or helper goes into an existing core module (usually `core:common`). Every new module needs a row in the matrix above and an entry in `docs/ARCHITECTURE.md`.

---

## Checklist: adding a feature's modules

- [ ] Create `feature/<name>/{domain,data,presentation,testing}` with the plugins from `kmp-build-logic`.
- [ ] `include(...)` them in `settings.gradle.kts`.
- [ ] Declare only the dependencies the matrix allows. No dependency on another feature.
- [ ] Add `domain`, `data` and `presentation` to `:composeApp` (Koin finds their `@Configuration` modules there).
- [ ] Put entities and DAOs in `core:database`, and cross-feature routes in `core:navigation`.
- [ ] Then follow the feature checklist in `kmp-mobile-app-template`.
