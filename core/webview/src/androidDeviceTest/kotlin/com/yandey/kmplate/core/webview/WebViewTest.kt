package com.yandey.kmplate.core.webview

import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import androidx.test.platform.app.InstrumentationRegistry
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.AfterTest

/** The pages the tests load, and where they must not get. */
internal const val PAGE = "https://help.example.com/faq"
internal const val OUTSIDE = "https://evil.test/"

/** A real WebView on pages served from memory: nothing leaves the device, and what would have is recorded. */
abstract class WebViewTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    internal val state = WebPageState(onExternalLink = {})
    protected val requested = CopyOnWriteArrayList<String>()
    protected lateinit var webView: WebView

    @AfterTest
    fun destroy() = onMain { if (::webView.isInitialized) webView.destroy() }

    internal fun load(
        page: String,
        javaScript: Boolean = false,
        bridge: WebBridge<*, *>? = null,
        bridgeSites: WebSites = WebSites.parse("help.example.com"),
    ) = onMain {
        webView = createWebView(instrumentation.targetContext, javaScript || bridge != null)
        bridge?.let { webView.connect(it, bridgeSites) }
        webView.webViewClient = MemoryClient(page)
        webView.loadUrl(PAGE)
    }

    internal fun load(url: String, client: WebPageClient) = onMain {
        webView = createWebView(instrumentation.targetContext, javaScript = false)
        webView.webViewClient = client
        webView.loadUrl(url)
    }

    /** Serves [page] at [PAGE]. Records only what the real client let through. */
    private inner class MemoryClient(private val page: String) : WebPageClient(WebSites.parse("help.example.com"), state) {
        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
            super.shouldInterceptRequest(view, request)?.let { return it }
            requested += request.url.toString()
            return WebResourceResponse("text/html", "utf-8", page.byteInputStream())
        }
    }

    protected fun <T> onMain(block: () -> T): T {
        var result: Result<T>? = null
        instrumentation.runOnMainSync { result = runCatching(block) }
        return checkNotNull(result).getOrThrow()
    }

    protected fun waitFor(condition: () -> Boolean) {
        val end = System.nanoTime() + TIMEOUT_NANOS
        while (!onMain(condition)) {
            check(System.nanoTime() < end) { "Timed out: ${state.status}, requested $requested" }
            Thread.sleep(POLL_MILLIS)
        }
    }

    /** Long enough for a redirect that wasn't stopped to be requested. */
    protected fun settle() = Thread.sleep(SETTLE_MILLIS)

    private companion object {
        const val TIMEOUT_NANOS = 20_000_000_000
        const val POLL_MILLIS = 50L
        const val SETTLE_MILLIS = 1_000L
    }
}