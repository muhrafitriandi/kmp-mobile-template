package com.yandey.kmplate.core.webview

import kotlinx.serialization.json.JsonPrimitive
import platform.WebKit.WKScriptMessage
import platform.WebKit.WKScriptMessageHandlerProtocol
import platform.WebKit.WKSecurityOrigin
import platform.WebKit.WKUserContentController
import platform.WebKit.WKUserScript
import platform.WebKit.WKUserScriptInjectionTime
import platform.WebKit.WKWebView
import platform.darwin.NSObject

/** Before the first page loads. Gives the page the same `window.appBridge` Android's web view makes. */
internal fun WKWebView.connect(bridge: WebBridge<*, *>, sites: WebSites) {
    val controller = configuration.userContentController
    controller.addScriptMessageHandler(WebBridgeHandler(bridge, sites), name = BRIDGE_NAME)
    controller.addUserScript(
        WKUserScript(
            source = PAGE_SIDE,
            injectionTime = WKUserScriptInjectionTime.WKUserScriptInjectionTimeAtDocumentStart,
            forMainFrameOnly = true,
        ),
    )
}

/** Hears every page, so it checks where each message comes from. */
internal class WebBridgeHandler(
    private val bridge: WebBridge<*, *>,
    private val sites: WebSites,
) : NSObject(),
    WKScriptMessageHandlerProtocol {
    override fun userContentController(userContentController: WKUserContentController, didReceiveScriptMessage: WKScriptMessage) {
        val message = didReceiveScriptMessage
        val webView = message.webView
        val fromThePage = message.frameInfo.mainFrame && sites.allows(message.frameInfo.securityOrigin.url())
        val text = message.body as? String
        if (webView != null && fromThePage && text != null) {
            bridge.receive(text) { reply -> webView.evaluateJavaScript(replyScript(reply), completionHandler = null) }
        }
    }
}

/** `https://help.example.com`, with the port only when it isn't the usual one. */
private fun WKSecurityOrigin.url(): String = "$protocol://$host" + if (port == 0L) "" else ":$port"

/** The text is a JSON string, which is also a JavaScript one, so nothing in it can run. */
internal fun replyScript(text: String): String = "window.$BRIDGE_NAME.onmessage?.({ data: ${JsonPrimitive(text)} });"

private const val PAGE_SIDE = """
window.$BRIDGE_NAME = {
  onmessage: null,
  postMessage: (text) => window.webkit.messageHandlers.$BRIDGE_NAME.postMessage(String(text)),
};
"""