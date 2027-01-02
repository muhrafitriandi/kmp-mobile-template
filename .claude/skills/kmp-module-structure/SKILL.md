---
name: kmp-module-structure
description: |
  Gradle module layout and dependency rules for this KMP (Android + iOS) project - the :androidApp / :composeApp split, the core:* modules and what each owns, feature:<name>:{domain,data,presentation,testing}, shared and test-only modules, the allowed-dependency matrix (checkModuleDependencies), the Konsist rules in :architecture-test, package naming, the generators (new-feature.sh, new-screen.sh, new-core-module.sh, new-table.sh, new-store.sh), and the removable samples with their // sample: markers and the empty shell. Use it when adding a module or a feature's modules, generating a feature or screen, removing the samples, deciding where code lives, adding a project(...) dependency, or reviewing a dependency-rule violation. Trigger on "add a module", "create a feature", "new core module", "new-feature.sh", "remove-samples", "where does X live", "project structure", "module dependency", "composeApp", "core:domain", "core:data", "dependency rule", "checkModuleDependencies", or "can module A depend on B".
---

# KMP Module Structure

This skill owns **which Gradle modules exist and who may depend on whom**.

> For what goes *inside* each layer, see **kmp-clean-architecture**; for how modules are built (convention plugins, version catalog, source sets), **kmp-build-logic**; for the approved stack and the feature checklist, **kmp-project-conventions** [Adding a new feature: checklist](../kmp-project-conventions/SKILL.md#2-adding-a-new-feature-checklist); for routes and `<feature>Entries`, **kmp-navigation**; for entities, DAOs and stores, **kmp-data-layer**; for one Koin module per Gradle module, **kmp-di-koin**.

Rules in this skill carry a level, so you know which ones are negotiable:

| Tag | Meaning |
|---|---|
| **[Arch]** | General modularization practice: true in any layered, multi-module codebase |
| **[KMP]** | What changes because of Kotlin Multiplatform, AGP 9 and Gradle 9 |
| **[Project]** | A mandatory rule of this project, enforced by the build (`checkModuleDependencies`, Konsist in `:architecture-test`) |

The `articles` modules are the **reference feature**: `scripts/new-feature.sh` generates a new feature in their shape, and `scripts/remove-samples.sh` deletes them with the other samples ([Sample features](#sample-features-and-the-empty-shell), ADR 0013). Every rule holds for every feature; only the name changes. Names like `settings`, `profile` or `:domain:payments` are **illustrative**.

**Root package:** `<base package>` stands for your project's root package; every skill writes it this way. **[Project]** A module's package mirrors its path: `:feature:articles:data` uses `<base package>.feature.articles.data`, `:core:network` uses `<base package>.core.network`. `:composeApp` and `:androidApp` use the root package itself. Konsist checks it (`PackageTest.everyFile_isInThePackageOfItsModule`).

**Platforms:** Android and iOS. There is no desktop or web target; adding one needs an ADR.

---

## Principles

- **[Project] Modules follow the layers:** a feature is `:feature:<name>:{domain,data,presentation,testing}`; cross-cutting capabilities are `:core:*` modules ([Module map](#module-map)).
- **[Project] The dependency matrix is enforced, not advised:** `checkModuleDependencies` and Konsist fail `./gradlew check` ([Allowed dependencies](#allowed-dependencies)).
- **[Project] Features never depend on each other:** they meet through the routes in `core:navigation` and shared `:domain:*` modules ([Allowed dependencies](#allowed-dependencies)).
- **[Project] One database:** every entity and DAO lives in `core:database`; there is no feature database module ([Why there is no `feature:<name>:database`](#why-there-is-no-featurenamedatabase)).
- **[Arch] A new core module needs real surface area;** a single helper goes into an existing one ([When to create a new `core:*` module](#when-to-create-a-new-core-module)).

---

## Module map

```text
:androidApp                    thin Android shell: Application (starts Koin with androidContext), MainActivity, manifest, launcher resources
:baselineprofile               Android-only test module: Macrobenchmark journeys that generate :androidApp's baseline profile (ADR 0006)
:composeApp                    shared KMP app (library, not application): @KoinApplication, App() (theme + NavigationHost with the start route), iOS MainViewController
iosApp/                        Xcode project; uses :composeApp as the ComposeApp framework (not a Gradle module)

:core:common                   Result, Error, DataError, validation rules (Validator, Rules…), AppDispatchers, AppInfo, CrashReporter and UnexpectedFailures, AppLanguage and CurrentLanguage, the Clock binding (CoreCommonModule)
:core:network                  HttpClient factory, platform engine (OkHttp / Darwin), BaseResponse envelope, safeApiCall, CommonHeaders + HeaderProviders, TokenProvider, ConnectivityObserver, NetworkConfig (from the app's `EnvironmentConfig`), certificate pinning when pins are set
:core:database                 AppDatabase, every entity and DAO (one package per feature), auto-migrations + exported schemas (core/database/schemas), safeDbCall, platform builders
:core:datastore                KeyValueStore<T> and its factory, JsonDataStoreSerializer, safeDataStoreCall
:core:security                 SecureStore (Keychain / Keystore), data encryption, device integrity
:core:observability            Kermit logger setup (AppLogger, LogTags), CrashReporter's implementation (logs, and passes on to the app shell's service), Analytics (no vendor SDK yet), the one AppInfo binding
:core:platform                 the app's language (ADR 0039): LanguageSetting, and the implementation of core:common's CurrentLanguage; hand-offs to other apps (ADR 0022): ExternalActions (open a URL, share text, open or share a file, open app settings, open a system settings page); picking files (ADR 0038): rememberFilePicker, PickedFiles
:core:notification             notifications without a server (ADR 0045): rememberNotificationPermission (the question), Notifications (show, schedule, cancel), a deep link, buttons (NotificationActionHandler) for the tap; its Android permission comes with the module
:core:unlock                   fingerprint, face or the phone's passcode (ADR 0046): rememberUnlock, UnlockPolicy, UnlockResult; androidx.biometric stays inside it
:core:webview                  web pages inside the app (ADR 0035): WebPage, WebSites (the environment's allowed sites), WebAddress, WebBridge (typed messages with the page); the platforms' web views stay inside it
:core:background               background work (ADR 0017): TaskDefinition, BackgroundTaskHandler, BackgroundScheduler, TaskRunner; WorkManager in androidMain, BGTaskScheduler in iosMain (kmp-background-work)
:core:navigation               NavRoute, every route (route/, one sealed group per feature), RouteSerializers, Navigator, NavigationHost (back stack, restoration)
:core:presentation             MviViewModel, ObserveEffects, UiText, FormSchema/FormState, DataError.toMessage() and the shared error_* strings
:core:designsystem             AppTheme (ThemeMode, dynamic color), tokens, components from the spec in docs/design-system (incl. LoadingOverlay), AppIcons, MoneyFormat, DeviceConfiguration and the adaptive layouts (layout/, not in the spec; compose-adaptive-layouts)
:core:testing                  TestAppDispatchers, TestClock, TestServer + testHttpClient (MockEngine), in-memory and file Room builders, FakeBackgroundScheduler, FakeExternalActions, FakePickedFiles, presentation test harnesses, the fake feature for the shell's navigation tests (test source sets only)

:feature:<name>:domain         models, repository interfaces, use cases, <Name>Error (pure Kotlin)
:feature:<name>:data           repository implementations, remote/local data sources, DTOs, mappers
:feature:<name>:presentation   screens, ViewModels, UI models, mappers, <feature>Entries, strings
:feature:<name>:testing        fakes (Fake<Name>Repository) + builders for the feature's domain contracts (test source sets only)

:domain:<name>, :data:<name>   shared business domain used by 2+ features (created only when needed)
build-logic/                   included build with the convention plugins (not a project of the main build)
:architecture-test             Konsist rules over every source file (JVM, test only)
:coverage                      merged Kover report + the coverage floor
:documentation                 Dokka site of every shipped module + the generated module graph in docs/ARCHITECTURE.md
```

The real graph (main dependencies only) is generated into `docs/ARCHITECTURE.md` by `./gradlew generateModuleGraph`, and `check` fails when it's out of date. Never edit the graph by hand.

### Why `:composeApp` + `:androidApp`
**[KMP]** AGP 9 doesn't allow `com.android.application` (or Android-only plugins such as Google Services) inside a Kotlin Multiplatform module; KMP library modules use `com.android.kotlin.multiplatform.library` instead. So the shared app code goes in `:composeApp`, a KMP library, and `:androidApp` is a thin application module that depends on it. iOS consumes `:composeApp` as a framework. The split is a hard requirement, not a style choice. See [ADR 0001](../../../docs/adr/0001-feature-layered-modularization.md).

### Which convention plugins each module applies

**[Project]** Every module applies one base plugin and only the opt-in plugins it needs (`kmp-build-logic`). This project's modules today:

| Module | Plugins (`libs.plugins.convention.*`) |
| --- | --- |
| `feature:<name>:domain` | `kmp.library` + `koin` (use cases are `@Factory`) |
| `feature:<name>:data` | `kmp.library` + `serialization` + `koin` (+ `environment` only for a module-scoped env key) |
| `feature:<name>:presentation` | `cmp.feature` (brings `cmp.library`, `koin`, `compose.ui.test`, and `core:presentation`, `core:designsystem`, `core:navigation`) |
| `feature:<name>:testing` | `kmp.library` |
| `core:common` | `kmp.library` + `koin` |
| `core:network` | `kmp.library` + `serialization` + `koin` + `environment` |
| `core:database` | `kmp.library` + `room` + `koin` + `android.device.test` |
| `core:datastore` | `kmp.library` + `serialization` + `koin` + `android.device.test` |
| `core:security` | `kmp.library` + `koin` + `environment` + `android.device.test` |
| `core:observability` | `kmp.library` + `koin` + `environment` |
| `core:background` | `kmp.library` + `serialization` + `koin` + `android.device.test` (the WorkManager contract on `work-testing`) |
| `core:platform` | `cmp.library` (the file picker is a composable) + `koin` + `android.device.test` (the intent contract) |
| `core:notification` | `cmp.library` (the permission's question is a composable) + `serialization` + `koin` + `compose.ui.test` |
| `core:unlock` | `cmp.library` (the question is a composable) + `compose.ui.test` |
| `core:webview` | `cmp.library` + `serialization` + `koin` + `environment` (the allowed sites) + `compose.ui.test` (a real WebView) |
| `core:navigation` | `cmp.library` + `serialization` |
| `core:presentation` | `cmp.library` |
| `core:designsystem` | `cmp.library` + `compose.ui.test` + `spec.parity` |
| `core:testing` | `cmp.library` + `serialization` (the fake feature has routes and composable entries) |
| `:composeApp` | `cmp.application` + `koin` + `compose.ui.test` |
| `:androidApp` | `android.application.compose` |
| `:baselineprofile` | `baselineprofile` |
| `:architecture-test` / `:coverage` / `:documentation` | `konsist` / `coverage` / `documentation` |

A shared `domain:<name>` / `data:<name>` module applies the same plugins as a feature's `domain` / `data`.

**[Project]** Modules that own a lower layer expose `core:common` with `api(projects.core.common)` (every `core:*` that uses it, and each feature `domain`), so `data`, `presentation` and `testing` get `Result` and `DataError` without declaring it again.

---

## Allowed dependencies

| Module | May depend on | Must never depend on |
| --- | --- | --- |
| `feature:x:domain` | `core:common`, shared `domain:*` | any data or presentation module, any other core, Ktor, Room, DataStore, Compose, Android/iOS APIs |
| `feature:x:data` | `feature:x:domain`, shared `domain:*` / `data:*`, `core:common`, `core:network`, `core:database`, `core:datastore`, `core:security`, `core:observability`, `core:background` | any presentation module, the UI cores, other features' modules, Compose |
| `feature:x:presentation` | `feature:x:domain`, shared `domain:*`, `core:common`, `core:navigation`, `core:presentation`, `core:designsystem`, `core:observability`, `core:platform`, `core:webview`, `core:notification`, `core:unlock` | any `data` module (feature or shared), `core:network`, `core:database`, `core:datastore`, `core:security`, other features' modules |
| `feature:x:testing` | `feature:x:domain`, `core:common`, `core:testing` | anything else |
| `domain:x` | `core:common`, other shared `domain:*` | everything else |
| `data:x` | `domain:x`, other shared `data:*`, the same `core:*` set as `feature:x:data` | presentation, features, the UI cores |
| `core:common` | nothing | everything |
| `core:presentation` | `core:common`, `core:designsystem` (it binds screen state to components) | `core:navigation`, every other core, features, `domain:*`, `data:*` |
| `core:designsystem` | `core:common` | `core:presentation`, `core:navigation` (components never see screen state or routes), every other core, features |
| `core:platform` | `core:common`, `core:datastore` (the app's language before Android 13): the other exception ([ADR 0040](../../../docs/adr/0040-core-platform-dependencies.md)) | every other core, feature modules |
| `core:notification` | `core:common`, `core:background` (Android keeps a scheduled notification as a task; [ADR 0045](../../../docs/adr/0045-core-notification.md)) | every other core, feature modules |
| `core:background` | `core:common`, `core:observability` (its log tag and crash reports), `core:datastore` (the iOS task queue): one of two core-to-core exceptions ([ADR 0021](../../../docs/adr/0021-core-background-dependencies.md)) | every other core, features, `domain:*`, `data:*` |
| other `core:*` (including `core:navigation`) | `core:common` only | every other core (so `core:network` can't use `core:observability`), features, `domain:*`, `data:*` |
| `core:testing` | `core:common`, `core:network`, `core:database` (its MockEngine and Room helpers; owner decision 2026-12-02), `core:datastore` (`FakeKeyValueStore`, Phase 27), `core:presentation` (ViewModel and form harnesses, Phase 25), `core:navigation` (the fake feature the shell's tests run on, Phase 30), `core:background` (`FakeBackgroundScheduler`, Phase 34), `core:platform` (`FakeExternalActions`, Phase 35) | everything else |
| `:composeApp` | everything: every feature's `domain`, `data` and `presentation`, plus the cores it wires | `:androidApp` |
| `:androidApp` | `:composeApp` (and Android-only libraries), `:baselineprofile` through `baselineProfile(...)` only | features or cores directly |
| `:baselineprofile` | `:androidApp` only, as the app under test (`targetProjectPath`, which AGP records as `testedApks`) | everything else |

**Test-only modules** (`core:testing` and every `feature:*:testing`) may be used **from any module's test source sets** (`commonTest`, `androidHostTest`, `androidDeviceTest`, `iosTest`; any configuration whose name contains `test`), and from nowhere else: a production dependency on them fails. Live: `feature:articles:presentation` and `:composeApp` use `core:testing` + `feature:articles:testing` in `commonTest`.

**[Project] Features never depend on each other** in production code. A feature reaches another feature's screens only through the routes in `core:navigation`, and shares business logic only through a shared `domain:*` module. (Tests may use another feature's `testing` fakes, but that's rarely needed: prefer the feature's own fakes.)

**[Project] Enforced by the build.** Every module's `checkModuleDependencies` task (part of `./gradlew check`, registered by `kmp.library`, and so by `cmp.library`, `cmp.feature` and `cmp.application`, and by `android.application`) reads its own `project(...)` dependencies, including the ones a convention plugin adds, and fails on any pair the matrix forbids, listing all of them at once. A module path that fits none of the shapes above (`:core:<n>`, `:feature:<f>:{domain,data,presentation,testing}`, `:domain:<n>`, `:data:<n>`, `:composeApp`, `:androidApp`) also fails. Only direct dependencies are checked; an `api` dependency passes through, which is why `core:common` is exported with `api`. The matrix lives in code: `build-logic/convention/src/main/kotlin/.../dependency/DependencyRules.kt`, with the core sets in `model/ModuleKind.kt` (`CoreModules.FOR_DATA`, `FOR_PRESENTATION`, `FOR_PRESENTATION_CORE`, `FOR_TESTING`) and unit tests in `DependencyRulesTest`. Change this table and that code together. An exception needs an ADR.

**[Project] Konsist** (`:architecture-test`, part of `check`) adds what a module dependency can't express:

| Test | Rule |
| --- | --- |
| `LayerTest.domain_importsNoFrameworkAndNoOtherLayer` | `domain` imports no framework (Ktor, Room, Compose, Android…) and no `data` / `presentation` package |
| `LayerTest.presentation_neverSeesData` | a feature's `presentation` never imports a `.data.` package |
| `LayerTest.networkModels_areInternalToTheirDataModule` | DTOs stay `internal` to their `data` module |
| `UseCaseTest.*` | a `…UseCase` lives in a domain module, is `@Factory`, extends nothing, exposes only `operator fun invoke`, and imports no `…Impl` or `.data.` (ADR 0010) |
| `PackageTest.everyFile_isInThePackageOfItsModule` | the package mirrors the module path |
| `NamingTest.*` | `…Impl` implements the interface it's named after, no class named after a library, ViewModels extend `MviViewModel`, use cases live in `usecase` packages and end in `UseCase` |
| `PlacementTest.*` | `core:common` imports only the stdlib, coroutines, datetime, serialization and Koin annotations, and has no platform source sets; `core:designsystem` imports no lifecycle, Flow, Navigation 3, `core:presentation` or `core:navigation` types; only `core:webview` uses a platform's web view or makes a list of allowed sites |
| `ModuleBoundariesTest.*` | entities and DAOs sit in `core.database.<feature>`, and only that feature's `data` module imports the package; `core:navigation` imports no feature, and `route/` holds one `<Feature>Route` file per feature (ADR 0015); `androidx.work.*` and `platform.BackgroundTasks.*` only in `core:background`'s `androidMain` / `iosMain` (ADR 0017); a feature that uses `rememberUnlock` has a `SensitiveRoute` (ADR 0046) |
| `BackgroundWorkTest.*` | a `BackgroundTaskHandler` is an `internal` `@Factory` in a feature `data` module's `background` package; `TaskDefinition`s are declared in `data/background/<Feature>Tasks.kt`; a `…Payload` in a `background` package is `@Serializable` (ADR 0017) |
| `PublicApiTest.*` | a feature's `data` and `presentation` modules are `internal` but for the Koin `@Module` class, `<feature>Entries` and `<feature>DeepLinks`; no public API takes or returns a collection of `Any` ([ADR 0018](../../../docs/adr/0018-public-api-surface.md)) |
| `DeadCodeTest.*` | every public declaration in `core` (top level, and members of top-level objects) is used by other production code, used in its own file, or named by a test; Koin-annotated declarations count as used; `core:testing` and `core:designsystem` (a catalog held to the spec by its parity tests) are out of scope; an exception is listed in `EXCEPTIONS` with its reason |
| `CodingRulesTest.*` | no redundant `public` (it is the default; ADR 0018), no `Dispatchers.` (except `AppDispatchers`, `ObserveEffects`), no `Clock.System` or platform clock (`System.currentTimeMillis`, `Instant.now()`, `NSDate()`; except `CoreCommonModule`), no `GlobalScope`, no `runCatching`, no `kotlin.Result` next to ours |
| `BugRulesTest.*` | a ViewModel exposes no `var` and no mutable holder (`MutableStateFlow`, `MutableList`, `Channel`, `mutableStateOf`…); no `!!` in shipped code; a Room database is built only by `DatabaseFactory` (`core:testing`'s builders for tests) |

---

## Where code goes

**[Project]** The placement table every PR follows (decided in Phase 25 of `docs/ROADMAP.md`). Rows marked *(Phase N)* name code that a later phase adds; the home is already fixed.

| Kind of code | Home | Must not depend on |
| --- | --- | --- |
| Pure Kotlin building blocks with no platform, I/O or UI: `Result` and its helpers, validation rules, coroutine utilities (`SingleFlight`), cache policy, paging orchestration behind interfaces *(Phase 27)* | `core:common`, one package per concern (`result/`, `validation/`, `coroutines/`, `cache/`, …) | anything but the Kotlin stdlib, coroutines, datetime, serialization and Koin annotations |
| Platform and I/O plumbing | `core:network`, `core:database`, `core:datastore`, `core:security`, `core:observability`, `core:background` (**kmp-background-work**) | the UI cores |
| Visual components: stateless, spec-driven, no screen-state or form types; window categories and adaptive layouts | `core:designsystem` | `core:presentation`, `core:navigation` |
| Screen state and glue: `MviViewModel` and its helpers, `UiText`, form state, default error messages, composables that **bind** state to design-system components | `core:presentation` | `core:navigation`, any feature |
| Navigation contracts and mechanics | `core:navigation` | the other UI cores, features |
| Test helpers (fakes of core types, dispatchers, clock, MockEngine, Room builders, ViewModel and form harnesses) | `core:testing` (test source sets only) | features |
| Anything one feature needs | that feature's modules, `internal` by default | other features |
| Sample features (`articles`, `registration`, `settings`, `backgroundtasks`, `publishers`, `webpages`, `reports`, `reminders`, `privatenote`) | `feature:<sample>`, under the same rules as any feature; their lines in shared files carry `// sample:` markers | other features, except through `core:navigation` routes. No `core` module or app-shell code may need them |

Placement rules:
- **Promote on the second use.** Code moves to `core` only when a second feature needs it, or when every app is certain to need it (forms, paging, screen states).
- **Promote with tests.** When a sample needs something reusable (a rule, a state helper, a component), it goes into `core` first, with its own tests, and the sample only uses it. A sample never holds the only copy of a pattern.
- **Platform differences go behind an interface** with a DI binding per platform. `expect`/`actual` is only for small leaf functions and platform builders.
- **Dependencies point one way among the UI cores:** `core:presentation` → `core:designsystem`, never back. `core:navigation` uses neither.

### Sample features and the empty shell

**[Project]** The samples are references in the app, removable in one step (ADR 0013): `scripts/remove-samples.sh [--keep-settings]`, also offered by `rename-template.sh`. It deletes their modules, routes, Room tables and schemas, and their Koin, test and baseline-profile code. The app then starts on an empty shell: `ShellRoute.Home`, an `EmptyState` screen in `:composeApp`, and `AppDatabase` with one placeholder table at version 1. The first `new-feature.sh` replaces the shell.

Shared files (`App.kt`, `RouteSerializers.kt`, `AppDatabase`, Koin and app tests, baseline profiles) mark sample code so the script can find it:

| Marker | Removed with the sample |
| --- | --- |
| `<code> // sample:<name>` | that line |
| `// sample:start <names>` … `// sample:end` | the block, when any of the names is removed |
| `// sample:file <name>` | the whole file |
| `// shell:<name> <code>` | becomes `<code>`: the line that takes the sample's place |

- [ ] Sample code added to a shared file carries a marker; a new shared file that only a sample needs carries `// sample:file`.
- [ ] Code that every app keeps never imports a sample. The shell's tests run on the fake feature in `core:testing` (`kmp-navigation`, "Testing the shell").
- [ ] **Enforced:** `scaffold.yml` runs `scripts/ci-scaffold.sh` on every PR (rename, remove the samples, generate a feature with a form, a screen and a core module), then `check`. The script fails on sample code left in a code line.

### Splitting `core:common`

`core:common` stays a set of small, pure packages. A package leaves it for its own `core:<name>` module (with an ADR, [When to create a new `core:*` module](#when-to-create-a-new-core-module)) when **any** of these is true:

| Trigger | Why |
| --- | --- |
| **Dependency:** it needs an import outside the stdlib, coroutines, datetime, serialization and Koin annotations, or a platform source set (`androidMain` / `iosMain`) | every module depends on `core:common`, so its dependencies reach the whole graph. `PlacementTest` fails before this can merge |
| **Size:** the package passes about 600 lines of production code or 10 files | it has become a subsystem with its own API, not a helper |
| **Audience:** only one layer uses it (only data modules, or only presentation modules) | it belongs next to that layer: `core:network` / `core:database` for data, `core:presentation` for UI |

Check the size trigger when you add a file to a `core:common` package: `find core/common/src/commonMain -path '*/<package>/*' -name '*.kt' | xargs wc -l`.

### Review checklist

Every PR is checked against this list, and a phase close-out lists any exception with its reason.

- **Placement:** follows [Where code goes](#where-code-goes), and nothing generic is left in a feature.
- **Duplication:** no copied logic. A third copy means extracting it.
- **API:** the smallest public surface (`internal` in features), named and default parameters instead of flag combinations, sealed types for closed sets, no `Any`.
- **Readability:** short functions, names that say what, KDoc on public `core` API saying why.
- **Tests:** at the right level (unit for logic, integration for I/O, UI for screens), with adversarial cases.
- **Enforcement:** a new convention has its Konsist or Detekt rule and its skill section.
- **Consistency:** the same problem is solved the same way as everywhere else, or the old place is migrated in the same PR.

---

## Where does X live?

| You're adding… | Put it in |
| --- | --- |
| Something only one feature uses | that feature's modules (the layer comes from `kmp-clean-architecture`) |
| A domain model or rule needed by 2+ features | a new `:domain:<name>` (plus `:data:<name>` if it needs storage) |
| A Room entity or DAO | `core:database`, in the feature's package (`articles/ArticleDao.kt`), registered in `AppDatabase` and `CoreDatabaseModule` |
| Any route (a screen destination) | `core:navigation` (`route/<Feature>Route.kt`, one sealed group per feature), registered in `RouteSerializers.kt` |
| Navigation mechanics (back stack, restoration, ViewModel scoping, routes without an entry) | `core:navigation` (`NavigationHost`); only the start route, the `<feature>Entries` calls and what to do with a refused route (`onRefusedRoute`, logged) are in `:composeApp` |
| A reusable composable, color or icon, or a string a shared component shows | `core:designsystem` |
| A shared message string (`error_*`; `common_*` when the first one is needed) and its mapper (`DataError.toMessage()`) | `core:presentation` |
| A ViewModel base, effect-collection helper, form field state | `core:presentation` |
| A window category (`DeviceConfiguration`) or an adaptive layout | `core:designsystem` (`layout/`, `compose-adaptive-layouts`) |
| A platform capability (secure storage, logging, connectivity) | the matching `core:*` module: interface in `commonMain`, implementation in `androidMain`/`iosMain` (`expect`/`actual` only for top-level functions or platform builders) |
| A header every request needs, the API envelope, connectivity | `core:network` (`kmp-network`) |
| A request URL (resource) or a request/response model | the feature's `data` module (`remote/resource/`, `remote/model/`) |
| A generic validation rule (`Rules.required()`) | `core:common`; a form's validator goes in the feature's `domain` |
| A fake or test-data builder for a feature's contracts | `feature:<name>:testing` |
| A shared test helper (dispatchers, clock, MockEngine, Room builders) | `core:testing` |
| App settings (theme mode, onboarding flag) | a `settings` feature: typed DataStore store in its `data`, read by `:composeApp` through a use case |
| App startup, DI root, root navigation | `:composeApp` |
| Activity, manifest, splash-screen setup, Android-only Gradle plugins (Google Services, Firebase Crashlytics) | `:androidApp`: AGP 9 refuses them in a KMP module, so they can't go in `:composeApp` |

### Why there is no `feature:<name>:database`
Other KMP layouts give a feature its own Room database module when only that feature stores data. Here every entity and DAO lives in the one `AppDatabase` in `core:database`, under the feature's package. Reasons:
- one database file and one schema history (`core/database/schemas`)
- one migration chain with one migration test suite
- one Room/KSP setup (the `room` plugin on one module)
- a cross-feature query or transaction never needs two databases

The path shape doesn't exist in the dependency matrix, so `checkModuleDependencies` fails on a `:feature:<name>:database` module. A feature that truly needs its own database (a separate encrypted store, a downloadable dataset) needs an ADR first.

### When to create a new `core:*` module
**[Arch]** Create one only for a self-contained concern with real surface area: several classes, its own configuration, and a clear API (a location or payments SDK wrapper, for example). A single class or helper goes into an existing core module (usually `core:common`).

**[Project]** Generate it: `scripts/new-core-module.sh <name> --for data|presentation`. It writes the module (the library and Koin plugins, `api(projects.core.common)`, the `Core<Name>Module` class) and registers it: its name in `CoreModules` (`ModuleKind.kt`) and in `FOR_DATA` or `FOR_PRESENTATION`, a case in `DependencyRulesTest`, `settings.gradle.kts`, `:composeApp` (so Koin finds its module), `kover(projects.core.<name>)` in `coverage/build.gradle.kts`, and the module graph. It also writes a Proposed ADR (`docs/adr/NNNN-core-<name>.md`): fill it in and get it accepted before a feature uses the module, and update the matrix here. By hand, the same steps apply: a new `:core:<name>` path is recognized automatically, but no feature may use it until its name is in `CoreModules` and the right set.

---

## Coming from another layout

Older versions of this skill and many KMP guides use a different module set. None of these exist here:

| Elsewhere | Here |
| --- | --- |
| `:core:domain` (Result, errors, shared models) | `:core:common` for `Result`/`Error`/`DataError`/rules; shared business models in a `:domain:<name>` |
| `:core:data` (HttpClient, DataStore, shared data logic) | `:core:network`, `:core:datastore`, `:core:database`, `:core:security`; shared repositories in a `:data:<name>` |
| `:feature:<name>:database` (feature-owned Room DB) | the feature's package in `:core:database` ([Why there is no `feature:<name>:database`](#why-there-is-no-featurenamedatabase)) |
| Cross-feature UI in `core:presentation` | shared components in `core:designsystem`; MVI and text helpers in `core:presentation` |
| `ObserveAsEvents`, `State`/`Action`/`Event` | `ObserveEffects`, `UiState`/`UiEvent`/`UiEffect` (`kmp-presentation-mvi`) |
| Navigation routes owned by each feature | every route in `core:navigation` (`kmp-navigation`) |
| A desktop (JVM) target in `kmp.library` | not in this project; needs an ADR |
| Adding `core:*` dependencies by hand in each presentation build file | `cmp.feature` adds `core:presentation`, `core:designsystem`, `core:navigation` |

---

## Naming

| Thing | Pattern | Example |
| --- | --- | --- |
| Feature modules | `:feature:<name>:{domain,data,presentation,testing}` | `:feature:articles:data` |
| Shared business modules | `:domain:<name>`, `:data:<name>` | `:domain:account` (illustrative) |
| Core module | `:core:<name>`, registered in `CoreModules` (`ModuleKind.kt`) | `:core:network` |
| Package | `<base package>` + the module path (Konsist `PackageTest`) | `<base package>.feature.articles.data` |
| Test-only modules | `:core:testing`, `:feature:<name>:testing` | `:feature:articles:testing` |
| Koin module class per module | **kmp-di-koin** [Naming](../kmp-di-koin/SKILL.md#naming) | `ArticlesDataModule` |

---

## Checklist: adding a feature's modules

**[Project]** Generate them: `scripts/new-feature.sh <name> [--with-form] [--with-background-task] [--remote <path>] [--model <Model>]` (one lowercase word). It writes the four modules in the shape below, with their plugins, dependencies and Koin module classes: a model, `<Name>Error`, a repository interface with its observe and refresh use cases, an in-memory implementation, a fake and a builder in `testing`, and a list screen on `LoadState` with tests and a copy of its strings for every app language (`AppLanguage`). With `--remote` the `data` module also gets the serialization plugin, `core:network` and its first resource (`remote/resource/<Name>.kt`) with a URL test. `--with-background-task` adds the serialization plugin, `core:background` and a periodic sync of the repository in `data/background/` (`<Name>Tasks.kt`, `<Name>SyncHandler.kt`, with tests; **kmp-background-work**). `--with-form` adds a `create` screen with a validated form; `scripts/new-screen.sh <name> <screen> [--with-form]` adds a screen to an existing feature the same way:

- [ ] Generated: `include(...)` lines, the `:composeApp` dependencies and the `<name>Entries` call in `App()` (the first feature on the empty shell also becomes the start route), the `kover(…)` lines, the `<Name>Route` group with its `RouteSerializers` and `appRoutes` lines, and the regenerated module graph. It reads the base package from the code, so it works after `rename-template.sh`, and stops with an error if an anchor line it edits is missing.
- [ ] Run `./gradlew check` right away: the untouched output passes it.
- [ ] Add only the dependencies the matrix allows as the feature grows (`data` → `core:network`, `core:database`, `core:datastore`, …). No dependency on another feature: reach its screens through its route.
- [ ] Entities and DAOs go in `core:database` (`AppDatabase`, `CoreDatabaseModule`, a migration); a DataStore file is one `@Single internal class <Noun>Store : KeyValueStore<<Noun>Preferences>` in the feature's `data/local/` (`feature:settings`), common code only, generated by `scripts/new-store.sh <feature> <Name> [--preload]` (`kmp-data-layer` DataStore).
- [ ] Add the feature's `testing` to `:composeApp` `commonTest` when the app tests need its fakes.
- [ ] Then follow the feature checklist in `kmp-project-conventions` [Adding a new feature: checklist](../kmp-project-conventions/SKILL.md#2-adding-a-new-feature-checklist).
