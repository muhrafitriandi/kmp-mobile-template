---
name: kmp-navigation
description: |
  Navigation 3 for this Kotlin Multiplatform (Android + iOS) template - @Serializable NavKey route keys, the app-owned back stack, the Navigator abstraction, per-feature EntryInstaller bindings collected through Koin, routeSavedStateConfiguration for state restoration, ViewModel scoping per entry and shared flow ViewModels, the unknown-route fallback, back handling at the root, and deep-link entry points. Use this skill whenever adding a screen or route, navigating between screens or features, wiring a feature's entries into the app, passing arguments to a destination, handling back, or touching NavDisplay. Trigger on phrases like "navigation", "navigate to", "add a route", "route key", "NavKey", "NavDisplay", "back stack", "Navigator", "EntryInstaller", "entryProvider", "cross-feature navigation", "routeSavedStateConfiguration", "shared ViewModel", "wizard flow", "deep link", or "back button".
---

# KMP Navigation (Navigation 3)

Navigation 3 using the JetBrains KMP artifacts (see `kmp-mobile-app-template` §Approved stack; `cmp.feature` adds the dependency). In Navigation 3 **the app owns the back stack**, a plain list of keys, and `NavDisplay` renders whatever is on top of it.

> Exact Navigation 3 KMP API names get confirmed in roadmap Phase 3. Update this skill if they differ.

---

## Principles

- **Route keys are `@Serializable` and carry IDs and primitives only**, never domain models.
- **Features never import each other.** A key that another feature opens lives in `core:navigation`. A key used only inside one feature is `internal` to that feature's presentation module.
- **Screens navigate through `Navigator`**, never by touching the back stack or `NavDisplay` directly.
- **Each feature registers its own entries** through an `EntryInstaller`. `:composeApp` collects every installer from Koin and stays unaware of individual features.
- Every key must be registered in **`routeSavedStateConfiguration`** so the back stack survives process death on Android and state restoration on iOS.

---

## Pieces in `core:navigation`

```kotlin
// Navigator.kt: what screens use
interface Navigator {
    fun goTo(key: NavKey)
    fun goBack(): Boolean       // false at the root: the platform handles it
    fun replaceAll(key: NavKey)   // e.g. after sign-in
}

// EntryInstaller.kt: what features implement
fun interface EntryInstaller {
    fun EntryProviderScope<NavKey>.install(navigator: Navigator)
}

// route/ArticlesRoutes.kt: only keys that OTHER features open
@Serializable data class ArticleDetailRoute(val articleId: String) : NavKey

// RouteSavedStateConfiguration.kt: every key must be registered
val routeSavedStateConfiguration = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(ArticleDetailRoute::class, ArticleDetailRoute.serializer())
            // feature-internal keys are registered here too, via the feature's public registration function
        }
    }
}
```

## A feature's entries

```kotlin
// feature:articles:presentation — navigation/ArticlesEntryInstaller.kt
@Serializable internal data object ArticleListRoute : NavKey   // internal: no other feature opens it

@Single(binds = [EntryInstaller::class])
internal class ArticlesEntryInstaller : EntryInstaller {
    override fun EntryProviderScope<NavKey>.install(navigator: Navigator) {
        entry<ArticleListRoute> { ArticleListEntry(navigator) }
        entry<ArticleDetailRoute> { key -> ArticleDetailEntry(key, navigator) }
    }
}
```

The `<Screen>Entry` composable creates the ViewModel with `koinViewModel { parametersOf(key.articleId) }`, so the ViewModel is scoped to that back-stack entry (`kmp-di-koin`). It turns `UiEffect`s into `navigator.goTo(...)` calls (`kmp-presentation-mvi`).

## Wiring in `:composeApp`

```kotlin
@Composable
fun AppNavigation(startKey: NavKey) {
    val backStack = rememberNavBackStack(routeSavedStateConfiguration, startKey)
    val navigator = remember(backStack) { BackStackNavigator(backStack) }
    val installers = remember { getKoin().getAll<EntryInstaller>() }

    NavDisplay(
        backStack = backStack,
        onBack = { navigator.goBack() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),   // ViewModel per entry, cleared when popped
        ),
        entryProvider = entryProvider(
            fallback = { key -> NavEntry(key) { UnknownRouteEntry(key, navigator) } },   // never crash on a missing entry
        ) { installers.forEach { with(it) { install(navigator) } } },
    )
}
```

`BackStackNavigator` (in `:composeApp`) is the only class that changes the back stack.

### Safety nets

- **Unknown key.** If a key reaches the back stack without an `entry<…>` (a feature module missing from `:composeApp`, a typo in a deep link), the `fallback` logs an error through Kermit with the key's class name and shows a small "screen not available" entry with a back button. Debug builds may `error(...)` instead, so the mistake is found early. Never let it crash in release.
- **Back at the root.** `goBack()` with one entry left does nothing and returns `false`. `NavDisplay`'s `onBack` then lets the platform handle it (Android finishes the activity, iOS has no root back). Never pop the last key, because an empty back stack renders nothing.
- `BackStackNavigator.goTo` ignores a key equal to the current top (double taps).

### Sharing a ViewModel between screens

By default each entry gets its own ViewModel, cleared when the entry is popped (`rememberViewModelStoreNavEntryDecorator`). That is the right scope for almost everything.

For a **multi-step flow** whose steps edit one draft (sign-up wizard, checkout):
1. Prefer **no shared ViewModel**: the steps write to a flow-scoped repository or store in the feature's data layer, and each step's ViewModel reads it. Process death and testing stay simple.
2. If the steps really need one ViewModel, create it with the `ViewModelStoreOwner` captured **outside** `NavDisplay` (in `AppNavigation`, passed down through a `CompositionLocal`). It then lives as long as the app's root screen, so clear its state explicitly when the flow finishes or is abandoned.

Never use a global object as navigation or flow state.

---

## Platform behavior

- **Back**: Android system back and predictive back reach `onBack`. On iOS, the swipe-back gesture is handled by Compose Multiplatform. iOS has no system back button, so every non-root screen needs a visible back button in its top bar.
- **Intercepting back** inside a screen: use the multiplatform back handler (`org.jetbrains.compose.ui:ui-backhandler`), never `androidx.activity.compose.BackHandler`.
- **Deep links** are out of foundation scope. When added (via ADR), the platform entry points (`Intent` in `:androidApp`, `onOpenURL` in `iosApp`) parse the URL into a `NavKey` and call `navigator.goTo(...)`.
- `:androidApp` contains no navigation code. It only hosts `App()`.

---

## Naming

| Thing | Pattern | Example |
| --- | --- | --- |
| Route key | `<Destination>Route` | `ArticleDetailRoute` |
| Shared keys file | `route/<Feature>Routes.kt` in `core:navigation` | `ArticlesRoutes.kt` |
| Installer | `<Feature>EntryInstaller` | `ArticlesEntryInstaller` |
| Stateful screen entry | `<Screen>Entry` | `ArticleDetailEntry` |

---

## Checklist: adding a screen

- [ ] Create the key: `internal` in the feature, or in `core:navigation` if another feature opens it.
- [ ] Register the key in `routeSavedStateConfiguration`.
- [ ] Add an `entry<Key> { … }` in the feature's `EntryInstaller` (`@Single(binds = [EntryInstaller::class])`).
- [ ] The `Entry` creates the ViewModel with `koinViewModel` and maps effects to `Navigator` calls.
- [ ] Non-root screens have a visible back button.
- [ ] The key holds only IDs and primitives.
- [ ] Multi-step flows share data through a flow-scoped store, not a global object.
