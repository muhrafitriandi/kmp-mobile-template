# 0029. Error boundaries report the failures they didn't expect

- Status: Proposed
- Date: 2026-12-23
- Decided by: Phase 49 in `docs/ROADMAP.md` (KMP-4901, KMP-4902, owner-approved 2026-12-23)
- Builds on: [ADR 0003](0003-result-type-and-implementation-naming.md) (`Result` and `DataError`). Revisits one alternative of [ADR 0021](0021-core-background-dependencies.md)

## Context and problem statement

An error boundary (`safeApiCall`, `safeDbCall`, `safeDataStoreCall`, `SecureStore`) turns an exception into a typed error, and the user sees a message. That is right for a lost connection. It is wrong to do *only* that when:
- the backend changed a field, and every response fails to decode;
- a query breaks a constraint;
- a settings file is corrupt and is reset to its defaults;
- the encryption key is lost and every stored secret with it.

Nobody hears of any of these today: `CrashReporter` gets only uncaught exceptions and background work's.

Two things are in the way. `CrashReporter` lives in `core:observability`, which the other cores may not depend on. And most boundaries are top-level inline functions, so nothing can be injected into them.

## Considered options

1. **A new, smaller reporting interface in `core:common`**, bound to `CrashReporter`. Two names for one idea, and an adapter that only forwards.
2. **Report where the infrastructure is built:** a Ktor plugin, a wrapped SQLite driver. Room's upsert runs into a constraint and recovers from it inside the driver, so a driver would report failures that aren't any. A Ktor plugin doesn't see `NoTransformationFoundException`, which is thrown after its pipeline.
3. **Turn the boundaries into injected classes.** Every data source of every app changes, for a call none of them makes.
4. **Move the `CrashReporter` interface to `core:common`, and let the boundaries report to one process-wide `UnexpectedFailures`** that `initKoin` connects to it.

## Decision

Option 4.

1. `CrashReporter` is in `core:common/report`. It is a plain interface with no library behind it. ADR 0021 kept it out together with `LogTags` and the logging setup; those stay in `core:observability`, with `CrashReporterImpl`.
2. `UnexpectedFailures.report(failure)` is called by the boundary that turns a failure into a typed error, exactly once. It is process-wide like the uncaught-exception hook next to it in `initKoin`. A class that already gets a `CrashReporter` injected (the task runner) keeps using that.
3. **Reported:** a response the app can't read, a success without its payload, an exception that isn't an I/O failure, a database or file error other than a full disk, a corrupt store file, a lost key.
4. **Not reported:** no connection, timeouts, HTTP statuses, the backend's own error envelope, a full disk, cancellation.
5. **No user data.** kotlinx.serialization quotes the response in its message, and Ktor the URL. So an unreadable response is reported as `UnreadableResponseException`: the expected type and the kind of failure, without the original message or cause. A corrupt store file likewise.

## Consequences

- Good: features change nothing, and new boundaries follow the same rule, which Konsist checks (KMP-4902).
- Good: with a vendor behind `CrashReporter`, a broken backend release shows up as a rising count for one response type.
- Bad: one process-wide mutable reference. It is written once at start-up, and tests connect it with `unexpectedFailuresDuring { }` from `core:testing`, which disconnects it again.
- Bad: an unreadable response is reported without the field that failed; the backend's logs or a debug build tell.
