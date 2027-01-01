package com.yandey.kmplate.feature.reports.presentation.topic

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.navigation.route.ReportsRoute
import com.yandey.kmplate.core.presentation.mvi.ObserveEffects
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun ReportTopicEntry(navigator: Navigator) {
    val viewModel = koinViewModel<ReportTopicViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            ReportTopicUiEffect.OpenDetails -> navigator.goTo(ReportsRoute.Details)
            ReportTopicUiEffect.GoBack -> navigator.goBack()
        }
    }

    ReportTopicScreen(state = state, onEvent = viewModel::onEvent)
}