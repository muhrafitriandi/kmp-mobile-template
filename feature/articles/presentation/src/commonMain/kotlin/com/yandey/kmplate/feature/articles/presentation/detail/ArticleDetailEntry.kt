package com.yandey.kmplate.feature.articles.presentation.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.navigation.route.ArticlesRoute
import com.yandey.kmplate.core.presentation.mvi.ObserveEffects
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun ArticleDetailEntry(route: ArticlesRoute.Detail, navigator: Navigator) {
    val viewModel = koinViewModel<ArticleDetailViewModel> { parametersOf(route.articleId) }
    val state by viewModel.state.collectAsStateWithLifecycle()

    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            ArticleDetailUiEffect.NavigateBack -> navigator.goBack()
        }
    }

    ArticleDetailScreen(state = state, onEvent = viewModel::onEvent)
}