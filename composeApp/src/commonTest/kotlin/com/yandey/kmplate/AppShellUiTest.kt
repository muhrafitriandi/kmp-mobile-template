package com.yandey.kmplate

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.designsystem.component.TopBar
import com.yandey.kmplate.core.designsystem.layout.ScreenScaffold
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.navigation.deeplink.DeepLinkInbox
import com.yandey.kmplate.core.network.TokenProvider
import com.yandey.kmplate.core.network.safeApiCall
import com.yandey.kmplate.core.platform.ExternalActions
import com.yandey.kmplate.core.presentation.message.MessageDuration
import com.yandey.kmplate.core.presentation.message.UserMessage
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.sheet.SheetButton
import com.yandey.kmplate.core.presentation.sheet.SheetController
import com.yandey.kmplate.core.presentation.sheet.SheetMessage
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.core.presentation.state.StatefulContent
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.security.integrity.DeviceIntegrity
import com.yandey.kmplate.core.security.integrity.IntegrityFinding
import com.yandey.kmplate.core.security.integrity.IntegritySignal
import com.yandey.kmplate.core.testing.navigation.FakeRoute
import com.yandey.kmplate.core.testing.navigation.fakeDeepLinks
import com.yandey.kmplate.core.testing.navigation.fakeDetailLink
import com.yandey.kmplate.core.testing.navigation.fakeEntries
import com.yandey.kmplate.core.testing.navigation.fakeRouteSerializers
import com.yandey.kmplate.core.testing.platform.FakeExternalActions
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import com.yandey.kmplate.integrity.FakeDeviceIntegrity
import com.yandey.kmplate.startup.FIRST_SCREEN_LIMIT
import io.kotest.matchers.shouldBe
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondError
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import org.koin.core.context.loadKoinModules
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.koin.mp.KoinPlatform
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/**
 * The app's frame ([AppShell]: theme, message host, navigation host, deep links) on the real Koin graph, filled with the
 * fake feature from `core:testing` instead of a sample, so it keeps running after `remove-samples.sh`. On a device and
 * the iOS simulator, never on the host JVM (`*UiTest`).
 */
@OptIn(ExperimentalTestApi::class)
class AppShellUiTest {
    @BeforeTest
    fun startKoin() = startAppTestKoin()

    @AfterTest
    fun tearDown() = stopKoin()

    @Test
    fun theShell_showsTheStartRoute() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setShellContent { FakeApp() }

        onNodeWithText("Fake home").assertIsDisplayed()
    }

    @Test
    fun theLaunchScreen_stays_untilTheFirstScreenHasSomethingToDraw() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var state by mutableStateOf<LoadState<String>>(LoadState.Loading)
        var shown = false
        setShellContent { LocalFirstApp({ state }, onFirstScreen = { shown = true }) }

        waitForIdle()
        shown shouldBe false

        state = LoadState.Content("Cached")
        waitUntil { shown }
        onNodeWithText("Cached").assertIsDisplayed()
    }

    @Test
    fun aScreenThatNeverGetsReady_doesNotKeepTheLaunchScreen() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var shown = false
        setShellContent { LocalFirstApp({ LoadState.Loading }, onFirstScreen = { shown = true }) }

        waitForIdle()
        shown shouldBe false

        // The test clock drives the limit on Android only. On iOS a coroutine timeout runs in real time, whatever the clock says.
        mainClock.advanceTimeBy(FIRST_SCREEN_LIMIT.inWholeMilliseconds)
        waitUntil(timeoutMillis = (FIRST_SCREEN_LIMIT * 2).inWholeMilliseconds) { shown }
    }

    @Test
    fun theShell_opensAScreen() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setShellContent { FakeApp() }

        onNodeWithText("Open detail 1").performClick()

        onNodeWithText("Fake detail 1").assertIsDisplayed()
    }

    @Test
    fun aScreenOpenedByTheNavigator_closesWithBack() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        lateinit var navigator: Navigator
        setShellContent { FakeApp { navigator = it } }

        runOnIdle { navigator.goTo(FakeRoute.Detail(id = 2)) }
        onNodeWithText("Fake detail 2").assertIsDisplayed()
        onNodeWithText("Back").performClick()

        onNodeWithText("Fake home").assertIsDisplayed()
    }

    @Test
    fun aDeepLink_opensItsScreen_overTheStartRoute() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        // Before the first frame, like a link that cold-starts the app (Android MainActivity / iOS onOpenURL → openDeepLink).
        KoinPlatform.getKoin().get<DeepLinkInbox>().open(fakeDetailLink(id = 7))
        setShellContent { FakeApp() }

        onNodeWithText("Fake detail 7").assertIsDisplayed()
        onNodeWithText("Back").performClick()
        onNodeWithText("Fake home").assertIsDisplayed()
    }

    @Test
    fun aUserMessage_isShownOverTheScreens() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setShellContent { FakeApp() }

        KoinPlatform.getKoin().get<UserMessageController>().post(UserMessage(UiText.Dynamic("Saved"), duration = MessageDuration.Long))

        onNodeWithText("Saved").assertIsDisplayed()
    }

    @Test
    fun aSheet_isShownOverTheScreens() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setShellContent { FakeApp() }

        KoinPlatform.getKoin().get<SheetController>().post(SheetMessage(title = UiText.Dynamic("New terms"), primary = SheetButton(UiText.Dynamic("Accept"))))

        onNodeWithText("New terms").assertIsDisplayed()
    }

    @Test
    fun aRiskyDevice_getsASheetThatNothingCloses_untilTheRiskIsGone() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val device = FakeDeviceIntegrity(listOf(IntegrityFinding(IntegritySignal.DEVELOPER_OPTIONS)))
        loadKoinModules(module { single<DeviceIntegrity> { device } })
        setShellContent { FakeApp() }

        fun isBlocked() = onAllNodesWithText("Developer options are on").fetchSemanticsNodes().isNotEmpty()
        waitUntil { isBlocked() }
        waitForIdle()

        // Its buttons, a swipe down, and another sheet that asks for attention.
        onNodeWithText("Open developer options").performClick()
        onNodeWithText("Check again").performClick()
        onNodeWithText("Developer options are on").performTouchInput { swipeDown(endY = bottom + SWIPE) }
        KoinPlatform.getKoin().get<SheetController>().post(SheetMessage(UiText.Dynamic("Rate the app"), SheetButton(UiText.Dynamic("Rate"))))
        waitForIdle()
        onNodeWithText("Developer options are on").assertIsDisplayed()
        onNodeWithText("Rate the app").assertDoesNotExist()

        device.findings = emptyList()
        onNodeWithText("Check again").performClick()
        waitUntil { !isBlocked() }
        waitUntil { onAllNodesWithText("Rate the app").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun aVersionTheServerRefuses_getsASheetThatOnlyLeadsToTheStore() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val externalActions = FakeExternalActions()
        loadKoinModules(
            module {
                single<HttpClientEngine> { MockEngine { respondError(HttpStatusCode.UpgradeRequired) } }
                single<ExternalActions> { externalActions }
            },
        )
        setShellContent { FakeApp() }
        onNodeWithText("Fake home").assertIsDisplayed()

        // Any request of any feature, through the app's own client.
        runBlocking { safeApiCall<Unit> { KoinPlatform.getKoin().get<HttpClient>().get("v1/anything") } } shouldBe Result.Failure(DataError.Network.UPDATE_REQUIRED)
        waitUntil { onAllNodesWithText("Please update the app").fetchSemanticsNodes().isNotEmpty() }
        waitForIdle()

        onNodeWithText("Update").performClick()
        externalActions.calls shouldBe listOf("openUrl https://store.test/app")
        onNodeWithText("Please update the app").performTouchInput { swipeDown(endY = bottom + SWIPE) }
        KoinPlatform.getKoin().get<SheetController>().post(SheetMessage(UiText.Dynamic("Rate the app"), SheetButton(UiText.Dynamic("Rate"))))
        waitForIdle()
        onNodeWithText("Please update the app").assertIsDisplayed()
        onNodeWithText("Rate the app").assertDoesNotExist()
    }

    @Test
    fun anExpiredLogin_returnsToTheStart_andSaysWhy() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        loadKoinModules(
            module {
                single<HttpClientEngine> { MockEngine { respondError(HttpStatusCode.Unauthorized) } }
                single<TokenProvider> { ExpiredLogin }
            },
        )
        setShellContent { FakeApp() }
        onNodeWithText("Open detail 1").performClick()
        onNodeWithText("Fake detail 1").assertIsDisplayed()

        // Any request of any feature, through the app's own client.
        runBlocking { safeApiCall<Unit> { KoinPlatform.getKoin().get<HttpClient>().get("v1/anything") } } shouldBe Result.Failure(DataError.Network.UNAUTHORIZED)

        waitUntil { onAllNodesWithText("Your login has expired", substring = true).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText("Fake home").assertIsDisplayed()
        onNodeWithText("Fake detail 1").assertDoesNotExist()
    }

    private object ExpiredLogin : TokenProvider {
        override suspend fun current() = BearerTokens(accessToken = "old", refreshToken = null)

        override suspend fun refresh(): BearerTokens? = null
    }

    private companion object {
        const val SWIPE = 1000f
    }
}

/** [AppShell] as `App()` uses it, with the fake feature in place of the real ones. */
@Composable
private fun FakeApp(onNavigator: (Navigator) -> Unit = {}) =
    AppShell(startRoute = FakeRoute.Home, deepLinkParsers = listOf(fakeDeepLinks), routeSerializers = fakeRouteSerializers) {
        onNavigator(it)
        fakeEntries(navigator = it)
    }

/**
 * An app whose start screen reads a local source, in a scaffold like every real screen: that composes its content late.
 * [state] is read in the entry, like a ViewModel's: the navigation host keeps the entries it got first.
 */
@Composable
private fun LocalFirstApp(state: () -> LoadState<String>, onFirstScreen: () -> Unit) =
    AppShell(startRoute = FakeRoute.Home, deepLinkParsers = emptyList(), routeSerializers = fakeRouteSerializers, onFirstScreen = onFirstScreen) {
        entry<FakeRoute.Home> {
            ScreenScaffold(topBar = { TopBar(title = "Home") }) {
                StatefulContent(state(), emptyTitle = "Nothing yet", showLoading = false) { Text(it) }
            }
        }
    }