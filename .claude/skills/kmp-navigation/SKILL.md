---
name: kmp-navigation
description: |
  Navigation 3 for this Kotlin Multiplatform (Android + iOS) template - the NavRoute interface, every route in core:navigation as one @Serializable sealed group per feature, subclassesOfSealed registration for state restoration, the app-owned typed back stack, the Navigator abstraction, per-feature <feature>Entries extension functions wired explicitly in :composeApp, the NavigationHost in core:navigation, refusal of routes without an entry, ViewModel scoping per entry and shared flow ViewModels, back handling at the root, and deep-link entry points. Use this skill whenever adding a screen or route, navigating between screens or features, wiring a feature's entries into the app, passing arguments to a destination, handling back, or touching NavDisplay. Trigger on phrases like "navigation", "navigate to", "add a route", "route", "NavRoute", "NavKey", "NavDisplay", "NavigationHost", "back stack", "Navigator", "entries", "entryProvider", "cross-feature navigation", "shared ViewModel", "wizard flow", "deep link", or "back button".
---

# KMP Navigation (Navigation 3)

Navigation 3 using the JetBrains KMP artifacts (see `kmp-mobile-app-template` §Approved stack; `cmp.feature` adds the dependency). In Navigation 3 **the app owns the back stack**, a plain list of routes, and `NavDisplay` renders whatever is on top of it.

> API names confirmed against `navigation3-ui` 1.2 and `lifecycle-viewmodel-navigation3` 2.11 in roadmap Phase 3. The live code is in `core/navigation`.

---

## Principles

- **Every route implements `NavRoute`** (`interface NavRoute : NavKey`), never `NavKey` directly. The back stack is typed `NavBackStack<NavRoute>`, so nothing else can be pushed.
- **Every route lives in `core:navigation`**, one `@Serializable sealed interface <Feature>Route : NavRoute` per feature in `route/`. Any feature can open any screen without depending on another feature, and the whole route map is in one place.
- **Routes are `@Serializable` and carry IDs and primitives only**, never domain models. A screen without arguments is a `data object`, a screen with arguments a `data class`. The destination's ViewModel loads the data by id.
- **Screens navigate through `Navigator`**, never by touching the back stack or `NavDisplay` directly.
- **Each feature exposes its entries as one extension function**, `fun EntryProviderScope<NavRoute>.<feature>Entries(navigator: Navigator)`, and `:composeApp` calls them all in one block. It is compile-time checked, needs no DI and reads as the app's screen list.
- **Mechanics in `core:navigation`, decisions in `:composeApp`.** The back stack, restoration, ViewModel scoping and the handling of routes without an entry are the same for every app (`NavigationHost`). `:composeApp` only decides the start route and which entries exist.

---

## Pieces in `core:navigation`

```kotlin
// NavRoute.kt
interface NavRoute : NavKey

// route/ArticlesRoute.kt: one sealed group per feature. @Serializable on the group too (subclassesOfSealed needs it).
@Serializable
sealed interface ArticlesRoute : NavRoute {
    @Serializable data object List : ArticlesRoute
    @Serializable data class Detail(val articleId: Long) : ArticlesRoute
}

// RouteSerializers.kt: one line per feature group; a new route inside a group needs nothing here
internal val routeSerializersModule = SerializersModule {
    polymorphic(NavRoute::class) {
        subclassesOfSealed<ArticlesRoute>()
    }
}

// Navigator.kt: what screens use
interface Navigator {
    fun goTo(route: NavRoute)          // ignored when the route has no entry or is already on top
    fun goBack(): Boolean              // false at the root: the platform handles it
    fun replaceAll(route: NavRoute)    // e.g. after sign-in; ignored when the route has no entry
}

// NavigationHost.kt: the whole host; the app passes only its decisions
@Composable
fun NavigationHost(startRoute: NavRoute, modifier: Modifier = Modifier, entries: EntryProviderScope<NavRoute>.(Navigator) -> Unit)
```

Internal:

| File | What it does |
| --- | --- |
| `NavigationHost.kt` | `rememberSerializable(…, NavBackStackSerializer(PolymorphicSerializer(NavRoute::class))) { NavBackStack(startRoute) }`, one `entryProvider` built from `entries`, `NavDisplay` with `rememberSaveableStateHolderNavEntryDecorator` + `rememberViewModelStoreNavEntryDecorator` (`lifecycle-viewmodel-navigation3`: a ViewModel per entry, cleared when popped) |
| `BackStackNavigator.kt` | the only class that changes the back stack. It works on a plain `MutableList<NavRoute>` plus an `isRegistered` check, so its unit tests need no Compose |
| `RouteSerializers.kt` | the serializers of every route, for Android process death and iOS restoration (no reflection on iOS). `RouteSerializersTest` round-trips every route |

## A feature's entries

```kotlin
// feature:articles:presentation — navigation/ArticlesEntries.kt
fun EntryProviderScope<NavRoute>.articlesEntries(navigator: Navigator) {
    entry<ArticlesRoute.List> { ArticleListEntry(navigator) }
    entry<ArticlesRoute.Detail> { route -> ArticleDetailEntry(route, navigator) }
}
```

The `<Screen>Entry` composable creates the ViewModel with `koinViewModel { parametersOf(route.articleId) }`, so the ViewModel is scoped to that back-stack entry (`kmp-di-koin`). It turns `UiEffect`s into `navigator.goTo(...)` calls (`kmp-presentation-mvi`).

## Wiring in `:composeApp`

```kotlin
@Composable
fun App() {
    AppTheme {
        NavigationHost(startRoute = ArticlesRoute.List) { navigator ->
            articlesEntries(navigator)
            settingsEntries(navigator)
        }
    }
}
```

Nothing else about navigation lives in `:composeApp`. A route argument is the id the domain uses (`Long` for articles), never a whole model: the detail screen reads the cache by id.

### Safety nets

- **Route without an entry** (a feature's `…Entries` not called in `App()`, a bad deep link). `goTo` and `replaceAll` refuse it and the user stays where they are. Whether a route has an entry is asked of the same `entryProvider` that `NavDisplay` uses (its fallback marks the entry), so there is no separate registry to keep in sync. Refusals get logged through Kermit from Phase 4. A start route without an entry is a programming error and fails fast (`require`). A restored back stack that still holds a route whose screen was removed in an app update renders an empty entry instead of crashing.
- **Back at the root.** `goBack()` with one entry left does nothing and returns `false`. `NavDisplay`'s `onBack` then lets the platform handle it (Android finishes the activity, iOS has no root back). Never pop the last route, because an empty back stack renders nothing.
- `goTo` ignores a route equal to the current top (double taps). `replaceAll` adds the new route before trimming, so the stack is never empty.

### Sharing a ViewModel between screens

By default each entry gets its own ViewModel, cleared when the entry is popped (`rememberViewModelStoreNavEntryDecorator`). That is the right scope for almost everything.

For a **multi-step flow** whose steps edit one draft (sign-up wizard, checkout):
1. Prefer **no shared ViewModel**: the steps write to a flow-scoped repository or store in the feature's data layer, and each step's ViewModel reads it. Process death and testing stay simple.
2. If the steps really need one ViewModel, create it with the `ViewModelStoreOwner` captured **outside** `NavDisplay` (in `App()`, around `NavigationHost`, passed down through a `CompositionLocal`). It then lives as long as the app's root screen, so clear its state explicitly when the flow finishes or is abandoned.

Never use a global object as navigation or flow state.

---

## Compared with AdvancedMultiModularArchitecture

| Reference | Here |
| --- | --- |
| `NavRoute : NavKey`, sealed destinations per feature in `core:navigation` | Adopted; `subclassesOfSealed` registers a whole group for restoration |
| `authEntries(dispatcher)` extension functions called by the app | Adopted, with `Navigator` instead of a dispatcher |
| `NavEvent` + `NavDispatcher.dispatch` | `Navigator.goTo/goBack/replaceAll`: the same as typed functions |
| `safeEntry` + global `NavRegistry` (refuse unregistered destinations) | Same behavior, no global state: the `entryProvider` itself answers |
| Global `object NavStateHolder` with a hard-coded root | Rejected: lost on process death, shared between tests. The back stack is restorable and the root is a parameter |
| Objects in routes (`Dashboard(login: LoginNav)`) | Rejected: IDs and primitives only |

---

## Platform behavior

- **Back**: Android system back and predictive back reach `onBack`. On iOS, the swipe-back gesture is handled by Compose Multiplatform. iOS has no system back button, so every non-root screen needs a visible back button in its top bar.
- **Intercepting back** inside a screen: use the multiplatform back handler (`org.jetbrains.compose.ui:ui-backhandler`), never `androidx.activity.compose.BackHandler`.
- **Deep links** are out of foundation scope. When added (via ADR), the platform entry points (`Intent` in `:androidApp`, `onOpenURL` in `iosApp`) parse the URL into a `NavRoute` and call `navigator.goTo(...)`.
- `:androidApp` contains no navigation code. It only hosts `App()`.

### Not used here

Older KMP guides use **Navigation 2**: `NavController`, `NavHost`, `NavGraphBuilder.<feature>Graph(...)`, `composable<Route>`, `backStackEntry.toRoute()`, routes declared in each feature, and cross-feature navigation through lambda callbacks. None of that exists in this template. When porting such code:

| Navigation 2 | Here |
| --- | --- |
| `NavHost(navController, startDestination)` in the app | `NavigationHost(startRoute) { navigator -> … }` (`core:navigation`) |
| `NavGraphBuilder.<feature>Graph(navController, callbacks)` | `EntryProviderScope<NavRoute>.<feature>Entries(navigator)` |
| `composable<Route> { entry -> entry.toRoute<Route>() }` | `entry<Route> { route -> … }`: the route arrives typed |
| `navController.navigate(route)` / `popBackStack()` | `navigator.goTo(route)` / `navigator.goBack()`, called from the `Entry` on an effect |
| A route imported from another feature, or a callback to reach it | every route is in `core:navigation`, so any feature can `goTo` it |

Shared code only uses the JetBrains artifacts that `cmp.feature` and `core:navigation` add (`org.jetbrains.androidx.navigation3:navigation3-ui`, `org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-navigation3`). The Android-only `androidx.navigation:*` / `androidx.navigation3:*` coordinates never go in `commonMain`. Routes need `@Serializable`, so `core:navigation` applies the `serialization` plugin; a feature declares no routes and needs nothing for this.

---

## Naming

| Thing | Pattern | Example |
| --- | --- | --- |
| Feature route group | `route/<Feature>Route.kt` in `core:navigation`, `sealed interface <Feature>Route` | `ArticlesRoute` |
| Route | a noun inside its group | `ArticlesRoute.Detail` |
| Feature entries | `navigation/<Feature>Entries.kt`, `fun EntryProviderScope<NavRoute>.<feature>Entries(navigator)` | `articlesEntries` |
| Stateful screen entry | `<Screen>Entry` | `ArticleDetailEntry` |

---

## Checklist: adding a screen

- [ ] Add the route to its feature's sealed group in `core:navigation/route/`. A new feature group also gets one `subclassesOfSealed<…>()` line in `RouteSerializers.kt` and one line in `RouteSerializersTest`.
- [ ] Add an `entry<…> { … }` in the feature's `<feature>Entries`. A new feature also gets one `<feature>Entries(navigator)` call in `App()`.
- [ ] The `Entry` creates the ViewModel with `koinViewModel` and maps effects to `Navigator` calls.
- [ ] Non-root screens have a visible back button.
- [ ] The route holds only IDs and primitives.
- [ ] Multi-step flows share data through a flow-scoped store, not a global object.