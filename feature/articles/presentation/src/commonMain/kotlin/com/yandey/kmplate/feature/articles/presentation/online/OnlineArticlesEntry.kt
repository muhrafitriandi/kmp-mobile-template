package com.yandey.kmplate.feature.articles.presentation.online

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.navigation.route.ArticlesRoute
import com.yandey.kmplate.core.presentation.mvi.ObserveEffects
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun OnlineArticlesEntry(navigator: Navigator) {
    val viewModel = koinViewModel<OnlineArticlesViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            // In place, as in the stored list: on a wide window another article replaces the open one beside the list.
            is OnlineArticlesUiEffect.OpenArticle -> navigator.goToInPlace(ArticlesRoute.Detail(effect.id))

            OnlineArticlesUiEffect.GoBack -> navigator.goBack()
        }
    }

    OnlineArticlesScreen(state = state, onEvent = viewModel::onEvent)
}