package com.yandey.kmplate.feature.webpages.presentation.feedback

import com.yandey.kmplate.core.webview.WebAddress

internal data class FeedbackUiState(
    /** Null while the page is read from the app. */
    val address: WebAddress? = null,
    /** What the user chose on the page, or null. */
    val stars: Int? = null,
)

internal sealed interface FeedbackUiEvent {
    data class PageSaid(val message: FromFeedbackPage) : FeedbackUiEvent

    data object ClearClicked : FeedbackUiEvent

    data object BackClicked : FeedbackUiEvent
}

internal sealed interface FeedbackUiEffect {
    /** Tell the page its texts and colors. */
    data object ShowQuestion : FeedbackUiEffect

    data object ClearPage : FeedbackUiEffect

    data object GoBack : FeedbackUiEffect
}