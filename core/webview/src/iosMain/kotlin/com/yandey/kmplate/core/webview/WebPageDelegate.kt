package com.yandey.kmplate.core.webview

import kotlinx.cinterop.ObjCSignatureOverride
import platform.Foundation.NSError
import platform.Foundation.NSHTTPURLResponse
import platform.Foundation.NSURLErrorCancelled
import platform.Foundation.NSURLErrorDomain
import platform.WebKit.WKNavigation
import platform.WebKit.WKNavigationAction
import platform.WebKit.WKNavigationActionPolicy
import platform.WebKit.WKNavigationDelegateProtocol
import platform.WebKit.WKNavigationResponse
import platform.WebKit.WKNavigationResponsePolicy
import platform.WebKit.WKNavigationTypeLinkActivated
import platform.WebKit.WKWebView
import platform.darwin.NSObject

/** Keeps the page on the allowed [sites] and tells [state] what happens. */
internal class WebPageDelegate(
    private val sites: WebSites,
    private val state: WebPageState,
    private val onNewPage: () -> Unit = {},
) : NSObject(),
    WKNavigationDelegateProtocol {
    /** Every navigation comes through here, before anything is sent: the first page, links, redirects, forms and scripts. */
    override fun webView(
        webView: WKWebView,
        decidePolicyForNavigationAction: WKNavigationAction,
        decisionHandler: (WKNavigationActionPolicy) -> Unit,
    ) {
        val action = decidePolicyForNavigationAction
        val url = action.request.URL?.absoluteString.orEmpty()
        // No frame: a link that asks for a new window. It opens in this one.
        val newWindow = action.targetFrame == null
        val mainFrame = newWindow || action.targetFrame?.mainFrame == true
        val decision = sites.decide(url, mainFrame, tapped = action.navigationType == WKNavigationTypeLinkActivated)
        when (decision) {
            NavigationDecision.LOAD -> if (newWindow) webView.loadRequest(action.request)
            NavigationDecision.OPEN_OUTSIDE -> state.onExternalLink(url)
            NavigationDecision.REFUSE -> if (mainFrame) state.onRefused()
        }
        val load = decision == NavigationDecision.LOAD && !newWindow
        decisionHandler(if (load) WKNavigationActionPolicy.WKNavigationActionPolicyAllow else WKNavigationActionPolicy.WKNavigationActionPolicyCancel)
    }

    override fun webView(
        webView: WKWebView,
        decidePolicyForNavigationResponse: WKNavigationResponse,
        decisionHandler: (WKNavigationResponsePolicy) -> Unit,
    ) {
        val status = (decidePolicyForNavigationResponse.response as? NSHTTPURLResponse)?.statusCode ?: 0
        val failed = decidePolicyForNavigationResponse.forMainFrame && status >= FIRST_HTTP_ERROR
        if (failed) state.onFailed()
        decisionHandler(if (failed) WKNavigationResponsePolicy.WKNavigationResponsePolicyCancel else WKNavigationResponsePolicy.WKNavigationResponsePolicyAllow)
    }

    @ObjCSignatureOverride
    override fun webView(webView: WKWebView, didCommitNavigation: WKNavigation?) = onNewPage()

    @ObjCSignatureOverride
    override fun webView(webView: WKWebView, didFinishNavigation: WKNavigation?) {
        state.canGoBack = webView.canGoBack
        state.onLoaded()
    }

    @ObjCSignatureOverride
    override fun webView(
        webView: WKWebView,
        didFailProvisionalNavigation: WKNavigation?,
        withError: NSError,
    ) = onError(withError)

    @ObjCSignatureOverride
    override fun webView(
        webView: WKWebView,
        didFailNavigation: WKNavigation?,
        withError: NSError,
    ) = onError(withError)

    /** The page's process crashed or was stopped for memory; the view would stay white. */
    override fun webViewWebContentProcessDidTerminate(webView: WKWebView) = state.onFailed()

    private fun onError(error: NSError) {
        if (!error.isOurOwnRefusal()) state.onFailed()
    }
}

/** Cancelling a navigation is reported as an error as well: replaced by another one, or refused by the delegate. */
internal fun NSError.isOurOwnRefusal(): Boolean = (domain == NSURLErrorDomain && code == NSURLErrorCancelled) || (domain == WEBKIT_ERROR_DOMAIN && code == FRAME_LOAD_INTERRUPTED)

private const val FIRST_HTTP_ERROR = 400
private const val WEBKIT_ERROR_DOMAIN = "WebKitErrorDomain"
private const val FRAME_LOAD_INTERRUPTED = 102L