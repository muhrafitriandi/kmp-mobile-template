package com.yandey.kmplate.core.webview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import com.yandey.kmplate.core.common.memory.LeakWatch
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.readValue
import platform.CoreGraphics.CGRectZero
import platform.Foundation.NSURL
import platform.Foundation.NSURLRequest
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration

@OptIn(ExperimentalForeignApi::class)
@Composable
internal actual fun PlatformWebView(
    address: WebAddress,
    javaScript: Boolean,
    bridge: WebBridge<*, *>?,
    state: WebPageState,
    modifier: Modifier,
) {
    // WKWebView holds its delegate weakly: this keeps it alive.
    val delegate = remember(address, state) { WebPageDelegate(address.sites, state, onNewPage = { bridge?.disconnect() }) }
    UIKitView(
        factory = {
            createWebView(javaScript).apply {
                navigationDelegate = delegate
                state.goBack = { goBack() }
                bridge?.let { connect(it, address.sites) }
                NSURL.URLWithString(address.url)?.let { load(it, address.html) } ?: state.onFailed()
            }
        },
        modifier = modifier,
        onRelease = {
            it.stopLoading()
            it.navigationDelegate = null
            bridge?.disconnect()
            // The web view's settings hold the handler, and so the bridge, until told otherwise.
            it.configuration.userContentController.removeScriptMessageHandlerForName(BRIDGE_NAME)
            LeakWatch.expectReleased(it)
        },
    )
}

/** The page at [url], or [html] as if it came from there. */
private fun WKWebView.load(url: NSURL, html: String?) {
    if (html == null) loadRequest(NSURLRequest(uRL = url)) else loadHTMLString(html, baseURL = url)
}

/** WKWebView reads no app files unless asked with `loadFileURL`, which nothing here calls. */
@OptIn(ExperimentalForeignApi::class)
internal fun createWebView(javaScript: Boolean): WKWebView {
    val configuration = WKWebViewConfiguration()
    configuration.defaultWebpagePreferences.allowsContentJavaScript = javaScript
    return WKWebView(frame = CGRectZero.readValue(), configuration = configuration)
}