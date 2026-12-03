---
name: kotlin-flows
description: |
  Kotlin Flows for Kotlin Multiplatform (Android + iOS) — Flow types (Flow, StateFlow, SharedFlow, Channel, callbackFlow) and their delivery semantics, stateIn/shareIn and SharingStarted, operators, flowOn and the injected AppDispatchers, backpressure, error handling in streams, lifecycle-aware collection (collectAsStateWithLifecycle, ObserveEffects), offline-first observation, and testing flows with Turbine. Use this skill whenever writing or reviewing Flows, reactive chains, flow operators, or converting callbacks to flows. Trigger on phrases like "Flow", "StateFlow", "SharedFlow", "MutableStateFlow", "MutableSharedFlow", "Channel", "callbackFlow", "stateIn", "shareIn", "SharingStarted", "WhileSubscribed", "flowOn", "collectLatest", "mapLatest", "flatMapLatest", "flatMapConcat", "combine", "zip", "merge", "debounce", "sample", "distinctUntilChanged", "conflate", "buffer", "backpressure", "catch", "retry", "receiveAsFlow", "awaitClose", "reactive", "offline-first flow", "onStart", "onCompletion", "collectAsStateWithLifecycle", "ObserveEffects", "repeatOnLifecycle", or "Turbine".
---

# Kotlin Flows (KMP)

> For cancellation safety, parallel execution, synchronization, scopes, and blocking code patterns, see **kotlin-coroutines**. For how errors are typed, see **kmp-error-handling**; for where repositories, data sources and ViewModels sit, see **kmp-clean-architecture**, **kmp-data-layer** and **kmp-presentation-mvi**.

Rules in this skill carry a level, so you know which ones are negotiable:

| Tag | Meaning |
|---|---|
| **[Kotlin]** | General kotlinx.coroutines behavior or best practice: true in any Kotlin project |
| **[KMP]** | What changes because the code must compile and run on Android **and** iOS |
| **[Project]** | A mandatory rule of this template, often enforced by the build (Konsist, Detekt, module checks) |
| *depends on use case* | A choice; the text says what decides it |

Versions this skill was checked against (`gradle/libs.versions.toml`): Kotlin 2.4.21, kotlinx-coroutines 1.11.0, JetBrains Lifecycle 2.11.0, Room 3.0.3 (`androidx.room3`), DataStore 1.3.0, Turbine 1.2.1. Look up APIs there when they change. Never trust a version number from this text.

## Project rules at a glance

- **[Project] Dispatchers are injected.** Production code uses `AppDispatchers` (`core:common`: `main`, `io`, `default`), e.g. `flowOn(dispatchers.io)`, never `Dispatchers.IO`/`Default`/`Main`. `kmp-mobile-app-template` golden rule 7. Konsist enforces it (`CodingRulesTest.dispatchers_areInjected_neverReferencedDirectly`): `Dispatchers.` is allowed only in `AppDispatchersImpl` (the binding) and in `ObserveEffects`, which needs `Dispatchers.Main.immediate` (`AppDispatchers` has no `immediate`). Tests may call `Dispatchers.setMain(...)`.
- **[Project] Observing never fails.** Observation is `Flow<T>`, never `Flow<Result<…>>`. Commands are `suspend` functions returning `Result`/`EmptyResult` (`kmp-error-handling`).
- **[Project] Screens collect in exactly two ways:** `collectAsStateWithLifecycle()` for state and `ObserveEffects(...)` for effects. A screen never writes its own `LaunchedEffect { flow.collect { } }` or `repeatOnLifecycle`.
- **[Project] ViewModels extend `MviViewModel`.** State changes go through `updateState { }`, effects through `sendEffect(...)`. Screens never create their own `MutableStateFlow`, `Channel` or `SharedFlow` for this.
- **[KMP] Platform callback APIs** (Android `ConnectivityManager`, iOS `nw_path_monitor`, sensors, location) are wrapped in `androidMain`/`iosMain` and exposed to shared code through a `commonMain` interface. `callbackFlow` itself is common API: use it in `commonMain` when the callback API you wrap is multiplatform.
- **[KMP]** Everything in this skill is from `kotlinx-coroutines-core` and works on both platforms, except where a section says otherwise. There are no `LiveData`, `Activity`/`Fragment` or `lifecycleScope` APIs in shared code.

---

## Flow Types: what they actually guarantee

**[Kotlin]** Pick a type by its delivery semantics, not by how many subscribers you expect.

| | `Flow` (`flow { }`, operators) | `StateFlow` | `SharedFlow` | `Channel` + `receiveAsFlow()` | `callbackFlow` / `channelFlow` |
|---|---|---|---|---|---|
| Cold / hot | **Cold**: runs once per collector, only while collected | **Hot**: exists without collectors | **Hot** | **Hot** (the channel exists; elements wait in it) | **Cold** builder backed by a channel: registers per collector, unregisters on cancel |
| Holds a current value | No | **Yes**, always (`.value`) | Only the replay cache | No | No |
| New collector receives | Everything, from the start | The current value, then changes | The last `replay` values, then new ones | The elements still in the buffer, then new ones | Everything from its own registration |
| Fan-out | Each collector gets its own run | Broadcast | Broadcast: every active collector gets every value | **Point-to-point**: each element goes to exactly one collector | Each collector gets its own run |
| No collector | Nothing runs | Value is still updated | Values dropped (kept only in the replay cache) | Elements are **kept** in the buffer (sender suspends when it's full) | Nothing registered |
| Buffer / overflow | None (collector speed, see §Backpressure) | Conflated: slow collectors see only the latest | `replay` + `extraBufferCapacity`, `BufferOverflow` | Capacity (`RENDEZVOUS`, `BUFFERED` = 64, `CONFLATED`, `UNLIMITED`) | `BUFFERED` (64) by default, change with `.buffer(...)`/`.conflate()` |
| Duplicates | Emitted as is | Equal values are skipped (`equals`) | Emitted as is | Sent as is | Sent as is |
| Completes | When the block ends | Never | Never | When closed | When closed / collector cancels |

### Selection guide

| You need… | Use | Example in this repo |
|---|---|---|
| A current value that every reader, including a new one, must see | `StateFlow` | `MviViewModel.state`, `ConnectivityObserver.status` |
| Each one-off event handled **once**, and **kept** while nobody collects (rotation, screen in background) | Buffered `Channel` + `receiveAsFlow()` | `MviViewModel.effects` (via `sendEffect`) |
| Every **currently active** collector to see every event, and losing events with no collector is acceptable | `SharedFlow` (`replay = 0`) | An in-app event bus several observers listen to at the same time (none today) |
| New collectors to get the last N events too | `SharedFlow(replay = N)` or `shareIn(replay = N)` | *depends on use case* |
| A reactive read from a multiplatform library | That library's `Flow`, returned as-is | Room 3 DAO `observeAll()`, `DataStore.data` |
| To adapt a listener/callback API that emits many times | `callbackFlow` + `awaitClose { unregister }` | `ConnectivityObserverImpl` (Android + iOS) |
| A one-time result | A `suspend fun` (no Flow) | `ArticleRemoteDataSource.fetchPage(...)` |
| A computed stream that isn't any of the above | `flow { }` / operators on other flows | `ObserveArticleFeedUseCase` (`combine`) |

Rules of thumb that are **wrong** on their own: "one subscriber → Channel" and "many subscribers → SharedFlow". A `SharedFlow` with one subscriber still drops events emitted while that subscriber is away; a `Channel` with two collectors splits the events between them. Decide by the two questions *must a missed event wait?* and *should every collector see it, or only one?*.

### StateFlow for held state

```kotlin
// In a ViewModel: MviViewModel owns the MutableStateFlow; you only reduce.
updateState { copy(isRefreshing = true) }

// In any other class (a store, an observer) that holds state:
private val mutableStatus = MutableStateFlow(SyncStatus.Idle)
val status: StateFlow<SyncStatus> = mutableStatus.asStateFlow()   // expose read-only

mutableStatus.update { current -> current.next() }                // atomic read-modify-write
```

- **[Kotlin]** `update { }` is an atomic compare-and-set loop: under contention the lambda **can run more than once**, so it must be pure (no `sendEffect`, logging, I/O or counters inside). `value = value.copy(...)` is a non-atomic read-then-write: two threads lose one update. Always use `update { }` (in ViewModels, `updateState { }`, which wraps it).
- **[Kotlin]** `StateFlow` is conflated and skips values equal to the current one. A collector may miss intermediate states (`Loading` → `Loaded` set back-to-back is seen as `Loaded`); never use a `StateFlow` to deliver events. `distinctUntilChanged()` on a `StateFlow` is redundant.
- **[Kotlin]** The state class must be immutable (`data class` with `val`s and read-only collections). Mutating a list inside the current value doesn't emit, because the reference is equal.
- **[Kotlin]** A `StateFlow` never completes: `collect` on it never returns, and `onCompletion` only runs on cancellation.

### SharedFlow for broadcast events

```kotlin
private val mutableMessages = MutableSharedFlow<ChatMessage>(
    replay = 0,                                   // new subscribers don't get old messages
    extraBufferCapacity = 64,                     // room for bursts while subscribers are slow
    onBufferOverflow = BufferOverflow.DROP_OLDEST // when even that is full: drop the oldest, never suspend the emitter
)
val messages: SharedFlow<ChatMessage> = mutableMessages.asSharedFlow()
```

- `replay`: how many past values a **new** subscriber receives immediately. They also count toward the buffer.
- `extraBufferCapacity`: extra room, beyond `replay`, for values not yet taken by **slow active** subscribers. It is **not** a store for "no subscriber yet".
- `onBufferOverflow`: what happens when the buffer (`replay + extraBufferCapacity`) is full and a subscriber is slow.
  - `SUSPEND` (default): `emit` waits for the slowest subscriber.
  - `DROP_OLDEST` / `DROP_LATEST`: never wait, lose a value. Allowed **only** when `replay` or `extraBufferCapacity` is > 0 (otherwise the constructor throws `IllegalArgumentException`).
- **[Kotlin] No subscribers:** the buffer is not used. Each value goes into the replay cache if `replay > 0` (displacing the oldest), otherwise it is **dropped**. `emit` doesn't suspend then. This is why one-off UI effects are not a `SharedFlow`: an effect sent while the screen is between collections (rotation, back stack) would be gone. `MviViewModel` uses a buffered `Channel` for that reason (see the comment in `core/presentation/.../mvi/MviViewModel.kt`).
- **[Kotlin] `tryEmit`** (non-suspending) returns `false` and **drops the value** whenever it would have to suspend. With the default `MutableSharedFlow()` (no buffer, `SUSPEND`) that is every time a subscriber is present. Use `emit` from a coroutine, or give the flow buffer capacity and a drop strategy, and check `tryEmit`'s result when losing a value matters.

### Channel for one-off effects (the template's effect pipe)

```kotlin
// core:presentation — MviViewModel (live code, abridged)
private val effectChannel = Channel<F>(Channel.BUFFERED)   // 64 slots; elements wait while nobody collects
val effects: Flow<F> = effectChannel.receiveAsFlow()

protected fun sendEffect(effect: F) {
    viewModelScope.launch { effectChannel.send(effect) }  // suspends instead of dropping when full: nothing is lost
}
```

- **[Project]** Screens call `sendEffect(...)` and collect with `ObserveEffects`. They never declare their own `Channel`.
- **[Kotlin]** A channel is point-to-point: each element is received by **one** collector. Two collectors of `effects` would each get some of the effects. Exactly one `Entry` collects a screen's effects.
- **[Kotlin]** `receiveAsFlow()` allows re-collection (a new collector continues where the last one stopped). `consumeAsFlow()` may be collected only once and cancels the channel when that collector stops; don't use it for effects.
- **[Kotlin]** Capacities: `RENDEZVOUS` (0; `send` waits for a receiver, the old template example `Channel<Event>()`), `BUFFERED` (64), `CONFLATED` (keeps only the latest: wrong for effects), `UNLIMITED` (never suspends, can grow without bound).
- **[Kotlin] Delivery is at most once at the edge:** an element already taken from the channel by a collector that is cancelled at that very moment (screen stopping) is not put back. `ObserveEffects` collects on `Dispatchers.Main.immediate`, so an effect is handled in the same frame it is received, which shrinks that window to practically nothing. Don't put the effect's handling on another dispatcher.

### callbackFlow for listener-based APIs

The real example: connectivity on Android, wrapped behind the common `ConnectivityObserver` interface (`core:network`).

```kotlin
// core:network — androidMain/…/connectivity/ConnectivityObserverImpl.kt (live code)
@Single
class ConnectivityObserverImpl(
    @Provided context: Context,
    @Named(KoinQualifiers.APP_SCOPE) appScope: CoroutineScope,
) : ConnectivityObserver {
    private val connectivityManager = context.getSystemService(ConnectivityManager::class.java)

    override val status: StateFlow<ConnectivityStatus> = callbackFlow {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                val usable = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                trySend(if (usable) ConnectivityStatus.AVAILABLE else ConnectivityStatus.UNAVAILABLE)
            }
            override fun onLost(network: Network) { trySend(ConnectivityStatus.UNAVAILABLE) }
            override fun onUnavailable() { trySend(ConnectivityStatus.UNAVAILABLE) }
        }
        connectivityManager.registerDefaultNetworkCallback(callback)
        awaitClose { connectivityManager.unregisterNetworkCallback(callback) }   // ← runs when the collector is cancelled
    }
        .distinctUntilChanged()
        .stateIn(appScope, SharingStarted.Eagerly, ConnectivityStatus.UNKNOWN)
}
```

The iOS `actual` (`iosMain/…/ConnectivityObserverImpl.kt`) is the same shape: `nw_path_monitor_create()` + `nw_path_monitor_set_update_handler { trySend(...) }` on a background dispatch queue, `nw_path_monitor_start`, and `awaitClose { nw_path_monitor_cancel(monitor) }`. Shared code only sees `ConnectivityObserver.status: StateFlow<ConnectivityStatus>`.

When the callback API is itself multiplatform (a KMP library that exposes `addListener`/`removeListener`), the same code lives in `commonMain`:

```kotlin
// commonMain — the library is multiplatform, so no expect/actual is needed
fun PlayerClient.observeProgress(): Flow<Progress> = callbackFlow {
    val listener = ProgressListener { progress -> trySend(progress) }
    addListener(listener)
    awaitClose { removeListener(listener) }
}.conflate()   // a progress value is state: only the latest matters
```

Rules:
- **[Kotlin] `awaitClose { … }` is mandatory and last.** It suspends until the flow is closed or the collector cancels, then runs the cleanup. If the block ends without `awaitClose` (and without `close()`), `callbackFlow` throws `IllegalStateException` ("'awaitClose { yourCallbackOrListener.cancel() }' should be used in the end of callbackFlow block"). The flow doesn't silently complete. Without cleanup in `awaitClose`, the listener leaks and keeps firing after the screen or class is gone.
- **[Kotlin] Register, then `awaitClose`; unregister exactly what you registered.** Keep the listener in a local `val` so the same instance is removed.
- **[Kotlin] `trySend` from callbacks** is thread-safe (Android binder threads, an iOS dispatch queue). It never suspends: it **fails and drops the value** when the buffer (default 64) is full. For state-like streams (status, position, progress) put `.conflate()` (or `.buffer(Channel.CONFLATED)`) right after `callbackFlow` so the latest value always wins. For event streams where every value matters, use `.buffer(Channel.UNLIMITED)` deliberately, or check `trySend(...).isFailure`. `send` (suspending) is only usable from the builder's own coroutine, not from a callback.
- **[Kotlin] Terminal errors** from the API: `close(exception)` (collectors see the exception, see §Error handling). Normal end of the stream: `close()`.
- **[Kotlin] One-shot callbacks** (a single `onResult`/`onError`) are not streams: wrap them with `suspendCancellableCoroutine` (kotlin-coroutines), not `callbackFlow`.
- **[Kotlin] `callbackFlow` is cold:** every collector registers its own listener. Share one registration with `stateIn`/`shareIn`, as `ConnectivityObserverImpl` does.

### Anti-pattern: one-shot fetch in a flow builder

```kotlin
// WRONG — a suspend function pretending to be a flow; collectors expect a stream that keeps emitting
fun fetchPage(offset: Int): Flow<ArticlePageResponse> = flow {
    emit(client.get(ArticlesEndpoints.ARTICLES).body())
}

// CORRECT — a suspend function; in this template it also returns a typed Result (kmp-data-layer)
suspend fun fetchPage(offset: Int, limit: Int): Result<ArticlePageResponse, DataError.Remote>
```

**[Kotlin]** A `Flow` is for values that change over time. A single result is a `suspend fun`: simpler to call, to test, and to combine with `Result` helpers.

### Offline-first: observe local, command remote

**[Project]** Room 3 (`androidx.room3`, multiplatform, in `core:database` `commonMain`) is the single source of truth. Its DAO `Flow`s re-emit after every write, so a refresh never returns data to the UI: it writes, and the observed `Flow` updates. The layers (live code in `feature/articles`):

```kotlin
// core:database — DAO: a reactive read (Room 3 runs the query off the main thread, on dispatchers.io via buildAppDatabase)
@Query("SELECT * FROM articles ORDER BY position")
fun observeAll(): Flow<List<ArticleEntity>>

// feature:articles:data — local data source: passes the Flow through, wraps only writes in safeDbCall
override fun observeArticles(): Flow<List<ArticleEntity>> = dao.observeAll()

// feature:articles:data — remote data source: a one-shot suspend call, never a Flow
override suspend fun fetchPage(offset: Int, limit: Int): Result<ArticlePageResponse, DataError.Remote> =
    safeApiCall { client.get(ArticlesEndpoints.ARTICLES) { /* params */ } }

// feature:articles:data — repository: observation maps to domain; the command writes into Room
override fun observeArticles(): Flow<List<Article>> =
    local.observeArticles().map { rows -> rows.map { it.toDomain() } }

override suspend fun refresh(): EmptyResult<ArticlesError> = mutex.withLock {
    remote.fetchPage(offset = 0, limit = PAGE_SIZE)
        .flatMap { page -> local.replaceAll(page.toEntities(0), /* page state */) }
        .mapError(::toArticlesError)
}   // no return value for the UI: the DAO Flow emits the new rows

// feature:articles:presentation — ViewModel: observe into state, call the command separately
init {
    observeFeed().onEach { feed -> updateState { copy(articles = feed.articles.map { it.toUiModel() }) } }
        .launchIn(viewModelScope)
    refresh(onlyIfStale = true)
}
```

- **[Project]** Never wrap fetch-and-store in a `flow { }` builder, and never return `Flow<Result<…>>`. Observation can't fail (a failing Room read is a bug and crashes), while the command returns a `Result` the ViewModel turns into a message.
- **[Project]** The ViewModel never observes a network response. Offline, refresh and a second screen all show the same rows.
- **[KMP]** Don't name a data source or repository after the technology (`RoomArticleDataSource`, `OfflineFirstArticleRepository`): use `…Impl` (ADR 0003). If a module doesn't use Room, the same shape applies to any local reactive source (a `DataStore<T>.data` flow, an in-memory `MutableStateFlow`).

---

## stateIn and shareIn

**[Kotlin]** `stateIn`/`shareIn` turn a **cold** flow into a **hot** one shared by every collector: one upstream collection, many readers. The `started` policy decides when that upstream runs:

| `SharingStarted` | Upstream starts | Upstream stops | Use when |
|---|---|---|---|
| `WhileSubscribed(stopTimeoutMillis = 5_000)` | At the first collector | `stopTimeoutMillis` after the last collector leaves (restarts on the next one) | The upstream costs something while running (location, sensors, sockets, a heavy query) and only matters while the UI shows it |
| `Lazily` | At the first collector | Never (lives as long as the scope) | Starting is expensive or has side effects, but once started the value should stay current |
| `Eagerly` | Immediately, in `scope` | Never (lives as long as the scope) | `.value` must be correct even before anyone collects. App-wide singletons in the app scope |

- **[Kotlin]** `WhileSubscribed` keeps the last value by default (`replayExpirationMillis = Long.MAX_VALUE`). A returning collector first sees the stale value, then fresh ones. Pass `replayExpirationMillis = 0` to reset to `initialValue` instead.
- **[Kotlin]** The `5_000` timeout exists for **Android configuration changes**: rotation briefly drops the collector, and 5 s is long enough not to restart the upstream. On iOS there is no such recreation; the timeout is harmless there.
- **[Kotlin]** The suspending overload `stateIn(scope)` (no `started`, no `initialValue`) waits for the first upstream value and then shares eagerly. Use it when there is no meaningful initial value.
- **[Kotlin]** The `scope` decides the lifetime. `viewModelScope` dies with the ViewModel. The app scope (`@Named(KoinQualifiers.APP_SCOPE) CoroutineScope`, `core:common`, `SupervisorJob` + `default` dispatcher) lives as long as the process. Never use `GlobalScope` (Konsist rule).

### In ViewModels: the template's default is `launchIn` into `updateState`

**[Project]** `MviViewModel` owns one `MutableStateFlow`, so a screen's observed data is folded into it instead of being a separate `stateIn` flow:

```kotlin
init {
    observeFeed()                                         // Flow<ArticleFeed> from a use case
        .onEach { feed -> updateState { copy(articles = feed.articles.map { it.toUiModel() }, endReached = feed.endReached) } }
        .launchIn(viewModelScope)
}
```

This collects for as long as the ViewModel lives, including while its screen is hidden in the back stack, like `Eagerly` in `viewModelScope`. That is the right trade-off for Room and DataStore flows (cheap, idle until a write). For an upstream that costs something while active (location, a socket, a polling loop), don't keep it running for a hidden screen. Either:
- *depends on use case*: expose it as its own `StateFlow` with `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)` and collect it in the `Entry` with `collectAsStateWithLifecycle()` next to `state`; or
- start and stop it from events the screen sends (e.g. `Started`/`Stopped` from the `Entry`), cancelling the collecting `Job`.

A read-only derived state outside `MviViewModel` (a shared helper, a non-MVI class) also uses `stateIn`:

```kotlin
val summary: StateFlow<CartSummary> = combine(cart.observeItems(), prices.observePrices()) { items, prices ->
    CartSummary.of(items, prices)
}.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5_000), initialValue = CartSummary.Empty)
```

### Outside ViewModels: app-scoped state

```kotlin
// ConnectivityObserverImpl: Eagerly, because callers read status.value without collecting
override val status: StateFlow<ConnectivityStatus> = callbackFlow { /* … */ }
    .distinctUntilChanged()
    .stateIn(appScope, SharingStarted.Eagerly, ConnectivityStatus.UNKNOWN)
```

- `Eagerly` when the value must be current at all times (connectivity, settings stores in `kmp-data-layer` §DataStore: synchronous reads after startup).
- `Lazily` when the first collection is the right moment to start (an expensive subscription nobody may ever need), and it should then stay current.
- `WhileSubscribed` when nobody needs it while nothing observes it.

### Don't share what has one collector

```kotlin
// WRONG — shareIn adds a hot coroutine, a buffer and a scope for nothing: there is one collector
val feed = repository.observeArticles().shareIn(viewModelScope, SharingStarted.Lazily)

// CORRECT — one collector: just collect the cold flow
repository.observeArticles().onEach { /* … */ }.launchIn(viewModelScope)
```

`shareIn`/`stateIn` exist to give several collectors **one** upstream (one DB observer, one socket, one listener registration). With a single collector they add nothing. A `Channel` is **not** the replacement: it changes the semantics (point-to-point, elements wait), which is right for effects and wrong for data.

### shareIn configuration

```kotlin
val messages: SharedFlow<ChatMessage> = socket.incoming()          // cold: one connection per collector
    .shareIn(
        scope = appScope,
        started = SharingStarted.WhileSubscribed(5_000),            // close the socket when nobody listens
        replay = 0,                                                // live events only
    )
```

- `replay = 0` (default): only future emissions. Right for events.
- `replay = 1`: new subscribers immediately get the most recent value. If that's what you want, it usually means the thing is **state**: prefer `stateIn`, which also gives `.value` and de-duplication.
- `replay > 1`: a short history (the last N chat messages). Think about memory and about whether old items are still valid.
- Upstream errors end the sharing coroutine and are **not** delivered to collectors (they're reported to the scope's exception handler). Handle expected failures with `catch`/`retry` **before** `shareIn`/`stateIn`.

---

## Flow Operators

| Need | Operator | Notes |
|---|---|---|
| Transform each value | `map` | Sequential; a slow `map` slows the whole chain |
| Transform, but cancel the previous transform when a new value arrives | `mapLatest` | For suspend transforms where only the newest input matters (search) |
| Switch to a new **flow** per value, cancelling the previous one | `flatMapLatest` | Search, "observe the item with the selected id" |
| Run each value's flow to completion, in order | `flatMapConcat` | Ordered processing; the next starts only when the previous flow completes |
| Run values' flows concurrently | `flatMapMerge(concurrency = n)` | Order not preserved; bound the concurrency |
| Latest values of N flows, whenever any changes | `combine` | Emits nothing until **every** source has emitted once |
| Pair emissions 1:1 | `zip` | Waits for both; completes when either completes |
| Interleave several flows into one | `merge` | No pairing; emissions as they come |
| Skip consecutive duplicates | `distinctUntilChanged` (`…By { key }`) | Redundant on a `StateFlow` |
| Wait for input to settle (typing) | `debounce(ms)` | Emits a value only after `ms` without a newer one. `@FlowPreview` |
| Throttle a fast stream to one value per period | `sample(ms)` | Emits the latest value at each tick. `@FlowPreview` |
| Side effect per value, keep the value | `onEach` | Pairs with `launchIn(scope)` |
| Emit something before upstream starts | `onStart { emit(x) }` | Also runs on every re-collection |
| Run when the flow ends (completion, error **or cancellation**) | `onCompletion { cause -> }` | `cause == null` only on normal completion |
| Handle an upstream exception | `catch { e -> }` | Upstream only (§Error handling) |
| Re-collect upstream after an exception | `retry(n) { e -> }` / `retryWhen { e, attempt -> }` | Predicate must select expected failures |
| Decouple producer and consumer speed | `buffer`, `conflate`, `collectLatest` | §Backpressure |

**[Kotlin]** Some operators carry opt-in annotations: `debounce` and `sample` are `@FlowPreview`; others (`flatMapLatest`, `mapLatest`, `flatMapConcat`, `flatMapMerge`) may need `@OptIn(ExperimentalCoroutinesApi::class)` depending on the coroutines version. Follow the compiler's message and opt in at the narrowest declaration.

**[Kotlin]** Every `…Latest` operator (`mapLatest`, `flatMapLatest`, `collectLatest`) **cancels** the work for the previous value. That work must be cancellable (suspend calls, no blocking loops: kotlin-coroutines §Cancellation) and must not leave half-written state.

### Search pipeline (MVI)

The query lives in state; the ViewModel derives the results from it:

```kotlin
@KoinViewModel
class ArticleSearchViewModel(
    private val searchArticles: SearchArticlesUseCase,          // suspend (query) -> Result<List<Article>, ArticlesError>
) : MviViewModel<ArticleSearchUiState, ArticleSearchUiEvent, Nothing>(ArticleSearchUiState()) {

    init {
        state.map { it.query.trim() }
            .distinctUntilChanged()                              // only real query changes (not other state fields)
            .debounce(300)                                       // wait until typing pauses
            .mapLatest { query ->                                // a newer query cancels the running search
                if (query.isBlank()) Result.Success(emptyList()) else searchArticles(query)
            }
            .onEach { result ->
                result
                    .onSuccess { found -> updateState { copy(results = found.map { it.toUiModel() }, error = null) } }
                    .onFailure { error -> updateState { copy(error = error.toMessage()) } }
            }
            .launchIn(viewModelScope)
    }

    override fun onEvent(event: ArticleSearchUiEvent) = when (event) {
        is ArticleSearchUiEvent.QueryChanged -> updateState { copy(query = event.query) }
    }
}
```

- `mapLatest` when the search is a `suspend` command (template default: commands return `Result`). Use `flatMapLatest { query -> repository.observeSearch(query) }` when the search result is itself an observed `Flow` (a local search over Room).
- `distinctUntilChanged` **before** `debounce` drops non-query state changes; the first value (the initial empty query) passes through the debounce after 300 ms.
- **Test with virtual time** (§Testing): `advanceTimeBy(300)`, never a real delay.

### combine: latest from several flows

```kotlin
// feature:articles:domain — ObserveArticleFeedUseCase (live code)
operator fun invoke(): Flow<ArticleFeed> =
    combine(repository.observeArticles(), repository.observeEndReached()) { articles, endReached ->
        ArticleFeed(articles.filter { it.title.isNotBlank() }, endReached)
    }.distinctUntilChanged()
```

- **[Kotlin]** `combine` emits only after **each** source has emitted at least once. A source that never emits (a `SharedFlow` with no replay, a flow waiting on network) silently blocks everything. Give such sources a starting value: `.onStart { emit(default) }`, or use a `StateFlow`.
- `distinctUntilChanged()` afterwards skips re-emissions when one source re-emits an equal value.
- Up to 5 flows have typed overloads; more use `combine(listOf(...)) { array -> }`.

### onStart / onCompletion: what they are (and aren't) for

```kotlin
// WRONG — onCompletion never runs for a Room/StateFlow observation (it never completes),
// so isLoading would stay true forever; and an error would skip straight past both.
repository.observeArticles()
    .onStart { updateState { copy(isLoading = true) } }
    .onCompletion { updateState { copy(isLoading = false) } }
    .launchIn(viewModelScope)
```

**[Project]** Loading in this template is **state around commands**, not around observation:
- A command sets its flag before and clears it after the suspend call, whatever the result: `updateState { copy(isRefreshing = true) }`, `refreshArticles()`, `updateState { copy(isRefreshing = false) }` (`ArticleListViewModel`).
- "Nothing to show yet" is derived: `val isInitialLoading get() = isRefreshing && articles.isEmpty()` (`kmp-presentation-mvi` §Loading).

Legitimate uses:
- `onStart { emit(initial) }`: give a flow a first value (for `combine`, or to show a placeholder until a slow source answers).
- `onCompletion { cause -> }`: cleanup or logging that must run however the flow ends. `cause` is `null` on normal completion, a `CancellationException` on cancellation, or the failure. Don't swallow it.
- For a **finite** flow (a download with progress that completes), a loading flag in `onStart`/`onCompletion` is fine, because it does complete. Even then, prefer deriving it from the emitted values (`Progress` vs `Done`).

---

## Error handling in streams

- **[Project]** Observation flows (Room, DataStore, `StateFlow`s) don't model failure: no `Flow<Result<…>>`, no `catch` that turns a DAO error into an empty list. A failing local read is a bug and should crash to `CrashReporter` (`kmp-error-handling` §Who catches what).
- **[Kotlin] `catch { e -> }` handles exceptions from upstream only.** It is transparent to downstream: an exception thrown in `collect`/`onEach` *after* the `catch` is not caught. It also does not intercept the cancellation of the collecting coroutine. Put it right after the operators whose failures you expect. Inside `catch` you may `emit(fallback)`, rethrow, or map to a domain value.
- **[Kotlin] Never swallow `CancellationException`.** Don't wrap a `collect` in `try { } catch (e: Exception) { }` or `runCatching { }` without rethrowing it, and don't catch `Throwable` in a flow builder: a swallowed cancellation keeps a cancelled screen's work running (kotlin-coroutines §Cancellation Safety). The `catch` operator and `onCompletion` are the cancellation-safe tools.
- **[Kotlin] A failure terminates the flow.** After `catch` emits a fallback, the upstream is gone; a long-lived stream that should survive errors needs `retry`/`retryWhen` (re-collects upstream), placed before `catch`.
- **[Kotlin] `retry`/`retryWhen`**: the predicate must select **expected, transient** failures, never `true` for everything (that retries programming errors forever). Back off with `delay` inside `retryWhen` (it suspends, so it is cancellable and testable with virtual time):

  ```kotlin
  socket.incoming()
      .retryWhen { cause, attempt ->
          if (cause is SocketDisconnectedException && attempt < 5) { delay(1_000L * (attempt + 1)); true } else false
      }
      .catch { e -> emit(ChatEvent.Disconnected) }      // after retries are exhausted
  ```

- **[Project] HTTP retries are not done with `Flow.retry`.** Requests are `suspend` calls, and retries (with backoff, idempotent methods only) are configured once in the Ktor client (`HttpRequestRetry`, `kmp-network`). Flow retries are for long-lived streams only.
- **[Kotlin]** An exception thrown inside a `callbackFlow` callback doesn't reach the collector; call `close(exception)` instead (§callbackFlow).

---

## flowOn placement and threading

**[Project]** Use the injected `AppDispatchers` (`dispatchers.io` for blocking I/O, `dispatchers.default` for CPU work). Never `Dispatchers.IO`.

```kotlin
class ArticleArchiveReader(
    private val fileSystem: FileSystem,
    private val dispatchers: AppDispatchers,
) {
    fun observeArchive(path: Path): Flow<Archive> = flow {
        emit(readFromDisk(path))          // blocking okio read
    }
        .map(::parse)                     // CPU work: runs on the same dispatcher as the line above
        .flowOn(dispatchers.io)           // ← affects flow { } and map above it
}

// collector — runs on the caller's dispatcher (Main in viewModelScope)
reader.observeArchive(path).onEach { archive -> updateState { copy(archive = archive.toUiModel()) } }.launchIn(viewModelScope)
```

```kotlin
// WRONG — collect is terminal: nothing comes after it, and flowOn can never move collection
flow { emit(readFromDisk(path)) }
    .collect { updateUi(it) }
// .flowOn(dispatchers.io) here would not even compile: collect returns Unit

// WRONG — flowOn after the operators you meant to move has no effect on them
flow { emit(readFromDisk(path)) }
    .flowOn(dispatchers.io)
    .map(::parse)                         // runs on the collector's dispatcher (Main): heavy parsing on the UI thread
```

- **[Kotlin] `flowOn` changes the context of everything upstream of it**, up to the previous `flowOn`. It never changes where downstream operators or `collect` run: that is always the collector's context. Several `flowOn`s split a chain into segments, each with its own dispatcher.
- **[Kotlin] `flowOn` with a different dispatcher inserts a buffer** (a channel, default 64) between upstream and downstream, so they run concurrently. Combine with `buffer(...)`/`conflate()` placed next to it to choose the size or policy (they fuse into one channel).
- **[Kotlin] Never `withContext` around `emit`** inside `flow { }`: emitting from another context throws `IllegalStateException` ("Flow invariant is violated"). Use `flowOn`. `withContext` inside a `map { }` lambda is allowed but is usually a sign that `flowOn` belongs there.
- **[Project] Don't add `flowOn` where the source already handles threading.** Room 3 runs DAO queries on its query context (`dispatchers.io`, set by `buildAppDatabase`). DataStore reads and writes on its own scope (`dispatchers.io`, `createDataStore`). Ktor's engines do their own I/O. A redundant `flowOn` only adds a buffer and a thread hop.
- **[Kotlin] Choose by workload:** `io` for blocking calls (file system, a blocking SDK), `default` for CPU-heavy transforms (parsing a large payload, sorting, diffing big lists), nothing for cheap mapping. The ViewModel never switches dispatchers itself (`kmp-presentation-mvi` rules); the class that owns the blocking or heavy work does.
- **[KMP]** On iOS, `Dispatchers.Main` is the main queue, and `io`/`default` are Kotlin/Native worker pools. The same rules apply. Values crossing threads must be immutable (they are: data classes with `val`s).

---

## Backpressure

| Strategy | Use case | Behavior |
|---|---|---|
| `collectLatest { }` | Rendering or processing where only the newest value matters | Cancels the running block when a new value arrives |
| `mapLatest { }` | A suspend transform where only the newest input matters | Cancels the running transform; downstream gets only fresh results |
| `conflate()` | Sensor data, progress, status | Keeps only the latest value while the collector is busy; never cancels a running collector |
| `buffer(capacity, onBufferOverflow)` | Producer-consumer pipelines where every item matters | Runs producer and consumer concurrently with a queue between them |
| `sample(ms)` | A very fast stream shown to humans | One value per period |

```kotlin
// Rendering — cancel stale work
searchResults.collectLatest { results ->
    // If a new emission arrives while this is running, this block is cancelled
    renderResults(results)
}

// Status-like stream — only care about the latest reading
sensorReadings
    .conflate()
    .collect { reading -> updateDisplay(reading) }

// Producer-consumer — don't slow down the producer, don't lose items
uploadQueue
    .buffer(capacity = 64)                // SUSPEND when full: the producer waits instead of dropping
    .collect { item -> upload(item) }
```

- **[Kotlin]** Without any of these, a `Flow` is sequential: the producer waits while the collector processes each value. That is often fine.
- **[Kotlin]** `StateFlow` is already conflated; `conflate()` on it is redundant. A `callbackFlow` has a 64-element buffer by default; choose `conflate()` or a larger buffer explicitly (§callbackFlow).
- **[Kotlin]** `conflate` vs `collectLatest`: `conflate` lets the current item finish and skips to the newest; `collectLatest` abandons the current item. Pick `collectLatest` only if partial work may be thrown away.
- **[Project]** In ViewModels, prefer `mapLatest`/`flatMapLatest` + `launchIn` into `updateState` over `collectLatest` in a `launch`; the chain stays one readable pipeline.

---

## Lifecycle-Aware Collection

### Compose: `collectAsStateWithLifecycle` for state

```kotlin
import androidx.lifecycle.compose.collectAsStateWithLifecycle   // JetBrains lifecycle-runtime-compose (2.11.0); Android + iOS

@Composable
internal fun ProfileEntry(navigator: Navigator) {
    val viewModel = koinViewModel<ProfileViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            is ProfileUiEffect.OpenSettings -> navigator.goTo(SettingsRoute.Main)
        }
    }
    ProfileScreen(state = state, onEvent = viewModel::onEvent)
}
```

- **[KMP]** The import is the AndroidX package, the artifact is JetBrains' `org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose`, added by the `cmp.feature` plugin (`kmp-presentation-mvi` §artifacts). The Android-only `androidx.lifecycle:lifecycle-runtime-compose` coordinate never goes in `commonMain`.
- **[Kotlin]** It collects only while the lifecycle is at least `STARTED` (the `minActiveState` parameter), and stops in the background. For a `StateFlow` it returns the current `.value` immediately, so there's no first-frame flicker. Plain `collectAsState()` keeps collecting in the background; don't use it in screens.

### Effects: `ObserveEffects` (a project API)

**[Project]** `ObserveEffects(viewModel.effects) { … }` lives in `core:presentation` (`mvi/ObserveEffects.kt`). It is **this template's helper, not a Kotlin, Compose or JetBrains Lifecycle API**. Don't look for it in library docs, and don't replace it with a hand-written collector in a screen. What it does (live code):

```kotlin
@Composable
fun <F> ObserveEffects(effects: Flow<F>, onEffect: suspend (F) -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnEffect by rememberUpdatedState(onEffect)          // the latest lambda, without restarting collection
    LaunchedEffect(effects, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) { // collect only while at least STARTED
            withContext(Dispatchers.Main.immediate) {               // handle in the same frame; the Konsist-allowed exception
                effects.collect { currentOnEffect(it) }
            }
        }
    }
}
```

Effects sent while the screen is stopped wait in `MviViewModel`'s buffered `Channel` and are delivered once when it starts again (§Channel). `onEffect` is `suspend`, so it can `showSnackbar(...)` directly.

### `repeatOnLifecycle`

Android-only guides collect in an `Activity`/`Fragment` with `lifecycleScope.launch { repeatOnLifecycle(Lifecycle.State.STARTED) { flow.collect { … } } }`. This template has no Views or Fragments; all UI is Compose in `commonMain`. `repeatOnLifecycle` itself is multiplatform (JetBrains `lifecycle-runtime`, imported as `androidx.lifecycle.repeatOnLifecycle`), and `ObserveEffects` is built on it (`lifecycleOwner.repeatOnLifecycle(STARTED) { withContext(Dispatchers.Main.immediate) { … } }`). Screens never call it directly: they use `collectAsStateWithLifecycle` for state and `ObserveEffects` for effects, so the lifecycle handling lives in one tested place.

**[Project]** A new kind of lifecycle-aware collection that the two helpers can't express (rare) goes into `core:presentation` as another helper with its own test, not into a screen.

---

## Testing

The setup (dispatchers, fakes, where tests live, both platforms) is in **kmp-unit-testing**; tests that cross Room, `TestServer` or files are in **kmp-integration-testing**. All of it is `commonTest` with `kotlin.test`, Kotest assertions, Turbine (`app.cash.turbine`) and `kotlinx-coroutines-test`, running on the Android host JVM and the iOS simulator. These are the Flow-specific patterns.

**[Kotlin] Ground rules**
- Use `runTest`. It runs on virtual time, so `delay`/`debounce`/`retryWhen` backoffs take no real time. Never `Thread.sleep` or a real `delay` to "wait for" an emission.
- Classes that take `AppDispatchers` get `TestAppDispatchers(StandardTestDispatcher(testScheduler))` (`core:testing`), so their `flowOn`/`withContext` run on the test scheduler. ViewModels need `Dispatchers.setMain(...)` in `@BeforeTest` (and `resetMain()` after).
- A class that starts a hot flow in a scope you pass (`stateIn(appScope, Eagerly, …)`) gets **`backgroundScope`** as that scope. It is cancelled when the test ends; passing the test's own scope (`this`) makes `runTest` wait for a coroutine that never finishes, and the test fails.
- Assert values, not timing: Turbine's `awaitItem()` suspends until the next value arrives.

### A cold flow emits, then completes

```kotlin
@Test
fun feedHidesArticlesWithoutATitle() = runTest {
    repository.articles.value = listOf(anArticle(id = 1, title = ""), anArticle(id = 2))

    ObserveArticleFeedUseCase(repository)().test {
        awaitItem().articles.map { it.id } shouldBe listOf(2L)
        cancelAndIgnoreRemainingEvents()          // the fake's StateFlows never complete
    }
}
```

For a finite flow, end with `awaitComplete()`; for a failing one, `awaitError()` returns the exception to assert on.

### StateFlow: initial value first, then changes

```kotlin
@Test
fun statusStartsIdle_thenFollowsTheListener() = runTest {
    val client = FakeSyncClient()                          // multiplatform listener API, faked
    val observer = SyncStatusObserverImpl(client, appScope = backgroundScope)   // stateIn(appScope, Eagerly, Idle) inside

    observer.status.test {
        awaitItem() shouldBe SyncStatus.Idle               // a StateFlow always emits its current value first
        client.fire(SyncStatus.Running)
        awaitItem() shouldBe SyncStatus.Running
    }
}
```

`StateFlow` conflates: if the code sets two values before the collector runs, only the last arrives. Assert the states your test makes distinct (hold work with a fake's `gate`, `kmp-unit-testing` §Intermediate states), or read the end state with `expectMostRecentItem()`.

### SharedFlow: subscribe before emitting

```kotlin
@Test
fun everyActiveSubscriberGetsTheMessage() = runTest {
    val bus = ChatMessageBus()                    // MutableSharedFlow(replay = 0) inside
    bus.messages.test {                           // subscribe first: with replay = 0, earlier messages are gone
        bus.publish(aMessage("hi"))
        awaitItem().text shouldBe "hi"
    }
}
```

Use `turbineScope { val a = bus.messages.testIn(backgroundScope); val b = … }` to assert that two subscribers both receive it.

### Effects through the Channel: delivered once, never replayed

The live `MviViewModelTest` shows the two properties that matter:

```kotlin
@Test
fun effectsSentBeforeAnyoneCollects_areDeliveredInOrder_evenBeyondTheBufferSize() = runTest {
    val viewModel = CounterViewModel()
    repeat(100) { viewModel.onEvent(INCREMENT); viewModel.onEvent(ANNOUNCE) }   // > 64: nothing may be dropped
    viewModel.effects.take(100).toList() shouldBe (1..100).toList()
}

@Test
fun aDeliveredEffect_isNotReplayedToTheNextCollector() = runTest {
    val viewModel = CounterViewModel()
    viewModel.onEvent(ANNOUNCE)
    viewModel.effects.take(1).toList() shouldBe listOf(0)

    val replayed = mutableListOf<Int>()
    backgroundScope.launch { viewModel.effects.collect { replayed += it } }
    advanceUntilIdle()
    replayed shouldBe emptyList()
}
```

For a screen's own effects, use Turbine: `vm.effects.test { vm.onEvent(ArticleClicked(42L)); awaitItem() shouldBe OpenArticle(42L) }` (`kmp-unit-testing` §Testing effects).

### callbackFlow: the listener is removed on cancellation

```kotlin
@Test
fun cancellingTheCollector_unregistersTheListener() = runTest {
    val client = FakePlayerClient()                // records add/removeListener

    client.observeProgress().test {
        client.listeners.size shouldBe 1
        client.fire(Progress(0.5))
        awaitItem() shouldBe Progress(0.5)
        cancelAndIgnoreRemainingEvents()
    }

    client.listeners.size shouldBe 0               // awaitClose ran
}
```

Platform `actual`s that need a real platform service (`ConnectivityManager`, `nw_path_monitor`) can't be faked this way; keep their logic tiny and cover the common contract with a fake implementation of the interface.

### Errors, retry and debounce on virtual time

```kotlin
@Test
fun reconnectsAfterADisconnect_thenGivesUp() = runTest {
    val socket = FakeSocket(failuresBeforeSuccess = 6)

    socket.incomingWithRetry().test {             // retryWhen: 5 attempts with 1s, 2s, … backoff
        advanceTimeBy(15_000)                      // virtual: completes instantly
        awaitItem() shouldBe ChatEvent.Disconnected
        awaitComplete()
    }
    socket.connectAttempts shouldBe 6
}

@Test
fun searchWaitsForTypingToPause() = runTest {      // Main is a TestDispatcher (setMain), so runTest shares its scheduler
    val vm = viewModel()
    vm.onEvent(QueryChanged("ko"))
    vm.onEvent(QueryChanged("kotlin"))
    advanceTimeBy(299); runCurrent()
    searchUseCase.queries shouldBe emptyList()
    advanceTimeBy(1); runCurrent()
    searchUseCase.queries shouldBe listOf("kotlin")   // "ko" was never searched
}
```

- `advanceTimeBy(ms)` moves virtual time; `runCurrent()` runs what is due now; `advanceUntilIdle()` runs everything (don't use it with an infinite `retry`/polling loop: it never idles).
- With `UnconfinedTestDispatcher` as Main, work runs eagerly. For debounce and other time-based steps, assert after advancing the clock, not after `runCurrent()` alone.

### Dispatcher control

```kotlin
@Test
fun parsingRunsOnTheInjectedIoDispatcher() = runTest {
    val reader = ArticleArchiveReader(fakeFileSystem, TestAppDispatchers(StandardTestDispatcher(testScheduler)))
    reader.observeArchive(path).test {
        awaitItem().entries.size shouldBe 3        // flowOn(dispatchers.io) ran on the test scheduler
        awaitComplete()
    }
}
```

The test never needs to know which real dispatcher would run in production; it only needs the code to take `AppDispatchers` instead of naming `Dispatchers.IO`.

---

## Common Mistakes

| Mistake | Fix |
|---|---|
| `flowOn(Dispatchers.IO)` / `withContext(Dispatchers.Default)` in production code | `flowOn(dispatchers.io)` with injected `AppDispatchers` (Konsist fails the build otherwise) |
| `flow { emit(oneShot()) }` | A `suspend fun` returning `Result` |
| `Flow<Result<T>>` for observed data | `Flow<T>`; commands return `Result` |
| Wrapping fetch-and-store in `flow { }` | Repository command writes to Room; the DAO `Flow` emits |
| One-off effects in a `SharedFlow` (`replay = 0`) | `MviViewModel.sendEffect` (buffered `Channel`): effects survive a moment without a collector |
| Effects in a `StateFlow` or `replay = 1` | Re-delivered on every new collector (rotation): use `sendEffect`; render-able things go in state |
| Choosing `Channel` vs `SharedFlow` by subscriber count | Choose by delivery: kept-and-once (`Channel`) vs broadcast-to-active (`SharedFlow`) |
| A screen declaring its own `Channel`/`MutableSharedFlow` or collecting in `LaunchedEffect` | `sendEffect` + `ObserveEffects`; `collectAsStateWithLifecycle` for state |
| Missing `awaitClose` in `callbackFlow` | `awaitClose { unregister(listener) }` as the last statement (else `IllegalStateException`, and the listener leaks) |
| Ignoring `trySend` failure on a state-like callback stream | `.conflate()` after `callbackFlow` (latest wins) |
| `callbackFlow` for a single callback | `suspendCancellableCoroutine` |
| `value = value.copy(...)` on a `MutableStateFlow` | `update { }` (pure lambda); `updateState { }` in ViewModels |
| `distinctUntilChanged()` on a `StateFlow` | Remove it: `StateFlow` already skips equal values |
| `onStart`/`onCompletion` to manage `isLoading` around an endless flow | Command flags around the suspend call; derive initial loading from state |
| `combine` that never emits | A source hasn't emitted yet: give it `onStart { emit(default) }` or make it a `StateFlow` |
| `flowOn` placed below the operators it should move | Put it directly after them; it only affects upstream |
| `withContext` around `emit` in `flow { }` | `flowOn` (emitting from another context throws) |
| `flowOn` on Room/DataStore flows | Remove it: they already run off the main thread |
| `catch (e: Exception)` / `runCatching` around `collect` | The `catch` operator, upstream only; never swallow `CancellationException` |
| `retry { true }` | A predicate on expected transient failures + bounded attempts + backoff; HTTP retries live in Ktor |
| `stateIn(…, WhileSubscribed(5_000), …)` applied everywhere by habit | Pick `WhileSubscribed`/`Lazily`/`Eagerly` by upstream cost and whether `.value` must be current |
| `shareIn` with a single collector | Collect the cold flow directly |
| A costly upstream (location, socket) kept running by `launchIn` for a hidden screen | `stateIn(WhileSubscribed)` collected with `collectAsStateWithLifecycle`, or start/stop via events |
| `collectAsState()` in a screen | `collectAsStateWithLifecycle()` |
| Passing the test's own scope to `stateIn(…, Eagerly, …)` in a test | `backgroundScope` |
| `delay`/`Thread.sleep` in a Flow test | Turbine `awaitItem()` + virtual time (`advanceTimeBy`) |

---

## Checklist: Writing Flow Code

- [ ] Flow type chosen by delivery semantics: `StateFlow` for state, `MviViewModel.sendEffect` (buffered `Channel`) for one-off effects, `SharedFlow` only for broadcast to active collectors, the library's own `Flow` for reactive reads, `callbackFlow` for multi-shot listeners, `suspend fun` for one-shot results.
- [ ] No `Dispatchers.*` in production code; `flowOn` takes `dispatchers.io`/`dispatchers.default` from injected `AppDispatchers`, placed directly after the operators it should move, and only where the source doesn't already handle threading.
- [ ] No `withContext` around `emit`.
- [ ] Every `callbackFlow` ends with `awaitClose { unregister }`; state-like ones are `conflate()`d; it lives in `androidMain`/`iosMain` behind a common interface when the API is platform-specific, in `commonMain` when the API is multiplatform.
- [ ] `MutableStateFlow` changes use `update { }` with a pure lambda (`updateState { }` in ViewModels); state classes are immutable.
- [ ] SharedFlow `replay`, `extraBufferCapacity` and `onBufferOverflow` set on purpose; nothing relies on events reaching a subscriber that isn't collecting yet; `tryEmit` results are checked when a lost value matters.
- [ ] `stateIn`/`shareIn` used only to share one upstream among several collectors or to expose a `.value`; `SharingStarted` chosen by upstream cost (`WhileSubscribed` for costly UI-only streams, `Eagerly` for app-scope state read via `.value`, `Lazily` when starting should wait for the first collector).
- [ ] ViewModels fold observed data into state with `onEach { updateState }.launchIn(viewModelScope)`; costly streams don't keep running for hidden screens.
- [ ] Observation is `Flow<T>`, commands return `Result`; nothing wraps fetch-and-store in `flow { }`.
- [ ] `catch`/`retry` only for expected failures, placed upstream of where they're needed; `CancellationException` is never swallowed; HTTP retries are left to Ktor.
- [ ] Loading flags are command state, not `onStart`/`onCompletion` around an endless flow.
- [ ] `combine` sources all emit an initial value.
- [ ] Backpressure chosen when the producer can outrun the consumer (`conflate`, `buffer`, `…Latest`).
- [ ] Screens collect only with `collectAsStateWithLifecycle()` (state) and `ObserveEffects` (effects).
- [ ] Tests: Turbine + `runTest` virtual time, `TestAppDispatchers`, `backgroundScope` for hot flows, no real delays; cover first value, updates, completion/error, cancellation cleanup and time-based operators. Green on Android and iOS.
