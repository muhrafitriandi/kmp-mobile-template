package com.yandey.kmplate.feature.webpages.presentation.feedback

import android.os.Build
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.test.filters.SdkSuppress
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import com.yandey.kmplate.core.webview.WebPage
import com.yandey.kmplate.core.webview.bundledPage
import com.yandey.kmplate.core.webview.rememberWebBridge
import com.yandey.kmplate.feature.webpages.presentation.generated.resources.Res
import io.kotest.matchers.shouldBe
import kotlin.test.Test

/** The shipped `feedback.html` in a real web view: its script runs and its messages are the ones the app reads. Android only (ADR 0035). */
@OptIn(ExperimentalTestApi::class)
class FeedbackPageUiTest {
    /** Not on Android 8: the web view of its emulator is too old for a bridge (`WebPageUiTest` in `core:webview`). */
    @SdkSuppress(minSdkVersion = Build.VERSION_CODES.P)
    @Test
    fun thePage_saysItIsReady_andATapOnAStar_isARating() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        // The page's own script, and a tap on the fourth star after it.
        val html = Res.readBytes("files/feedback.html").decodeToString().replace("</body>", "<script>document.querySelectorAll('button')[3].click()</script></body>")
        val received = mutableListOf<FromFeedbackPage>()
        setContent {
            WebPage(
                address = bundledPage(html),
                loading = {},
                failed = {},
                modifier = Modifier.fillMaxSize(),
                bridge = rememberWebBridge<FromFeedbackPage, ToFeedbackPage> { received += it },
            )
        }

        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { received.size == 2 }
        received shouldBe listOf(FromFeedbackPage.Ready, FromFeedbackPage.Rated(stars = 4))
    }

    private companion object {
        const val TIMEOUT_MILLIS = 20_000L
    }
}