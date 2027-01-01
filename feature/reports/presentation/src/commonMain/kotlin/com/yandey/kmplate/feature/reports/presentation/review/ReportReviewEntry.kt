package com.yandey.kmplate.feature.reports.presentation.review

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.navigation.route.ReportsRoute
import com.yandey.kmplate.core.presentation.mvi.ObserveEffects
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun ReportReviewEntry(navigator: Navigator) {
    val viewModel = koinViewModel<ReportReviewViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            ReportReviewUiEffect.Finish -> navigator.closeFrom(ReportsRoute.Topic)
            ReportReviewUiEffect.StartAgain -> navigator.closeFrom(ReportsRoute.Details)
            ReportReviewUiEffect.GoBack -> navigator.goBack()
        }
    }

    ReportReviewScreen(state = state, onEvent = viewModel::onEvent)
}