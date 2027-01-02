---
name: kmp-navigation
description: |
  Navigation 3 for this KMP (Android + iOS) project - the NavRoute interface, routes in core:navigation as one @Serializable sealed group per feature, subclassesOfSealed registration, the app-owned typed back stack, the Navigator abstraction, per-feature <feature>Entries wired in :composeApp, NavigationHost, refusal of routes without an entry, ViewModel scoping per entry and shared flow ViewModels, back handling, and deep-link entry points. Use it when adding a screen or route, navigating between screens or features, wiring a feature's entries, passing arguments to a destination, handling back, or touching NavDisplay. Trigger on "navigation", "navigate to", "add a route", "NavRoute", "NavKey", "NavDisplay", "NavigationHost", "back stack", "Navigator", "goTo", "goBack", "entryProvider", "cross-feature navigation", "shared ViewModel", "wizard flow", "deep link", "screen result", "return a value", "picker", "back button", "NavController", or "NavHost".
---

# KMP Navigation (Navigation 3)

Navigation 3 using the JetBrains KMP artifacts (see `kmp-project-conventions` [Approved stack](../kmp-project-conventions/SKILL.md#7-approved-stack)). In Navigation 3 **the app owns the back stack**, a plain list of routes, and `NavDisplay` renders whatever is on top of it.

> For how an `Entry` turns effects into navigation, see **kmp-presentation-mvi**; for `koinViewModel` and parameters, **kmp-di-koin**; for which module may depend on which, **kmp-module-structure**; for UI tests that navigate through the whole app, **kmp-ui-testing** [E2E](../kmp-ui-testing/SKILL.md#e2e).

Rules in this skill carry a level, so you know which ones are negotiable:

| Tag | Meaning |
|---|---|
| **[Navigation 3]** | Behavior of the Navigation 3 library: true in any project that uses it |
| **[KMP]** | What changes because the code must run on Android **and** iOS |
| **[Project]** | A mandatory rule of this project, often enforced by its structure (`core:navigation` owns every route, the dependency rules) |

How to read its examples:
- **`(live code)`** marks code in `core/navigation` and `:composeApp`, which every project keeps.
- **`articles`** examples (`ArticlesRoute`, `articlesEntries`, `ArticleListEntry`, `ArticleDetailEntry`) come from the reference feature. `new-feature.sh` generates a feature in its shape and `remove-samples.sh` deletes it; the examples stay valid as the shape to copy, together with `route/ArticlesRoute.kt` and its lines in `RouteSerializers.kt` and `RouteSerializersTest.kt`. The pattern holds for every feature; the names are the reference feature's.
- Every other name (`settingsEntries`, `SettingsRoute`, sign-in and checkout flows, …) is **illustrative**.

Versions in use when this skill was last checked: `org.jetbrains.androidx.navigation3:navigation3-ui` 1.2.0 and `org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-navigation3` 2.11.0. Your project's `gradle/libs.versions.toml` is authoritative; never trust a version number from this text.

**[Project] Dependencies.** `core:navigation` applies `cmp.library` + `serialization` and exposes `navigation3-ui` as `api` (`NavKey` and `EntryProviderScope` are part of its public API); `lifecycle-viewmodel-navigation3` is an `implementation` detail of `NavigationHost`. The `cmp.feature` plugin adds `core:navigation` and `navigation3-ui` to every feature `presentation` module, so a feature declares nothing for navigation.

---

## Principles

- **[Project] Every route implements `NavRoute`** (`interface NavRoute : NavKey`), never `NavKey` directly. The back stack is typed `NavBackStack<NavRoute>`, so nothing else can be pushed.
- **[Project] Every route lives in `core:navigation`**, one `@Serializable sealed interface <Feature>Route : NavRoute` per feature in `route/`. Any feature can open any screen without depending on another feature, and the whole route map is in one place.
  Live example: the articles list's menu sends `OpenMenuItem(SETTINGS)`, and `ArticleListEntry` maps it to `SettingsRoute.Home` (`ArticleListMenuItem.route()`) and calls `navigator.goTo`. `feature:articles` never depends on `feature:settings`.
- **[Project] Routes are `@Serializable` and carry IDs and primitives only**, never domain models. A screen without arguments is a `data object`, a screen with arguments a `data class`. The destination's ViewModel loads the data by id.
- **[Project] A screen with a password, a card, a balance or content behind `rememberUnlock` is a `SensitiveRoute`** (`data object CreateProfile : RegistrationRoute, SensitiveRoute`). While its screen is drawn, the shell refuses screenshots (Android) and hides the app switcher preview (both): during the transitions and in either pane too, not only while it is on top (`NavigationHost(whileSensitive = …)`). iOS can't refuse a screenshot.
- **[Project] Screens navigate through `Navigator`**, never by touching the back stack or `NavDisplay` directly.
- **[Project] Each feature exposes its entries as one extension function**, `fun EntryProviderScope<NavRoute>.<feature>Entries(navigator: Navigator)`, and `:composeApp` calls them all in one block. It is compile-time checked, needs no DI and reads as the app's screen list.
- **[Project] Mechanics in `core:navigation`, decisions in `:composeApp`.** The back stack, restoration, ViewModel scoping and the refusal of routes without an entry are the same for every app (`NavigationHost`). `:composeApp` only decides the start route, which entries exist, and what to do with a refused route (log it).

---

## Pieces in `core:navigation`

```kotlin
// core/navigation — NavRoute.kt (live code, abridged: KDoc left out)
interface NavRoute : NavKey

// route/ArticlesRoute.kt (live code)
/** The articles feature's destinations. Routes carry ids, never domain models (kmp-navigation). */
@Serializable // on the group too: subclassesOfSealed needs the sealed serializer
sealed interface ArticlesRoute : NavRoute {
    @Serializable
    data object List : ArticlesRoute

    @Serializable
    data class Detail(val articleId: Long) : ArticlesRoute
}

// RouteSerializers.kt (live code, abridged: KDoc left out)
@OptIn(ExperimentalSerializationApi::class)
internal val routeSerializersModule = SerializersModule {
    polymorphic(NavRoute::class) {
        subclassesOfSealed<ArticlesRoute>()
    }
}

// Navigator.kt (live code)
/** What screens use to move around. Only the back-stack owner in [NavigationHost] implements it (kmp-navigation). */
interface Navigator {
    /** Ignored when [route] has no entry, is already on top, or comes right after another push (a second tap in the same gesture). */
    fun goTo(route: NavRoute)

    /**
     * Like [goTo], but when the route on top is of the same type as [route], [route] takes its place instead of going on
     * top: another article picked in a list + detail layout ([ListDetail]) replaces the open one, so Back closes the
     * detail instead of stepping through every article seen. With another type on top it is [goTo].
     */
    fun goToInPlace(route: NavRoute)

    /** `false` at the root: nothing is popped and the platform handles back. */
    fun goBack(): Boolean

    /**
     * Like [goBack], and hands [result] to the screen under this one, which reads it with [ObserveResults]. At the root
     * nothing is popped and the result is dropped.
     */
    fun <T> goBack(key: ResultKey<T>, result: T): Boolean

    /**
     * The results for [key] sent back to the screen that collects this, each delivered once. One waits in saved state
     * until it is read; [replaceAll] and a deep link drop the ones nobody read. Screens use [ObserveResults].
     */
    fun <T> results(key: ResultKey<T>): Flow<T>

    /** Clears the back stack and shows [route], e.g. after sign-in. Ignored when [route] has no entry. */
    fun replaceAll(route: NavRoute)
}

// NavigationHost.kt (live code, abridged: the body)
@Composable
fun NavigationHost(
    startRoute: NavRoute,
    modifier: Modifier = Modifier,
    onRefusedRoute: (NavRoute) -> Unit = {},
    onRouteShown: (NavRoute) -> Unit = {},
    deepLinks: Flow<String> = emptyFlow(),
    deepLinkParsers: List<DeepLinkParser> = emptyList(),
    returnsToStart: Flow<Unit> = emptyFlow(),
    routeSerializers: SerializersModule = EmptySerializersModule(),
    twoPanes: Boolean = false,
    paneSeparator: @Composable () -> Unit = {},
    entries: EntryProviderScope<NavRoute>.(Navigator) -> Unit,
) {
    // …
}
```

- **[Project]** One sealed route group per feature. `RouteSerializers.kt` has one line per group; a new route inside an existing group needs nothing there.
- `NavigationHost` is the whole host: the app passes only its decisions (start route, entries, what to do with a refused route).

Internal:

| File | What it does |
| --- | --- |
| `NavigationHost.kt` | `rememberSerializable(…, NavBackStackSerializer(PolymorphicSerializer(NavRoute::class))) { NavBackStack(startRoute) }`, one `entryProvider` built from `entries`, `NavDisplay` with `rememberSaveableStateHolderNavEntryDecorator` + `rememberViewModelStoreNavEntryDecorator` (`lifecycle-viewmodel-navigation3`: a ViewModel per entry, cleared when popped) |
| `BackStackNavigator.kt` | the only class that changes the back stack. It works on a plain `MutableList<NavRoute>`, an `isRegistered` check and an `onRefused` callback, so `BackStackNavigatorTest` needs no Compose |
| `ScreenResults.kt` | `ResultKey`, `ObserveResults`, and `PendingResults`: results sent back and not read yet, as JSON by key name, saved next to the back stack (`rememberSaveable`) so process death between send and read loses nothing ([Screen results](#screen-results)) |
| `ListDetail.kt` | `ListDetail.list { placeholder }` / `ListDetail.detail()` entry metadata, and `ListDetailSceneStrategy`, the Navigation 3 scene that draws a list and the detail on top of it side by side when `NavigationHost(twoPanes = true)` ([List + detail](#list--detail-two-panes)) |
| `RouteSerializers.kt` | the serializers of every route, so that the back stack can be saved: Android restores it after process death, iOS doesn't (it has no reflection, so each route is registered). `RouteSerializersTest` round-trips every route and checks that a route outside the registered groups fails loudly instead of being dropped |

## A feature's entries

```kotlin
// feature:articles:presentation — navigation/ArticlesEntries.kt (live code)
fun EntryProviderScope<NavRoute>.articlesEntries(navigator: Navigator) {
    entry<ArticlesRoute.List>(metadata = ListDetail.list { NoArticleSelected() }) { ArticleListEntry(navigator) }
    entry<ArticlesRoute.OnlineList>(metadata = ListDetail.list { NoArticleSelected() }) { OnlineArticlesEntry(navigator) }
    entry<ArticlesRoute.Detail>(metadata = ListDetail.detail()) { route -> ArticleDetailEntry(route, navigator) }
}
```

- **[Navigation 3]** `entry<Route> { route -> … }` hands the route over typed; there is no `toRoute()`.
- The `<Screen>Entry` composable creates the ViewModel with `koinViewModel { parametersOf(route.articleId) }`, so the ViewModel is scoped to that back-stack entry (`kmp-di-koin`). It turns `UiEffect`s into `Navigator` calls inside `ObserveEffects` (`kmp-presentation-mvi`):

```kotlin
// ArticleListEntry (live code)
ObserveEffects(viewModel.effects) { effect ->
    when (effect) {
        // In place: on a wide window another article replaces the open one beside the list, so Back closes it.
        is ArticleListUiEffect.OpenArticle -> navigator.goToInPlace(ArticlesRoute.Detail(effect.id))

        is ArticleListUiEffect.OpenMenuItem -> navigator.goTo(effect.item.route())
    }
}

// ArticleDetailEntry (live code)
ObserveEffects(viewModel.effects) { effect ->
    when (effect) {
        ArticleDetailUiEffect.NavigateBack -> navigator.goBack()
    }
}
```

The ViewModel decides *that* the user moves on (it sends an effect); only the Entry knows the `Navigator`. Screens and ViewModels never see it.

## Wiring in `:composeApp`

```kotlin
// composeApp — App.kt (live code)
@Composable
fun App(onFirstScreen: () -> Unit = {}) = AppShell(
    startRoute = ArticlesRoute.List,
    // One parser per feature, like the entries below.
    deepLinkParsers = listOf(
        articlesDeepLinks,
        // … one line per feature
    ),
    onFirstScreen = onFirstScreen,
) {
    // One line per feature.
    articlesEntries(navigator = it)
    settingsEntries(navigator = it)
    registrationEntries(navigator = it)
}

// AppShell (live code, abridged): the frame every app shares, around the navigation host
    NavigationHost(
        startRoute = startRoute,
        // A route without an entry: a feature's entries not wired in App(), or a bad deep link.
        onRefusedRoute = { route ->
            logger.w { "No entry for $route: navigation ignored" }
            crashReporter.log("Navigation refused: ${route.breadcrumb()}")
        },
        // Breadcrumbs: the screens before a crash, by type only (never route arguments).
        onRouteShown = { route -> crashReporter.log("Screen: ${route.breadcrumb()}") },
        whileSensitive = { ProtectScreen(protection) },
        deepLinks = deepLinks.links,
        deepLinkParsers = deepLinkParsers,
        // A login that expired: back to the start, with a message.
        returnsToStart = expiredLogins,
        routeSerializers = routeSerializers,
        entries = entries,
    )
```

`App()` says what is app-specific: the start route, the entries and the deep-link parsers. `AppShell` (internal) is the same for every app: theme, message host, and the navigation host with logging, breadcrumbs and deep links. Nothing else about navigation lives in `:composeApp`. A route argument is the id the domain uses (`Long` for articles), never a whole model: the detail screen reads the cache by id.

**[Project] The empty shell.** The lines marked `// sample:articles` and `// shell:articles …` in `App()` are what `remove-samples.sh` reads ([Sample features](../kmp-module-structure/SKILL.md#sample-features-and-the-empty-shell)). Without the samples, `App()` starts on `ShellRoute.Home` (`core:navigation`, `route/ShellRoute.kt`), an `EmptyState` screen in `:composeApp` (`ShellHome.kt`), with no deep-link parsers. The first `new-feature.sh` makes its `Home` route the start route and deletes the shell route, screen and strings. Next to the samples, a generated feature is wired after the last `…Entries` line and the start route stays as it is.

**[Project]** The refusal is logged here, not in `core:navigation`: the module dependency rules let `core:navigation` depend only on `core:common` and the other UI core modules, not on `core:observability`. The host reports, the app decides.

### Safety nets

- **[Project] Breadcrumbs.** `onRouteShown` fires for every route that comes on top of the back stack (the start route, pushes and back); `App()` sends it to `CrashReporter.log`, so a crash report shows the screens before it. Only `route.breadcrumb()` (the type, e.g. `ArticlesRoute.Detail`) is logged, never `toString()`: route arguments can hold ids or personal data. `NavigationHostUiTest` covers it on device and simulator.
- **Route without an entry** (a feature's `…Entries` not called in `App()`, a bad deep link). `goTo` and `replaceAll` refuse it, the user stays where they are, and the route goes to `onRefusedRoute`, which `App()` logs as a warning with the `Navigation` tag (Logcat / Console.app) and records as a crash breadcrumb. Whether a route has an entry is asked of the same `entryProvider` that `NavDisplay` uses (its fallback marks the entry), so there is no separate registry to keep in sync.
- **Start route without an entry** is a programming error and fails fast (`require` in `NavigationHost`).
- **Restored route whose screen was removed** in an app update: a restored back stack that still holds it renders an empty entry instead of crashing.
- **A screen that catches Back.** Only to ask before losing something: an edited form uses `UnsavedChangesGuard` (**kmp-form-validation** [Unsaved changes](../kmp-form-validation/SKILL.md#unsaved-changes)), which catches system back and the iOS swipe only while the form is edited and sends the screen's own `Back` event. Never catch Back to navigate somewhere else.
- **Back at the root.** `goBack()` with one entry left does nothing and returns `false`. `NavDisplay`'s `onBack` then lets the platform handle it (Android finishes the activity, iOS has no root back). Never pop the last route, because an empty back stack renders nothing.
- **Double taps.** `goTo` ignores a route equal to the current top; that is not a refusal and is not reported. It also ignores any push until the previous one has been drawn (the host calls `onPushShown()` on the next frame) and for 300 ms after that, so two different rows tapped at once open one screen. The window starts when the screen is drawn, not when it was pushed: taps reach `goTo` through each screen's effects one after the other, and on a slow device drawing the new screen can take longer than 300 ms, which would let the queued second tap through. A test that taps twice in one frame (`mainClock.autoAdvance = false`) relies on this: the second tap is handled right after the first screen's frame, well inside the window. `replaceAll` adds the new route before trimming, so the stack is never empty.

### Testing the shell: the fake feature

**[Project]** The shell's own tests never use a sample feature, so they survive `remove-samples.sh`. `core:testing` has a two-screen fake feature (`testing/navigation/FakeRoute.kt`): `FakeRoute` (`Home`, `Detail(id)`), `fakeRouteSerializers`, the `fakeDeepLinks` parser for `test://fake/detail/<id>` (`fakeDetailLink(id)`) and `fakeEntries(navigator)`. `NavigationHost(routeSerializers = fakeRouteSerializers)` lets the back stack save and restore routes from outside `core:navigation`; an app never needs it, because its routes are registered in `RouteSerializers.kt`.

- `core:navigation`: `NavigationHostUiTest` (breadcrumbs, deep links) and `ProcessDeathUiTest` (the back stack and the detail screen restored from the route alone, Android) run on `FakeRoute`.
- `:composeApp`: `AppShellUiTest` runs `AppShell` on the real Koin graph with the fake feature: open a screen and go back, a deep link that cold-starts the app, a user message over the screens.

### Sharing a ViewModel between screens

By default each entry gets its own ViewModel, cleared when the entry is popped (`rememberViewModelStoreNavEntryDecorator`). That is the right scope for almost everything.

For a flow whose steps edit one draft, see [A flow of several screens](#a-flow-of-several-screens). Never use a global object as navigation or flow state.

### A flow of several screens

**[Project]** Pick the first row that fits. Live: the `reports` sample (topic → details → review and send).

| The next screen needs | Keep it in | Example |
| --- | --- | --- |
| something that is stored already | the route: an ID or another small value | `ArticlesRoute.Detail(articleId)` |
| a choice, back on the screen that asked | a [screen result](#screen-results) | the country picker |
| what several screens edit together | a [temporary store](../kmp-data-layer/SKILL.md#temporary-stores) in the feature's data layer | `ReportDraftStore` |

What only one screen needs stays in its ViewModel, with `saveInHandle` for a short text the user typed (Android restores it after process death, iOS doesn't: **kmp-data-layer** [What survives](../kmp-data-layer/SKILL.md#what-survives-when-the-user-leaves)). Never a one-time code or a password in a store or a saved state.

- **Every step has its own ViewModel** and reads and changes the same draft through use cases. No step hands its input to the next, so a step that is skipped, reordered or restored after a restart just works.
- **One step changes only its part:** `changeDraft { it.copy(topic = topic) }`.
- **A text field starts from the store once** and is ahead of it from then on (`ReportDetailsViewModel`): written back into the field, an older value would move the cursor.
- **The last step sends the stored draft,** read again by the repository at that moment, not the one on the screen. If it was over, the user starts again (`ReportsError.DraftOver`).
- **Every way out empties it:** sending (`clear()` in the repository), and Back on the first step after "Discard changes?" (`UnsavedChangesGuard`). A user who never comes back is covered by the store's two limits.
- **Leave the flow with `navigator.closeFrom(<its first route>)`:** it closes that screen and every one on top. Never count `goBack()` calls.

A ViewModel shared by all steps is not used here: it doesn't survive a restart of the app, and it lives on after the flow unless someone clears it.

### Screen results

A screen that exists to pick something (a country, a contact, a date) hands the choice back to the screen that opened it; it never writes to that screen's ViewModel or a shared store. Live: registration's country picker fills the form's country field.

1. **A key**, declared next to the screen that sends it: `internal val CountryPicked = ResultKey<String>("registration.country")`. The name is unique in the app; the type is `@Serializable` or built in, because the result waits in saved state.
2. **The sender** pops itself with the result: `navigator.goBack(CountryPicked, code)`. A picker with nothing to load needs no ViewModel (`CountryPickerEntry` calls the navigator from its Screen's callbacks); one that loads its options has one and sends an effect, like any other navigation.
3. **The receiver's Entry** reads it next to `ObserveEffects` and hands it to its ViewModel as an ordinary event:

```kotlin
// CreateProfileEntry.kt (live code, abridged)
ObserveResults(navigator, CountryPicked) { code -> viewModel.onEvent(CreateProfileUiEvent.FieldChanged(RegistrationField.COUNTRY, code)) }
```

- **Once each.** A result is taken out as it is read: a recomposition or a second reader never sees it again. The same value sent twice is delivered twice.
- **Process death (Android).** A result sent and not read yet is saved with the back stack and delivered after the restore (`ProcessDeathUiTest`). What the receiver does with it is its own state: keep it where the rest of the screen's state is kept.
- **Dropped** at the root (nothing to go back to), by `replaceAll` and by a deep link: nobody is left to read it.
- The picker gets the current choice as a route argument (`RegistrationRoute.PickCountry(selected)`), never by reading the form.

### List + detail (two panes)

A feature with a list route and a detail route shows both side by side on a wide window (a tablet in landscape, a desktop window) and one at a time on a phone. Live: articles. How the window is classified is **compose-adaptive-layouts**; this is how the back stack draws it.

1. **Mark the two entries** with metadata; nothing else in the feature changes:

```kotlin
// ArticlesEntries.kt (live code)
entry<ArticlesRoute.List>(metadata = ListDetail.list { NoArticleSelected() }) { ArticleListEntry(navigator) }
entry<ArticlesRoute.Detail>(metadata = ListDetail.detail()) { route -> ArticleDetailEntry(route, navigator) }
```

2. **Open the detail with `goToInPlace`** (`ArticleListEntry` above): with a detail already open beside the list, the new one takes its place, so Back closes the detail instead of stepping through every article seen. On a phone the list is on top when a row is tapped, so it is a plain push. Several lists can share one detail route: `ArticlesRoute.OnlineList` opens the same `Detail` beside itself.
3. **The app decides when there are two panes:** `App()` passes `NavigationHost(twoPanes = currentDeviceConfiguration().isWideScreen, paneSeparator = { Separator(orientation = Orientation.Vertical) })`. `core:navigation` never reads the window itself (it can't see `core:designsystem`).

- **The selection is the back stack.** `[List, Detail(7)]` is "article 7 selected", whatever the window: turning the tablet, resizing the window, process death (Android) and a deep link (`<scheme>://articles/7`) all keep it. Nothing is stored in a ViewModel for it.
- **Back** closes the detail pane and leaves the list beside its placeholder; Back again leaves the list. On a phone it is the usual one screen at a time. The detail keeps its back button in both layouts, so iOS has a visible way back too.
- **Scenes.** `ListDetailSceneStrategy` (a Navigation 3 `SceneStrategy`) returns a two-pane scene only when `twoPanes` and the top entries are a list (with or without its detail); anything else, like another screen over the detail, falls back to one pane. The scene's key is the list entry, so opening, closing or switching the detail redraws one pane in place instead of animating a new screen in. Each entry keeps its own ViewModel and saved state in either layout.
- **Not used:** Material 3's `ListDetailPaneScaffold` and the `material3-adaptive-navigation3` artifact. The scene is about 80 lines on `navigation3-ui`, which the project already has, and a new artifact would need an ADR.
- **Tests:** `ListDetailSceneStrategyTest` (host: which entries make which scene), `BackStackNavigatorTest` (`goToInPlace`), `NavigationHostUiTest` (side by side, the selection across a size change, Back) and `AppUiTest` on a tablet-size window (`WindowOfSize` from `core:testing`).

---

## Coming from another style

Common Navigation 3 patterns in Android-only codebases, and their form here ([ADR 0004](../../../docs/adr/0004-network-config-and-storage-patterns.md)):

| Elsewhere | Here |
| --- | --- |
| `NavRoute : NavKey`, sealed destinations per feature in `core:navigation` | Adopted; `subclassesOfSealed` registers a whole group for restoration |
| `authEntries(dispatcher)` extension functions called by the app | Adopted, with `Navigator` instead of a dispatcher |
| `NavEvent` + `NavDispatcher.dispatch` | `Navigator.goTo/goBack/replaceAll`: the same as typed functions |
| `safeEntry` + global `NavRegistry` (refuse unregistered destinations) | Same behavior, no global state: the `entryProvider` itself answers, and `onRefusedRoute` reports |
| Global `object NavStateHolder` with a hard-coded root | Rejected: lost on process death, shared between tests. The back stack is restorable and the root is a parameter |
| Objects in routes (`Dashboard(login: LoginNav)`) | Rejected: IDs and primitives only |
| `ListDetailPaneScaffold` / `rememberListDetailSceneStrategy()` (Material 3 adaptive) for a list and its detail | `ListDetail.list { }` / `ListDetail.detail()` entry metadata and `NavigationHost(twoPanes = …)` ([List + detail](#list--detail-two-panes)) |
| `previousBackStackEntry?.savedStateHandle?.set("key", value)` (Navigation 2), a result callback in the route, or a shared "result" `StateFlow` | `navigator.goBack(key, result)` + `ObserveResults(navigator, key)`: typed, once each, saved across process death on Android ([Screen results](#screen-results)) |

---

## Platform behavior

- **[KMP] Back**: Android system back and predictive back reach `NavDisplay`'s `onBack`. On iOS, Compose Multiplatform handles the swipe-back gesture. iOS has no system back button, so **every non-root screen needs a visible back button** in its top bar. Live: `ArticleDetailScreen`'s top bar has `navigationIcon = AppIcons.ArrowBack`, which sends `ArticleDetailUiEvent.Back`; the ViewModel answers with `ArticleDetailUiEffect.NavigateBack`, and the Entry calls `navigator.goBack()`.
- **[KMP] Intercepting back** inside a screen (unsaved changes): `UnsavedChangesGuard` in `core:presentation`, on the multiplatform `navigationevent` API that Navigation 3 itself uses (`NavigationBackHandler`), never `androidx.activity.compose.BackHandler` ([Safety nets](#safety-nets)).
- **[Project] Deep links** (`<scheme>://<feature>/…`; `<scheme>` is the app identifier in lowercase, set by the rename script):
  - Each feature owns a `DeepLinkParser` next to its entries (`articlesDeepLinks`: `<scheme>://articles` → `[List]`, `<scheme>://articles/{id}` → `[List, Detail(id)]`). It returns the **whole back stack**, so back stays in the app, or `null` for a link that isn't its own or is malformed. `App()` lists the parsers, one line per feature, like the entries.
  - The platform entry points only hand the URL over: `openDeepLink(url)` in `:composeApp` (Android `MainActivity`: the launch intent when `savedInstanceState == null`, then `addOnNewIntentListener`, `launchMode="singleTask"` + a `VIEW`/`BROWSABLE` intent-filter; iOS `.onOpenURL` + `CFBundleURLTypes`). It puts the link in the `DeepLinkInbox` (buffered, so a link that starts the app waits for the first frame).
  - `NavigationHost` collects `deepLinks`, resolves each with `resolveDeepLink` and calls `replaceStack`: an unknown host, a bad id or a non-link shows the **start route**, and a route without an entry is refused and logged like any other refusal. No feature or ViewModel sees a URL.
  - Tests: `DeepLinkTest` (parsing, percent-decoding, fallback), the feature's parser test (`ArticlesDeepLinksTest`), `NavigationHostUiTest` (cold-start link and an unknown link). Try one: `adb shell am start -W -a android.intent.action.VIEW -d "<scheme>://articles/1"`, `xcrun simctl openurl booted "<scheme>://articles/1"`.
  - Universal Links / App Links need a verified domain (owner decision). The three environments share the scheme, so with dev, QA and prod installed together the system asks which one opens a link.
- `:androidApp` contains no navigation code. It only hosts `App()`.

### Not used here

Older KMP guides use **Navigation 2**: `NavController`, `NavHost`, `NavGraphBuilder.<feature>Graph(...)`, `navigation<Graph>(startDestination)`, `composable<Route>`, `backStackEntry.toRoute()`, routes declared in each feature's `presentation` module, and cross-feature navigation through lambda callbacks (`onNavigateToEditor: (String) -> Unit`). None of that exists in this project. When porting such code:

| Navigation 2 | Here |
| --- | --- |
| `NavHost(navController, startDestination)` in the app | `NavigationHost(startRoute, onRefusedRoute) { navigator -> … }` (`core:navigation`) |
| `NavGraphBuilder.<feature>Graph(navController, callbacks)`, nested `navigation<…>` graphs | `EntryProviderScope<NavRoute>.<feature>Entries(navigator)`; a feature's routes are grouped by its sealed interface, not by a nested graph |
| `composable<Route> { entry -> entry.toRoute<Route>() }` | `entry<Route> { route -> … }`: the route arrives typed |
| `navController.navigate(route)` / `popBackStack()` | `navigator.goTo(route)` / `navigator.goBack()`, called from the `Entry` on an effect |
| `navigate(route) { popUpTo(…) { inclusive = true } }` (e.g. after sign-in) | `navigator.replaceAll(route)` |
| A route imported from another feature, or a callback to reach it | every route is in `core:navigation`, so any feature can `goTo` it |
| `NavBackStackEntry`-scoped ViewModels via `koinViewModel(viewModelStoreOwner = backStackEntry)` | automatic: `rememberViewModelStoreNavEntryDecorator` scopes `koinViewModel()` to the entry |

**[KMP]** Shared code only uses the JetBrains artifacts that `cmp.feature` and `core:navigation` add (`org.jetbrains.androidx.navigation3:navigation3-ui`, `org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-navigation3`). The Android-only `androidx.navigation:*` / `androidx.navigation3:*` coordinates never go in `commonMain`, and neither does `org.jetbrains.androidx.navigation:navigation-compose` (Navigation 2). The import packages are `androidx.navigation3.*` either way. Routes need `@Serializable`, so `core:navigation` applies the `serialization` plugin; a feature declares no routes and needs nothing for this.

---

## Naming

| Thing | Pattern | Example |
| --- | --- | --- |
| Feature route group | `route/<Feature>Route.kt` in `core:navigation`, `sealed interface <Feature>Route` | `ArticlesRoute` |
| Route | a noun inside its group | `ArticlesRoute.Detail` |
| Route argument | the id the domain uses, named after it | `articleId: Long` |
| Feature entries | `navigation/<Feature>Entries.kt`, `fun EntryProviderScope<NavRoute>.<feature>Entries(navigator)` | `articlesEntries` |
| Stateful screen entry | `<Screen>Entry` | `ArticleDetailEntry` |
| Navigation effect | a verb in the screen's `UiEffect` | `OpenArticle(id)`, `NavigateBack` |

---

## Checklist: adding a screen

- [ ] **Generated:** `new-feature.sh` writes a feature's route group, its serializer and test lines, its entries and the `App()` line; `new-screen.sh <feature> <screen>` adds a route, its entry and the screen. By hand, the steps below.
- [ ] Add the route to its feature's sealed group in `core:navigation/route/` (`data object` without arguments, `data class` with IDs/primitives only).
- [ ] A **new feature** group also gets one `subclassesOfSealed<…>()` line in `RouteSerializers.kt` and its routes in `appRoutes` (`core:testing`), which `RouteSerializersTest` and the tests of every screen go through (Konsist: `ModuleBoundariesTest`; the generators add them). With the routes in the test, a missing serializer line fails the round trip instead of losing the back stack on restoration.
- [ ] Add an `entry<…> { … }` in the feature's `<feature>Entries`. A new feature also gets one `<feature>Entries(navigator = it)` line in `App()`; otherwise every `goTo` to it is refused and logged as "No entry for …".
- [ ] The `Entry` creates the ViewModel with `koinViewModel` (with `parametersOf(route.…)` for arguments) and maps effects to `Navigator` calls in `ObserveEffects`.
- [ ] Non-root screens have a visible back button that ends in `navigator.goBack()`.
- [ ] A screen that picks something sends it back with a `ResultKey` (`navigator.goBack(key, result)`), and the screen under reads it with `ObserveResults` in its Entry.
- [ ] A list and its detail are marked with `ListDetail.list { placeholder }` / `ListDetail.detail()`, and the list opens the detail with `navigator.goToInPlace` ([List + detail](#list--detail-two-panes)).
- [ ] Multi-step flows share data through a flow-scoped store, not a global object.
- [ ] A navigating UI test, if the screen is reachable from the start route, goes through `App()` (**kmp-ui-testing** [E2E](../kmp-ui-testing/SKILL.md#e2e)); `Navigator` logic itself is covered by `BackStackNavigatorTest`.
