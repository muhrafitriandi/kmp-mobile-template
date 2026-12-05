package com.yandey.kmplate.feature.articles.presentation.list

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.navigation.route.ArticlesRoute
import com.yandey.kmplate.core.navigation.route.SettingsRoute
import com.yandey.kmplate.core.presentation.mvi.ObserveEffects
import com.yandey.kmplate.core.presentation.text.asStringAsync
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun ArticleListEntry(navigator: Navigator) {
    val viewModel = koinViewModel<ArticleListViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            is ArticleListUiEffect.OpenArticle -> navigator.goTo(ArticlesRoute.Detail(effect.id))

            // Another feature's screen: only its route, from core:navigation (never feature:settings itself).
            ArticleListUiEffect.OpenSettings -> navigator.goTo(SettingsRoute.Home)

            is ArticleListUiEffect.ShowMessage -> snackbarHostState.showSnackbar(effect.message.asStringAsync())
        }
    }

    ArticleListScreen(state = state, onEvent = viewModel::onEvent, snackbarHostState = snackbarHostState)
}