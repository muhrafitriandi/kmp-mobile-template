package com.yandey.kmplate

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.navigation.deeplink.DeepLinkInbox
import com.yandey.kmplate.core.presentation.message.MessageDuration
import com.yandey.kmplate.core.presentation.message.UserMessage
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.testing.navigation.FakeRoute
import com.yandey.kmplate.core.testing.navigation.fakeDeepLinks
import com.yandey.kmplate.core.testing.navigation.fakeDetailLink
import com.yandey.kmplate.core.testing.navigation.fakeEntries
import com.yandey.kmplate.core.testing.navigation.fakeRouteSerializers
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import org.koin.core.context.stopKoin
import org.koin.mp.KoinPlatform
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.minutes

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
    fun theShell_showsTheStartRoute() = runComposeUiTest(testTimeout = SHELL_TEST_TIMEOUT) {
        enablePlatformAccessibilityChecks()
        setContent { FakeApp() }

        onNodeWithText("Fake home").assertIsDisplayed()
    }

    @Test
    fun theShell_opensAScreen() = runComposeUiTest(testTimeout = SHELL_TEST_TIMEOUT) {
        enablePlatformAccessibilityChecks()
        setContent { FakeApp() }

        onNodeWithText("Open detail 1").performClick()

        onNodeWithText("Fake detail 1").assertIsDisplayed()
    }

    @Test
    fun aScreenOpenedByTheNavigator_closesWithBack() = runComposeUiTest(testTimeout = SHELL_TEST_TIMEOUT) {
        enablePlatformAccessibilityChecks()
        lateinit var navigator: Navigator
        setContent { FakeApp { navigator = it } }

        runOnIdle { navigator.goTo(FakeRoute.Detail(id = 2)) }
        onNodeWithText("Fake detail 2").assertIsDisplayed()
        onNodeWithText("Back").performClick()

        onNodeWithText("Fake home").assertIsDisplayed()
    }

    @Test
    fun aDeepLink_opensItsScreen_overTheStartRoute() = runComposeUiTest(testTimeout = SHELL_TEST_TIMEOUT) {
        enablePlatformAccessibilityChecks()
        // Before the first frame, like a link that cold-starts the app (Android MainActivity / iOS onOpenURL → openDeepLink).
        KoinPlatform.getKoin().get<DeepLinkInbox>().open(fakeDetailLink(id = 7))
        setContent { FakeApp() }

        onNodeWithText("Fake detail 7").assertIsDisplayed()
        onNodeWithText("Back").performClick()
        onNodeWithText("Fake home").assertIsDisplayed()
    }

    @Test
    fun aUserMessage_isShownOverTheScreens() = runComposeUiTest(testTimeout = SHELL_TEST_TIMEOUT) {
        enablePlatformAccessibilityChecks()
        setContent { FakeApp() }

        KoinPlatform.getKoin().get<UserMessageController>().post(UserMessage(UiText.Dynamic("Saved"), duration = MessageDuration.Long))

        onNodeWithText("Saved").assertIsDisplayed()
    }
}

/**
 * This class sorts first among `:composeApp`'s simulator tests, so its first test pays for the cold simulator (the first
 * composition of the whole app). On CI that took more than the default minute (#120): whichever test ran first timed out.
 */
private val SHELL_TEST_TIMEOUT = 3.minutes

/** [AppShell] as `App()` uses it, with the fake feature in place of the real ones. */
@Composable
private fun FakeApp(onNavigator: (Navigator) -> Unit = {}) =
    AppShell(startRoute = FakeRoute.Home, deepLinkParsers = listOf(fakeDeepLinks), routeSerializers = fakeRouteSerializers) {
        onNavigator(it)
        fakeEntries(navigator = it)
    }