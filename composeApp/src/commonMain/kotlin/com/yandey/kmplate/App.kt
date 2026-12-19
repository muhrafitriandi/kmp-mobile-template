package com.yandey.kmplate

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import co.touchlab.kermit.Logger
import com.yandey.kmplate.appearance.AppearanceViewModel
import com.yandey.kmplate.appearance.SystemBarsFollowTheme
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.navigation.NavRoute
import com.yandey.kmplate.core.navigation.NavigationHost
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.navigation.breadcrumb
import com.yandey.kmplate.core.navigation.deeplink.DeepLinkInbox
import com.yandey.kmplate.core.navigation.deeplink.DeepLinkParser
import com.yandey.kmplate.core.navigation.route.ArticlesRoute
import com.yandey.kmplate.core.observability.CrashReporter
import com.yandey.kmplate.core.observability.LogTags
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.message.UserMessageHost
import com.yandey.kmplate.feature.articles.presentation.navigation.articlesDeepLinks
import com.yandey.kmplate.feature.articles.presentation.navigation.articlesEntries
import com.yandey.kmplate.feature.backgroundtasks.presentation.navigation.backgroundTasksEntries
import com.yandey.kmplate.feature.registration.presentation.navigation.registrationEntries
import com.yandey.kmplate.feature.settings.presentation.navigation.settingsEntries
import kotlinx.serialization.modules.EmptySerializersModule
import kotlinx.serialization.modules.SerializersModule
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * Root of the shared UI: the start route, which screens exist and which links open them. Everything around them (theme,
 * messages, logging, deep links) is [AppShell].
 */
@Composable
fun App() = AppShell(
    startRoute = ArticlesRoute.List, // sample:articles
    // shell:articles startRoute = ShellRoute.Home,
    // One parser per feature, like the entries below.
    deepLinkParsers = listOf(articlesDeepLinks), // sample:articles
    // shell:articles deepLinkParsers = emptyList(),
) {
    // One line per feature.
    articlesEntries(navigator = it) // sample:articles
    settingsEntries(navigator = it) // sample:settings
    registrationEntries(navigator = it) // sample:registration
    backgroundTasksEntries(navigator = it) // sample:backgroundtasks
    // shell:articles shellEntries()
}

/**
 * The app's frame, the same for every app: the theme (through `AppearanceSource`, so no feature is needed), the message
 * host and the navigation host with refused-route logging, crash breadcrumbs and deep links. It draws once the theme is
 * known, so its first frame already has the user's choice. [App] fills it in; the shell tests fill it with the fake feature from `core:testing` ([routeSerializers]).
 */
@Composable
internal fun AppShell(
    startRoute: NavRoute,
    deepLinkParsers: List<DeepLinkParser>,
    routeSerializers: SerializersModule = EmptySerializersModule(),
    entries: EntryProviderScope<NavRoute>.(Navigator) -> Unit,
) {
    val userMessages = koinInject<UserMessageController>()
    val appearanceState by koinViewModel<AppearanceViewModel>().state.collectAsStateWithLifecycle()
    // Nothing is drawn until the stored theme is known, at most APPEARANCE_WAIT_LIMIT (ADR 0023); Android keeps its splash.
    val appearance = appearanceState.appearance ?: return
    SystemBarsFollowTheme(appearance.themeMode)
    AppTheme(themeMode = appearance.themeMode, dynamicColor = appearance.dynamicColor) {
        // The message host sits above the navigation host, so a message outlives the screen that sent it.
        Box(Modifier.fillMaxSize()) {
            AppNavigation(startRoute, deepLinkParsers, routeSerializers, entries)
            UserMessageHost(
                controller = userMessages,
                modifier = Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)),
            )
        }
    }
}

@Composable
private fun AppNavigation(
    startRoute: NavRoute,
    deepLinkParsers: List<DeepLinkParser>,
    routeSerializers: SerializersModule,
    entries: EntryProviderScope<NavRoute>.(Navigator) -> Unit,
) {
    val appLogger = koinInject<Logger>()
    val logger = remember(appLogger) { appLogger.withTag(LogTags.NAVIGATION) }
    val crashReporter = koinInject<CrashReporter>()
    val deepLinks = koinInject<DeepLinkInbox>()
    NavigationHost(
        startRoute = startRoute,
        // A route without an entry: a feature's entries not wired in App(), or a bad deep link.
        onRefusedRoute = { route ->
            logger.w { "No entry for $route: navigation ignored" }
            crashReporter.log("Navigation refused: ${route.breadcrumb()}")
        },
        // Breadcrumbs: the screens before a crash, by type only (never route arguments).
        onRouteShown = { route -> crashReporter.log("Screen: ${route.breadcrumb()}") },
        deepLinks = deepLinks.links,
        deepLinkParsers = deepLinkParsers,
        routeSerializers = routeSerializers,
        entries = entries,
    )
}