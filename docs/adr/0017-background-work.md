# 0017. Background work: `core:background` with WorkManager and BGTaskScheduler

- Status: Proposed (the owner approved the design on 2026-12-09)
- Date: 2026-12-09
- Amends: [ADR 0006](0006-android-only-libraries-in-the-android-shell.md) (Android-only libraries in the Android shell), for `androidx.work` only

## Context and problem statement

Features need deferred and periodic work: a periodic refresh, an upload when the network returns, nightly cleanup. Android has WorkManager. iOS has `BGTaskScheduler` (`BGAppRefreshTask`, `BGProcessingTask`), which gives much weaker guarantees. The full design, the alternatives and the risks are in [docs/plans/background-work-foundation.md](../plans/background-work-foundation.md). This ADR records the decisions.

## Decision

1. **Module:** one module, `core:background`:
   - the common API and the shared `TaskRunner` in `commonMain`;
   - WorkManager in `androidMain`;
   - `BGTaskScheduler` in `iosMain`.

   Feature `data` modules and `:composeApp` may depend on it. Domain and presentation modules may not.
2. **Amendment to ADR 0006:**
   - `androidx.work:work-runtime` is allowed in `core:background`'s `androidMain`, and nowhere else.
   - `androidx.work:work-testing` is allowed in its Android test source sets, under ADR 0007.
   - Konsist keeps `androidx.work.*` and `platform.BackgroundTasks.*` inside that module's platform source sets.

   Keeping WorkManager in `:androidApp` behind a hook would split one capability over two modules, and leave the Android side untested next to iOS.
3. **API:**
   - A typed `TaskDefinition<P>` (a stable `TaskType` + a `@Serializable` payload + budget, retry, timeout).
   - One thin `@Factory` `BackgroundTaskHandler<P>` per definition, contributed by list injection. A handler maps a `Result` to `Success` / `Retry` / `Failure`.
   - `BackgroundScheduler` (`enqueue`, `cancel`, `cancelAll`, `observe`) returns `EmptyResult<ScheduleError>`. A successful call means the request was **accepted**, not that the work ran.
   - Unique work by default.
   - Periodic tasks are declared as bindings and scheduled again at every launch.
4. **Execution:**
   - Both platforms call one `TaskRunner`, which decodes the payload and applies the timeout and max attempts.
   - `CancellationException` is always rethrown. Other exceptions are reported and become `Failure`.
   - Android uses one generic `CoroutineWorker`, created by a custom `WorkerFactory`.
   - iOS uses two fixed windows (`.background.refresh`, `.background.processing`), a persisted queue and a pure window planner. Handlers are registered from `initKoin` in `iOSApp.init`.
5. **Limits, written in the skill:**
   - every task runs at least once and possibly more, never exactly once;
   - iOS runs nothing after a force-quit, nothing while the app is in the foreground, nothing while Background App Refresh is off, and gives about 30 s for a refresh.
6. **Not in v1:** expedited work, foreground services, chains, progress, `BGContinuedProcessingTask` (iOS 26).
7. **Users in the app:** a periodic `articles` refresh, and the `backgroundtasks` sample (ADR 0013).

## Consequences

- Good: one shared API and runner, with the same retry, logging and tests on both platforms.
- Good: the iOS limits are designed in rather than hidden.
- Bad: an Android-only library in a core module. It is fenced to one source set and enforced.
