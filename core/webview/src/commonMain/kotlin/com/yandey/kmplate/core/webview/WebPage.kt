package com.yandey.kmplate.core.webview

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState

/**
 * Shows a page of an allowed site inside the app (ADR 0035). The page can't leave the allowed sites, and it never reaches the
 * device's files. Back goes to the page before, then leaves the screen as usual.
 *
 * @param address The page, from [WebSites.address].
 * @param loading Drawn over the page until it has loaded once.
 * @param failed Drawn instead of the page when it can't be loaded; its parameter tries again.
 * @param onExternalLink A tapped link that leaves the allowed sites. Send it to the ViewModel, which can hand it to the browser
 *   with `ExternalActions`; without this it does nothing.
 * @param javaScript Whether the page's scripts run. Off unless the page needs them.
 */
@Composable
fun WebPage(
    address: WebAddress,
    loading: @Composable () -> Unit,
    failed: @Composable (retry: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    onExternalLink: (String) -> Unit = {},
    javaScript: Boolean = false,
) {
    val externalLink by rememberUpdatedState(onExternalLink)
    Box(modifier) {
        key(address, javaScript) {
            val state = remember { WebPageState(onExternalLink = { externalLink(it) }) }
            if (state.status == WebPageStatus.FAILED) {
                failed(state::retry)
            } else {
                NavigationBackHandler(
                    state = rememberNavigationEventState(NavigationEventInfo.None),
                    isBackEnabled = state.canGoBack,
                    onBackCompleted = { state.goBack() },
                )
                PlatformWebView(address, javaScript, state, Modifier.fillMaxSize())
                if (state.status == WebPageStatus.LOADING) loading()
            }
        }
    }
}

internal enum class WebPageStatus { LOADING, LOADED, FAILED }

/** What a platform's web view reports, on the main thread, and what the screen shows for it. */
internal class WebPageState(val onExternalLink: (String) -> Unit) {
    var status by mutableStateOf(WebPageStatus.LOADING)
        private set
    var canGoBack by mutableStateOf(false)

    /** Set by the platform's web view. */
    var goBack: () -> Unit = {}

    fun onLoaded() {
        // A failed page "finishes" too.
        if (status == WebPageStatus.LOADING) status = WebPageStatus.LOADED
    }

    fun onFailed() {
        status = WebPageStatus.FAILED
        canGoBack = false
    }

    /** A page that was already shown stays; one that only led away from the allowed sites has nothing to show. */
    fun onRefused() {
        if (status == WebPageStatus.LOADING) onFailed()
    }

    /** The failed web view is gone from the screen, so this starts a new one. */
    fun retry() {
        status = WebPageStatus.LOADING
    }
}

/** The platform's web view, showing [address] and reporting to [state]. Released with the composition. */
@Composable
internal expect fun PlatformWebView(
    address: WebAddress,
    javaScript: Boolean,
    state: WebPageState,
    modifier: Modifier,
)