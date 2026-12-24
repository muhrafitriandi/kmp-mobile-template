package com.yandey.kmplate.feature.publishers.presentation.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.presentation.mvi.ObserveEffects
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun PublishersHomeEntry(navigator: Navigator) {
    val viewModel = koinViewModel<PublishersHomeViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            PublishersHomeUiEffect.GoBack -> navigator.goBack()
        }
    }

    // ON_START: back from another screen or from the background. The first one comes while the ViewModel's own first
    // refresh runs, or finds a list that was just loaded.
    LifecycleStartEffect(viewModel) {
        viewModel.onEvent(PublishersHomeUiEvent.ScreenStarted)
        onStopOrDispose { }
    }

    PublishersHomeScreen(state = state, onEvent = viewModel::onEvent)
}