---
name: kmp-project-conventions
description: |
  Single source of truth for this KMP mobile app (Android + iOS) - the approved tech stack, golden rules, the end-to-end feature checklist, naming conventions, the "never do this" list, testing requirements per layer, and the definition of done. Use this skill before adding any library, when starting or reviewing a feature end to end, when two skills seem to disagree, or when unsure which convention applies. Trigger on phrases like "approved stack", "tech stack", "can we use library X", "add a feature", "new feature", "feature checklist", "naming convention", "definition of done", "golden rules", "project rules", or "which skill wins".
---

# KMP project conventions: rules, stack and feature workflow

The working guide for anyone, engineer or AI agent, adding or changing code in this repo. When skills disagree, **this skill wins** (see [ADR 0002](../../../docs/adr/0002-single-source-of-truth-for-stack-and-conventions.md)). If code disagrees with a rule here, the rule wins: fix the code or raise it in review.

The reference implementation is the `articles` feature. Copy its shape, not just its ideas.

| Topic | Owner skill |
| --- | --- |
| Stack, golden rules, feature checklist, naming, DoD | **this skill** |
| Layer rules (what goes where, models, errors across layers) | `kmp-clean-architecture` |
| Modules and dependency matrix | `kmp-module-structure` |
| Convention plugins and version catalog | `kmp-build-logic` |
| Data layer, network, DI, navigation, MVI, forms, errors | `kmp-data-layer`, `kmp-network`, `kmp-di-koin`, `kmp-navigation`, `kmp-presentation-mvi`, `kmp-form-validation`, `kmp-error-handling` |
| Compose | `kmp-compose-architecture`, `kmp-compose-components`, `compose-adaptive-layouts` |
| Tests | `kmp-unit-testing`, `kmp-integration-testing`, `kmp-ui-testing` |
| Coroutines and flows | `kotlin-coroutines`, `kotlin-flows` |

Other skills **do not restate the stack**. They link here.

---

## 1. Golden rules

1. **Four modules per feature:** `domain`, `data` and `presentation`, plus a test-only `testing` module. There is no `api` module.
2. **Dependencies point inward:** `presentation → domain ← data`. Presentation never sees data (`kmp-clean-architecture`).
3. **Room is the single source of truth.** The UI reads the database. The network only fills it.
4. **Errors are typed.** Data sources, repository commands, use cases and validators return `Result<D, E : Error>` (`Result.Success` / `Result.Failure`). Data source implementations are the only place exceptions become `DataError`, and `CancellationException` is always rethrown.
5. **Each screen has one state, one event entry point and one effect stream:** `UiState`, `onEvent`, `UiEffect`.
6. **Constructor injection with Koin annotations only.** That means Koin 4.2 + the Koin Compiler Plugin, with the graph checked at build time. No `get()`/`inject()` inside classes, no hand-written `module { }` DSL, no manual singletons.
7. **Inject time and threads.** Feature code uses the injected `Clock` and `AppDispatchers`, never `Clock.System` or `Dispatchers.*`.
8. **No secrets in code or build config.** Tokens go to `SecureStore`.
9. **Every change ships with tests** for the layer it touches ([Testing requirements](#5-testing-requirements)).
10. **Shared code is Kotlin Multiplatform.** Any library used in `commonMain` must support Android and iOS. Platform-only APIs stay in `androidMain`/`iosMain`, behind a `commonMain` interface.
11. **Every implementation is `<Interface>Impl`.** Classes are named for what they are, never for the library inside them ([ADR 0003](../../../docs/adr/0003-result-type-and-implementation-naming.md)).
12. **Code goes where the placement table puts it** ([Where code goes](../kmp-module-structure/SKILL.md#where-code-goes)). It moves to `core` on the second use, with its own tests, and a sample feature never holds the only copy of a pattern. Sample code in shared files keeps its `// sample:` markers, so `remove-samples.sh` can take it out ([Sample features](../kmp-module-structure/SKILL.md#sample-features-and-the-empty-shell)).

---

## 2. Adding a new feature: checklist

Generate the modules first: `scripts/new-feature.sh <name> [--with-form] [--with-background-task]`, and more screens with `scripts/new-screen.sh` (`kmp-module-structure` checklist). Then work **from the inside out**, replacing the generated model, the in-memory repository and the placeholder rows:

1. **Domain** (`feature/<name>/domain`), following `kmp-clean-architecture`
   - [ ] `model/`: domain models (plain data classes, `kotlin.time.Instant` for time).
   - [ ] `model/param/`: `<Action>Params` for inputs with three or more fields.
   - [ ] `model/<Name>Error.kt`: `sealed interface <Name>Error : Error` with a `Data(DataError)` case and one case per business failure (including known backend codes).
   - [ ] `repository/<Name>Repository.kt`: `observe*(): Flow<…>` plus suspend commands returning `Result`.
   - [ ] `usecase/`: one `@Factory class <Verb><Noun>UseCase` per action, with `operator fun invoke`.
   - [ ] `validation/`: per-field error enums + `<Form>Validator`, if the feature has a form (`kmp-form-validation`).
   - [ ] `di/<Name>DomainModule.kt`: generated.
2. **Testing support** (`feature/<name>/testing`)
   - [ ] `Fake<Name>Repository` backed by `MutableStateFlow`s, with configurable results.
   - [ ] `a<Model>(...)` builder functions with sensible defaults.
3. **Database** (`core/database`), following `kmp-data-layer`
   - [ ] Entities and DAO in `core/database/.../<name>/`, registered in `AppDatabase`.
   - [ ] If this isn't the first release: bump the DB version and add a migration + migration test.
   - [ ] A `@Single` DAO provider function in the database Koin module.
4. **Data** (`feature/<name>/data`), following `kmp-data-layer`
   - [ ] `remote/`: `<Name>RemoteDataSource` + `<Name>RemoteDataSourceImpl` (calls `safeApiCall`), `resource/<ApiResource>.kt` (typed URLs, ADR 0016), and `model/request` + `model/response` (`kmp-network`).
   - [ ] `local/`: `<Name>LocalDataSource` + `…Impl` (Room via `safeDbCall`), plus a `<Name>Store` + `…Impl` (typed DataStore) if needed.
   - [ ] `mapper/`: `Response/Dto.toEntity()`, `Entity.toDomain()`, `Params.toRequest()`.
   - [ ] `repository/<Name>RepositoryImpl.kt`: an `internal class`, `@Single` when it holds state (`ArticleRepositoryImpl` holds an offline-first `Pager` and its `Mutex`), otherwise `@Factory` (`SettingsRepositoryImpl`; the store under it is the `@Single`).
   - [ ] `di/<Name>DataModule.kt`: generated; a DataStore file is a store class of its own in `local/` (**kmp-data-layer**).
   - [ ] `background/` (only for background, deferred or periodic work): `<Name>Tasks.kt` + one handler per task (`kmp-background-work`).
5. **Navigation** (`core/navigation`), following `kmp-navigation`
   - [ ] `route/<Name>Route.kt` (generated with `Home`): every route of the feature, IDs and primitives only.
   - [ ] Each route you add goes into `appRoutes` in `core:testing`, so the tests of every screen open it (the generator registered the group in `RouteSerializers.kt` and added `Home`).
6. **Presentation** (`feature/<name>/presentation`), following `kmp-presentation-mvi`
   - [ ] Per screen: `<Screen>Contract.kt`, `<Screen>ViewModel.kt`, `<Screen>Entry.kt`, `<Screen>Screen.kt`.
   - [ ] `model/` UI models and `mapper/` (`toUiModel()`, `toMessage(): UiText`, field `toUiText()`).
   - [ ] `navigation/<Name>Entries.kt` (generated, called from `App()`): one `entry<…>` per screen.
   - [ ] Strings in `composeResources/values/strings.xml`, named by the rule in `kmp-compose-components` [String Resources](../kmp-compose-components/SKILL.md#string-resources).
7. **App wiring** (`:composeApp`)
   - [ ] Generated: the three dependencies and the `<name>Entries` line. `@KoinApplication` loads every `@Configuration` module and the compiler plugin checks the graph.
   - [ ] If `AppUiTest` reaches the feature's screens (on start or by navigating), it binds the feature's fake repository and a fake for every other binding that needs a `Context` (the test has none; `AppInfo` is one).
8. **Tests**: everything required by [Testing requirements](#5-testing-requirements).

---

## 3. Naming

| Thing | Pattern | Example |
| --- | --- | --- |
| Domain model | noun | `Article`, `Profile` |
| Repository | `<Noun>Repository` / `<Noun>RepositoryImpl` | `ArticleRepository` |
| Any implementation | `<Interface>Impl`, never a library name | `ArticleRepositoryImpl`, not `OfflineFirstArticleRepository` |
| Use case / input | `<Verb><Noun>UseCase` / `<Action>Params` | `GetArticlesUseCase`, `SignInParams` |
| Remote source | `<Noun>RemoteDataSource` / `<Noun>RemoteDataSourceImpl` | `ArticleRemoteDataSourceImpl`, not `KtorArticleRemoteDataSource` |
| Local source / store | `<Noun>LocalDataSource(Impl)` / a `KeyValueStore<<Noun>Preferences>` binding | `ArticleLocalDataSourceImpl`, `KeyValueStore<AppSettingsPreferences>` |
| Network models | `<Action>Request` / `<Name>Response` / `<Name>Dto` | `LoginRequest`, `ArticlePageResponse`, `AuthorDto` |
| Request URL / headers | `<ApiResource>` resource / `<Name>HeaderProvider` | `Articles`, `AcceptLanguageHeaderProvider` |
| Entity / DAO | `<Noun>Entity` / `<Noun>Dao` | `ArticleEntity`, `ArticleDao` |
| Errors | `<Feature>Error`, `<Name>RuleError` | `ArticlesError`, `ProfileRuleError` |
| Validator / form field enum | `<Form>Validator` / `<Screen>Field` | `LoginValidator`, `LoginField` |
| String resource | `<feature>_<screen>_<purpose>`, `<feature>_validation_<field>_<rule>`, `<feature>_error_<case>` | `auth_validation_username_required` |
| Koin module | `<Feature><Layer>Module` | `ArticlesDataModule` |
| UI state / event / effect | `<Screen>UiState` / `UiEvent` / `UiEffect` | `ArticleListUiState` |
| Composables | `<Screen>Entry` (stateful), `<Screen>Screen` (stateless) | `ArticleListEntry` |
| Route | one `sealed interface <Feature>Route` per feature; each destination is a member (`kmp-navigation`) | `ArticlesRoute.Detail` |
| Mapper | `to<Target>()` extension | `toDomain()`, `toUiModel()` |
| Fake / builder | `Fake<Interface>` / `a<Model>()` | `FakeArticleRepository`, `anArticle()` |
| Packages | mirror the module path | `<base package>.feature.articles.data.remote` |

---

## 4. Never do this

- Import a DTO, entity, `HttpClient` or DAO in a presentation module.
- Return `Flow<Result<…>>` for observed data. Observing never fails; commands return `Result`.
- Write `try`/`catch` outside a data source implementation, or use `runCatching` around suspend calls.
- Name a class after the library it uses (`Ktor…`, `Room…`, `Retrofit…`) or give an implementation any suffix other than `Impl`.
- Call the network from a ViewModel, or put caching logic in a use case.
- Store lists in DataStore, store secrets anywhere except `SecureStore`, or put domain models in routes.
- Show a raw exception message to users, or a backend message without a feature mapper opting in.
- Retry non-idempotent requests (POST/PATCH), or block a request because the connectivity observer says "offline".
- Trust all certificates or skip hostname verification, in any build type.
- Keep navigation or screen state in a global `object`.
- Expose a `var` or a mutable holder (`MutableStateFlow`, `MutableList`, `Channel`, `mutableStateOf`) from a ViewModel, write `!!` in shipped code, or build a Room database anywhere but `DatabaseFactory` (`BugRulesTest`).
- Launch coroutines in `GlobalScope`. Use `viewModelScope` or an injected app scope.
- Import `java.*` or `android.*` in `commonMain` (or `R.string` / Android-only `androidx.*` artifacts). They don't compile for iOS. Use the multiplatform replacement (`kmp-clean-architecture` [Layer responsibilities](../kmp-clean-architecture/SKILL.md#layer-responsibilities)), or an interface in `commonMain` with `actual`s in `androidMain`/`iosMain`.
- Add a library that isn't in [Approved stack](#7-approved-stack), or that doesn't support both Android and iOS, without an ADR.
- Write `public`: it is Kotlin's default. A visibility modifier is there only to narrow (`internal`, `private`, `protected`) ([ADR 0018](../../../docs/adr/0018-public-api-surface.md)).
- Disable a failing lint, Detekt, Konsist or dependency rule without an ADR.
- Park a Detekt finding in a baseline (they stay empty), or leave a `TODO` without its issue link: `TODO(https://github.com/<owner>/<repo>/issues/<n>)`.
- Make a feature declaration public beyond its Koin module, `<feature>Entries` and deep-link parser, or put a collection of `Any` in a public API ([ADR 0018](../../../docs/adr/0018-public-api-surface.md)).
- Ship a public `core` declaration that nothing uses and no test exercises: test it, use it, make it `internal`, or remove it (`DeadCodeTest`, `kmp-module-structure`).

---

## 5. Testing requirements

| Layer | What to test | Where | Skill |
| --- | --- | --- | --- |
| Domain | every use case that has logic | `domain/src/commonTest` | `kmp-unit-testing` |
| Data | repository (success, pagination append, end of list, cache policy, error mapping) and mappers; remote data source impls (success, error envelope, non-envelope error body) | `data/src/commonTest` | `kmp-unit-testing` (fakes) / `kmp-integration-testing` (MockEngine, Room) |
| Domain (forms) | every validator rule, including unicode/emoji/whitespace input | `domain/src/commonTest` | `kmp-unit-testing` |
| Data (DB) | DAO queries and migrations | `core/database`: in-memory Room on device + iOS simulator | `kmp-integration-testing` |
| Presentation | ViewModel state and effects for every event | `presentation/src/commonTest` | `kmp-unit-testing` |
| Presentation (UI) | each screen state renders, user interactions send the right events | `presentation/src/commonTest` (`*UiTest`) | `kmp-ui-testing` |

- Prefer fakes over mocks. Use Mokkery only for types you don't own.
- Assert on public state and effects, not on private calls. The exception is proving something was *not* done, for example no network call while the cache is fresh.
- CI runs the whole JVM gate (`./gradlew check`, which includes the Android host tests) on every PR (`ci` job). iOS simulator tests and the Xcode build run in the `iOS` workflow (macOS: nightly, by hand, and on PRs labelled `ios`; label every PR that changes shared code). On a PR, both device workflows test only the modules the change can break (**kmp-build-logic**, "Affected modules"); nightly runs test everything. Device tests (`connectedAndroidDeviceTest`) run in the `Android device` workflow (an emulator: nightly, by hand, and on PRs labelled `android-device`) or locally before a feature is done.
- Coverage: line floors per layer on the merged report of all shipped modules (validation 90%, domain 95%, data 75%, presentation and core 85%, UI glue measured but not gated) over a 70% whole-report backstop, per-module reports for monitoring only (`kmp-kover-setup`). Write tests for behavior from this table, not for the number.

---

## 6. Definition of done for a feature PR

- [ ] Modules follow `kmp-module-structure`, and the dependency-rule check passes.
- [ ] Code sits where [Where code goes](../kmp-module-structure/SKILL.md#where-code-goes) puts it, and the PR passes its [review checklist](../kmp-module-structure/SKILL.md#review-checklist) (exceptions listed in the PR).
- [ ] Domain has no framework imports. Data DTOs are `internal`, and entities live in `core:database`.
- [ ] All user-visible text comes from resources, and screens use design-system components.
- [ ] The tests from [Testing requirements](#5-testing-requirements) exist and pass on JVM and iOS simulator.
- [ ] Database changes include a migration and a migration test.
- [ ] New route groups are registered in `RouteSerializers.kt` and covered by `RouteSerializersTest`.
- [ ] New modules are added to `coverage/build.gradle.kts` (`kmp-kover-setup`).
- [ ] After adding or rewiring a module, `./gradlew generateModuleGraph` updates the graph in `docs/ARCHITECTURE.md`.
- [ ] `./gradlew check` passes locally (ktlint, Detekt, Android Lint, host tests, module dependency check, Konsist, merged Kover floor, module graph).

---

## 7. Approved stack

Only these are allowed in new code. Anything else needs an ADR (`docs/adr/`) and a version-catalog entry (`kmp-build-logic`). **Scope: foundation only, Kotlin Multiplatform only.** Every library must work in `commonMain` for Android and iOS, or sit behind a `commonMain` interface. The one exception is the Android-shell row below (ADR 0006). Product capabilities (analytics vendors, payments, maps, BLE, ML, remote config, and so on) are deliberately left out. Each one gets added later through an ADR.

"Own …" means an interface in `commonMain` with Android and iOS implementations in this repo, not a third-party library.

| Area | Standard |
| --- | --- |
| Language and async | Kotlin, kotlinx.coroutines, Flow, kotlinx.serialization, KSP2 (Room only), `kotlin.time` + kotlinx-datetime, kotlinx-io |
| Targets | Android (`:androidApp`) + iOS (`iosArm64`, `iosSimulatorArm64`; Compose UI hosted from `iosApp`) |
| Build | Gradle 9 + `build-logic` convention plugins, version catalog, AGP KMP library plugin, type-safe project accessors, per-environment values (dev/qa/prod) generated by build-logic and given to Koin at runtime (ADR 0024) |
| UI | Compose Multiplatform, Material 3 wrapped by an in-house design system and `AppTheme`, stateless composables with hoisted state, JetBrains Lifecycle ViewModel (KMP), Compose animation APIs, Material 3 adaptive window size classes |
| Navigation | Navigation 3 (JetBrains KMP artifacts) with `NavRoute`, an own `Navigator` and `NavigationHost` |
| Images and resources | Coil 3 on the app's own network client, set up once in `:composeApp` (ADR 0037), Compose Multiplatform resources (strings, fonts, drawables, localization) |
| DI | Koin 4.2 + Koin Compiler Plugin (annotations) |
| Networking | Ktor Client (Android: OkHttp engine, iOS: Darwin engine), ContentNegotiation + JSON, Auth bearer + `refreshTokens`, `HttpTimeout`, `HttpRequestRetry`, Logging → Kermit, own `CommonHeaders` plugin, own `BaseResponse` envelope, own `ConnectivityObserver` |
| Persistence | Room 3 + bundled SQLite driver (auto-migrations + migration tests), typed DataStore (`datastore-core-okio` + kotlinx.serialization JSON), local-first repositories |
| Web pages in the app | own `core:webview` ([ADR 0035](../../../docs/adr/0035-core-webview.md)) over `WebView` and `WKWebView`; `androidx.webkit` in its `androidMain` only, for the page's messages |
| Background work | own `BackgroundScheduler` in `core:background` ([ADR 0017](../../../docs/adr/0017-background-work.md)): AndroidX WorkManager in its `androidMain` only (`work-testing` in its device tests), `BGTaskScheduler` (`platform.BackgroundTasks`) in its `iosMain` |
| Security | own `SecureStore` (Keychain / Android Keystore), own `DataCipher` over `cryptography-kotlin` for files and columns with personal data (inside `core:security` only, [ADR 0030](../../../docs/adr/0030-encrypted-storage.md)), optional certificate pinning through the Ktor engines (OkHttp `CertificatePinner`, Darwin `CertificatePinner`) |
| Fingerprint, face or passcode | own `core:unlock` ([ADR 0046](../../../docs/adr/0046-core-unlock.md)) over `LocalAuthentication`; `androidx.biometric` in its `androidMain` only |
| Observability | Kermit; own `CrashReporter`, sent to Firebase Crashlytics by each app shell ([ADR 0051](../../../docs/adr/0051-firebase-crashlytics.md)), with NSExceptionKt for Kotlin crashes on iOS; own `Analytics` interface with a logging-only implementation (a vendor via a later ADR) |
| Testing | kotlin.test, kotlinx-coroutines-test, Kotest assertions, `kotest-property` (property-based tests, ADR 0028), Turbine, hand-written fakes, Mokkery (only for types you don't own), Ktor MockEngine, Compose Multiplatform UI tests (`runComposeUiTest`; on Android the androidx test libraries, ADR 0007), Kover, Konsist, own Gradle dependency-rule check, `org.gradle.test-retry` (one retry on CI, ADR 0008) |
| Quality | ktlint, Detekt, Konsist architecture tests, Android Lint, Lefthook, Conventional Commits |
| CI/CD | GitHub Actions, release-please |
| Docs | Dokka 2, MADR ADRs, Mermaid, own module-graph task |
| Android shell only ([ADR 0006](../../../docs/adr/0006-android-only-libraries-in-the-android-shell.md)) | Chucker (debug builds only), `core-splashscreen`, `profileinstaller` + baseline profiles, Firebase Crashlytics and its two Gradle plugins (iOS: its Swift package in `iosApp`, ADR 0051). Only in `:androidApp` (or `:baselineprofile`), never in shared modules |
