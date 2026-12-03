---
name: kmp-presentation-mvi
description: |
  MVI presentation layer for this Kotlin Multiplatform (Android + iOS) template - per-screen Contract (UiState, UiEvent, UiEffect), ViewModels extending MviViewModel, the stateful Entry / stateless Screen composable split, ObserveEffects, UI models and mappers, UiText and mapping errors with toMessage(), loading states and the blocking overlay, and saving input across process death with SavedStateHandle. Use this skill whenever creating or reviewing a ViewModel, a screen, its state, events or effects, mapping domain data or errors for display, or deciding between state and an effect. Trigger on phrases like "add a ViewModel", "create a screen", "MVI", "UiState", "UiEvent", "UiEffect", "onEvent", "MviViewModel", "Entry composable", "Screen composable", "ObserveEffects", "UI model", "toMessage", "UiText", "loading state", "snackbar message", or "SavedStateHandle".
---

# KMP Presentation Layer (MVI)

Everything here lives in `commonMain` of `feature:<name>:presentation`. Layer boundaries are defined in `kmp-clean-architecture`: presentation sees domain only. The libraries come from `kmp-mobile-app-template` §Approved stack and are added by the `cmp.feature` plugin. Lifecycle, ViewModel and SavedState must be the **JetBrains KMP artifacts**, never Android-only `androidx.lifecycle:*-compose`.

---

## Four files per screen

Each screen gets its own package containing:

| File | Responsibility |
| --- | --- |
| `<Screen>Contract.kt` | `data class <Screen>UiState`, `sealed interface <Screen>UiEvent`, `sealed interface <Screen>UiEffect` |
| `<Screen>ViewModel.kt` | `@KoinViewModel`, extends `MviViewModel`, depends on **use cases only** |
| `<Screen>Entry.kt` | the only composable that knows about the ViewModel and the `Navigator`; collects state and effects |
| `<Screen>Screen.kt` | stateless: `(state, onEvent)` in, UI out; previewable and UI-testable |

---

## Contract

```kotlin
data class ArticleListUiState(
    val articles: List<ArticleUiModel> = emptyList(),
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val endReached: Boolean = false,
    val fullScreenError: UiText? = null,
) {
    val isInitialLoading: Boolean get() = isRefreshing && articles.isEmpty()   // derived, never stored
    val isEmpty: Boolean get() = !isRefreshing && articles.isEmpty() && fullScreenError == null
}

sealed interface ArticleListUiEvent {               // user intentions, not UI mechanics
    data object Refresh : ArticleListUiEvent
    data object LoadMore : ArticleListUiEvent
    data class ArticleClicked(val id: Long) : ArticleListUiEvent
}

sealed interface ArticleListUiEffect {              // one-off: navigation and messages
    data class OpenArticle(val id: Long) : ArticleListUiEffect
    data class ShowMessage(val message: UiText) : ArticleListUiEffect
}
```

- **State** is immutable and complete. Derived flags are computed properties.
- **Events** describe what the user wants (`Refresh`), not what the UI did (`ButtonTapped`).
- **Effects** are only for things that happen once: navigating, or showing a snackbar. Anything that can be *rendered* belongs in state: dialogs, errors, loading. If a screen has no effects, the effect type is `Nothing`.

---

## ViewModel

`MviViewModel` (in `core:presentation`) owns the `StateFlow<UiState>`, the `onEvent` entry point and the effect channel:

```kotlin
abstract class MviViewModel<S, E, F>(initialState: S) : ViewModel() {
    val state: StateFlow<S>
    val effects: Flow<F>
    abstract fun onEvent(event: E)
    protected fun updateState(reduce: S.() -> S)
    protected fun sendEffect(effect: F)
}
```

```kotlin
@KoinViewModel
class ArticleListViewModel(
    observeFeed: ObserveArticleFeedUseCase,
    private val refreshArticles: RefreshArticlesUseCase,
    private val loadMoreArticles: LoadMoreArticlesUseCase,
) : MviViewModel<ArticleListUiState, ArticleListUiEvent, ArticleListUiEffect>(ArticleListUiState()) {

    init {
        observeFeed()
            .onEach { feed -> updateState { copy(articles = feed.articles.map { it.toUiModel() }, endReached = feed.endReached) } }
            .launchIn(viewModelScope)
        refresh()
    }

    override fun onEvent(event: ArticleListUiEvent) = when (event) {
        ArticleListUiEvent.Refresh -> refresh()
        ArticleListUiEvent.LoadMore -> loadMore()
        is ArticleListUiEvent.ArticleClicked -> sendEffect(ArticleListUiEffect.OpenArticle(event.id))
    }

    private fun refresh() = viewModelScope.launch {
        updateState { copy(isRefreshing = true) }
        refreshArticles()
            .onFailure { error ->
                if (state.value.articles.isEmpty()) updateState { copy(fullScreenError = error.toMessage()) }
                else sendEffect(ArticleListUiEffect.ShowMessage(error.toMessage()))
            }
        updateState { copy(isRefreshing = false) }
    }
}
```

Rules:
- ViewModels depend on **use cases**, never on repositories, data sources, `HttpClient` or DAOs.
- Never catch `Exception` in a ViewModel. Errors arrive as `Result.Failure` (`kmp-error-handling`).
- Threads: `viewModelScope` uses Main. Use cases and repositories move work to the injected `AppDispatchers` themselves. ViewModels never reference `Dispatchers.*`.
- Ignore events that make no sense in the current state, for example `LoadMore` while refreshing or after the end is reached, and a second `Refresh` while one runs. Put the guard in the state (`val canLoadMore`), where a test can read it.
- The snippets are shortened; `feature/articles/presentation` is the full, tested version (open-time `refresh(onlyIfStale = true)`, cached articles clearing a full-screen error, `PullToRefresh`).

---

## Entry (stateful) and Screen (stateless)

```kotlin
// ArticleListEntry.kt
@Composable
internal fun ArticleListEntry(navigator: Navigator) {
    val viewModel = koinViewModel<ArticleListViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            is ArticleListUiEffect.OpenArticle -> navigator.goTo(ArticlesRoute.Detail(effect.id))
            is ArticleListUiEffect.ShowMessage -> snackbar.showSnackbar(effect.message.asStringAsync())
        }
    }

    ArticleListScreen(state = state, onEvent = viewModel::onEvent, snackbarHostState = snackbar)
}

// ArticleListScreen.kt
@Composable
internal fun ArticleListScreen(
    state: ArticleListUiState,
    onEvent: (ArticleListUiEvent) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) { /* design-system components only; no ViewModel, no Navigator */ }

@Preview @Composable
private fun ArticleListScreenPreview() = AppTheme(dynamicColor = false) { ArticleListScreen(ArticleListUiState(), onEvent = {}) }
```

- `ObserveEffects` (in `core:presentation`) collects effects while the screen is at least STARTED, on `Dispatchers.Main.immediate`, so no effect is lost during configuration changes.
- Screen-level structure (stability, side effects, lazy lists) → `kmp-compose-architecture`. Individual components → `kmp-compose-components`.

---

## UI models and messages

```kotlin
// mapper/ArticleUiMapper.kt
internal fun Article.toUiModel(): ArticleUiModel = ArticleUiModel(
    id = id,
    title = title,
    byline = "$author · ${publishedAt.toLocalDateTime(TimeZone.currentSystemDefault()).date}",
)

// mapper/ArticlesErrorMapper.kt
internal fun ArticlesError.toMessage(): UiText = when (this) {
    is ArticlesError.Data -> error.toMessage()          // shared DataError mapping from core:presentation
    ArticlesError.SubscriptionRequired -> UiText.Resource(Res.string.articles_error_subscription)
}
```

- UI models are formatted for display in `mapper/`, never inside composables. Format dates with kotlinx-datetime, because `java.time` doesn't exist in `commonMain`.
- User-visible text always comes from `Res.string.*` (Compose resources). Dynamic values (names, amounts) are plain `String` fields in the UI model.
- Full-screen error when nothing is cached. Snackbar message when cached content is already visible.

### UiText (`core:presentation`)

Messages that travel through state or effects (errors, field errors, snackbars) are `UiText`, not a bare `StringResource`. It carries format arguments and, in the few cases that allow it, text the backend wrote for users:

```kotlin
@Immutable
sealed interface UiText {
    data class Resource(val res: StringResource, val args: List<Any> = emptyList()) : UiText {
        constructor(res: StringResource, vararg args: Any) : this(res, args.toList())
    }

    /** Text written for users by the backend (validation messages). Never an exception message. */
    data class Dynamic(val value: String) : UiText
}

@Composable
fun UiText.asString(): String = when (this) {
    is UiText.Resource -> stringResource(res, *args.toTypedArray())
    is UiText.Dynamic -> value
}

suspend fun UiText.asStringAsync(): String = when (this) {   // outside composition, e.g. showSnackbar
    is UiText.Resource -> getString(res, *args.toTypedArray())
    is UiText.Dynamic -> value
}
```

- `toMessage()` and `toUiText()` mappers return `UiText`.
- Resolve text in the composable (`asString()`) or right before showing it (`asStringAsync()`), never in the ViewModel, so a language change shows up on the next recomposition.
- Forms use `UiText` for field errors (`kmp-form-validation`).

---

## Loading

Loading is state, so it lives in `UiState` as booleans, and the screen derives what to draw:

| Situation | State | UI |
| --- | --- | --- |
| First load, nothing to show yet | `isRefreshing && items.isEmpty()` (derived `isInitialLoading`) | full-screen progress |
| Refresh with content visible | `isRefreshing` | pull-to-refresh indicator |
| A command the user must wait for (sign in, pay, save) | `isSubmitting` | `LoadingOverlay(visible = true, mode = LoadingMode.Blocking)`: dims the screen and blocks input |
| Load more | `isLoadingMore` | footer item in the list |

- When several requests can run at once, add one derived property instead of storing a combined flag: `val isBusy get() = isSubmitting || isDeleting`.
- `LoadingOverlay` and `LoadingMode` live in `core:designsystem` (`kmp-compose-components`).
- Blocking overlays are only for commands. Never block the screen for a background refresh.

---

## Process death

Save only critical user input (half-filled forms) in `SavedStateHandle`. Everything else gets reloaded from the repositories.

```kotlin
@KoinViewModel
class EditProfileViewModel(private val savedState: SavedStateHandle, /* use cases */) :
    MviViewModel<EditProfileUiState, EditProfileUiEvent, Nothing>(
        EditProfileUiState(name = savedState["name"] ?: ""),
    ) {
    override fun onEvent(event: EditProfileUiEvent) = when (event) {
        is EditProfileUiEvent.NameChanged -> { savedState["name"] = event.name; updateState { copy(name = event.name) } }
    }
}
```

- Store only primitives, `String`, or a kotlinx-serialized `String`. Never use `Parcelable`.
- Android restores the handle after process death. **iOS restores nothing after the app is killed**, so anything that must survive that is persisted in DataStore or Room.

---

## Naming

| Thing | Pattern | Example |
| --- | --- | --- |
| Contract types | `<Screen>UiState` / `<Screen>UiEvent` / `<Screen>UiEffect` | `ArticleListUiState` |
| ViewModel | `<Screen>ViewModel` | `ArticleListViewModel` |
| Composables | `<Screen>Entry` / `<Screen>Screen` | `ArticleListEntry` |
| UI model | `<Model>UiModel` | `ArticleUiModel` |
| Mappers | `toUiModel()`, `toMessage()` | |

## Checklist: new screen

- [ ] Create the package with `Contract`, `ViewModel`, `Entry` and `Screen` files.
- [ ] State has complete defaults and derived flags; events are intentions; effects are one-off only.
- [ ] The ViewModel uses only use cases, `@KoinViewModel`, `MviViewModel`, and catches no exceptions.
- [ ] The Entry is the only place that knows the ViewModel and Navigator; it uses `ObserveEffects`.
- [ ] The Screen is stateless and has `@Preview`s for each meaningful state.
- [ ] UI models and `toMessage()` (returning `UiText`) live in `mapper/`, and all strings are resources.
- [ ] Forms follow `kmp-form-validation` (`FormField`, `FieldChanged`, validate on first submit).
- [ ] Tests: ViewModel (`kmp-unit-testing`) and screen states (`kmp-ui-testing`).
