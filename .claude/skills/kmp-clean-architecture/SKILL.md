---
name: kmp-clean-architecture
description: |
  Clean Architecture layer rules for this Kotlin Multiplatform (Android + iOS) template - the dependency rule (presentation → domain ← data), what each layer may contain and import, use cases, the three model types (DTO/Entity → Domain → UI model) and where mapping happens, the observe-vs-command repository contract, how errors cross layer boundaries, and when shared domain/data modules are justified. Use this skill whenever deciding which layer a class belongs in, designing a domain model, repository interface or use case, reviewing an import that crosses a layer boundary, or explaining the architecture. Trigger on phrases like "clean architecture", "which layer", "domain layer", "use case", "repository interface", "domain model", "layer boundary", "dependency rule", "where does this logic go", "business logic", "mapper", or "separation of concerns".
---

# KMP Clean Architecture

Owns **the layer rules**: what each layer is for, what it may know about, and how data and errors move between layers. Related skills:
- `kmp-module-structure`: the Gradle modules each layer lives in
- `kmp-data-layer`, `kmp-presentation-mvi`, `kmp-error-handling`: detailed patterns *inside* a layer
- `kmp-mobile-app-template`: approved stack and feature checklist

---

## The dependency rule

```text
presentation ──▶ domain ◀── data
```

- **Domain** is the center. It knows nothing about the other two layers, frameworks, storage, the network or the UI.
- **Data** implements the interfaces domain declares (dependency inversion). It depends on domain, never on presentation.
- **Presentation** depends on domain only. It never sees DTOs, entities, `HttpClient` or DAOs.
- **`:composeApp`** is the only place that sees all three. It wires them together through DI and does nothing else.

The module boundaries enforce this rule (see `kmp-module-structure`). If you need an import that the rule forbids, the code is in the wrong layer.

---

## Layer responsibilities

| | Domain | Data | Presentation |
| --- | --- | --- | --- |
| **Owns** | business models, business rules, repository *interfaces*, use cases, `<Feature>Error` | repository *implementations*, remote and local data sources, DTOs, mappers, caching policy | ViewModels, UiState/UiEvent/UiEffect, UI models, composables, navigation entries, string resources |
| **May import** | Kotlin stdlib, coroutines/Flow, `kotlin.time`, kotlinx-datetime, `core:common`, `koin-annotations` | domain, `core:common`, `core:network`/`database`/`datastore`/`security`/`observability`, Ktor, Room, DataStore | domain, `core:common`, UI cores, Compose, Lifecycle ViewModel, Navigation 3 |
| **Must not import** | Ktor, Room, DataStore, Compose, `@Serializable`, Android/iOS APIs, `java.*`, Koin runtime (`get()`, `KoinComponent`) | Compose, any presentation type | DTOs, entities, `HttpClient`, DAOs, data modules |
| **Tested with** | pure unit tests + fakes | MockEngine, fake local sources, in-memory Room | Turbine on ViewModel state/effects, Compose UI tests |

`java.*` has a multiplatform replacement for everything domain code needs: `kotlin.time.Instant`/`Clock`/`Duration` and kotlinx-datetime instead of `java.time`, `kotlin.uuid.Uuid` instead of `java.util.UUID`, Kotlin collections and `kotlin.math` instead of `java.util`/`java.math` helpers. The same holds for every `commonMain` source set, in any layer.

---

## Models: three types, two mapping points

```text
 network JSON ─▶ XxxDto ─┐
                         ├─(data)─▶ XxxEntity ─(data)─▶ Xxx (domain) ─(presentation)─▶ XxxUiModel
 Room row     ─▶ XxxEntity┘
```

| Model | Lives in | Shape |
| --- | --- | --- |
| `XxxRequest` / `XxxResponse` / `XxxDto` | `feature:x:data` (`internal`) | matches the API: `@Serializable`, `@SerialName` on every field, defaults for optional fields (the shared envelope is unwrapped in `core:network`) |
| `XxxEntity` | `core:database` | matches storage: primitives only (epoch millis, not `Instant`) |
| `Xxx` (domain) | `feature:x:domain` | describes the business: typed values (`Instant`, value classes), no annotations, no formatting |
| `XxxUiModel` | `feature:x:presentation` | ready for display: formatted dates and labels, precomputed flags |

- Mapping is done by `toX()` extension functions in a `mapper/` package. **Data** maps `Dto → Entity → Domain`. **Presentation** maps `Domain → UiModel` and `Error → message`.
- Composables never format anything. ViewModels never see a DTO.
- Route keys and saved state carry IDs and primitives only, never domain models.

---

## Repositories: observe vs command

Domain declares the repository interface. The contract is **offline-first**: the local database is the source of truth.

```kotlin
interface ArticleRepository {
    fun observeArticles(): Flow<List<Article>>                    // reads local storage, never fails, emits right away
    suspend fun refresh(): EmptyResult<ArticlesError>             // command: hits the network, writes local storage
    suspend fun loadNextPage(): EmptyResult<ArticlesError>        // command
}
```

- **Observe** functions return `Flow<T>`, never `Flow<Result<…>>`. The data reaches the UI through these flows.
- **Commands** are `suspend` and return `Result<T, <Feature>Error>`. They report whether the command succeeded, not the data itself. A one-shot call (sign in, submit) is a `suspend` function, never a `Flow` that emits once.
- Implementations (`<Noun>RepositoryImpl`) live in data (`kmp-data-layer`) and depend only on interfaces (data sources, stores, `Clock`).

---

## Use cases

- One class per business action: `<Verb><Noun>UseCase` exposing `operator fun invoke(...)`, annotated `@Factory`.
- **Add a use case when there is logic**: combining repositories, validation, filtering, business rules. A ViewModel may call a trivial pass-through use case, but it **never** calls a repository implementation directly.
- Use cases are stateless and never cache. Caching belongs in the repository.
- Use cases pass `Result` through and may add business errors (`data object SubscriptionRequired`).
- Inputs with three or more fields are one `<Action>Params` data class in `model/param/` (`SignInParams`), mapped to a request by data (`toRequest()`). Use cases need no base interface: `operator fun invoke` is the contract.

```kotlin
@Factory
class ObserveArticleFeedUseCase(private val repository: ArticleRepository) {
    operator fun invoke(): Flow<ArticleFeed> =
        combine(repository.observeArticles(), repository.observeEndReached()) { articles, endReached ->
            ArticleFeed(articles.filter { it.title.isNotBlank() }, endReached)
        }.distinctUntilChanged()
}
```

---

## Errors across layers

```text
exception ──safeApiCall / safeDbCall (data source)──▶ DataError ──repository──▶ <Feature>Error (known codes → business case, rest → Data(DataError))
                                                              │  use case may add business errors
                                                              ▼
                            ViewModel ──toMessage() (presentation)──▶ UiText ──▶ UI
```

- Exceptions never leave the data **source**: its implementation is the only place that catches. `CancellationException` is always rethrown.
- Each feature has `sealed interface <Feature>Error : Error`, with one case per business failure plus `Data(DataError)` for technical ones. Backend error codes the feature reacts to (`DataError.Api.code`) become business cases in the repository.
- Presentation maps errors to `UiText`. Users never see raw exception messages.
- The types and helpers are defined in `kmp-error-handling`.

---

## Shared domain / data modules

Code starts inside a feature. It moves to `:domain:<name>` (and `:data:<name>`) only when **a second feature needs the same business concept**, for example the current user or a session. Shared modules follow the same rules: domain is pure, data implements it. Never solve sharing by letting one feature depend on another.

---

## Which layer does this go in?

| Code | Layer |
| --- | --- |
| "An article is visible only when it has a title" | domain (use case or model) |
| "Cache articles for 15 minutes" | data (repository) |
| "Show 'Updated 5 min ago'" | presentation (UI model mapper) |
| Retrying a failed request | data (`core:network` / repository) |
| Validating an email format | domain (`<Form>Validator`, `kmp-form-validation`) |
| Showing "Username is required" under the field | presentation (`FormField` + `toUiText()`) |
| Disabling a button while loading | presentation (UiState) |
| Turning HTTP 401 into `DataError.Network.UNAUTHORIZED` | data (`safeApiCall` in the remote data source) |
| Turning backend code `SUBSCRIPTION_REQUIRED` into `ArticlesError.SubscriptionRequired` | data (repository) |
| Turning `UNAUTHORIZED` into "Please sign in again" | presentation (`toMessage()`) |
| Choosing which screen to open next | presentation (UiEffect → Navigator) |

---

## Anti-patterns

- A domain class imports Ktor, Room, Compose or a `@Serializable` DTO.
- A ViewModel calls a repository implementation, `HttpClient` or a DAO.
- A repository returns DTOs or entities to its callers.
- An observed stream returns `Flow<Result<…>>`.
- A repository, use case or ViewModel catches an exception (only data source implementations do).
- A use case caches data or holds mutable state.
- Formatting code inside a composable or a domain model.
- Catching `Exception` in a ViewModel or use case.
- Feature A importing anything from feature B.
