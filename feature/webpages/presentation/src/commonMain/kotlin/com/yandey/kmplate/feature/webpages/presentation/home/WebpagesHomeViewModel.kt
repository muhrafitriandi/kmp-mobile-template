package com.yandey.kmplate.feature.webpages.presentation.home

import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import org.koin.core.annotation.KoinViewModel

/** Only opens the two pages, so it has no state. */
@KoinViewModel
internal class WebpagesHomeViewModel : MviViewModel<Unit, WebpagesHomeUiEvent, WebpagesHomeUiEffect>(Unit) {
    override fun onEvent(event: WebpagesHomeUiEvent) = when (event) {
        WebpagesHomeUiEvent.SiteClicked -> sendEffect(WebpagesHomeUiEffect.OpenSite)
        WebpagesHomeUiEvent.FeedbackClicked -> sendEffect(WebpagesHomeUiEffect.OpenFeedback)
        WebpagesHomeUiEvent.BackClicked -> sendEffect(WebpagesHomeUiEffect.GoBack)
    }
}