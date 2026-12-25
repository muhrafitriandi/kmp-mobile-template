package com.yandey.kmplate.core.webview

import android.annotation.SuppressLint
import android.content.Context
import android.view.ViewGroup.LayoutParams
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.yandey.kmplate.core.common.memory.LeakWatch

@Composable
internal actual fun PlatformWebView(
    address: WebAddress,
    javaScript: Boolean,
    bridge: WebBridge<*, *>?,
    state: WebPageState,
    modifier: Modifier,
) {
    // None while Android updates it, or on a device without it: creating a WebView would crash. Or one too old for a bridge.
    if (WebView.getCurrentWebViewPackage() == null || (bridge != null && !canConnect())) {
        LaunchedEffect(state) { state.onFailed() }
        return
    }
    AndroidView(
        factory = { context ->
            createWebView(context, javaScript).apply {
                webViewClient = WebPageClient(address.sites, state, address.html, onNewPage = { bridge?.disconnect() })
                state.goBack = {
                    bridge?.disconnect()
                    goBack()
                }
                bridge?.let { connect(it, address.sites) }
                loadUrl(address.url)
            }
        },
        modifier = modifier,
        onRelease = {
            bridge?.disconnect()
            it.stopLoading()
            it.destroy()
            LeakWatch.expectReleased(it)
        },
    )
}

@SuppressLint("SetJavaScriptEnabled")
internal fun createWebView(context: Context, javaScript: Boolean): WebView = WebView(context).apply {
    layoutParams = LayoutParams(MATCH_PARENT, MATCH_PARENT)
    settings.javaScriptEnabled = javaScript
    settings.domStorageEnabled = javaScript
    settings.allowFileAccess = false
    settings.allowContentAccess = false
    settings.setGeolocationEnabled(false)
    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
    CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
}