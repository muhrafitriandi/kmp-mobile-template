# 0003. `Result` type and `…Impl` implementation naming

- Status: Proposed
- Date: 2026-12-01

## Context and problem statement

The Phase 0 rewrite introduced `Outcome<T, E>` with an `AppError` marker, made remote data sources throw (repositories wrapped every call in `safeApiCall`), and named implementations after their library (`KtorArticleRemoteDataSource`, `RoomArticleLocalDataSource`, `OfflineFirstArticleRepository`). The project owner's earlier conventions, and the owner's Android reference project, use different ones. Two naming schemes in one template is the problem ADR 0002 set out to remove.

## Decision

1. **Result type.** `sealed interface Result<out D, out E : Error>` with `Result.Success(data)` and `Result.Failure(error)`. `Error` is the marker interface for every typed error. `EmptyResult<E> = Result<Unit, E>`. Helpers: `map`, `mapError`, `flatMap`, `fold`, `onSuccess`, `onFailure`, `getOrNull`, `asEmptyResult`. `Failure` (not `Error`) is the failure case, so it doesn't clash with the `Error` marker.
2. **Implementation naming.** Every implementation of an interface is `<Interface>Impl`: `ArticleRepositoryImpl`, `ArticleRemoteDataSourceImpl`, `ArticleLocalDataSourceImpl`, `AppSettingsStoreImpl`.
3. **No technology names.** A class is never named after the library or technique inside it (`Ktor…`, `Room…`, `Retrofit…`, `DataStore…`, `OfflineFirst…`). The constructor shows the technology; the name shows the role.
4. **Error boundary.** Data source implementations are the only place exceptions become `DataError` (via `safeApiCall`, `safeDbCall`, `safeDataStoreCall`). Repositories, use cases and ViewModels combine `Result`s and never `try`/`catch`.

## Considered options

- **`Outcome` / `AppError`** (the Phase 0 version): avoids shadowing `kotlin.Result`, but the project owner prefers `Result`. Shadowing is harmless because the template never uses `kotlin.Result` (`runCatching` swallows `CancellationException`).
- **Descriptive implementation names** (`OfflineFirstArticleRepository`): they say how a class works, but they go stale when the technology changes and make two names to learn for every interface. `Impl` is uniform and searchable.
- **Repositories as the error boundary**: data sources would be thinner, but every repository would deal with exceptions. Keeping the boundary at the data source means a repository can be read as pure orchestration.

## Consequences

- Good: one naming rule for all implementations; `Result` reads naturally; repositories contain no exception handling.
- Good: `DataError.Remote` (`Network` + `Api`) and `DataError.Local` make each data source's failure type precise.
- Bad: files that import our `Result` must not also use `kotlin.Result`. Konsist (Phase 7) can enforce this.
- Updated skills: `kmp-error-handling`, `kmp-data-layer`, `kmp-network`, `kmp-clean-architecture`, `kmp-mobile-app-template`, testing skills.
