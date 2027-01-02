package com.yandey.kmplate.core.webview

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import platform.Foundation.NSDate
import platform.Foundation.NSError
import platform.Foundation.NSRunLoop
import platform.Foundation.NSURL
import platform.Foundation.NSURLErrorCancelled
import platform.Foundation.NSURLErrorDomain
import platform.Foundation.NSURLErrorTimedOut
import platform.Foundation.dateWithTimeIntervalSinceNow
import platform.Foundation.runUntilDate
import platform.WebKit.WKWebView
import kotlin.test.Test

/** A real WKWebView on pages given as text, at an address of the allowed site. */
class WebPageDelegateTest {
    private val state = WebPageState(onExternalLink = {})
    private val delegate = WebPageDelegate(WebSites.parse("help.example.com"), state)

    @Test
    fun anAllowedPage_loads() {
        val webView = load("<title>Help</title>")

        waitFor { state.status == WebPageStatus.LOADED }
        waitForTitle(webView)
    }

    @Test
    fun aPageThatRedirectsOutsideTheAllowedSites_neverGetsThere() {
        val webView = load("""<title>Help</title><meta http-equiv="refresh" content="0;url=https://evil.test/">""")

        waitFor { state.status != WebPageStatus.LOADING }
        runLoop(seconds = 1.0)
        webView.URL?.absoluteString shouldBe PAGE
        waitForTitle(webView)
    }

    @Test
    fun aPageOfAnotherSite_doesNotLoad() {
        load("<title>Evil</title>", at = "https://evil.test/")

        waitFor { state.status == WebPageStatus.FAILED }
    }

    @Test
    fun scripts_runOnlyWhenAskedFor() {
        createWebView(javaScript = false).configuration.defaultWebpagePreferences.allowsContentJavaScript shouldBe false
        createWebView(javaScript = true).configuration.defaultWebpagePreferences.allowsContentJavaScript shouldBe true
    }

    @Test
    fun aNavigationWeStopped_isNotAFailure() {
        NSError(NSURLErrorDomain, NSURLErrorCancelled, null).isOurOwnRefusal() shouldBe true
        NSError("WebKitErrorDomain", 102, null).isOurOwnRefusal() shouldBe true
        NSError(NSURLErrorDomain, NSURLErrorTimedOut, null).isOurOwnRefusal() shouldBe false
    }

    @Test
    fun aMessage_goesBothWays() {
        val received = mutableListOf<FromTestPage>()
        val bridge = testBridge { received += it }
        bridge.send(ToTestPage.ShowName("Ada \"</script>\""))

        load(
            """<script>
                appBridge.onmessage = (event) => appBridge.postMessage(JSON.stringify({ type: "paid", orderId: JSON.parse(event.data).name }));
                appBridge.postMessage(JSON.stringify({ type: "ready" }));
            </script>""",
            bridge = bridge,
        )

        waitFor { received.size == 2 }
        received shouldBe listOf(FromTestPage.Ready, FromTestPage.Paid("Ada \"</script>\""))
    }

    @Test
    fun aPageOfAnotherSite_andEmbeddedContent_cantSendAMessage() {
        val received = mutableListOf<FromTestPage>()
        // The handler itself, as a page would find it that goes around `appBridge`.
        val send = """window.webkit.messageHandlers.appBridge.postMessage(JSON.stringify({ type: "ready" }));"""

        load("""<iframe srcdoc='<script>$send</script>'></iframe>""", bridge = testBridge { received += it })
        waitFor { state.status == WebPageStatus.LOADED }
        runLoop(seconds = 1.0)
        received.shouldBeEmpty()

        // The page is allowed, but the bridge is for another site.
        state.retry()
        load("<script>$send</script>", bridge = testBridge { received += it }, bridgeSites = WebSites.parse("other.example.com"))
        waitFor { state.status == WebPageStatus.LOADED }
        runLoop(seconds = 1.0)
        received.shouldBeEmpty()
    }

    @Test
    fun aReply_isOnlyEverText() {
        replyScript("""{"name":"\"}); alert(1); ({"}""") shouldBe """window.appBridge.onmessage?.({ data: "{\"name\":\"\\\"}); alert(1); ({\"}" });"""
    }

    private fun load(
        html: String,
        at: String = PAGE,
        bridge: WebBridge<*, *>? = null,
        bridgeSites: WebSites = WebSites.parse("help.example.com"),
    ) = createWebView(javaScript = bridge != null).apply {
        bridge?.let { connect(it, bridgeSites) }
        navigationDelegate = delegate
        loadHTMLString(html, baseURL = NSURL(string = at))
    }

    /** WebKit sends the title on its own, and on a busy Mac it can come after the page is reported as loaded. */
    private fun waitForTitle(webView: WKWebView) = waitFor { webView.title == "Help" }

    private fun waitFor(condition: () -> Boolean) {
        repeat(POLLS) { if (!condition()) runLoop(POLL_SECONDS) }
        check(condition()) { "Timed out: ${state.status}" }
    }

    private fun runLoop(seconds: Double) = NSRunLoop.mainRunLoop.runUntilDate(NSDate.dateWithTimeIntervalSinceNow(seconds))

    private companion object {
        const val PAGE = "https://help.example.com/faq"
        const val POLL_SECONDS = 0.1

        /** A minute: the first page also starts WebKit, which has taken more than 20 s on a CI Mac. */
        const val POLLS = 600
    }
}