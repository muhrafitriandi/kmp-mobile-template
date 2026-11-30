# SKILLS.md — Building features in the KMP mobile-app-template

This file is the working guide for anyone (engineer or AI coding agent) adding or changing code
in this repository. It describes **how** we build a feature end to end. The reference
implementation is the `articles` feature: copy its shape, not just its ideas.

If a rule here conflicts with code you find, the rule wins; fix the code or raise it in review.

---

## 1. Golden rules

1. **Three layers, three modules per feature:** `domain`, `data`, `presentation`. No `api` module.
2. **Dependencies point inward:** `presentation → domain ← data`. Presentation never sees data. Domain sees nothing but `core:common` and shared domains.
3. **Room is the single source of truth.** The UI reads the database; the network only fills it.
4. **Errors are typed.** Repositories and use cases return `Outcome<T, E>`; exceptions never cross the data boundary. `CancellationException` is always rethrown.
5. **One state, one event entry point, one effect stream per screen.** (`UiState`, `onEvent`, `UiEffect`.)
6. **Constructor injection with Koin annotations only** (Koin 4.2 + Koin Compiler Plugin, graph checked at build time). No `get()`/`inject()` inside classes, no hand-written `module { }` DSL in features, no manual singletons.
7. **Inject time and threads.** Use injected `Clock` and `AppDispatchers`, never `Clock.System` or `Dispatchers.*` in feature code.
8. **No secrets in code or build config.** Tokens go to `SecureStore`.
9. **Every change ships with tests** for the layer it touches (see section 9).

---

## 2. Module map

```text
app/shared                       composition root (@KoinApplication + initKoin, NavDisplay, iOS entry point)
app/android                      Android application (Application class starts Koin with androidContext)
feature/<name>/domain            models, repository interfaces, use cases, errors (pure Kotlin)
feature/<name>/data              repository implementations, API, local data sources, DTOs, mappers
feature/<name>/presentation      screens, ViewModels, UI models, nav entries, strings
feature/<name>/testing           fakes + test builders for the domain contracts (test-only)
domain/<name>, data/<name>       shared business domains used by 2+ features
core/common                      Outcome, AppError, DataError, AppDispatchers, Clock binding
core/network                     HttpClient, safeApiCall
core/database                    AppDatabase, all entities and DAOs (grouped by feature package)
core/datastore                   DataStoreFactory
core/navigation                  Navigator, EntryInstaller, cross-feature route keys
core/presentation                MviViewModel, ObserveEffects
core/designsystem                theme, tokens, components, shared strings
core/testing                     test dispatchers and shared test utilities
```

### Allowed dependencies

| Module | May depend on | Must never depend on |
| --- | --- | --- |
| `feature:x:domain` | `core:common`, shared `domain:*` | any data or presentation module, Ktor, Room, DataStore, Compose, Android/iOS APIs |
| `feature:x:data` | `feature:x:domain`, shared `domain:*`, `core:common`, `core:network`, `core:database`, `core:datastore`, `core:security`, `core:observability` | any presentation module, other `data` modules, Compose |
| `feature:x:presentation` | `feature:x:domain`, shared `domain:*`, `core:common`, `core:navigation`, `core:presentation`, `core:designsystem`, `core:observability` | any `data` module, `core:network`, `core:database`, other features' modules |
| `feature:x:testing` | `feature:x:domain`, `core:common` | anything else; only test source sets may depend on it |
| `core:*` | `core:common` (UI cores may use `core:designsystem`) | feature, domain, data modules |
| `app:shared` | everything (it depends on every feature's `domain`, `data` and `presentation` module so Koin sees all `@Configuration` modules) | — |

The convention plugins and the Gradle dependency-rule check **fail the build** on violations.
Do not work around them; if you need an exception, write an ADR.

---

## 3. Adding a new feature — checklist

Run the scaffold task (`./gradlew scaffoldFeature --name=orders`) or create the modules by hand,
then work layer by layer **from the inside out**:

1. **Domain** (`feature/<name>/domain`)
   - [ ] `model/` — domain models (plain data classes, `kotlin.time.Instant` for time).
   - [ ] `error/<Name>Error.kt` — `sealed interface <Name>Error : AppError` with a `Data(DataError)` case.
   - [ ] `repository/<Name>Repository.kt` — interface: `observe*(): Flow<…>` + suspend commands returning `Outcome`.
   - [ ] `usecase/` — one `@Factory class <Verb><Noun>UseCase` per action, `operator fun invoke`.
   - [ ] `di/<Name>DomainModule.kt` — `@Module @ComponentScan("<package>") @Configuration class`.
   - [ ] Tests for every use case with logic.
2. **Testing support** (`feature/<name>/testing`)
   - [ ] `Fake<Name>Repository` with `MutableStateFlow`s and configurable results.
   - [ ] `a<Model>(...)` builder functions with sensible defaults.
3. **Database** (`core/database`)
   - [ ] Entities and DAO in `core/database/.../<name>/`; register entities in `AppDatabase`.
   - [ ] Bump the database version and add a migration + migration test if this is not the first release.
   - [ ] Add a `@Provides` DAO function in `DatabaseProviders`.
4. **Data** (`feature/<name>/data`)
   - [ ] `remote/<Name>RemoteDataSource.kt` (interface + `Ktor<Name>RemoteDataSource` implementation) + `remote/dto/` (internal, `@Serializable`, `@SerialName` on every field, defaults for optional fields).
   - [ ] `local/<Name>LocalDataSource.kt` (interface + Room implementation).
   - [ ] `local/<Name>…Store.kt` for DataStore metadata/settings, if needed.
   - [ ] `mapper/` — `Dto.toEntity()`, `Entity.toDomain()`.
   - [ ] `repository/<Name>RepositoryImpl.kt` — `@Single internal class`, constructor takes only the remote data source, local data source, stores and `Clock` (all interfaces).
   - [ ] `di/<Name>DataModule.kt` — `@Module @ComponentScan @Configuration class`, with functions only for bindings that need construction logic (DataStore file with a `@Named` qualifier).
   - [ ] Repository tests (MockEngine + fake local storage) and mapper tests.
5. **Navigation** (`core/navigation`)
   - [ ] Add `@Serializable` route keys in `route/<Name>Routes.kt` **only** for destinations other features open.
   - [ ] Register each new key in `routeSavedStateConfiguration`.
6. **Presentation** (`feature/<name>/presentation`)
   - [ ] Per screen, in its own package: `<Screen>Contract.kt` (UiState, UiEvent, UiEffect), `<Screen>ViewModel.kt`, `<Screen>Entry.kt` (stateful), `<Screen>Screen.kt` (stateless).
   - [ ] `model/` UI models + `mapper/` (`Domain.toUiModel()`, `Error.toMessage()`).
   - [ ] `navigation/<Name>EntryInstaller.kt` — `@Single(binds = [EntryInstaller::class])`.
   - [ ] `di/<Name>PresentationModule.kt` — `@Module @ComponentScan @Configuration class`.
   - [ ] Strings in `composeResources/values/strings.xml`.
   - [ ] ViewModel tests (Turbine) and screenshot tests for each screen state.
7. **App wiring** (`app/shared`)
   - [ ] Add `implementation(projects.feature.<name>.domain)`, `.data` and `.presentation` to `app/shared/build.gradle.kts`. Nothing else: `@KoinApplication` loads every `@Configuration` module and the compiler plugin checks the full graph.

---

## 4. Domain layer conventions

- Pure Kotlin. The only framework dependency allowed is `koin-annotations` (`@Factory`, `@Module`, `@ComponentScan`, `@Configuration`); never Koin runtime APIs (`get()`, `KoinComponent`).
- **Models** describe the business, not the API or the screen. No `@Serializable`, no `@Entity`, no UI formatting.
- **Repository interfaces** follow the offline-first contract:
  - `fun observeX(): Flow<…>` — reads the local source of truth, never fails, emits immediately.
  - `suspend fun refresh(...)`, `suspend fun loadNextPage()`, `suspend fun save(...)` — commands returning `Outcome<…, <Name>Error>`. Results reach the UI through the observed flows.
- **Use cases** hold business rules (filtering, validation, combining repositories). A ViewModel may call a trivial pass-through use case; it never calls a repository implementation.
- **Errors**: business failures are their own cases (`data object SubscriptionRequired`); technical ones wrap `DataError`.

```kotlin
@Factory
class ObserveArticleFeedUseCase(private val repository: ArticleRepository) {
    operator fun invoke(): Flow<ArticleFeed> =
        combine(repository.observeArticles(), repository.observeEndReached()) { articles, endReached ->
            ArticleFeed(articles.filter { it.title.isNotBlank() }, endReached)
        }.distinctUntilChanged()
}
```

---

## 5. Data layer conventions

### 5.1 Remote (API)
- One `internal interface <Name>RemoteDataSource` per backend resource, implemented by `@Factory internal class Ktor<Name>RemoteDataSource(client: HttpClient)`; relative paths only (base URL comes from `core:network` config).
- The repository depends on the interface, never on `HttpClient` or the Ktor class.
- Functions return DTOs and throw on failure. **All** calls are wrapped in `safeApiCall { }` inside the repository — that is the only place exceptions become `DataError`.
- DTOs: `internal`, `@Serializable`, `@SerialName` on every property, defaults for anything optional. Never expose a DTO outside the data module.

### 5.2 Local database (Room 3)
- Entities store primitives (epoch millis, not `Instant`); keep an explicit `position` column when server order matters.
- DAO reads for UI return `Flow`; one-shot reads and writes are `suspend`.
- Multi-step writes are `@Transaction` DAO functions (e.g. `replaceAll`, `appendPage`).
- Access the DAO through a `<Name>LocalDataSource` interface so repository tests use a fake.

### 5.3 Pagination (page- or cursor-based APIs)
The standard pattern is **offline-first pagination with Room as the source of truth**:

1. The repository exposes `observeItems(): Flow<List<T>>` and `observeEndReached(): Flow<Boolean>` from Room.
2. `refresh()` fetches page 1 and **replaces** the cache; `loadNextPage()` fetches the stored next page and **appends**.
3. The next-page pointer (`nextPage` or `nextCursor`) and `endReached` live in a page-state table written **in the same transaction** as the items.
4. A `Mutex` in the repository serialises refresh and load-more.
5. The ViewModel ignores `LoadMore` while refreshing, while already loading, when the list is empty, or when the end is reached.
6. The screen triggers `LoadMore` when the last visible item is within 5 items of the end (`LoadMoreWhenNearEnd`).

Use AndroidX Paging 3 only if a feature needs very large lists with placeholders and someone has verified its KMP + Room 3 support for our versions; write an ADR first.

### 5.4 DataStore
- One file per feature: `"<feature>.preferences_pb"`, provided once with a feature-private qualifier (`@ArticlesPreferences`).
- For small settings and metadata only (last refresh time, user toggles). Lists of records go to Room. Secrets go to `SecureStore`.
- Key names are a storage format: never rename a key without a migration.
- Wrap DataStore in a small interface (`ArticleCacheStore`) so the repository can be tested with a fake.

### 5.5 Repository implementation
```kotlin
@Single // one instance (it owns the pagination Mutex); binds to ArticleRepository automatically
internal class ArticleRepositoryImpl(
    private val remote: ArticleRemoteDataSource,
    private val local: ArticleLocalDataSource,
    private val cache: ArticleCacheStore,
    private val clock: Clock,
) : ArticleRepository { /* see feature/articles/data */ }
```
- Caching policy (TTL, refresh-if-stale) lives here, with constants in a `companion object`.
- Mapping: `Dto.toEntity()` on write, `Entity.toDomain()` on read, nothing else crosses the boundary.

---

## 6. Presentation layer conventions

Each screen has four files in its own package:

| File | Responsibility |
| --- | --- |
| `<Screen>Contract.kt` | `data class <Screen>UiState`, `sealed interface <Screen>UiEvent`, `sealed interface <Screen>UiEffect` |
| `<Screen>ViewModel.kt` | extends `MviViewModel`; depends on use cases only |
| `<Screen>Entry.kt` | the only composable that knows the ViewModel and `Navigator`; collects state and effects |
| `<Screen>Screen.kt` | stateless: `(state, onEvent)` in, UI out; previewable and screenshot-testable |

Rules:
- **State** is immutable and complete. Derived flags (`isInitialLoading`, `isEmpty`) are computed properties.
- **Events** are user intentions (`Refresh`, `LoadMore`, `ArticleClicked(id)`), not UI mechanics.
- **Effects** are one-off: navigation and messages. Collect them with `ObserveEffects`.
- **Errors**: full-screen when nothing is cached; a snackbar message when cached content is visible.
- **Strings** come from Compose resources (`Res.string.*`); never hard-code user-visible text.
- **UI models** are formatted for display (dates, bylines) in `mapper/`, never in composables.
- Use design-system components; raw Material 3 only inside `core:designsystem`.

### Navigation
- Other features navigate with `navigator.goTo(SomeRoute(id))` using keys from `core:navigation`.
- Screens used only inside a feature keep `internal` keys in that feature's presentation module.
- Keys carry IDs and primitives only.
- Register screens via an `EntryInstaller` declared `@Single(binds = [EntryInstaller::class])`; create ViewModels with `koinViewModel<T>()` inside the entry so they are scoped to the back-stack entry (pass arguments with `parametersOf(...)` and `@InjectedParam`).

---

## 7. Dependency injection (Koin 4.2 annotations + Koin Compiler Plugin)

Every Gradle module has exactly one Koin module class:

```kotlin
@Module
@ComponentScan("com.company.app.feature.articles.data") // the module's root package
@Configuration                                           // auto-loaded by @KoinApplication
class ArticlesDataModule { /* @Single/@Factory functions only for construction logic */ }
```

| Need | Use |
| --- | --- |
| Stateless class (use case, data source) | `@Factory` on the class |
| One instance for the app's lifetime (repository, store, client) | `@Single` on the class (binds to the class and all its supertypes) |
| Bind only to specific types | `@Single(binds = [MyInterface::class])` |
| Construction logic (HttpClient, database, DataStore file) | `@Single` / `@Factory` function inside the module class |
| Platform-specific binding | annotated class or top-level function in `androidMain` / `iosMain`, same package |
| ViewModel | `@KoinViewModel` on the class; `koinViewModel<T>()` in the nav entry |
| Two bindings of the same type | `@Named("<feature>.<thing>")` on the definition and the parameter |
| Runtime-only types (Android `Context`) | `@Provided` on the parameter; registered by `androidContext(...)` |
| Collect implementations (nav entries) | `@Single(binds = [EntryInstaller::class])` + `getKoin().getAll<EntryInstaller>()` in the app |

- The compile-time check runs at `@KoinApplication` in `app:shared`: a missing binding fails the build.
- Never call `get()`, `inject()` or implement `KoinComponent` in feature code; take dependencies in the constructor.
- Build-config values (`*Config` objects generated by `template.config`) are read **only** in Koin module functions; classes receive plain constructor parameters.
- Tests construct classes directly with fakes; they do not start Koin.

---

## 8. Error-handling flow

```text
Ktor exception ──safeApiCall──▶ DataError ──repository──▶ <Name>Error.Data(DataError)
                                                    │
                                        use case passes Outcome through (or adds business errors)
                                                    │
                     ViewModel ──toMessage()──▶ StringResource ──▶ full-screen error or snackbar
```

Never catch `Exception` in ViewModels or use cases. Never show raw exception messages to users.

---

## 9. Testing requirements

| Layer | What to test | Tools | Where |
| --- | --- | --- | --- |
| Domain | every use case with logic | kotlin.test, coroutines-test, fakes from `feature:x:testing` | `domain/src/commonTest` |
| Data | repository: success, pagination append, end-of-list, cache policy, error mapping; mappers | Ktor `MockEngine`, fake local sources, fixed `Clock` | `data/src/commonTest` |
| Data (DB) | DAO queries and migrations | in-memory Room on the Android host | `core/database/src/androidHostTest` |
| Presentation | ViewModel state and effects for each event; screen states | Turbine, `StandardTestDispatcher` + `Dispatchers.setMain`; Roborazzi | `presentation/src/commonTest`, `androidHostTest` |

- Prefer fakes over mocks. Use Mokkery only for types you do not own.
- Assert on public state and effects, not on private calls, except to prove something was *not* done (e.g. no network call while the cache is fresh).
- Tests run in CI on the JVM host for every PR and on an iOS simulator target for shared modules.

---

## 10. Naming

| Thing | Pattern | Example |
| --- | --- | --- |
| Domain model | noun | `Article`, `ArticleFeed` |
| Repository | `<Noun>Repository` / `<Noun>RepositoryImpl` | `ArticleRepository` |
| Use case | `<Verb><Noun>UseCase` | `LoadMoreArticlesUseCase` |
| Remote source | `<Noun>RemoteDataSource` / `Ktor<Noun>RemoteDataSource` | `ArticleRemoteDataSource` |
| Koin module | `<Feature><Layer>Module` | `ArticlesDataModule` |
| DTO / entity | `<Noun>Dto` / `<Noun>Entity` | `ArticleDto`, `ArticleEntity` |
| Local source | `<Noun>LocalDataSource` | `ArticleLocalDataSource` |
| UI state / event / effect | `<Screen>UiState` / `UiEvent` / `UiEffect` | `ArticleListUiState` |
| Composables | `<Screen>Entry` (stateful), `<Screen>Screen` (stateless) | `ArticleListEntry` |
| Route key | `<Destination>Route` | `ArticleDetailRoute` |
| Mapper | `to<Target>()` extension | `toDomain()`, `toUiModel()` |
| Packages | mirror the module path | `com.company.app.feature.articles.data.remote` |

---

## 11. Never do this

- Import a DTO, entity, `HttpClient` or DAO in a presentation module.
- Return `Flow<Outcome<…>>` for observed data (observe never fails; commands return `Outcome`).
- Call the network from a ViewModel or put caching logic in a use case.
- Store lists in DataStore, secrets anywhere except `SecureStore`, or domain models in route keys.
- Launch coroutines in `GlobalScope`; use `viewModelScope` or an injected app scope.
- Add a library without checking the approved stack (decision document) and the version catalog.
- Disable a failing lint, Detekt or dependency rule without an ADR.

---

## 12. Definition of done for a feature PR

- [ ] Modules follow section 2; the dependency-rule check passes.
- [ ] Domain has no framework imports; data DTOs and entities are `internal` or in `core:database`.
- [ ] All user-visible text comes from resources; screens use design-system components.
- [ ] Tests from section 9 exist and pass on JVM and iOS simulator.
- [ ] Database changes include a migration and migration test.
- [ ] New shared routes are registered in `routeSavedStateConfiguration`.
- [ ] `./gradlew check` passes locally (ktlint, Detekt, Lint, Konsist, tests).

---

## 13. Approved stack

Use only these for new code. Anything else needs an ADR and an entry in the version catalog.
"Own …" means an interface in `commonMain` with Android and iOS implementations in this repo, not a third-party library.

| Area | Standard |
| --- | --- |
| Language and async | Kotlin, kotlinx.coroutines, Flow, kotlinx.serialization, KSP2 (Room only), kotlinx-datetime 0.8 + `kotlin.time`, kotlinx-io (binary I/O and file system) |
| UI | Compose Multiplatform 1.12, Material 3 under an in-house design system and `AppTheme`, stateless composables + hoisted state, AndroidX Lifecycle ViewModel (KMP), Compose animation APIs |
| Navigation | Navigation 3 (including its deep links); own-domain App Links + Universal Links |
| Images and resources | Coil 3 (incl. transformations), Compose vector resources for SVG, Compose Multiplatform resources for fonts, strings, localization and resources; Android 12+ dynamic color on Android only |
| Small UI pieces | in-house shimmer modifier, own expect/actual WebView, hand-drawn Canvas charts |
| DI | Koin 4.2 + Koin Compiler Plugin (annotations) |
| Networking | Ktor Client (REST, SSE, WebSockets), Auth bearer + `refreshTokens`, `HttpRequestRetry`, Logging → Kermit, engine-level certificate pinning, MockEngine; OpenAPI spec + openapi-generator (multiplatform) for DTOs; own connectivity monitor |
| Persistence | Room 3 + bundled SQLite driver (auto-migrations + migration tests), DataStore 1.2, in-memory `StateFlow` caches, local-first repositories, in-house outbox sync, platform backup rules, OS file protection (no SQLCipher) |
| Security | in-house `SecureStore` (Keychain/Keystore), AppAuth behind `AuthClient`, JWT decode with stdlib + serialization, platform crypto via expect/actual, own biometrics, Play Integrity + App Attest, OWASP MASVS + MobSF |
| Platform | Objective-C export + SKIE, Kotlin SwiftPM import, injected `AppDispatchers`, own interfaces for background work (WorkManager / BGTaskScheduler), permissions, file and photo picking, file management, location, camera (platform via interop), push (FCM/APNs), local notifications; AndroidX Lifecycle for app lifecycle |
| Testing | kotlin.test, Kotest assertions, hand-written fakes, Turbine, Compose Multiplatform UI tests, Maestro, Roborazzi, Kover, Konsist, own Gradle dependency-rule check |
| Quality | ktlint, Detekt 1.23 (+ custom rules), SonarQube/SonarCloud for duplication, Lefthook, Conventional Commits, Danger, Renovate |
| Observability | Kermit 2.2; Firebase Crashlytics for crashes and non-fatals behind an own `CrashReporter` interface (Android SDK + iOS SDK via SwiftPM, Kermit → Crashlytics log writer); Firebase Performance Monitoring behind an own `PerformanceTracer` interface (custom traces, automatic HTTP and startup traces from the platform SDKs); own `Analytics` interface + adapters |
| CI/CD | GitHub Actions, Fastlane, GitHub dependency graph + alerts, Play internal testing + TestFlight, release-please |
| Docs | Dokka 2, MADR ADRs, Mermaid, own module-graph task |
| Product capabilities | Firebase Remote Config, own `FeatureFlags`, Firebase A/B Testing, RevenueCat KMP, platform maps, ML Kit + VisionKit scanning, platform PDF and zip APIs, Kable (BLE) |
