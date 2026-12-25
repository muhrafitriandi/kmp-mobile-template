package com.yandey.kmplate.feature.webpages.presentation.site

import com.yandey.kmplate.core.webview.WebAddress

/** [address] is null when this environment doesn't allow the site: a screen can't show a page without one (ADR 0035). */
internal data class SiteUiState(val address: WebAddress? = null)

internal sealed interface SiteUiEvent {
    /** A tapped link that leads away from the allowed sites. */
    data class ExternalLinkClicked(val url: String) : SiteUiEvent

    data object BackClicked : SiteUiEvent
}

internal sealed interface SiteUiEffect {
    data object GoBack : SiteUiEffect
}