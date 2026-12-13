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
import co.touchlab.kermit.Logger
import com.yandey.kmplate.appearance.AppearanceViewModel
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.navigation.NavigationHost
import com.yandey.kmplate.core.navigation.breadcrumb
import com.yandey.kmplate.core.navigation.deeplink.DeepLinkInbox
import com.yandey.kmplate.core.navigation.route.ArticlesRoute
import com.yandey.kmplate.core.observability.CrashReporter
import com.yandey.kmplate.core.observability.LogTags
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.message.UserMessageHost
import com.yandey.kmplate.feature.articles.presentation.navigation.articlesDeepLinks
import com.yandey.kmplate.feature.articles.presentation.navigation.articlesEntries
import com.yandey.kmplate.feature.registration.presentation.navigation.registrationEntries
import com.yandey.kmplate.feature.settings.presentation.mapper.toThemeMode
import com.yandey.kmplate.feature.settings.presentation.navigation.settingsEntries
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * Root of the shared UI: decides the theme (the user's choice from the settings feature), the start route and which
 * screens exist. Nothing is drawn until the stored theme is read, a frame or two behind the splash screen, so the
 * default theme never flashes first.
 */
@Composable
fun App() {
    val userMessages = koinInject<UserMessageController>()
    val appearance by koinViewModel<AppearanceViewModel>().state.collectAsStateWithLifecycle()
    val settings = appearance.settings ?: return
    AppTheme(themeMode = settings.themePreference.toThemeMode(), dynamicColor = settings.dynamicColor) {
        // The message host sits above the navigation host, so a message outlives the screen that sent it.
        Box(Modifier.fillMaxSize()) {
            AppNavigation()
            UserMessageHost(
                controller = userMessages,
                modifier = Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)),
            )
        }
    }
}

@Composable
private fun AppNavigation() {
    val appLogger = koinInject<Logger>()
    val logger = remember(appLogger) { appLogger.withTag(LogTags.NAVIGATION) }
    val crashReporter = koinInject<CrashReporter>()
    val deepLinks = koinInject<DeepLinkInbox>()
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
        settingsEntries(navigator = it)
        registrationEntries(navigator = it)
    }
}