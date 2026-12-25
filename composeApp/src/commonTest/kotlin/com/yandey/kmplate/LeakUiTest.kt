package com.yandey.kmplate

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.testing.memory.ReleaseWatcher
import com.yandey.kmplate.core.testing.navigation.appRoutes
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import com.yandey.kmplate.core.testing.ui.waitPastTheDoubleTapGuard
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldNotBeEmpty
import org.koin.core.context.stopKoin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * Opens and leaves every screen of the app and requires that nothing keeps its ViewModel (ADR 0036). When it names one,
 * open and leave that screen in a debug build: LeakCanary shows what holds it. On a device and the iOS simulator.
 */
@OptIn(ExperimentalTestApi::class)
class LeakUiTest {
    private val watcher = ReleaseWatcher()

    @BeforeTest
    fun startKoin() = startAppTestKoin(offlineDataModule())

    @AfterTest
    fun tearDown() {
        watcher.close()
        stopKoin()
    }

    @Test
    fun everyScreen_isReleased_onceItIsLeft() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        lateinit var navigator: Navigator
        setShellContent { EveryScreenApp { navigator = it } }

        appRoutes.forEach { route ->
            withClue(route) {
                waitPastTheDoubleTapGuard()
                runOnIdle { navigator.goTo(route) }
                onNodeWithText("Fake home").assertDoesNotExist()
                runOnIdle { navigator.goBack() }
                onNodeWithText("Fake home").assertExists()
            }
        }

        watcher.announced.shouldNotBeEmpty()
        val left = TimeSource.Monotonic.markNow()
        var held = watcher.stillHeld()
        while (held.isNotEmpty() && left.elapsedNow() < LIMIT) {
            waitForIdle()
            held = watcher.stillHeld()
        }
        withClue("ViewModels still held after their screens were left") { held.shouldBeEmpty() }
    }

    private companion object {
        val LIMIT = 10.seconds
    }
}