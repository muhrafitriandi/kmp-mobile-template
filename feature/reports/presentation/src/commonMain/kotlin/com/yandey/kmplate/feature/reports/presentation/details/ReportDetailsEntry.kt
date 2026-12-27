package com.yandey.kmplate.feature.reports.presentation.details

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.navigation.route.ReportsRoute
import com.yandey.kmplate.core.presentation.mvi.ObserveEffects
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun ReportDetailsEntry(navigator: Navigator) {
    val viewModel = koinViewModel<ReportDetailsViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            ReportDetailsUiEffect.OpenReview -> navigator.goTo(ReportsRoute.Review)
            ReportDetailsUiEffect.GoBack -> navigator.goBack()
        }
    }

    ReportDetailsScreen(state = state, onEvent = viewModel::onEvent)
}