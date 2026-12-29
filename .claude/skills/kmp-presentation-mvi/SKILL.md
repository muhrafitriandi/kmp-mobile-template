---
name: kmp-presentation-mvi
description: |
  MVI presentation layer for this KMP (Android + iOS) project - a per-screen Contract (UiState, UiEvent, UiEffect), ViewModels extending MviViewModel (state, onEvent, at-most-once effects through a Channel), the stateful Entry / stateless Screen split, ObserveEffects, navigation through effects, UI models, UiText and toMessage(), LoadState with StatefulContent and PagedLazyColumn, UserMessageController, the blocking overlay, previews, SavedStateHandle for process death, and porting other MVI styles to this project's names. Use it when creating or reviewing a ViewModel or a screen, its state, events or effects, mapping domain data or errors for display, or choosing between state and an effect. Trigger on "add a ViewModel", "create a screen", "MVI", "UiState", "UiEvent", "UiEffect", "onEvent", "onAction", "MviViewModel", "Entry composable", "ObserveEffects", "UI model", "toMessage", "UiText", "LoadState", "StatefulContent", "loading state", "snackbar", "UserMessageController", or "SavedStateHandle".
---

# KMP Presentation Layer (MVI)

Everything here lives in `commonMain` of `feature:<name>:presentation`. Layer boundaries are defined in `kmp-clean-architecture`: presentation sees domain only. The libraries come from `kmp-project-conventions` [Approved stack](../kmp-project-conventions/SKILL.md#7-approved-stack) and are added by the `cmp.feature` plugin. Lifecycle, ViewModel and SavedState must be the **JetBrains KMP artifacts**, never Android-only `androidx.lifecycle:*-compose`.

> For screen structure (stability, side effects, lazy lists), see **kmp-compose-architecture**; for components and `LoadingOverlay`, **kmp-compose-components**; for forms, **kmp-form-validation**; for routes and the `Navigator`, **kmp-navigation**; for `koinViewModel` and parameters, **kmp-di-koin**; for how effects travel, **kotlin-flows** [Channel](../kotlin-flows/SKILL.md#channel-for-one-off-effects-this-projects-effect-pipe); for tests, **kmp-unit-testing** (ViewModels) and **kmp-ui-testing** (Screens).

Rules in this skill carry a level, so you know which ones are negotiable:

| Tag | Meaning |
|---|---|
| **[MVI]** | General unidirectional-data-flow practice: true in any MVI codebase |
| **[KMP]** | What changes because the code must run on Android **and** iOS |
| **[Project]** | A mandatory rule of this project, often enforced by the build (Konsist in `:architecture-test`, the module dependency rules) |

How to read its examples:
- **`(live code)`** marks code in `core:presentation` (`MviViewModel`, `ObserveEffects`, `UiText`, `DataError.toMessage()`), which every project keeps.
- **`articles`** examples (`ArticleListViewModel`, `ArticleListUiState`, `ArticleUiModel`, the mappers) come from the reference feature. A project builds its first feature from it, then deletes it; the examples stay valid as the shape to copy. The pattern holds for every feature; the names are the reference feature's.
- Every other name (`EditProfileViewModel`, sign-in, delete confirmation, `SubscriptionRequired`, …) is **illustrative**.

Versions in use when this skill was last checked: JetBrains Lifecycle 2.11.0, Koin 4.2.2, Compose Multiplatform 1.12.2. Your project's `gradle/libs.versions.toml` is authoritative; never trust a version number from this text.

| API | Artifact (`commonMain`) | Added by |
| --- | --- | --- |
| `ViewModel`, `viewModelScope` | `org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-compose` (brings `lifecycle-viewmodel`) | `cmp.feature` |
| `collectAsStateWithLifecycle`, `LocalLifecycleOwner`, `repeatOnLifecycle` | `org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose` | `cmp.feature` |
| `SavedStateHandle` | `org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-savedstate` | `cmp.feature` |
| `koinViewModel()` | `io.insert-koin:koin-compose-viewmodel` (import `org.koin.compose.viewmodel.koinViewModel`; `kmp-di-koin`) | `cmp.feature` |
| `MviViewModel`, `ObserveEffects`, `UiText`, `DataError.toMessage()` | `core:presentation` | `cmp.feature` |
| A ViewModel store per back-stack entry | `org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-navigation3` | `core:navigation` (`NavigationHost`, `kmp-navigation`); features never add it |

**[KMP]** The Kotlin imports stay `androidx.lifecycle.*`; only the Maven coordinates are JetBrains'. Adding an `androidx.lifecycle:*` coordinate to `commonMain` breaks the iOS build.

`core:presentation` also holds `FormSchema` / `FormState` (`form/`, **kmp-form-validation**) and `DeviceConfiguration` / `currentDeviceConfiguration()` (`util/`, **compose-adaptive-layouts**).

---

## Principles

- **[MVI] One immutable state, events in, one-off effects out** ([Contract](#contract)).
- **[Project] Every decision is in the ViewModel,** including navigation; the ViewModel depends on use cases only and never catches ([ViewModel](#viewmodel)).
- **[Project] The Entry holds the ViewModel and the `Navigator`; the Screen is `(state, onEvent)`,** stateless and previewable ([Entry and Screen](#entry-stateful-and-screen-stateless)).
- **[Project] Text travels as `UiText`** and is resolved in the UI, never in the ViewModel ([UiText](#uitext-corepresentation)).

---

## Four files per screen

Each screen gets its own package containing:

| File | Responsibility |
| --- | --- |
| `<Screen>Contract.kt` | `internal`: `data class <Screen>UiState`, `sealed interface <Screen>UiEvent`, `sealed interface <Screen>UiEffect` |
| `<Screen>ViewModel.kt` | `internal`, `@KoinViewModel`, extends `MviViewModel`, depends on **use cases only** (plus app services such as `UserMessageController`, and its `<Form>Form`) |
| `<Screen>Entry.kt` | `internal`; the only composable that knows about the ViewModel and the `Navigator`; collects state and effects |
| `<Screen>Screen.kt` | `internal`; stateless: `(state, onEvent)` in, UI out; previewable and UI-testable. Its previews are at the bottom of the same file |
| `<Screen>List.kt` or another sibling (only when the screen file outgrows Detekt's function limit) | `internal` composables the screen draws in more than one place; live: `list/ArticleList.kt` (the feed and the search results) |
| `<Form>Form.kt` (screens with a form only) | the `<Form>Field` enum and the `<Form>Form` (its `FormSchema` and `Field` handles), **kmp-form-validation**; live: `create/RegistrationForm.kt` |

Everything in a feature's `presentation` module is `internal` but its Koin `@Module` class, `<feature>Entries` and `<feature>DeepLinks` (Konsist: `PublicApiTest.features_areInternalByDefault`, [ADR 0018](../../../docs/adr/0018-public-api-surface.md)).

A feature's `presentation` module also has `model/` (UI models), `mapper/` (`toUiModel()`, `toMessage()`), `navigation/` (`<feature>Entries`, **kmp-navigation**) and `di/` (its Koin module, **kmp-di-koin**). Live: `feature/articles/presentation/{list,detail,model,mapper,navigation,di}`; a screen with a form: `feature/registration/presentation/create/`.

---

## Contract

```kotlin
// feature/articles — list/ArticleListContract.kt (live code)
internal data class ArticleListUiState(
    /** The feed: the main content, stored page by page. */
    val articles: PagingState<ArticleUiModel> = PagingState(),
    /** The top bar's overflow menu (Settings, the samples) is open. */
    val menuOpen: Boolean = false,
    /** The search bar: while something is typed, its results replace the feed. */
    val search: SearchState<ArticleUiModel> = SearchState(),
)

internal sealed interface ArticleListUiEvent {
    data object Refresh : ArticleListUiEvent

    data object LoadMore : ArticleListUiEvent

    data class ArticleClicked(val id: Long) : ArticleListUiEvent

    data class MenuItemClicked(val item: ArticleListMenuItem) : ArticleListUiEvent
}

internal sealed interface ArticleListUiEffect {
    data class OpenArticle(val id: Long) : ArticleListUiEffect

    data class OpenMenuItem(val item: ArticleListMenuItem) : ArticleListUiEffect
}
```

- **[MVI] State** is immutable and complete, with defaults for every field. Derived values are computed properties (`hasMore`), never stored, so they can't go stale.
- **[Project] A screen whose content loads holds it as a `LoadState<T>`** (`core:presentation`, [ADR 0011](../../../docs/adr/0011-screen-state-load-state-plus-flags.md)): `Loading`, `Content(value)`, `Empty` or `Error(message)`. **Secondary work is a flag next to it** (`isRefreshing`, `isLoadingMore`, `isSubmitting`): a refresh over a list keeps `Content`, and its failure is a [user message](#user-messages), never `LoadState.Error`. See [Loading](#loading).
- **[Project]** When the transitions of the main state need more than one line, they are small `internal` reducers next to the state (`withFeed`, `refreshing` above), so the ViewModel reads as "what happens", and the reducers are plain functions.
- **[MVI] Events** describe what the user wants (`Refresh`), not what the UI did (`ButtonTapped`).
- **[MVI] Effects** are only for things that happen once and belong to this screen: navigating, a platform action. Anything that can be *rendered* belongs in state: dialogs, errors, loading. A snackbar is not an effect: it goes to the app's `UserMessageController` ([User messages](#user-messages)). If a screen has no effects, the effect type is `Nothing` (no extra code: `MviViewModel`'s channel stays empty and the Entry needs no `ObserveEffects`).

### When to use an effect, and when not

| Use an effect | Use state instead |
| --- | --- |
| Navigating after an async result (sign-in succeeded → `SignedIn` effect → `navigator.replaceAll(...)` in the `Entry`) | A dialog or bottom sheet: `val deleteConfirmation: ArticleUiModel?` in state; closing it is an event |
| (none: a snackbar goes to `UserMessageController`, [User messages](#user-messages)) | A full-screen error when nothing is cached (`LoadState.Error`) |
| A platform action that needs the screen (copy to clipboard, move focus). Handing the user to another app (open a URL, share) is a call on the injected `ExternalActions` instead (live: `ArticleDetailViewModel`, **kmp-compose-architecture** [Platform actions](../kmp-compose-architecture/SKILL.md#platform-actions)) | Anything the screen can derive from state (`hasMore`, `canSubmit`, a disabled button) |
| Navigating on a plain click (see below) | A message that must still be visible after rotation or returning to the screen |
| Moving focus to the field to fix after a blocked submit (live: `CreateProfileUiEffect.Focus(field)`, **kmp-form-validation**) | A field's error: it is in `FormState`, shown by the field |

**[Project] Every navigation goes through the ViewModel**, even a plain click that needs no result (`ArticleClicked` → `OpenArticle`, `Back` → `NavigateBack`). Other MVI setups let the `Screen` call a navigation lambda directly. Here the `Screen` never receives navigation callbacks: only the `Entry` holds the `Navigator`, the `Screen` stays `(state, onEvent)` and previewable, and the decision (open the article, or ignore the click while a delete is pending) stays in one place a unit test can read (`kmp-unit-testing` [Testing effects](../kmp-unit-testing/SKILL.md#testing-effects)). An effect is never used to *store* something: if the UI needs it after the effect is consumed, it is state.

---

## ViewModel

`MviViewModel` (`core:presentation`) owns the `StateFlow<UiState>`, the `onEvent` entry point and the effect channel. Its public surface, as a sketch (the live effect code is in **kotlin-flows** [Channel](../kotlin-flows/SKILL.md#channel-for-one-off-effects-this-projects-effect-pipe)):

```kotlin
// Sketch of core/presentation — mvi/MviViewModel.kt (signatures only)
abstract class MviViewModel<S, E, F>(initialState: S) : ViewModel() {
    val state: StateFlow<S>                          // MutableStateFlow behind it
    val effects: Flow<F>                             // Channel(BUFFERED).receiveAsFlow()
    abstract fun onEvent(event: E)
    protected fun updateState(reduce: S.() -> S)     // MutableStateFlow.update: atomic read-modify-write
    protected fun <T> collectIntoState(flow: Flow<T>, reduce: S.(T) -> S): Observation  // observed data into state, while the ViewModel lives
    protected fun sendEffect(effect: F)              // viewModelScope.launch { channel.send(effect) }
    protected fun launchSingle(key: Any, block: suspend CoroutineScope.() -> Unit): Job?  // ignored while `key` runs
    protected fun launchSingle(key: Any, busy: S.(Boolean) -> S, block: suspend CoroutineScope.() -> Unit): Job?  // + a busy flag, reset in finally
    protected fun <E : Error> launchRefresh(key: Any, observation: Observation, busy: S.(Boolean) -> S, refresh: suspend () -> EmptyResult<E>, onFailure: (E) -> Unit): Job?  // Offline-first lists
    protected fun launchLatest(key: Any, block: suspend CoroutineScope.() -> Unit): Job   // cancels the running `key`
    protected fun isRunning(key: Any): Boolean
    protected fun <T> saveInHandle(handle: SavedStateHandle, key: String, field: (S) -> T, restore: S.(T) -> S)  // Process death
}
```

- **[Project]** Effects go through a `Channel`, not a `SharedFlow`: an effect sent while nobody collects (rotation, screen in the background) waits in the buffer, and each effect is delivered **at most once**, to one collector. It is not "never lost": pending sends die with `viewModelScope`, and an effect received just as the collector is cancelled is gone (`kotlin-flows` [Channel](../kotlin-flows/SKILL.md#channel-for-one-off-effects-this-projects-effect-pipe)). Don't use effects for anything that must survive that; make it state.
- **[MVI]** Never expose a `MutableStateFlow` or write `_state.value = …`; `updateState { copy(…) }` is the only way to change state. A ViewModel has no public `var` and no public mutable holder (`MutableList`, `Channel`, `mutableStateOf`) either (Konsist: `BugRulesTest.viewModels_neverExposeMutableState`).

```kotlin
// feature/articles — list/ArticleListViewModel.kt (live code)
@KoinViewModel
internal class ArticleListViewModel(
    getArticles: GetArticlesUseCase,
    // … searchArticles: see Search
    messages: UserMessageController,
) : MviViewModel<ArticleListUiState, ArticleListUiEvent, ArticleListUiEffect>(ArticleListUiState()) {
    private val articles = bindPager(
        pager = getArticles().map { it.toUiModel() },
        toMessage = { it.toMessage() },
        onRefreshFailed = messages::post,
    ) { copy(articles = it) }

    override fun onEvent(event: ArticleListUiEvent) = when (event) {
        ArticleListUiEvent.ScreenStarted -> articles.refreshIfStale()
        ArticleListUiEvent.Refresh -> articles.refresh()
        ArticleListUiEvent.LoadMore -> articles.loadMore()
        is ArticleListUiEvent.ArticleClicked -> sendEffect(ArticleListUiEffect.OpenArticle(event.id))
        ArticleListUiEvent.MenuClicked -> updateState { copy(menuOpen = true) }
        ArticleListUiEvent.MenuDismissed -> updateState { copy(menuOpen = false) }
        is ArticleListUiEvent.MenuItemClicked -> {
            updateState { copy(menuOpen = false) }
            sendEffect(ArticleListUiEffect.OpenMenuItem(event.item))
        }
    }
}
```

Rules:
- **[Project]** ViewModels extend `MviViewModel` and are named `<Screen>ViewModel` (Konsist: `NamingTest.viewModels_extendMviViewModel_andSayViewModel`).
- **[Project]** ViewModels depend on **use cases**, never on repositories, data sources, `HttpClient` or DAOs. The presentation layer can't even import the data layer (Konsist: `LayerTest.presentation_neverSeesData`). A ViewModel with route arguments takes them as `@InjectedParam` (live: `ArticleDetailViewModel(@InjectedParam private val articleId: Long, observeArticle: ObserveArticleUseCase, …)`, created with `koinViewModel { parametersOf(route.articleId) }`).
- **[Project]** Many entries that only open something (a menu, a settings list) are one enum with one event and one effect (`ArticleListMenuItem`), not an event per entry: `onEvent` stays short, and a new entry is one enum value with its label, icon and route.
- **[Project]** Never catch `Exception` in a ViewModel, and never use `runCatching` (Konsist: `CodingRulesTest`). Errors arrive as `Result.Failure` and are handled with `onFailure` / `fold` (`kmp-error-handling`).
- **[Project] Threads:** `viewModelScope` runs on `Dispatchers.Main.immediate`. Use cases and repositories move work to the injected `AppDispatchers` themselves. ViewModels never reference `Dispatchers.*` and never take a `CoroutineDispatcher` (Konsist: `CodingRulesTest.dispatchers_areInjected_neverReferencedDirectly`); tests run in `runViewModelTest`, which replaces Main (`kmp-unit-testing`).
- **[Project]** Ignore events that make no sense now. A second `Refresh` while one runs, or a `LoadMore` while one runs, is handled by `launchSingle` ([Duplicate and concurrent events](#duplicate-and-concurrent-events)); a condition on the *content* (`hasMore`: nothing listed, end reached) is a derived state property the ViewModel checks first. Never guard with a busy flag (`if (state.value.isRefreshing) return`): two events in one frame both pass it (Konsist: `CodingRulesTest.viewModels_guardWithLaunchSingle_neverWithABusyFlag`).
- **[Project]** Observing flows: `collectIntoState(flow) { value -> copy(…) }` in `init` (or a property initializer, when a refresh waits for it: [Offline-first lists](#offline-first-lists)), never a hand-written `onEach { updateState }.launchIn(viewModelScope)` (Konsist: `ScreenStateTest.viewModels_collectIntoState_neverLaunchIn`). Collection stops when the ViewModel is cleared (`kotlin-flows` [In ViewModels](../kotlin-flows/SKILL.md#in-viewmodels-this-projects-default-is-collectintostate)). For a `LoadState` of data that is only observed, map the flow first: `collectIntoState(observeX().map { it?.toUiModel() }.asLoadState()) { copy(x = it) }`; data that is also refreshed from the network uses the reducers of [Offline-first lists](#offline-first-lists) and [Offline-first items](#offline-first-items).
- The ViewModel never resolves text: it puts `UiText` in state or effects ([UiText](#uitext-corepresentation)).

### Duplicate and concurrent events

**[Project]** A double tap, a pull-to-refresh during a refresh or two events in one frame must run the work **once**. The guard is the job, not a flag in the state: `state.value.isRefreshing` is set only after the first event has been handled, so two events in the same frame both pass it.

| Work | Helper | Second event while it runs |
| --- | --- | --- |
| Submit, refresh, retry, delete | `launchSingle(key) { … }` | ignored |
| Refresh and load more of a paged list | `bindPager` ([Paged lists](#paged-lists)) | ignored |
| A server search as the user types | `PagedSearch` ([Search](#search)) | waits for typing to pause, cancels the running search |
| Filter input, a setting tapped again, anything where a newer value makes older work useless (live: `SettingsHomeViewModel.save`, one key per setting) | `launchLatest(key) { … }` | cancels the running job, then starts |
| Navigation (`ArticleClicked` → `OpenArticle`) | none: the navigator ignores a second push within its window (`kmp-navigation`) | |

- **[Project]** `key` is a constant per action: a private `enum class Work { REFRESH, SUBMIT }` or an `object`. Different keys run side by side; use `isRunning(key)` when one action must not start while another runs (a delete during a refresh).
- **[Project]** Busy flags (`isRefreshing`, `isSubmitting`) stay in `UiState` only to **show** progress. Set them with `launchSingle(key, busy = { copy(isSubmitting = it) }) { … }`: it sets the flag before the work and clears it after, also on failure or cancellation, so a cancelled job doesn't leave a spinner. Never write the `try/finally` by hand (Konsist: `ScreenStateTest.viewModels_setBusyFlagsWithLaunchSingle_neverATryFinally`).
- **[Project]** A submit button is `enabled = !state.isSubmitting` **and** its event goes through `launchSingle`: the disabled button is only visible one frame later, too late for two taps in one frame.

---

## Entry (stateful) and Screen (stateless)

```kotlin
// feature/articles — list/ArticleListEntry.kt (live code)
@Composable
internal fun ArticleListEntry(navigator: Navigator) {
    val viewModel = koinViewModel<ArticleListViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            // In place: on a wide window another article replaces the open one beside the list, so Back closes it.
            is ArticleListUiEffect.OpenArticle -> navigator.goToInPlace(ArticlesRoute.Detail(effect.id))

            is ArticleListUiEffect.OpenMenuItem -> navigator.goTo(effect.item.route())
        }
    }

    ArticleListScreen(state = state, onEvent = viewModel::onEvent)
}

// list/ArticleListScreen.kt (live code, abridged: the body and the other previews)
@Composable
internal fun ArticleListScreen(state: ArticleListUiState, onEvent: (ArticleListUiEvent) -> Unit) {
    // …
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ArticleListLoadingPreview() {
    ArticleListScreen(ArticleListUiState(articles = PagingState(isRefreshing = true)), onEvent = {})
}
```

- The Screen body uses design-system components only; it never sees a ViewModel or the `Navigator`.
- `ArticleListScreen.kt` has one `@Preview` per meaningful state: content, loading, empty, error, end of the feed and a failed page.
- **[Project]** A `UiState` never declares `isLoading`, `loading`, `error`, `errorMessage`, `isError` or `isEmpty`: the main content's states are one `LoadState`, and secondary work has its own flag (`isRefreshing`, `isLoadingMore`) next to it (Konsist: `ScreenStateTest.uiStates_holdTheirContentInALoadState_neverAHandRolledLoadingOrErrorFlag`).

- **[Project]** `ObserveEffects` (`core:presentation`, live code) collects effects while the screen is at least `STARTED` (`repeatOnLifecycle`), on `Dispatchers.Main.immediate`, with the latest handler (`rememberUpdatedState`). Effects sent while the screen is stopped or rotating wait in the ViewModel's channel and arrive when it is started again. `Main.immediate` narrows, but does not close, the window in which a lifecycle stop can cancel the handler right after the effect was received (`kotlin-flows` [ObserveEffects](../kotlin-flows/SKILL.md#effects-observeeffects-a-project-api)). `ObserveEffects.kt` is one of the two files allowed to name `Dispatchers` (the Konsist rule's exception).
- **[Project]** `collectAsStateWithLifecycle` (JetBrains `lifecycle-runtime-compose`), not `collectAsState`, in the Entry: collection pauses while the screen isn't visible.
- The Entry handles each effect by kind: navigation through the `Navigator` (**kmp-navigation**), platform actions that need the screen through Compose locals (`LocalClipboard`, `LocalFocusManager`). It owns no `SnackbarHostState`: messages go through the app's `UserMessageController` ([User messages](#user-messages)).
- **[Project]** Previews use `@PreviewWrapper(AppPreviewWrapper::class)` (fixed colors), one per state the screen can be in, built from hand-written `UiState`s. The same states are what the Screen's UI tests render (**kmp-ui-testing** [Stateless screen](../kmp-ui-testing/SKILL.md#stateless-screen-one-test-per-meaningful-state)).
- **[KMP]** Previews live in `commonMain`, `private`, next to the Screen, with `import androidx.compose.ui.tooling.preview.Preview` (as the live `ArticleListScreen.kt` does). `cmp.library` adds `compose-ui-tooling-preview` to `commonMain` and `ui-tooling` to the Android runtime classpath only, so Android Studio renders them and iOS ships nothing extra (`kmp-build-logic`).
- **[Project]** Kover excludes `@Composable`, `@Preview` and Koin `@Module` code, so Entries and Screens don't count toward the coverage floor: the ViewModel and mapper host tests carry it, and Screens are checked by device UI tests. One more reason to keep every decision in the ViewModel, not in a composable.
- **[Project]** Entry and Screen are `internal`: the feature exposes only its `<feature>Entries` function.
- Screen-level structure (stability, side effects, lazy lists) → `kmp-compose-architecture`. Individual components → `kmp-compose-components`.

---

## UI models and messages

```kotlin
// feature/articles — model/ArticleUiModel.kt (live code)
/** An article as the screens show it. [publishedOn] is the reader's calendar day, null when it isn't known. */
@Immutable
internal data class ArticleUiModel(
    val id: Long,
    val title: String,
    val summary: String,
    val imageUrl: String?,
    val siteName: String,
    val publishedOn: LocalDate?,
    val url: String,
)

// mapper/ArticleUiMapper.kt (live code)
/** The publish date is the day in [timeZone] (the device's by default), so "today" matches the reader's calendar. */
internal fun Article.toUiModel(timeZone: TimeZone = TimeZone.currentSystemDefault()) = ArticleUiModel(
    id = id,
    title = title,
    summary = summary,
    imageUrl = imageUrl,
    siteName = siteName,
    publishedOn = publishedAt?.toLocalDateTime(timeZone)?.date,
    url = url,
)

// mapper/ArticlesErrorMapper.kt (live code: articles has only technical errors)
internal fun ArticlesError.toMessage(): UiText = when (this) {
    is ArticlesError.Data -> error.toMessage()
}
```

```kotlin
// Illustrative: a feature with a business error adds a branch with its own string
internal fun CommentsError.toMessage(): UiText = when (this) {
    is CommentsError.Data -> error.toMessage()
    CommentsError.SubscriptionRequired -> UiText.Resource(Res.string.comments_error_subscription)
}
```

- `publishedOn` is the day in the reader's time zone; `sourceAndDate()` writes it in the reader's language ("Dec 3, 2026", "3 Des 2026"). `ArticlesError.Data` delegates to the shared `DataError` mapping in `core:presentation`.

- **[Project]** UI models are named `<Model>UiModel`, live in `model/`, are `@Immutable` (stable for Compose, **kmp-compose-architecture**), and are prepared for display in `mapper/`, never inside composables; only what depends on the user's language is written where it is drawn (next points).
- **[KMP]** Write user-visible dates and decimals with `LocaleFormat` (`core:designsystem`, `format/`): `date(date, display)` (a `LocalDate`, or an `Instant` in a `timeZone`) and `decimal(value, fractionDigits)` call the platform formatter (java.time / java.text, Foundation), because kotlinx-datetime has no localized month names and `"$a.$b"` hardcodes the separator. Money stays with `MoneyFormat`. A mapper takes the `TimeZone` as a parameter with the device's as default, so a test can pin it.
- **[Project] Pick a date's format from `DateDisplay`** (ADR 0034), first that fits: a `Style` (`SHORT`, `MEDIUM` by default, `LONG`, `FULL`), a `Skeleton("yMMM")` (the parts; the locale picks their order), a `Pattern("dd MMM yyyy")` (exactly this order in every language, only for a prescribed format). An app's own formats are constants in one object. `YYYY` and other letters the platforms read differently are refused.
- **[Project] Dates and numbers are written where they are drawn, never in a mapper** ([ADR 0039](../../../docs/adr/0039-app-language.md)): a ViewModel lives on when the user changes the app's language, and its text would stay in the old one. The UI model carries the `LocalDate`, `Instant` or number, and the composable calls `LocaleFormat`, or passes it to a `UiText` argument. `PlacementTest` checks it. Skeletons, `LocaleFormat.relative` (null past its limit, then show the date) and `LocaleFormat.range` also need Android's ICU, which JVM tests don't have.
- **[Project] Times of day are formatted where they are drawn too.** The user's 12- or 24-hour choice is a device setting that Android only gives through a `Context`, so the UI model carries the `LocalTime` (already in the device's time zone) and the composable writes `LocaleFormat.time(time, deviceHourCycle())` or `dateTime(instant, deviceHourCycle())` (live: `BackgroundTasksHomeScreen`, `TaskEventUiModel.time`). Never build `HH:mm` by hand. A UI test reads `deviceHourCycle()` inside `setContent` and builds the expected text with the same call, so it passes under either setting.
- User-visible text always comes from `Res.string.*` (Compose resources). Dynamic values (names, a server's text) are plain `String` fields in the UI model.
- Full-screen error (`LoadState.Error`) when nothing is cached. A user message when cached content is already visible.
- **[Project]** `DataError.toMessage()` (`core:presentation/error/DataErrorMapper.kt`, live) maps every technical error to a shared `error_*` string. It never shows a backend message (`DataError.Api.message`) by default: only a feature mapper may opt in, with `UiText.Dynamic`, when the API promises text written for users (`kmp-error-handling`).

### UiText (`core:presentation`)

Messages that travel through state or effects (errors, field errors, snackbars) are `UiText`, not a bare `StringResource`. It carries format arguments and, in the few cases that allow it, text the backend wrote for users:

```kotlin
// core/presentation — text/UiText.kt (live code)
/** A message that travels through state or effects. Resolved in the UI, never in the ViewModel, so a language change applies. */
@Immutable
sealed interface UiText {
    /**
     * A string resource with its format arguments (`%1$s`, `%2$d`), in order. A `LocalDate` and a [LocalizedNumber] are written
     * in the user's locale when the text is shown; any other argument as it is.
     *
     * @property res The string resource.
     * @property args Its format arguments, in order.
     */
    data class Resource(
        val res: StringResource,
        val args: List<Any> = emptyList(),
    ) : UiText {
        constructor(res: StringResource, vararg args: Any) : this(res, args.toList())
    }

    /**
     * A `<plurals>` resource: [quantity] picks the form for the language, [args] fill its placeholders. The count is not an
     * argument by itself: pass it in [args] too when the text shows it ("%1$d articles").
     */
    data class Plural(
        val res: PluralStringResource,
        val quantity: Int,
        val args: List<Any> = emptyList(),
    ) : UiText {
        constructor(res: PluralStringResource, quantity: Int, vararg args: Any) : this(res, quantity, args.toList())
    }

    /**
     * Text written for users by the backend (validation messages). Never an exception message.
     *
     * @property value The text, shown as is.
     */
    data class Dynamic(val value: String) : UiText
}

@Composable
fun UiText.asString(): String = when (this) {
    is UiText.Resource -> stringResource(res, *args.localized())
    is UiText.Plural -> pluralStringResource(res, quantity, *args.localized())
    is UiText.Dynamic -> value
}

/** For use outside composition, e.g. right before `showSnackbar`. */
suspend fun UiText.asStringAsync(): String = when (this) {
    is UiText.Resource -> getString(res, *args.localized())
    is UiText.Plural -> getPluralString(res, quantity, *args.localized())
    is UiText.Dynamic -> value
}
```

- Both mapper names return `UiText`: `toMessage()` for errors shown as messages (`DataError`, `<Feature>Error`), `toUiText()` for a form field's validation error (`kmp-form-validation`).
- **`UiText` or plain `String`?** `UiText` for any text that comes from a resource, could be localized, or may be either a resource or backend text (errors, field errors, snackbars). Plain `String` for values that are always dynamic and never a resource: a user's name, a formatted date, an amount from `MoneyFormat`. Those go into the UI model as `String`.
- **[Project]** A count in text is `UiText.Plural(Res.plurals.x, quantity, quantity)`: `quantity` picks the language's form, and the count is passed again as the `%1$d` argument. Never build "1 item(s)" or pick the form with an `if`. `LocalizationTest` checks every `<plurals>` key in every locale (an `other` item, the same placeholders). In a composable, `pluralStringResource(...)` directly (live: the article list's end-of-feed line).
- **[KMP]** Shared code has no `Int` resource ids (`R.string.*` is Android-only). A resource is a Compose Multiplatform `StringResource` (`Res.string.*`); the variant is called `UiText.Resource` so it doesn't clash with that type. `args` is a `List`, so two `UiText`s with the same resource and arguments are equal (tests compare them by value).
- Resolve text in the composable (`asString()`) or right before showing it (`asStringAsync()`), never in the ViewModel, so a language change shows up on the next recomposition.
- **[Project]** `Res` is generated per module and `internal`: a feature uses its own `Res.string.*`; the shared `error_*` strings are reachable only through `DataError.toMessage()`.

---

## Loading

**[Project]** A screen whose content loads holds it as `LoadState<T>` ([ADR 0011](../../../docs/adr/0011-screen-state-load-state-plus-flags.md)), and the Screen hands it to **`StatefulContent`** (`core:presentation`), which draws every state the same way in every screen. The Screen draws only the content:

```kotlin
// feature/articles — list/ArticleFeed.kt (live code, abridged)
    PullToRefresh(isRefreshing = paging.isPullRefreshing, onRefresh = onRefresh) {
        StatefulContent(
            state = paging.items,
            emptyTitle = stringResource(Res.string.articles_list_empty_title),
            emptyBody = stringResource(Res.string.articles_list_empty_body),
            emptyIcon = AppIcons.CloudOff,
            emptyActionLabel = stringResource(Res.string.articles_list_retry),
            onEmptyAction = onRefresh,
            errorBody = stringResource(Res.string.articles_list_error_body),
            onRetry = onRefresh,
            modifier = Modifier.fillMaxSize(),
            loading = { ArticleListSkeleton() },
            showLoading = !paging.isReadingCache,
        ) { articles ->
            ArticleList(
                articles = articles,
                // … the paging flags and events
            )
        }
    }
```

| Situation | State | UI |
| --- | --- | --- |
| First load, nothing to show yet | `LoadState.Loading` (the field's default) | `StatefulContent`: a skeleton of `ListRow` placeholders, the screen's own rows in a `Skeleton` (live: `ArticleListScreen`), the screen's own layout in its placeholder mode while an item loads from the server (live: `ArticleDetailScreen`); `showLoading = false` while a local source is read |
| Loaded, nothing there | `LoadState.Empty` | `StatefulContent`: `EmptyState` with the screen's title, body and action |
| Failed, nothing to show | `LoadState.Error(message)` | `StatefulContent`: full-screen message with Retry (`onRetry`) |
| The user pulls to refresh | `Content` + `isPullRefreshing` | pull-to-refresh indicator (live: `PullToRefresh` from `core:designsystem`) |
| The screen refreshes by itself (on open, on return, when stale) | `Content` + `isRefreshing` | nothing: the user didn't ask for it |
| Refresh failed with content visible | `Content` stays | a user message ([User messages](#user-messages)) |
| Load more / a page failed | `Content` + `isLoadingMore` / `loadMoreError` | `PagedLazyColumn` footers: progress, or an error row with retry |
| A command the user must wait for (sign in, pay, save) | `isSubmitting` | `LoadingOverlay(visible = state.isSubmitting, mode = LoadingMode.Blocking)`: dims the screen and blocks input |

- **[Project]** Build a `LoadState` with the mappers in `core:presentation/state`: `Flow<T?>.asLoadState(isEmpty)` for observed data (null or empty → `Empty`), `Result<T?, E>.toLoadState(isEmpty, toMessage)` for a one-shot load (`DataError::toMessage` or the feature's mapper), `loadStateOf(value, isEmpty)` in a reducer. `contentOrNull()` reads the value.
- **[Project]** A screen with no loading phase (a form, settings) has no `LoadState`.
- **[Project]** A paged list is drawn with `PagedLazyColumn(items, key, isLoadingMore, endReached, onLoadMore, loadMoreError, onRetryLoadMore, endOfList) { item -> }` (`core:presentation/paging`), from a `PagingState` ([Paged lists](#paged-lists)). It asks for the next page near the end, and stops asking while `loadMoreError` is shown, so a failing page isn't retried in a loop.
- When several requests can run at once, add one derived property instead of storing a combined flag: `val isBusy get() = isSubmitting || isDeleting`.
- `LoadingOverlay` and `LoadingMode` (`Blocking`, `Inline`) live in `core:designsystem` (`kmp-compose-components`).
- Blocking overlays are only for commands. Never block the screen for a background refresh.

### Paged lists

**[Project]** A list that loads page by page is a `Pager` from the use case, shown with `bindPager` (`core:presentation/paging`). It is the same for an online and an offline-first list; only the repository knows which it is (**kmp-data-layer** [Paging](../kmp-data-layer/SKILL.md#paging)). Don't write refresh or load-more by hand per screen. The shape (live: `ArticleListViewModel`):

```kotlin
// UiState: val articles: PagingState<ArticleUiModel> = PagingState()
private val articles = bindPager(
    pager = getArticles().map { it.toUiModel() },
    toMessage = { it.toMessage() },
    onRefreshFailed = messages::post,
) { copy(articles = it) }
```

- **`bindPager` loads page one** when there is none or it is old; no `init` block. **Events:** the screen is visible again → `refreshIfStale()`; the pull and the error screen's Retry → `refresh()`; the end of the list and its footer's retry → `loadMore()`.
- **`PagingState` has everything the screen draws:** `items` (a `LoadState`), `isPullRefreshing`, `isLoadingMore`, `endReached`, `loadMoreError`, `isReadingCache`. Only `bindPager` changes it.
- **What it guarantees:** the rules of [Offline-first lists](#offline-first-lists) below (nothing flashes, the pull indicator belongs to the pull); a repeated event loads once; no page loads while a refresh replaces the list; a failed refresh over items is a message, with none the error screen; a failed page is the footer's error.
- **Screen:** `PullToRefresh(isRefreshing = paging.isPullRefreshing)` around `StatefulContent(state = paging.items, showLoading = !paging.isReadingCache)` around a `PagedLazyColumn`.
- **Live for both kinds:** `ArticleListViewModel` (stored) and `OnlineArticlesViewModel` (online). They differ in the use case they are given, and both screens draw the same `ArticleFeed`.
- **Tests:** the helper is covered once (`PagedListTest`); a screen's ViewModel test uses the feature's fake repository, whose pager has the gates described below.

### Offline-first lists

**[Project]** A list read from the local source and refreshed from the network starts as `Loading` and must not say `Empty` before the local source has answered *with what the refresh stored*. Two moments used to flash the empty screen: a staleness check that ended before the first database read (KMP-3701), and the first download, whose write returns before Room tells its running observers (KMP-4801). Two pieces in `core:presentation` keep it right; `bindPager` has them built in for a paged list, and `new-feature.sh` uses both for a list without paging:

- The reducers are `LoadState<List<T>>.withLocalRows(rows, refreshing)` (rows are content; no rows keep what is shown, so the refresh decides; rows that are gone are loading during a refresh, else empty) and `LoadState<T>.withRefresh(busy)` (loading unless content is shown; a refresh that ends still loading is empty). Don't hand-write them per screen, and never add an `isPreLoaded`-style flag next to the `LoadState` (ADR 0011).
- `launchRefresh(key, observation, busy, refresh) { error -> }` (`MviViewModel`) runs the refresh with the `Observation` that `collectIntoState` returns. It starts once the local source has answered, so `isRefreshing` is never set while the first read runs; and it ends with `awaitLatest()`, which observes the source again (a new observer sees the write at once), so what is shown is judged with what was stored. The flow must start with its current value (Room, DataStore, a `StateFlow`), and its reducer must replace, not add up.
- The screen draws its skeleton only while something downloads: `loading = { <Item>ListSkeleton() }, showLoading = !state.isReadingCache`. Measured on an emulator (KMP-4802): before cached rows a skeleton got a single frame, which then stood still while the main thread composed the list.
- **The launch screen stays until the first screen has something to draw** ([ADR 0023](../../../docs/adr/0023-preload-what-the-first-frame-shows.md)), and a feature does nothing for it: `StatefulContent` holds it while it is `Loading` with `showLoading = false`. So pass `showLoading = !state.isReadingCache`, where `isReadingCache` is `Loading` with no refresh running. Without it the user sees an empty list area between the splash and the cached rows. The shell waits at most `FIRST_SCREEN_LIMIT` (2 s), and after the launch the hold has no effect.
- **The skeleton hands over without a pause.** `StatefulContent` keeps the skeleton moving and builds the content under it over a few frames (`SkeletonHandover`): a screen of rows built in one frame made the shimmer stand still just before the content (KMP-4803). It works by growing the height, so the content must be lazy to profit. The skeleton is a lazy list too (`userScrollEnabled = false`), and `PullToRefresh` is around the `StatefulContent`: what an app start builds slowly the first time is then done before the shimmer moves.
- **The pull indicator belongs to the pull.** `PullToRefresh(isRefreshing = state.isPullRefreshing)`, never `isRefreshing`: that one is also set for a moment when the screen starts and finds its list fresh, so the indicator flashed on every visit (KMP-4804). The `Refresh` event sets it over content (`refreshRequested()`), and the end of any refresh clears it.

The tests use the feature's fake repository: `readGate` makes the first local read answer after the refresh, `changeGate` makes running observers hear of a write late. The state must go from `Loading` to the rows (live: `ArticleListViewModelTest.theFirstDownload_goesFromLoadingToTheArticles_neverThroughEmpty`).

### Offline-first items

**[Project]** A detail screen observes one item from the local source and asks the server only when it isn't cached or is old (the repository's `refresh<Item>IfStale(id)`, built on `OfflineFirstItem`: **kmp-data-layer** [Offline-first single item](../kmp-data-layer/SKILL.md#offline-first-single-item)). That's how a deep link to an item that was never listed works. The shape (live: `ArticleDetailViewModel`):

- The reducer is `LoadState<T>.withLocalValue(value)`: a value is content; none keeps what is shown, so the refresh decides; content that is gone is `Empty`. The refresh is `launchRefresh`, as for a list, so a cached item shows at once and only a missing one shows the skeleton.
- The refresh's busy flag is `isRefreshing` (ADR 0011: a flag next to the `LoadState`, never `isLoading`), and the screen's loading slot shows its own layout in placeholder mode only while it's set (`loading = { <Item>Skeleton() }, showLoading = !state.isReadingCache`). The slot is drawn only without content, and the refresh starts after the cache answered, so no skeleton flashes for a cached item.
- On failure, over content it's a message; the feature's not-found error is `Empty` (the server has no such item); anything else is `Error` with a retry event. The success needs no reducer: `launchRefresh` ends once the stored item is in the state, so the skeleton never goes before the item arrives.

### Search

**[Project]** A search bar that asks the server as the user types uses `PagedSearch` and `SearchState` from `core:presentation` (`search/`). Don't hand-write the debounce, the cancellation or the paging per screen. The shape (live: `ArticleListViewModel`):

```kotlin
// UiState: val search: SearchState<ArticleUiModel> = SearchState()
private val articleSearch = PagedSearch<Int, ArticleUiModel, ArticlesError>(
    scope = viewModelScope,
    firstKey = 0,
    state = { state.value.search },
    update = { change -> updateState { copy(search = change(search)) } },
    itemKey = { it.id },
    toMessage = { it.toMessage() },
) { query, offset -> searchArticles(query, offset).map { page -> page.mapItems { it.toUiModel() } } }
```

- **Events:** `SearchChanged(query)` → `onQueryChange`; the results' load-more and its footer retry → `loadMore()`; the error screen's retry → `retry()`. The field shows `search.query` at once; the search starts `SEARCH_DEBOUNCE` (500 ms) after the last keystroke, or after the `debounce` this search passes. Slower typing still sends a request per letter, and the next letter cancels it: Chucker shows `IOException: Canceled`. That is the cancellation at work, not an error, and it reaches neither the state nor the crash reporter.
- **What the helper guarantees:** a new query cancels the search or page load still running for the old one, so only the latest query's results land; the old results stay shown until then (`isSearching` is set); a blank query asks nothing and clears them; spaces around the same words are the same search; a result that comes back on a later page (offset paging, when something new was published meanwhile) is listed once, by `itemKey`.
- **Results:** `results` is a `LoadState` (ADR 0011): `Loading` until the first page of a query with nothing shown, then content, empty or an error. A failure is the error screen, not a message, because the results shown belong to another query.
- **Screen:** `SearchField(trailing = SearchTrailing.Clear)` above the content; while `search.isActive` the results (a `StatefulContent` with the list's own skeleton and a `PagedLazyColumn`) replace the usual content, with an indeterminate `ProgressBar` over shown results while `isSearching`.
- **Data:** the search is a plain server call that returns a `Page` and stores nothing (**kmp-data-layer** [Search](../kmp-data-layer/SKILL.md#search)).
- **Tests:** the helper is covered once with virtual time (`PagedSearchTest`); a screen's ViewModel test types, advances `SEARCH_DEBOUNCE` and checks the call and the results (`ArticleListViewModelTest`).

---

## User messages

**[Project]** A snackbar is not a screen effect. Every message goes to the app's one **`UserMessageController`** (`core:presentation/message`, bound once in `:composeApp`), and `UserMessageHost` in `App` shows the queue above the navigation host:

```kotlin
// feature/settings — home/SettingsHomeViewModel.kt (live code)
        launchLatest(setting) { command().onFailure { messages.post(it.toMessage()) } }
```

- `UserMessage(text, actionLabel = null, duration)` is `@Immutable`; the duration defaults to Short, or Long with an action.
- `post(text)` posts a plain message (no action, short): the usual call, a failure or a confirmation. Build a `UserMessage` only for an action or another duration: `post(UserMessage(text, actionLabel = …))` (Konsist: `ScreenStateTest.aPlainMessage_isPostedAsItsText`).
- `post(message)` returns at once. `show(message)` suspends until the message is dismissed or its action tapped and returns `MessageResult` (`ActionPerformed` → retry the command). A cancelled caller leaves the message on screen.
- **A message survives navigation**: the queue outlives every screen, so "Saved" sent just before `NavigateBack` appears on the previous screen (`UserMessageHostUiTest`).
- **Duplicates collapse**: a message equal to one already queued or on screen is shown once, and every caller gets its result. Ten failed refreshes are one "No internet".
- The ViewModel injects the controller like any dependency and tests build a real one: `messages.current.first() shouldBe UserMessage(...)` (`kmp-unit-testing`).
- No Screen has a `SnackbarHostState` or a `snackbarHost` slot, and no effect carries a `UiText` message (Konsist: `ScreenStateTest.screens_neverOwnASnackbarHost_messagesGoToTheUserMessageController`, `effects_neverCarryAMessage`).

### Sheets

**[Project]** A message the user must read, or a decision, goes to the app's one **`SheetController`** (`core:presentation/sheet`), shown by `SheetHost` in `App` as the design system's `MessageSheet`. It is the same queue as the messages (one at a time, duplicates collapse, it survives navigation):

```kotlin
// Illustrative — in a ViewModel
val result = sheets.show(
    SheetMessage(
        title = UiText.Resource(Res.string.update_title),
        description = UiText.Resource(Res.string.update_description),
        image = SheetImage.Icon(SheetIcon.Info),
        primary = SheetButton(UiText.Resource(Res.string.update_now)),
        secondary = SheetButton(UiText.Resource(Res.string.update_later), style = ButtonStyle.Text),
    ),
)
if (result == SheetResult.Primary) sendEffect(OpenStore)
```

- `show` suspends until `Primary`, `Secondary` or `Dismissed`; `post` returns at once. Every button closes the sheet.
- `dismissible = false` leaves the buttons as the only way out. Only for something the app can't go on without.
- `SheetImage` is an app icon by meaning (`SheetIcon`), a resource, or a URL with a fallback icon.
- A sheet about the device (developer options, a harmful app) is the shell's: `IntegrityGate` checks while the app is visible, and `IntegritySheet` closes the app off until the check finds nothing. It isn't a `SheetMessage`, and nothing dismisses it. What each signal does is one line in `IntegrityPolicyImpl` ([ADR 0031](../../../docs/adr/0031-device-and-app-integrity.md)); no screen checks the device itself.
- A sheet with its own content (a filter form, a list of options) belongs to one screen: the Screen draws `MessageSheet(content = { … })` or `BottomSheet` from its state.

---

## Process death

After process death **on Android** (also what "don't keep activities" causes), **only saved state survives**: the back stack, `rememberSaveable` values and `SavedStateHandle`. Every ViewModel is built again. **On iOS nothing of it survives:** Compose keeps the saved state in memory there, and the app starts at its first screen. Which event ends what, and where to keep a value: **kmp-data-layer** [What survives when the user leaves](../kmp-data-layer/SKILL.md#what-survives-when-the-user-leaves).

- **[Project] The route is the screen's saved argument.** `NavigationHost` saves and restores the back stack, so a ViewModel that takes its argument from the route (`@InjectedParam articleId` from `ArticlesRoute.Detail`) comes back with nothing in `SavedStateHandle`. Never copy a route argument into the handle.
- Save only short user input in `SavedStateHandle`. A long form goes to a temporary store, because iOS loses the handle. Everything else gets reloaded from the repositories.
- `ProcessDeathUiTest` (`core:navigation`) proves the mechanics once for every feature. It uses `StateRestorationTester` with a `ViewModelStoreOwner` inside the restored content, so the ViewModels are thrown away like in a real process death. A feature needs its own restoration test only for what it puts in the handle.

```kotlin
// Illustrative
@KoinViewModel
class EditProfileViewModel(savedState: SavedStateHandle, /* use cases */) :
    MviViewModel<EditProfileUiState, EditProfileUiEvent, Nothing>(EditProfileUiState()) {
    init {
        // Restores a saved name now, then saves every change of `name`, and only of `name`.
        saveInHandle(savedState, KEY_NAME, field = { it.name }, restore = { copy(name = it) })
    }

    override fun onEvent(event: EditProfileUiEvent) = when (event) {
        is EditProfileUiEvent.NameChanged -> updateState { copy(name = event.name) }
    }

    private companion object {
        const val KEY_NAME = "name"
    }
}
```

- **[Project]** `saveInHandle` (`MviViewModel`) is the one way to put state in the handle: one call per **declared** field, never the whole `UiState`. Writing `savedState[key] = …` by hand in event handlers is replaced by it.

- **[KMP]** Store only what both platforms can save: primitives, `String`, lists/arrays of those, or a kotlinx-serialized `String` for structured values. Never use `Parcelable`.
- **[Project]** Keys are constants, not repeated literals.
- Koin passes the handle in; no module binds it (`kmp-di-koin` [Injecting into the UI](../kmp-di-koin/SKILL.md#injecting-into-the-ui)).
- Test what a ViewModel puts in the handle by building it with a pre-filled `SavedStateHandle(mapOf(...))` (`kmp-unit-testing` [SavedStateHandle in tests](../kmp-unit-testing/SKILL.md#savedstatehandle-in-tests)).

---

## Coming from another MVI style

Many KMP guides (and older versions of this skill) use different names and wiring. None of it exists in this project; when porting:

| Elsewhere | Here |
| --- | --- |
| `<Screen>State` | `<Screen>UiState` |
| `<Screen>Action`, `fun onAction(action)` | `<Screen>UiEvent`, `override fun onEvent(event)` |
| `<Screen>Event`, `ObserveAsEvents(viewModel.events)` | `<Screen>UiEffect`, `ObserveEffects(viewModel.effects)` |
| `<Screen>Root` composable (ViewModel + navigation callbacks), Root and Screen in one file | `<Screen>Entry` (ViewModel + `Navigator`) and `<Screen>Screen`, in two files |
| `NoteUi`, `TodoItemUi` | `NoteUiModel`, `TodoItemUiModel` in `model/` |
| `private val _state = MutableStateFlow(…)`, `_state.update { it.copy(…) }`, a hand-made `Channel` | `MviViewModel<S, E, F>(initialState)`, `updateState { copy(…) }`, `sendEffect(…)` |
| "No events? Drop the `Channel` and `events` Flow" | The effect type is `Nothing`; the Entry has no `ObserveEffects` |
| A repository injected into the ViewModel | A use case (`kmp-clean-architecture`); the data layer isn't visible from presentation |
| A navigation lambda (`onNoteClick`) passed to the Screen for plain clicks | An event → an effect → `Navigator` in the Entry ([When to use an effect](#when-to-use-an-effect-and-when-not)) |
| `UiText.DynamicString`, `Resource(id, args: Array<Any>)`, `asString()` as members | `UiText.Dynamic`, `Resource(res, args: List<Any>)`, `asString()` / `asStringAsync()` as extensions |
| `DataError.toUiText()` for errors | `toMessage()` for errors; `toUiText()` only for form field errors |
| `CoroutineDispatcher` injected "only when tested", `withContext(Dispatchers.IO)` | Never in presentation; data-layer classes take `AppDispatchers` (`kotlin-coroutines`) |
| `viewModelOf(::NoteListViewModel)` in a hand-written Koin module | `@KoinViewModel` on the class (`kmp-di-koin`) |

---

## Naming

| Thing | Pattern | Example |
| --- | --- | --- |
| Contract types | `<Screen>UiState` / `<Screen>UiEvent` / `<Screen>UiEffect` | `ArticleListUiState` |
| ViewModel | `<Screen>ViewModel` | `ArticleListViewModel` |
| Composables | `<Screen>Entry` / `<Screen>Screen` | `ArticleListEntry` |
| Previews | `<Screen><State>Preview`, `private` | `ArticleListLoadingPreview` |
| UI model | `<Model>UiModel` | `ArticleUiModel` |
| Mappers | `toUiModel()`, `toMessage()` (errors), `toUiText()` (field errors) | |
| Events | an intention, verb or noun phrase | `Refresh`, `ArticleClicked(id)` |
| Effects | what happens | `OpenArticle(id)`, `NavigateBack` |

## Checklist: new screen

- [ ] Create the package with `Contract`, `ViewModel`, `Entry` and `Screen` files; Entry and Screen are `internal`.
- [ ] State has complete defaults and derived flags (content conditions like `hasMore`; in-flight guards are `launchSingle`, not flags); events are intentions; effects are one-off only ([When to use an effect](#when-to-use-an-effect-and-when-not)); dialogs and sheets are state.
- [ ] Content that loads is a `LoadState<T>` drawn by `StatefulContent`; refresh, load more and submit are flags set with `launchSingle(key, busy = …)`; a paged list is a `PagedLazyColumn` ([Loading](#loading)).
- [ ] Observed data goes in with `collectIntoState`; messages go to `UserMessageController`, never a `ShowMessage` effect ([User messages](#user-messages)).
- [ ] The ViewModel extends `MviViewModel`, is `@KoinViewModel`, uses only use cases (route arguments as `@InjectedParam`), catches no exceptions and names no `Dispatchers` (Konsist checks the naming, the layer and the dispatchers).
- [ ] The Entry is the only place that knows the ViewModel and Navigator; it uses `collectAsStateWithLifecycle` and `ObserveEffects`.
- [ ] The Screen is stateless and has a `@Preview` with `@PreviewWrapper(AppPreviewWrapper::class)` for each meaningful state; the content state also gets `@PreviewScreenSizes` + `@PreviewFontScale` + `@PreviewLightDark`.
- [ ] UI models (`@Immutable`, `<Model>UiModel`) and `toMessage()` (returning `UiText`) live in `model/` and `mapper/`; all strings are resources; dates via kotlinx-datetime with an injectable `TimeZone`.
- [ ] Forms follow `kmp-form-validation` (`FormState` in the `UiState`, `FieldChanged`, an `ErrorDisplay` policy).
- [ ] `SavedStateHandle` only for critical input, through `saveInHandle`, with constant keys and saveable types.
- [ ] Tests: ViewModel and mappers on the host (`kmp-unit-testing`; these are what Kover counts) and screen states on a device (`kmp-ui-testing`).
