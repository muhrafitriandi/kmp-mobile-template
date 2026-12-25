package com.yandey.kmplate.feature.webpages.presentation.feedback

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.presentation.mvi.ObserveEffects
import com.yandey.kmplate.core.webview.WebPage
import com.yandey.kmplate.core.webview.rememberWebBridge
import com.yandey.kmplate.feature.webpages.presentation.PageFailed
import com.yandey.kmplate.feature.webpages.presentation.PageLoading
import com.yandey.kmplate.feature.webpages.presentation.generated.resources.Res
import com.yandey.kmplate.feature.webpages.presentation.generated.resources.webpages_feedback_question
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun FeedbackEntry(navigator: Navigator) {
    val viewModel = koinViewModel<FeedbackViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val bridge = rememberWebBridge<FromFeedbackPage, ToFeedbackPage> { viewModel.onEvent(FeedbackUiEvent.PageSaid(it)) }
    val question = stringResource(Res.string.webpages_feedback_question)
    val dark = MaterialTheme.colorScheme.background.luminance() < HALF

    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            FeedbackUiEffect.ShowQuestion -> bridge.send(ToFeedbackPage.Show(question, dark))
            FeedbackUiEffect.ClearPage -> bridge.send(ToFeedbackPage.Clear)
            FeedbackUiEffect.GoBack -> navigator.goBack()
        }
    }

    FeedbackScreen(state = state, onEvent = viewModel::onEvent) { address ->
        WebPage(
            address = address,
            loading = { PageLoading() },
            failed = { retry -> PageFailed(retry) },
            modifier = Modifier.fillMaxSize(),
            bridge = bridge,
        )
    }
}

private const val HALF = 0.5f