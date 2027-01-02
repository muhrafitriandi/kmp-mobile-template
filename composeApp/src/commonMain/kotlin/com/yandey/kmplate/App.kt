package com.yandey.kmplate
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import co.touchlab.kermit.Logger
import coil3.compose.setSingletonImageLoaderFactory
import com.yandey.kmplate.appearance.AppearanceViewModel
import com.yandey.kmplate.appearance.SystemBarsFollowTheme
import com.yandey.kmplate.composeapp.generated.resources.Res
import com.yandey.kmplate.composeapp.generated.resources.login_expired
import com.yandey.kmplate.core.common.report.CrashReporter
import com.yandey.kmplate.core.designsystem.component.Separator
import com.yandey.kmplate.core.designsystem.layout.currentDeviceConfiguration
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.navigation.NavRoute
import com.yandey.kmplate.core.navigation.NavigationHost
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.navigation.breadcrumb
import com.yandey.kmplate.core.navigation.deeplink.DeepLinkInbox
import com.yandey.kmplate.core.navigation.deeplink.DeepLinkParser
import com.yandey.kmplate.core.navigation.route.ArticlesRoute
import com.yandey.kmplate.core.network.LoginExpiry
import com.yandey.kmplate.core.network.VersionSupport
import com.yandey.kmplate.core.observability.LogTags
import com.yandey.kmplate.core.platform.ExternalActions
import com.yandey.kmplate.core.platform.language.LanguageSetting
import com.yandey.kmplate.core.presentation.launch.LaunchScreenHolds
import com.yandey.kmplate.core.presentation.launch.LocalLaunchScreenHolds
import com.yandey.kmplate.core.presentation.message.MessageDuration
import com.yandey.kmplate.core.presentation.message.UserMessage
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.message.UserMessageHost
import com.yandey.kmplate.core.presentation.sheet.SheetController
import com.yandey.kmplate.core.presentation.sheet.SheetHost
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.feature.articles.presentation.navigation.articlesDeepLinks
import com.yandey.kmplate.feature.articles.presentation.navigation.articlesEntries
import com.yandey.kmplate.feature.backgroundtasks.presentation.navigation.backgroundTasksEntries
import com.yandey.kmplate.feature.privatenote.presentation.navigation.privateNoteEntries
import com.yandey.kmplate.feature.publishers.presentation.navigation.publishersEntries
import com.yandey.kmplate.feature.registration.presentation.navigation.registrationEntries
import com.yandey.kmplate.feature.reminders.presentation.navigation.remindersDeepLinks
import com.yandey.kmplate.feature.reminders.presentation.navigation.remindersEntries
import com.yandey.kmplate.feature.reports.presentation.navigation.reportsEntries
import com.yandey.kmplate.feature.settings.presentation.navigation.settingsEntries
import com.yandey.kmplate.feature.webpages.presentation.navigation.webpagesEntries
import com.yandey.kmplate.image.AppImages
import com.yandey.kmplate.integrity.IntegrityGate
import com.yandey.kmplate.integrity.IntegritySheet
import com.yandey.kmplate.locale.InLanguage
import com.yandey.kmplate.privacy.ProtectScreen
import com.yandey.kmplate.privacy.rememberScreenProtection
import com.yandey.kmplate.startup.LaunchCover
import com.yandey.kmplate.startup.LaunchGate
import com.yandey.kmplate.startup.rememberLaunchCovered
import com.yandey.kmplate.update.StorePage
import com.yandey.kmplate.update.UpdateSheet
import kotlinx.coroutines.flow.onEach
import kotlinx.serialization.modules.EmptySerializersModule
import kotlinx.serialization.modules.SerializersModule
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * Root of the shared UI: the start route, which screens exist and which links open them. Everything around them (theme,
 * messages, logging, deep links) is [AppShell]. [onFirstScreen] is called once the first screen has something to draw:
 * Android's splash screen stays until then (ADR 0023).
 */
@Composable
fun App(onFirstScreen: () -> Unit = {}) = AppShell(
    startRoute = ArticlesRoute.List, // sample:articles
    // shell:articles startRoute = ShellRoute.Home,
    // One parser per feature, like the entries below.
    deepLinkParsers = listOf(
        articlesDeepLinks, // sample:articles
        remindersDeepLinks(startRoute = ArticlesRoute.List), // sample:reminders
    ),
    onFirstScreen = onFirstScreen,
    entries = appEntries,
)

/** Every screen of the app, one line per feature. */
internal val appEntries: EntryProviderScope<NavRoute>.(Navigator) -> Unit = {
    articlesEntries(navigator = it) // sample:articles
    settingsEntries(navigator = it) // sample:settings
    registrationEntries(navigator = it) // sample:registration
    backgroundTasksEntries(navigator = it) // sample:backgroundtasks
    publishersEntries(navigator = it) // sample:publishers
    webpagesEntries(navigator = it) // sample:webpages
    reportsEntries(navigator = it) // sample:reports
    remindersEntries(navigator = it) // sample:reminders
    privateNoteEntries(navigator = it) // sample:privatenote
    // shell:articles shellEntries()
}

/**
 * The app's frame, the same for every app: the theme (through `AppearanceSource`, so no feature is needed), the message
 * host and the navigation host with refused-route logging, crash breadcrumbs and deep links. It draws once the
 * [LaunchGate] is open, so its first frame has every preloaded value, and stays behind the launch screen until the first
 * screen has something to draw ([LaunchCover], ADR 0023). [App] fills it in; the shell tests fill
 * it with the fake feature from `core:testing` ([routeSerializers]).
 */
@Composable
internal fun AppShell(
    startRoute: NavRoute,
    deepLinkParsers: List<DeepLinkParser>,
    routeSerializers: SerializersModule = EmptySerializersModule(),
    onFirstScreen: () -> Unit = {},
    entries: EntryProviderScope<NavRoute>.(Navigator) -> Unit,
) {
    // Nothing is drawn, and no ViewModel is created, until the preloaded stores are read (ADR 0023): a ViewModel that
    // collects one in its init then starts from the stored value. Android keeps its splash screen until then.
    val launched by koinInject<LaunchGate>().isOpen.collectAsStateWithLifecycle()
    if (!launched) return
    val images = koinInject<AppImages>()
    setSingletonImageLoaderFactory(images::createLoader)
    val launchScreenHolds = remember { LaunchScreenHolds() }
    val covered = rememberLaunchCovered(launchScreenHolds)
    val integrity = koinInject<IntegrityGate>()
    val blockedBy by integrity.blockedBy.collectAsStateWithLifecycle()
    // Checks from the start and again on each return, before the user can do anything.
    LifecycleStartEffect(integrity) {
        integrity.start()
        onStopOrDispose { integrity.stop() }
    }
    val updateRequired by koinInject<VersionSupport>().updateRequired.collectAsStateWithLifecycle()
    val storePage = koinInject<StorePage>()
    val externalActions = koinInject<ExternalActions>()
    val userMessages = koinInject<UserMessageController>()
    val sheets = koinInject<SheetController>()
    InUsersThemeAndLanguage {
        // The message host sits above the navigation host, so a message outlives the screen that sent it.
        Box(Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalLaunchScreenHolds provides launchScreenHolds) {
                AppNavigation(startRoute, deepLinkParsers, routeSerializers, entries)
            }
            UserMessageHost(
                controller = userMessages,
                modifier = Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)),
            )
            val finding = blockedBy
            // A sheet has a window of its own, in front of the launch screen, so it waits for that to go. No other sheet can
            // cover these two: the queue waits until the app can be used.
            when {
                covered -> SheetHost(sheets)
                finding != null -> IntegritySheet(finding, onFix = { integrity.openFix(finding) }, onCheckAgain = integrity::start)
                updateRequired -> UpdateSheet(onUpdate = { externalActions.openUrl(storePage.url) })
                else -> SheetHost(sheets)
            }
            if (covered) LaunchCover(onGone = onFirstScreen)
        }
    }
}

/** What the user chose for the whole app; a change shows in everything the app draws, also in messages and sheets. */
@Composable
private fun InUsersThemeAndLanguage(content: @Composable () -> Unit) {
    val appearance by koinViewModel<AppearanceViewModel>().state.collectAsStateWithLifecycle()
    val language by koinInject<LanguageSetting>().selected.collectAsStateWithLifecycle()
    SystemBarsFollowTheme(appearance.appearance.themeMode)
    AppTheme(themeMode = appearance.appearance.themeMode, dynamicColor = appearance.appearance.dynamicColor) {
        InLanguage(language, content)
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
    val protection = rememberScreenProtection()
    val loginExpiry = koinInject<LoginExpiry>()
    val userMessages = koinInject<UserMessageController>()
    // Back to the start with the reason. What is on the device stays for the next login (ADR 0050).
    val expiredLogins = remember(loginExpiry, userMessages) {
        loginExpiry.expired.onEach { userMessages.post(UserMessage(UiText.Resource(Res.string.login_expired), duration = MessageDuration.Long)) }
    }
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
        returnsToStart = expiredLogins,
        routeSerializers = routeSerializers,
        // A tablet in landscape or a desktop window: a feature's list and detail side by side (compose-adaptive-layouts).
        twoPanes = currentDeviceConfiguration().isWideScreen,
        paneSeparator = { Separator(orientation = Orientation.Vertical) },
        entries = entries,
    )
}