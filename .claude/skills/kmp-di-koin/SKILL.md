---
name: kmp-di-koin
description: |
  Koin dependency injection for this KMP (Android + iOS) project - Koin annotations with the Koin Compiler Plugin (compile-time checked graph): one AppModule in :composeApp scanning the root package (no module class per module), @Single/@Factory/@KoinViewModel, public binding functions in each module's di package, internal bindings as classes, platform bindings, @Provided, @InjectedParam, qualifiers, list injection, starting Koin once per platform, the runtime graph test (KoinGraphContractTest), and porting a Koin DSL setup. Use it when setting up Koin, adding a binding or a binding function, injecting a ViewModel, providing a platform dependency, fixing a missing-binding build error, or starting Koin on Android or iOS. Trigger on "Koin", "DI", "dependency injection", "inject", "@Single", "@Factory", "@KoinViewModel", "@Module", "@ComponentScan", "@KoinApplication", "koinViewModel", "koinInject", "startKoin", "initKoin", "KOIN-D001", "singleOf", "viewModelOf", "module {", or "qualifier".
---

# KMP Dependency Injection (Koin annotations)

Koin + the Koin Compiler Plugin (see `kmp-project-conventions` [Approved stack](../kmp-project-conventions/SKILL.md#7-approved-stack)). The `koin` convention plugin from `kmp-build-logic` sets it up. The graph is checked **at build time**: a missing binding fails compilation with `[Koin][KOIN-D001] Missing dependency: <type>` instead of crashing at runtime.

> For where ViewModels are created, see **kmp-presentation-mvi** and **kmp-navigation**; for what each layer binds, **kmp-data-layer** and **kmp-network**; for modules and plugins, **kmp-module-structure** and **kmp-build-logic**.

Rules in this skill carry a level, so you know which ones are negotiable:

| Tag | Meaning |
|---|---|
| **[DI]** | General dependency-injection practice: true with any container |
| **[KMP]** | What changes because the graph must work on Android **and** iOS |
| **[Project]** | A mandatory rule of this project, often enforced by the build (the Koin Compiler Plugin's graph check, `KoinGraphTest`) |

How to read its examples:
- **`(live code)`** marks the Koin files of `core:*` and `:composeApp`, which every project keeps (`core/*/…/di/*Bindings*.kt` and `composeApp/…/di/`). In code, `<base package>` stands for your project's root package.
- **`articles`** examples come from the reference feature. A project builds its first feature from it, then deletes it; the examples stay valid as the shape to copy. The pattern holds for every feature.
- Every other name is **illustrative**.

Versions in use when this skill was last checked: Koin 4.2.2 (`koin` in the catalog), Koin Compiler Plugin 1.2.4 (`koin-compiler-plugin`; 1.2.4 is the first that registers a binding function of another Gradle module, see the facts below). Your project's `gradle/libs.versions.toml` is authoritative. The plugin warns that Kotlin 2.4.21 isn't among its verified versions. That warning is accepted until a stable plugin release verifies it ([ADR 0009](../../../docs/adr/0009-koin-compiler-plugin-on-an-unverified-kotlin-patch.md)).

---

## Principles

- **[DI] Constructor injection only.** Classes take their dependencies as constructor parameters. Production code never calls `get()`/`inject()` and never implements `KoinComponent`. The exceptions are the composition root in `:composeApp` (`initKoin` and the functions the platform entry points call, such as `koin.get<UncaughtExceptionReporter>()`), which has nothing to be injected into, and tests (`KoinGraphTest`).
- **[Project] The app has one Koin module: `AppModule` in `:composeApp`**, which scans the app's root package. No other module declares a module class (Konsist `KoinBindingsTest`): its classes carry `@Single` / `@Factory` / `@KoinViewModel`, and what can't be annotated is a public top-level **binding function** in the module's `di` package (`di/<Name>Bindings.kt`). A module with nothing to bind (`core:navigation`, `core:presentation`, `core:designsystem`, `feature:*:testing`) gets no `koin` plugin; it gets it with its first binding. The one other module class is `:androidApp`'s `NetworkInspectionModule`, a per-build-type module the app shell loads by hand.
- **[Project] No hand-written `module { }` DSL.** Annotations everywhere, networking included ([Coming from the Koin DSL](#coming-from-the-koin-dsl); why, with build-time measurements: [ADR 0005](../../../docs/adr/0005-koin-annotations-including-networking.md)).
- **[Project] Tests don't start Koin**, except the graph test in `:composeApp` (`KoinGraphTest`) and the app-level UI tests (`kmp-ui-testing` [E2E](../kmp-ui-testing/SKILL.md#e2e)). Every other test constructs classes directly with fakes.

---

## Artifacts and imports

Module build files never add Koin artifacts by hand, except where noted; the convention plugins do:

| Artifact | Added by | Provides |
| --- | --- | --- |
| `io.insert-koin:koin-core` + `koin-annotations`, and the Koin Compiler Plugin (`io.insert-koin.compiler.plugin`) | `koin` plugin (`cmp.feature` and every module that binds something apply it) | `@Module`, `@ComponentScan`, `@Configuration`, `@Single`, `@Factory`, `@KoinViewModel`, `@Named`, `@InjectedParam`, `@Provided`, `parametersOf`, `startKoin<T>` |
| `io.insert-koin:koin-compose-viewmodel` | `cmp.feature`; `:composeApp` adds it by hand (`App()` uses `koinInject`) | `koinViewModel()` (`org.koin.compose.viewmodel.koinViewModel`), `koinInject()` (`org.koin.compose.koinInject`) |
| `io.insert-koin:koin-android` | by hand: `:androidApp`, and `:composeApp`'s `androidDeviceTest` (for `KoinGraphTest`) | `androidContext(...)` when Koin starts |

**[KMP]** Common code never imports the Android-only `org.koin.androidx.*` APIs (`org.koin.androidx.compose.koinViewModel` and friends): they don't exist on iOS.

---

## How the compiler plugin works (verified facts)

| Fact | Consequence |
| --- | --- |
| `compileSafety` (on by default) checks every definition's dependencies; dependencies bound in another Gradle module are accepted there and checked where Koin starts | A module compiles on its own; the full graph is checked in `:composeApp` |
| `strictSafety` turns itself on in the module that calls `startKoin` | `:composeApp` re-checks the whole graph on every build (`./gradlew :androidApp:assembleDevDebug` or any `:composeApp` compile) |
| `@ComponentScan("<package>")` scans that package and everything below it, in every source set, **including the Gradle modules the scanning module depends on** (their classes through the plugin's hints) | `AppModule`'s one scan of `<base package>` registers every module's bindings; a second scan over the same packages would register them twice, so there is no other (KMP-4102, checked in the bytecode) |
| An annotated **class** of another module is registered by that scan, `internal` ones too | Implementations stay `internal` (`ArticleRepositoryImpl`, `AppSettingsStore`) |
| An annotated **top-level function** of another module is registered by that scan only when it is **public**, and only since plugin 1.2.4; 1.2.3 accepted it in the compile-time check and never registered it (KMP-4102, checked in the bytecode) | Binding functions are public, in the module's `di` package. An `internal` one is skipped **without an error**: the compile-time check catches it only when something injects its type alone; a list is just one shorter. Konsist `KoinBindingsTest` forbids it |
| `binds = […]` on a top-level function of another module is **dropped** (1.2.4): the function is registered under its return type alone | No binding function has `binds` (`KoinBindingsTest`). The X-Client-Id and X-Device-Info providers were such functions and vanished from `List<HeaderProvider>` at runtime (KMP-4102, caught by `KoinGraphTest` on the device); they are `@Single` classes now |
| Koin keys a definition by its type (and qualifier): two functions with the **same return type** are one key, and the second **replaces** the first | Every member of a list (`HeaderProvider`, `PeriodicTask`, `Preload`, `BackgroundTaskHandler`) is a class of its own; no two binding functions return the same type (`KoinBindingsTest`). Two `PeriodicTask` functions lost `articles.refresh` this way (KMP-4102, `KoinGraphTest`) |
| An annotated function inside a class or object that isn't a `@Module` is never registered | Binding functions are top level (`KoinBindingsTest`) |
| `@Single` / `@Factory` on a **class** registers the class **and every interface it implements** | `AppDispatchersImpl` with plain `@Single` resolves as `AppDispatchers`; no `binds` needed |
| A provider **function** is registered only under its declared return type | A function binds no interface: a type that must be found as an interface, or collected in a list, is a class |
| A `List<T>` parameter receives every binding of `T` | Multibindings like `HeaderProvider` need no registry (plain `@Single` classes are included) |
| `skipDefaultValues = true`: a parameter with a default value is not injected | iOS `SecureStoreImpl(service = …)` uses its default |
| Start function: `org.koin.plugin.module.dsl.startKoin<T>(config)` with `@KoinApplication object T` | The plugin adds every `@Configuration` module `:composeApp` can see: `AppModule` |
| The plugin warns when Kotlin is newer than the versions it has verified | Upgrade the plugin together with Kotlin (Renovate groups them) |

---

## The app module and the binding files

```kotlin
// composeApp — di/AppModule.kt, package <base package>.di (live code, abridged: KDoc left out)
@Module
@ComponentScan("<base package>")
@Configuration
class AppModule

// core/network — di/NetworkBindings.kt, package <base package>.core.network.di (live code, abridged: KDoc and the other functions left out)
@Single
fun networkConfig(@Provided environment: EnvironmentConfig): NetworkConfig = NetworkConfig.from(CoreNetworkEnvironment(environment))

/** The OS and model from the platform; the app version from [AppInfo], never read from the platform a second time. */
@Single
fun deviceInfo(appInfo: AppInfo): DeviceInfo = currentDeviceInfo(appVersion = appInfo.version)
```

- **[Project]** `AppModule` is the app-level configuration and nothing else: its one `@ComponentScan` names the app's root package (`rename-template.sh` rewrites it with the others), and `@Configuration` makes `@KoinApplication` load it. A feature's modules contribute without a module class: `ArticlesDataModule` and its kind no longer exist.
- **[Project]** A binding function exists only where an annotation can't go: a library type (`HttpClient`, `Clock`), a value built by a factory (a DAO from `AppDatabase`), a value from the platform (`DeviceInfo`). Never a member of a list, never with `binds`: that is a class. It lives in `commonMain` in `di/<Name>Bindings.kt` of its module (`core/network/…/di/NetworkBindings.kt`, `core/database/…/di/DatabaseBindings.kt`), platform ones beside it in `di/Platform<Name>Bindings.<platform>.kt`.
- **[Project]** It is **public**, because `:composeApp` calls it. Its signature may hold only public types; its body may use the module's internals. Public is for the scan, not for callers: no production code imports a binding function (`KoinBindingsTest`), since a call builds a second instance beside the graph's.
- **[Project]** A binding whose type is `internal` is an annotated internal **class**, never an internal function: a store (`internal class AppSettingsStore(factory: KeyValueStoreFactory) : KeyValueStore<AppSettingsPreferences> by factory.create(…)`), a `Preload`, a `PeriodicTask` (`internal class ArticlesRefreshTask : PeriodicTask by PeriodicTask(…)`), the iOS `IosTaskQueueScheduler`.

## Choosing an annotation

| Need | Use |
| --- | --- |
| Stateless class (use case, data source, mapper with deps) | `@Factory` on the class |
| One instance for the app's lifetime, or anything holding state (repository, store, client, a `Mutex`, a cache) | `@Single` on the class |
| Implement an interface (`XImpl : X`) | plain `@Single` / `@Factory`: the interface is bound automatically |
| Construction logic (HttpClient, database, DAO, env values) | a public `@Single` / `@Factory` top-level function in the module's `di/<Name>Bindings.kt`, returning the type consumers ask for |
| A member of a multibinding (`List<HeaderProvider>`, `List<PeriodicTask>`) | a `@Single` **class** implementing the interface, never a function: functions of one return type are one key, and `binds` on a function is dropped (Konsist `KoinBindingsTest`) |
| Platform-specific binding | an annotated class in `androidMain` / `iosMain`, or a public top-level function in its `di/Platform<Name>Bindings.<platform>.kt` |
| ViewModel | `@KoinViewModel` on the class; `koinViewModel<T>()` in the screen's `Entry` |
| Two bindings of the same type | give one its **own type**, so it is injected by type alone: `ApplicationScope` (`core:common`) wraps the process-wide `CoroutineScope` (`class ApplicationScope(scope: CoroutineScope) : CoroutineScope by scope`). No qualifier names it, and a typo can't compile |
| A binding of a generic type (`KeyValueStore<T>`) | its **own class**: Koin keys a binding by its class without type arguments, so `KeyValueStore<A>` and `KeyValueStore<B>` would be the same key and the second would silently replace the first. A store is `@Single internal class <Name>Store(factory: KeyValueStoreFactory) : KeyValueStore<…> by factory.create(…)`, injected as itself (**kmp-data-layer**). No binding function returns a generic type (Konsist `KoinBindingsTest`) |
| A `Preload` (a file read before the first frame) | its own `@Single` class, `internal class AppSettingsPreload(store: AppSettingsStore) : Preload by store.preload(…)`: functions returning `Preload` would be one key, and `LaunchGate` would get only one (**kmp-data-layer** [Preloaded stores](../kmp-data-layer/SKILL.md#preloaded-stores)). Enforced by Konsist `KoinBindingsTest` |
| Runtime-only type (Android `Context`, the app's `EnvironmentConfig`) | `@Provided` on the parameter, registered when Koin starts (`androidContext(...)`, `initKoin(environment)`) |
| Navigation arguments for a ViewModel | `@InjectedParam` on the parameter + `koinViewModel { parametersOf(id) }` |
| Collecting implementations (request headers, periodic tasks) | `@Single` on each implementing class + a `List<HeaderProvider>` parameter. Navigation entries are not collected through Koin: `:composeApp` calls each feature's `<feature>Entries(navigator)` (`kmp-navigation`) |

**[Project]** In this project today: use cases and data sources are `@Factory`; repositories, platform services (`SecureStoreImpl`, `ConnectivityObserverImpl`), `AppDispatchersImpl`, `CrashReporterImpl`, `AnalyticsImpl`, the stores and every binding function except `taskRunner` are `@Single`. Data-layer classes are `internal`; `AppModule`'s scan registers internal classes of every module.

### When `binds` is needed

Only for **a class** that must be found as a type it doesn't get automatically: several interfaces of which only some should be injectable (`binds` replaces the automatic list), or an open superclass (the iOS `@Single(binds = [TaskQueueScheduler::class]) class IosTaskQueueScheduler`). Never on a function: the plugin drops it from a function of another module.

On a class with one interface, `binds` changes nothing: leave it out. `binds` never hides the class itself (`SecureStoreImpl` stays injectable). "Depend on the interface, not the `Impl`" is a review convention; Konsist checks only that every `…Impl` implements the interface it's named after (`NamingTest.everyImpl_implementsTheInterfaceItIsNamedAfter`).

### Examples

```kotlin
// feature/articles/data (live code, abridged: class bodies left out)
@Single // owns the pager and its lock: one instance
internal class ArticleRepositoryImpl(
    remote: ArticleRemoteDataSource,
    private val local: ArticleLocalDataSource,
    clock: Clock,
) : ArticleRepository {
    // …
}

@Factory
internal class ArticleRemoteDataSourceImpl(private val client: HttpClient) : ArticleRemoteDataSource {
    // …
}

// feature/articles/domain (live code, abridged)
@Factory
class RefreshArticlesUseCase(private val repository: ArticleRepository) {
    // …
}

// feature/articles/presentation (live code, abridged)
@KoinViewModel
internal class ArticleDetailViewModel(
    @InjectedParam articleId: Long,
    observeArticle: ObserveArticleUseCase,
) : MviViewModel<ArticleDetailUiState, ArticleDetailUiEvent, ArticleDetailUiEffect>(ArticleDetailUiState()) {
    // …
}

// core/common — coroutines/ApplicationScope.kt (live code, abridged)
class ApplicationScope(scope: CoroutineScope) : CoroutineScope by scope

// core/common — di/CommonBindings.kt (live code, abridged)
/** Lives as long as the process: for work that must outlive a screen (StateFlow caches, connectivity). */
@Single
fun applicationScope(dispatchers: AppDispatchers): ApplicationScope = ApplicationScope(CoroutineScope(SupervisorJob() + dispatchers.default))

// core/network — iosMain/.../connectivity/ConnectivityObserverImpl.kt (live code, abridged)
@Single
class ConnectivityObserverImpl(appScope: ApplicationScope) : ConnectivityObserver {
    // …
}
```

- `ArticleRepositoryImpl` implements one interface, so `ArticleRepository` is bound automatically.

### Platform bindings

**[KMP]** Platform binding functions go in `di/Platform<Name>Bindings.android.kt` / `.ios.kt`, public like every binding function; platform classes stay where they belong in the package tree.

```kotlin
// core/observability — androidMain/.../di/PlatformObservabilityBindings.android.kt (live code)
@Single
fun appInfo(@Provided context: Context, @Provided environment: EnvironmentConfig): AppInfo = AppInfo(
    version = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty(),
    environment = environment.name,
)

// core/observability — iosMain/.../di/PlatformObservabilityBindings.ios.kt (live code)
@Single
fun appInfo(@Provided environment: EnvironmentConfig): AppInfo = AppInfo(
    version = NSBundle.mainBundle.objectForInfoDictionaryKey(BUNDLE_VERSION_KEY) as? String ?: "",
    environment = environment.name,
)

// core/database — androidMain/.../di/PlatformDatabaseBindings.android.kt (live code)
@Single
fun appDatabase(@Provided context: Context, dispatchers: AppDispatchers): AppDatabase = databaseBuilder<AppDatabase>(context).buildAppDatabase(dispatchers)

// core/database — iosMain/.../di/PlatformDatabaseBindings.ios.kt (live code)
@Single
fun appDatabase(directories: AppDirectories, dispatchers: AppDispatchers): AppDatabase =
    databaseBuilder<AppDatabase>(directories.file(DatabaseFiles.APP_DATABASE)).buildAppDatabase(dispatchers)

// composeApp — iosMain/.../di/PlatformAppBindings.ios.kt (live code, abridged): where the app keeps its files
@Single
@OptIn(ExperimentalForeignApi::class)
fun appDirectories(): AppDirectories {
    // … the one Documents-directory lookup
}

// core/security — androidMain/.../SecureStoreImpl.kt (live code, abridged)
@Single
class SecureStoreImpl(
    @Provided context: Context,
    private val dispatchers: AppDispatchers,
) : SecureStore {
    // …
}

// core/security — iosMain/.../SecureStoreImpl.kt (live code, abridged)
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
@Single
class SecureStoreImpl(private val service: String = NSBundle.mainBundle.bundleIdentifier ?: KeychainConfig.FALLBACK_SERVICE) : SecureStore {
    // …
}
```

- `SecureStoreImpl` is bound to `SecureStore` automatically on both platforms. The iOS constructor differs; its default value is not injected (`skipDefaultValues`).

Common code depends on the `commonMain` type only. **[Project]** Both platforms must bind it, or that platform's compilation fails (the graph check runs per target). `@Provided` is for types Koin can't build and that exist only at start-up: Android's `Context` and the app's `EnvironmentConfig`.

---

## What the foundation binds

| Module | Bindings (live code) |
| --- | --- |
| `core:common` | `AppDispatchers` (`AppDispatchersImpl`), `Clock` (`Clock.System`; inject it, never read `Clock.System`), `ApplicationScope` (SupervisorJob + default dispatcher, for work that outlives a screen) |
| `core:observability` | `Logger` (min severity per environment from `CoreObservabilityEnvironment`: Debug / Info / Warn), `CrashReporter`, `Analytics`, `AppInfo` (platform function: the only place the app version is read) |
| `core:network` | `NetworkConfig`, `HttpClientEngine` (platform function: OkHttp with the app shell's `List<Interceptor>` / Darwin, pinning), 4 `HeaderProvider`s (Accept-Language, X-Request-Id, X-Client-Id, X-Device-Info; each a `@Single` class), `DeviceInfo` (from the injected `AppInfo`), `ConnectivityObserver` (platform class), `HttpClient` |
| `core:database` | `AppDatabase` (platform function, built with `buildAppDatabase`), one `@Single` binding function per DAO (`articleDao`, `di/DatabaseBindings.kt`) |
| `core:datastore` | `KeyValueStoreFactory` (`DataStoreKeyValueStoreFactory`); each store is its feature's own class built with it |
| `core:security` | `SecureStore` (platform class) |
| `feature:<name>:domain` / `data` / `presentation` | use cases (`@Factory`); data sources (`@Factory`) and the repository (`@Single`); ViewModels (`@KoinViewModel`) |
| `:composeApp` (`initKoin`) | `EnvironmentConfig`: the values of the environment this build was made for, passed in by the platform's app (`buildEnvironment`, generated per flavor or scheme; ADR 0024). Each module's provider takes it as `@Provided` and reads its own values through its generated `<Scope>Environment` |
| `:composeApp` (`di`) | `UserMessageController` (`userMessageController`, `di/AppBindings.kt`), `SignedOutTokenProvider` → `TokenProvider`: no authentication yet, so no `Authorization` header. An auth feature binds its own `TokenProvider` and deletes this class |
| `:androidApp` (`NetworkInspectionModule`) | Android-shell bindings only (ADR 0006): Chucker's `Interceptor` in debug builds, nothing in release. Not a `@Configuration` module (`:composeApp` can't see it): `<AppName>Application` adds it with `initKoin(buildEnvironment) { androidContext(…); module<NetworkInspectionModule>() }` |

`TokenProvider` is required by `HttpClient` but bound outside `core:network` on purpose: whoever owns authentication binds it. Removing `SignedOutTokenProvider` without a replacement fails the build with `KOIN-D001`.

---

## App root (`:composeApp`)

`:composeApp` depends on every module that contributes definitions (`implementation`; `core:common` is `api`, because `initKoin` takes its `EnvironmentConfig`), because the graph is checked where Koin starts.

```kotlin
// composeApp — di/<AppName>App.kt (live code)
/** Starts [AppModule], the one `@Configuration` module; the compiler plugin checks the whole graph here. */
@KoinApplication
object <AppName>App

// composeApp — di/InitKoin.kt (live code, abridged: KDoc left out)
fun initKoin(environment: EnvironmentConfig, config: KoinAppDeclaration? = null) {
    startKoinGraph(environment, config).get<BackgroundWork>().start()
}

internal fun startKoinGraph(environment: EnvironmentConfig, config: KoinAppDeclaration? = null): Koin = startKoin<<AppName>App> {
    // Only the platform's app knows its environment, so the providers that read it take it as @Provided.
    modules(module { single { environment } })
    config?.invoke(this)
}.koin.also { it.get<UncaughtExceptionReporter>().install() }
```

- **[Project]** `environment` is the build's env values (ADR 0024): Android passes its flavor's generated `buildEnvironment`, iOS its scheme's (`initKoin()` in `iosMain`), the app tests the generated `testEnvironment`. The providers that read it take `@Provided environment: EnvironmentConfig` (`networkConfig`, `logger`, `appInfo`), so the compile-time check accepts a binding that only exists once Koin starts.

- Right after the graph starts, uncaught exceptions are routed to `CrashReporter` (**kmp-error-handling**, crashes). `install()` is once per process, so tests that start Koin repeatedly don't stack handlers.
- Then background work starts: WorkManager on Android, the `BGTaskScheduler` windows on iOS, and every declared `PeriodicTask` is scheduled (**kmp-background-work**). App UI tests call `startKoinGraph(testEnvironment)`, which leaves it out, because background work leaves the process.

- `<AppName>` stands for your app's class prefix.
- `startKoin<T>` is `org.koin.plugin.module.dsl.startKoin`. The file name is what Swift sees: `InitKoin_iosKt` for `InitKoin.ios.kt`.

### Android (`:androidApp`)

```kotlin
// androidApp — <AppName>Application.kt (live code)
/**
 * Starts Koin once per process, before any Activity exists, with this flavor's environment. Adds the Android-shell
 * bindings (ADR 0006) per build type.
 */
class <AppName>Application : Application() {
    override fun onCreate() {
        super.onCreate()
        // This flavor's values (dev, qa or prod), generated by the build (ADR 0024).
        initKoin(buildEnvironment) {
            androidContext(this@<AppName>Application)
            module<NetworkInspectionModule>()
        }
    }
}
```

Registered with `android:name=".<AppName>Application"` in the manifest. `:androidApp` depends on `koin-android` for `androidContext`, and applies the `koin` plugin only for `NetworkInspectionModule` (Chucker in `src/debug`, empty in `src/release`). `module<T>()` is `org.koin.plugin.module.dsl.module`: it adds an annotated module that the `@KoinApplication` in `:composeApp` can't see.

### iOS (`iosApp/iOSApp.swift`)

```kotlin
// composeApp — iosMain/…/di/InitKoin.ios.kt (live code, KDoc left out)
fun initKoin() {
    initKoin(buildEnvironment)
}
```

```swift
// iosApp — iOSApp.swift (live code, abridged)
@main
struct iOSApp: App {
    // Koin starts once per process, before the first view (kmp-di-koin).
    init() {
        InitKoin_iosKt.doInitKoin()
    }
    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
```

**[KMP]** Kotlin/Native puts top-level functions on `<File>Kt` (`InitKoin.ios.kt` → `InitKoin_iosKt`) and adds a `do` prefix to names that start with `init`. Swift doesn't see default arguments, which is one reason iOS gets its own `initKoin()` without parameters; the other is that only `iosMain` has the iOS values.

**[Project] Start Koin exactly once per platform**: in `Application.onCreate` on Android and `App.init` on iOS. Never in `MainViewController()` or a composable, because those can run more than once and a second `startKoin` throws. Tests that start Koin call `stopKoin()` in `@AfterTest`.

### Graph test

The compile-time check proves that every parameter has a binding. It can't prove that a binding is registered, or that a list holds every member: an `internal` binding function, a dropped `binds`, or two functions of one type pass it. All three happened in KMP-4102, and only this test caught the last two. So the real graph runs in a test on both platforms: `composeApp/src/commonTest/…/di/KoinGraphContractTest` (live code) holds the checks, and each platform's `KoinGraphTest` starts the graph the way its app does:
- `androidDeviceTest`: `initKoin(testEnvironment) { androidContext(InstrumentationRegistry.getInstrumentation().targetContext) }`, background work included;
- `iosTest`: `startKoinGraph(testEnvironment)`, without background work (the test bundle lists no `BGTaskScheduler` identifiers).

The checks:
- every binding function's type resolves (`get<HttpClient>()`, `get<ArticleDao>()`, …). Konsist `KoinBindingsTest` fails when a binding function's type isn't resolved there;
- every foundation binding and each sample's repository resolves;
- every declared `PeriodicTask` reaches the list, by name, and has a handler; the header provider count is `EXPECTED_HEADER_PROVIDERS` (4); the settings file is among the `Preload`s;
- shared singletons (`HttpClient`, `SecureStore`, `AppDatabase`, …) are the same instance.

**[Project]** Add a binding function and resolve its type there; add a periodic task and name it there; update the header count when you add a `HeaderProvider`. Run it with `./gradlew :composeApp:connectedAndroidDeviceTest "-Pandroid.testInstrumentationRunnerArguments.tests_regex=.*KoinGraphTest.*"` and the iOS simulator tests (`./gradlew :composeApp:iosSimulatorArm64Test`); CI runs both (`android-device.yml`, `ios.yml`). When a sample is deleted, its lines go (`// sample:` markers).

---

## Injecting into the UI

ViewModels are created only in the screen's `Entry` composable, so they are scoped to the back-stack entry (see `kmp-navigation`, `kmp-presentation-mvi`):

```kotlin
// feature/articles/presentation — detail/ArticleDetailEntry.kt (live code)
@Composable
internal fun ArticleDetailEntry(route: ArticlesRoute.Detail, navigator: Navigator) {
    val viewModel = koinViewModel<ArticleDetailViewModel> { parametersOf(route.articleId) }
    // …
}
```

- **[Project]** Never pass a ViewModel down the tree, and never call `koinInject()` in a stateless `Screen` or a design-system component. The one composable that injects a non-ViewModel dependency is `App()` at the root (`koinInject<Logger>()` for refused routes, `kmp-navigation`).
- **[Project]** A `SavedStateHandle` constructor parameter (process death, `kmp-presentation-mvi`) is not bound by any module: Koin supplies the handle of the ViewModel's back-stack entry when `koinViewModel()` creates it, on both platforms. No ViewModel in this project uses one yet, so the first one that does confirms it with the graph check (`./gradlew :androidApp:assembleDebug`) and a run on each platform.

---

## Coming from the Koin DSL

This project uses no `module { }` DSL. Many guides (and older versions of this skill) do; each form has an annotation equivalent:

| DSL / elsewhere | Here | When |
| --- | --- | --- |
| `singleOf(::Impl) { bind<Interface>() }` | `@Single` on `Impl` | one instance for the app's lifetime, or anything holding state |
| `factoryOf(::Impl)` | `@Factory` on `Impl` | a new instance per injection; stateless classes (use cases, data sources) |
| `viewModelOf(::MyViewModel)` / `viewModel { }` | `@KoinViewModel` on the class, created with `koinViewModel()` in the screen's `Entry` | scoped to the back-stack entry |
| `single { … }` / `factory { … }` (setup code, qualifiers) | a public `@Single` / `@Factory` binding function in the module's `di` package; a second binding of a type gets its own type (`ApplicationScope`) | construction logic, more than one binding of a type |
| `single(named("io")) { … }`, `@Named("applicationScope")` | a type of its own (`ApplicationScope`, `AppSettingsStore`) | qualifiers |
| `val notesDataModule = module { … }` per layer | nothing: the layer's annotated classes, and binding functions in its `di` package; `AppModule` finds them | |
| `expect val platformModule: Module` + `includes(platformModule)` | annotated classes, or public binding functions in `di/Platform<Name>Bindings.<platform>.kt`, in `androidMain` / `iosMain`, found by the scan | platform bindings |
| `single { createDataStore(androidContext()) }` | `@Provided context: Context` parameter | Android `Context` |
| `startKoin { modules(coreModule, notesDataModule, …) }` | `startKoin<<AppName>App>(config)` with `@KoinApplication`, which loads `AppModule` | app start |
| `koinViewModel()` as a default parameter of a `Root` composable | `koinViewModel()` inside the `Entry` body | ViewModels |
| `io.insert-koin:koin-compose` for `koinInject()` | `koin-compose-viewmodel` (brings it) | |
| `androidLogger()` | Kermit logs the app (`core:observability`); Koin's own logger stays off | |
| A Koin `worker { }` / `KoinWorkerFactory` for WorkManager | One generic worker in `core:background` built by its own `WorkerFactory`. A feature binds an `internal` `@Factory` handler and, for periodic work, a `@Single` `PeriodicTask`; list injection finds both (**kmp-background-work**) | |

---

## Naming

| Thing | Pattern | Example |
| --- | --- | --- |
| The app's one Koin module | `AppModule` (`:composeApp`) | `AppModule` |
| Binding functions file | `di/<Name>Bindings.kt`, `<Name>` the core module or `<Feature><Layer>` | `NetworkBindings.kt`, `DatabaseBindings.kt` |
| Platform bindings file | `di/Platform<Name>Bindings.<platform>.kt` | `PlatformDatabaseBindings.android.kt` |
| Binding function | the noun it provides, lowerCamelCase | `appDatabase`, `articleDao`, `deviceInfo` |
| A store, a preload | `<Name>Store`, `<Name>Preload` | `AppSettingsStore`, `AppSettingsPreload` |
| A second binding of a type | a type of its own, named for its role | `ApplicationScope` |

---

## Checklist: DI for a new module

- [ ] The module applies the `koin` convention plugin (`cmp.feature` applies it automatically) once it has something to bind.
- [ ] It has **no** module class: `AppModule` in `:composeApp` finds it, as long as its package is under the app's root package (`PackageTest`).
- [ ] Classes are annotated `@Single` / `@Factory` / `@KoinViewModel` (no `binds` on a class with one interface); binding functions only for construction logic, public and top level in the module's `di` package; anything with an internal type is an annotated internal class.
- [ ] Use cases and data sources `@Factory`; repositories and anything with state `@Single`.
- [ ] Platform bindings exist in **both** `androidMain` and `iosMain` (`di/Platform<Name>Bindings.*.kt` for functions).
- [ ] No two bindings share a type: a second one gets its own type (`ApplicationScope`, a store class).
- [ ] The module is an `implementation` dependency of `:composeApp`, and `./gradlew :androidApp:assembleDevDebug` passes (graph check).
- [ ] `KoinGraphContractTest` resolves every new binding function's type and names every new periodic task, the header count is current, and `KoinGraphTest` passes on a device and the simulator.
