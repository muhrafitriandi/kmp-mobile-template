package com.yandey.kmplate.core.webview

import android.webkit.WebView
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

/** False on a WebView older than 2021. */
internal fun canConnect(): Boolean = WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)

/** Before the first page loads. The web view offers the bridge only to pages of the [sites]; an embedded one is turned away here. */
internal fun WebView.connect(bridge: WebBridge<*, *>, sites: WebSites) {
    if (!canConnect()) return
    WebViewCompat.addWebMessageListener(this, BRIDGE_NAME, sites.origins) { _, message, origin, isMainFrame, reply ->
        val text = message.data
        if (isMainFrame && text != null && sites.allows(origin.toString())) bridge.receive(text, reply::postMessage)
    }
}