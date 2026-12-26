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
- **`articles`** examples (`ArticleRepository`, `GetArticlesUseCase`, `ArticlesError`) come from the reference feature. A project builds its first feature from it, then deletes it; the examples stay valid as the shape to copy.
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
    /** The article list, page by page. Every caller gets the same pager, so a background refresh and the screen share one request. */
    fun pagedArticles(): Pager<Article, ArticlesError>

    /** Emits null while the article isn't cached (never loaded, or gone after a refresh). */
    fun observeArticle(id: Long): Flow<Article?>

    /** Loads article [id] from the server when it isn't cached or is older than the cache lifetime. */
    suspend fun refreshArticleIfStale(id: Long): EmptyResult<ArticlesError>
}
```

- **[Project] Observe** functions return `Flow<T>`, never `Flow<Result<…>>`. They read local storage, never fail, and emit right away. The data reaches the UI through these flows.
- **[Project] Commands** are `suspend` and return `Result<T, <Feature>Error>` (`EmptyResult` when there's no value). They report whether the command succeeded, not the data itself. A one-shot call (sign in, submit) is a `suspend` function, never a `Flow` that emits once.
- **[Project] A paged list** is one function, `paged<Items>(): Pager<Item, <Feature>Error>` (`core:common`): the observed pages and their commands together (**kmp-data-layer** [Paging](../kmp-data-layer/SKILL.md#paging)).
- **[Project]** Implementations (`<Noun>RepositoryImpl`) live in data (**kmp-data-layer**) and depend only on interfaces (data sources, stores, `Clock`).

---

## Use cases

- **[Project]** One class per business action: `<Verb><Noun>UseCase` exposing `operator fun invoke(...)`, annotated `@Factory`.
- **[Project] No base type** ([ADR 0010](../../../docs/adr/0010-use-cases-are-plain-classes.md)): no `UseCase<P, R>`, `SuspendUseCase`, `FlowUseCase` or `BaseUseCase`. `operator fun invoke` is the contract. The reasons:
  - a base type needs a family of four to six interfaces (sync, suspend, flow, with and without parameters) and a `Params` class for every use case, and it loses named and default arguments (`refresh(onlyIfStale = true)`);
  - the hook a base class would offer is not needed here: repositories already own dispatchers, the data layer maps errors, and use cases are never mocked (tests use fakes of the repository);
  - the uniform shape comes from `UseCaseTest` (Konsist) instead: in a domain module, `@Factory`, no supertype, exactly one public member (`operator fun invoke`), and no repository implementation or `.data.` import. Breaking one fails `check`.
  - If a real cross-cutting concern appears (timing every use case, for example), the fallback is one abstract class for that one concern, through a new ADR.
- **[Project] Add a use case when there is logic**: combining repositories, validation, filtering, business rules. A ViewModel may call a trivial pass-through use case (live: `ObserveArticleUseCase`), but it **never** calls a repository implementation directly.
- **[Architecture]** Use cases are stateless and never cache. Caching belongs in the repository.
- **[Project]** Use cases pass `Result` through and may add business errors (illustrative: `CommentsError.SubscriptionRequired`).
- **[Project]** Inputs with three or more fields are one `<Action>Params` data class in `model/param/` (illustrative: `SignInParams`), mapped to a request by data (`toRequest()`).

```kotlin
// articles — feature/articles/domain/.../usecase/GetArticlesUseCase.kt
/** The list to show, page by page: an article without a title is never listed. */
@Factory
class GetArticlesUseCase(private val repository: ArticleRepository) {
    operator fun invoke(): Pager<Article, ArticlesError> = repository.pagedArticles().filter { it.title.isNotBlank() }
}
```

---

## Language-specific logic

**[Project]** Logic that differs between Indonesian and English injects `CurrentLanguage` (`core:common/locale`, [ADR 0039](../../../docs/adr/0039-app-language.md)), in any layer. `language: StateFlow<AppLanguage>` is what the app shows now, also while it follows the phone.

```kotlin
// Illustrative.
// domain: one decision, made when the use case runs
@Factory
class GetInvoiceNoteUseCase(private val current: CurrentLanguage) {
    operator fun invoke(): InvoiceNote = when (current.language.value) {
        AppLanguage.INDONESIAN -> InvoiceNote.WITH_TAX_NUMBER
        AppLanguage.ENGLISH -> InvoiceNote.PLAIN
    }
}

// data: the server's text again whenever the language changes
override fun observeTerms(): Flow<Terms> = current.language.flatMapLatest { language -> dao.observeTerms(language.code) }.map { it.toDomain() }

// presentation: a part of the state that follows the language
collectIntoState(current.language) { copy(showsTaxNumber = it == AppLanguage.INDONESIAN) }
```

- **[Project]** Use an exhaustive `when` without `else`: a new language then stops the build at every place that has to decide.
- **[Project]** Never for a text, a date or a number. Those are `stringResource`, `LocaleFormat` and `MoneyFormat`, and the server gets `Accept-Language` by itself.
- **[Project]** Text from the server that is stored on the device keeps its language. Store the language's `code` with it, or load it again when `language` changes.
- **[Project]** Features never read the platform's locale (`Locale.current`, `java.util.Locale`): Konsist `PlacementTest` fails. Only the screen that lets the user choose injects `LanguageSetting` (`core:platform`).
- Tests pass `FakeCurrentLanguage(AppLanguage.INDONESIAN)` (`core:testing`) and set its `language` to change it.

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
| "An article is visible only when it has a title" | domain (use case or model; live: `GetArticlesUseCase`) |
| "Cache articles for 15 minutes" | data (repository) |
| "Show 'Updated 5 min ago'" | presentation (UI model mapper) |
| Retrying a failed request | data (`core:network` / repository) |
| Validating an email format | domain (`<Form>Validator`, **kmp-form-validation**) |
| Showing "Username is required" under the field | presentation (`FormState` + the default `ValidationError.toUiText()`) |
| Disabling a button while loading | presentation (UiState) |
| Turning HTTP 401 into `DataError.Network.UNAUTHORIZED` | data (`safeApiCall` in the remote data source) |
| Turning backend code `SUBSCRIPTION_REQUIRED` into `CommentsError.SubscriptionRequired` (illustrative) | data (repository) |
| Turning `UNAUTHORIZED` into "Please sign in again" | presentation (`toMessage()`) |
| A rule that differs per language | the layer that owns the rule, through `CurrentLanguage` ([Language-specific logic](#language-specific-logic)) |
| Choosing which screen to open next | presentation (UiEffect → Navigator) |

---

## Coming from another style

| Elsewhere | Here |
| --- | --- |
| `core:domain` / `core:data` modules for everything | Per-feature layers; shared `domain:<name>` / `data:<name>` only when a second feature needs the concept |
| `BaseUseCase<P, R>`, `UseCase<P, R>`, `Interactor` | A plain `@Factory` class with `operator fun invoke` |
| `Flow<Result<T>>`, `Resource<T>`, `NetworkBoundResource` | Observe `Flow<T>` from Room + a `suspend` command returning `Result` |
| A domain model annotated `@Serializable` or `@Entity` | Separate `XxxDto`, `XxxEntity` and domain `Xxx`, mapped in data |
| ViewModel → repository implementation | ViewModel → use case → repository interface |
| `try/catch` in a ViewModel, use case or repository | Only the data source implementation catches (**kmp-error-handling**) |
| `java.time`, `java.util.UUID` in shared code | `kotlin.time`, kotlinx-datetime, `kotlin.uuid.Uuid` |
| Feature A importing feature B | A shared `domain:<name>` / `data:<name>` module |

---

## Naming

| Thing | Pattern | Example |
| --- | --- | --- |
| Use case | `<Verb><Noun>UseCase` | `GetArticlesUseCase`, `RefreshArticleUseCase` |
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
- [ ] Any logic (combining, filtering, validation, rules) is in a `<Verb><Noun>UseCase`; ViewModels never touch a repository implementation ([Use cases](#use-cases)).
- [ ] DTO, entity, domain and UI models are separate, mapped by `to<Target>()` functions in `mapper/` ([Models](#models-three-types-two-mapping-points)).
- [ ] `<Feature>Error` has `Data(DataError)` plus a case per business failure; presentation maps it to `UiText` ([Errors across layers](#errors-across-layers)).
- [ ] No feature imports another; shared concepts live in `domain:` / `data:` modules ([Shared domain / data modules](#shared-domain--data-modules)).
- [ ] `./gradlew check` passes (`LayerTest`, `checkModuleDependencies`).
