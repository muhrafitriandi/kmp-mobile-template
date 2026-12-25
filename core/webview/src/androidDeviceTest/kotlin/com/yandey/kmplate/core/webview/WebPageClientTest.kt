package com.yandey.kmplate.core.webview

import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import androidx.test.platform.app.InstrumentationRegistry
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.shouldBe
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.AfterTest
import kotlin.test.Test

/** A real WebView on pages served from memory: nothing leaves the device, and what would have is recorded. */
class WebPageClientTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val state = WebPageState(onExternalLink = {})
    private val requested = CopyOnWriteArrayList<String>()
    private lateinit var webView: WebView

    @AfterTest
    fun destroy() = onMain { webView.destroy() }

    @Test
    fun anAllowedPage_loads() {
        load(page = "<title>Help</title>")

        waitFor { state.status == WebPageStatus.LOADED }
        onMain { webView.title } shouldBe "Help"
    }

    @Test
    fun aPageThatRedirectsOutsideTheAllowedSites_neverGetsThere() {
        load(page = """<title>Help</title><meta http-equiv="refresh" content="0;url=$OUTSIDE">""")

        waitFor { state.status != WebPageStatus.LOADING }
        settle()
        requested shouldContain PAGE
        requested shouldNotContain OUTSIDE
        onMain { webView.url } shouldBe PAGE
    }

    @Test
    fun aFormThatPostsOutsideTheAllowedSites_isNotSent() {
        load(javaScript = true, page = """<form method="post" action="$OUTSIDE"><input name="a" value="1"></form><script>document.forms[0].submit()</script>""")

        waitFor { state.status == WebPageStatus.FAILED }
        requested shouldNotContain OUTSIDE
    }

    @Test
    fun scripts_runOnlyWhenAskedFor() {
        val page = "<title>Off</title><script>document.title = 'On'</script>"

        load(page)
        waitFor { state.status == WebPageStatus.LOADED }
        onMain { webView.title } shouldBe "Off"
        destroy()

        state.retry()
        load(page, javaScript = true)
        waitFor { state.status == WebPageStatus.LOADED }
        onMain { webView.title } shouldBe "On"
    }

    @Test
    fun theDevicesFiles_areOutOfReach() {
        load(page = "", javaScript = true)

        onMain { webView.settings.allowFileAccess } shouldBe false
        onMain { webView.settings.allowContentAccess } shouldBe false
    }

    @Test
    fun aMissingPage_fails() {
        load(page = null)

        waitFor { state.status == WebPageStatus.FAILED }
    }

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

    private fun load(
        page: String?,
        javaScript: Boolean = false,
        bridge: WebBridge<*, *>? = null,
        bridgeSites: WebSites = WebSites.parse("help.example.com"),
    ) = onMain {
        webView = createWebView(instrumentation.targetContext, javaScript || bridge != null)
        bridge?.let { webView.connect(it, bridgeSites) }
        webView.webViewClient = MemoryClient(page)
        webView.loadUrl(PAGE)
    }

    /** Serves [page] at [PAGE] and a 404 without one. Records only what the real client let through. */
    private inner class MemoryClient(private val page: String?) : WebPageClient(WebSites.parse("help.example.com"), state) {
        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
            super.shouldInterceptRequest(view, request)?.let { return it }
            requested += request.url.toString()
            return if (page == null) {
                WebResourceResponse("text/html", "utf-8", 404, "Not Found", emptyMap(), "".byteInputStream())
            } else {
                WebResourceResponse("text/html", "utf-8", page.byteInputStream())
            }
        }
    }

    private fun <T> onMain(block: () -> T): T {
        var result: Result<T>? = null
        instrumentation.runOnMainSync { result = runCatching(block) }
        return checkNotNull(result).getOrThrow()
    }

    private fun waitFor(condition: () -> Boolean) {
        val end = System.nanoTime() + TIMEOUT_NANOS
        while (!onMain(condition)) {
            check(System.nanoTime() < end) { "Timed out: ${state.status}, requested $requested" }
            Thread.sleep(POLL_MILLIS)
        }
    }

    /** Long enough for a redirect that wasn't stopped to be requested. */
    private fun settle() = Thread.sleep(SETTLE_MILLIS)

    private companion object {
        const val PAGE = "https://help.example.com/faq"
        const val OUTSIDE = "https://evil.test/"
        const val TIMEOUT_NANOS = 20_000_000_000
        const val POLL_MILLIS = 50L
        const val SETTLE_MILLIS = 1_000L
    }
}