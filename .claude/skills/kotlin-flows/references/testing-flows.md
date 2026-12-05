# Testing flows: examples

Detail for **kotlin-flows** [Testing](../SKILL.md#testing). The ground rules (`runTest`, `TestAppDispatchers`, `backgroundScope`, Turbine, readiness signals) are in `SKILL.md`; this file holds one worked example per kind of flow. Names outside `feature/articles` and `core:*` are **illustrative**.

## A cold flow emits, then completes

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

## StateFlow: initial value first, then changes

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

`StateFlow` conflates: if the code sets two values before the collector runs, only the last arrives. Assert the states your test makes distinct (hold work with a fake's `gate`, `kmp-unit-testing` [Intermediate states](../../kmp-unit-testing/SKILL.md#intermediate-states-loading-before-the-result)), or read the end state with `expectMostRecentItem()`.

## SharedFlow: subscribe before emitting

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

## Effects through the Channel: kept in order while uncollected, never replayed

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

For a screen's own effects, use Turbine: `vm.effects.test { vm.onEvent(ArticleClicked(42L)); awaitItem() shouldBe OpenArticle(42L) }` (`kmp-unit-testing` [Testing effects](../../kmp-unit-testing/SKILL.md#testing-effects)).

## callbackFlow: the listener is removed on cancellation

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

## Errors, retry and debounce on virtual time

```kotlin
@Test
fun reconnectsAfterADisconnect_thenGivesUp() = runTest {
    val socket = FakeChatSocket(failuresBeforeSuccess = 6)   // every attempt fails with SocketDisconnectedException

    socket.incomingWithRetry().test {             // see "Error handling": up to 5 retries = 6 attempts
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

## Dispatcher control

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

It reads a real file, so it is an integration test (`kmp-integration-testing`), not a unit test. `TestAppDispatchers` maps `io`, `default` and `main` to the **same** test dispatcher. The test therefore proves the pipeline works under virtual time with no real threads; it does **not** prove which dispatcher each segment uses. That choice is checked in review against [flowOn](../SKILL.md#flowon-placement-and-threading). The point is that code taking `AppDispatchers` is testable at all, where code naming `Dispatchers.IO` would run on real threads.

## Common testing mistakes

| Mistake | Fix |
|---|---|
| Firing a fake callback right after starting the test, before the producer registered | Wait for a readiness signal (`listenerCount.first { it == 1 }`, `subscriptionCount.first { it > 0 }`) |
| Passing the test's own scope to `stateIn(…, Eagerly, …)` in a test | `backgroundScope` |
| `delay`/`Thread.sleep` in a Flow test | Turbine `awaitItem()` + virtual time (`advanceTimeBy`) |
