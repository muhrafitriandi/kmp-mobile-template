package com.yandey.kmplate.feature.webpages.presentation.site

import com.yandey.kmplate.core.common.result.getOrNull
import com.yandey.kmplate.core.common.result.onFailure
import com.yandey.kmplate.core.platform.ExternalActions
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.webview.WebSites
import com.yandey.kmplate.feature.webpages.presentation.generated.resources.Res
import com.yandey.kmplate.feature.webpages.presentation.generated.resources.webpages_link_failed
import org.koin.core.annotation.KoinViewModel

/** A website inside the app: the environment says whether it may be shown, and links that leave it open in the browser. */
@KoinViewModel
internal class SiteViewModel(
    sites: WebSites,
    private val externalActions: ExternalActions,
    private val messages: UserMessageController,
) : MviViewModel<SiteUiState, SiteUiEvent, SiteUiEffect>(SiteUiState(address = sites.address(SITE_URL).getOrNull())) {
    override fun onEvent(event: SiteUiEvent) = when (event) {
        is SiteUiEvent.ExternalLinkClicked -> openOutside(event.url)
        SiteUiEvent.BackClicked -> sendEffect(SiteUiEffect.GoBack)
    }

    private fun openOutside(url: String) {
        externalActions.openUrl(url).onFailure { messages.post(UiText.Resource(Res.string.webpages_link_failed)) }
    }
}

/** An app of yours names its own help or terms page here. */
internal const val SITE_URL = "https://kotlinlang.org/"