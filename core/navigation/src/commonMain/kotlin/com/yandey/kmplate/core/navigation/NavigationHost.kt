package com.yandey.kmplate.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.serialization.NavBackStackSerializer
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import com.yandey.kmplate.core.navigation.deeplink.DeepLinkParser
import com.yandey.kmplate.core.navigation.deeplink.resolveDeepLink
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.modules.EmptySerializersModule
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.plus

/**
 * The app's navigation host. The app decides only what is app-specific: the [startRoute] and which [entries] exist
 * (`articlesEntries(navigator)`, …), plus what happens to a refused route ([onRefusedRoute], e.g. log it) and to each route
 * that comes on top of the back stack ([onRouteShown], e.g. a crash breadcrumb), including the start route and back.
 * Each URL from [deepLinks] replaces the back stack with what [deepLinkParsers] make of it, or the start route
 * ([resolveDeepLink]). Each value from [returnsToStart] replaces it with the start route.
 * [routeSerializers] adds routes from outside this module to the ones the back stack can save and
 * restore: tests use it for the fake feature in `core:testing`, an app never needs it. [whileSensitive] is composed next to
 * each [SensitiveRoute] for as long as its screen is drawn, which is longer than it is on top: a screen that is left is
 * still drawn during the transition. With [twoPanes] (a wide window, the
 * app decides), a list entry and the detail on top of it ([ListDetail]) are drawn side by side, with [paneSeparator]
 * between them. The back stack, its restoration, screen results ([ResultKey]), ViewModel scoping and the refusal of routes
 * without an entry are the same for every app.
 */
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
    whileSensitive: @Composable () -> Unit = {},
    twoPanes: Boolean = false,
    paneSeparator: @Composable () -> Unit = {},
    entries: EntryProviderScope<NavRoute>.(Navigator) -> Unit,
) {
    val backStack = rememberSerializable(
        configuration = remember(routeSerializers) { SavedStateConfiguration { serializersModule = routeSerializersModule + routeSerializers } },
        serializer = NavBackStackSerializer(PolymorphicSerializer(NavRoute::class)),
    ) { NavBackStack(startRoute) }
    // Results sent back and not read yet are saved with the back stack, so process death on Android between the two loses neither.
    val results = rememberSaveable(saver = PendingResults.Saver) { PendingResults() }

    val currentOnRefusedRoute by rememberUpdatedState(onRefusedRoute)
    val currentOnRouteShown by rememberUpdatedState(onRouteShown)
    val currentWhileSensitive by rememberUpdatedState(whileSensitive)
    LaunchedEffect(backStack) {
        snapshotFlow { backStack.lastOrNull() }.filterNotNull().distinctUntilChanged().collect { currentOnRouteShown(it) }
    }
    val frameScope = rememberCoroutineScope()
    val (navigator, provideEntry) = remember(backStack, results) {
        // The entries need the navigator, and the navigator asks the entries whether a route exists: one is read lazily.
        lateinit var provider: (NavRoute) -> NavEntry<NavRoute>
        lateinit var navigator: BackStackNavigator
        navigator = BackStackNavigator(
            backStack = backStack,
            results = results,
            isRegistered = { route -> provider(route).contentKey != Unregistered },
            onRefused = { route -> currentOnRefusedRoute(route) },
            // A push counts as shown once the next frame is drawn (in a test with autoAdvance off, not before it advances).
            onPush = {
                frameScope.launch {
                    withFrameNanos { }
                    navigator.onPushShown()
                }
            },
        )
        val registered = entryProvider<NavRoute>(fallback = { route -> NavEntry(route, contentKey = Unregistered) {} }) { entries(navigator) }
        provider = { route -> if (route is SensitiveRoute) registered(route).with(route) { currentWhileSensitive() } else registered(route) }
        navigator to provider
    }
    require(provideEntry(startRoute).contentKey != Unregistered) { "No entry for the start route $startRoute" }

    val currentParsers by rememberUpdatedState(deepLinkParsers)
    LaunchedEffect(navigator, deepLinks) {
        deepLinks.collect { url -> navigator.replaceStack(resolveDeepLink(url, currentParsers, startRoute)) }
    }
    LaunchedEffect(navigator, returnsToStart, startRoute) {
        returnsToStart.collect { navigator.replaceAll(startRoute) }
    }

    val currentSeparator by rememberUpdatedState(paneSeparator)
    val sceneStrategy = remember(twoPanes) { ListDetailSceneStrategy<NavRoute>(twoPanes) { currentSeparator() } }
    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = { navigator.goBack() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            // A ViewModel per entry, cleared when the entry is popped.
            rememberViewModelStoreNavEntryDecorator(),
        ),
        // A route restored after an app update removed its screen renders nothing instead of crashing.
        entryProvider = provideEntry,
        // One pane unless the window is wide and the top entries are a list and its detail.
        sceneStrategies = listOf(sceneStrategy),
    )
}

/** This entry with [extra] composed next to its content. */
private fun NavEntry<NavRoute>.with(route: NavRoute, extra: @Composable () -> Unit): NavEntry<NavRoute> {
    val entry = this
    return NavEntry(route, contentKey = entry.contentKey, metadata = entry.metadata) {
        extra()
        entry.Content()
    }
}

/** Marks the fallback entry, so a route without an entry can be told apart from a registered one. */
private data object Unregistered