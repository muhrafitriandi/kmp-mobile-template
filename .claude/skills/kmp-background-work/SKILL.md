---
name: kmp-background-work
description: |
  Background work for this KMP (Android + iOS) project - core:background: TaskDefinition, TaskType, payloads, TaskBudget, RetryPolicy, BackgroundTaskHandler (internal @Factory in data/background), TaskOutcome and toTaskOutcome, BackgroundScheduler with OneTimeTask, ExistingTaskPolicy, TaskConstraints and ScheduleError, @Single PeriodicTask scheduled by BackgroundWork.start(), WorkManager on Android, BGTaskScheduler on iOS, the platform support matrix and iOS limits, idempotency, FakeBackgroundScheduler, manual QA. Use it when adding, scheduling, testing or reviewing background, deferred or periodic work, or deciding whether work belongs in the background. Trigger on "background task", "background work", "WorkManager", "CoroutineWorker", "BGTaskScheduler", "BGAppRefreshTask", "periodic sync", "deferred upload", "enqueue", "retry with backoff", "unique work", "PeriodicTask", "TaskDefinition", "BackgroundTaskHandler", "BackgroundScheduler", or "--with-background-task".
---

# KMP Background Work

A feature declares background work once, in its `data` module's `commonMain`, and `core:background` runs it: through AndroidX WorkManager on Android and `BGTaskScheduler` on iOS, with the same API, payload types, retry rules, logging and tests on both ([ADR 0017](../../../docs/adr/0017-background-work.md)). Everything a feature writes is common code. The platform code lives only in `core:background`'s `androidMain` and `iosMain`.

> For the layers (who may call what), see **kmp-clean-architecture**; for repositories and `SingleFlight`, **kmp-data-layer**; for `Result`, `DataError` and feature errors, **kmp-error-handling**; for Koin annotations and list injection, **kmp-di-koin**; for which module may depend on `core:background`, **kmp-module-structure**; for cancellation and dispatchers, **kotlin-coroutines**; for the approved libraries, **kmp-project-conventions** [Approved stack](../kmp-project-conventions/SKILL.md#7-approved-stack).

Rules in this skill carry a level, so you know which ones are negotiable:

| Tag | Meaning |
|---|---|
| **[Background]** | General background-work practice: true on any platform |
| **[KMP]** | What changes because the work must run on Android **and** iOS |
| **[Project]** | A mandatory rule of this project, often enforced by the build (Konsist `BackgroundWorkTest`, `checkModuleDependencies`, `KoinGraphTest`) |

How to read its examples:
- **`(live code)`** marks code in `core:background`, which every project keeps.
- **`articles`** examples come from the reference feature's periodic refresh. A project builds its first feature from it, then deletes it; the examples stay valid as the shape to copy. The `backgroundtasks` sample shows every other kind of task (one-time, unique, network, retry, failure, cancel, and a timer that saves each second it counts). Under each task it shows what happened after a tap: scheduled (with its delay and constraint), kept or replaced, refused, each attempt started, retried (with when the next can start), failed, cancelled. It goes with the other samples.
- Every other name (`OrderTasks`, `UploadOrderHandler`, `OrderPayload`) is **illustrative**.

| API | Artifact (`source set`) | Added by |
| --- | --- | --- |
| `WorkManager`, `CoroutineWorker` | `androidx.work:work-runtime` (`core:background` `androidMain`) | `core/background/build.gradle.kts` |
| `TestDriver`, `WorkManagerTestInitHelper` | `androidx.work:work-testing` (`core:background` `androidDeviceTest`) | `core/background/build.gradle.kts` |
| `BGTaskScheduler` | the iOS SDK (`platform.BackgroundTasks`, `core:background` `iosMain`) | Kotlin/Native |

---

## Principles

- **[Background] Background work is "eventually, maybe".** A successful `enqueue` means the platform **accepted** the request, not that it ran. Every task runs **at least once, possibly more**. Nothing is exactly-once.
- **[Background] Keep the foreground path.** A screen still refreshes on start and on pull-to-refresh. Background work only makes data fresher when the user comes back. Nothing the user waits for runs in the background.
- **[Project] A feature writes three things, all in `data/background/`:** a `<Feature>Tasks` object with its `TaskDefinition`s, one handler per definition, and optionally a `@Single` `PeriodicTask` class in the Tasks file. Konsist (`BackgroundWorkTest`, `KoinBindingsTest`) checks where each lives and how it is declared.
- **[Project] Only `feature:*:data` and `:composeApp` depend on `core:background`.** Domain stays pure. A ViewModel asks a use case, the use case calls the repository, and the repository schedules (`checkModuleDependencies`).
- **[Project] A task starts after the preloads** (`Preload`, ADR 0023), as the first screen does: `TaskRunner` awaits them, so a task that started the process already runs in the user's language.
- **[KMP] Write to the weaker platform.** iOS runs less, later and never after a force-quit ([Platform support](#platform-support)). A feature that works on iOS works on Android too.

---

## When not to use background work

| You want | Use instead |
|---|---|
| Fresh data when a screen opens | The repository's `refreshIfStale()` from the screen (kmp-data-layer) |
| Work the user is waiting for (a submit, a save) | A command from the ViewModel through a use case |
| Finish a request after the user leaves the screen | The injected app scope (kotlin-coroutines) |
| Run at an exact time, or from a push | Not supported: alarms and silent push are different platform APIs and need an ADR |
| Long user-started jobs with progress (large uploads) | Not in v1: expedited work, foreground services and iOS continued processing need an ADR. To show how far a task got, its handler saves progress to the feature's own table and the screen observes it (the sample's `TimerDemoHandler`): the same on both platforms, and it survives the process |
| Guaranteed delivery of offline writes (an outbox) | `Outbox` (`core:common/sync`, ADR 0027): the feature queues the write in `AppDatabase` and a one-time task with `TaskConstraints.Connected` sends it (**kmp-data-layer** [Offline writes](../kmp-data-layer/SKILL.md#offline-writes); live: `RegistrationTasks.SendPendingProfiles`) |

---

## Declaring a task

A `TaskDefinition<P>` names one kind of work: its persisted `TaskType`, its payload serializer, its `TaskBudget`, its `RetryPolicy` and its timeout.

```kotlin
// articles — data/background/ArticleTasks.kt
internal object ArticleTasks {
    /** Refreshes the list when it is stale, so it is fresh when the user comes back. */
    val Refresh: TaskDefinition<NoPayload> = TaskDefinition(TaskType("articles.refresh"), serializer<NoPayload>())

    /** About every 6 hours: a lower bound on both platforms, never a promise. */
    val REFRESH_EVERY = 6.hours
}
```

```kotlin
// Illustrative: a one-time task with a payload
@Serializable
internal data class OrderPayload(val orderId: Long)

internal object OrderTasks {
    val Upload: TaskDefinition<OrderPayload> = TaskDefinition(
        type = TaskType("orders.upload"),
        payload = serializer<OrderPayload>(),
        retry = RetryPolicy(maxAttempts = 5, backoff = Backoff.Exponential, initialDelay = 30.seconds),
    )
}
```

- **[Project] `TaskDefinition(` appears only in a `*Tasks` file in a `.background` package,** and a `*Payload` class there is `@Serializable` (Konsist `BackgroundWorkTest`). One place per feature to read what it runs.
- **[Project] A `TaskType` is persisted: never rename one after release.** The platforms store it with every pending task. A rename is a new type, plus one release that still handles the old one. Write it as `<feature>.<work>`, lowercase.
- **[Background] Payloads carry ids, not data.** The encoded JSON is at most `MAX_PAYLOAD_BYTES` (Android's input limit); a larger one is refused with `ScheduleError.PayloadTooLarge`. The handler reads the rest from the database.
- **[Background] Payloads only gain fields, with defaults.** A pending task written by the last release must still decode. One that doesn't fails for good and is reported to `CrashReporter`: a retry can't fix it.
- **[KMP] Pick the budget for iOS.** `TaskBudget.Short` (the default) runs in an iOS refresh window of about 30 s; `TaskBudget.Long` runs in a processing window, usually at night while charging. The timeout must fit the budget, or the definition throws at startup.

---

## Writing the handler

A handler is a thin adapter: it calls one repository or use case function and maps its `Result` to a `TaskOutcome`.

```kotlin
// articles — data/background/ArticleRefreshHandler.kt
@Factory
internal class ArticleRefreshHandler(private val repository: ArticleRepository) : BackgroundTaskHandler<NoPayload> {
    override val definition = ArticleTasks.Refresh

    override suspend fun run(payload: NoPayload, context: TaskContext): TaskOutcome = repository.refreshIfStale().mapError { error ->
        when (error) {
            is ArticlesError.Data -> error.error
        }
    }.toTaskOutcome()
}
```

- **[Project] A handler is an `internal` `@Factory` in `data/background/`** (Konsist `BackgroundWorkTest`). `TaskRunner` finds it by list injection, so no central registry is edited. A fresh instance per run keeps it stateless.
- **[Project] One handler per `TaskType`.** A duplicate type fails when the graph starts, and `KoinGraphTest` fails before that.
- **[Background] Handlers are idempotent.** A task can run twice: a retry after a timeout, process death mid-run, an iOS window that expired. Write by id, upsert, and check state before a side effect. `TaskContext.runId` is there for a server that de-duplicates requests.
- **[Background] Map errors with `toTaskOutcome()`.** Transient errors (no connection, timeouts, 429, 5xx) become `Retry`; everything else becomes `Failure`. A feature error is mapped with an exhaustive `when` first, as above.
- **[Project] Never swallow `CancellationException`.** It is how WorkManager stops a worker and how an iOS window's expiration reaches the handler (kotlin-coroutines). The runner turns its own timeout into `Retry` and any other exception into `Failure` plus a crash report.
- **[Background] Call the repository, not the API.** The repository's `SingleFlight` makes a background refresh and a pull-to-refresh share one request.
- **[Project] Reasons are for the log.** `Retry(reason)` and `Failure(reason)` never carry a payload or personal data, and payloads are never logged.

---

## Scheduling

### Periodic work is declared

```kotlin
// articles — data/background/ArticleTasks.kt (live code, abridged: imports and the ArticleTasks object)
/** Declared, not scheduled from a call site: `BackgroundWork.start()` schedules it again at every launch. */
@Single
internal class ArticlesRefreshTask : PeriodicTask by PeriodicTask(ArticleTasks.Refresh, every = ArticleTasks.REFRESH_EVERY, constraints = TaskConstraints.Connected)
```

- **[Project] A `PeriodicTask` is a `@Single` class, never enqueued from a call site.** `BackgroundWork.start()` (from `initKoin`, once per process) schedules every declared one at each launch with the "update" policy, so it is idempotent. iOS needs a new submission at every launch anyway.
- **[Project] Each task is a class of its own, never a function.** `PeriodicTask` is an interface and `PeriodicTask(…)` builds the value (it checks the 15-minute minimum). Koin keys a binding function by its return type, so two functions returning `PeriodicTask` are one binding and the second replaces the first: one task silently never runs (this lost `articles.refresh` once, caught by `KoinGraphTest` on the device, KMP-4102). A class is its own key and binds the interface, even when `internal`. Konsist (`aCollectedType_isBoundByClassesAlone`) fails on a function, and `KoinGraphContractTest` names every declared task.
- **[KMP] `every` is at least 15 minutes and a lower bound, not a schedule.** Android runs it within a flex window; iOS runs it when the system grants a window.
- **[Project] A periodic task has no payload** (`TaskDefinition<NoPayload>`), and its handler must exist: `BackgroundWork.start()` reports a missing one to `CrashReporter` and skips it, and `KoinGraphTest` (`KoinGraphContractTest`) fails on it.

### One-time work is enqueued by the repository

```kotlin
// Illustrative: feature/orders/data/.../repository/OrderRepositoryImpl.kt
override suspend fun submit(order: Order): EmptyResult<OrdersError> =
    local.saveDraft(order).flatMap {
        scheduler.enqueue(
            OneTimeTask(
                definition = OrderTasks.Upload,
                payload = OrderPayload(order.id),
                uniqueKey = order.id.toString(),
                constraints = TaskConstraints.Connected,
            ),
        ).mapError { OrdersError.NotScheduled }
    }
```

- **[Background] Unique work is the default.** The unique name is the type plus `uniqueKey` (`null` allows one pending task per type). `ExistingTaskPolicy.Keep` (the default) drops a new request while one is pending; `Replace` cancels the pending one.
- **[Project] Handle `ScheduleError`.** It is expected on iOS: the user can turn Background App Refresh off (`NotPermitted`), and the simulator refuses (`Unavailable`). Map it to the feature's error, as any command result.
- **[Background] `observe(type, uniqueKey)` is for a screen that must know** (the `backgroundtasks` sample). Most features never observe: the result shows up in the data the screen already observes.
- **[Project] `cancelAll()` cancels only this app's tasks**, never another library's work.

---

## Platform support

| Feature | Android (WorkManager) | iOS (BGTaskScheduler) |
|---|---|---|
| One-time task | A unique `OneTimeWorkRequest` | Stored in this app's queue, run in the next window |
| Periodic task | A unique `PeriodicWorkRequest`, at least 15 min | Queued again after each run and at each launch |
| `initialDelay` | `setInitialDelay` | The queued task's earliest time |
| `NetworkRequirement.Connected` | `NetworkType.CONNECTED` | `requiresNetworkConnectivity` (processing window) |
| `NetworkRequirement.Unmetered` | `NetworkType.UNMETERED` | Treated as `Connected` |
| `requiresCharging` | `setRequiresCharging` | `requiresExternalPower` (processing window) |
| `batteryNotLow`, `storageNotLow` | Supported | Ignored |
| Retry with backoff | `setBackoffCriteria` + `Result.retry()` | Queued again at now + `RetryPolicy.delayBefore(attempt)` |
| `maxAttempts` and the timeout | Enforced by `TaskRunner` | Enforced by `TaskRunner` |
| Cancel | Unique work cancelled; a running worker is stopped | Removed from the queue; a running window is cancelled |
| Status | From WorkManager | From this app's queue records |
| After a reboot or process death | Rescheduled by WorkManager | The queue is persisted and submitted at the next launch |
| After a swipe out of the recent apps | Runs, except on phones that force stop the app then | **Never runs** until the user opens the app |
| After "Force stop" in the settings | **Never runs** until the user opens the app; overdue work runs then | There is no such button |

**[KMP] What a force stop does on Android:** it cancels every job and alarm of the app, so no library and no alarm gets around it. WorkManager keeps the task and runs it when the user opens the app. Some brands do this on a swipe too ([reported to Google's WorkManager sample](https://github.com/android/codelab-android-workmanager/issues/140)); on those the user can allow the app to start itself ("Autostart" on Xiaomi) in the phone's settings. To see whether it happened, run `adb shell dumpsys package <applicationId> | grep stopped=` before opening the app again: `stopped=true` is a force stop.

**[KMP] What iOS can't do, plainly:**
- no guaranteed run, and no guaranteed interval;
- nothing after a force-quit, and nothing while Background App Refresh is off;
- a refresh window of about 30 seconds; processing windows usually at night while charging;
- no background run while the app is in the foreground: a task enqueued with the app open stays `Pending`.

**[Project] iOS uses two fixed windows,** `$(PRODUCT_BUNDLE_IDENTIFIER).background.refresh` and `.background.processing`, listed in `iosApp/iosApp/Info.plist` (`BGTaskSchedulerPermittedIdentifiers`, plus `UIBackgroundModes` `fetch` and `processing`). Short tasks run in the refresh window, long ones in the processing window, earliest due first, one at a time. No `Info.plist` change is needed per task. An app with no background work removes these keys, so App Review doesn't ask about background modes it doesn't use ([docs/NEW_PROJECT.md](../../../docs/NEW_PROJECT.md)).

---

## Testing

| What | Where | How |
|---|---|---|
| A handler | the feature's `data` `commonTest` | Call `run(payload, TaskContext(attempt = 1, runId = "run"))` on the feature's fake repository and check the outcome for success, a transient error and a permanent one |
| A periodic declaration | the same test | Check its definition, `every` and constraints |
| A repository that schedules | the feature's `data` `commonTest` | `FakeBackgroundScheduler` from `core:testing` records requests; `runPending()` runs them through the real `TaskRunner` |
| The graph | `KoinGraphTest` (`:composeApp`, device and simulator) | Every handler resolves, types are unique, every declared `PeriodicTask` is collected and has a handler |
| The WorkManager contract | `core:background` `androidDeviceTest` | `work-testing` `TestDriver`: unique Keep/Replace, constraints, periodic, retry, cancel, status |
| The iOS queue | `core:background` `commonTest` | The queue and its scheduler are common code with a `TestClock`; the window submitter is tested on the simulator |

- **[Project] No sleeps and no real timing.** Time comes from `TestClock`, retries from `FakeBackgroundScheduler.runPending()` or `TestDriver`.
- **[Background] Test the idempotency you rely on:** run the handler twice and check the second run changes nothing.

### Manual QA (release checklist)

A real OS launch can't be automated. Check once per release that touches background work:
- **Android:** run the app, then force the job: `adb shell cmd jobscheduler run -f <applicationId> <job-id>` (`adb shell dumpsys jobscheduler` lists the ids). WorkManager's own diagnostics: `adb shell am broadcast -a "androidx.work.diagnostics.REQUEST_DIAGNOSTICS" -p <applicationId>`.
- **iOS (a device, not the simulator):** enqueue a task, send the app to the background, pause in the debugger, then run `e -l objc -- (void)[[BGTaskScheduler sharedScheduler] _simulateLaunchForTaskWithIdentifier:@"<bundle id>.background.refresh"]` and continue. `_simulateExpirationForTaskWithIdentifier:` checks that expiration cancels the run. A `TaskBudget.Long` task (the sample's Timer) runs in `<bundle id>.background.processing`; reopen the app to see how far it counted.

---

## Naming

| Thing | Pattern | Example |
| --- | --- | --- |
| Definitions of a feature | `<Feature>Tasks` object in `data/background/<Feature>Tasks.kt` | `ArticleTasks` |
| Task type | `"<feature>.<work>"` | `"articles.refresh"` |
| Handler | `<Feature><Work>Handler` | `ArticleRefreshHandler` |
| Periodic declaration | `@Single internal class <Feature><Work>Task : PeriodicTask by PeriodicTask(…)` in the Tasks file | `ArticlesRefreshTask` |
| Payload | `<Work>Payload`, `@Serializable` | `OrderPayload` (illustrative) |

---

## Anti-patterns

| Don't | Do instead | Why |
| --- | --- | --- |
| Enqueue a periodic task from a ViewModel or at app start | Declare a `@Single` `PeriodicTask` class ([Periodic work is declared](#periodic-work-is-declared)) | `BackgroundWork.start()` already schedules it at every launch |
| Put the order, the draft or a file in the payload | Pass its id ([Declaring a task](#declaring-a-task)) | Payload size limit, and stale data when the task runs later |
| Business logic in the handler | Call one repository or use case function | The logic stays testable without the runner and shared with the foreground |
| `catch (e: Exception)` around the work | Return a `Result` and map it | It swallows cancellation, so a stopped worker keeps running |
| Treat `enqueue` success as "done" | Show the data the screen already observes | The task may run much later, or never on iOS |
| Import `androidx.work` or `platform.BackgroundTasks` in a feature | The common API of `core:background` | Feature code is common code only |

---

## Checklist: a new background task

- [ ] Background work is the right tool ([When not to use background work](#when-not-to-use-background-work)).
- [ ] `data/background/<Feature>Tasks.kt` declares the definition with a lowercase `<feature>.<work>` type, a budget that fits iOS, and a retry policy ([Declaring a task](#declaring-a-task)).
- [ ] A payload, if any, is `@Serializable` and carries ids only.
- [ ] One `internal` `@Factory` handler calls the repository, maps errors exhaustively and is idempotent ([Writing the handler](#writing-the-handler)).
- [ ] Periodic: a `@Single internal class … : PeriodicTask by PeriodicTask(…)` in the Tasks file, named in `KoinGraphContractTest`; one-time: the repository enqueues it and maps `ScheduleError` ([Scheduling](#scheduling)).
- [ ] The data module depends on `projects.core.background`. `scripts/new-feature.sh <name> --with-background-task` sets this up for a new feature.
- [ ] Tests: the handler's outcomes and the declaration in `commonTest`; a scheduling repository through `FakeBackgroundScheduler` (**kmp-unit-testing**).
- [ ] Manual QA on both platforms before release ([Manual QA](#manual-qa-release-checklist)).
