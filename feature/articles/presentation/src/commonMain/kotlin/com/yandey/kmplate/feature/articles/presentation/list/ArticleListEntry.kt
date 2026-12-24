package com.yandey.kmplate.feature.articles.presentation.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.navigation.route.ArticlesRoute
import com.yandey.kmplate.core.navigation.route.BackgroundTasksRoute
import com.yandey.kmplate.core.navigation.route.RegistrationRoute
import com.yandey.kmplate.core.navigation.route.SettingsRoute
import com.yandey.kmplate.core.presentation.launch.HoldLaunchScreen
import com.yandey.kmplate.core.presentation.mvi.ObserveEffects
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun ArticleListEntry(navigator: Navigator) {
    val viewModel = koinViewModel<ArticleListViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            // In place: on a wide window another article replaces the open one beside the list, so Back closes it.
            is ArticleListUiEffect.OpenArticle -> navigator.goToInPlace(ArticlesRoute.Detail(effect.id))

            // Another feature's screen: only its route, from core:navigation (never feature:settings itself).
            ArticleListUiEffect.OpenSettings -> navigator.goTo(SettingsRoute.Home)

            ArticleListUiEffect.OpenFormSample -> navigator.goTo(RegistrationRoute.CreateProfile)

            ArticleListUiEffect.OpenBackgroundTasks -> navigator.goTo(BackgroundTasksRoute.Home)
        }
    }

    // ON_START: back from another screen, or the app back in the foreground (both platforms). The first start comes while
    // the ViewModel's own first refresh runs, and launchSingle drops it.
    LifecycleStartEffect(viewModel) {
        viewModel.onEvent(ArticleListUiEvent.ScreenStarted)
        onStopOrDispose { }
    }

    // Opened by the launch: the splash stays until the cached list, or the skeleton of a first download, is there.
    HoldLaunchScreen(koinInject(), whileWaiting = state.isReadingCache)

    ArticleListScreen(state = state, onEvent = viewModel::onEvent)
}