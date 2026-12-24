package com.yandey.kmplate.feature.publishers.presentation.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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

    PublishersHomeScreen(state = state, onEvent = viewModel::onEvent)
}