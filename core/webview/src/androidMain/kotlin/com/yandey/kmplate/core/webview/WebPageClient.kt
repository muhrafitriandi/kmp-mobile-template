package com.yandey.kmplate.core.webview

import android.graphics.Bitmap
import android.net.http.SslError
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import java.net.HttpURLConnection.HTTP_FORBIDDEN

/** Keeps the page on the allowed [sites], answers with [html] when the page ships with the app, and tells [state] what happens. */
internal open class WebPageClient(
    private val sites: WebSites,
    private val state: WebPageState,
    private val html: String? = null,
    private val onNewPage: () -> Unit = {},
) : WebViewClient() {
    /** Links, redirects and scripts. Not the first page, and not a form that posts: those reach [shouldInterceptRequest]. */
    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        val url = request.url.toString()
        val decision = sites.decide(url, mainFrame = request.isForMainFrame, tapped = request.hasGesture() && !request.isRedirect)
        when (decision) {
            // Not in onPageStarted: the new page's first message can be here before that.
            NavigationDecision.LOAD -> if (request.isForMainFrame) onNewPage()

            NavigationDecision.OPEN_OUTSIDE -> state.onExternalLink(url)

            NavigationDecision.REFUSE -> if (request.isForMainFrame) state.onRefused()
        }
        return decision != NavigationDecision.LOAD
    }

    /** Runs on a background thread, before anything is sent. */
    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
        val allowed = !request.isForMainFrame || sites.allows(request.url.toString())
        return when {
            !allowed -> WebResourceResponse("text/plain", "utf-8", HTTP_FORBIDDEN, "Not allowed", emptyMap(), "".byteInputStream())

            // Answered here and not with loadData: the page then has a real https address, which the bridge checks.
            html != null && request.isForMainFrame -> WebResourceResponse("text/html", "utf-8", html.byteInputStream())

            else -> null
        }
    }

    /** The last line: whatever way the page got here, it isn't shown. */
    override fun onPageStarted(
        view: WebView,
        url: String,
        favicon: Bitmap?,
    ) {
        if (!sites.allows(url)) {
            view.stopLoading()
            state.onFailed()
        }
    }

    override fun onPageFinished(view: WebView, url: String) = state.onLoaded()

    override fun doUpdateVisitedHistory(
        view: WebView,
        url: String,
        isReload: Boolean,
    ) {
        state.canGoBack = view.canGoBack()
    }

    override fun onReceivedError(
        view: WebView,
        request: WebResourceRequest,
        error: WebResourceError,
    ) {
        if (request.isForMainFrame) state.onFailed()
    }

    override fun onReceivedHttpError(
        view: WebView,
        request: WebResourceRequest,
        errorResponse: WebResourceResponse,
    ) {
        if (request.isForMainFrame) state.onFailed()
    }

    /** Never `proceed()`: a wrong certificate is an attack or a broken server. Also called for an image, which then stays out. */
    override fun onReceivedSslError(
        view: WebView,
        handler: SslErrorHandler,
        error: SslError,
    ) {
        handler.cancel()
        if (error.url == view.url) state.onFailed()
    }

    /** The page's process crashed or was stopped for memory. Without `true` the whole app stops with it. */
    override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
        state.onFailed()
        return true
    }
}