package com.yandey.kmplate.feature.publishers.presentation.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

/** Takes the `Navigator` (and handles `viewModel.effects` with ObserveEffects) once the screen navigates. */
@Composable
internal fun PublishersHomeEntry() {
    val viewModel = koinViewModel<PublishersHomeViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    PublishersHomeScreen(state = state, onEvent = viewModel::onEvent)
}