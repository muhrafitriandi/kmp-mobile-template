# Plan: background work foundation (Phase 34)

- Status: **Approved by the owner (2026-12-09)** as part of Cycle 3. Nothing here is implemented. The Phase 25 ADR records it.
- Date: 2026-12-09
- Roadmap: [Phase 34](../ROADMAP.md#phase-34-background-work-foundation-workmanager--bgtaskscheduler). The design ADR is written in Phase 25.

## 1. What we are building, and what we are not

A feature declares a piece of background work once, in shared Kotlin. Examples: refresh a cache every few hours, upload a pending draft when the network returns, prune old rows at night. Android runs it through **AndroidX WorkManager**. iOS runs it through **BGTaskScheduler** (`BGAppRefreshTask` and `BGProcessingTask`). Both platforms share the same API, payload types, retry rules, logging and tests.

The one rule the whole design follows: **background work is "eventually, maybe"**.
- A successful `enqueue` means the platform **accepted** the request. It does not mean the work will run.
- Every task runs **at least once, possibly more than once**. Nothing here is exactly-once.
- iOS decides whether and when a task runs. Android decides when, within its constraints.

**In scope for v1:**
- one-time and periodic work;
- unique work;
- constraints;
- retry with backoff;
- cancellation;
- status;
- typed payloads;
- logging and crash reporting.

**Out of scope for v1** (each would need a separate decision):

| Not in v1 | Why |
|---|---|
| Android expedited work, foreground services (`setForeground`), progress reporting | iOS has no equivalent. They are mostly needed by user-initiated long jobs (uploads, downloads), and those need product-specific UI |
| Work chains (`then`, `APPEND`) | iOS can't express them. Failure propagation through a chain is subtle. A handler can call the next step itself |
| iOS 26 `BGContinuedProcessingTask` | The deployment target is iOS 18.2. The task is user-initiated, needs a Live Activity, and early iOS 26 builds had reported issues. It is a good later follow-up for "finish this export after I leave the app" |
| iOS `beginBackgroundTask` (finish foreground work for about 30 s after the user leaves) | A different tool for a different job. It belongs with app lifecycle (Phase 35) |
| An outbox / guaranteed delivery of writes | Already "not adopted" in the roadmap. This foundation is its building block |
| Exact-time alarms, push-triggered work | Different platform APIs (AlarmManager, silent push) |

## 2. What exists today (inspected on `main`, e686f28)

| Area | What the design reuses |
|---|---|
| Errors | `Result<D, E : Error>`, `EmptyResult<E>` and `DataError` in `core:common/result`. Exceptions are caught only at boundaries, and `CancellationException` is always rethrown |
| Coroutines | Injected `AppDispatchers`, `SingleFlight<K, V>` (`core:common/coroutines`), injected `Clock` |
| DI | One `@Module @ComponentScan @Configuration` class per module. Platform bindings are top-level `@Single` functions in `androidMain`/`iosMain`. List injection already exists (`interceptors: List<Interceptor>`, `HeaderProvider`). `initKoin()` already runs a post-start hook (`UncaughtExceptionReporter.install()`) and is called from `KmplateApplication.onCreate` and `iOSApp.init` |
| Observability | `createAppLogger(tag)`, `LogTags`, `CrashReporter.recordException` |
| Persistence | `core:datastore` (`DataStoreFactory`, `JsonDataStoreSerializer`, `safeDataStoreCall`) |
| Rules | ADR 0006 allows Android-only libraries only in the Android shell. ADR 0007 allows androidx test libraries in test code. `checkModuleDependencies` (`ModuleKind`). Konsist in `:architecture-test` |
| iOS shell | `Info.plist` has no `UIBackgroundModes` or `BGTaskSchedulerPermittedIdentifiers` yet. The deployment target is iOS 18.2 |
| Coverage | Kover measures Android host tests only. Logic that should count must be in `commonMain` |

## 3. Module structure

**Recommendation: one new module, `core:background`**, built with the `kmp.library` convention plugin.

```
core/background/src/
  commonMain/   API (types, BackgroundScheduler, BackgroundTaskHandler), TaskRunner,
                retry/backoff math, the iOS window planner (pure code), Koin module
  androidMain/  WorkManager: initialization, WorkerFactory, one TaskWorker, request/constraint/status mapping
  iosMain/      BGTaskScheduler: registration, submission, expiration, the pending-task store
  commonTest/   runner, planner, policy and registry tests (host + iOS simulator)
  androidDeviceTest/  WorkManager contract tests (work-testing TestDriver)
```

Why this shape:
- **The name `core:background`, not `core:work`:** it is neutral to both platforms ("work" is WorkManager's word, "background tasks" is Apple's). The roadmap is renamed to match.
- **One module, not `api` + `impl`:** the API is small and pure Kotlin. Splitting it would only pay off if some modules needed the API without the platform code, and none do. The Koin graph already keeps callers on the interfaces. If a split is ever needed, it can be done without changing callers.
- **Not in `core:common`:** `core:common` has no platform libraries and must stay small.
- **Dependencies:**
  - `core:background` → `core:common`, `core:observability`, `core:datastore` (iOS store only). No UI modules.
  - Allowed callers: `feature:*:data` and `:composeApp`. `ModuleKind.FOR_DATA` gains `BACKGROUND`.
  - **Not** domain modules (they stay pure) and **not** presentation (a ViewModel asks a use case, the use case calls the repository, and the repository schedules).
  - `core:testing` gains it for the fake (§9).

**Library placement (an amendment to ADR 0006).** `androidx.work:work-runtime` goes in `core:background`'s `androidMain` only. The alternative, keeping it in `:androidApp` behind a hook, splits one feature over two modules: the scheduler in the shell and the runner in core. It also makes the Android side impossible to test next to the iOS side. A Konsist rule keeps `androidx.work.*` imports inside `core:background/androidMain`, and `platform.BackgroundTasks.*` inside `core:background/iosMain`.

## 4. API design (`commonMain`)

These are sketches to agree on names and shapes. They are not final code.

### 4.1 Identifying a task: typed definitions, not strings

```kotlin
/** Stable, persisted name of a kind of work, e.g. "articles.refresh". Lowercase, digits, '.', '-'; validated. */
@JvmInline value class TaskType(val value: String)

/** One kind of background work: its name, payload type and defaults. Declared once, next to its handler. */
class TaskDefinition<P : Any>(
    val type: TaskType,
    val payload: KSerializer<P>,
    val budget: TaskBudget = TaskBudget.Short,       // Short: seconds (iOS refresh). Long: minutes (iOS processing)
    val retry: RetryPolicy = RetryPolicy.Default,
    val timeout: Duration = budget.defaultTimeout,   // enforced by the runner on both platforms
)

@Serializable data object NoPayload                  // for tasks with no input
```

- **Strings stay out of call sites.** The persisted `TaskType` string is written once, in the definition.
- **The payload is a `@Serializable` class.** It is checked at compile time and encoded as JSON.
- `TaskDefinition` is a plain class, not a base class to extend.

**Payload rules** (in the skill, checked at `enqueue`):
- Payloads carry **IDs, not data** (Android `Data` is limited to 10 KB). A payload that is too large is rejected with a typed error.
- Payloads are **persisted**, so a class must stay compatible across app versions: add fields with defaults, never rename or remove. The JSON decoder ignores unknown keys.

### 4.2 Running a task: one handler per definition

```kotlin
interface BackgroundTaskHandler<P : Any> {
    val definition: TaskDefinition<P>
    suspend fun run(payload: P, context: TaskContext): TaskOutcome
}

class TaskContext(val attempt: Int, val runId: String)     // attempt starts at 1

sealed interface TaskOutcome {
    data object Success : TaskOutcome
    data class Retry(val reason: String) : TaskOutcome      // transient: try again with backoff
    data class Failure(val reason: String) : TaskOutcome    // permanent: stop
}
```

**This interface is not a "base use case".** It exists because the platform layer has to find and call any feature's work through one shape. That is polymorphism and multibinding (the same role as `Interceptor` and `HeaderProvider`).

A handler is a **thin adapter** with no business logic. It calls one use case or repository function and maps its `Result` to an outcome:

```kotlin
@Factory
internal class RefreshArticlesTaskHandler(private val repository: ArticleRepository) : BackgroundTaskHandler<NoPayload> {
    override val definition = ArticleTasks.Refresh
    override suspend fun run(payload: NoPayload, context: TaskContext) = repository.refresh().toTaskOutcome()
}
```

`Result<*, DataError>.toTaskOutcome()` (in `core:background`) gives the default mapping:
- `Network.NoConnection`, timeouts, 5xx and 429 → `Retry`;
- other 4xx, serialization and `Local` errors → `Failure`.

A handler with a feature error type maps it itself, with an exhaustive `when`.

### 4.3 Scheduling

```kotlin
interface BackgroundScheduler {
    suspend fun <P : Any> enqueue(request: OneTimeTask<P>): EmptyResult<ScheduleError>
    suspend fun cancel(type: TaskType, uniqueKey: String? = null): EmptyResult<ScheduleError>
    suspend fun cancelAll(): EmptyResult<ScheduleError>                 // this app's tasks only, never other libraries' work
    fun observe(type: TaskType, uniqueKey: String? = null): Flow<TaskStatus>
}

class OneTimeTask<P : Any>(
    val definition: TaskDefinition<P>,
    val payload: P,
    val uniqueKey: String? = null,          // unique name = type + key; null = one per type
    val policy: ExistingTaskPolicy = ExistingTaskPolicy.Keep,
    val constraints: TaskConstraints = TaskConstraints.None,
    val initialDelay: Duration = Duration.ZERO,
)

/** Periodic work is declared, not scheduled from call sites; `BackgroundWork.start()` (re)schedules every declared one at launch. */
class PeriodicTask(val definition: TaskDefinition<NoPayload>, val every: Duration, val constraints: TaskConstraints = TaskConstraints.None)

enum class ExistingTaskPolicy { Keep, Replace }
data class TaskConstraints(val network: NetworkRequirement = NetworkRequirement.None, val requiresCharging: Boolean = false, val batteryNotLow: Boolean = false, val storageNotLow: Boolean = false)
enum class NetworkRequirement { None, Connected, Unmetered }
data class RetryPolicy(val maxAttempts: Int, val backoff: Backoff, val initialDelay: Duration)   // Backoff: Linear | Exponential

sealed interface ScheduleError : Error {
    data object PayloadTooLarge : ScheduleError
    data object NotPermitted : ScheduleError         // iOS: Background App Refresh off or the app not allowed
    data object TooManyPending : ScheduleError       // iOS limit
    data object Unavailable : ScheduleError          // iOS: simulator, or restrictions such as Low Power Mode
    data class Platform(val message: String) : ScheduleError
}

enum class TaskStatus { NotScheduled, Pending, Running, Succeeded, Failed, Cancelled }
```

- **Errors are a typed `Result`, not exceptions.** Scheduling errors are expected on iOS (the user can turn Background App Refresh off), so a caller must handle them.
- **A missing handler for a `TaskType` is a bug:** it fails fast at startup, and a test catches it before then.
- **Unique work is the default** (one pending task per type, or per type + key). Enqueuing work is idempotent by construction.
- **Periodic tasks are declared as Koin bindings** (`@Single fun articlesRefresh() = PeriodicTask(...)`) and scheduled at every launch with the "update" policy. This makes them idempotent, keeps one place per feature, and matches iOS, which needs a new submission at every launch anyway.

### 4.4 Platform support matrix (written into the skill)

| Feature | Android (WorkManager) | iOS (BGTaskScheduler) |
|---|---|---|
| One-time task | `OneTimeWorkRequest`, unique name | Stored in the pending queue, run in the next window (§6) |
| Periodic task | `PeriodicWorkRequest`, minimum 15 min, flex window | Re-submitted after each run and at each launch. The interval is a lower bound, never a promise |
| `initialDelay` | `setInitialDelay` | `earliestBeginDate` |
| Network `Connected` | `NetworkType.CONNECTED` | `requiresNetworkConnectivity` (processing tasks). A refresh task checks before running and returns `Retry` |
| Network `Unmetered` | `NetworkType.UNMETERED` | Treated as `Connected` (iOS can't express it) |
| `requiresCharging` | `setRequiresCharging` | `requiresExternalPower` (processing tasks) |
| `batteryNotLow`, `storageNotLow` | Supported | Ignored, with a debug log (iOS already avoids low-battery windows) |
| Retry with backoff | `setBackoffCriteria` (minimum 10 s) + `Result.retry()` | Re-queued with `earliestBeginDate = now + backoff(attempt)` |
| Max attempts | Enforced by the runner (`runAttemptCount`) | Enforced by the runner (attempt stored in the queue) |
| Timeout | Runner `timeout`. The platform also stops work after about 10 min | Runner `timeout`. The platform expiration cancels the coroutine (refresh: about 30 s) |
| Cancel | `cancelUniqueWork` / by tag | Removed from the queue. `BGTaskScheduler.cancel` when the queue empties |
| Status | Full, from `getWorkInfosFlow` | From our own records: queued → `Pending`, running → `Running`, last outcome stored |
| After reboot or process death | Persisted and rescheduled by WorkManager | Queue persisted. Re-submitted at the next launch |
| After the user force-quits the app | Runs normally | **Never runs** until the user opens the app again |

## 5. Task execution (shared by both platforms)

`TaskRunner` (`commonMain`, `@Factory`) is the only code the platforms call. Each platform passes it `(type, payloadJson, attempt)` and maps the outcome back.

1. Look up the handler in a registry built from `List<BackgroundTaskHandler<*>>`. Duplicate `TaskType`s fail at construction, so a graph test catches them.
2. Decode the payload. If decoding fails, the outcome is `Failure`, and the error is logged and reported as non-fatal. A retry can't fix a payload that doesn't decode.
3. Run `handler.run(payload, context)` inside `withTimeout(definition.timeout)`. An attempt beyond `retry.maxAttempts` turns `Retry` into `Failure`.
4. Exceptions:
   - `CancellationException` is **always rethrown**. That is how WorkManager stops and iOS expiration reach the handler.
   - A timeout becomes `Retry`.
   - Any other `Throwable` is caught at this boundary, reported with `CrashReporter.recordException`, and becomes `Failure`. A worker is a process boundary, like `UncaughtExceptionReporter`: crashing the background process would hide the error from the user, and the crash reporter still sees it.
5. Log start, attempt, outcome and duration under `LogTags.BACKGROUND`. **Payloads are never logged** (they may hold IDs that identify a person).

**Koin scope:**
- Handlers are `@Factory`, so each run gets a fresh, stateless instance.
- `TaskRunner` is `@Factory`, resolved once per execution by the platform adapter.
- Everything a handler injects (repositories, the client, the database) stays `@Single`, as today.

**Concurrency with the foreground:**
- Handlers call the same repository as the UI.
- A background refresh and a pull-to-refresh join one request through the repository's existing `SingleFlight`.
- Work runs on `AppDispatchers` inside the platform's coroutine. It **never** uses `appScope`, so platform cancellation always reaches it.

## 6. Platform implementations

### 6.1 Android (`androidMain`)

- **Initialization:**
  - On-demand: WorkManager's default `androidx.startup` initializer is removed in `core:background`'s manifest.
  - `BackgroundWork.start()` (§7) calls `WorkManager.initialize(context, Configuration(workerFactory = koinWorkerFactory))`. It runs from `Application.onCreate`, which Android always runs before any worker, including after process death.
- **One generic `TaskWorker : CoroutineWorker`:**
  - It reads `type`/`payload` from `inputData`, calls `TaskRunner`, and maps `Success`/`Retry`/`Failure` to `Result.success()`/`retry()`/`failure()`.
  - It has no feature code and no logic beyond that mapping.
  - It is created by a small **custom `WorkerFactory`** that receives `TaskRunner` from Koin.
- **Requests:**
  - unique name `"$type"` or `"$type:$key"`;
  - tag `"kmplate"` (for `cancelAll`, so the app never cancels other libraries' work);
  - tag `"$type"` (for `observe`/`cancel` by type);
  - policies: `Keep`→`KEEP`, `Replace`→`REPLACE`, periodic→`UPDATE`;
  - constraints and backoff mapped one-to-one from §4.4;
  - one mapping file per concern (requests, constraints, status), each a pure function with its own tests.
- **Status:** `getWorkInfosForUniqueWorkFlow(name)` mapped to `TaskStatus`. `ENQUEUED` and `BLOCKED` → `Pending`.
- **Why not `@KoinWorker` + `koin-android-workmanager`:** that pattern registers one worker class per task. With one generic worker it adds an artifact and nothing else. The custom factory is about 20 lines, fully tested, and uses no service locator.

### 6.2 iOS (`iosMain`), with honest limits

Apple's model differs from WorkManager in three ways that shape the design:
1. Identifiers must be listed in `Info.plist`.
2. Only **one pending request per identifier** is allowed.
3. The system chooses the moment from usage patterns, battery and network.

**Recommendation: two fixed system windows, and the queue in our own code.**
- `Info.plist` lists exactly two identifiers, `$(PRODUCT_BUNDLE_IDENTIFIER).background.refresh` and `.background.processing`, plus `UIBackgroundModes` `fetch` and `processing`. They work for every flavor, and no generator is needed.
- **The pending store:**
  - It is the source of truth for one-time and periodic tasks: type, unique key, payload JSON, attempt, earliest date, budget and constraints.
  - It is a `core:datastore` JSON store. Each change is an atomic replace, read through `safeDataStoreCall`.
  - It implements `Keep`/`Replace`, `cancel` and status.
- **The window planner** is pure `commonMain` code, tested on the host and counted by Kover:
  - It decides which due tasks run in a window, in what order (earliest due first), and what to submit next.
  - Short tasks go in the refresh window, long tasks in the processing window.
  - The next request's `earliestBeginDate` is the earliest due task. Its network and power requirements are the union of what the queued long tasks need.
- **Registration:**
  - `BGTaskScheduler.shared.register(identifier, null) { task -> … }` is called from `BackgroundWork.start()`.
  - That runs in `iOSApp.init`, which is before launch finishes, as Apple requires.
  - Registration is done in Kotlin (`platform.BackgroundTasks`) rather than SwiftUI's `.backgroundTask` modifier, so the logic stays shared and Swift stays a one-line shell.
- **Launch handler:**
  1. Submit the next request first (Apple's recommendation).
  2. Start a coroutine that runs the planned tasks **one at a time** through `TaskRunner`.
  3. Set `task.expirationHandler` to cancel that coroutine. Interrupted tasks stay queued with the same attempt count.
  4. Call `setTaskCompleted(success)` **exactly once**, guarded.
- **Errors:** `BGTaskScheduler.Error` codes from `submit` map to `ScheduleError` (`notPermitted`, `tooManyPendingTaskRequests`, `unavailable`).
- **What iOS cannot do, written plainly in the skill:**
  - no guaranteed run;
  - no guaranteed interval;
  - nothing after a force-quit;
  - nothing while Background App Refresh is off;
  - a refresh window of about 30 seconds;
  - processing windows usually at night while charging;
  - no background run while the app is in the foreground.

  So features keep their foreground path (refresh on start or resume, pull-to-refresh), and background work only makes data fresher when the user comes back.

**Alternative considered: one identifier per task type.** It needs a generated `Info.plist` and a parity test, and with one pending request per identifier it still needs our own queue for unique keys. That is more moving parts for no gain.

## 7. DI and start-up

- `core:background` has one `@Module @ComponentScan @Configuration class CoreBackgroundModule`.
- Platform bindings are top-level `@Single` functions:
  - Android: `WorkManagerBackgroundScheduler`, `@Provided Context`;
  - iOS: `BgTaskBackgroundScheduler`, the store.
- Features contribute handlers (`@Factory`) and periodic declarations (`@Single PeriodicTask`) through list injection. No central registry file is edited.
- `interface BackgroundWork { fun start() }` is started once per process from the existing `initKoin` hook, next to `UncaughtExceptionReporter.install()`:
  - Android: initialize WorkManager, then schedule the declared periodic tasks.
  - iOS: register the two identifiers, then submit what is due.

  Nothing changes in `KmplateApplication` or `iOSApp.swift`.
- Annotations, not the DSL, as everywhere else. A host test (in the existing `KoinGraphTest` style) resolves `TaskRunner` and checks:
  - every handler's type is unique;
  - every `PeriodicTask`'s definition has a handler.

## 8. Reliability rules (in the skill and the review checklist)

| Risk | Rule |
|---|---|
| Duplicate runs (retries, process death mid-run, iOS expiration) | Handlers are **idempotent**. They write by ID, upsert, and check state before side effects. `TaskContext.runId` is available for server-side de-duplication |
| Duplicate scheduling | Unique work by default (`Keep`). Periodic tasks are declared, not enqueued from call sites |
| Endless retries | `maxAttempts` per definition. Exponential backoff by default |
| Payload drift across releases | Additive changes only. Undecodable payload → `Failure` + non-fatal report. A test decodes the stored JSON of every payload class (golden strings) |
| Large payloads | 10 KB limit checked at `enqueue`, with the same limit on both platforms. Pass IDs |
| Cancellation swallowed | `CancellationException` is rethrown everywhere. Konsist already bans catching it without a rethrow |
| Hanging work | `timeout` per definition, enforced by the runner on both platforms |
| Foreground race | Repositories own `SingleFlight`, and handlers call repositories |
| Silent failures | Every outcome is logged. Unexpected exceptions reach `CrashReporter` |
| "Scheduled" mistaken for "done" | The API name and docs say so. `observe` exists for UI that must know |

## 9. Testing strategy (no sleeps, no real timing)

| Layer | Where | What |
|---|---|---|
| `TaskRunner`, registry, `toTaskOutcome`, backoff math, `TaskType` validation, the window planner, payload golden JSON | `commonTest` (host JVM + iOS simulator) | Unit tests with `TestClock` and fake handlers. Covers: cancellation propagates, timeouts, max attempts, undecodable payload, exceptions reported, duplicate types rejected, planner ordering, constraint union, budget split |
| `FakeBackgroundScheduler` | `core:testing` | Records requests and statuses. `runPending()` executes them through the real `TaskRunner`, for repository and feature tests |
| Android mapping (constraints, requests, status) | `androidHostTest` | Pure mapping functions. If a WorkManager builder needs the Android framework, those cases move to device tests |
| Android contract | `androidDeviceTest`, `work-testing` (`WorkManagerTestInitHelper` + `TestDriver`, synchronous executor) under ADR 0007 | Unique Keep/Replace, constraints met through `setAllConstraintsMet`, periodic through `setPeriodDelayMet`, retry → re-enqueued, cancel, the `observe` sequence, the factory builds `TaskWorker` |
| iOS adapter | iOS simulator tests | Error-code mapping, the store (Keep/Replace/cancel/attempt), launch-handler dispatch called directly with a fake `BGTask` wrapper, expiration cancels the run and completes it once |
| Koin graph | host test | Every handler is resolvable, types are unique, every periodic task has a handler |
| Real OS launch | Manual QA checklist in the skill | Android: `adb shell cmd jobscheduler run -f <pkg> <id>`. iOS: LLDB `_simulateLaunchForTaskWithIdentifier` / `_simulateExpirationForTaskWithIdentifier` on a device. It can't be automated, so it is a release-checklist item |

Test-only handlers (`SucceedingTask`, `RetryingTask`, `FailingTask`, `SlowTask`, `ThrowingTask`) live in `core:background`'s test sources.

### 9.1 Where it is used in the app (owner decision, 2026-12-09)

- **Real use, `feature:articles`:**
  - A periodic "refresh articles" task (network required, about every 6 hours) is declared in `feature:articles:data` (`data/background/ArticleTasks.kt`), with its handler next to it.
  - It calls the repository's existing refresh, so it shares one request with a pull-to-refresh through `SingleFlight`.
- **Sample, `feature:backgroundtasks`** (`domain`, `data`, `presentation`, `testing`):
  - One "Background tasks" screen, reached from the articles overflow menu. Its demo tasks are its own, so it depends on no other feature.
  - A Room table `TaskRunLogEntity` (in `core:database`, like every feature entity) records each run: task, attempt, outcome, time.
  - The screen observes that log and `observe(...)` statuses through a use case and repository. Presentation never touches `core:background`.
  - The sample's domain has its own small status model, which its data layer maps from `TaskStatus`. This keeps domain modules free of `core:background`, under the same layering as every other feature.
  - Everything reusable that the sample needs is already in `core`:
    - scheduling, status and the runner in `core:background`;
    - list and empty/error states in `core:presentation` (Phase 28);
    - buttons, rows and status tags in `core:designsystem`.

    The sample only declares its demo tasks and lays out its screen.

  | Button / row | What it shows |
  |---|---|
  | Run once | One-time work, the `Pending` → `Running` → `Succeeded` status |
  | Run once (unique, Keep) vs (Replace) | Unique work and both policies, tapped several times |
  | Run when online, with a 30 s delay | `NetworkRequirement.Connected` and `initialDelay` |
  | Flaky task | Fails twice with `Retry`, then succeeds: backoff and attempt numbers in the log |
  | Broken task | Returns `Failure`: no retry |
  | Long task + Cancel | Cancellation reaches the coroutine, and the log shows "cancelled" |
  | Periodic cleanup on/off | A periodic task (prunes the run log), scheduled and cancelled |
  | Platform note | Explains, per platform, why a task may not run yet (iOS: never in the foreground, and only when the system decides) |

  On Android, the results appear within seconds. On iOS, the screen shows `Pending` until the system grants a window. The QA checklist shows how to force a window with the debugger. The sample is honest about that, rather than faking it.
- **Tests for the sample:**
  - a ViewModel unit test on `FakeBackgroundScheduler`;
  - repository tests with an in-memory database;
  - a UI test of the screen per state;
  - on an Android device, an E2E test with WorkManager's `TestDriver` that runs "Flaky task" to success.
- `scripts/remove-samples.sh` (Phase 30) removes the sample and the articles task, like every sample. `core:background` stays, and so do the `Info.plist` keys: the generator and `NEW_PROJECT.md` say when to remove them.

## 10. Conventions, tooling and docs

- **Konsist:**
  - `androidx.work` only in `core:background/androidMain`, and `platform.BackgroundTasks` only in `iosMain`;
  - `*TaskHandler` classes only in `feature:*:data`, `internal`, annotated `@Factory`;
  - task definitions in `<feature>/data/background/<Feature>Tasks.kt`;
  - payload classes are `@Serializable`.
- **`checkModuleDependencies`:** `BACKGROUND` in `FOR_DATA` and in `:composeApp`, not in domain or presentation.
- **Generator:** `new-feature.sh --with-background-task` adds a definition, handler, periodic declaration (optional) and tests to the feature's data module.
- **Docs:**
  - a new skill, `kmp-background-work`: API, the support matrix, limits, idempotency, "when not to use background work", testing, the manual QA checklist;
  - updates to `kmp-data-layer`, `kmp-module-structure`, `kmp-di-koin` and `kmp-project-conventions` (approved stack: WorkManager);
  - `docs/ARCHITECTURE.md` (the module graph is regenerated);
  - `CLAUDE.md` "Current state";
  - an iOS note in `docs/NEW_PROJECT.md` (the `Info.plist` keys and the background modes App Review sees).
- **Version catalog:** `androidx-work-runtime` 2.12.0 and `androidx-work-testing` 2.12.0. Renovate tracks both.

## 11. Implementation order (after approval; one ticket and PR each, stacked)

| Ticket | Content | Depends on |
|---|---|---|
| KMP-3401 | ADR: `core:background` design + ADR 0006 amendment (`androidx.work` in `androidMain`) + ADR 0007 note (`work-testing`). Catalog entries | Phase 25 |
| KMP-3402 | Module skeleton, common API, `TaskRunner`, registry, `toTaskOutcome`, backoff math, `LogTags.BACKGROUND`, `ModuleKind`, Konsist rules, `FakeBackgroundScheduler`, `commonTest` suite | 3401 |
| KMP-3403 | Android: on-demand init, `WorkerFactory`, `TaskWorker`, mappings, `observe`, host + device contract tests | 3402 |
| KMP-3404 | iOS: window planner (`commonMain`), pending store, registration/submission/expiration, `Info.plist` keys, simulator tests | 3402 |
| KMP-3405 | Start-up wiring (`BackgroundWork.start()` from `initKoin`), Koin graph test, manual QA on both platforms | 3403, 3404 |
| KMP-3406 | Articles periodic refresh task + its tests | 3405 |
| KMP-3407 | Sample `feature:backgroundtasks` (run log entity, use cases, screen, overflow-menu entry, tests) | 3405 |
| KMP-3408 | Generator flag, skill + skill updates, docs, module graph, coverage config | 3406, 3407 |

**Verify (phase done):**
- `./gradlew check` and `allTests` pass, with the Kover floor kept.
- The Android device contract tests and the iOS simulator tests pass.
- The articles refresh and every `backgroundtasks` sample task run when forced on an Android emulator and an iOS device, and the sample screen shows the right status and log for each.
- A task returning `Retry` is retried with backoff and stops at `maxAttempts`.
- Cancelling a running task stops its coroutine.

## 12. Alternatives rejected

| Option | Why not |
|---|---|
| A third-party KMP wrapper (e.g. MobileByteLabs `worker-kmp`) | Not in the approved stack, a small community, and its API and iOS semantics would become ours. We would still need our own runner, typed payloads, errors and tests. Small enough to own |
| One `CoroutineWorker` per task (classic Android) | Duplicates work per platform, puts feature code in Android-only classes, and iOS would need a parallel set |
| `@KoinWorker` + `koin-android-workmanager` | Built for one worker per task. With one generic worker, a custom factory is smaller and adds no artifact |
| WorkManager in `:androidApp` behind a hook (ADR 0006 as it stands) | Splits one capability over two modules and leaves the Android side untested next to iOS |
| `expect`/`actual` classes for the scheduler | The project's convention is an interface + platform `@Single` bindings. It is easier to fake |
| One iOS identifier per task, or SwiftUI `.backgroundTask` | See §6.2 |
| A base `BackgroundTask` class that features extend | Inheritance couples features to the framework. A handler interface + a definition value is composition |

## 13. Risks

| Risk | Mitigation |
|---|---|
| WorkManager initialized twice (a library asks for it before `start()`) | The default initializer is removed. A device test checks that `WorkManager.getInstance` after start uses our factory. A library that initializes WorkManager would surface in that test |
| App Review asks about `fetch`/`processing` background modes in an app with no tasks | The template uses them (articles + sample). `NEW_PROJECT.md` says to remove them if an app ends up with no tasks |
| iOS tasks rarely run in practice | Documented as best-effort. Features keep foreground refresh, and background work is an optimization |
| iOS 26 background-task regressions reported on Apple's forums | Retest on the current iOS before release. The manual QA checklist is part of the release checklist |
| Payload or definition renamed after release | The `TaskType` string and payload classes are covered by golden tests, and the skill says never to rename them. A rename = new type + one release that still handles the old one |
| The Kotlin/Native `platform.BackgroundTasks` bindings miss something we need | A spike at the start of KMP-3404. The fallback is a 20-line Swift bridge registered through the existing iOS hook pattern |

## 14. Owner decisions (2026-12-09)

All open questions are closed. The owner's condition for each: the result must be clean, scalable, reusable, maintainable, readable and aligned with best practices. The review checklist in the roadmap holds every ticket to that.

1. **Module name:** `core:background`.
2. **iOS model:** two fixed windows (`.background.refresh` / `.background.processing`) + our own persisted queue and a pure window planner.
3. **`Info.plist` background modes:** shipped, because the template has real tasks.
4. **v1 scope:** without expedited work, foreground services, chains, progress and `BGContinuedProcessingTask` (§1). Each is a later, separate decision.
5. **Tasks in the app:** an articles refresh task + the `backgroundtasks` sample (§9.1).

## Sources

- [WorkManager releases (2.12.0 stable, minSdk 24)](https://developer.android.com/jetpack/androidx/releases/work)
- [WorkManager: custom configuration and on-demand initialization](https://developer.android.com/develop/background-work/background-tasks/persistent/configuration/custom-configuration)
- [WorkManager: testing with TestDriver](https://developer.android.com/develop/background-work/background-tasks/testing/persistent/integration-testing)
- [Koin annotations inventory (`@KoinWorker` needs `koin-android-workmanager`)](https://insert-koin.io/docs/reference/koin-annotations/annotations-inventory)
- [BGTaskScheduler](https://developer.apple.com/documentation/backgroundtasks/bgtaskscheduler)
- [BGProcessingTaskRequest](https://developer.apple.com/documentation/backgroundtasks/bgprocessingtaskrequest)
- [BGContinuedProcessingTask (iOS 26)](https://developer.apple.com/documentation/backgroundtasks/bgcontinuedprocessingtask)
- [Apple Developer Forums: iOS 26 background task reports](https://developer.apple.com/forums/thread/801126)
- [worker-kmp (third-party, evaluated)](https://github.com/MobileByteLabs/worker-kmp/wiki/index)
