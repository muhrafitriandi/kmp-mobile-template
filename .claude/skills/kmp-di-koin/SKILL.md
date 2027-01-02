---
name: kmp-di-koin
description: |
  Koin dependency injection for this KMP (Android + iOS) project - Koin annotations with the Koin Compiler Plugin (compile-time checked graph): one @Module @ComponentScan @Configuration class per module that binds something, @Single/@Factory/@KoinViewModel, provider functions, platform bindings in androidMain/iosMain, @Provided Context/EnvironmentConfig, @InjectedParam arguments, qualifiers, list injection, @KoinApplication + startKoin<T> in :composeApp, starting Koin once per platform, KoinGraphTest, and porting a Koin DSL setup to annotations. Use it when setting up Koin, adding a binding or a module's DI class, injecting a ViewModel, providing a platform dependency, fixing a missing-binding build error, or starting Koin on Android or iOS. Trigger on "Koin", "DI", "dependency injection", "inject", "@Single", "@Factory", "@KoinViewModel", "@Module", "@ComponentScan", "@KoinApplication", "koinViewModel", "koinInject", "startKoin", "initKoin", "KOIN-D001", "singleOf", "viewModelOf", "module {", or "qualifier".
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
- **`(live code)`** marks the `di/` files of `core:*` and `:composeApp`, which every project keeps (`core/*/…/di/*Module.kt`, `core/*/…/di/Platform*Bindings.*.kt`, `composeApp/…/di/`). In code, `<base package>` stands for your project's root package.
- **`articles`** examples come from the reference feature. A project builds its first feature from it, then deletes it; the examples stay valid as the shape to copy. The pattern holds for every feature.
- Every other name is **illustrative**.

Versions in use when this skill was last checked: Koin 4.2.2 (`koin` in the catalog), Koin Compiler Plugin 1.2.4 (`koin-compiler-plugin`; an upgrade needs `KoinGraphTest` green on a device and the simulator, [ADR 0025](../../../docs/adr/0025-koin-module-classes-and-class-bindings.md)). Your project's `gradle/libs.versions.toml` is authoritative. The plugin warns that Kotlin 2.4.21 isn't among its verified versions. That warning is accepted until a stable plugin release verifies it ([ADR 0009](../../../docs/adr/0009-koin-compiler-plugin-on-an-unverified-kotlin-patch.md)).

---

## Principles

- **[DI] Constructor injection only.** Classes take their dependencies as constructor parameters. Production code never calls `get()`/`inject()` and never implements `KoinComponent`. The exceptions are the composition root in `:composeApp` (`initKoin` and the functions the platform entry points call, such as `koin.get<UncaughtExceptionReporter>()`), which has nothing to be injected into, a class Android creates itself (`NotificationActionReceiver`, the only one), and tests (`KoinGraphTest`).
- **[Project] A Gradle module with bindings has exactly one Koin module class**, named `<Feature><Layer>Module` (`ArticlesDataModule`) or `Core<Name>Module` (`CoreNetworkModule`); `:composeApp`'s is `AppModule`. A module with nothing to bind (`core:navigation`, `core:presentation`, `core:designsystem`, `feature:*:testing`) gets no `koin` plugin and no module class: it gets both with its first binding.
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
| `@ComponentScan("<package>")` finds every annotated class **and top-level function** under that package, in every source set of the module | Platform bindings in `androidMain`/`iosMain` need no `expect`/`actual` module class; a module class can be empty |
| `@Single` / `@Factory` on a **class** registers the class **and every interface it names as a supertype**, not the interfaces those extend | `AppDispatchersImpl` with plain `@Single` resolves as `AppDispatchers`; no `binds` needed. A preloaded store names `PreloadedKeyValueStore`, which extends `Preload`, so it needs `binds = [Preload::class]` (KMP-4201, checked in the bytecode; Konsist `aPreloadedStore_isBoundAsAPreload`) |
| A provider **function** is registered only under its declared return type | A function returning a concrete type needs `binds` to be found as an interface |
| Koin keys a definition by its type (and qualifier) **across the whole app**: two functions with the same return type, even in different module classes, are one key, and the second **replaces** the first | Every member of a list (`HeaderProvider`, `PeriodicTask`, `Preload`, `BackgroundTaskHandler`) is a class of its own; no two binding functions return the same type (Konsist `KoinBindingsTest`). Two `PeriodicTask` functions lost `articles.refresh` this way, found by `KoinGraphTest` (KMP-4102) |
| The compile-time check proves every parameter has a binding, not that a package is scanned or that a list holds every member | A wrong `@ComponentScan` string or a short list passes the build: Konsist checks the scan packages, `KoinGraphTest` checks the running graph |
| A `List<T>` parameter receives every binding of `T` | Multibindings like `HeaderProvider` need no registry (plain `@Single` classes are included) |
| `skipDefaultValues = true`: a parameter with a default value is not injected | iOS `SecureStoreImpl(service = …)` uses its default |
| Start function: `org.koin.plugin.module.dsl.startKoin<T>(config)` with `@KoinApplication object T` | The plugin adds every `@Configuration` module `:composeApp` can see |
| The plugin warns when Kotlin is newer than the versions it has verified | Upgrade the plugin together with Kotlin |

---

## The module class

```kotlin
// core/network — di/CoreNetworkModule.kt (live code, abridged: KDoc and the other providers left out)
@Module
@ComponentScan("<base package>.core.network")
@Configuration
class CoreNetworkModule {
    /** The only place the app's [EnvironmentConfig] is read for networking. */
    @Single
    fun networkConfig(@Provided environment: EnvironmentConfig): NetworkConfig = NetworkConfig.from(CoreNetworkEnvironment(environment))

    /** The OS and model from the platform; the app version from [AppInfo], never read from the platform a second time. */
    @Single
    fun deviceInfo(appInfo: AppInfo): DeviceInfo = currentDeviceInfo(appVersion = appInfo.version)
    // …
}

// feature/articles/data — di/ArticlesDataModule.kt (live code)
@Module
@ComponentScan("<base package>.feature.articles.data")
@Configuration
class ArticlesDataModule
```

- **[Project]** `@ComponentScan` names the Gradle module's root package, and `@Configuration` makes `@KoinApplication` load the module.
- **[Project]** The class holds only provider functions for bindings that need construction logic (the full `CoreNetworkModule`, with `httpClientEngine` and `httpClient`, is in **kmp-network**). When nothing needs constructing by hand, the class is empty, like `ArticlesDataModule`.

**[Project]** The file is `di/<Name>Module.kt` in `commonMain`, and `@ComponentScan` names the module's root package (the one that mirrors its path; `kmp-module-structure`). `:composeApp`'s `AppModule` names its own packages (`<base package>.di`, `.appearance`, `.startup`), never the root package: a scan reaches into the modules it depends on and would register their classes a second time. A typo in the string scans nothing and still compiles: Konsist `KoinBindingsTest` checks that each module class sits in a `di` package and scans its module's package, and that every `:composeApp` package with a binding is scanned.

## Choosing an annotation

| Need | Use |
| --- | --- |
| Stateless class (use case, data source, mapper with deps) | `@Factory` on the class |
| One instance for the app's lifetime, or anything holding state (repository, store, client, a `Mutex`, a cache) | `@Single` on the class |
| Implement an interface (`XImpl : X`) | plain `@Single` / `@Factory`: the interface is bound automatically |
| Construction logic (HttpClient, database, DAO, env values) | a `@Single` / `@Factory` function inside the module class, returning the type consumers ask for |
| A member of a multibinding (`List<HeaderProvider>`, `List<PeriodicTask>`, `List<Preload>`) | a `@Single` **class** implementing the interface, never a function: functions of one return type are one key app-wide (Konsist `KoinBindingsTest`) |
| Platform-specific binding | an annotated class or top-level function in `androidMain` / `iosMain`, inside the scanned package |
| ViewModel | `@KoinViewModel` on the class; `koinViewModel<T>()` in the screen's `Entry` |
| Two bindings of the same type | give one its **own type**, so it is injected by type alone: `ApplicationScope` (`core:common`) wraps the process-wide `CoroutineScope` (`class ApplicationScope(scope: CoroutineScope) : CoroutineScope by scope`). No qualifier names it, and a typo can't compile. No `@Named("…")` or `named("…")` in main code: a string key isn't checked by the compiler (Konsist `KoinBindingsTest.noBinding_isNamedByAString`) |
| A binding of a generic type (`KeyValueStore<T>`) | its **own class**: Koin keys a binding by its class without type arguments, so `KeyValueStore<A>` and `KeyValueStore<B>` would be one key and the second would silently replace the first. A store is `@Single internal class <Name>Store(factory: KeyValueStoreFactory) : KeyValueStore<…> by factory.createPersistent(…)`, injected as itself (**kmp-data-layer**). No binding function returns a generic type, and no constructor takes a `KeyValueStore<…>` or `PreloadedKeyValueStore<…>` (Konsist `KoinBindingsTest`) |
| A `Preload` (a file read before the first frame) | its own `@Single` class: a preloaded store is one itself (`internal class AppSettingsStore(factory) : PreloadedKeyValueStore<…> by factory.createPreloaded(…)`), any other read delegates to `Preload(name) { … }`. Functions returning `Preload` would be one key, and `LaunchGate` would get only one (**kmp-data-layer** [Preloaded stores](../kmp-data-layer/SKILL.md#preloaded-stores)) |
| Runtime-only type (Android `Context`, the app's `EnvironmentConfig`) | `@Provided` on the parameter, registered when Koin starts (`androidContext(...)`, `initKoin(environment)`) |
| Navigation arguments for a ViewModel | `@InjectedParam` on the parameter + `koinViewModel { parametersOf(id) }` |
| Collecting implementations (request headers, periodic tasks) | `@Single` on each implementing class + a `List<HeaderProvider>` parameter. Navigation entries are not collected through Koin: `:composeApp` calls each feature's `<feature>Entries(navigator)` (`kmp-navigation`) |

**[Project]** In this project today: use cases and data sources are `@Factory`; repositories, platform services (`SecureStoreImpl`, `ConnectivityObserverImpl`), `AppDispatchersImpl`, `CrashReporterImpl`, `AnalyticsImpl`, the stores and every provider function except `taskRunner` are `@Single`. Data-layer classes are `internal`; Koin sees them because the module class is in the same Gradle module.

### When `binds` is needed

Only in two cases:
1. **A provider function** whose return type is concrete but must also be found as an interface. Never for a member of a list: that is a class.
2. **A class** that must be found as a type it doesn't get automatically: several interfaces of which only some should be injectable (`binds` replaces the automatic list), an open superclass (the iOS `@Single(binds = [TaskQueueScheduler::class]) class IosTaskQueueScheduler`), or an interface it only inherits (a preloaded store's `@Single(binds = [Preload::class])`).

On a class with one interface, `binds` changes nothing: leave it out. `binds` never hides the class itself (`SecureStoreImpl` stays injectable). "Depend on the interface, not the `Impl`" is a review convention; Konsist checks only that every `…Impl` implements the interface it's named after (`NamingTest.everyImpl_implementsTheInterfaceItIsNamedAfter`).

### Examples

```kotlin
// feature/articles/data (live code, abridged: class bodies left out)
@Single // owns the pager and its lock: one instance
internal class ArticleRepositoryImpl(
    private val remote: ArticleRemoteDataSource,
    private val local: ArticleLocalDataSource,
    clock: Clock,
) : ArticleRepository {
    // …
}

@Factory
internal class ArticleRemoteDataSourceImpl(
    private val client: HttpClient,
    private val downloads: FileDownloads,
) : ArticleRemoteDataSource {
    // …
}

// feature/articles/domain (live code, abridged)
@Factory
class GetArticlesUseCase(private val repository: ArticleRepository) {
    // …
}

// feature/articles/presentation (live code, abridged)
@KoinViewModel
internal class ArticleDetailViewModel(
    @InjectedParam private val articleId: Long,
    observeArticle: ObserveArticleUseCase,
    private val refreshArticle: RefreshArticleUseCase,
    // …
) : MviViewModel<ArticleDetailUiState, ArticleDetailUiEvent, ArticleDetailUiEffect>(ArticleDetailUiState()) {
    // …
}

// core/common — coroutines/ApplicationScope.kt (live code, abridged)
class ApplicationScope(scope: CoroutineScope) : CoroutineScope by scope

// core/common — di/CoreCommonModule.kt (live code, abridged)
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

**[KMP]** Top-level provider functions go in `di/Platform<Name>Bindings.android.kt` / `.ios.kt` (same package, so the scan finds both); platform classes stay where they belong in the package tree.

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

// core/database — androidMain/.../DatabaseFactory.android.kt (live code, abridged): an annotated actual class
@Single
actual class DatabaseFactory(
    @Provided context: Context,
    @PublishedApi internal val dispatchers: AppDispatchers,
) {
    // …
}

// core/database — iosMain/.../DatabaseFactory.ios.kt (live code, abridged)
@Single
actual class DatabaseFactory(
    @PublishedApi internal val directories: AppDirectories,
    @PublishedApi internal val dispatchers: AppDispatchers,
) {
    // …
}

// core/database — commonMain/.../di/CoreDatabaseModule.kt (live code): the database itself is bound in common code
@Single
fun appDatabase(factory: DatabaseFactory): AppDatabase = factory.create(DatabaseFiles.APP_DATABASE)

// composeApp — iosMain/.../di/PlatformAppBindings.ios.kt (live code, abridged): where the app keeps its files
@Single
fun appDirectories(): AppDirectories = AppDirectories(files = directory(NSDocumentDirectory), cache = directory(NSCachesDirectory))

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
class SecureStoreImpl(private val service: String = KeychainConfig.SECURE_STORE) : SecureStore {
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
| `core:observability` | `Logger` (min severity per environment from `CoreObservabilityEnvironment`: Debug / Info / Warn), `CrashReporterImpl` (the interface is in `core:common`), `Analytics`, `AppInfo` (platform function: the only place the app version is read) |
| `core:network` | `NetworkConfig`, `HttpClientEngine` (platform function: OkHttp with the app shell's `List<Interceptor>` / Darwin, pinning), 4 `HeaderProvider`s (Accept-Language, X-Request-Id, X-Client-Id, X-Device-Info; each a `@Single` class), `DeviceInfo` (from the injected `AppInfo`), `ConnectivityObserver` (platform class), `HttpClient` |
| `core:database` | `DatabaseFactory` (an `expect` class, `@Single` on each `actual`), `AppDatabase` (`factory.create(DatabaseFiles.APP_DATABASE)`), one `@Single` provider per DAO (`articleDao`) |
| `core:datastore` | `KeyValueStoreFactory` (`DataStoreKeyValueStoreFactory`); each store is its feature's own class built with it |
| `core:security` | `SecureStore`, `DataCipher`, `DeviceIntegrity`, its `IntegrityCheck`s (each a platform `@Single` class) |
| `feature:<name>:domain` / `data` / `presentation` | use cases (`@Factory`); data sources (`@Factory`) and the repository (`@Single`); ViewModels (`@KoinViewModel`) |
| `:composeApp` (`initKoin`) | `EnvironmentConfig`: the values of the environment this build was made for, passed in by the platform's app (`buildEnvironment`, generated per flavor or scheme; ADR 0024). Each module's provider takes it as `@Provided` and reads its own values through its generated `<Scope>Environment` |
| `:composeApp` (`AppModule`) | `SignedOutTokenProvider` → `TokenProvider`: no authentication yet, so no `Authorization` header. An auth feature binds its own `TokenProvider` and deletes this class |
| `:androidApp` (`NetworkInspectionModule`) | Android-shell bindings only (ADR 0006): Chucker's `Interceptor` in debug builds, nothing in release. Not a `@Configuration` module (`:composeApp` can't see it): `<AppName>Application` adds it with `initKoin(buildEnvironment) { androidContext(…); module<NetworkInspectionModule>() }` |

`TokenProvider` is required by `HttpClient` but bound outside `core:network` on purpose: whoever owns authentication binds it. Removing `SignedOutTokenProvider` without a replacement fails the build with `KOIN-D001`.

---

## App root (`:composeApp`)

`:composeApp` depends on every module that contributes definitions (`implementation`; `core:common` is `api`, because `initKoin` takes its `EnvironmentConfig`), because the graph is checked where Koin starts.

```kotlin
// composeApp — di/<AppName>App.kt (live code)
/** Loads every `@Configuration` module this module can see; the compiler plugin checks the whole graph here. */
@KoinApplication
object <AppName>App

// composeApp — di/InitKoin.kt (live code, abridged: KDoc left out)
fun initKoin(
    environment: EnvironmentConfig,
    remoteCrashReporter: CrashReporter? = null,
    config: KoinAppDeclaration? = null,
) {
    val koin = startKoinGraph(environment, remoteCrashReporter, config)
    koin.get<LaunchGate>() // starts reading what the first frame needs, while the platform still opens its window (ADR 0023)
    koin.get<BackgroundWork>().start()
}

internal fun startKoinGraph(
    environment: EnvironmentConfig,
    remoteCrashReporter: CrashReporter? = null,
    config: KoinAppDeclaration? = null,
): Koin = startKoin<<AppName>App> {
    // Only the platform's app knows these two, so what reads them takes them as @Provided.
    modules(
        module {
            single { environment }
            single { RemoteCrashReporting(remoteCrashReporter) }
        },
    )
    config?.invoke(this)
}.koin.also {
    it.get<UncaughtExceptionReporter>().install()
    UnexpectedFailures.sendTo(it.get<CrashReporter>())
}
```

- **[Project]** `environment` is the build's env values (ADR 0024): Android passes its flavor's generated `buildEnvironment`, iOS its scheme's (`initKoin()` in `iosMain`), the app tests the generated `testEnvironment`. The providers that read it take `@Provided environment: EnvironmentConfig` (`CoreNetworkModule.networkConfig`, `CoreObservabilityModule.logger`, `appInfo`), so the compile-time check accepts a binding that only exists once Koin starts.

- **[Project]** `remoteCrashReporter` is the app shell's `CrashlyticsReporter`, or null when the environment has no Firebase files: then reports are only logged ([ADR 0051](../../../docs/adr/0051-firebase-crashlytics.md)).
- Right after the graph starts, uncaught exceptions are logged, and the failures an error boundary didn't expect (`UnexpectedFailures`, ADR 0029) are routed to `CrashReporter` (**kmp-error-handling**, crashes). `install()` is once per process, so tests that start Koin repeatedly don't stack handlers.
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
        initKoin(buildEnvironment, crashlyticsReporter(this)) {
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
fun initKoin(remoteCrashReporter: CrashReporter?) {
    forgetEarlierInstall(appDirectories()) // before anything writes a file: an empty folder is how it knows a first launch
    initKoin(buildEnvironment, remoteCrashReporter)
    KoinPlatform.getKoin().get<NotificationTaps>().start(::openDeepLink) // here, or the tap that starts the app is lost
}
```

```swift
// iosApp — iOSApp.swift (live code, abridged)
@main
struct iOSApp: App {
    // Koin starts once per process, before the first view (kmp-di-koin).
    init() {
        InitKoin_iosKt.doInitKoin(remoteCrashReporter: CrashlyticsReporter.start())
    }
    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
```

**[KMP]** Kotlin/Native puts top-level functions on `<File>Kt` (`InitKoin.ios.kt` → `InitKoin_iosKt`) and adds a `do` prefix to names that start with `init`. Swift doesn't see default arguments, which is one reason iOS gets its own `initKoin` with only the crash reporter; the other is that only `iosMain` has the iOS values.

**[Project] Start Koin exactly once per platform**: in `Application.onCreate` on Android and `App.init` on iOS. Never in `MainViewController()` or a composable, because those can run more than once and a second `startKoin` throws. Tests that start Koin call `stopKoin()` in `@AfterTest`.

### Graph test

The compile-time check proves that every parameter has a binding. It can't prove that a module is scanned or that a list holds every member: two binding functions of one type pass it, and so does a wrong scan string. So the real graph runs in a test on both platforms: `composeApp/src/commonTest/…/di/KoinGraphContractTest` (live code) holds the checks, and each platform's `KoinGraphTest` starts the graph the way its app does:
- `androidDeviceTest`: `initKoin(testEnvironment) { androidContext(InstrumentationRegistry.getInstrumentation().targetContext) }`, background work included;
- `iosTest`: `startKoinGraph(testEnvironment)`, without background work (the test bundle lists no `BGTaskScheduler` identifiers).

The checks:
- every provider function's type resolves (`get<HttpClient>()`, `get<ArticleDao>()`, …). Konsist `KoinBindingsTest` fails when one isn't resolved there;
- every foundation binding and each sample's repository resolves;
- every declared `PeriodicTask` reaches the list, by name, and has a handler; the header provider count is `EXPECTED_HEADER_PROVIDERS` (4); the settings file is among the `Preload`s;
- shared singletons (`HttpClient`, `SecureStore`, `AppDatabase`, …) are the same instance.

**[Project]** Add a provider function and resolve its type there; add a periodic task and name it there; update the header count when you add a `HeaderProvider` (the generators do the first two). Run it with `./gradlew :composeApp:connectedAndroidDeviceTest "-Pandroid.testInstrumentationRunnerArguments.tests_regex=.*KoinGraphTest.*"` and the iOS simulator tests (`./gradlew :composeApp:iosSimulatorArm64Test`); CI runs both (`android-device.yml`, `ios.yml`). When a sample is deleted, its lines go (`// sample:` markers).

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
- **[Project]** A `SavedStateHandle` constructor parameter (process death, `kmp-presentation-mvi`) is not bound by any module: Koin supplies the handle of the ViewModel's back-stack entry when `koinViewModel()` creates it, on both platforms. Live: `RemindersHomeViewModel`.

---

## Coming from the Koin DSL

This project uses no `module { }` DSL. Many guides (and older versions of this skill) do; each form has an annotation equivalent:

| DSL / elsewhere | Here | When |
| --- | --- | --- |
| `singleOf(::Impl) { bind<Interface>() }` | `@Single` on `Impl` | one instance for the app's lifetime, or anything holding state |
| `factoryOf(::Impl)` | `@Factory` on `Impl` | a new instance per injection; stateless classes (use cases, data sources) |
| `viewModelOf(::MyViewModel)` / `viewModel { }` | `@KoinViewModel` on the class, created with `koinViewModel()` in the screen's `Entry` | scoped to the back-stack entry |
| `single { … }` / `factory { … }` (setup code, qualifiers) | a `@Single` / `@Factory` function in the module class; a second binding of a type gets its own type (`ApplicationScope`) | construction logic, more than one binding of a type |
| `single(named("io")) { … }`, `@Named("applicationScope")` | a type of its own (`ApplicationScope`, `AppSettingsStore`); Konsist refuses a string qualifier in main code | qualifiers |
| `val notesDataModule = module { … }` per layer | one `@Module @ComponentScan @Configuration class NotesDataModule` per Gradle module | |
| `expect val platformModule: Module` + `includes(platformModule)` | annotated top-level functions / classes in `androidMain` / `iosMain`, found by the scan | platform bindings |
| `single { createDataStore(androidContext()) }` | `@Provided context: Context` parameter | Android `Context` |
| `startKoin { modules(coreModule, notesDataModule, …) }` | `startKoin<<AppName>App>(config)` with `@KoinApplication`; modules are found through `@Configuration` | app start |
| `koinViewModel()` as a default parameter of a `Root` composable | `koinViewModel()` inside the `Entry` body | ViewModels |
| `io.insert-koin:koin-compose` for `koinInject()` | `koin-compose-viewmodel` (brings it) | |
| `androidLogger()` | Kermit logs the app (`core:observability`); Koin's own logger stays off | |
| A Koin `worker { }` / `KoinWorkerFactory` for WorkManager | One generic worker in `core:background` built by its own `WorkerFactory`. A feature binds an `internal` `@Factory` handler and, for periodic work, a `@Single` `PeriodicTask`; list injection finds both (**kmp-background-work**) | |

---

## Naming

| Thing | Pattern | Example |
| --- | --- | --- |
| Koin module of a core module | `Core<Name>Module` | `CoreNetworkModule`, `CoreDatabaseModule` |
| Koin module of a feature layer | `<Feature><Layer>Module` | `ArticlesDataModule`, `ArticlesPresentationModule` |
| The app's root module | `AppModule` (`:composeApp`) | `AppModule` |
| Platform bindings file | `Platform<Name>Bindings.<platform>.kt` | `PlatformNetworkBindings.android.kt` |
| Provider function | the noun it provides, lowerCamelCase | `appDatabase`, `articleDao` |
| A store (preloaded or not) | `<Name>Store` | `AppSettingsStore`, `ProfileStore` |
| A second binding of a type | a type of its own, named for its role | `ApplicationScope` |

---

## Checklist: DI for a new module

- [ ] The module applies the `koin` convention plugin (`cmp.feature` applies it automatically) once it has something to bind.
- [ ] It has one `@Module @ComponentScan("<its root package>") @Configuration class <Name>Module` in `di/`; the class stays empty unless something needs construction logic.
- [ ] Classes are annotated `@Single` / `@Factory` / `@KoinViewModel` (no `binds` on a class with one interface); provider functions only for construction logic, never for a member of a list or a generic type.
- [ ] Use cases and data sources `@Factory`; repositories and anything with state `@Single`.
- [ ] Platform bindings exist in **both** `androidMain` and `iosMain` (`di/Platform<Name>Bindings.*.kt` for functions).
- [ ] No two bindings share a type: a second one gets its own type (`ApplicationScope`, a store class).
- [ ] The module is an `implementation` dependency of `:composeApp`, and `./gradlew :androidApp:assembleDevDebug` passes (graph check).
- [ ] `KoinGraphContractTest` resolves every new provider function's type and names every new periodic task, the header count is current, and `KoinGraphTest` passes on a device and the simulator.
