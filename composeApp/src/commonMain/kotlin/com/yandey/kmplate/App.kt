package com.yandey.kmplate

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import co.touchlab.kermit.Logger
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.navigation.NavigationHost
import com.yandey.kmplate.core.navigation.breadcrumb
import com.yandey.kmplate.core.navigation.deeplink.DeepLinkInbox
import com.yandey.kmplate.core.navigation.route.ArticlesRoute
import com.yandey.kmplate.core.observability.CrashReporter
import com.yandey.kmplate.core.observability.LogTags
import com.yandey.kmplate.feature.articles.presentation.navigation.articlesDeepLinks
import com.yandey.kmplate.feature.articles.presentation.navigation.articlesEntries
import org.koin.compose.koinInject

/**
 * Root of the shared UI: decides the theme, the start route and which screens exist. The theme follows the system until
 * a settings store passes the user's ThemeMode in (kmp-compose-components skill, "AppTheme" section).
 */
@Composable
fun App() {
    val appLogger = koinInject<Logger>()
    val logger = remember(appLogger) { appLogger.withTag(LogTags.NAVIGATION) }
    val crashReporter = koinInject<CrashReporter>()
    val deepLinks = koinInject<DeepLinkInbox>()
    AppTheme {
        NavigationHost(
            startRoute = ArticlesRoute.List,
            // A route without an entry: a feature's entries not wired below, or a bad deep link.
            onRefusedRoute = { route ->
                logger.w { "No entry for $route: navigation ignored" }
                crashReporter.log("Navigation refused: ${route.breadcrumb()}")
            },
            // Breadcrumbs: the screens before a crash, by type only (never route arguments).
            onRouteShown = { route -> crashReporter.log("Screen: ${route.breadcrumb()}") },
            deepLinks = deepLinks.links,
            // One parser per feature, like the entries below.
            deepLinkParsers = listOf(articlesDeepLinks),
        ) {
            // One line per feature.
            articlesEntries(navigator = it)
        }
    }
}