# callbackFlow: more examples and buffering in detail

Detail for **kotlin-flows** [callbackFlow for listener-based APIs](../SKILL.md#callbackflow-for-listener-based-apis). The rules are in `SKILL.md`; this file holds the longer examples and the buffering reference. `ConnectivityObserverImpl` is live code; every other class name here is **illustrative**.

## This project's implementation: connectivity

The real example: connectivity on Android, wrapped behind the common `ConnectivityObserver` interface (`core:network`).

```kotlin
// core:network — androidMain/…/connectivity/ConnectivityObserverImpl.kt (live code)
@Single
public class ConnectivityObserverImpl(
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

            override fun onLost(network: Network) {
                trySend(ConnectivityStatus.UNAVAILABLE)
            }

            override fun onUnavailable() {
                trySend(ConnectivityStatus.UNAVAILABLE)
            }
        }
        connectivityManager.registerDefaultNetworkCallback(callback)
        awaitClose { connectivityManager.unregisterNetworkCallback(callback) }
    }
        .conflate() // a status: only the latest matters, and a full buffer can never fail trySend
        .distinctUntilChanged()
        .stateIn(appScope, SharingStarted.Eagerly, ConnectivityStatus.UNKNOWN)
}
```

`awaitClose` runs when the collector is cancelled or the channel is closed. `.conflate()` is there because a status is state: only the latest matters, and a full buffer can then never fail `trySend`. Ignoring `trySend`'s result is correct here: `.conflate()` removes buffer-full failures, and a failure after close only means nobody collects the status any more ([callbackFlow](../SKILL.md#callbackflow-for-listener-based-apis), buffering rules).

The iOS implementation (`iosMain/…/ConnectivityObserverImpl.kt`, a separate class behind the same interface, not `expect`/`actual`) is the same shape: `nw_path_monitor_create()` + `nw_path_monitor_set_update_handler { trySend(...) }` on a background dispatch queue, `nw_path_monitor_start`, `awaitClose { nw_path_monitor_cancel(monitor) }`, then `.conflate()`. Shared code only sees `ConnectivityObserver.status: StateFlow<ConnectivityStatus>`.

## A multiplatform callback API and a finite stream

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

## Buffering

`trySend` is thread-safe (Android binder threads, an iOS dispatch queue) and never suspends. It returns a `ChannelResult`; when it fails, the value is **not** delivered. It fails for two different reasons:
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
