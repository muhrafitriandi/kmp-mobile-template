package com.yandey.kmplate.core.webview

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.test.filters.SdkSuppress
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.testing.memory.ReleaseWatcher
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.shouldBe
import kotlin.test.AfterTest
import kotlin.test.Test

/** Android only: Compose's test scene on iOS can't hold a native view (ADR 0035). `WebPageDelegateTest` covers iOS. */
@OptIn(ExperimentalTestApi::class)
class WebPageUiTest {
    private val watcher = ReleaseWatcher()

    @AfterTest
    fun tearDown() = watcher.close()

    @Test
    fun aPageThatCantBeReached_showsTheFailure_andTryingAgainLoadsItOnceMore() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        // `.invalid` never resolves (RFC 2606), with or without a network.
        val address = (WebSites.parse("help.example.invalid").address("https://help.example.invalid/") as Result.Success).data
        var retries = 0
        setContent {
            WebPage(
                address = address,
                loading = { BasicText("Loading") },
                failed = { retry ->
                    BasicText(
                        "Try again",
                        modifier = Modifier.fillMaxSize().clickable {
                            retries++
                            retry()
                        },
                    )
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { onAllNodesWithText("Try again").fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText("Try again").performClick()
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { retries == 1 && onAllNodesWithText("Try again").fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText("Try again").assertIsDisplayed()

        // Both web views are gone although the failure, and so the page's state, is still shown.
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { watcher.announced.size == 2 && watcher.stillHeld().isEmpty() }
    }

    /** The whole way, without a network: the text is served, its script runs, and the bridge accepts its address. */
    @SdkSuppress(minSdkVersion = Build.VERSION_CODES.P)
    @Test
    fun aPageThatShipsWithTheApp_loads_andTalksToIt() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val received = mutableListOf<FromTestPage>()
        val page = bundledPage("""<title>Hi</title><script>appBridge.postMessage(JSON.stringify({ type: "ready" }));</script>""")
        val bridge = testBridge { received += it }
        setContent {
            WebPage(address = page, loading = { BasicText("Loading") }, failed = { BasicText("Failed") }, modifier = Modifier.fillMaxSize(), bridge = bridge)
        }

        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { received.size == 1 && onAllNodesWithText("Loading").fetchSemanticsNodes().isEmpty() }
        received shouldBe listOf(FromTestPage.Ready)
        onNodeWithText("Failed").assertDoesNotExist()
    }

    /** The web view of an Android 8 emulator is from 2017; a bridge needs one from 2021. */
    @SdkSuppress(maxSdkVersion = Build.VERSION_CODES.O_MR1)
    @Test
    fun aWebViewTooOldForTheBridge_showsTheFailure() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent {
            WebPage(address = bundledPage("<title>Hi</title>"), loading = { BasicText("Loading") }, failed = { BasicText("Failed") }, bridge = testBridge { })
        }

        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { onAllNodesWithText("Failed").fetchSemanticsNodes().isNotEmpty() }
    }

    private companion object {
        const val TIMEOUT_MILLIS = 20_000L
    }
}