package com.yandey.kmplate.core.webview

import android.os.Build
import androidx.test.filters.SdkSuppress
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlin.test.Test

/** A phone updates its web view, an emulator keeps the one of its Android: that of Android 8 is too old for a bridge (2021). */
@SdkSuppress(minSdkVersion = Build.VERSION_CODES.P)
class WebBridgeConnectionTest : WebViewTest() {
    @Test
    fun aMessage_goesBothWays() {
        val received = mutableListOf<FromTestPage>()
        val bridge = testBridge { received += it }
        onMain { bridge.send(ToTestPage.ShowName("Ada \"</script>\"")) }

        load(
            page = """<script>
                appBridge.onmessage = (event) => appBridge.postMessage(JSON.stringify({ type: "paid", orderId: JSON.parse(event.data).name }));
                appBridge.postMessage(JSON.stringify({ type: "ready" }));
            </script>""",
            bridge = bridge,
        )

        waitFor { received.size == 2 }
        onMain { received.toList() } shouldBe listOf(FromTestPage.Ready, FromTestPage.Paid("Ada \"</script>\""))
    }

    @Test
    fun aPageOfAnotherSite_andEmbeddedContent_cantSendAMessage() {
        val received = mutableListOf<FromTestPage>()
        val send = """window.appBridge?.postMessage(JSON.stringify({ type: "ready" }));"""

        // The page of an allowed site embeds itself: only the site of the frame is right, not the frame.
        load(page = "<script>if (top !== self) { $send } else { document.write('<iframe src=\"/embedded\"></iframe>'); }</script>", bridge = testBridge { received += it })
        waitFor { state.status == WebPageStatus.LOADED }
        settle()
        onMain { received.toList() }.shouldBeEmpty()
        destroy()

        // The web view is told of another site than the one whose page it shows.
        state.retry()
        load(page = "<title>Shown</title><script>$send</script>", bridge = testBridge { received += it }, bridgeSites = WebSites.parse("other.example.com"))
        waitFor { state.status == WebPageStatus.LOADED }
        settle()
        onMain { received.toList() }.shouldBeEmpty()
    }
}