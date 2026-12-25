package com.yandey.kmplate.feature.articles.presentation.online

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.designsystem.component.TopBar
import com.yandey.kmplate.core.designsystem.component.TopBarDefaults
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.layout.ScreenScaffold
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.presentation.paging.PagingState
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.feature.articles.presentation.generated.resources.Res
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_online_title
import com.yandey.kmplate.feature.articles.presentation.list.ArticleFeed
import com.yandey.kmplate.feature.articles.presentation.list.SampleArticles
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun OnlineArticlesScreen(state: OnlineArticlesUiState, onEvent: (OnlineArticlesUiEvent) -> Unit) {
    ScreenScaffold(
        topBar = {
            TopBar(
                title = stringResource(Res.string.articles_online_title),
                navigationIcon = AppIcons.ArrowBack,
                onNavigationClick = { onEvent(OnlineArticlesUiEvent.BackClicked) },
                navigationContentDescription = stringResource(TopBarDefaults.backContentDescription),
            )
        },
    ) { contentPadding ->
        ArticleFeed(
            paging = state.articles,
            contentPadding = contentPadding,
            onRefresh = { onEvent(OnlineArticlesUiEvent.Refresh) },
            onLoadMore = { onEvent(OnlineArticlesUiEvent.LoadMore) },
            onArticleClick = { onEvent(OnlineArticlesUiEvent.ArticleClicked(it)) },
        )
    }
}

@PreviewScreenSizes
@PreviewLightDark
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun OnlineArticlesContentPreview() {
    OnlineArticlesScreen(OnlineArticlesUiState(PagingState(LoadState.Content(SampleArticles), isLoadingMore = true)), onEvent = {})
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun OnlineArticlesLoadingPreview() {
    OnlineArticlesScreen(OnlineArticlesUiState(PagingState(isRefreshing = true)), onEvent = {})
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun OnlineArticlesOfflinePreview() {
    OnlineArticlesScreen(OnlineArticlesUiState(PagingState(LoadState.Error(UiText.Dynamic("No internet connection")))), onEvent = {})
}