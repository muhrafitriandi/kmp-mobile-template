package com.yandey.kmplate.privacy

import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.AppShell
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.testing.navigation.FakeRoute
import com.yandey.kmplate.core.testing.navigation.fakeEntries
import com.yandey.kmplate.core.testing.navigation.fakeRouteSerializers
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import com.yandey.kmplate.setShellContent
import com.yandey.kmplate.startAppTestKoin
import io.kotest.matchers.shouldBe
import org.koin.core.context.stopKoin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/** The real shell and window: a sensitive screen is never drawn in a window others can record. */
@OptIn(ExperimentalTestApi::class)
class ProtectScreenUiTest {
    @BeforeTest
    fun startKoin() = startAppTestKoin()

    @AfterTest
    fun tearDown() = stopKoin()

    @Test
    fun screenshotsAreRefused_fromTheFirstFrameOfASensitiveScreen_toItsLast() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        lateinit var activity: ComponentActivity
        lateinit var navigator: Navigator
        setShellContent {
            activity = LocalActivity.current as ComponentActivity
            AppShell(startRoute = FakeRoute.Home, deepLinkParsers = emptyList(), routeSerializers = fakeRouteSerializers) {
                navigator = it
                fakeEntries(it)
            }
        }
        waitForIdle()

        fun isSecure() = activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0

        fun isDrawn() = onAllNodesWithText("Fake secret").fetchSemanticsNodes().isNotEmpty()
        isSecure() shouldBe false

        mainClock.autoAdvance = false
        runOnUiThread { navigator.goTo(FakeRoute.Secret) }
        while (!isDrawn()) mainClock.advanceTimeByFrame()
        isSecure() shouldBe true
        mainClock.autoAdvance = true
        waitForIdle()
        isSecure() shouldBe true

        mainClock.autoAdvance = false
        runOnUiThread { navigator.goBack() }
        repeat(3) { mainClock.advanceTimeByFrame() }
        isDrawn() shouldBe true
        while (isDrawn()) {
            isSecure() shouldBe true
            mainClock.advanceTimeByFrame()
        }
        mainClock.autoAdvance = true
        waitForIdle()
        isSecure() shouldBe false
    }
}