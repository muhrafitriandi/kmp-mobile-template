---
name: kotlin-coroutines
description: |
  Kotlin coroutines for this KMP (Android + iOS) project - suspend functions, cancellation safety and the CancellationException rule, structured concurrency, parallel work with Result-returning commands, synchronization (Mutex, limitedParallelism), scopes (viewModelScope, the injected app scope), the injected AppDispatchers and main safety, blocking code and one-shot callbacks (suspendCancellableCoroutine), timeouts, and runBlocking. Use it when writing or reviewing coroutines, suspend functions, scopes or any async code that is not mainly about Flows. Trigger on "coroutine", "suspend", "async", "launch", "withContext", "Dispatchers", "AppDispatchers", "CancellationException", "NonCancellable", "Mutex", "limitedParallelism", "coroutineScope", "supervisorScope", "viewModelScope", "appScope", "parallel execution", "blocking code", "suspendCancellableCoroutine", "withTimeout", "runBlocking", or "cancellation".
---

# Kotlin Coroutines (KMP)

> For Flow types, operators, stateIn/shareIn, backpressure, and lifecycle-aware collection, see **kotlin-flows**. For typed errors and who catches what, see **kmp-error-handling**; for data sources and repositories, **kmp-data-layer**; for coroutine tests, **kmp-unit-testing**.

Rules in this skill carry a level, so you know which ones are negotiable:

| Tag | Meaning |
|---|---|
| **[Kotlin]** | General kotlinx.coroutines behavior or best practice: true in any Kotlin project |
| **[KMP]** | What changes because the code must compile and run on Android **and** iOS |
| **[Project]** | A mandatory rule of this project, often enforced by the build (Konsist, Detekt, module checks) |
| *depends on use case* | A choice; the text says what decides it |

How to read its examples:
- **`(live code)`** marks code that exists in the `core:*` modules, which every project keeps. In code, `<base package>` stands for your project's root package.
- **`feature/articles`** examples come from the reference feature. A project builds its first feature from it, then deletes it; the examples stay valid as the shape to copy. The pattern holds for every feature; the names are the reference feature's.
- Every other class name (`UploadRepositoryImpl`, `ArticleSorter`, `LocationClient`, `DashboardUseCase`, …) is **illustrative**: it shows the pattern, it doesn't exist in the repo.

Versions in use when this skill was last checked: Kotlin 2.4.21, kotlinx-coroutines 1.11.0. Your project's `gradle/libs.versions.toml` is authoritative; never trust a version number from this text. After a **major** coroutines upgrade, re-check the statements about library behavior (opt-in annotations, `limitedParallelism`, `viewModelScope`'s dispatcher).

## Principles

- **[Project] Dispatchers are injected.** Production code uses `AppDispatchers` (`core:common`: `main`, `io`, `default`), e.g. `withContext(dispatchers.io)`, never `Dispatchers.IO`/`Default`/`Main`. `kmp-project-conventions` golden rule 7. Konsist enforces it (`CodingRulesTest.dispatchers_areInjected_neverReferencedDirectly`): `Dispatchers.` is allowed only in the files `AppDispatchers.kt` (which holds the `AppDispatchersImpl` binding) and `ObserveEffects.kt` (it needs `Dispatchers.Main.immediate`). Tests may call `Dispatchers.setMain(...)`. Library docs that say `Dispatchers.IO` mean `dispatchers.io` here.
- **[Project] No `GlobalScope`, no `runCatching`** in production code (Konsist: `noGlobalScope`, `noRunCatching_errorsAreTypedResults`). Work that must outlive a screen runs in the injected app scope ([Scopes](#scopes-and-the-app-scope)).
- **[Project] Exceptions are caught only at the error boundary**: data sources, through `safeApiCall`/`safeRawApiCall` (`core:network`), `safeDbCall` (`core:database`), `safeDataStoreCall` (`core:datastore`), or a store's own boundary (`SecureStoreImpl`). Each one rethrows `CancellationException` first. Repositories, use cases and ViewModels never `try`/`catch`; they combine `Result`s (`kmp-error-handling` [Who catches what](../kmp-error-handling/SKILL.md#who-catches-what)). Bugs are not caught: they crash and reach `CrashReporter`.
- **[Project] Room, DataStore and Ktor are already main-safe.** Room runs DAO calls on its query context (`dispatchers.io`, `buildDatabase`), DataStore on its own scope (`dispatchers.io`, `createDataStore`), Ktor engines do their own I/O. Don't wrap them in `withContext`. Only code that **blocks** or does **heavy CPU work** switches dispatchers, in the class that owns that work.
- **[Project] Detekt** runs on its default rule set (`buildUponDefaultConfig`; `config/detekt/detekt.yml` overrides no coroutine rule), as part of `./gradlew check`. Active coroutine-related defaults (Detekt 2.0.0-alpha.7):
  - `InjectDispatcher` (`IO`, `Default`, `Unconfined`); the Konsist rule above is stricter.
  - `SleepInsteadOfDelay`, `RedundantSuspendModifier` and `SuspendFunWithFlowReturnType` (a function returning a `Flow` isn't `suspend`).
  - In `exceptions`: `TooGenericExceptionCaught` and `SwallowedException`, which is why every error boundary carries `@Suppress("TooGenericExceptionCaught", "SwallowedException")` with a reason. Both are off in `commonTest`.
  - `SuspendFunSwallowedCancellation` is **off** by default, so a swallowed cancellation is caught in review and by the boundary tests, not by Detekt.
- **[KMP]** Everything here is `kotlinx-coroutines-core` and runs on both platforms, except where a section says otherwise. `java.io.*`, `java.util.concurrent.*`, `Thread` and Android APIs don't exist in `commonMain`.

---

## Cancellation Safety

**[Kotlin]** Cancellation is delivered as a `CancellationException` thrown from a suspension point (any suspend call that suspends, `delay`, `yield`, `await`, …). A `catch (e: Exception)` or `catch (e: Throwable)` around **any** suspend call also catches it. If it is swallowed, the coroutine keeps running after it was cancelled: a screen that is gone keeps writing state, a refresh that was abandoned still writes rows, and structured concurrency breaks.

### This project's rule: rethrow `CancellationException` first, at the boundary only

**[Project]** The only `try`/`catch` around suspend calls is in the error-boundary helpers, and each starts with an explicit rethrow. The live helpers are `safeRawApiCall` (**kmp-network** [safeApiCall](../kmp-network/SKILL.md#safeapicall)) and `safeDbCall` / `safeDataStoreCall` (**kmp-error-handling** [The boundary contract](../kmp-error-handling/SKILL.md#the-boundary-contract)); their shape:

```kotlin
// Illustrative: the shape of every error boundary
suspend inline fun <T> safeSdkCall(crossinline block: suspend () -> T): Result<T, DataError.Local> = try {
    Result.Success(block())
} catch (e: CancellationException) {
    throw e                                   // ← first: cancellation is never turned into a Failure
} catch (e: SdkException) {                   // the SDK's own failure type; anything else is a bug and crashes
    Result.Failure(reportedLocalError(e))
}
```

`safeDbCall`, `safeDataStoreCall` and `SecureStoreImpl` follow the same shape, and each has a test asserting that a `CancellationException` is rethrown (`shouldThrow<CancellationException> { safeDbCall { throw CancellationException() } }`). A new boundary (a data source wrapping an SDK) copies the shape: `catch (e: CancellationException) { throw e }` first, then the expected types, then a documented `@Suppress` if it must catch `Exception`.

Everything above the data sources receives a `Result` and has nothing to catch:

```kotlin
// WRONG in this project — a repository catching: hides bugs, and swallows cancellation
override suspend fun refresh(): EmptyResult<ArticlesError> = try {
    val page = api.fetch()
    dao.replaceAll(page)
    Result.Success(Unit)
} catch (e: Exception) {                      // also catches CancellationException
    Result.Failure(ArticlesError.Data(DataError.Local.UNKNOWN))
}

// CORRECT — data sources return Result; the repository combines them (feature/articles, abridged)
override suspend fun refresh(): EmptyResult<ArticlesError> = mutex.withLock {
    remote.fetchPage(offset = 0, limit = PAGE_SIZE)
        .flatMap { page -> local.replaceAll(page.toEntities(0), /* page state */) }
        .mapError(::toArticlesError)
}
```

### `ensureActive()` in a catch block: the general-Kotlin alternative

**[Kotlin]** Outside this project you'll also see a check as the first line of a broad catch:

```kotlin
} catch (e: Exception) {
    currentCoroutineContext().ensureActive()   // rethrows if *this* coroutine was cancelled
    // handle the real failure
}
```

It is weaker than the explicit rethrow. It only rethrows when the **current** coroutine is cancelled. A `CancellationException` from somewhere else, such as `await()` on a `Deferred` that was cancelled, or a `withTimeout` that fired inside the `try`, is then handled as an ordinary failure. **[Project]** Use the explicit `catch (e: CancellationException) { throw e }` at the boundary. Use `ensureActive()` for cooperative cancellation in loops ([Cooperative Cancellation](#cooperative-cancellation)).

- **[Kotlin]** It applies whenever the `try` contains **any** suspension point, not only "several sequential suspend calls".
- **[Kotlin]** `runCatching { suspendCall() }` catches `CancellationException` too: that is why this project bans it (Konsist).
- **[Kotlin]** In a `suspend fun`, read the context with `currentCoroutineContext()`. Inside a `CoroutineScope` lambda (`launch { }`, `async { }`, `coroutineScope { }`), `coroutineContext` is the scope's own property; that is correct there, but the two are easy to mix up.

---

## NonCancellable and work that must finish

| Scenario | Approach |
|---|---|
| Short suspend cleanup that must run even after cancellation (close a session, send a goodbye frame) | `withContext(NonCancellable) { … }` inside `finally` |
| Several database writes that must succeed or fail together | **[Project]** A `@Transaction` DAO method (`ArticleDao.replaceAll`) |
| A multi-step command that must finish even if the screen that started it goes away | **[Project]** Run it in the injected app scope ([Scopes](#scopes-and-the-app-scope)) |

**Cleanup: `NonCancellable` in `finally`**

```kotlin
suspend fun streamUpdates(session: LiveSession) {
    try {
        session.receiveUpdates()                       // suspends until cancelled
    } finally {
        withContext(NonCancellable) {                  // a cancelled coroutine can't suspend in finally without this
            session.sendGoodbye()
        }
    }
}
```

- **[Kotlin]** Once a coroutine is cancelled, any suspend call in its `finally` throws `CancellationException` immediately. `withContext(NonCancellable)` lets that block suspend to completion.
- **[Kotlin]** Never use `NonCancellable` for business logic or long work: it makes the block ignore cancellation, so a closed screen's work keeps running, and a test or a scope can't stop it. Keep it to short, bounded cleanup.

**Atomic database writes: `@Transaction`** (live code, `core:database`)

```kotlin
@Transaction
suspend fun replaceAll(articles: List<ArticleEntity>, state: ArticlePageStateEntity) {
    deleteAll()
    upsert(articles)
    upsertPageState(state)
}
```

A transaction is the only thing on this list that is **atomic** (all writes or none). The local data source calls it inside `safeDbCall`. Prefer it over the app scope whenever the multi-step work is purely database work.

---

## Blocking Code and Main Safety

**[Kotlin]** A suspend function must be **main-safe**: callable from the main thread without blocking it. Blocking calls (file I/O through a blocking API, a blocking SDK, `Thread.sleep`) and CPU-heavy work must run on the right dispatcher. **[Project]** The class that owns the blocking or heavy work switches, with the injected `AppDispatchers`. Callers (ViewModels, use cases) never switch dispatchers. **[Project]** Android debug builds run StrictMode (`androidApp/src/debug/.../DebugChecks.kt`): disk or network access on the main thread shows as a `StrictMode` line in Logcat. Treat a new one as a bug.

**[Project]** A constructor and a property initializer are blocking code too, and they run where Koin first asks for the class: often the main thread, while the app starts. Open a file, a preferences file, a key store or a crypto provider `by lazy`, so the first suspend call does it on its own dispatcher (`SecureStoreImpl`, `DataCipherImpl`). `KoinGraphTest` on Android starts the app's graph on the main thread and fails on any disk or network access there.

| Work type | Dispatcher |
|---|---|
| Blocking I/O: a blocking file API, a blocking SDK call | `dispatchers.io` |
| CPU-heavy: parsing a large payload, sorting or diffing big lists, image processing | `dispatchers.default` |
| Room, DataStore, Ktor | Nothing: already main-safe ([Principles](#principles)) |
| Cheap mapping | Nothing |

```kotlin
// Illustrative. okio is available through core:datastore's API; any blocking file API follows the same rule.
class ArchiveFileReader(private val fileSystem: FileSystem, private val dispatchers: AppDispatchers) {
    suspend fun read(path: Path): ByteString = withContext(dispatchers.io) {
        fileSystem.read(path) { readByteString() }   // blocking okio call: safe inside io
    }
}

class ArticleSorter(private val dispatchers: AppDispatchers) {
    suspend fun sortByRelevance(items: List<Article>): List<Article> = withContext(dispatchers.default) {
        items.sortedByDescending { it.relevance() }  // CPU-heavy on large lists
    }
}
```

- **[Kotlin]** Never `Thread.sleep()` in a coroutine (it doesn't exist in `commonMain` anyway): use `delay()`, which suspends without blocking.
- **[KMP]** On iOS, `Dispatchers.Main` is the main queue and `io`/`default` are Kotlin/Native worker pools. The same rules apply. Objects can be shared across threads with the same data-race risks as on the JVM.

---

## Parallel Execution

**[Kotlin]** When two suspend calls are independent and their total latency matters, run them concurrently instead of one after the other. Calls where the second needs the first's result, or that must happen in order, stay sequential.

### Structured: `coroutineScope` + `async`

```kotlin
// Illustrative use case; the repositories return Result (kmp-error-handling)
class LoadDashboardUseCase(private val users: UserRepository, private val stats: StatsRepository) {
    suspend operator fun invoke(): Result<Dashboard, DashboardError> = coroutineScope {
        val userDeferred = async { users.getUser() }
        val statsDeferred = async { stats.getStats() }
        val userResult = userDeferred.await()
        val statsResult = statsDeferred.await()
        userResult.map { u ->
            Dashboard(user = u, stats = statsResult.fold(onSuccess = { it }, onFailure = { null }))   // stats are optional
        }
    }
}
```

- **[Kotlin]** In `coroutineScope`, a child that **throws** cancels its siblings and the scope rethrows: fail-fast.
- **[Project]** In this project, expected failures are values (`Result.Failure`), not exceptions. A `Failure` does **not** cancel the sibling; both calls finish, and you combine the results. Only bugs throw, and a bug should crash. To stop early on a `Failure`, check the first result and `cancel()` the other `Deferred` yourself.
- **[Kotlin]** `supervisorScope` lets one child fail without cancelling the others. You then handle each `await()`'s exception yourself. That is general Kotlin; in this project there's normally nothing to catch, so `coroutineScope` + `Result` is the default.

### `awaitAll` for many results

```kotlin
suspend fun fetchAll(ids: List<Long>): List<Result<Article, DataError.Remote>> = coroutineScope {
    ids.map { id -> async { remote.fetchArticle(id) } }.awaitAll()
}
```

**[Kotlin]** Bound the concurrency for big lists (a `Semaphore`, or chunking), so you don't open hundreds of requests at once.

### Separate `launch`es when no result is needed

```kotlin
// In a ViewModel (MviViewModel): two independent commands
viewModelScope.launch {
    launch { markAsSeen(articleId) }
    launch { prefetchRelated(articleId) }
}
```

**[Kotlin]** `viewModelScope` uses `Dispatchers.Main.immediate` with a `SupervisorJob`: work starts on the main thread, and a failing child doesn't cancel the ViewModel's other work. An exception thrown in a `launch` there is uncaught and crashes the app (by design here: it is a bug).

---

## Synchronization

| Need | Tool |
|---|---|
| A critical section that contains **suspend** calls (one command at a time, read-modify-write across suspension) | `Mutex` + `withLock` |
| Non-thread-safe, non-suspending state or API that must be used by one task at a time | A serial dispatcher: `dispatchers.io.limitedParallelism(1)` (or `default` for CPU work) |
| A single value updated atomically | `MutableStateFlow.update { }` (kotlin-flows [StateFlow](../kotlin-flows/SKILL.md#stateflow-for-held-state)) |
| Concurrent callers of the same call share **one** execution and its result (two screens refreshing at once) | `SingleFlight<K, V>` (`core:common`, [Single-flight](#single-flight-one-call-for-concurrent-callers)) |

### `Mutex`

**[Project]** This project serializes repository commands with a `Mutex` (live: `StoredPager`, behind every `Pager` in `core:common`, `refresh`/`refreshIfStale`/`loadNextPage` run inside `mutex.withLock`, so two refreshes can't interleave their writes). `SecureStoreImpl` combines both tools: `withContext(dispatchers.io) { mutex.withLock { … } }` around SharedPreferences.

```kotlin
// Illustrative
class InMemoryCache<K, V> {
    private val mutex = Mutex()
    private val map = mutableMapOf<K, V>()

    suspend fun getOrPut(key: K, compute: suspend () -> V): V = mutex.withLock {
        map[key] ?: compute().also { map[key] = it }
    }
}
```

- **[Kotlin]** `Mutex` is **not reentrant**: calling `getOrPut` again from inside `compute` (or any `withLock` on the same mutex while holding it) suspends forever.
- **[Kotlin]** The lock is held during `compute`, so all keys wait for one slow computation. Accept that, or compute outside the lock and re-check.
- **[Kotlin]** A class holding the `Mutex` must be a single instance (`@Single`); two instances have two locks. That is why `ArticleRepositoryImpl`, which holds the pager, is `@Single`.

### Single-flight: one call for concurrent callers

**[Project]** `SingleFlight<K, V>` (`core:common`, `coroutines/SingleFlight.kt`) runs one call per key at a time and hands its result to every caller that arrived while it ran. A `Mutex` would run the same request again for each waiting caller; single-flight makes one.

```kotlin
// core/common — paging/StoredPager.kt (live code, abridged)
    private val refreshFlight = SingleFlight<Unit, EmptyResult<DataError>>()

    override suspend fun refresh(): EmptyResult<DataError> = refreshFlight.run(Unit) { mutex.withLock { loadFirstPage() } }
```

- **[Project]** Nothing is cached: once the call ends, the next caller starts a new one. For a time-based cache, store the result (Room, a TTL) instead.
- **[Project]** A thrown failure reaches every waiting caller; expected failures are a returned `Result`, so they are shared like a success.
- **[Project]** Cancellation stays per caller: a cancelled waiter only stops waiting, and when the caller running the call is cancelled, a waiting caller runs it again.
- **[Kotlin]** Like a `Mutex`, the `SingleFlight` must live in a single instance (`@Single`) to be shared.

### `limitedParallelism(1)`: a serial dispatcher

```kotlin
// Illustrative: a non-thread-safe SDK object used from non-suspending calls
class LegacyIndex(private val index: NonThreadSafeIndex, dispatchers: AppDispatchers) {
    private val serial = dispatchers.io.limitedParallelism(1)   // create once per instance, not per call

    suspend fun add(entry: Entry) = withContext(serial) { index.add(entry) }
    suspend fun search(query: String): List<Entry> = withContext(serial) { index.search(query) }
}
```

- **[Kotlin]** `limitedParallelism(1)` guarantees **at most one task at a time**, not the **same thread**: successive tasks may run on different threads of the pool. It is right for "one at a time", wrong for APIs that require one specific thread (those need the API's own thread or queue).
- **[Kotlin]** A `withContext(serial)` block that **suspends** lets another task run in the gap. For critical sections that span suspension points, use `Mutex`.

---

## Scopes and the App Scope

**[Kotlin]** Every coroutine runs in a scope that defines its lifetime. Pick the scope by **who owns the work**:

| Scope | Lives as long as | Use for |
|---|---|---|
| `viewModelScope` | The ViewModel | Screen work: observing, commands started by the user on this screen |
| The caller's scope (`suspend fun`, `coroutineScope { }`) | The calling coroutine | Almost everything below the ViewModel: data sources, repositories and use cases are `suspend` and don't own a scope |
| The app scope (`ApplicationScope`, `core:common`) | The process | App-wide state (`stateIn(appScope, Eagerly, …)`: `ConnectivityObserverImpl`, settings stores) and commands that must finish when the screen leaves |
| `rememberCoroutineScope()` | The composition | UI-only work (scroll, snackbar) in composables |
| `GlobalScope` | Never: banned (Konsist) | n/a |

### The app scope (live code, `core:common`)

```kotlin
// coroutines/ApplicationScope.kt
class ApplicationScope(scope: CoroutineScope) : CoroutineScope by scope

// di/CoreCommonModule.kt
@Module
@ComponentScan("<base package>.core.common")
@Configuration
class CoreCommonModule {
    /** Lives as long as the process: for work that must outlive a screen (StateFlow caches, connectivity). */
    @Single
    fun applicationScope(dispatchers: AppDispatchers): ApplicationScope = ApplicationScope(CoroutineScope(SupervisorJob() + dispatchers.default))
}
```

Inject it by its type: no qualifier, so it can't be confused with another `CoroutineScope` (`kmp-di-koin`). A test passes `ApplicationScope(backgroundScope)`:

```kotlin
// Illustrative: an upload that must finish even if the user leaves the screen
@Single
class UploadRepositoryImpl(
    private val remote: UploadRemoteDataSource,
    private val local: UploadLocalDataSource,
    private val appScope: ApplicationScope,
) : UploadRepository {
    override suspend fun submit(draft: Draft): EmptyResult<UploadError> =
        appScope.async {
            remote.upload(draft)
                .flatMap { receipt -> local.markSent(draft.id, receipt) }
                .mapError(::toUploadError)
        }.await()   // the caller waits for the Result; if the caller is cancelled, only this await is cancelled
}
```

- **[Kotlin]** This is **not atomic**: the steps can still fail halfway (the remote succeeded, the local write failed). It only means that leaving the screen doesn't abort the work. For atomic writes use `@Transaction`.
- **[Kotlin]** `async` in a `SupervisorJob` scope keeps a thrown exception in the `Deferred` until someone `await`s it. If the caller already left, a thrown bug is never reported. `launch` instead sends it to the uncaught-exception handler (crash). With data sources returning `Result`, nothing is expected to throw; prefer `async` + `await` when the caller wants the `Result`, and `launch` for fire-and-forget.
- **[Kotlin]** Use the app scope for work that genuinely must outlive the screen. Using it by default turns cancellable screen work into work nobody can stop.

### A class that owns a scope

**[Kotlin]** Prefer the injected app scope. A class that creates its own scope (`CoroutineScope(SupervisorJob() + dispatchers.default)`) must `cancel()` it when its owner is done, or every coroutine in it leaks. Use `SupervisorJob()` so one failing child doesn't cancel the rest. **[Project]** `dispatchers.default`, never `Dispatchers.Default` (Konsist).

---

## Cooperative Cancellation

**[Kotlin]** Cancellation is cooperative: it takes effect at the next suspension point. Code that suspends regularly (calls to Room, Ktor, `delay`) is already cancellable. A long **CPU loop without suspension points** isn't: it runs to the end after its scope is cancelled. A **blocking call** can't be interrupted at all; cancellation is only observed after it returns.

### `ensureActive()`: a cheap check in CPU loops

```kotlin
suspend fun scoreAll(items: List<Article>): List<Scored> = withContext(dispatchers.default) {
    items.map { item ->
        ensureActive()                       // CoroutineScope.ensureActive(): throws if cancelled, no thread switch
        score(item)                          // pure CPU work, no suspension point
    }
}
```

In a plain `suspend fun` (no `CoroutineScope` receiver), write `currentCoroutineContext().ensureActive()`; a bare `ensureActive()` doesn't resolve there.

### `yield()`: check, and give others a turn

```kotlin
suspend fun reindex(entries: List<Entry>) = withContext(dispatchers.default) {
    entries.forEachIndexed { index, entry ->
        if (index % YIELD_EVERY == 0) yield()   // checks cancellation AND lets other coroutines on this dispatcher run
        index(entry)
    }
}
```

**Pick `ensureActive()`** when you only need to stop on cancellation. **Pick `yield()`** when a long loop also shouldn't monopolize a limited dispatcher (`default`, a `limitedParallelism` view). Neither helps inside a single blocking call.

---

## One-shot Callbacks and Timeouts

### `suspendCancellableCoroutine` for a single callback

**[Kotlin]** An API that answers **once** (`onResult`/`onError`) becomes a `suspend fun` with `suspendCancellableCoroutine`. An API that emits many times is a `callbackFlow` (kotlin-flows [callbackFlow](../kotlin-flows/SKILL.md#callbackflow-for-listener-based-apis)).

```kotlin
// Illustrative: a multiplatform SDK with a one-shot callback. A platform-only SDK lives in androidMain/iosMain behind a common interface.
suspend fun LocationClient.currentLocation(): Location = suspendCancellableCoroutine { continuation ->
    val request = requestSingleUpdate(
        onResult = { location -> continuation.resume(location) },
        onError = { error -> continuation.resumeWithException(error) },
    )
    continuation.invokeOnCancellation { request.cancel() }   // the caller left: stop the SDK work
}
```

- **[Kotlin]** Resume **exactly once**. A second `resume` on a continuation that has already resumed throws `IllegalStateException`. A resume after cancellation is ignored, so a late callback is harmless.
- **[Kotlin]** `invokeOnCancellation` releases what the request holds. Use `suspendCancellableCoroutine`, not `suspendCoroutine`, which can't be cancelled.
- **[Project]** The wrapper belongs in a data source, inside its error boundary: an SDK exception becomes a `Result.Failure` there, and `CancellationException` is rethrown ([Cancellation Safety](#cancellation-safety)).

### Timeouts

- **[Kotlin]** `withTimeout(ms) { }` throws `TimeoutCancellationException`, a **subclass of `CancellationException`**. The boundary's `catch (e: CancellationException) { throw e }` rethrows it, and an uncaught one in a `launch` ends that coroutine silently, like a cancellation. Prefer `withTimeoutOrNull(ms) { }` and handle `null` as the timeout.
- **[Project]** HTTP timeouts are not done with `withTimeout`. They are configured once in the Ktor client (`HttpTimeout` in `HttpClientFactory`) and surface as `HttpRequestTimeoutException`, which `safeRawApiCall` maps to `DataError.Network.REQUEST_TIMEOUT` (`kmp-network`).
- **[Kotlin]** Timeouts and backoff `delay`s run on virtual time in `runTest`, so they are testable without waiting.

---

## runBlocking

**[Kotlin]** `runBlocking` blocks the calling thread until its coroutine finishes. It exists to bridge from blocking code (a `main()` function, a blocking callback that must return a value) into coroutines.

**[Project]** Production code in this project doesn't need it. Everything that calls suspend code already runs in a coroutine (`viewModelScope`, `LaunchedEffect`, the app scope), and the network stack is Ktor, whose plugins and `Auth` token providers are `suspend` functions. Tests use `runTest`, never `runBlocking` (virtual time, uncaught-exception reporting).

Never use `runBlocking`:
- **On the main thread** (Android main thread, iOS main queue): it freezes the UI and risks ANRs and watchdog kills.
- **Inside a coroutine**: it blocks a thread of a shared pool and can deadlock when the work it waits for needs that thread.
- **To call a suspend function from code that could be a coroutine**: make the caller `suspend`, or launch in the right scope.

If a third-party API really forces a blocking callback on a background thread, isolate `runBlocking` in that adapter, in the platform source set that needs it, and document why.

---

## Testing

The setup (dispatchers, fakes, where tests live) is in **kmp-unit-testing**; tests crossing Room, `TestServer` or files are in **kmp-integration-testing**. Coroutine-specific rules:

- **[Kotlin]** Use `runTest`: virtual time makes `delay`, timeouts and backoff instant. Never `Thread.sleep` or a real `delay`.
- **[Project]** A class that switches dispatchers takes `AppDispatchers` in its constructor. Tests pass `TestAppDispatchers(StandardTestDispatcher(testScheduler))` (`core:testing`), so `withContext(dispatchers.io)` runs on the test scheduler. ViewModels need `Dispatchers.setMain(...)` in `@BeforeTest` and `resetMain()` in `@AfterTest`.
- **[Kotlin]** A hot coroutine the class under test starts in a scope you pass (the app scope) gets `backgroundScope`. Passing the test's own scope makes `runTest` wait for a coroutine that never finishes.
- **[Project]** Every new error boundary gets a test that a `CancellationException` is rethrown, like `SafeDbCallTest` and `SafeApiCallTest`.

```kotlin
@Test
fun sortsByRelevance_onTheTestScheduler() = runTest {
    val sorter = ArticleSorter(TestAppDispatchers(StandardTestDispatcher(testScheduler)))

    sorter.sortByRelevance(listOf(anArticle(relevance = 1), anArticle(relevance = 3)))
        .map { it.relevance() } shouldBe listOf(3, 1)
}
```

`TestAppDispatchers` maps `io`, `default` and `main` to the same test dispatcher. The test proves the logic runs on virtual time with no real threads; it doesn't prove which dispatcher was chosen. That is checked in review against [Blocking Code](#blocking-code-and-main-safety).

---

## Anti-patterns

| Mistake | Fix |
|---|---|
| `Dispatchers.IO` / `Dispatchers.Default` / `Dispatchers.Main` in production code | Injected `AppDispatchers` (`dispatchers.io`, …); Konsist fails the build otherwise |
| `withContext(dispatchers.io)` around Room, DataStore or Ktor calls | Remove it: they are already main-safe |
| `try`/`catch` in a repository, use case or ViewModel | Data sources return `Result` through `safe*Call`; the layers above combine `Result`s |
| A broad `catch (e: Exception)` around suspend calls without rethrowing cancellation | `catch (e: CancellationException) { throw e }` first, at the boundary only |
| `runCatching { suspendCall() }` | Banned (swallows cancellation); use a `safe*Call` boundary returning `Result` |
| Bare `ensureActive()` in a plain `suspend fun` | `currentCoroutineContext().ensureActive()` |
| `Thread.sleep()` in a coroutine | `delay()` (Detekt `SleepInsteadOfDelay`) |
| `suspend fun observeX(): Flow<T>` | Drop `suspend`: building a `Flow` doesn't suspend (Detekt `SuspendFunWithFlowReturnType`) |
| `withContext(NonCancellable)` around business logic | Only for short cleanup in `finally`; atomic DB work is a `@Transaction` DAO method |
| Calling app-scope work "atomic" | It only survives the screen; atomicity comes from a transaction |
| `@Named("applicationScope") CoroutineScope`, or any qualifier on a scope | `ApplicationScope`, injected by type |
| `GlobalScope.launch` | The injected app scope (or the caller's scope) |
| `limitedParallelism(1)` expected to pin one thread | It serializes tasks, not threads; use `Mutex` for sections that suspend |
| Calling `withLock` on a `Mutex` you already hold | `Mutex` isn't reentrant: restructure so the lock is taken once |
| `suspendCoroutine`, or resuming twice, for a callback API | `suspendCancellableCoroutine`, resume once, `invokeOnCancellation` to release |
| `withTimeout` whose exception is caught as a failure, or that silently ends a `launch` | `withTimeoutOrNull`; HTTP timeouts in Ktor's `HttpTimeout` |
| `runBlocking` in production or in a test | Make the caller `suspend` / launch in the right scope; `runTest` in tests |
| A class-owned `CoroutineScope` that is never cancelled | Inject the app scope, or `cancel()` the scope when the owner is done |

---

## Checklist: Writing Coroutine Code

- [ ] No `Dispatchers.*` in production code (only `AppDispatchers.kt` and `ObserveEffects.kt` are exempt); blocking work uses `dispatchers.io` and CPU-heavy work `dispatchers.default`, in the class that owns the work; Room, DataStore and Ktor calls aren't wrapped.
- [ ] `try`/`catch` around suspend calls exists only in error-boundary data sources (`safe*Call`, a store's boundary), with `catch (e: CancellationException) { throw e }` first and a test for it; no `runCatching`.
- [ ] Independent calls whose latency matters run concurrently (`coroutineScope` + `async`); dependent or ordered calls stay sequential; `Result` failures are combined, not thrown.
- [ ] `NonCancellable` only for short cleanup in `finally`; multi-write DB work is a `@Transaction` DAO method.
- [ ] Work that must outlive the screen runs in the injected `ApplicationScope`, with its failure behavior understood (`async` + `await` vs `launch`); no `GlobalScope`; a class-owned scope is cancelled with its owner.
- [ ] Synchronization fits: `Mutex` for suspend critical sections (not reentrant, single instance), `limitedParallelism(1)` for one-at-a-time non-suspending access, `update { }` for single values.
- [ ] Long CPU loops call `ensureActive()` (or `currentCoroutineContext().ensureActive()` in a plain `suspend fun`) or `yield()`.
- [ ] One-shot callbacks use `suspendCancellableCoroutine` with a single resume and `invokeOnCancellation`; multi-shot ones use `callbackFlow` (kotlin-flows).
- [ ] Timeouts use `withTimeoutOrNull`, or Ktor's `HttpTimeout` for HTTP.
- [ ] No `runBlocking` in production code or tests; `delay()`, never `Thread.sleep()`.
- [ ] Tests: `runTest`, `TestAppDispatchers(StandardTestDispatcher(testScheduler))`, `backgroundScope` for hot work, `setMain` for ViewModels, no real delays. Green on Android and iOS.
