---
name: kmp-clean-architecture
description: |
  Clean Architecture layer rules for this KMP (Android + iOS) project - the dependency rule (presentation → domain ← data), what each layer may contain and import (Konsist LayerTest, checkModuleDependencies), <Verb><Noun>UseCase with operator invoke, the three model types (DTO/Entity → domain → UI model) and where mapping happens, the observe (Flow<T>) vs command (suspend Result) repository contract, how errors cross layers (DataError → <Feature>Error → UiText), and when shared domain/data modules are justified. Use it when deciding which layer a class belongs in, designing a domain model, repository interface or use case, or reviewing an import across a layer boundary. Trigger on "clean architecture", "which layer", "domain layer", "use case", "Interactor", "BaseUseCase", "repository interface", "domain model", "dependency rule", "where does this logic go", "Flow<Result>", "Resource<T>", "NetworkBoundResource", "core:domain", "core:data", or "ViewModel calls repository".
---

# KMP Clean Architecture

This skill owns **the layer rules**: what each layer is for, what it may know about, and how data and errors move between layers. The layers live in `feature:<name>:{domain,data,presentation}` and, when two features share a business concept, in `domain:<name>` / `data:<name>`. All of it is `commonMain` and runs on Android and iOS.

> For the Gradle modules each layer lives in and the dependency matrix, see **kmp-module-structure**; for the patterns inside a layer, **kmp-data-layer**, **kmp-presentation-mvi** and **kmp-form-validation**; for `Result`, `DataError` and feature errors, **kmp-error-handling**; for wiring the layers together, **kmp-di-koin**; for the approved stack and the feature checklist, **kmp-project-conventions**.

Rules in this skill carry a level, so you know which ones are negotiable:

| Tag | Meaning |
|---|---|
| **[Architecture]** | General Clean Architecture practice: true in any codebase |
| **[KMP]** | What changes because shared code must run on Android **and** iOS |
| **[Project]** | A mandatory rule of this project, often enforced by the build (Konsist `LayerTest` / `CodingRulesTest` in `:architecture-test`, `checkModuleDependencies`), otherwise checked in review |

How to read its examples:
- **`articles`** examples (`ArticleRepository`, `ObserveArticleFeedUseCase`, `ArticlesError`) come from the reference feature. A project builds its first feature from it, then deletes it; the examples stay valid as the shape to copy.
- Every other name (`SignInParams`, `CommentsError.SubscriptionRequired`, an `auth` feature) is **illustrative**.

---

## Principles

- **[Architecture] Dependencies point inward.** Presentation and data depend on domain; domain depends on neither ([The dependency rule](#the-dependency-rule)).
- **[KMP] Domain is pure Kotlin.** No framework, storage, network, UI or `java.*` types ([Layer responsibilities](#layer-responsibilities)).
- **[Architecture] One model per layer, mapped at two points.** Data maps to domain, presentation maps domain to UI ([Models](#models-three-types-two-mapping-points)).
- **[Project] Observe → `Flow<T>`, command → `Result`** ([Repositories: observe vs command](#repositories-observe-vs-command)).
- **[Project] Errors stay typed until presentation** turns them into `UiText` ([Errors across layers](#errors-across-layers)).

---

## The dependency rule

```text
presentation ──▶ domain ◀── data
```

- **[Architecture] Domain** is the center. It knows nothing about the other two layers, frameworks, storage, the network or the UI.
- **[Architecture] Data** implements the interfaces domain declares (dependency inversion). It depends on domain, never on presentation.
- **[Architecture] Presentation** depends on domain only. It never sees DTOs, entities, `HttpClient` or DAOs.
- **[Project] `:composeApp`** is the only place that sees all three. It wires them together through DI and does nothing else.
- **[Project]** The module boundaries enforce this rule (`checkModuleDependencies`, **kmp-module-structure**). If you need an import that the rule forbids, the code is in the wrong layer.

---

## Layer responsibilities

| | Domain | Data | Presentation |
| --- | --- | --- | --- |
| **Owns** | business models, business rules, repository *interfaces*, use cases, `<Feature>Error` | repository *implementations*, remote and local data sources, DTOs, mappers, caching policy | ViewModels, UiState/UiEvent/UiEffect, UI models, composables, navigation entries, string resources |
| **May import** | Kotlin stdlib, coroutines/Flow, `kotlin.time`, kotlinx-datetime, `core:common`, `koin-annotations` | domain, `core:common`, `core:network`/`database`/`datastore`/`security`/`observability`, Ktor, Room, DataStore | domain, `core:common`, UI cores, Compose, Lifecycle ViewModel, Navigation 3 |
| **Must not import** | Ktor, Room, DataStore, Compose, `@Serializable`, Android/iOS APIs, `java.*`, Koin runtime (`get()`, `KoinComponent`) | Compose, any presentation type | DTOs, entities, `HttpClient`, DAOs, data modules |
| **Tested with** | pure unit tests + fakes | MockEngine, fake local sources, in-memory Room | Turbine on ViewModel state/effects, Compose UI tests |

What enforces the "must not import" row:

- **[Project]** Konsist `LayerTest.domain_importsNoFrameworkAndNoOtherLayer`: domain files import nothing from `android.`, `androidx.`, `io.ktor.`, `org.jetbrains.compose.`, `platform.` or `coil3.`, and nothing from a `.data.` / `.presentation.` package.
- **[Project]** `LayerTest.presentation_neverSeesData`: presentation imports nothing from a feature's or shared `data` package, or from `core:network` / `core:database` / `core:datastore`.
- **[Project]** `LayerTest.networkModels_areInternalToTheirDataModule`: every `…Request`, `…Response` and `…Dto` in a data module is `internal`.
- **[Project]** `checkModuleDependencies`: no module edge that breaks the matrix (so data can't reach presentation, and features can't reach each other).
- **[Project] Not enforced, checked in review:** `@Serializable` and the Koin runtime (`get()`, `KoinComponent`) in domain.
- **[KMP]** `java.*` doesn't compile in `commonMain` at all. Every need has a multiplatform replacement: `kotlin.time.Instant`/`Clock`/`Duration` and kotlinx-datetime instead of `java.time`, `kotlin.uuid.Uuid` instead of `java.util.UUID`, Kotlin collections and `kotlin.math` instead of `java.util`/`java.math` helpers. The same holds for every `commonMain` source set, in any layer.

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

- **[Project]** Mapping is done by `to<Target>()` extension functions in a `mapper/` package. **Data** maps `Dto → Entity → Domain`. **Presentation** maps `Domain → UiModel` and `Error → message`.
- **[Architecture]** Composables never format anything. ViewModels never see a DTO.
- **[Project]** Route keys and saved state carry IDs and primitives only, never domain models.
- **[Project]** IDs stay plain (`Long`, `String`) in domain models. A value class per ID (`ArticleId`) is adopted only when a function takes two IDs of different kinds, or a review finds one passed where another belongs: the Phase 25 review found neither (Phase 27 decision).
- **[Project]** Time comes from the injected `kotlin.time.Clock`; `Clock.System` appears only in `CoreCommonModule` (`CodingRulesTest.time_comesFromTheInjectedClock_neverClockSystem`).

---

## Repositories: observe vs command

**[Project]** Domain declares the repository interface. The contract is **offline-first**: the local database is the source of truth.

```kotlin
// articles — feature/articles/domain/.../repository/ArticleRepository.kt
/** Offline-first: observing reads the local cache and never fails; commands talk to the server and fill the cache. */
interface ArticleRepository {
    fun observeArticles(): Flow<List<Article>>

    /** Emits null while the article isn't cached (never loaded, or gone after a refresh). */
    fun observeArticle(id: Long): Flow<Article?>

    fun observeEndReached(): Flow<Boolean>

    /** Loads the first page again and replaces the cache. */
    suspend fun refresh(): EmptyResult<ArticlesError>

    /** [refresh], but only when the cache is empty or older than the repository's cache lifetime. */
    suspend fun refreshIfStale(): EmptyResult<ArticlesError>

    /** Appends the next page; does nothing once the end is reached. */
    suspend fun loadNextPage(): EmptyResult<ArticlesError>
}
```

- **[Project] Observe** functions return `Flow<T>`, never `Flow<Result<…>>`. They read local storage, never fail, and emit right away. The data reaches the UI through these flows.
- **[Project] Commands** are `suspend` and return `Result<T, <Feature>Error>` (`EmptyResult` when there's no value). They report whether the command succeeded, not the data itself. A one-shot call (sign in, submit) is a `suspend` function, never a `Flow` that emits once.
- **[Project]** Implementations (`<Noun>RepositoryImpl`) live in data (**kmp-data-layer**) and depend only on interfaces (data sources, stores, `Clock`).

---

## Use cases

- **[Project]** One class per business action: `<Verb><Noun>UseCase` exposing `operator fun invoke(...)`, annotated `@Factory`.
- **[Project] No base type** ([ADR 0010](../../../docs/adr/0010-use-cases-are-plain-classes.md)): no `UseCase<P, R>`, `SuspendUseCase`, `FlowUseCase` or `BaseUseCase`. `operator fun invoke` is the contract. The reasons:
  - a base type needs a family of four to six interfaces (sync, suspend, flow, with and without parameters) and a `Params` class for every use case, and it loses named and default arguments (an illustrative `invoke(onlyIfStale = true)` would need a `Params` class);
  - the hook a base class would offer is not needed here: repositories already own dispatchers, the data layer maps errors, and use cases are never mocked (tests use fakes of the repository);
  - the uniform shape comes from `UseCaseTest` (Konsist) instead: in a domain module, `@Factory`, no supertype, exactly one public member (`operator fun invoke`), and no repository implementation or `.data.` import. Breaking one fails `check`.
  - If a real cross-cutting concern appears (timing every use case, for example), the fallback is one abstract class for that one concern, through a new ADR.
- **[Project] A use case only for logic** ([ADR 0024](../../../docs/adr/0024-use-cases-only-for-logic.md)): combining or filtering what it reads, validating before it writes, a branch, more than one repository. A call with nothing to add goes from the ViewModel straight to the repository **interface** in domain (live: `ArticleListViewModel` observes `ObserveArticleFeedUseCase`, which filters, and refreshes through `ArticleRepository`). It **never** reaches a repository implementation: presentation can't depend on data. `UseCaseTest.aUseCase_hasLogic_insteadOfOnlyForwardingToARepository` fails for a use case whose `invoke` only forwards its parameters to one dependency; when a use case loses its logic, delete it and move its callers to the repository.
- **[Architecture]** Use cases are stateless and never cache. Caching belongs in the repository.
- **[Project]** Use cases pass `Result` through and may add business errors (illustrative: `CommentsError.SubscriptionRequired`).
- **[Project]** Inputs with three or more fields are one `<Action>Params` data class in `model/param/` (illustrative: `SignInParams`), mapped to a request by data (`toRequest()`).

```kotlin
// articles — feature/articles/domain/.../usecase/ObserveArticleFeedUseCase.kt
/** The list to show: an article without a title is never listed. */
@Factory
class ObserveArticleFeedUseCase(private val repository: ArticleRepository) {
    operator fun invoke(): Flow<ArticleFeed> = combine(repository.observeArticles(), repository.observeEndReached()) { articles, endReached ->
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

- **[Project]** Exceptions never leave the data **source**: its implementation is the only place that catches. `CancellationException` is always rethrown.
- **[Project]** Each feature has `sealed interface <Feature>Error : Error`, with one case per business failure plus `Data(DataError)` for technical ones (live: `ArticlesError` has only `Data`, because its public API has no business codes). Backend error codes the feature reacts to (`DataError.Api.code`) become business cases in the repository.
- **[Architecture]** Presentation maps errors to `UiText`. Users never see raw exception messages.
- The types and helpers are defined in **kmp-error-handling**.

---

## Shared domain / data modules

**[Project]** Code starts inside a feature. It moves to `:domain:<name>` (and `:data:<name>`) only when **a second feature needs the same business concept**, for example the current user or a session. Shared modules follow the same rules (`LayerTest` checks them too): domain is pure, data implements it. Never solve sharing by letting one feature depend on another.

---

## Which layer does this go in?

| Code | Layer |
| --- | --- |
| "An article is visible only when it has a title" | domain (use case or model; live: `ObserveArticleFeedUseCase`) |
| "Cache articles for 15 minutes" | data (repository) |
| "Show 'Updated 5 min ago'" | presentation (UI model mapper) |
| Retrying a failed request | data (`core:network` / repository) |
| Validating an email format | domain (`<Form>Validator`, **kmp-form-validation**) |
| Showing "Username is required" under the field | presentation (`FormState` + the default `ValidationError.toUiText()`) |
| Disabling a button while loading | presentation (UiState) |
| Turning HTTP 401 into `DataError.Network.UNAUTHORIZED` | data (`safeApiCall` in the remote data source) |
| Turning backend code `SUBSCRIPTION_REQUIRED` into `CommentsError.SubscriptionRequired` (illustrative) | data (repository) |
| Turning `UNAUTHORIZED` into "Please sign in again" | presentation (`toMessage()`) |
| Choosing which screen to open next | presentation (UiEffect → Navigator) |

---

## Coming from another style

| Elsewhere | Here |
| --- | --- |
| `core:domain` / `core:data` modules for everything | Per-feature layers; shared `domain:<name>` / `data:<name>` only when a second feature needs the concept |
| `BaseUseCase<P, R>`, `UseCase<P, R>`, `Interactor` | A plain `@Factory` class with `operator fun invoke` |
| `Flow<Result<T>>`, `Resource<T>`, `NetworkBoundResource` | Observe `Flow<T>` from Room + a `suspend` command returning `Result` |
| A domain model annotated `@Serializable` or `@Entity` | Separate `XxxDto`, `XxxEntity` and domain `Xxx`, mapped in data |
| ViewModel → repository implementation | ViewModel → use case (logic) or repository interface (no logic) |
| A use case that only forwards to the repository | The repository interface, injected where it's needed (ADR 0024) |
| `try/catch` in a ViewModel, use case or repository | Only the data source implementation catches (**kmp-error-handling**) |
| `java.time`, `java.util.UUID` in shared code | `kotlin.time`, kotlinx-datetime, `kotlin.uuid.Uuid` |
| Feature A importing feature B | A shared `domain:<name>` / `data:<name>` module |

---

## Naming

| Thing | Pattern | Example |
| --- | --- | --- |
| Use case | `<Verb><Noun>UseCase` | `ObserveArticleFeedUseCase`, `CreateProfileUseCase` |
| Use case input | `<Action>Params` in `model/param/` | `SignInParams` (illustrative) |
| Repository | `<Noun>Repository` (domain) / `<Noun>RepositoryImpl` (data) | `ArticleRepository` |
| Feature error | `<Feature>Error`, a sealed interface with `Data(DataError)` | `ArticlesError` |
| Models | `XxxDto` / `XxxEntity` / `Xxx` / `XxxUiModel` | `ArticleDto`, `ArticleEntity`, `Article` |
| Mapper | `to<Target>()` in a `mapper/` package | `toDomain()`, `toUiModel()` |

---

## Anti-patterns

| Don't | Do instead | Why |
| --- | --- | --- |
| A repository that returns DTOs or entities | Return domain models ([Models](#models-three-types-two-mapping-points)) | Storage and API formats stay changeable |
| A use case that caches data or holds mutable state | Cache in the repository ([Use cases](#use-cases)) | Use cases are `@Factory` and stateless |
| Formatting in a composable or a domain model | Format in the UI-model mapper ([Models](#models-three-types-two-mapping-points)) | Testable, and the domain stays free of display concerns |

---

## Checklist: a new feature's layers

- [ ] Domain imports no framework, storage, network, UI or `java.*` type ([Layer responsibilities](#layer-responsibilities)).
- [ ] The repository interface is in domain; `<Noun>RepositoryImpl` is in data and depends only on interfaces ([Repositories: observe vs command](#repositories-observe-vs-command)).
- [ ] Observe functions return `Flow<T>`; commands are `suspend` and return `Result` / `EmptyResult` with the feature's error.
- [ ] Any logic (combining, filtering, validation, rules) is in a `<Verb><Noun>UseCase`, and no use case only forwards a call; ViewModels reach the repository interface, never an implementation ([Use cases](#use-cases)).
- [ ] DTO, entity, domain and UI models are separate, mapped by `to<Target>()` functions in `mapper/` ([Models](#models-three-types-two-mapping-points)).
- [ ] `<Feature>Error` has `Data(DataError)` plus a case per business failure; presentation maps it to `UiText` ([Errors across layers](#errors-across-layers)).
- [ ] No feature imports another; shared concepts live in `domain:` / `data:` modules ([Shared domain / data modules](#shared-domain--data-modules)).
- [ ] `./gradlew check` passes (`LayerTest`, `checkModuleDependencies`).
