---
name: kmp-di-koin
description: |
  Koin dependency injection for this Kotlin Multiplatform (Android + iOS) template - Koin annotations with the Koin Compiler Plugin (compile-time checked graph): one @Module @ComponentScan @Configuration class per Gradle module, @Single/@Factory/@KoinViewModel on classes, provider functions for construction logic, platform bindings in androidMain/iosMain, @KoinApplication in :composeApp, and starting Koin once per platform. Use this skill whenever setting up Koin, adding a binding, creating a module's DI class, injecting a ViewModel, providing a platform-specific dependency, fixing a missing-binding build error, or starting Koin from Android or iOS. Trigger on phrases like "Koin", "DI", "dependency injection", "inject", "@Single", "@Factory", "@KoinViewModel", "@Module", "@ComponentScan", "@Configuration", "@KoinApplication", "koinViewModel", "startKoin", "binding", or "qualifier".
---

# KMP Dependency Injection (Koin annotations)

Koin 4.2 + the Koin Compiler Plugin (see `kmp-mobile-app-template` §Approved stack). The `koin` convention plugin from `kmp-build-logic` sets it up. Because the full graph is checked **at build time** in `:composeApp`, a missing binding fails the build instead of crashing at runtime.

> API details (exact start function, plugin options) are confirmed when roadmap Phase 5 is implemented. Update this skill if the real API differs.

---

## Principles

- **Constructor injection only.** Classes take their dependencies as constructor parameters. Feature code never calls `get()`/`inject()` and never implements `KoinComponent`.
- **Every Gradle module has exactly one Koin module class**, named `<Feature><Layer>Module` (or `Core<Name>Module`).
- **No hand-written `module { }` DSL.** Use annotations everywhere.
- **Tests don't start Koin.** They construct classes directly with fakes.

---

## The module class

```kotlin
@Module
@ComponentScan("com.yandey.kmplate.feature.articles.data") // the module's root package
@Configuration                                              // auto-loaded by @KoinApplication
class ArticlesDataModule {
    // only provider functions for bindings that need construction logic
}
```

## Choosing an annotation

| Need | Use |
| --- | --- |
| Stateless class (use case, data source, mapper with deps) | `@Factory` on the class |
| One instance for the app's lifetime (repository, store, client) | `@Single` on the class (binds to the class and all its supertypes) |
| Bind only to specific types | `@Single(binds = [MyInterface::class])` |
| Construction logic (HttpClient, database, DataStore file) | a `@Single` / `@Factory` function inside the module class |
| Platform-specific binding | an annotated class or top-level function in `androidMain` / `iosMain`, in the same package |
| ViewModel | `@KoinViewModel` on the class; `koinViewModel<T>()` in the nav entry |
| Two bindings of the same type | `@Named("<feature>.<thing>")` on the definition and on the parameter |
| Runtime-only type (Android `Context`) | `@Provided` on the parameter, registered via `androidContext(...)` |
| Navigation arguments for a ViewModel | `@InjectedParam` on the parameter + `koinViewModel { parametersOf(id) }` |
| Collecting implementations (request headers) | `@Single(binds = [HeaderProvider::class])` + `getAll<HeaderProvider>()` in the `core:network` HttpClient provider (`kmp-network`). Navigation entries are not collected through Koin: `:composeApp` calls each feature's `<feature>Entries(navigator)` (`kmp-navigation`) |

```kotlin
@Single // owns the pagination Mutex → one instance; binds to ArticleRepository
internal class ArticleRepositoryImpl(
    private val remote: ArticleRemoteDataSource,
    private val local: ArticleLocalDataSource,
    private val clock: Clock,
) : ArticleRepository

@KoinViewModel
class ArticleDetailViewModel(
    @InjectedParam private val articleId: String,
    private val observeArticle: ObserveArticleUseCase,
) : MviViewModel<ArticleDetailUiState, ArticleDetailUiEvent, ArticleDetailUiEffect>(ArticleDetailUiState())
```

### Construction logic and build config

```kotlin
@Module @ComponentScan("com.yandey.kmplate.core.network") @Configuration
class CoreNetworkModule {
    @Single
    fun httpClient(engine: HttpClientEngine, tokens: SecureStore): HttpClient =
        createHttpClient(engine, baseUrl = NetworkConfig.BASE_URL, tokens = tokens)
}
```

Build-config values (BuildKonfig `*Config` objects) are read **only** inside Koin provider functions. Classes receive plain constructor parameters.

### Platform bindings

Annotate the platform class (or a top-level provider function) in `androidMain`/`iosMain`. The common code depends on the `commonMain` interface only.

```kotlin
// core:network — androidMain
@Single fun httpClientEngine(): HttpClientEngine = OkHttp.create()
// core:network — iosMain
@Single fun httpClientEngine(): HttpClientEngine = Darwin.create()
```

---

## App root (`:composeApp`)

`:composeApp` depends on every feature's `domain`, `data` and `presentation` module. The `@KoinApplication` class loads every `@Configuration` module it can see, and the compiler plugin checks the whole graph there.

```kotlin
// :composeApp — commonMain
@KoinApplication
object KmplateApp

fun initKoin(config: KoinAppDeclaration? = null) {
    startKoin<KmplateApp> { config?.invoke(this) }
}
```

### Android (`:androidApp`)

```kotlin
class KmplateApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin { androidContext(this@KmplateApplication) }
    }
}
```

### iOS (`iosApp/iOSApp.swift`)

```swift
@main
struct iOSApp: App {
    init() { InitKoinKt.doInitKoin(config: nil) }
    var body: some Scene { WindowGroup { ContentView() } }
}
```

Kotlin/Native puts top-level functions on `<File>Kt` and adds a `do` prefix to names that start with `init`. Swift doesn't see default arguments, so pass `config: nil`.

**Start Koin exactly once per platform**: in `Application.onCreate` on Android and `App.init` on iOS. Never start it in `MainViewController()` or a composable, because those can run more than once and a second `startKoin` throws.

---

## Injecting into the UI

ViewModels are created only in the screen's `Entry` composable, so they are scoped to the back-stack entry (see `kmp-navigation`, `kmp-presentation-mvi`):

```kotlin
@Composable
internal fun ArticleDetailEntry(key: ArticleDetailRoute, navigator: Navigator) {
    val viewModel = koinViewModel<ArticleDetailViewModel> { parametersOf(key.articleId) }
    // …
}
```

Never pass a ViewModel down the tree, and never call `koinInject()` in a stateless `Screen` composable.

---

## Checklist: DI for a new module

- [ ] The module applies the `koin` convention plugin (`cmp.feature` applies it automatically).
- [ ] It has one `@Module @ComponentScan("<root package>") @Configuration class <Name>Module`.
- [ ] Classes are annotated `@Single` / `@Factory` / `@KoinViewModel`, and provider functions are added only for construction logic.
- [ ] Platform bindings exist in **both** `androidMain` and `iosMain`.
- [ ] The module is a dependency of `:composeApp`, and `./gradlew :composeApp:build` passes (graph check).
