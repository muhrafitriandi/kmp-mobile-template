package com.yandey.kmplate.feature.webpages.presentation.site

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.presentation.mvi.ObserveEffects
import com.yandey.kmplate.core.webview.WebPage
import com.yandey.kmplate.feature.webpages.presentation.PageFailed
import com.yandey.kmplate.feature.webpages.presentation.PageLoading
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun SiteEntry(navigator: Navigator) {
    val viewModel = koinViewModel<SiteViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            SiteUiEffect.GoBack -> navigator.goBack()
        }
    }

    SiteScreen(state = state, onEvent = viewModel::onEvent) { address ->
        WebPage(
            address = address,
            loading = { PageLoading() },
            failed = { retry -> PageFailed(retry) },
            modifier = Modifier.fillMaxSize(),
            onExternalLink = { viewModel.onEvent(SiteUiEvent.ExternalLinkClicked(it)) },
            // This site's menus need its scripts. A page of plain text goes without.
            javaScript = true,
        )
    }
}