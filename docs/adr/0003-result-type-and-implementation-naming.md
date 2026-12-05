# 0003. `Result` type and `…Impl` implementation naming

- Status: Accepted
- Date: 2026-12-01

## Context and problem statement

An early draft of the skills used `Outcome<T, E>` with an `AppError` marker, made remote data sources throw (repositories wrapped every call in `safeApiCall`), and named implementations after their library (`KtorArticleRemoteDataSource`, `RoomArticleLocalDataSource`, `OfflineFirstArticleRepository`). Other conventions in use pointed the other way. Two naming schemes in one codebase is the problem ADR 0002 set out to remove.

## Decision

1. **Result type.** `sealed interface Result<out D, out E : Error>` with `Result.Success(data)` and `Result.Failure(error)`. `Error` is the marker interface for every typed error. `EmptyResult<E> = Result<Unit, E>`. Helpers: `map`, `mapError`, `flatMap`, `fold`, `onSuccess`, `onFailure`, `getOrNull`, `asEmptyResult`. `Failure` (not `Error`) is the failure case, so it doesn't clash with the `Error` marker.
2. **Implementation naming.** Every implementation of an interface is `<Interface>Impl`: `ArticleRepositoryImpl`, `ArticleRemoteDataSourceImpl`, `ArticleLocalDataSourceImpl`, `AppSettingsStoreImpl`.
3. **No technology names.** A class is never named after the library or technique inside it (`Ktor…`, `Room…`, `Retrofit…`, `DataStore…`, `OfflineFirst…`). The constructor shows the technology; the name shows the role.
4. **Error boundary.** Data source implementations are the only place exceptions become `DataError` (via `safeApiCall`, `safeDbCall`, `safeDataStoreCall`). Repositories, use cases and ViewModels combine `Result`s and never `try`/`catch`.

## Considered options

- **`Outcome` / `AppError`** (the early draft): avoids shadowing `kotlin.Result`, but `Result` reads more naturally. Shadowing is harmless because this project never uses `kotlin.Result` (`runCatching` swallows `CancellationException`).
- **Descriptive implementation names** (`OfflineFirstArticleRepository`): they say how a class works, but they go stale when the technology changes and make two names to learn for every interface. `Impl` is uniform and searchable.
- **Repositories as the error boundary**: data sources would be thinner, but every repository would deal with exceptions. Keeping the boundary at the data source means a repository can be read as pure orchestration.

## Consequences

- Good: one naming rule for all implementations; `Result` reads naturally; repositories contain no exception handling.
- Good: `DataError.Remote` (`Network` + `Api`) and `DataError.Local` make each data source's failure type precise.
- Bad: files that import our `Result` must not also use `kotlin.Result`. Konsist enforces this (`CodingRulesTest`).
- Updated skills: `kmp-error-handling`, `kmp-data-layer`, `kmp-network`, `kmp-clean-architecture`, `kmp-project-conventions`, testing skills.
