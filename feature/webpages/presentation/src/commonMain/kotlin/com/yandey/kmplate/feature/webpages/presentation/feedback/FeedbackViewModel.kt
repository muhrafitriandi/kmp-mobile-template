package com.yandey.kmplate.feature.webpages.presentation.feedback

import androidx.lifecycle.viewModelScope
import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import com.yandey.kmplate.core.webview.BundledPages
import com.yandey.kmplate.feature.webpages.presentation.generated.resources.Res
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

/** A page that ships with the app and talks to it. What the page says is an event like any other, and is checked like one. */
@KoinViewModel
internal class FeedbackViewModel(bundledPages: BundledPages) : MviViewModel<FeedbackUiState, FeedbackUiEvent, FeedbackUiEffect>(FeedbackUiState()) {
    init {
        viewModelScope.launch {
            val page = bundledPages.read { Res.readBytes("files/feedback.html") }
            updateState { copy(address = page) }
        }
    }

    override fun onEvent(event: FeedbackUiEvent) = when (event) {
        is FeedbackUiEvent.PageSaid -> onMessage(event.message)

        FeedbackUiEvent.ClearClicked -> {
            updateState { copy(stars = null) }
            sendEffect(FeedbackUiEffect.ClearPage)
        }

        FeedbackUiEvent.BackClicked -> sendEffect(FeedbackUiEffect.GoBack)
    }

    private fun onMessage(message: FromFeedbackPage) = when (message) {
        // Also after a failure or a turned device, when the page starts again without a rating.
        FromFeedbackPage.Ready -> {
            updateState { copy(stars = null) }
            sendEffect(FeedbackUiEffect.ShowQuestion)
        }

        is FromFeedbackPage.Rated -> if (message.stars in STARS) updateState { copy(stars = message.stars) } else Unit
    }

    private companion object {
        val STARS = 1..5
    }
}