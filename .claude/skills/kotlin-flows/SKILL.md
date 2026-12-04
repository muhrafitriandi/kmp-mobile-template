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

This skill applies to the template and to every project created from it (`docs/NEW_PROJECT.md`). How to read its examples:
- **`(live code)`** marks code that exists in the template's `core:*` modules, which every project keeps.
- **`feature/articles`** examples come from the template's reference feature. A new project copies it into its first feature and then deletes it (`docs/NEW_PROJECT.md` §3). The pattern holds for every feature; the names are the reference feature's.
- Every other class name (`ArticleSearchViewModel`, `ChatSocket`, `PlayerClient`, `Downloader`, `ArticleArchiveReader`, `SyncStatusObserverImpl`, `ProfileEntry`, …) is **illustrative**: it shows the pattern, it doesn't exist in the repo.

Versions the template had when this skill was last checked: Kotlin 2.4.21, kotlinx-coroutines 1.11.0, JetBrains Lifecycle 2.11.0, Room 3.0.3 (`androidx.room3`), DataStore 1.3.0, Turbine 1.2.1. Your project's `gradle/libs.versions.toml` is authoritative; never trust a version number from this text. After a **major** upgrade of coroutines, Lifecycle, Room or Turbine, re-check the statements that depend on library behavior (the `BUFFERED` default, opt-in annotations, Turbine's collector dispatcher, Room's query context).

## Project rules at a glance

- **[Project] Dispatchers are injected.** Production code uses `AppDispatchers` (`core:common`: `main`, `io`, `default`), e.g. `flowOn(dispatchers.io)`, never `Dispatchers.IO`/`Default`/`Main`. `kmp-mobile-app-template` golden rule 7. Konsist enforces it (`CodingRulesTest.dispatchers_areInjected_neverReferencedDirectly`): `Dispatchers.` is allowed only in the files `AppDispatchers.kt` (which holds the `AppDispatchersImpl` binding) and `ObserveEffects.kt` (the check exempts them by file name), the latter because it needs `Dispatchers.Main.immediate` (`AppDispatchers` has no `immediate`). Tests may call `Dispatchers.setMain(...)`.
- **[Project] Observing never fails.** Observation is `Flow<T>`, never `Flow<Result<…>>`. Commands are `suspend` functions returning `Result`/`EmptyResult` (`kmp-error-handling`).
- **[Project] Screens collect in exactly two ways:** `collectAsStateWithLifecycle()` for state and `ObserveEffects(...)` for effects. A screen never writes its own `LaunchedEffect { flow.collect { } }` or `repeatOnLifecycle`; a case neither covers gets a rare, tested helper in `core:presentation` (§repeatOnLifecycle).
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
| New collector receives | Everything, from the start | The current value, then changes | The last `replay` values, then new ones | The elements still in the buffer, then new ones | Values emitted during its own registration, subject to buffer capacity and overflow policy (§Rules (buffering)) |
| Fan-out | Each collector gets its own run | Broadcast | Broadcast: every active collector gets every value | **Competing consumers**: each element goes to one collector only | Each collector gets its own run |
| No collector | Nothing runs | Value is still updated | Values dropped (kept only in the replay cache) | Elements are **kept** in the buffer (under `SUSPEND` the sender suspends when it's full; `CONFLATED`/`DROP_*` replace or drop instead) | Nothing registered |
| Buffer / overflow | None (collector speed, see §Backpressure) | Conflated: slow collectors see only the latest | `replay` + `extraBufferCapacity`, `BufferOverflow` | Capacity (`RENDEZVOUS`, `BUFFERED`, `CONFLATED`, `UNLIMITED`) | `BUFFERED` by default, change with `.buffer(...)`/`.conflate()` |
| Duplicates | Emitted as is | Equal values are skipped (`equals`) | Emitted as is | Sent as is | Sent as is |
| Completes | When the block ends | Never | Never | When closed | When its channel is closed; cancelled with the collector |

`BUFFERED` is the library's default capacity, not a constant you should build on: 64 in kotlinx-coroutines 1.11.0, fixed on iOS/Native, and overridable on the JVM (Android) by the `kotlinx.coroutines.channels.defaultBuffer` system property (the template doesn't set it).

### Selection guide

| You need… | Use | Example in the template |
|---|---|---|
| A current value that every reader, including a new one, must see | `StateFlow` | `MviViewModel.state`, `ConnectivityObserver.status` |
| Each one-off event handled by **one** collector, at most once, and **kept** while nobody collects (rotation, screen in background) as long as the owner lives | Buffered `Channel` + `receiveAsFlow()` | `MviViewModel.effects` (via `sendEffect`) |
| Every **currently active** collector to see every event, and losing events with no collector is acceptable | `SharedFlow` (`replay = 0`) | An in-app event bus several observers listen to at the same time (none in the template) |
| New collectors to get the last N events too | `SharedFlow(replay = N)` or `shareIn(replay = N)` | *depends on use case* |
| A reactive read from a multiplatform library | That library's `Flow`, returned as-is | Room 3 DAO `observeAll()`, `DataStore.data` |
| To adapt a listener/callback API that emits many times | `callbackFlow`, releasing the registration in `awaitClose { … }` | `ConnectivityObserverImpl` (Android + iOS) |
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

- **[Kotlin]** `update { }` is an atomic compare-and-set loop: under contention the lambda **can run more than once**, so it must be pure (no `sendEffect`, logging, I/O or counters inside). `value = value.copy(...)` is a non-atomic read-then-write: two threads lose one update. For any read-modify-write, always use `update { }` (in ViewModels, `updateState { }`, which wraps it). Assigning a value that doesn't depend on the current one (`value = x`) is atomic and fine.
- **[Kotlin]** `StateFlow` is conflated and skips values equal to the current one. A collector may miss intermediate states (`Loading` → `Loaded` set back-to-back is seen as `Loaded`); never use a `StateFlow` to deliver events. `distinctUntilChanged()` on a `StateFlow` is redundant.
- **[Kotlin] Publish immutable snapshots.** `val` only stops a property from being reassigned; it doesn't make the object it points to immutable. `List`/`Map`/`Set` are read-only *views*: if the state holds a `MutableList` (or a list another class still has a mutable reference to), it can change after publication without the `StateFlow` emitting, since the reference is equal. So build a new collection for every change (`items + item`, `map { }`, `toList()`), never mutate one that has been put into state, and change state with `copy(...)`. A `data class` of `val`s holding values built this way is what this template's `UiState`s are.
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
- **[Kotlin] No subscribers:** `emit` never suspends and `tryEmit` always returns `true`. Each value goes into the replay cache if `replay > 0` (displacing the oldest), otherwise it is **dropped**. `extraBufferCapacity` and `onBufferOverflow` only matter while there are subscribers that are slower than the emitter: a bigger `extraBufferCapacity` never keeps events for a collector that subscribes later. Only `replay` does, and replayed values go to *every* new subscriber, again. `subscriptionCount` (a `StateFlow<Int>`) tells you whether anyone is listening.
- This is why one-off UI effects are not a `SharedFlow`: an effect sent while the screen is between collections (rotation, back stack) would be gone, and `replay` would re-deliver old effects. `MviViewModel` uses a buffered `Channel` for that reason (see the comment in `core/presentation/.../mvi/MviViewModel.kt`).
- **[Kotlin] `tryEmit`** (non-suspending), with subscribers present: under `SUSPEND` it returns `false` and the value is **not emitted** whenever the buffer is full. With the default `MutableSharedFlow()` (no buffer) that is every time. Under `DROP_OLDEST`/`DROP_LATEST` it always returns `true` (a `MutableSharedFlow` is never closed, unlike a channel behind `trySend`, §callbackFlow), and a value (the oldest buffered one, or the new one) is lost instead. Use `emit` from a coroutine when the emitter may wait. Otherwise give the flow buffer capacity and a drop strategy the use case allows, and check `tryEmit`'s result when a lost value matters.
- **[Kotlin]** A `SharedFlow` is for events; if new subscribers need "the current value", it is state: use a `StateFlow` (§StateFlow).

### Channel for one-off effects (the template's effect pipe)

```kotlin
// core:presentation — MviViewModel (live code, abridged)
private val effectChannel = Channel<F>(Channel.BUFFERED)   // library default capacity; elements wait while nobody collects
val effects: Flow<F> = effectChannel.receiveAsFlow()

protected fun sendEffect(effect: F) {
    // send suspends instead of dropping when the buffer is full; this launch is cancelled with viewModelScope
    viewModelScope.launch { effectChannel.send(effect) }
}
```

- **[Project]** Screens call `sendEffect(...)` and collect with `ObserveEffects`. They never declare their own `Channel`.
- **[Kotlin]** Capacities: `RENDEZVOUS` (0; `send` waits for a receiver, as in `Channel<Event>()`), `BUFFERED` (library default, §Flow Types), `CONFLATED` (keeps only the latest: wrong for effects), `UNLIMITED` (never suspends, grows without bound).
- **[Kotlin]** `receiveAsFlow()` allows re-collection (a new collector continues where the last one stopped). `consumeAsFlow()` may be collected only once and cancels the channel when that collector stops; don't use it for effects.

What this implementation actually guarantees, and what it doesn't:

| Situation | Behavior |
|---|---|
| Effect sent while no one collects (screen stopped, configuration change) | Waits in the channel and is received by the next collector, **as long as the ViewModel lives** |
| More effects pending than the buffer holds | Each extra `send` suspends in its own coroutine; none is dropped (`MviViewModelTest` checks 100 effects) |
| ViewModel cleared while sends are still suspended | Those `launch`es are cancelled with `viewModelScope` and their effects are **lost**; buffered elements go away with the channel. Acceptable: their screen is gone |
| Two collectors on `effects` | **Competing consumers**: each effect goes to one of them, never both. By convention, exactly one `Entry` collects a screen's effects |
| Collector cancelled right after receiving an element (screen stopping) | The element is **not** put back: that effect can be lost. Delivery is at most once, not exactly once |
| Order | Effects sent from the main thread are delivered in call order. `viewModelScope` runs on `Main.immediate`, so each `launch` reaches `send` in call order, and suspended senders resume first-in, first-out (the 100-effect test checks the order). Effects sent concurrently from different threads have no defined order between them |

So the effect pipe is "kept while the screen is away, at most once, in order from Main", not "never lost". Anything that must survive the ViewModel or must never be missed is **state** (or persisted), not an effect.

### callbackFlow for listener-based APIs

**[Kotlin]** Callbacks can't suspend. `callbackFlow` gives them a thread-safe, non-suspending `trySend` into a channel, and ties registering and releasing the listener to collection (register when collected, release in `awaitClose` when the collector leaves).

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
        awaitClose { connectivityManager.unregisterNetworkCallback(callback) }   // ← runs when the collector is cancelled or the channel is closed
    }
        .conflate() // a status: only the latest matters, and a full buffer can never fail trySend
        .distinctUntilChanged()
        .stateIn(appScope, SharingStarted.Eagerly, ConnectivityStatus.UNKNOWN)
}
```

Ignoring `trySend`'s result is correct here: `.conflate()` removes buffer-full failures, and a failure after close only means nobody collects the status any more (§Rules (buffering)).

The iOS implementation (`iosMain/…/ConnectivityObserverImpl.kt`, a separate class behind the same interface, not `expect`/`actual`) is the same shape: `nw_path_monitor_create()` + `nw_path_monitor_set_update_handler { trySend(...) }` on a background dispatch queue, `nw_path_monitor_start`, `awaitClose { nw_path_monitor_cancel(monitor) }`, then `.conflate()`. Shared code only sees `ConnectivityObserver.status: StateFlow<ConnectivityStatus>`.

When the callback API is itself multiplatform (a KMP library that exposes `addListener`/`removeListener`), the same code lives in `commonMain`:

```kotlin
// commonMain — the library is multiplatform, so no expect/actual is needed
fun PlayerClient.observeProgress(): Flow<Progress> = callbackFlow {
    val listener = ProgressListener { progress -> trySend(progress) }
    addListener(listener)
    awaitClose { removeListener(listener) }
}.conflate()   // a progress value is state: only the latest matters
```

A **finite** callback stream (it has a "done" callback) closes the channel itself and still uses `awaitClose` to wait and to release the work if the collector leaves early:

```kotlin
fun Downloader.download(url: String): Flow<DownloadEvent> = callbackFlow {
    val task = start(url, object : DownloadCallback {
        override fun onProgress(fraction: Double) { trySend(DownloadEvent.Progress(fraction)) }
        override fun onComplete(file: Path) { trySend(DownloadEvent.Done(file)); close() }   // normal end
        override fun onError(error: Throwable) { close(error) }                             // collectors see the error
    })
    awaitClose { task.cancel() }   // after close(): no-op for a finished task; on early cancellation: stops the download
}.conflate()   // progress is state-like; Done is the last value before close(), so it is never the one skipped
```

Without the `.conflate()`, the default `SUSPEND` buffer could be full when `onComplete` runs, and `trySend(Done)` would fail silently before `close()`.

Rules (lifecycle):
- **[Kotlin] The block must not return while the channel is still open.** `callbackFlow` checks this when the block ends and throws `IllegalStateException` ("'awaitClose { yourCallbackOrListener.cancel() }' should be used in the end of callbackFlow block…"). The flow doesn't silently complete.
- **[Kotlin] A registration that stays active must be released in `awaitClose { release }`.** `awaitClose` suspends until the channel is closed (by your `close()`, or because the collector was cancelled or its scope destroyed), then runs the block. It is the standard lifecycle-safe cleanup for long-lived callback registrations in `callbackFlow`. Without it, the listener leaks and keeps firing after the screen or class is gone. Register, then `awaitClose`; release exactly what you registered (keep the listener or task in a local `val`).
- **[Kotlin] Finite streams close the channel** with `close()` on completion or `close(exception)` on a terminal error (§Error handling), usually from the callback, while `awaitClose` waits. A block that has *already* closed the channel before returning (everything delivered synchronously) may return without `awaitClose`. That is legal but rare; such a producer is usually a plain `flow { }` or `channelFlow { }`.
- **[Kotlin] Other producers clean up structurally.** `awaitClose` is the right tool for a callback registration, not the only cleanup mechanism there is. A `flow { }` or `channelFlow { }` that acquires a resource in its own code releases it with `try { … } finally { release }` (or `use { }`); `finally` also runs on cancellation.
- **[Kotlin] One-shot callbacks** (a single `onResult`/`onError`) are not streams: wrap them with `suspendCancellableCoroutine` (kotlin-coroutines), not `callbackFlow`.
- **[Kotlin] `callbackFlow` is cold:** every collector registers its own listener. Share one registration with `stateIn`/`shareIn`, as `ConnectivityObserverImpl` does.

Rules (buffering): `trySend` is thread-safe (Android binder threads, an iOS dispatch queue) and never suspends. It returns a `ChannelResult`; when it fails, the value is **not** delivered. It fails for two different reasons:
1. **The buffer is full** under the default `SUSPEND` policy. `conflate()`, `DROP_OLDEST`/`DROP_LATEST` and `UNLIMITED` remove this reason while the channel is open.
2. **The channel is closed or cancelled**: the collector left, the scope was cancelled, or you called `close()`. No buffer strategy prevents this; `result.isClosed` identifies it.

Ignoring the result is fine where a lost value doesn't matter (a status nobody collects any more). Where it does, handle it (`trySend(x).onFailure { … }`, or `close(exception)` on overflow). Callbacks can't suspend, so choose explicitly what happens when the producer outruns the collector:

| The stream is… | Strategy | Trade-off |
|---|---|---|
| State-like (status, position, progress): only the latest matters | `.conflate()` right after `callbackFlow` | Intermediate values are skipped by design; a full buffer never makes `trySend` fail (it still fails after close/cancel, harmless here) |
| Events where losing some is acceptable by the use case (analytics pings, a live preview) | `.buffer(capacity, BufferOverflow.DROP_OLDEST)` (or `DROP_LATEST`) | Bounded memory; overflow drops values silently instead of failing `trySend` (which still fails after close/cancel) |
| Events where every one matters | A bounded `.buffer(capacity)` sized for the expected burst, and treat a failed `trySend` as an error: `close(exception)` or report it (use `isClosed` to tell overflow from a departed collector). Use the API's own flow control (pause/request) if it has any | Bounded memory; an overflow becomes a visible failure instead of silent loss |
| Events whose producer rate is bounded by design (a finite, small sequence) | `.buffer(Channel.UNLIMITED)` | Never fails for capacity (only after close/cancel), but memory grows without limit if the consumer stalls. Not a default for high-frequency callbacks |

`buffer`/`conflate` placed directly after `callbackFlow` fuse into its channel (no second buffer). A producer that *can* suspend uses `channelFlow { send(x) }` instead: `send` waits when the buffer is full, which is real backpressure. Once the channel is closed, `send` throws instead; that normally means the collector left, and the producer is being cancelled anyway.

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
    safeRawApiCall { client.get(ArticlesEndpoints.ARTICLES) { /* params */ } }   // raw: this API has no envelope (kmp-network)

// feature:articles:data — repository: observation maps to domain; the command writes into Room
override fun observeArticles(): Flow<List<Article>> =
    local.observeArticles().map { rows -> rows.map { it.toDomain() } }

// abridged: the live refresh() is mutex.withLock { loadFirstPage() }, with this body in loadFirstPage()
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
- **[Kotlin] The stop timeout is a subscription-lifecycle policy:** it keeps the upstream running through short gaps between one collector leaving and the next arriving, so the upstream isn't torn down and restarted. Such gaps come from any lifecycle that briefly stops collection: an Android configuration change, the UI dropping below `STARTED` for a moment on either platform (`collectAsStateWithLifecycle` stops collecting there), a navigation transition. `5_000` is a widely used convention (it comes from Android guidance), not a Kotlin rule. **[Project]** Where this template uses `WhileSubscribed`, it uses `5_000` for consistency. Whether to use `WhileSubscribed` at all still depends on who owns the state, what the upstream costs while running, and how it is subscribed (table above).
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
}.stateIn(scope = scope, started = SharingStarted.WhileSubscribed(5_000), initialValue = CartSummary.Empty)
// scope: the owner's lifetime, e.g. the injected @Named(KoinQualifiers.APP_SCOPE) scope for an app-wide helper
```

### Outside ViewModels: app-scoped state

```kotlin
// ConnectivityObserverImpl: Eagerly, because callers read status.value without collecting
override val status: StateFlow<ConnectivityStatus> = callbackFlow { /* … */ }
    .conflate()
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
- Upstream errors end the sharing coroutine and are **not** delivered to collectors (they're reported to the scope's exception handler). Collectors are not completed or failed either: they just stop receiving (a `stateIn` keeps its last value). Handle expected failures with `catch`/`retry` **before** `shareIn`/`stateIn`.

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
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)   // debounce, mapLatest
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
- **[Kotlin] `retry`/`retryWhen`**: count carefully. The first collection is the *initial attempt*; each `true` from the predicate is one *retry*. `retry(5)` or `attempt < 5` means up to 5 retries, so **up to 6 attempts** in total (`attempt` is `0` for the first failure). The predicate must select **expected, transient** failure types, never `true` or `cause is Exception` (that retries programming errors forever and could treat a `CancellationException` thrown upstream as an ordinary failure). Cancellation of the collecting coroutine itself is rethrown by `retry`/`retryWhen`/`catch`, never passed to the predicate. Back off with `delay` inside `retryWhen` (it suspends, so it is cancellable and testable with virtual time):

  ```kotlin
  fun ChatSocket.incomingWithRetry(): Flow<ChatEvent> = incoming()
      .retryWhen { cause, attempt ->
          // attempt = 0..4 → up to 5 retries after the initial attempt = 6 attempts; waits 1 s, 2 s, … 5 s (15 s in total)
          if (cause is SocketDisconnectedException && attempt < 5) { delay(1_000L * (attempt + 1)); true } else false
      }
      .catch { emit(ChatEvent.Disconnected) }           // the 6th failure, or any other failure type
  ```

- **[Project] HTTP retries are not done with `Flow.retry`.** Requests are `suspend` calls, and retries (with backoff, idempotent methods only) are configured once in the Ktor client (`HttpRequestRetry`, `kmp-network`). Flow retries are for long-lived streams only.
- **[Kotlin]** An exception thrown inside a `callbackFlow` callback doesn't reach the collector; call `close(exception)` instead (§callbackFlow).

---

## flowOn placement and threading

**[Project]** Use the injected `AppDispatchers` (`dispatchers.io` for blocking I/O, `dispatchers.default` for CPU work). Never `Dispatchers.IO`.

```kotlin
class ArticleArchiveReader(
    private val fileSystem: FileSystem,                 // okio
    private val dispatchers: AppDispatchers,
) {
    fun readArchive(path: Path): Flow<Archive> = flow {
        emit(fileSystem.read(path) { readByteString() }) // blocking I/O
    }
        .flowOn(dispatchers.io)                          // ← moves only flow { } above it to io
        .map(::parseArchive)                             // CPU-heavy parsing
        .flowOn(dispatchers.default)                     // ← moves only map (the segment since the last flowOn) to default
}

// collector: onEach and updateState run on the caller's dispatcher (Main, in viewModelScope); no flowOn moves them
reader.readArchive(path).onEach { archive -> updateState { copy(archive = archive.toUiModel()) } }.launchIn(viewModelScope)
```

```kotlin
// WRONG — collect is terminal: nothing comes after it, and flowOn can never move collection
flow { emit(fileSystem.read(path) { readByteString() }) }
    .collect { updateUi(it) }
// .flowOn(dispatchers.io) here would not even compile: collect returns Unit

// WRONG — flowOn placed above (before) the operator it was meant to move has no effect on it
flow { emit(fileSystem.read(path) { readByteString() }) }
    .flowOn(dispatchers.io)
    .map(::parseArchive)                                 // runs on the collector's dispatcher (Main): heavy parsing on the UI thread

// WRONG — one flowOn(io) for both: the read is right, but CPU parsing occupies the I/O pool
flow { emit(fileSystem.read(path) { readByteString() }) }
    .map(::parseArchive)
    .flowOn(dispatchers.io)
```

- **[Kotlin] `flowOn` changes the context of everything upstream of it**, up to the previous `flowOn`. It never changes where downstream operators or `collect` run: that is always the collector's context. Several `flowOn`s split a chain into segments, each with its own dispatcher. Place each `flowOn` directly after (below) the operators it should move.
- **[Kotlin] `flowOn` with a different dispatcher inserts a buffer** (a channel, `BUFFERED` by default) between upstream and downstream, so they run concurrently. Each extra segment adds another hop and buffer, so split only when the workloads really differ. Combine with `buffer(...)`/`conflate()` placed next to it to choose the size or policy (they fuse into one channel).
- **[Kotlin] Never `withContext` around `emit`** inside `flow { }`: emitting from another context throws `IllegalStateException` ("Flow invariant is violated"). Use `flowOn`. `withContext` inside a `map { }` lambda is allowed but is usually a sign that `flowOn` belongs there.
- **[Project] Don't add `flowOn` where the source already handles threading.** Room 3 runs DAO queries on its query context (`dispatchers.io`, set by `buildAppDatabase`). DataStore reads and writes on its own scope (`dispatchers.io`, `createDataStore`). Ktor's engines do their own I/O. A redundant `flowOn` only adds a buffer and a thread hop.
- **[Kotlin] Choose by workload:** `io` for blocking calls (file system, a blocking SDK), `default` for CPU-heavy transforms (parsing a large payload, sorting, diffing big lists), nothing for cheap mapping. The ViewModel never switches dispatchers itself (`kmp-presentation-mvi` rules); the class that owns the blocking or heavy work does.
- **[KMP]** On iOS, `Dispatchers.Main` is the main queue, and `io`/`default` are Kotlin/Native worker pools. The same rules apply. The current Kotlin/Native memory manager has no freezing: objects may be shared across threads as on the JVM, with the same data-race risks. Emit immutable snapshots (§StateFlow), never objects another thread keeps mutating.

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
- **[Kotlin]** `StateFlow` is already conflated; `conflate()` on it is redundant. A `callbackFlow` has a `BUFFERED` channel by default; choose its strategy explicitly (§callbackFlow, Rules (buffering)).
- **[Kotlin]** `conflate` vs `collectLatest`: `conflate` lets the current item finish and skips to the newest; `collectLatest` abandons the current item. Pick `collectLatest` only if partial work may be thrown away.
- **[Project]** In ViewModels, prefer `mapLatest`/`flatMapLatest` + `launchIn` into `updateState` over `collectLatest` in a `launch`; the chain stays one readable pipeline.

---

## Lifecycle-Aware Collection

### Compose: `collectAsStateWithLifecycle` for state

```kotlin
import androidx.lifecycle.compose.collectAsStateWithLifecycle   // JetBrains lifecycle-runtime-compose; Android + iOS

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
            withContext(Dispatchers.Main.immediate) {               // no extra dispatch when already on Main; the Konsist-allowed exception
                effects.collect { currentOnEffect(it) }
            }
        }
    }
}
```

- Effects sent while the screen is stopped wait in `MviViewModel`'s buffered `Channel` and are received once when it starts again, provided the ViewModel still exists (§Channel, guarantees table). `onEffect` is `suspend`, so it can `showSnackbar(...)` directly.
- **Why `Main.immediate`:** when a coroutine resumes and is already on the main thread, `Main.immediate` runs it in place instead of posting a new task to the main queue (Android `Handler` / iOS main dispatch queue). That narrows the window between receiving an effect and running `onEffect`, and so the chance that a lifecycle stop in between cancels the handler after the effect left the channel. It is **not** frame synchronization: it doesn't promise the effect is handled in a particular frame or before the next one is drawn, and it doesn't close the at-most-once window completely.
- **[Project]** This is one of the two Konsist-allowed `Dispatchers.` references (`AppDispatchers` has no `immediate`). It stays inside `ObserveEffects`; screens and ViewModels never copy it.

### `repeatOnLifecycle`

Android-only guides collect in an `Activity`/`Fragment` with `lifecycleScope.launch { repeatOnLifecycle(Lifecycle.State.STARTED) { flow.collect { … } } }`. This template has no Views or Fragments; all UI is Compose in `commonMain`. `repeatOnLifecycle` itself is multiplatform (JetBrains `lifecycle-runtime`, imported as `androidx.lifecycle.repeatOnLifecycle`), and `ObserveEffects` is built on it (`lifecycleOwner.repeatOnLifecycle(STARTED) { withContext(Dispatchers.Main.immediate) { … } }`). Screens never call it directly: they use `collectAsStateWithLifecycle` for state and `ObserveEffects` for effects, so the lifecycle handling lives in one tested place.

**[Project]** A new kind of lifecycle-aware collection that the two helpers can't express (rare) goes into `core:presentation` as another helper with its own test, not into a screen.

---

## Testing

The setup (dispatchers, fakes, where tests live, both platforms) is in **kmp-unit-testing**; tests that cross Room, `TestServer` or files are in **kmp-integration-testing**. All of it is `commonTest` with `kotlin.test`, Kotest assertions, Turbine (`app.cash.turbine`) and `kotlinx-coroutines-test`, running on the Android host JVM and, on macOS, the iOS simulator (`./gradlew allTests`). These are the Flow-specific patterns.

**[Kotlin] Ground rules**
- Use `runTest`. It runs on virtual time, so `delay`/`debounce`/`retryWhen` backoffs take no real time. Never `Thread.sleep` or a real `delay` to "wait for" an emission.
- Classes that take `AppDispatchers` get `TestAppDispatchers(StandardTestDispatcher(testScheduler))` (`core:testing`), so their `flowOn`/`withContext` run on the test scheduler. ViewModels need `Dispatchers.setMain(...)` in `@BeforeTest` (and `resetMain()` after).
- A class that starts a hot flow in a scope you pass (`stateIn(appScope, Eagerly, …)`) gets **`backgroundScope`** as that scope. It is cancelled when the test ends; passing the test's own scope (`this`) makes `runTest` wait for a coroutine that never finishes, and the test fails once `runTest`'s timeout expires.
- Assert values, not timing: Turbine's `awaitItem()` suspends until the next value arrives.
- **Know when the producer is ready.** Turbine's `test { }` starts *its own* collector undispatched (on an `UnconfinedTestDispatcher` that shares the test scheduler), so a cold flow or a `SharedFlow` is subscribed before the lambda runs. A coroutine the class under test launches in another scope (the sharing coroutine of `stateIn(backgroundScope, Eagerly)`, a registration in `init`) has **not** necessarily run yet. Before firing a fake callback, wait for an explicit readiness signal from the fake (`listenerCount.first { it == 1 }`, `subscriptionCount.first { it > 0 }`). Suspending on it lets the scheduler run the pending work. Use `runCurrent()` only where "run what is already scheduled" is exactly what's needed, and never a `delay`.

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
    val client = FakeSyncClient()                          // multiplatform listener API, faked; listenerCount: MutableStateFlow<Int>
    val observer = SyncStatusObserverImpl(client, appScope = backgroundScope)   // callbackFlow { … }.stateIn(appScope, Eagerly, Idle)

    observer.status.test {
        awaitItem() shouldBe SyncStatus.Idle               // a StateFlow always emits its current value first
        client.listenerCount.first { it == 1 }             // the eager sharing coroutine has registered: firing now can't be lost
        client.fire(SyncStatus.Running)
        awaitItem() shouldBe SyncStatus.Running
    }
}
```

Without the readiness line, `fire` can run before the sharing coroutine in `backgroundScope` has been scheduled. The callback then has no listener, and `awaitItem()` times out.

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

This is safe because Turbine subscribes before running the lambda (see Ground rules). Use `turbineScope { val a = bus.messages.testIn(backgroundScope); val b = … }` to assert that two subscribers both receive it. If a test collects some other way (`backgroundScope.launch { bus.messages.collect { … } }`), wait for `subscriptionCount.first { it > 0 }` on the underlying `MutableSharedFlow` (exposed by the bus or its fake) before publishing.

### Effects through the Channel: kept in order while uncollected, never replayed

The live `MviViewModelTest` (abridged here) shows the two properties that matter:

```kotlin
@Test
fun effectsSentBeforeAnyoneCollects_areDeliveredInOrder_evenBeyondTheBufferSize() = runTest {
    val viewModel = CounterViewModel()
    repeat(100) { viewModel.onEvent(INCREMENT); viewModel.onEvent(ANNOUNCE) }   // more than Channel.BUFFERED holds: none dropped, order kept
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
    val client = FakePlayerClient()                // records add/removeListener in listenerCount: MutableStateFlow<Int>

    client.observeProgress().test {
        client.listenerCount.first { it == 1 }     // registered: wait for the signal instead of assuming the producer ran
        client.fire(Progress(0.5))
        awaitItem() shouldBe Progress(0.5)
        cancelAndIgnoreRemainingEvents()
    }

    runCurrent()                                   // let the cancelled producer finish and run its awaitClose block
    client.listenerCount.value shouldBe 0          // awaitClose released the listener
}
```

Platform implementations that need a real platform service (`ConnectivityManager`, `nw_path_monitor`) can't be faked this way; keep their logic tiny and cover the common contract with a fake implementation of the interface.

### Errors, retry and debounce on virtual time

```kotlin
@Test
fun reconnectsAfterADisconnect_thenGivesUp() = runTest {
    val socket = FakeChatSocket(failuresBeforeSuccess = 6)   // every attempt fails with SocketDisconnectedException

    socket.incomingWithRetry().test {             // §Error handling: up to 5 retries = 6 attempts
        awaitItem() shouldBe ChatEvent.Disconnected // runTest skips the backoff delays while the test waits here
        awaitComplete()
    }
    socket.connectAttempts shouldBe 6             // 1 initial attempt + 5 retries
    currentTime shouldBe 15_000                   // virtual time: 1 + 2 + 3 + 4 + 5 seconds of backoff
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
fun readsAndParsesTheArchive_onTheTestScheduler() = runTest {
    val path = writeTempArchive(entries = 3)       // helper writing a file under FileSystem.SYSTEM_TEMPORARY_DIRECTORY
    val reader = ArticleArchiveReader(FileSystem.SYSTEM, TestAppDispatchers(StandardTestDispatcher(testScheduler)))
    reader.readArchive(path).test {
        awaitItem().entries.size shouldBe 3        // both flowOn segments ran on the test scheduler
        awaitComplete()
    }
}
```

It reads a real file, so it is an integration test (`kmp-integration-testing`), not a unit test. `TestAppDispatchers` maps `io`, `default` and `main` to the **same** test dispatcher. The test therefore proves the pipeline works under virtual time with no real threads; it does **not** prove which dispatcher each segment uses. That choice is checked in review against §flowOn. The point is that code taking `AppDispatchers` is testable at all, where code naming `Dispatchers.IO` would run on real threads.

---

## Common Mistakes

| Mistake | Fix |
|---|---|
| `flowOn(Dispatchers.IO)` / `withContext(Dispatchers.Default)` in production code | `flowOn(dispatchers.io)` with injected `AppDispatchers` (Konsist fails the build otherwise) |
| `flow { emit(oneShot()) }` | A `suspend fun` returning `Result` |
| `Flow<Result<T>>` for observed data | `Flow<T>`; commands return `Result` |
| Wrapping fetch-and-store in `flow { }` | Repository command writes to Room; the DAO `Flow` emits |
| One-off effects in a `SharedFlow` (`replay = 0`) | `MviViewModel.sendEffect` (buffered `Channel`): effects wait while no one collects |
| Raising `extraBufferCapacity` so "late subscribers get the events" | It never stores for future subscribers; only `replay` does (and replays to everyone). Events that must wait are effects (`sendEffect`) or state |
| Treating effects as exactly-once / never lost | They are at most once and die with the ViewModel; what must not be missed belongs in state or storage |
| Effects in a `StateFlow` or `replay = 1` | Re-delivered on every new collector (rotation): use `sendEffect`; render-able things go in state |
| Choosing `Channel` vs `SharedFlow` by subscriber count | Choose by delivery: kept, one consumer, at most once (`Channel`) vs broadcast to active collectors (`SharedFlow`) |
| A screen declaring its own `Channel`/`MutableSharedFlow` or collecting in `LaunchedEffect` | `sendEffect` + `ObserveEffects`; `collectAsStateWithLifecycle` for state |
| `callbackFlow` block returns with the channel still open | `awaitClose { release }` for a registration that stays active, or `close()` when the stream is finished (otherwise `IllegalStateException`) |
| Listener or task not released when the collector cancels | Release a `callbackFlow` registration inside `awaitClose { }`, which runs on cancellation, scope destruction and close (`try/finally` for resources a `flow { }`/`channelFlow { }` acquires itself) |
| A state-like callback stream on the default `SUSPEND` buffer, ignoring `trySend` failures | `.conflate()` after `callbackFlow` (latest wins; a full buffer can no longer fail `trySend`) |
| Assuming `conflate()`/`DROP_*` make `trySend` always succeed | They only remove buffer-full failures; `trySend` still fails after close/cancel. Check the `ChannelResult` where a lost value matters |
| `.buffer(Channel.UNLIMITED)` as the default for busy callbacks | A bounded buffer with an explicit overflow policy; surface overflow as an error when every event matters |
| `callbackFlow` for a single callback | `suspendCancellableCoroutine` |
| `value = value.copy(...)` on a `MutableStateFlow` | `update { }` (pure lambda); `updateState { }` in ViewModels |
| `distinctUntilChanged()` on a `StateFlow` | Remove it: `StateFlow` already skips equal values |
| Mutating a (`Mutable`)`List` after putting it into state | Build a new collection per change; read-only interfaces and `val` don't make it immutable |
| `onStart`/`onCompletion` to manage `isLoading` around an endless flow | Command flags around the suspend call; derive initial loading from state |
| `combine` that never emits | A source hasn't emitted yet: give it `onStart { emit(default) }` or make it a `StateFlow` |
| `flowOn` placed above (before) the operators it should move | Put it directly after (below) them; it only affects upstream |
| One `flowOn(dispatchers.io)` over blocking I/O **and** CPU-heavy work | Two segments: `flowOn(dispatchers.io)` after the I/O, `flowOn(dispatchers.default)` after the CPU work |
| `withContext` around `emit` in `flow { }` | `flowOn` (emitting from another context throws) |
| `flowOn` on Room/DataStore flows | Remove it: they already run off the main thread |
| `catch (e: Exception)` / `runCatching` around `collect` | The `catch` operator, upstream only; never swallow `CancellationException` |
| `retry { true }` / `cause is Exception` | A predicate on expected transient failure types + bounded retries + backoff; HTTP retries live in Ktor |
| Confusing retries with attempts | `attempt < N` / `retry(N)` = N retries = N + 1 attempts; make comments and test assertions say the same |
| Firing a fake callback right after starting the test, before the producer registered | Wait for a readiness signal (`listenerCount.first { it == 1 }`, `subscriptionCount.first { it > 0 }`) |
| `stateIn(…, WhileSubscribed(5_000), …)` applied everywhere by habit | Pick `WhileSubscribed`/`Lazily`/`Eagerly` by upstream cost and whether `.value` must be current |
| `shareIn` with a single collector | Collect the cold flow directly |
| A costly upstream (location, socket) kept running by `launchIn` for a hidden screen | `stateIn(WhileSubscribed)` collected with `collectAsStateWithLifecycle`, or start/stop via events |
| `collectAsState()` in a screen | `collectAsStateWithLifecycle()` |
| Passing the test's own scope to `stateIn(…, Eagerly, …)` in a test | `backgroundScope` |
| `delay`/`Thread.sleep` in a Flow test | Turbine `awaitItem()` + virtual time (`advanceTimeBy`) |

---

## Checklist: Writing Flow Code

- [ ] Flow type chosen by delivery semantics: `StateFlow` for state, `MviViewModel.sendEffect` (buffered `Channel`) for one-off effects, `SharedFlow` only for broadcast to active collectors, the library's own `Flow` for reactive reads, `callbackFlow` for multi-shot listeners, `suspend fun` for one-shot results.
- [ ] No `Dispatchers.*` in production code (only `AppDispatchers.kt`, home of `AppDispatchersImpl`, and `ObserveEffects.kt` are exempt); `flowOn` takes `dispatchers.io` for blocking I/O and `dispatchers.default` for CPU-heavy work from injected `AppDispatchers`, each placed directly after the operators it should move, and only where the source doesn't already handle threading.
- [ ] No `withContext` around `emit`.
- [ ] Every `callbackFlow` block never returns with its channel open: active registrations are released in `awaitClose { }`, finite streams `close()`/`close(e)` when done. It lives in `androidMain`/`iosMain` behind a common interface when the API is platform-specific, in `commonMain` when the API is multiplatform.
- [ ] Callback buffering chosen on purpose: `conflate()` for state-like streams, a bounded buffer with an overflow policy the use case allows, overflow surfaced as an error when every event matters, `UNLIMITED` only for producers bounded by design; `trySend`'s `ChannelResult` handled wherever a lost value matters (buffer strategies don't prevent failure after close/cancel).
- [ ] `MutableStateFlow` changes use `update { }` with a pure lambda (`updateState { }` in ViewModels); state is an immutable snapshot (new collections per change, nothing mutated after publishing).
- [ ] SharedFlow `replay`, `extraBufferCapacity` and `onBufferOverflow` set on purpose; nothing relies on events reaching a subscriber that isn't collecting yet (`extraBufferCapacity` doesn't store for it); `tryEmit` results are checked when a lost value matters.
- [ ] Effects go through `sendEffect`, with its real guarantees in mind: kept while no one collects, at most once, lost when the ViewModel is cleared, one collector. Nothing that must never be missed is an effect.
- [ ] `stateIn`/`shareIn` used only to share one upstream among several collectors or to expose a `.value`; `SharingStarted` chosen by state ownership, upstream cost and subscription pattern (`WhileSubscribed(5_000)` for costly streams only needed while observed, `Eagerly` for app-scope state read via `.value`, `Lazily` when starting should wait for the first collector).
- [ ] ViewModels fold observed data into state with `onEach { updateState }.launchIn(viewModelScope)`; costly streams don't keep running for hidden screens.
- [ ] Observation is `Flow<T>`, commands return `Result`; nothing wraps fetch-and-store in `flow { }`.
- [ ] `catch`/`retry` only for expected failure types, placed upstream of where they're needed; retry counts stated as retries vs total attempts; `CancellationException` is never swallowed or retried; HTTP retries are left to Ktor.
- [ ] Loading flags are command state, not `onStart`/`onCompletion` around an endless flow.
- [ ] `combine` sources all emit an initial value.
- [ ] Backpressure chosen when the producer can outrun the consumer (`conflate`, `buffer`, `…Latest`).
- [ ] Screens collect only with `collectAsStateWithLifecycle()` (state) and `ObserveEffects` (effects), or a rare, tested helper in `core:presentation`.
- [ ] Tests: Turbine + `runTest` virtual time, `TestAppDispatchers`, `backgroundScope` for hot flows, an explicit readiness signal before firing fake callbacks, no real delays; cover first value, updates, completion/error, cancellation cleanup and time-based operators. Green on Android and iOS.
