package com.yandey.kmplate.feature.webpages.presentation.home

internal sealed interface WebpagesHomeUiEvent {
    data object SiteClicked : WebpagesHomeUiEvent

    data object FeedbackClicked : WebpagesHomeUiEvent

    data object BackClicked : WebpagesHomeUiEvent
}

internal sealed interface WebpagesHomeUiEffect {
    data object OpenSite : WebpagesHomeUiEffect

    data object OpenFeedback : WebpagesHomeUiEffect

    data object GoBack : WebpagesHomeUiEffect
}