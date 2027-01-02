---
name: kmp-error-handling
description: |
  Typed error handling for this KMP (Android + iOS) project - Result<D, E> with Success/Failure and EmptyResult, the Error marker, DataError (Network / Api / Local), per-feature sealed <Feature>Error types, the map/mapError/flatMap/fold/onSuccess/onFailure helpers, who catches which exception (safeApiCall / safeRawApiCall, safeDbCall, safeDataStoreCall, SecureStore), platform exception mapping, CancellationException rules, crashes for bugs, and mapping errors to UiText with toMessage(). Use it when defining an error type, returning success or failure from a data source, repository, use case or validator, catching an exception, or showing an error to the user. Trigger on "Result", "Result.Success", "Result.Failure", "Result.Error", "EmptyResult", "error handling", "DataError", "typed errors", "onFailure", "mapError", "flatMap", "fold", "catch exception", "try/catch", "runCatching", "CancellationException", "safeApiCall", "server error code", "toUiText", or "error message".
---

# KMP Error Handling

How errors move through the layers is decided in `kmp-clean-architecture` [Errors across layers](../kmp-clean-architecture/SKILL.md#errors-across-layers). This skill defines the **types, helpers and error boundaries**. `Result`, `Error` and `DataError` are pure Kotlin in `commonMain` of `core:common` (`result/Result.kt`, `result/ResultCombining.kt`, `result/DataError.kt`). The exception-to-`DataError` wrappers live next to the thing they wrap: `safeApiCall` / `safeRawApiCall` in `core:network` (owned by `kmp-network`), `safeDbCall` in `core:database`, `safeDataStoreCall` in `core:datastore`. Decision record: [ADR 0003](../../../docs/adr/0003-result-type-and-implementation-naming.md).

> For the envelope and HTTP mapping, see **kmp-network**; for data sources and repositories, **kmp-data-layer**; for showing errors (`UiText`, full-screen vs. snackbar), **kmp-presentation-mvi**; for validators and field errors, **kmp-form-validation**; for cancellation, **kotlin-coroutines**; for testing each mapping, **kmp-unit-testing** / **kmp-integration-testing**.

Rules in this skill carry a level, so you know which ones are negotiable:

| Tag | Meaning |
|---|---|
| **[Kotlin]** | General typed-error practice: true in any Kotlin codebase |
| **[KMP]** | What changes because the code must compile for Android **and** iOS |
| **[Project]** | A mandatory rule of this project, often enforced by the build (Konsist in `:architecture-test`, Detekt) |

How to read its examples:
- **`(live code)`** marks code in `core:*` modules (`Result`, `DataError`, `safeDbCall`, `safeDataStoreCall`, `safeRawApiCall`, `DataError.toMessage()`), which every project keeps.
- **`articles`** examples come from the reference feature. A project builds its first feature from it, then deletes it; the examples stay valid as the shape to copy. `ArticlesError` has only technical errors (`Data`), because its public API has no business error codes.
- Every other name (`SubscriptionRequired`, `SignInError`, `InvalidCredentials`, `EmailError`, …) is **illustrative**.

---

## Principles

- **[Project] Expected failures are values, bugs are crashes.** Return `Result.Failure` for anything a user can run into; never throw for it ([Result](#result-corecommon)).
- **[Project] Data sources are the only error boundary.** Everything above them combines `Result`s and never catches ([Who catches what](#who-catches-what)).
- **[Project] Errors are typed and exhaustive:** `DataError` for technical failures, one sealed `<Feature>Error` per feature, mapped with a `when` without `else` ([Error types](#error-types)).
- **[Kotlin] `CancellationException` is always rethrown** ([Who catches what](#who-catches-what)).
- **[Project] Users see `UiText`, never a raw backend or exception message** ([Showing errors](#showing-errors-presentation)).

---

## Result (`core:common`)

```kotlin
// core/common — result/Result.kt (live code)
/** Marker for every typed error. Shadows `kotlin.Error` on import, on purpose (ADR 0003). */
interface Error

/** Outcome of an operation that can fail in an expected way. Shadows `kotlin.Result` on import, on purpose (ADR 0003). */
sealed interface Result<out D, out E : Error> {
    data class Success<out D>(val data: D) : Result<D, Nothing>
    data class Failure<out E : Error>(val error: E) : Result<Nothing, E>
}

typealias EmptyResult<E> = Result<Unit, E>
```

**[Project]** Our `Result` and `Error` shadow `kotlin.Result` and `kotlin.Error` once imported. That is intended: this project never uses `kotlin.Result` (`runCatching` swallows `CancellationException`) and never throws `kotlin.Error`. Konsist enforces both: `CodingRulesTest.noRunCatching_errorsAreTypedResults` and `CodingRulesTest.filesUsingOurResult_neverMixInKotlinResult`.

**[Project] Naming:** the failure case is `Failure`, never `Error` (that name is the marker interface), and the success payload is `data` (ADR 0003).

### Helpers (same file)

```kotlin
// (live code)
inline fun <D, E : Error, R> Result<D, E>.map(transform: (D) -> R): Result<R, E> = when (this) {
    is Result.Success -> Result.Success(transform(data))
    is Result.Failure -> this
}

inline fun <D, E : Error, F : Error> Result<D, E>.mapError(transform: (E) -> F): Result<D, F> = when (this) {
    is Result.Success -> this
    is Result.Failure -> Result.Failure(transform(error))
}

inline fun <D, E : Error, R> Result<D, E>.flatMap(transform: (D) -> Result<R, E>): Result<R, E> = when (this) {
    is Result.Success -> transform(data)
    is Result.Failure -> this
}

inline fun <D, E : Error, R> Result<D, E>.fold(onSuccess: (D) -> R, onFailure: (E) -> R): R = when (this) {
    is Result.Success -> onSuccess(data)
    is Result.Failure -> onFailure(error)
}

inline fun <D, E : Error> Result<D, E>.onSuccess(action: (D) -> Unit): Result<D, E> = also { if (it is Result.Success) action(it.data) }

inline fun <D, E : Error> Result<D, E>.onFailure(action: (E) -> Unit): Result<D, E> = also { if (it is Result.Failure) action(it.error) }

fun <D, E : Error> Result<D, E>.getOrNull(): D? = (this as? Result.Success)?.data

/** The data, or [onFailure]'s value for the error. [onFailure] may also `return` from the caller: the early exit of a sequence of steps. */
inline fun <D, E : Error> Result<D, E>.getOrElse(onFailure: (E) -> D): D = when (this) {
    is Result.Success -> data
    is Result.Failure -> onFailure(error)
}

fun <D, E : Error> Result<D, E>.asEmptyResult(): EmptyResult<E> = map { }
```

```kotlin
// Combining: signatures only, bodies and KDoc in ResultCombining.kt (Combining results, below)
inline fun <A, B, E : Error, R> Result<A, E>.zip(other: Result<B, E>, transform: (A, B) -> R): Result<R, E>
inline fun <D, E : Error, F : Error> Result<D, E>.recover(transform: (E) -> Result<D, F>): Result<D, F>
inline fun <D, E : Error> Result<D, E>.andThen(step: (D) -> EmptyResult<E>): Result<D, E>
```

Every helper returns a `Result` (except `fold`, `getOrNull` and `getOrElse`), so calls chain. The pager combines a remote and a local call, and the repository maps the result once:

```kotlin
// core/common — paging/StoredPager.kt (live code, abridged)
    override suspend fun loadNextPage(): EmptyResult<DataError> = mutex.withLock {
        val state = local.pageState().getOrElse { return@withLock Result.Failure(it) } ?: return@withLock loadFirstPage()
        val key = state.nextKey ?: return@withLock Result.Success(Unit)
        remote.fetch(key).flatMap { page -> local.append(page.items, state.copy(nextKey = page.nextKeyAfter(key))) }
    }
```

```kotlin
// feature/articles/data — ArticleRepositoryImpl.kt (live code, abridged)
    private val pager = Pager.offlineFirst(
        // …
    ).map { it.toDomain() }.mapError(::toArticlesError)

    private fun toArticlesError(error: DataError): ArticlesError = ArticlesError.Data(error)
```

- `fetch` returns `Result<…, DataError.Remote>`, `append` returns `EmptyResult<DataError.Local>`, and `toArticlesError` turns the `DataError` into `ArticlesError.Data`.
- **[Kotlin]** Because `E` is `out`, a `flatMap` from `DataError.Remote` into `DataError.Local` widens to their common supertype `DataError`; one `mapError` at the end turns it into the feature error. No need to map each step.
- **[Project]** Use `Result` anywhere a function can fail **in an expected way**: data sources, repository commands, use cases, validators. **Never throw for an expected failure** (no connection, wrong password, invalid input, a full disk): return `Result.Failure`, so the caller must handle it and an exhaustive `when` over the error is checked by the compiler. Exceptions are left for bugs.
- `getOrNull()` drops the error: use it only where the error was already handled or truly doesn't matter (live: `refreshIfStale` treats an unreadable page state as stale).
- `getOrElse { return … }` unwraps a step and leaves the function on a failure, so a sequence of steps reads top to bottom instead of nesting `when`s (live: `StoredPager.loadNextPage` reads the page state with `local.pageState().getOrElse { return@withLock Result.Failure(it) }`). Prefer `flatMap` when every step is itself a `Result` call.

### Combining results

Three helpers cover what a sequence of steps needs beyond `flatMap` (Phase 27, review C-3):

```kotlin
// Illustrative — two independent lookups a submit needs: both values, or the first failure in reading order
val order: Result<Order, CheckoutError> = cartRepository.cart().zip(addressRepository.defaultAddress()) { cart, address ->
    Order(cart.items, address)
}

// Illustrative — an expected failure becomes a fallback; every other error stays an error
val draft: Result<Draft?, DataError.Local> = local.draft(id).recover { error ->
    if (error == DataError.Local.NOT_FOUND) Result.Success(null) else Result.Failure(error)
}

// Illustrative — a step that can fail but has no value of its own; the original value is kept
val profile: Result<Profile, ProfileError> = remote.updateProfile(request).map { it.toDomain() }
    .andThen { saved -> local.save(saved) }
```

- **[Project]** `zip` evaluates nothing lazily: both results already exist. Steps that depend on each other use `flatMap`.
- **[Project]** `recover` is for the one failure a caller can handle. It never turns every error into a success: that would hide a full disk or a lost connection.
- **[Project]** `andThen` differs from `onSuccess`: the step's own failure becomes the result.
- **[Project]** There are no `Flow<Result>` helpers: observations are plain `Flow<T>` ([When to use what](#when-to-use-what)), so the pattern doesn't occur.
- Don't add helpers nobody uses (no `retry`, `errorOrNull`, `getOrThrow`, `Either` library, until a real call site needs one). The helpers are tested in `core/common/src/commonTest/.../ResultTest.kt`; a new helper gets a test there.

---

## Error types

### DataError (`core:common`): technical failures

```kotlin
// core/common — result/DataError.kt (live code)
/** Technical failures. Feature errors wrap them (`<Feature>Error.Data`); see kmp-error-handling. */
sealed interface DataError : Error {
    /** Anything a remote call can produce: what the client observed, or what the server decided. */
    sealed interface Remote : DataError

    /** What the client observed (HTTP status without a readable envelope, no connection, bad payload). */
    enum class Network : Remote {
        BAD_REQUEST,
        UNAUTHORIZED,
        FORBIDDEN,
        NOT_FOUND,
        CONFLICT,
        REQUEST_TIMEOUT,
        TOO_MANY_REQUESTS,
        PAYLOAD_TOO_LARGE,
        UPDATE_REQUIRED,
        SERVER_ERROR,
        SERVICE_UNAVAILABLE,
        NO_INTERNET,
        SERIALIZATION,
        UNKNOWN,
    }

    /** The backend answered with its error envelope (`success = false` or `errors` set). See the kmp-network skill, "Envelope" section. */
    data class Api(
        /** Machine-readable, e.g. `VALIDATION_ERROR`. */
        val code: String,
        /** Backend text. Shown only through a feature mapper, never by default. */
        val message: String? = null,
        /** Every `details[]` entry that names an input, in the backend's order: what a form puts on its fields. */
        val fieldErrors: List<FieldError> = emptyList(),
        /** For logs and support tickets, never for the UI. */
        val correlationId: String? = null,
        /** What the backend wants shown to the user, or null: then the app's own message is shown. */
        val notice: ErrorNotice? = null,
        /** The server answered 401: after a login the same call can succeed, so a write waits for it ([isTransient]). */
        val needsLogin: Boolean = false,
    ) : Remote {
        /**
         * One rejected input.
         *
         * @property field The input it belongs to: the detail's `type`.
         * @property message The backend's text for it, written for users, or null.
         */
        data class FieldError(
            val field: String,
            val message: String? = null,
        )
    }

    enum class Local : DataError {
        DISK_FULL,
        NOT_FOUND,
        UNKNOWN,
    }
}
```

- `Network` is what the **client** observed. `Api` is what the **server** decided. Keep them apart: a 4xx with a readable envelope becomes `Api`, a 4xx without one becomes `Network.<status>`.
- `Api.code` falls back to `"UNSUCCESSFUL"` (`success = false` without `errors`) or `"HTTP_<status>"` (an envelope on an error status without a code) (`ApiErrorCodes` in `core:network`). `message` joins the details' non-blank messages with a newline. `fieldErrors` has one `FieldError(type, message)` per detail with a non-blank `type`, in order; a detail without one names no input and is only in `message`.
- `Local.NOT_FOUND` means stored data was lost (live: `SecureStore` after a Keystore key was invalidated), not "no row": a missing row is `Success(null)`.
- `safeApiCall` returns `Result<T, DataError.Remote>`; `safeDbCall` and `safeDataStoreCall` return `Result<T, DataError.Local>`. Both widen to `DataError` for free (`out E`).
- **[Project]** Mappers `when` exhaustively over `Network`, `Api` and `Local`, with no `else` branch: a new case then fails compilation until someone decides how to handle it.
- **[Project]** Adding a `DataError` case is a `core:common` change for every feature: add it, then fix every mapper the compiler points at (`DataError.toMessage()` first).

### Feature errors (`feature:x:domain`): business failures plus wrapped technical ones

```kotlin
// feature/articles/domain — model/ArticlesError.kt (live code: only technical failures)
sealed interface ArticlesError : Error {
    data class Data(val error: DataError) : ArticlesError
}
```

```kotlin
// Illustrative: a feature whose backend has business codes adds them as their own cases
sealed interface CommentsError : Error {
    data object SubscriptionRequired : CommentsError        // business rule
    data class Data(val error: DataError) : CommentsError   // anything technical
}
```

- **[Project]** One sealed `<Feature>Error : Error` per feature, in its `domain` (`model/`). Every feature error has a `Data(val error: DataError)` case for technical failures.
- A repository maps with `.mapError(::toArticlesError)` or `.mapError(ArticlesError::Data)`.
- Promote a **known** backend code to a real business error in the repository, so presentation doesn't parse strings:

  ```kotlin
  // Illustrative
  private fun toCommentsError(error: DataError): CommentsError =
      if (error is DataError.Api && error.code == ApiCodes.SUBSCRIPTION_REQUIRED) CommentsError.SubscriptionRequired else CommentsError.Data(error)
  ```
  The code is a constant, not a repeated literal.
- Validators are `Validator<I, O, E>` values (`kmp-form-validation`, ADR 0012), composed from the generic rules in `core:common` (`Rules.required()`, `length`, `email()`, `int()`, `between`, …) with `then`: the first failing rule wins. The generic failures are `ValidationError`; a feature adds its own sealed error only for rules of its own (live: `ProfileRuleError.UsernameCharacters`).
- **[Project]** Return **one** error per `Result`, never a list.

---

## Who catches what

| Origin | Caught in | Becomes |
| --- | --- | --- |
| HTTP status, network exception, error envelope, bad JSON | `safeApiCall` / `safeRawApiCall` inside `<Noun>RemoteDataSourceImpl` | `DataError.Remote` (`Network.*` or `Api`); full mapping in `kmp-network` [safeApiCall](../kmp-network/SKILL.md#safeapicall) |
| Room / SQLite exception (`SQLiteException`) | `safeDbCall` inside `<Noun>LocalDataSourceImpl` | `DataError.Local.*` |
| DataStore I/O (`okio.IOException`) | `safeDataStoreCall` inside `KeyValueStore.update` | `DataError.Local.*` |
| Keystore / Keychain failure | `SecureStoreImpl` (per platform, `core:security`) | `DataError.Local.*` |
| Invalid input / business rule | use case or validator (domain) | `Result.Failure(<Feature>Error.X)` / a `ValidationError` |
| Programming bug (NPE, `IllegalStateException` such as a closed database, a bug in a DataStore update lambda) | **nobody**: let it crash ([The boundary contract](#the-boundary-contract)) | n/a |

- **[Project] Data sources are the error boundary.** Their implementations wrap every call and return `Result<…, DataError.Remote>` or `Result<…, DataError.Local>`. Repositories, use cases and ViewModels only combine `Result`s and never write `try`/`catch` (`kmp-presentation-mvi`: a ViewModel never catches).
- **[Project]** Only the boundary functions catch broad exceptions, and they say so with `@Suppress("TooGenericExceptionCaught", "SwallowedException")` and a reason. Anywhere else, Detekt's `TooGenericExceptionCaught` / `SwallowedException` findings are real problems.
- Observing a Room `Flow` is not wrapped (live: `ArticleLocalDataSourceImpl.observeArticles() = dao.observeAll()`): reads that fail are bugs and should crash. Observations return `Flow<T>`, never `Flow<Result<…>>`.
- **[Kotlin] `CancellationException` is always rethrown**, in the first `catch`. A swallowed cancellation breaks structured concurrency (`kotlin-coroutines`). Never use `runCatching` around suspend calls.
- **[Project] Crashes:** a bug crashes the app. `CrashReporter` (`core:common/report`) logs on the device and sends the report to Firebase Crashlytics when the environment has its settings files ([ADR 0051](../../../docs/adr/0051-firebase-crashlytics.md)). Crashlytics catches uncaught exceptions with its own handler, so nothing passes them to `CrashReporter`; `UncaughtExceptionReporter` only logs them and hands them to the handler before it (Android `Thread.setDefaultUncaughtExceptionHandler`, iOS `setUnhandledExceptionHook`), so the app still crashes. Firebase lives in the app shells only (`CrashlyticsReporter.kt`, `CrashlyticsReporter.swift`; `ModuleBoundariesTest`). An exception's message is sent as it is: never put user data in it. Log lines are never sent: use `crashReporter.log` for what a report should show. Call `crashReporter.recordException(e)` only for a caught exception that should never happen, never for an expected failure. An error boundary has nothing injected, so it calls `UnexpectedFailures.report(e)` (`core:common/report`), which `initKoin` connects to the `CrashReporter` ([ADR 0029](../../../docs/adr/0029-reporting-unexpected-failures.md)): once, never for an expected failure (offline, a timeout, an HTTP status, a full disk), and never with a message that can hold user data. Tests: `unexpectedFailuresDuring { }` and `FakeCrashReporter` (`core:testing/report`).
- **[KMP]** `commonMain` can only catch exception types that exist in common Kotlin and multiplatform libraries. `java.net.*`, `java.io.*` and `android.database.sqlite.*` (`SQLiteFullException`) don't compile for iOS. So:
  - HTTP: `safeRawApiCall` catches the common Ktor and serialization types in `commonMain`, and hands anything else to `expect fun Exception.platformNetworkError(): DataError.Network`. The `actual`s map `UnknownHostException`, `UnresolvedAddressException` and every `SocketException` (refused, no route, broken off) → `NO_INTERNET` and `SocketTimeoutException` → `REQUEST_TIMEOUT` on Android; on iOS they read the `NSError` inside `DarwinHttpRequestException` (`NSURLErrorNotConnectedToInternet`, `…NetworkConnectionLost`, `…CannotFindHost`, `…DNSLookupFailed`, `…CannotConnectToHost` → `NO_INTERNET`, `NSURLErrorTimedOut` → `REQUEST_TIMEOUT`). Checking only Kotlin types on iOS would report a lost connection as `UNKNOWN`.
  - Room: the bundled driver throws `androidx.sqlite.SQLiteException`, a multiplatform type, so `safeDbCall` lives in `commonMain`.
  - DataStore: okio's multiplatform `okio.IOException` (DataStore's okio storage), so `safeDataStoreCall` lives in `commonMain`.
  - Keystore / Keychain: platform-only, so `SecureStoreImpl` maps its failures in `androidMain` / `iosMain`.

### The boundary contract

**[Project]** `safeApiCall` / `safeRawApiCall`, `safeDbCall` and `safeDataStoreCall` follow one contract (Phase 27, review X-6). Each boundary's test checks the same cases.

1. **Shape:** `suspend inline fun <T> safe<Source>Call(crossinline block: suspend () -> T): Result<T, DataError.<Side>>`. The network pair takes the request instead and decodes the body (`reified T`), because decoding can fail too.
2. **Success** is `Result.Success(value)`, `null` included.
3. **`CancellationException`** is rethrown, in the first `catch`.
4. **The source's own failures** become a typed error: SQLite (`SQLiteException`) and file I/O (`okio.IOException`) a `DataError.Local`; HTTP statuses, envelopes, timeouts and bad JSON a `DataError.Remote`.
5. **A full disk** is `DISK_FULL`, decided by one function for every local boundary: `localErrorFor(message)` in `core:common` (`result/LocalErrors.kt`). Every other local failure is `UNKNOWN`. The boundaries call it through `reportedLocalError(failure)`, which also reports everything but a full disk (ADR 0029).
6. **Anything else is a bug and crashes.** The one difference is the platform catch, kept on purpose: an HTTP engine throws platform types with no common supertype (`java.net.*`, `NSError`), so `safeRawApiCall` hands any other `Exception` to `platformNetworkError()`, which is `UNKNOWN` unless it recognizes a connection or timeout failure.

```kotlin
// core/database — SafeDbCall.kt (live code, abridged: KDoc)
suspend inline fun <T> safeDbCall(crossinline block: suspend () -> T): Result<T, DataError.Local> = try {
    Result.Success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: SQLiteException) {
    Result.Failure(reportedLocalError(e))
}
```

```kotlin
// core/datastore — SafeDataStoreCall.kt (live code, abridged: KDoc)
suspend inline fun <T> safeDataStoreCall(crossinline block: suspend () -> T): Result<T, DataError.Local> = try {
    Result.Success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: IOException) {
    Result.Failure(reportedLocalError(e))
}
```

- **[KMP]** On Android, `androidx.sqlite.SQLiteException` is `android.database.SQLException`, so the framework's `SQLiteFullException` is caught by the same `catch`. Constructing it needs a device: `SafeDbCallIntegrationTest` checks the real exception, `SafeDbCallTest` the rest on the host.
- A corrupt DataStore file is not an error here: the store resets it to defaults and reports it (`kmp-data-layer`).
- **[Project] A generic `catch` exists only in the files `BugRulesTest` lists** (`ERROR_BOUNDARIES`). A new one is added there, reports what it didn't expect, and tests both sides: one unexpected failure reported once, an expected one not at all.
- `KeyValueStore.update` already wraps its write in `safeDataStoreCall`, so a feature's store needs no catch of its own.
- A new boundary (a file cache, a platform API) follows the same six rules and gets the same tests.

### safeApiCall (`core:network`)

`safeRawApiCall` (endpoints without the envelope) catches, in order: `CancellationException` (rethrown), `ResponseException` (3xx/4xx/5xx, because `expectSuccess = true`: a readable error envelope becomes `Api`, otherwise the status becomes `Network.<status>`), `HttpRequestTimeoutException` → `REQUEST_TIMEOUT`, `ContentConvertException` / `SerializationException` / `NoTransformationFoundException` → `SERIALIZATION`, reported as an `UnreadableResponseException` that names the type and never quotes the response, and any other `Exception` → `platformNetworkError()`, reported unless it is an I/O failure. `safeApiCall` (envelope endpoints) builds on it and unwraps `payload`, turning `success = false` into `Api` and a missing payload into `SERIALIZATION`. Full code, status table and tests: `kmp-network` [safeApiCall](../kmp-network/SKILL.md#safeapicall).

---

## Showing errors (presentation)

Every error that users can see has a `toMessage(): UiText` mapper (`UiText` is defined in `kmp-presentation-mvi`):
- `DataError.toMessage()` lives in `core:presentation` (`error/DataErrorMapper.kt`) with the shared `error_*` strings. `DataError.Api` maps to the generic `error_unknown` by default: **a raw backend message is never shown unless a feature mapper opts in** with `UiText.Dynamic` (only for codes whose text the API promises is written for users).
- `<Feature>Error.toMessage()` lives in the feature's `presentation/mapper/` and delegates `Data` to the shared mapper.
- Validation errors use `toUiText()` (field errors on a form, `kmp-form-validation`); field-level backend errors (`DataError.Api.fieldErrors`) go onto the matching form fields there, with the backend's own text (`withServerFieldErrors`).

```kotlin
// core/presentation — error/DataErrorMapper.kt (live code, abridged: KDoc, the Local mapper and some Network cases left out)
fun DataError.toMessage(): UiText = UiText.Resource(
    when (this) {
        is DataError.Api -> Res.string.error_unknown
        is DataError.Local -> messageRes()
        is DataError.Network -> messageRes()
    },
)

private fun DataError.Network.messageRes(): StringResource = when (this) {
    DataError.Network.NO_INTERNET -> Res.string.error_no_internet

    DataError.Network.REQUEST_TIMEOUT -> Res.string.error_timeout

    DataError.Network.SERVER_ERROR, DataError.Network.SERVICE_UNAVAILABLE -> Res.string.error_server
    // …
    // The user can't act on these; the details go to logs, not to the screen.
    DataError.Network.BAD_REQUEST, DataError.Network.CONFLICT, DataError.Network.SERIALIZATION, DataError.Network.UNKNOWN -> Res.string.error_unknown
}

// feature/articles/presentation — mapper/ArticlesErrorMapper.kt (live code)
internal fun ArticlesError.toMessage(): UiText = when (this) {
    is ArticlesError.Data -> error.toMessage()
}
```

The `when` lists every case, with no `else` branch: a new `DataError` or `<Feature>Error` case then fails compilation until someone decides its message.

### Which error UI when

| The failure | Where it shows |
| --- | --- |
| A load with nothing to show yet | the screen: `LoadState.Error` with a retry (`StatefulContent`) |
| A refresh or load more over content | the list's inline retry or a user message; the content stays |
| An input the user can fix | its field (`kmp-form-validation`) |
| Something the user asked for (save, send, delete) | `ErrorPresenter.show(error)` |
| Background work | nothing, or the item's own status |

**[Project]** `ErrorPresenter` (`core:presentation/error`, bound by `:composeApp`) picks the UI for the fourth row. An error with an `ErrorNotice` (`DataError.Api.notice`, the envelope's `display` block, **kmp-network**) becomes a sheet with the backend's picture, texts and buttons. Any other error is the usual short message. The caller only says what a retry does:

```kotlin
// feature/registration/presentation — CreateProfileViewModel.kt (live code, abridged)
is RegistrationError.Data -> viewModelScope.launch { if (errors.show(error.error) == ErrorDecision.Retry) save(profile) }
```

- The backend chooses a button's action from `ErrorNotice.Action`: dismiss, retry, open a page (`ExternalActions` checks the URL) or open a deep link (the parsers check it). An action the app doesn't know closes the sheet.
- What the backend leaves out is the app's text: the title from `DataError.toMessage()`, each label from its action. A sheet always has a button.
- A notice is text the API promises is written for users, in their language. `DataError.Api.message` still isn't.
- Show it after the call's busy flag is cleared (not inside `launchSingle`), so nothing loads under the sheet.
- A sheet with the app's own words needs no error: use `SheetController` (**kmp-presentation-mvi**, "Sheets"). Tests use `FakeErrorPresenter` (`core:testing`).

The ViewModel decides between a full-screen error and a message (`kmp-presentation-mvi`). Users never see exception messages. Errors that are internal only (a retry signal, for example) need no mapper.

---

## When to use what

| Scenario | Return type |
| --- | --- |
| Remote data source call | `Result<<Name>Response, DataError.Remote>` |
| Local data source write / one-shot read | `Result<T, DataError.Local>` / `EmptyResult<DataError.Local>` (a missing row: `Success(null)`) |
| Local data source observation | `Flow<T>` (no `Result`) |
| DataStore store update | `EmptyResult<DataError.Local>`; its `data` flow is a plain `Flow<T>` |
| Secure storage | `Result<String?, DataError.Local>` / `EmptyResult<DataError.Local>` (`SecureStore`) |
| Repository command | `Result<T, <Feature>Error>` / `EmptyResult<<Feature>Error>` |
| Repository observation | `Flow<T>`, never a `Flow<Result<…>>` |
| Use case with rules | `Result<T, <Feature>Error>` |
| Validator | `Result<O, E>`: the parsed value or the first failure (`Validator<I, O, E>`) |
| ViewModel | no `Result` in state: `onFailure` / `fold` into `UiState` (a `UiText`) or an effect |

---

## Coming from another style

Older versions of this skill and many KMP guides use different names and places. None of these exist here:

| Elsewhere | Here |
| --- | --- |
| `Result.Error(error)` | `Result.Failure(error)` (`Error` is the marker interface) |
| `Result`, `DataError` in `core:domain` | `core:common` (`result/`) |
| `enum class Network : DataError` with an HTTP status mapping only | `DataError.Network : Remote`, plus `DataError.Api` for the backend's error envelope |
| `safeCall` / `platformSafeCall` as `expect`/`actual` try-catch, `HttpClient.get/post` wrappers, `constructRoute` with a base-URL constant | `safeApiCall` / `safeRawApiCall` in `commonMain` + `expect fun Exception.platformNetworkError()`; the base URL is set once in `createHttpClient` (`kmp-network`) |
| `e.printStackTrace()` in a catch block | Nothing (the error is the result); Ktor's logging plugin and Kermit log requests (`kmp-network`) |
| `else -> UnknownError` in an error mapper | An exhaustive `when` with no `else` |
| `DataError.toUiText()` | `DataError.toMessage()`; `toUiText()` only for form field errors |
| "Presentation catches and maps to `Result.Error`" | Presentation never catches; the data sources are the boundary |
| `runCatching { … }`, `kotlin.Result` | `Result` from `core:common` and a `safe…Call` boundary (Konsist fails on `runCatching`) |
| `PasswordValidationError` with `TOO_SHORT, NO_UPPERCASE, NO_DIGIT` | `core:common` rules chained with `then`, plus `Rules.rule(error) { … }` for a feature's own rule (`kmp-form-validation`) |

---

## Naming

| Thing | Pattern | Example |
| --- | --- | --- |
| Feature error | sealed `<Feature>Error : Error` in the domain's `model/` | `ArticlesError` |
| Wrapped technical failure | `Data(val error: DataError)` | `ArticlesError.Data` |
| Field validation error | `ValidationError`, or a feature's `sealed interface <Name>RuleError : Error` | `ProfileRuleError` |
| Error boundary | `safe<Source>Call` | `safeApiCall`, `safeRawApiCall`, `safeDbCall`, `safeDataStoreCall` |
| Error → message | `toMessage(): UiText` | `DataError.toMessage()`, `ArticlesError.toMessage()` |
| Field error → text | `toUiText(): UiText` | **kmp-form-validation** |
| Mapper file | `<Name>ErrorMapper.kt` (`mapper/` in a feature, `error/` in `core:presentation`) | `ArticlesErrorMapper.kt`, `DataErrorMapper.kt` |

---

## Checklist: a new failure path

- [ ] The expected failure is a `Result.Failure`, never a thrown exception.
- [ ] The exception is caught only at the boundary (`safeApiCall` / `safeRawApiCall`, `safeDbCall`, `safeDataStoreCall`, a platform `actual`), with `CancellationException` rethrown first.
- [ ] A business failure has its own case in the feature's sealed `<Feature>Error`; a known backend code is promoted in the repository, with the code as a constant.
- [ ] Technical failures travel as `<Feature>Error.Data(DataError)`.
- [ ] Every mapper is an exhaustive `when` with no `else`.
- [ ] A user-visible error has `toMessage()` (or `toUiText()` for a field) with a string resource; backend text only through an explicit `UiText.Dynamic`.
- [ ] Tests cover the failure: the mapping at the boundary (`kmp-integration-testing`), the repository / ViewModel reaction with a fake that fails (`kmp-unit-testing`).
