package com.yandey.kmplate.core.webview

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
import kotlin.test.Test

/** A real WKWebView on pages given as text, at an address of the allowed site. */
class WebPageDelegateTest {
    private val state = WebPageState(onExternalLink = {})
    private val delegate = WebPageDelegate(WebSites.parse("help.example.com"), state)

    @Test
    fun anAllowedPage_loads() {
        val webView = load("<title>Help</title>")

        waitFor { state.status == WebPageStatus.LOADED }
        webView.title shouldBe "Help"
    }

    @Test
    fun aPageThatRedirectsOutsideTheAllowedSites_neverGetsThere() {
        val webView = load("""<title>Help</title><meta http-equiv="refresh" content="0;url=https://evil.test/">""")

        waitFor { state.status != WebPageStatus.LOADING }
        runLoop(seconds = 1.0)
        webView.URL?.absoluteString shouldBe PAGE
        webView.title shouldBe "Help"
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

    private fun load(html: String, at: String = PAGE) = createWebView(javaScript = false).apply {
        navigationDelegate = delegate
        loadHTMLString(html, baseURL = NSURL(string = at))
    }

    private fun waitFor(condition: () -> Boolean) {
        repeat(POLLS) { if (!condition()) runLoop(POLL_SECONDS) }
        check(condition()) { "Timed out: ${state.status}" }
    }

    private fun runLoop(seconds: Double) = NSRunLoop.mainRunLoop.runUntilDate(NSDate.dateWithTimeIntervalSinceNow(seconds))

    private companion object {
        const val PAGE = "https://help.example.com/faq"
        const val POLLS = 200
        const val POLL_SECONDS = 0.1
    }
}