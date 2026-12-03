---
name: kmp-error-handling
description: |
  Typed error handling for this Kotlin Multiplatform (Android + iOS) template - Result<D, E> with Success/Failure and EmptyResult, the Error marker interface, DataError (Network / Local / Api), per-feature sealed <Feature>Error types, the map/mapError/flatMap/fold/onSuccess/onFailure/asEmptyResult helpers, who catches which exception (data sources via safeApiCall / safeDbCall), CancellationException rules, and mapping errors to UiText. Use this skill whenever defining an error type, returning success/failure from a data source, repository command, use case or validator, catching an exception, or showing an error to the user. Trigger on phrases like "Result", "Result.Success", "Result.Failure", "EmptyResult", "error handling", "DataError", "Error interface", "typed errors", "onSuccess", "onFailure", "mapError", "flatMap", "fold", "validation error", "catch exception", "CancellationException", "server error code", or "error message".
---

# KMP Error Handling

How errors move through the layers is decided in `kmp-clean-architecture` §Errors across layers. This skill defines the **types and helpers**. `Result`, `Error` and `DataError` are pure Kotlin in `commonMain` of `core:common`. The exception-to-`DataError` wrappers live next to the thing they wrap: `safeApiCall` in `core:network` (owned by `kmp-network`) and `safeDbCall` in `core:database`. Decision record: [ADR 0003](../../../docs/adr/0003-result-type-and-implementation-naming.md).

---

## Result (`core:common`)

```kotlin
interface Error  // marker for every typed error

sealed interface Result<out D, out E : Error> {
    data class Success<out D>(val data: D) : Result<D, Nothing>
    data class Failure<out E : Error>(val error: E) : Result<Nothing, E>
}

typealias EmptyResult<E> = Result<Unit, E>
```

Our `Result` and `Error` shadow `kotlin.Result` and `kotlin.Error` once imported. That is intended: the template never uses `kotlin.Result` (`runCatching` swallows `CancellationException`) and never throws `kotlin.Error`. Don't mix them in one file.

### Helpers (same file)

```kotlin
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

inline fun <D, E : Error> Result<D, E>.onSuccess(action: (D) -> Unit): Result<D, E> =
    also { if (it is Result.Success) action(it.data) }

inline fun <D, E : Error> Result<D, E>.onFailure(action: (E) -> Unit): Result<D, E> =
    also { if (it is Result.Failure) action(it.error) }

fun <D, E : Error> Result<D, E>.getOrNull(): D? = (this as? Result.Success)?.data

fun <D, E : Error> Result<D, E>.asEmptyResult(): EmptyResult<E> = map { }
```

Every helper returns a `Result` (except `fold`/`getOrNull`), so calls chain:

```kotlin
remote.fetchPage(page = 1)                                   // Result<ArticlePageResponse, DataError.Remote>
    .mapError(ArticlesError::Data)
    .flatMap { page -> local.replaceAll(page.toEntities()).mapError(ArticlesError::Data) }
    .asEmptyResult()
```

Use `Result` anywhere a function can fail **in an expected way**: data sources, repository commands, use cases, validators. **Never throw for an expected failure** (no connection, wrong password, invalid input, a full disk): return `Result.Failure`, so the caller's `when` must handle it and the compiler checks that it does. Exceptions are left for bugs. Don't add helpers nobody uses (no `zip`, `recover`, `retry` until a real call site needs one).

---

## Error types

### DataError (`core:common`): technical failures

```kotlin
sealed interface DataError : Error {
    /** Anything a remote call can produce: what the client observed, or what the server decided. */
    sealed interface Remote : DataError

    enum class Network : Remote {
        BAD_REQUEST, UNAUTHORIZED, FORBIDDEN, NOT_FOUND, CONFLICT, REQUEST_TIMEOUT,
        TOO_MANY_REQUESTS, PAYLOAD_TOO_LARGE, SERVER_ERROR, SERVICE_UNAVAILABLE,
        NO_INTERNET, SERIALIZATION, UNKNOWN,
    }

    /** The backend answered with its error envelope (`success = false` or `errors` set). See kmp-network §Envelope. */
    data class Api(
        val code: String,                  // machine-readable, e.g. "VALIDATION_ERROR", "INVALID_CREDENTIALS"
        val message: String? = null,       // backend text; shown only through a feature mapper, never by default
        val field: String? = null,         // `details[].type` when the backend points at an input field
        val correlationId: String? = null, // for logs and support tickets, never for the UI
    ) : Remote

    enum class Local : DataError { DISK_FULL, NOT_FOUND, UNKNOWN }
}
```

- `Network` is what the **client** observed. `Api` is what the **server** decided. Keep them apart: a 4xx with a readable envelope becomes `Api`, a 4xx without one becomes `Network.<status>`.
- `safeApiCall` returns `Result<T, DataError.Remote>`, `safeDbCall` returns `Result<T, DataError.Local>`. Both widen to `DataError` for free (`out E`).
- Mappers `when` exhaustively over `Network`, `Api` and `Local`.

### Feature errors (`feature:x:domain`): business failures plus wrapped technical ones

```kotlin
sealed interface ArticlesError : Error {
    data object SubscriptionRequired : ArticlesError        // business rule
    data class Data(val error: DataError) : ArticlesError   // anything technical
}
```

- A repository maps with `.mapError(ArticlesError::Data)`.
- Promote a **known** backend code to a real business error in the repository, so presentation doesn't parse strings:

  ```kotlin
  .mapError { e -> if (e is DataError.Api && e.code == "SUBSCRIPTION_REQUIRED") ArticlesError.SubscriptionRequired else ArticlesError.Data(e) }
  ```
- Validators use their own enum: `enum class EmailError : Error { EMPTY, INVALID_FORMAT }` (see `kmp-form-validation`).
- Return **one** error per `Result`, never a list.

---

## Who catches what

| Origin | Caught in | Becomes |
| --- | --- | --- |
| HTTP / network exception, error envelope | `safeApiCall` inside `<Noun>RemoteDataSourceImpl` | `DataError.Remote` (`Network.*` or `Api`); e.g. `UnknownHostException` (Android) or `DarwinHttpRequestException` with `NSURLErrorNotConnectedToInternet` (iOS) → `Network.NO_INTERNET` (full mapping: `kmp-network`) |
| Room / SQLite exception | `safeDbCall` inside `<Noun>LocalDataSourceImpl` | `DataError.Local.*` |
| Invalid input / business rule | use case or validator (domain) | `Result.Failure(<Feature>Error.X)` |
| Programming bug (NPE, `IllegalStateException`) | **nobody**: let it crash and reach `CrashReporter` | n/a |

- **Data sources are the error boundary.** Their implementations wrap every call and return `Result<…, DataError.Remote>` or `Result<…, DataError.Local>`. Repositories, use cases and ViewModels only combine `Result`s and never write `try`/`catch`.
- Observing a Room `Flow` is not wrapped: reads that fail are bugs and should crash.
- **`CancellationException` is always rethrown.** A swallowed cancellation breaks structured concurrency. Never use `runCatching` around suspend calls.
- `commonMain` can only catch exception types that exist in common Kotlin. `java.net.*`, `java.io.*` and `android.database.sqlite.*` (`SQLiteFullException`) don't compile for iOS, so platform exceptions (`java.net.*` on Android, `DarwinHttpRequestException` on iOS) are mapped in `actual`s (`kmp-network`). Room's bundled driver throws the multiplatform `androidx.sqlite.SQLiteException` on both platforms, which is why `safeDbCall` can live in `commonMain`.

### safeDbCall (`core:database`)

```kotlin
suspend inline fun <T> safeDbCall(crossinline call: suspend () -> T): Result<T, DataError.Local> =
    try {
        Result.Success(call())
    } catch (e: CancellationException) {
        throw e
    } catch (e: SQLiteException) {
        Result.Failure(if (e.message.orEmpty().contains("full", ignoreCase = true)) DataError.Local.DISK_FULL else DataError.Local.UNKNOWN)
    }
```

`safeApiCall` (HTTP status mapping, envelope unwrapping, Android/iOS actuals) is defined in `kmp-network`.

---

## Showing errors (presentation)

Every error that users can see has a `toMessage(): UiText` mapper (`UiText` is defined in `kmp-presentation-mvi`):
- `DataError.toMessage()` lives in `core:presentation` (shared strings: no internet, timeout, server error, unknown). `DataError.Api` maps to the generic `error_unknown` by default: **a raw backend message is never shown unless a feature mapper opts in** with `UiText.Dynamic`.
- `<Feature>Error.toMessage()` lives in the feature's `presentation/mapper/` and delegates `Data` to the shared mapper.
- Field-level backend errors (`DataError.Api.field`) are mapped onto form fields (`kmp-form-validation`).

```kotlin
// core:presentation — error/DataErrorMapper.kt (abridged; the live file maps every case)
fun DataError.toMessage(): UiText = UiText.Resource(
    when (this) {
        is DataError.Api -> Res.string.error_unknown          // backend text is never shown by default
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
```

The `when` lists every case, with no `else` branch: a new `DataError` case then fails compilation until someone decides its message.

The ViewModel decides between a full-screen error and a snackbar (`kmp-presentation-mvi`). Users never see exception messages. Errors that are internal only (a retry signal, for example) need no mapper.

---

## When to use what

| Scenario | Return type |
| --- | --- |
| Remote data source call | `Result<<Name>Response, DataError.Remote>` |
| Local data source write / one-shot read | `Result<T, DataError.Local>` / `EmptyResult<DataError.Local>` |
| Local data source observation | `Flow<T>` (no `Result`) |
| Repository command | `Result<T, <Feature>Error>` / `EmptyResult<<Feature>Error>` |
| Repository observation | `Flow<T>`, never a `Flow<Result<…>>` |
| Use case with rules | `Result<T, <Feature>Error>` |
| Validator | `EmptyResult<<Field>Error>` |
