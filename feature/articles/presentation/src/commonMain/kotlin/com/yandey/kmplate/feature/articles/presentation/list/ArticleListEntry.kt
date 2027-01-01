package com.yandey.kmplate.feature.articles.presentation.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yandey.kmplate.core.navigation.NavRoute
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.navigation.route.ArticlesRoute
import com.yandey.kmplate.core.navigation.route.BackgroundTasksRoute
import com.yandey.kmplate.core.navigation.route.PrivateNoteRoute
import com.yandey.kmplate.core.navigation.route.PublishersRoute
import com.yandey.kmplate.core.navigation.route.RegistrationRoute
import com.yandey.kmplate.core.navigation.route.RemindersRoute
import com.yandey.kmplate.core.navigation.route.ReportsRoute
import com.yandey.kmplate.core.navigation.route.SettingsRoute
import com.yandey.kmplate.core.navigation.route.WebpagesRoute
import com.yandey.kmplate.core.presentation.mvi.ObserveEffects
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun ArticleListEntry(navigator: Navigator) {
    val viewModel = koinViewModel<ArticleListViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            // In place: on a wide window another article replaces the open one beside the list, so Back closes it.
            is ArticleListUiEffect.OpenArticle -> navigator.goToInPlace(ArticlesRoute.Detail(effect.id))

            is ArticleListUiEffect.OpenMenuItem -> navigator.goTo(effect.item.route())
        }
    }

    // ON_START: back from another screen, or the app back in the foreground (both platforms). The first start comes while
    // the ViewModel's own first refresh runs, and launchSingle drops it.
    LifecycleStartEffect(viewModel) {
        viewModel.onEvent(ArticleListUiEvent.ScreenStarted)
        onStopOrDispose { }
    }

    ArticleListScreen(state = state, onEvent = viewModel::onEvent)
}

/** Another feature's screen: only its route, from core:navigation (never the feature itself). */
private fun ArticleListMenuItem.route(): NavRoute = when (this) {
    ArticleListMenuItem.SETTINGS -> SettingsRoute.Home
    ArticleListMenuItem.ONLINE_LIST -> ArticlesRoute.OnlineList
    ArticleListMenuItem.FORM -> RegistrationRoute.CreateProfile
    ArticleListMenuItem.BACKGROUND_TASKS -> BackgroundTasksRoute.Home
    ArticleListMenuItem.PUBLISHERS -> PublishersRoute.Home
    ArticleListMenuItem.WEB_PAGES -> WebpagesRoute.Home
    ArticleListMenuItem.REPORTS -> ReportsRoute.Topic
    ArticleListMenuItem.REMINDERS -> RemindersRoute.Home
    ArticleListMenuItem.PRIVATE_NOTE -> PrivateNoteRoute.Home
}