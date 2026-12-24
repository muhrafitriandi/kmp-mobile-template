package com.yandey.kmplate.feature.articles.presentation.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.navigation.route.ArticlesRoute
import com.yandey.kmplate.core.presentation.launch.HoldLaunchScreen
import com.yandey.kmplate.core.presentation.mvi.ObserveEffects
import org.koin.compose.koinInject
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

    // Opened by a link that starts the app: the splash stays until the cached article, or the skeleton of its download, is there.
    HoldLaunchScreen(koinInject(), whileWaiting = state.isReadingCache)

    ArticleDetailScreen(state = state, onEvent = viewModel::onEvent)
}