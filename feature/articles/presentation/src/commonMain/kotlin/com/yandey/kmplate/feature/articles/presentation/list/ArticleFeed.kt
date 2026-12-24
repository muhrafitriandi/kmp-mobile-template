package com.yandey.kmplate.feature.articles.presentation.list

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.yandey.kmplate.core.designsystem.component.PullToRefresh
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.presentation.paging.PagingState
import com.yandey.kmplate.core.presentation.state.StatefulContent
import com.yandey.kmplate.feature.articles.presentation.generated.resources.Res
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_empty_body
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_empty_title
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_error_body
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_retry
import com.yandey.kmplate.feature.articles.presentation.model.ArticleUiModel
import org.jetbrains.compose.resources.stringResource

/** The paged articles with their skeleton, empty and error states and the pull to refresh; stored or online makes no difference here. */
@Composable
internal fun ArticleFeed(
    paging: PagingState<ArticleUiModel>,
    contentPadding: PaddingValues,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onArticleClick: (Long) -> Unit,
) {
    // Around the skeleton too, so the loaded list finds everything but its rows in place.
    PullToRefresh(isRefreshing = paging.isPullRefreshing, onRefresh = onRefresh) {
        StatefulContent(
            state = paging.items,
            emptyTitle = stringResource(Res.string.articles_list_empty_title),
            emptyBody = stringResource(Res.string.articles_list_empty_body),
            emptyIcon = AppIcons.CloudOff,
            emptyActionLabel = stringResource(Res.string.articles_list_retry),
            onEmptyAction = onRefresh,
            errorBody = stringResource(Res.string.articles_list_error_body),
            onRetry = onRefresh,
            modifier = Modifier.fillMaxSize(),
            // Only while articles download: before cached ones it would be on screen for one frame that doesn't move.
            loading = { ArticleListSkeleton() },
            showLoading = !paging.isReadingCache,
        ) { articles ->
            ArticleList(
                articles = articles,
                isLoadingMore = paging.isLoadingMore,
                endReached = paging.endReached,
                loadMoreError = paging.loadMoreError,
                contentPadding = contentPadding,
                onLoadMore = onLoadMore,
                onArticleClick = onArticleClick,
            )
        }
    }
}