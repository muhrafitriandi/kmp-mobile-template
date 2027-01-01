---
name: kmp-compose-architecture
description: |
  Screen-level Compose Multiplatform architecture for this KMP (Android + iOS) project - screen anatomy (ScreenScaffold, StatefulContent over a LoadState, design-system components only), stability and recomposition under strong skipping, state ownership between the ViewModel and Compose-owned holders (LazyListState, SnackbarHostState, rememberSaveable), side effects (ObserveEffects, LifecycleStartEffect, snapshotFlow, rememberUpdatedState), the CompositionLocal rule, lazy layouts, deferred state reads, text input, and screen previews. Use it when structuring a screen, optimizing recomposition, deciding who owns a piece of state, or adding a side effect. For single components see kmp-compose-components; for the Contract, ViewModel and Entry/Screen split see kmp-presentation-mvi. Trigger on "recomposition", "stability", "@Stable", "@Immutable", "strong skipping", "LaunchedEffect", "snapshotFlow", "derivedStateOf", "rememberSaveable", "CompositionLocal", "LazyColumn performance", or "state ownership".
---

# KMP Compose Screen Architecture

All screens are written with **Compose Multiplatform** in `commonMain` of `feature:<name>:presentation` and run on Android and iOS. Imports stay `androidx.compose.*` / `androidx.lifecycle.*`; the Maven artifacts are the JetBrains ones (`org.jetbrains.compose.*`, `org.jetbrains.androidx.lifecycle:*`). Allowed libraries are in **kmp-project-conventions** [Approved stack](../kmp-project-conventions/SKILL.md#7-approved-stack); anything else needs an ADR (`docs/adr/`).

> For the Contract, ViewModel and Entry/Screen split, see **kmp-presentation-mvi**; for building individual components, previews per component and animations inside components, **kmp-compose-components**; for forms, **kmp-form-validation**; for routes, back handling and the `Navigator`, **kmp-navigation**; for structurally different layouts per window size, **compose-adaptive-layouts**; for flows and `ObserveEffects` internals, **kotlin-flows**; for screen tests, **kmp-ui-testing**.

Rules carry a level, so you know which ones are negotiable:

| Tag | Meaning |
|---|---|
| **[Compose]** | General Compose practice: true in any Compose codebase |
| **[KMP]** | What changes because the code must run on Android **and** iOS |
| **[Project]** | A mandatory rule of this project |

How to read its examples:
- **`(live code)`** marks code in `core:presentation` / `core:designsystem` / `core:navigation`, which every project keeps.
- **`articles`** examples (`ArticleListScreen`, `ArticleListUiState`, `ArticleUiModel`, …) come from the reference feature. A project builds its first feature from it, then deletes it; the examples stay valid as the shape to copy. The pattern holds for every feature; the names are the reference feature's.
- Every other name (`LoginUiState`, `ProfileHeader`, …) is **illustrative**.

Versions in use when this skill was last checked: Kotlin 2.4.21, Compose Multiplatform 1.12.2, JetBrains Lifecycle 2.11.0, JetBrains Navigation 3 1.2.0, Coil 3.6.3. Your project's `gradle/libs.versions.toml` is authoritative; never trust a version number from this text.

| API | Artifact (`commonMain`) | Added by |
| --- | --- | --- |
| `Composable`, `remember`, `LaunchedEffect`, `derivedStateOf`, `snapshotFlow` | `org.jetbrains.compose.runtime:runtime` | `cmp.library` |
| `LazyColumn`, `Box`, `Modifier.*`, Compose locals | `org.jetbrains.compose.ui:ui` + `org.jetbrains.compose.foundation:foundation` (bundle `compose-ui`) | `cmp.feature` |
| `SnackbarHostState`, `MaterialTheme` | `org.jetbrains.compose.material3:material3` (`api` of `core:designsystem`) | `cmp.feature` (through `core:designsystem`) |
| `collectAsStateWithLifecycle`, `LocalLifecycleOwner`, `LifecycleStartEffect`, `LifecycleResumeEffect`, `repeatOnLifecycle` | `org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose` | `cmp.feature` |
| `@Preview` (`androidx.compose.ui.tooling.preview.Preview`) | `org.jetbrains.compose.ui:ui-tooling-preview` (`ui-tooling` on the Android runtime classpath only) | `cmp.library` |
| `stringResource`, `Res.string.*` (the module's own generated `Res`) | `org.jetbrains.compose.components:components-resources` | the feature's `build.gradle.kts` (live: `libs.compose.components.resources`); the API is also reachable through `core:designsystem` |
| `RemoteImage` | `:core:presentation`, never Coil itself ([ADR 0037](../../../docs/adr/0037-images.md), Konsist `PlacementTest`) | `cmp.feature` |
| `AppTheme`, tokens (`Spacing`, `ShapeTokens`), `AppIcons`, all components | `core:designsystem` | `cmp.feature` |
| `ObserveEffects`, `UiText.asString()` | `core:presentation` | `cmp.feature` |
| `ScreenScaffold`, `DeviceConfiguration`, `currentDeviceConfiguration()` | `core:designsystem` (`layout`) | `cmp.feature` |

**[KMP]** Adding an `androidx.compose:*` or `androidx.lifecycle:*` Maven coordinate to `commonMain` breaks the iOS build. Only the imports are `androidx.*`.

---

## Principles

**[Project]** The UI is dumb. Composables render state and forward user intentions as `UiEvent`s, nothing more. Screen state lives in the ViewModel; logic lives in the ViewModel, use cases or the data layer. Compose code holds zero business logic and minimal side effects.

What a composable *may* do:
- Choose what to draw from state (`when` over derived flags).
- Resolve text: `stringResource(Res.string.*)`, `UiText.asString()`, a string resource with format arguments built from UI-model fields.
- Hold Compose-owned UI state (scroll, focus, snackbar host; [State ownership](#state-ownership)).

What it may not do: format dates, amounts or numbers, filter or sort lists, decide where to navigate, call a use case. Formatting happens in `mapper/` (`toUiModel()`), decisions in the ViewModel (**kmp-presentation-mvi**).

---

## Screen anatomy

Each screen is an `internal` stateful `<Screen>Entry` (ViewModel, `Navigator`, effects) and an `internal` stateless `<Screen>Screen` (**kmp-presentation-mvi** [Entry](../kmp-presentation-mvi/SKILL.md#entry-stateful-and-screen-stateless) and Screen). Inside the Screen:

```kotlin
// feature/articles — list/ArticleListScreen.kt (live code)
@Composable
internal fun ArticleListScreen(state: ArticleListUiState, onEvent: (ArticleListUiEvent) -> Unit) {
    ScreenScaffold(
        topBar = {
            TopBar(
                title = stringResource(Res.string.articles_list_title),
                actions = { ArticleListMenu(open = state.menuOpen, onEvent = onEvent) },
            )
        },
    ) { contentPadding ->
        Column(Modifier.fillMaxSize()) {
            SearchField(
                query = state.search.query,
                onQueryChange = { onEvent(ArticleListUiEvent.SearchChanged(it)) },
                placeholder = stringResource(Res.string.articles_search_placeholder),
                trailing = SearchTrailing.Clear,
                modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.L, vertical = Spacing.S),
            )
            if (state.search.isActive) {
                SearchResults(state.search, contentPadding, onEvent)
            } else {
                ArticleFeed(
                    paging = state.articles,
                    contentPadding = contentPadding,
                    // … onRefresh, onLoadMore, onArticleClick
                )
            }
        }
    }
}
```

- **[Project]** The signature is `(state, onEvent)`. No ViewModel, no `Navigator`, no navigation lambdas, no `SnackbarHostState`: messages are shown by `UserMessageHost` at the app root (**kmp-presentation-mvi** [User messages](../kmp-presentation-mvi/SKILL.md#user-messages)).
- **[Project]** Build screens from `core:designsystem` components (`TopBar`, `MessageBar`, `EmptyState`, `Skeleton`, `PullToRefresh`, `ListRow`, `InputField`, `LoadingOverlay`, …) and tokens (`Spacing`, `ShapeTokens`, `MaterialTheme.colorScheme`). Raw Material 3 is allowed only where the design system has no wrapper (`Text`). Every screen's frame is `ScreenScaffold`, never Material's `Scaffold` (Konsist `screens_useScreenScaffold_neverMaterialScaffold`). The `core:presentation` building blocks that bind state to those components are used as they are: `StatefulContent` (a `LoadState`), `PagedLazyColumn` (a paged list). Need a missing component? Add it to the spec and `core:designsystem` (**kmp-compose-components**), not inside the feature.
- **[KMP]** Both apps draw edge to edge (`enableEdgeToEdge()` in `MainActivity`, then `SystemBarsFollowTheme` with fully transparent bars; `.ignoresSafeArea()` in `ContentView.swift`). `ScreenScaffold` handles the insets one way for every screen: the content starts below the `TopBar` (which pads itself below the status bar), clear of the side cutouts, and shrinks above the keyboard, so forms need no `imePadding()`. At the bottom, Android's navigation bar (gesture and 3-button alike) shows the theme's background and the content ends above it; on iPhone the content reaches behind the home indicator. A `BottomSheet` colors the bar like itself. Nobody sets a bar's color: Android 15 ignores it.
- **[Project]** The content lambda gets that bottom area as `contentPadding`. A list or a scrolling column puts it **inside** its scroll, so it scrolls behind the home indicator and its last item still ends above it: `LazyColumn(contentPadding = contentPadding)`, `PagedLazyColumn(contentPadding = PaddingValues(top = Spacing.S, bottom = Spacing.S + contentPadding.calculateBottomPadding()))`, `Modifier.verticalScroll(…).padding(contentPadding).padding(Spacing.L)` (live: the five sample screens). Content that doesn't scroll pads by it. Never `Modifier.padding(contentPadding)` on the scrolling container itself: the content would stop above the home indicator. A floating button goes in `ScreenScaffold(floatingButton = …)`, which keeps it above the bar and the keyboard. A screen without a frame (full-screen media) applies `Modifier.safeDrawingPadding()` itself.
- **[Project]** Content that loads is a `LoadState` handed to `StatefulContent`, which draws loading, empty and error the same way in every screen; the Screen passes the texts and draws only the content slot. No Screen writes its own `when` over loading / error / empty flags, or its own full-screen message composable. Secondary work (pull to refresh, load-more footers) is drawn inside the content slot from the UiState's flags. The loading slot is a skeleton of the real rows: `StatefulContent`'s default is `ListRow` placeholders; a list of other rows passes `loading = { Skeleton { shimmer -> … } }` with its own row in its placeholder mode (live: `ArticleListSkeleton`; **kmp-compose-components**, Loading placeholders).
- **[Compose]** Split the screen into `private` sub-composables in the same file (`ArticleList`, `ArticleRow`, `ArticleContent`). Each takes the narrowest parameters it needs (`article: ArticleUiModel`, `onClick: () -> Unit`), not the whole state, unless it really reads most of it.
- **[Project]** No magic numbers: file-level `private const val` / `private val` (live: `ThumbnailSize = 56.dp`, `IMAGE_ASPECT_RATIO`; `LOAD_MORE_THRESHOLD` in `PagedLazyColumn`), or design tokens.
- **[Compose]** Every screen-level root takes the full size it is given (`fillMaxSize()`); sizes inside follow **kmp-compose-components** [Sizing](../kmp-compose-components/SKILL.md#sizing).

---

## Stability & recomposition

**[Compose]** Strong skipping is on by default since Kotlin 2.0.20 (this project uses a newer Kotlin), with no opt-in:
- A composable with **unstable** parameters can still be skipped; unstable values are compared by instance (`===`), stable ones by `equals`.
- Lambdas are memoized automatically (`onClick = { onEvent(ArticleListUiEvent.ArticleClicked(article.id)) }`), so no `remember { }` around lambdas. A bound reference like `onEvent = viewModel::onEvent` is also safe: two references to the same function on the same ViewModel instance are `equals`, and the ViewModel instance doesn't change while the entry is on screen.
- `StateFlow` already drops a new state that `equals` the old one, so the Screen doesn't recompose for no-op updates.

**[Project]** Which annotation goes where:

| Type | Annotation | Why |
| --- | --- | --- |
| UI model `<Model>UiModel` (live `ArticleUiModel`) | `@Immutable` | All `val`s, never mutated; passed to many row composables, so `equals` skipping pays off |
| `UiText`, `FormState<K>` / `FieldState`, `LoadState<T>`, `UserMessage` (live, `core:presentation`) | `@Immutable` | Same: small value types used everywhere. `LoadState` makes the `UiState` that holds a list stable too: the reports showed `ArticleListUiState` *runtime* with a `List` field, stable with `LoadState<List<…>>` |
| Design-system style/config classes (live: `ListRowColors`, `TopBarColors`, …) | `@Immutable` | **kmp-compose-components** |
| `<Screen>UiState` (live `ArticleListUiState`) | none | A new instance arrives on every real change anyway; `StateFlow` dedupes equal ones. Children get narrow parameters, not the state |
| A class with snapshot-backed mutable properties (`var x by mutableStateOf(…)`), e.g. a design-system state holder | `@Stable` | That is what `@Stable` promises: changes are observable by Compose |

- **[Compose]** Never put `@Stable` or `@Immutable` on a class that is actually mutated outside the snapshot system: Compose would skip and show stale UI.
- **[Compose]** `List`, `Set`, `Map` stay plain Kotlin collections in UI models and state. **[Project]** `kotlinx.collections.immutable` is **not** in the approved stack; adding it needs an ADR. A `List` parameter is compared by instance, and `copy()` keeps the same list instance unless that field changed, so skipping still works.
- **[Compose]** Read state as late and as low as possible: a value read in the Screen recomposes the whole Screen; read inside the child that needs it, or inside a lambda ([Animations & deferred reads](#animations--deferred-reads)).
- **[Project]** Diagnose with Android Studio's Layout Inspector (recomposition counts) on a debug build. For stability, use the Compose compiler reports: `./gradlew compileAndroidMain -Pcompose.reports=true` writes `<module>/build/compose-compiler/` (**kmp-build-logic**). Read `*-classes.txt` for `unstable class` and `*-composables.txt` for a `restartable` function that isn't `skippable`.
- **[Project]** There is no stability config file. Add one only when a report shows an unstable class that causes real recomposition (Layout Inspector counts), never just to turn report lines green. The baseline (2026-12-08) has all 228 restartable composables skippable; Phase 28 (2026-12-12) added `LoadState`, `UserMessage`, `StatefulContent`, `PagedLazyColumn` and `UserMessageHost` with no unstable parameter and no non-skippable composable in `core:presentation`, both features or `:composeApp`. The unstable classes are ViewModels, the Activity, `BackStackNavigator` and `AppearanceUiState`; Compose never compares any of them as a parameter, or compares them by instance.

---

## State ownership

| State | Owner | How |
| --- | --- | --- |
| Anything the screen shows or decides on: data, loading flags, errors, form input, dialog/sheet visibility, selection | ViewModel | `<Screen>UiState` in `MviViewModel.state`, changed only by `updateState { copy(…) }` (**kmp-presentation-mvi**) |
| Short input that should survive process death on Android (iOS loses it) | ViewModel | `SavedStateHandle` (**kmp-presentation-mvi** [Process death](../kmp-presentation-mvi/SKILL.md#process-death)) |
| Input that must survive it on both | a store in the data layer | `createTemporary` (**kmp-data-layer** [What survives](../kmp-data-layer/SKILL.md#what-survives-when-the-user-leaves)) |
| Compose-owned holders: `LazyListState`, `ScrollState`, `PagerState`, `FocusRequester`, interaction sources | the composable that uses it | `rememberLazyListState()`, `rememberScrollState()`, `remember { FocusRequester() }` |
| `SnackbarHostState` | `UserMessageHost` at the app root | its own `remember { SnackbarHostState() }`; screens own none (**kmp-presentation-mvi** [User messages](../kmp-presentation-mvi/SKILL.md#user-messages)) |
| Purely visual state with no meaning outside one component (focus highlight, press animation) | the component | **kmp-compose-components** [No Local State](../kmp-compose-components/SKILL.md#no-local-state) |

```kotlin
// Acceptable — Compose-owned UI state (live: ArticleList, ArticleContent)
val listState = rememberLazyListState()
Column(modifier.verticalScroll(rememberScrollState())) { … }

// Reacting to Compose-owned state with derivedStateOf (illustrative)
val showScrollToTop by remember(listState) {
    derivedStateOf { listState.firstVisibleItemIndex > SCROLL_TO_TOP_THRESHOLD }
}
```

- **[Project]** Never `remember { mutableStateOf(…) }` or `rememberSaveable` for screen state. "Is the dialog open?" is state in the UiState; closing it is an event.
- **[Compose]** `derivedStateOf` only when **Compose-owned** state drives a value that changes less often than its input (scroll index → a Boolean). If the input is UiState, make it a computed property on the UiState instead (live: `isInitialLoading`, `isEmpty`, `hasMore`).
- **[Project]** `rememberSaveable` (for a Compose-owned value that must survive rotation, e.g. a tab index purely for layout) is scoped per back-stack entry by `rememberSaveableStateHolderNavEntryDecorator` in `NavigationHost` (live, `core:navigation`); it is cleared when the entry is popped. Saved values must be saveable on both platforms: primitives, `String`, or a custom `Saver`; never `Parcelable`.
- **[Project]** Collect ViewModel state only in the Entry, lifecycle-aware:

```kotlin
// import androidx.lifecycle.compose.collectAsStateWithLifecycle
val state by viewModel.state.collectAsStateWithLifecycle()
```

**[KMP]** This is lifecycle-aware on iOS too: Compose Multiplatform maps the iOS view controller and app lifecycle onto `Lifecycle` (`ON_STOP` when the app goes to the background, `ON_START` when it returns). Plain `collectAsState()` keeps collecting in the background; it is used only in UI test hosts (**kmp-ui-testing**).

---

## Side effects

**[Project]** Avoid side effects in composables. If the ViewModel can handle it through a `UiEvent` (start loading, react to a value, validate), do that. Remaining effects are one of:

| Need | Use |
| --- | --- |
| Collect the ViewModel's one-off effects | `ObserveEffects(viewModel.effects) { … }` in the Entry (live code, `core:presentation`) |
| React to Compose-owned state (scroll position, focus) | `LaunchedEffect(holder) { snapshotFlow { … }.distinctUntilChanged().collect { onEvent(…) } }` |
| Do something on screen start/stop or resume/pause | `LifecycleStartEffect` / `LifecycleResumeEffect` (`lifecycle-runtime-compose`) |
| Register and unregister a callback | `DisposableEffect(key) { …; onDispose { … } }` |
| A platform action (open URL, copy, haptics) | a Compose local or a Koin interface, called from the Entry on an effect (below) |

**[Compose]** Extract every effect into a dedicated, named composable so the Screen reads as layout:

```kotlin
// core/presentation — paging/PagedLazyColumn.kt (live code)
@Composable
private fun LoadMoreNearTheEnd(
    state: LazyListState,
    canLoadMore: Boolean,
    onLoadMore: () -> Unit,
) {
    val currentCanLoadMore by rememberUpdatedState(canLoadMore)
    val currentOnLoadMore by rememberUpdatedState(onLoadMore)
    LaunchedEffect(state) {
        // canLoadMore is part of the key: a list that may load again (an error retried, a refresh done) asks once more.
        snapshotFlow { Triple(state.layoutInfo.totalItemsCount, state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1, currentCanLoadMore) }
            .distinctUntilChanged()
            .filter { (total, lastVisible, can) -> can && total > 0 && lastVisible >= total - 1 - LOAD_MORE_THRESHOLD }
            .collect { currentOnLoadMore() }
    }
}
```

`canLoadMore` is part of the snapshot key, so a list that may load again (an error retried) asks once more. The ViewModel still guards the event (`launchSingle` and `hasMore`), so a duplicate `LoadMore` is harmless.

Lifecycle reactions (illustrative): tell the ViewModel, don't do the work here. `ON_START` also fires on every return from another screen and every time the app comes back to the foreground (both platforms), so the ViewModel's answer must be cheap and safe to repeat. Live: `ArticleListEntry` sends `ScreenStarted`, and `ArticleListViewModel` answers with an if-stale refresh (no request while the list is fresh; the first start joins the opening refresh through `launchSingle`).

```kotlin
// import androidx.lifecycle.compose.LifecycleStartEffect
@Composable
private fun TrackVisibility(onEvent: (DashboardUiEvent) -> Unit) {
    LifecycleStartEffect(Unit) {
        onEvent(DashboardUiEvent.ScreenStarted)
        onStopOrDispose { onEvent(DashboardUiEvent.ScreenStopped) }
    }
}
```

For other lifecycle events, observe directly:

```kotlin
// import androidx.lifecycle.compose.LocalLifecycleOwner (multiplatform),
// NOT androidx.compose.ui.platform.LocalLifecycleOwner (deprecated, Android-only)
@Composable
private fun ObserveLifecycleEvent(event: Lifecycle.Event, onEvent: () -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnEvent by rememberUpdatedState(onEvent)
    DisposableEffect(lifecycleOwner, event) {
        val observer = LifecycleEventObserver { _, e -> if (e == event) currentOnEvent() }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}
```

- **[Compose]** Keys: an effect restarts when a key changes. Key on what the effect reads (`listState`, `lifecycleOwner`), never on a lambda; wrap callbacks a long-running effect calls in `rememberUpdatedState` (as `ObserveEffects` does). `LaunchedEffect(Unit)` runs every time the composable enters composition: in `NavDisplay` a screen leaves composition when another entry is pushed on top, so the effect runs again when the user comes back. Work that must happen once per screen belongs in the ViewModel's `init`.
- **[Compose]** Never launch work in the composition body or call `onEvent` during composition: it runs on every recomposition.
- **[Project]** Never collect flows or call suspend functions from a Screen except through these effect composables. `rememberCoroutineScope()` is for UI-only animations or `snackbarHostState`/scroll calls triggered by a click, never for business work.

### Platform actions

**[KMP]** `LocalContext`, `LocalConfiguration`, `LocalView` and `androidx.activity.compose.*` (`BackHandler`, `rememberLauncherForActivityResult`) do not exist in `commonMain`. Never branch on the platform inside a composable. In order of preference:

1. **`ExternalActions` from `core:platform`** to hand the user to another app: open a URL (only `https`, `http`, `mailto`, `tel`), share text, open or share a file (`openFile`, `shareFile`, [ADR 0043](../../../docs/adr/0043-receiving-files.md)), open the app's settings or a page of the system's (`openSystemSettings`). The ViewModel gets it by injection and calls it from the event handler, so a ViewModel test checks the call with `FakeExternalActions` (live: `ArticleDetailViewModel` opens the article on its site and shares it, [ADR 0022](../../../docs/adr/0022-core-platform.md)). Don't open links with `LocalUriHandler`: it accepts any scheme and can't be tested from the ViewModel.
2. **A common Compose local** for what stays inside the screen, read in the Entry and used when the matching effect arrives: `LocalClipboard`, `LocalHapticFeedback`, `LocalFocusManager`, `LocalSoftwareKeyboardController`.
3. **An interface** in the feature (or in `core:platform` once a second feature needs it), implemented in `androidMain` / `iosMain` and bound with Koin (**kmp-di-koin**). The ViewModel calls it, or a use case when it returns data.
4. **`expect`/`actual`** only for a tiny stateless function that needs no dependencies.

### Asking for a permission

**[Project]** First look for a way without one: the system's pickers need none. `core:notification` has the only one so far ([ADR 0045](../../../docs/adr/0045-core-notification.md)); a new one is asked for the same way.

- **Ask at the moment it is needed:** the user tapped "Remind me", so the question explains itself. Never at the first start: a no is hard to take back, because the system soon stops asking.
- **The Entry holds the question** and asks from an effect: `val permission = rememberNotificationPermission { viewModel.onEvent(NotificationsAnswered(it)) }`, then `permission.request()`. When the user has allowed it before, the answer comes at once.
- **After a no:** a message says what won't work, with "Settings" as its action (`ExternalActions.openAppSettings`). The rest of the screen keeps working, and the next tap asks again: nothing about the answer is stored, because the user can change it in the settings at any time.

### Asking for the phone's owner

**[Project]** `rememberUnlock` from `core:unlock` asks for the phone's owner in the way the feature's `UnlockPolicy` allows: `BIOMETRIC_OR_SCREEN_LOCK` (fingerprint, face or the phone's passcode) or `BIOMETRIC_ONLY` ([ADR 0046](../../../docs/adr/0046-core-unlock.md)). Held by the Entry and asked from an effect, like a permission: `unlock.request(reason)`, then `UnlockResult` goes to the ViewModel as an event. Live: `PrivateNoteHomeEntry` and its ViewModel.

- **Closed is the default:** the state starts closed, is never saved with `saveInHandle`, and closes again when the screen is left (`LifecycleStartEffect`, `onStopOrDispose`).
- **Load after the answer,** not before: what was never read can't show for a moment.
- **`BIOMETRIC_ONLY` needs another way in** (the account's password). Show its button only while `unlock.isReady()`, read again in `LifecycleStartEffect`. It isn't a login by itself: that also needs a token only the fingerprint or face releases (ADR 0046).
- **`NO_SCREEN_LOCK` and `NO_BIOMETRICS` aren't a yes.** Each is a state of the screen, not a message that disappears: say what the phone misses, with a button to its page: `SystemSettingsPage.ScreenLock` or `SystemSettingsPage.Biometrics` (iOS opens no such page, so `openAppSettings` is the fallback). Leaving the screen resets it, so the user can try again when they come back.
- **`UNAVAILABLE` gets a message** and another try. After `REFUSED` say nothing.
- **Don't ask for the kind** (fingerprint or face), and don't make enrolling one a condition: the passcode or the other way in is enough, and the system picks the sensor.
- **It protects the screen, not the data.** What must stay unreadable is also stored encrypted (**kmp-data-layer**). Make its route a `SensitiveRoute` too, which keeps it out of screenshots (Android) and the list of recent apps (**kmp-navigation**).

### Notifications

**[Project]** `Notifications` from `core:notification` shows one now (`show`), at a time (`schedule`), or takes it back (`cancel`), without a server. The ViewModel gets it by injection; tests use `FakeNotifications`. Live, with the question for the permission: `RemindersHomeViewModel` and its Entry.

- **The id is what it is about** (`article-7`): the next one with the same id takes its place, so a reminder is moved, not doubled.
- **The texts are ready to read** when they are handed over, in the user's language: the app may not run when they show. They are on the lock screen, so never a secret.
- **A picture is optional** (`image`): a `LocalFile` from `FileDownloads` or `PickedFiles`, so download it before you schedule. JPEG or PNG, up to 10 MB. The module keeps its own copy until the notification shows; without a readable picture the texts show alone. It is on the lock screen too: never a private one.
- **The link opens the screen,** also when the app was closed: the feature's own deep link (**kmp-navigation** [Deep links](../kmp-navigation/SKILL.md#platform-behavior)). A tap needs no code of its own.
- **Up to three buttons** (`actions`), each with one to three words from the app's strings. `NotificationAction.Open(label, link)` opens a screen. `NotificationAction.Run(label, handler, argument)` does something without opening the app, also when it is closed: bind an `internal @Factory` `NotificationActionHandler` in `presentation/notification/` with the `id` the button names. It calls one use case, ends within 20 seconds and may run twice. Work that needs the network goes on as a background task or a pending write. It gets the notification without its picture. Live: `ReminderActions.kt`.
- **A button also works on the lock screen:** `needsUnlock = true` for anything that deletes, pays or sends.
- **The sound belongs to the topic** (`NotificationTopic.sound`, [ADR 0047](../../../docs/adr/0047-notification-sounds.md)): `Default`, `Silent` or `Custom(BundledSound.…)`. A new one: a PCM WAV of less than 30 seconds in `core/notification/src/androidMain/res/raw`, an entry in `BundledSound` with the file's name, and its line in `NotificationSounds.android.kt`. The iOS app takes the same file. Never rename one after release.
- **Another sound for a released topic** needs a higher `version` too, or only new installs hear it. Who changed the topic in Android's settings keeps their choice. Never play a sound yourself.
- **A reminder, not an alarm clock:** Android may be hours late while the phone lies unused.
- **It can be refused** (`NotificationError.NotAllowed`): the user may turn notifications off after saying yes.

### Web pages in the app

**[Project]** The user picks a file with the system's own picker, never with a storage permission ([ADR 0038](../../../docs/adr/0038-files.md)). The Entry holds `val picker = rememberFilePicker { viewModel.onEvent(PhotoPicked(it)) }` and opens it from an effect (`picker.pick(PickableFiles.Photo)`). The ViewModel calls `PickedFiles.keep(picked, maxSizeBytes)`, which copies the file into the app and gives a `LocalFile` or a `PickedFileError`; tests use `FakePickedFiles`. Pass the `LocalFile` on, never the `PickedFile`: its address stops working. `RemoteImage` shows it by its `path`. Live: the photo in the registration sample (`CreateProfileViewModel`), which is sent as soon as it is picked and saved with the profile.

**[Project]** A page inside the app is a `WebPage` from `core:webview` ([ADR 0035](../../../docs/adr/0035-core-webview.md)); any other page opens in the browser through `ExternalActions`. No feature uses a platform's web view (Konsist: `PlacementTest`). Live, to copy from: `feature/webpages` (`SiteEntry` a website, `FeedbackEntry` a page that talks to the app).

- The ViewModel injects `WebSites` and turns the URL into a `WebAddress`: `sites.address(url)` returns `WebPageError.SITE_NOT_ALLOWED` for anything outside `<ENV>_CORE_WEBVIEW_ALLOWED_SITES_STRING` (`help.example.com, *.example.com`, or `none`). The address goes into the `UiState`; a screen can't build one itself. In a ViewModel test: `WebSites.parse("help.example.com")`.
- The Screen shows `WebPage(address, loading = { … }, failed = { retry -> … })` with design-system components in both slots. `onExternalLink` sends an event, and the ViewModel calls `ExternalActions.openUrl`.
- **Configure it per environment** in `env.properties`: `DEV_CORE_WEBVIEW_ALLOWED_SITES_STRING=help-dev.example.com`, the same for `QA_` and `PROD_`. A value that isn't a host name or a site's plain address stops the app at start-up. The module depends on `projects.core.webview`, and on `projects.core.platform` for links that leave.
- A page that ships with the app: the ViewModel injects `BundledPages` and calls `read { Res.readBytes("files/feedback.html") }`, with the HTML in the feature's `composeResources/files`. In a test: `BundledPages { bundledPage("<p>Hi</p>") }`. It needs no entry in the list and no network. Texts, user data and colors reach it as messages, never by building HTML from them.
- The web view is a slot of the Screen (`page: @Composable (WebAddress) -> Unit`), filled by the Entry: previews and iOS UI tests can't hold a platform's view.
- Scripts are off. Pass `javaScript = true` only for a page that doesn't work without them. Files on the device are never readable.
- Messages between the page and the app: `val bridge = rememberWebBridge<FromPage, ToPage> { onEvent(…) }`, passed as `bridge` (which turns scripts on). Both are `@Serializable` sealed interfaces with a `@SerialName` per message; keep them in the feature's `presentation`. The app answers from an effect with `bridge.send(…)`. The page uses `appBridge.onmessage` and `appBridge.postMessage(JSON.stringify({ type: "ready" }))`, and speaks first. A message is what a page claims, not a proof: a payment is confirmed by the backend, never by the page.
- Put only hosts you control in the list. What such a page embeds from elsewhere (a video) is the site's own choice.

Back handling inside a screen (unsaved changes) and system back: **kmp-navigation** (the multiplatform back handler, not yet in the catalog until a module needs it).

### CompositionLocal

**[Project]** Features and screens never define a `CompositionLocal`: pass data as parameters, dependencies through Koin. The sanctioned exceptions are infrastructure: `LocalExtendedColors` inside `AppTheme` (`core:designsystem`, `internal`, live), `LocalLaunchScreenHolds` (`core:presentation`, live: the app shell provides it and `StatefulContent` reads it, ADR 0023), `LocalHostViewController` (`:composeApp` iosMain, `internal`, live: the view controller `MainViewController` shows the app in, so the status bar follows the app's theme only in the app, never in a UI test, which has none), the private one in `InLanguage` (`:composeApp`, live: nothing reads it, its change draws every text again, ADR 0039) and the app-root `ViewModelStoreOwner` for a shared flow ViewModel (**kmp-navigation** [Sharing a ViewModel between screens](../kmp-navigation/SKILL.md#sharing-a-viewmodel-between-screens)). Reading built-in locals (`MaterialTheme`, `LocalDensity`, …) is fine.

---

## Lazy layouts

```kotlin
// feature/articles — list/ArticleListScreen.kt (live code, abridged)
@Composable
internal fun ArticleList(
    articles: List<ArticleUiModel>,
    isLoadingMore: Boolean,
    endReached: Boolean,
    loadMoreError: UiText?,
    contentPadding: PaddingValues,
    onLoadMore: () -> Unit,
    onArticleClick: (Long) -> Unit,
) {
    PagedLazyColumn(
        items = articles,
        key = { it.id },
        isLoadingMore = isLoadingMore,
        endReached = endReached,
        onLoadMore = onLoadMore,
        loadMoreError = loadMoreError,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = Spacing.S, bottom = Spacing.S + contentPadding.calculateBottomPadding()),
        // … endOfList: the end-of-feed line
    ) { article ->
        ArticleRow(article) { onArticleClick(article.id) }
    }
}

// core/presentation — paging/PagedLazyColumn.kt (live code: the list and its footers)
    LazyColumn(modifier, state = state, contentPadding = contentPadding) {
        items(items, key = key, itemContent = itemContent)
        when {
            isLoadingMore -> item(key = FooterKeys.LOADING) {
                Box(Modifier.fillMaxWidth().padding(Spacing.L), contentAlignment = Alignment.Center) { ProgressRing(determinate = false) }
            }

            loadMoreError != null -> item(key = FooterKeys.ERROR) {
                InlineBanner(
                    message = loadMoreError.asString(),
                    tone = StatusTone.Error,
                    icon = AppIcons.CloudOff,
                    primaryActionLabel = stringResource(Res.string.common_retry),
                    onPrimaryActionClick = onRetryLoadMore,
                    modifier = Modifier.fillMaxWidth().padding(Spacing.L),
                )
            }

            endReached && endOfList != null -> item(key = FooterKeys.END, content = endOfList)
        }
    }
}
```

- **[Compose]** Give items a `key` when there is an obvious, stable, unique identifier (a domain id). Keys keep scroll position and item state when the list changes. Don't invent one (an index is not a key; an unclear "maybe unique" field is worse than none). Keys must be saveable on both platforms (`Long`, `Int`, `String`); duplicate keys crash.
- **[Project]** A paged list is `PagedLazyColumn` (`core:presentation`): it owns the end trigger and the footers. A feature never writes its own load-more `snapshotFlow`.
- **[Compose]** Fixed extra rows (footer, header) get a constant key that can't collide with item ids (`FooterKeys.LOADING`).
- **[Compose]** Mixed row types (headers + items + ads) pass `contentType` so rows are reused only for the same layout.
- **[Compose]** Rows take a UI model and a lambda (`ArticleRow(article, onClick)`), never the whole state. A picture from a URL is a `RemoteImage` with a fixed size (`ThumbnailSize`), so rows don't jump when it arrives; it draws the loading and the failed state itself (a shimmer, or a fallback icon that scales with the size and stays while a failed picture is tried again), and a decorative one has `contentDescription = null`. In a list, `PreloadImages(listState, items, size) { it.imageUrl }` next to it loads the next rows' pictures early, and goes on when the user scrolls past one.
- **[Project]** Judge scrolling on a release build (`./gradlew :androidApp:installDevRelease`), never on debug: Android compiles a debug build's code while the list scrolls, so it freezes where release doesn't (KMP-5907). To compare two versions, measure instead of looking: `bash scripts/benchmark.sh scroll` (**kmp-build-logic**, "Baseline profiles").
- **[Compose]** Scroll-driven events (load more, "scroll to top" visibility) read `LazyListState` inside `snapshotFlow` or `derivedStateOf`, never `listState.layoutInfo` directly in composition (that recomposes on every scroll frame).
- **[Compose]** Never nest a vertically scrolling lazy list inside `verticalScroll`; use one `LazyColumn` with `item { }` sections. A short, fixed detail screen uses `Column(Modifier.verticalScroll(rememberScrollState()))` (live `ArticleContent`).
- Paging, and what stops a page from loading twice: **kmp-data-layer** [Paging](../kmp-data-layer/SKILL.md#paging) and **kmp-presentation-mvi** [Paged lists](../kmp-presentation-mvi/SKILL.md#paged-lists).

---

## Animations & deferred reads

**[Compose]** Animate below the composition phase. Read animated values inside lambdas that run during layout or draw:

- **`Modifier.graphicsLayer { }`**: alpha, scale, rotation, translation.
- **`Modifier.offset { IntOffset(…) }`** (the lambda form): position.
- **`Canvas` / `drawBehind { }`**: custom drawing.
- **`animate*AsState` / `Animatable` + one of the above**.

```kotlin
// Good — the delegated value is read inside graphicsLayer (draw phase), no recomposition per frame
val alpha by animateFloatAsState(if (state.isHighlighted) 1f else 0.4f)
Box(Modifier.graphicsLayer { this.alpha = alpha })

// Bad — Modifier.alpha(…) reads the value during composition: recomposes every frame
Box(Modifier.alpha(alpha))
```

**[Compose]** Deferred state reads: when a custom modifier or child takes a fast-changing value, accept a lambda (`() -> T`) and read it in the layout/draw lambda:

```kotlin
// Good — deferred read: the value is read in the layout phase
fun Modifier.slideBy(offsetPx: () -> Float) = offset { IntOffset(x = offsetPx().roundToInt(), y = 0) }

Box(Modifier.slideBy { swipeOffset.value })   // swipeOffset: Animatable<Float, AnimationVector1D>

// Bad — immediate read: every new value recomposes the caller
fun Modifier.slideBy(offsetX: Dp) = offset(x = offsetX)

Box(Modifier.slideBy(with(LocalDensity.current) { swipeOffset.value.toDp() }))
```

- **[Compose]** Visibility and size changes that are part of the layout (`AnimatedVisibility`, `animateContentSize`, `Crossfade`, `AnimatedContent`) are fine; their state is the UiState flag (`AnimatedVisibility(visible = state.isLoadingMore)`).
- **[Project]** Endless animations (shimmer, spinners) live in `core:designsystem` components; screens don't hand-roll them. UI tests pause them with `mainClock.autoAdvance = false` (**kmp-ui-testing**).
- Component-level animation rules: **kmp-compose-components** [Animations](../kmp-compose-components/SKILL.md#animations).

---

## Text input

**[Project]** Text input state lives in the ViewModel. Every change dispatches an event; the Screen renders `state` back into the field. Use the design-system fields (`InputField`, `PasswordField`, `SearchField`, `PhoneField`, `CurrencyField`, `CodeInput`), never a raw Material `TextField`. Forms use one `FormState` and one `FieldChanged(field, value)` event (**kmp-form-validation**):

```kotlin
// Illustrative, the pattern from kmp-form-validation
val username = state.form[LoginField.USERNAME]
InputField(
    value = username.text,
    onValueChange = { onEvent(LoginUiEvent.FieldChanged(LoginField.USERNAME, it)) },
    label = stringResource(Res.string.login_username_label),
    supportingText = username.visibleError?.asString(),
    isError = username.visibleError != null,
)
```

- **[Project]** `FieldState.text` is always what the user typed: normalizers (`Normalize.trim()`) shape only the parsed value the form submits, so validation never rewrites the field under the cursor.

- **[Project]** Update the field's value **immediately and unconditionally**: `onEvent` → `updateState { copy(…) }` right away, on the main thread. `collectAsStateWithLifecycle` delivers the new value through a main-thread dispatch, normally before the next frame, so the cursor and IME composition stay stable. Never update the value after a `delay`, inside a `launch`, or after a use-case call, and never reject or rewrite keystrokes asynchronously: that is what makes the cursor jump or characters disappear. Debounce side work (search requests) in the ViewModel while the value itself updates at once.
- **[Project]** How the design-system fields cope (live `rememberTextFieldValue` in `InputFieldCore.kt`): each field keeps its own `TextFieldValue` (cursor and selection) and uses it while the `value` from state equals its text. When the state text differs (a reset, or a value the ViewModel rewrote), the field takes the new text and moves the cursor to the end. So a ViewModel that rewrites input (trimming, masking) moves the cursor; do that formatting in a design-system field (as `PhoneField`, `CurrencyField` do), not in `onEvent`.
- **[Compose]** Known limit of the `value` / `onValueChange` + `StateFlow` pattern: under heavy main-thread load the dispatch can land after a frame, and fast typing can lose a character. If a field shows that, the fix is a design-system change (a `TextFieldState`-based field), not `remember` state in the screen; propose it through **kmp-compose-components**.
- The ViewModel optionally saves the value to `SavedStateHandle` (**kmp-presentation-mvi** [Process death](../kmp-presentation-mvi/SKILL.md#process-death)). Passwords never.

---

## Navigation & adaptive layouts

- **[Project]** Screens run inside `NavigationHost` (`core:navigation`, live). Each back-stack entry gets its own `ViewModelStore` (`rememberViewModelStoreNavEntryDecorator`): `koinViewModel()` in the Entry returns a ViewModel scoped to that entry, cleared when it is popped. Each entry also gets its own saveable state (`rememberSaveableStateHolderNavEntryDecorator`).
- **[Project]** The Screen never navigates. Every navigation goes `UiEvent` → ViewModel → `UiEffect` → `Navigator` in the Entry (**kmp-presentation-mvi** [When to use an effect](../kmp-presentation-mvi/SKILL.md#when-to-use-an-effect-and-when-not), **kmp-navigation**).
- **[Compose]** Responsive sizing (`fillMaxWidth()`, `widthIn(max = …)`, `weight`) stays in the screen. When the **structure** must change per window size (list + detail side by side, a centered card on tablets), branch on `currentDeviceConfiguration()` / `DeviceConfiguration` (`core:presentation`, live) as **compose-adaptive-layouts** describes. Never read the screen size from a platform API.

---

## Screen previews

**[Project]** One `@Preview` per state the Screen can be in, `private`, next to the Screen in `commonMain`, named `<Screen><State>Preview`, with `@PreviewWrapper(AppPreviewWrapper::class)` so colors are fixed and reproducible (Konsist forbids an inline theme in a preview), built from hand-written `UiState`s with realistic sample data:

```kotlin
// feature/articles — list/ArticleListScreen.kt (live code)
internal val SampleArticles = listOf(
    ArticleUiModel(1, "Starship clears its 12th flight", "The booster was caught again.", null, "SpaceNews", LocalDate(2026, 12, 3), "https://example.com/1"),
    ArticleUiModel(2, "Artemis crew names its capsule", "A name for the next lunar flight.", null, "NASA", LocalDate(2026, 12, 2), "https://example.com/2"),
)

@PreviewScreenSizes
@PreviewFontScale
@PreviewLightDark
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ArticleListContentPreview() {
    ArticleListScreen(ArticleListUiState(articles = PagingState(items = LoadState.Content(SampleArticles), isLoadingMore = true)), onEvent = {})
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ArticleListLoadingPreview() {
    ArticleListScreen(ArticleListUiState(articles = PagingState(isRefreshing = true)), onEvent = {})
}

// … ArticleListEmptyPreview, ArticleListEndPreview, ArticleListLoadMoreErrorPreview, ArticleListErrorPreview
```

- **[Project]** The **content** state gets `@PreviewScreenSizes` + `@PreviewFontScale` + `@PreviewLightDark`: phone to desktop widths, large text and dark mode, where layouts break. The other states (loading, empty, error) keep one plain `@Preview`.

- **[KMP]** `import androidx.compose.ui.tooling.preview.Preview`. Android Studio renders previews through the Android target; iOS ships nothing extra (`cmp.library`, **kmp-build-logic**).
- Previews render the **Screen**, never the Entry (no ViewModel, no Koin). Sample UI models shared by several screens of a feature are an `internal val` in one file (live `SampleArticles`, reused by `ArticleDetailScreen`'s previews).
- The same states are what the Screen's UI tests render (**kmp-ui-testing** [Stateless screen](../kmp-ui-testing/SKILL.md#stateless-screen-one-test-per-meaningful-state)). Component previews: **kmp-compose-components** [Previews — Every Distinct State, Always](../kmp-compose-components/SKILL.md#previews--every-distinct-state-always).

---

## Testing & coverage

- **[Project]** Kover excludes `@Composable` and `@Preview` code, so Entries and Screens don't count toward the coverage floor. ViewModels and mappers carry it with host tests (**kmp-unit-testing**); Screens are checked per state by device UI tests (**kmp-ui-testing**). One more reason every decision lives in the ViewModel.
- **[Project]** Give tests something to find: design-system components expose semantics; add `Modifier.testTag` only when no text or content description identifies a node.

---

## Coming from other Compose setups

| Elsewhere | Here |
| --- | --- |
| `@Stable data class <Screen>State(val items: List<…>)` | No annotation on `<Screen>UiState`; `@Immutable` on `<Model>UiModel` |
| `ImmutableList` / `persistentListOf` | Plain `List` (no ADR for `kotlinx.collections.immutable`) |
| `collectAsState()` in screens | `collectAsStateWithLifecycle()` in the Entry |
| A hand-written `ObserveLifecycle(onStart, onStop)` | `LifecycleStartEffect { …; onStopOrDispose { … } }` |
| `ObserveAsEvents(viewModel.events)` | `ObserveEffects(viewModel.effects)` |
| `onAction(…)` / navigation lambdas into the Screen | `onEvent(…)`; navigation through effects in the Entry |
| `androidx.activity.compose.BackHandler` | The multiplatform back handler (**kmp-navigation**) |
| `LocalContext.current` for intents, toasts, clipboard | A common Compose local or a Koin-bound platform interface, from the Entry |
| `androidx.compose.ui.platform.LocalLifecycleOwner` | `androidx.lifecycle.compose.LocalLifecycleOwner` |
| Material `TextField` / `OutlinedTextField` in a screen | `InputField` and friends from `core:designsystem` |
| A custom `CompositionLocal` for feature data | Parameters, or Koin |
| `AppTheme { }` in previews, one preview per screen | `@PreviewWrapper(AppPreviewWrapper::class)`, one preview per state |

---

## Checklist: screen structure

- [ ] The Screen is `(state, onEvent)`, `internal`, stateless, with no ViewModel, `Navigator` or navigation lambdas.
- [ ] `ScreenScaffold` + design-system components and tokens only; `contentPadding` inside the scroll; no magic numbers.
- [ ] One `when` over derived UiState flags picks loading / error / empty / content.
- [ ] Sub-composables are `private` and take narrow parameters (UI models, lambdas).
- [ ] UI models are `@Immutable`; UiState unannotated; no `@Stable` on plain data classes; no immutable-collections library.
- [ ] No screen state in `remember` / `rememberSaveable`; only Compose-owned holders. `derivedStateOf` only over Compose-owned state.
- [ ] State collected with `collectAsStateWithLifecycle` and effects with `ObserveEffects`, both in the Entry.
- [ ] Each side effect is a named composable, keyed on what it reads, calling `onEvent` rather than doing work.
- [ ] Platform actions via a common Compose local or a Koin interface; no `LocalContext`, no platform branching; no custom `CompositionLocal`.
- [ ] Lazy items have stable unique keys where an id exists; extra rows have constant keys; scroll reads go through `snapshotFlow` / `derivedStateOf`.
- [ ] Animated values are read in `graphicsLayer` / `offset { }` / draw lambdas; fast-changing values passed as `() -> T`.
- [ ] Text fields are design-system fields with the value from state, updated immediately by `FieldChanged` (no delay, no async rewrite).
- [ ] Structural layout changes per window size go through `DeviceConfiguration` (**compose-adaptive-layouts**).
- [ ] A `private` `<Screen><State>Preview` with `@PreviewWrapper(AppPreviewWrapper::class)` for every meaningful state; screen sizes, font scale and light/dark on the content state.
