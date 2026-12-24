package com.yandey.kmplate.feature.articles.presentation.online

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.designsystem.component.PullToRefresh
import com.yandey.kmplate.core.designsystem.component.TopBar
import com.yandey.kmplate.core.designsystem.component.TopBarDefaults
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.layout.ScreenScaffold
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.presentation.paging.OnlinePagingState
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.core.presentation.state.StatefulContent
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.feature.articles.presentation.generated.resources.Res
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_empty_body
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_empty_title
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_error_body
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_retry
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_online_title
import com.yandey.kmplate.feature.articles.presentation.list.ArticleList
import com.yandey.kmplate.feature.articles.presentation.list.ArticleListSkeleton
import com.yandey.kmplate.feature.articles.presentation.list.SampleArticles
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun OnlineArticlesScreen(state: OnlineArticlesUiState, onEvent: (OnlineArticlesUiEvent) -> Unit) {
    val paging = state.articles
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
        PullToRefresh(isRefreshing = paging.isRefreshing, onRefresh = { onEvent(OnlineArticlesUiEvent.Refresh) }) {
            StatefulContent(
                state = paging.items,
                emptyTitle = stringResource(Res.string.articles_list_empty_title),
                emptyBody = stringResource(Res.string.articles_list_empty_body),
                emptyIcon = AppIcons.CloudOff,
                emptyActionLabel = stringResource(Res.string.articles_list_retry),
                onEmptyAction = { onEvent(OnlineArticlesUiEvent.Refresh) },
                errorBody = stringResource(Res.string.articles_list_error_body),
                onRetry = { onEvent(OnlineArticlesUiEvent.Refresh) },
                modifier = Modifier.fillMaxSize(),
                loading = { ArticleListSkeleton() },
            ) { articles ->
                ArticleList(
                    articles = articles,
                    isLoadingMore = paging.isLoadingMore,
                    endReached = paging.endReached,
                    loadMoreError = paging.loadMoreError,
                    contentPadding = contentPadding,
                    onLoadMore = { onEvent(OnlineArticlesUiEvent.LoadMore) },
                    onRetryLoadMore = { onEvent(OnlineArticlesUiEvent.LoadMore) },
                    onArticleClick = { onEvent(OnlineArticlesUiEvent.ArticleClicked(it)) },
                )
            }
        }
    }
}

@PreviewLightDark
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun OnlineArticlesContentPreview() {
    OnlineArticlesScreen(OnlineArticlesUiState(OnlinePagingState(LoadState.Content(SampleArticles), isLoadingMore = true)), onEvent = {})
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun OnlineArticlesLoadingPreview() {
    OnlineArticlesScreen(OnlineArticlesUiState(), onEvent = {})
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun OnlineArticlesOfflinePreview() {
    OnlineArticlesScreen(OnlineArticlesUiState(OnlinePagingState(LoadState.Error(UiText.Dynamic("No internet connection")))), onEvent = {})
}