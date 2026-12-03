---
name: kmp-di-koin
description: |
  Koin dependency injection for this Kotlin Multiplatform (Android + iOS) template - Koin annotations with the Koin Compiler Plugin (compile-time checked graph): one @Module @ComponentScan @Configuration class per Gradle module that binds something, @Single/@Factory/@KoinViewModel on classes, provider functions for construction logic, platform bindings in androidMain/iosMain (classes and top-level functions), @Provided Context, qualifier constants, list injection of multibindings, @KoinApplication + startKoin<T> in :composeApp, and starting Koin once per platform. Use this skill whenever setting up Koin, adding a binding, creating a module's DI class, injecting a ViewModel, providing a platform-specific dependency, fixing a missing-binding build error, or starting Koin from Android or iOS. Trigger on phrases like "Koin", "DI", "dependency injection", "inject", "@Single", "@Factory", "@KoinViewModel", "@Module", "@ComponentScan", "@Configuration", "@KoinApplication", "koinViewModel", "startKoin", "binding", "KOIN-D001", or "qualifier".
---

# KMP Dependency Injection (Koin annotations)

Koin 4.2 + the Koin Compiler Plugin 1.2 (see `kmp-mobile-app-template` §Approved stack). The `koin` convention plugin from `kmp-build-logic` sets it up. The graph is checked **at build time**: a missing binding fails compilation with `[Koin][KOIN-D001] Missing dependency: <type>` instead of crashing at runtime.

> Confirmed in roadmap Phase 5 against the real artifacts. The live code: `core/*/…/di/*Module.kt`, `composeApp/…/di/`.

---

## Principles

- **Constructor injection only.** Classes take their dependencies as constructor parameters. Production code never calls `get()`/`inject()` and never implements `KoinComponent` (only tests call `get()`).
- **A Gradle module with bindings has exactly one Koin module class**, named `<Feature><Layer>Module` or `Core<Name>Module`. A module with nothing to bind (`core:database` before `AppDatabase`, `core:datastore`, whose factories features call) gets no `koin` plugin and no empty module class: it gets both with its first binding.
- **No hand-written `module { }` DSL.** Annotations everywhere.
- **Tests don't start Koin**, except the one graph test in `:composeApp` (`KoinGraphTest`). Every other test constructs classes directly with fakes.

---

## Artifacts and imports

Module build files never add Koin artifacts by hand (except `koin-android`); the convention plugins do:

| Artifact | Added by | Provides |
| --- | --- | --- |
| `io.insert-koin:koin-core` + `koin-annotations` | `koin` plugin (with the Koin Compiler Plugin) | `@Module`, `@Single`, `@Factory`, `@KoinViewModel`, `@Named`, `@InjectedParam`, `@Provided`, `parametersOf` |
| `io.insert-koin:koin-compose-viewmodel` | `cmp.feature` | `koinViewModel()`: import `org.koin.compose.viewmodel.koinViewModel` |
| `io.insert-koin:koin-android` | `:androidApp` (and `:composeApp`'s `androidDeviceTest` for `KoinGraphTest`) | `androidContext(...)` when Koin starts |

Common code never imports the Android-only `org.koin.androidx.*` APIs (`org.koin.androidx.compose.koinViewModel` and friends): they don't exist on iOS.

---

## How the compiler plugin works (verified facts)

| Fact | Consequence |
| --- | --- |
| `compileSafety` (on by default) checks every definition's dependencies; dependencies bound in another Gradle module are accepted there and checked where Koin starts | A module compiles on its own; the full graph is checked in `:composeApp` |
| `strictSafety` turns itself on in the module that calls `startKoin` | `:composeApp` re-checks the whole graph on every build, incremental or not |
| Annotated **top-level functions** in `androidMain`/`iosMain` are definitions, found by `@ComponentScan` | Platform bindings need no `expect`/`actual` module class |
| `@Single` / `@Factory` on a **class** registers the class **and every interface it implements** | `AppDispatchersImpl` with plain `@Single` resolves as `AppDispatchers`; no `binds` needed |
| A provider **function** is registered only under its declared return type | A function returning a concrete type needs `binds` to be found as an interface |
| A `List<T>` parameter receives every binding of `T` | Multibindings like `HeaderProvider` need no registry (plain `@Single` classes are included) |
| `skipDefaultValues = true`: a parameter with a default value is not injected | iOS `SecureStoreImpl(service = …)` uses its default |
| Start function: `org.koin.plugin.module.dsl.startKoin<T>(config)` with `@KoinApplication object T` | The plugin adds every `@Configuration` module `:composeApp` can see |
| Warns when Kotlin is newer than the versions it has verified (2.4.21 vs 2.4.20 today) | Upgrade the plugin together with Kotlin |

---

## The module class

```kotlin
@Module
@ComponentScan("com.yandey.kmplate.core.network") // the Gradle module's root package
@Configuration                                     // loaded by @KoinApplication
class CoreNetworkModule {
    // only provider functions for bindings that need construction logic
    @Single
    fun networkConfig(): NetworkConfig = NetworkConfig.fromBuildKonfig()   // the only BuildKonfig read

    @Single(binds = [HeaderProvider::class])
    fun clientIdHeaderProvider(config: NetworkConfig): ClientIdHeaderProvider = ClientIdHeaderProvider(config.clientId)

    @Single
    fun httpClient(engine: HttpClientEngine, config: NetworkConfig, headerProviders: List<HeaderProvider>, tokens: TokenProvider, logger: Logger) =
        createHttpClient(engine, config, headerProviders, tokens, logger)
}
```

## Choosing an annotation

| Need | Use |
| --- | --- |
| Stateless class (use case, data source, mapper with deps) | `@Factory` on the class |
| One instance for the app's lifetime, or anything holding state (repository, store, client, a `Mutex`) | `@Single` on the class |
| Implement an interface (`XImpl : X`) | plain `@Single` / `@Factory`: the interface is bound automatically |
| Construction logic (HttpClient, database, DataStore file, BuildKonfig values) | a `@Single` / `@Factory` function inside the module class, returning the type consumers ask for |
| A provider function that joins a multibinding | return the **concrete** type with `binds = [Interface::class]`. Two functions returning the interface itself would collide |
| Platform-specific binding | an annotated class or top-level function in `androidMain` / `iosMain`, inside the scanned package |
| ViewModel | `@KoinViewModel` on the class; `koinViewModel<T>()` in the nav entry |
| Two bindings of the same type | `@Named(KoinQualifiers.X)` on the definition and the parameter. Qualifier names are constants (`KoinQualifiers` in `core:common`, e.g. `APP_SCOPE`), never literals |
| Runtime-only type (Android `Context`) | `@Provided` on the parameter, registered with `androidContext(...)` when Koin starts |
| Navigation arguments for a ViewModel | `@InjectedParam` on the parameter + `koinViewModel { parametersOf(id) }` |
| Collecting implementations (request headers) | `@Single` on each implementing class (or `binds` on a provider function) + a `List<HeaderProvider>` parameter. Navigation entries are not collected through Koin: `:composeApp` calls each feature's `<feature>Entries(navigator)` (`kmp-navigation`) |

### When `binds` is needed

Only in two cases:
1. **A provider function** whose return type is concrete but must also be found as an interface: `@Single(binds = [HeaderProvider::class]) fun clientIdHeaderProvider(config): ClientIdHeaderProvider`.
2. **A class with several interfaces** that should be injectable as only some of them (`binds` replaces the automatic list).

On a class with one interface, `binds` changes nothing: leave it out. `binds` never hides the class itself (`SecureStoreImpl` stays injectable). "Depend on the interface, not the `Impl`" is a convention, enforced by Konsist from Phase 7.

### Coming from the Koin DSL

The template uses no `module { }` DSL. Each DSL form has an annotation equivalent:

| DSL | Annotation | When |
| --- | --- | --- |
| `singleOf(::Impl) { bind<Interface>() }` | `@Single` on `Impl` | one instance for the app's lifetime, or anything holding state |
| `viewModelOf(::MyViewModel)` | `@KoinViewModel` on the class, created with `koinViewModel()` in the screen's `Entry` | scoped to the back-stack entry |
| `factoryOf(::Impl)` | `@Factory` on `Impl` | a new instance per injection; stateless classes (use cases, data sources) |
| `single { … }` / `factory { … }` (setup code, qualifiers) | a `@Single` / `@Factory` function in the module class, `@Named(KoinQualifiers.X)` | construction logic, more than one binding of a type |

```kotlin
@Single // owns the pagination Mutex → one instance; ArticleRepository is bound automatically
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

### Platform bindings

```kotlin
// core:network — androidMain
@Single
fun deviceInfo(@Provided context: Context): DeviceInfo = currentDeviceInfo(appVersion = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty())

// core:network — iosMain
@Single
fun deviceInfo(): DeviceInfo = currentDeviceInfo(appVersion = NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: "")

// core:security — androidMain / iosMain (SecureStore is bound automatically)
@Single
class SecureStoreImpl(@Provided context: Context, private val dispatchers: AppDispatchers) : SecureStore
```

Common code depends on the `commonMain` type only. Both platforms must bind it, or that platform's compilation fails.

---

## What the foundation binds (Phase 5)

| Module | Bindings |
| --- | --- |
| `core:common` | `AppDispatchers`, `Clock` (`Clock.System`), `@Named(APP_SCOPE) CoroutineScope` (SupervisorJob + default dispatcher) |
| `core:observability` | `Logger` (min severity per environment from BuildKonfig: Debug / Info / Warn), `CrashReporter`, `Analytics` |
| `core:network` | `NetworkConfig`, `HttpClientEngine`, 4 `HeaderProvider`s, `DeviceInfo` (platform), `ConnectivityObserver` (platform), `HttpClient` |
| `core:security` | `SecureStore` (platform) |
| `:composeApp` | `SignedOutTokenProvider` → `TokenProvider`: no authentication yet, so no `Authorization` header. An auth feature binds its own `TokenProvider` and deletes this class |

---

## App root (`:composeApp`)

`:composeApp` depends on every module that contributes definitions (`implementation`), because the graph is checked where Koin starts.

```kotlin
// di/KmplateApp.kt
@KoinApplication
object KmplateApp

// di/InitKoin.kt (the file name is what Swift sees: InitKoinKt)
fun initKoin(config: KoinAppDeclaration? = null) {
    startKoin<KmplateApp>(config)   // org.koin.plugin.module.dsl.startKoin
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

Registered with `android:name=".KmplateApplication"` in the manifest. `:androidApp` depends on `koin-android` for `androidContext`.

### iOS (`iosApp/iOSApp.swift`)

```swift
@main
struct iOSApp: App {
    init() { InitKoinKt.doInitKoin(config: nil) }
    var body: some Scene { WindowGroup { ContentView() } }
}
```

Kotlin/Native puts top-level functions on `<File>Kt` and adds a `do` prefix to names that start with `init`. Swift doesn't see default arguments, so pass `config: nil`.

**Start Koin exactly once per platform**: in `Application.onCreate` on Android and `App.init` on iOS. Never in `MainViewController()` or a composable, because those can run more than once and a second `startKoin` throws.

### Graph test

`composeApp/src/androidDeviceTest/…/KoinGraphTest` starts the real graph with `androidContext` on a device and resolves every foundation binding, the header provider count and the shared singletons. Add a line when a module adds a binding that nothing in the app resolves yet.

---

## Injecting into the UI

ViewModels are created only in the screen's `Entry` composable, so they are scoped to the back-stack entry (see `kmp-navigation`, `kmp-presentation-mvi`):

```kotlin
@Composable
internal fun ArticleDetailEntry(route: ArticlesRoute.Detail, navigator: Navigator) {
    val viewModel = koinViewModel<ArticleDetailViewModel> { parametersOf(route.articleId) }
    // …
}
```

Never pass a ViewModel down the tree, and never call `koinInject()` in a stateless `Screen` composable.

A `SavedStateHandle` constructor parameter (process death, `kmp-presentation-mvi`) is not bound by any module: Koin supplies the handle of the ViewModel's back-stack entry when `koinViewModel()` creates it, on both platforms. No template ViewModel uses one yet, so the first one that does confirms it with `./gradlew :composeApp:assemble` (graph check) and a run on each platform.

---

## Checklist: DI for a new module

- [ ] The module applies the `koin` convention plugin (`cmp.feature` applies it automatically) once it has something to bind.
- [ ] It has one `@Module @ComponentScan("<root package>") @Configuration class <Name>Module`.
- [ ] Classes are annotated `@Single` / `@Factory` / `@KoinViewModel` (no `binds` on a class with one interface); provider functions only for construction logic.
- [ ] Platform bindings exist in **both** `androidMain` and `iosMain`.
- [ ] Qualifiers use `KoinQualifiers` constants.
- [ ] The module is an `implementation` dependency of `:composeApp`, and `./gradlew :composeApp:assemble` passes (graph check).