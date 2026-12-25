package com.yandey.kmplate.feature.webpages.presentation.home

import androidx.compose.runtime.Composable
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.navigation.route.WebpagesRoute
import com.yandey.kmplate.core.presentation.mvi.ObserveEffects
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun WebpagesHomeEntry(navigator: Navigator) {
    val viewModel = koinViewModel<WebpagesHomeViewModel>()

    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            WebpagesHomeUiEffect.OpenSite -> navigator.goTo(WebpagesRoute.Site)
            WebpagesHomeUiEffect.OpenFeedback -> navigator.goTo(WebpagesRoute.Feedback)
            WebpagesHomeUiEffect.GoBack -> navigator.goBack()
        }
    }

    WebpagesHomeScreen(onEvent = viewModel::onEvent)
}