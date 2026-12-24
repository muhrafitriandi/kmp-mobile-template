package com.yandey.kmplate.feature.articles.presentation.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.designsystem.component.CircleIconButton
import com.yandey.kmplate.core.designsystem.component.MenuItem
import com.yandey.kmplate.core.designsystem.component.PopupMenu
import com.yandey.kmplate.core.designsystem.component.ProgressBar
import com.yandey.kmplate.core.designsystem.component.PullToRefresh
import com.yandey.kmplate.core.designsystem.component.SearchField
import com.yandey.kmplate.core.designsystem.component.SearchTrailing
import com.yandey.kmplate.core.designsystem.component.TopBar
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.layout.ScreenScaffold
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.preview.PreviewRtl
import com.yandey.kmplate.core.designsystem.theme.Spacing
import com.yandey.kmplate.core.presentation.search.SearchState
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.core.presentation.state.StatefulContent
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.feature.articles.presentation.generated.resources.Res
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_background_tasks
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_empty_body
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_empty_title
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_error_body
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_form_sample
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_more
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_online_paging
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_retry
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_settings
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_title
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_search_empty_body
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_search_empty_title
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_search_error_body
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_search_placeholder
import com.yandey.kmplate.feature.articles.presentation.model.ArticleUiModel
import org.jetbrains.compose.resources.stringResource

/** The overflow menu (ADR 0013): Settings and the samples, each opened through a route. */
@Composable
private fun ArticleListMenu(open: Boolean, onEvent: (ArticleListUiEvent) -> Unit) {
    Box {
        CircleIconButton(
            icon = AppIcons.MoreVert,
            contentDescription = stringResource(Res.string.articles_list_more),
            onClick = { onEvent(ArticleListUiEvent.MenuClicked) },
        )
        if (open) {
            PopupMenu(
                items = listOf(
                    MenuItem(stringResource(Res.string.articles_list_settings), AppIcons.Settings) { onEvent(ArticleListUiEvent.SettingsClicked) },
                    MenuItem(stringResource(Res.string.articles_list_form_sample), AppIcons.Edit) { onEvent(ArticleListUiEvent.FormSampleClicked) },
                    MenuItem(stringResource(Res.string.articles_list_background_tasks), AppIcons.Schedule) {
                        onEvent(ArticleListUiEvent.BackgroundTasksClicked)
                    },
                    MenuItem(stringResource(Res.string.articles_list_online_paging), AppIcons.CloudOff) { onEvent(ArticleListUiEvent.OnlinePagingClicked) },
                ),
                onDismissRequest = { onEvent(ArticleListUiEvent.MenuDismissed) },
                showLeadingIcons = true,
            )
        }
    }
}

@Composable
internal fun ArticleListScreen(state: ArticleListUiState, onEvent: (ArticleListUiEvent) -> Unit) {
    ScreenScaffold(
        topBar = {
            TopBar(
                title = stringResource(Res.string.articles_list_title),
                actions = { ArticleListMenu(open = state.menuOpen, onEvent = onEvent) },
            )
        },
    ) { contentPadding ->
        Column(Modifier.fillMaxSize()) {
            SearchField(
                query = state.search.query,
                onQueryChange = { onEvent(ArticleListUiEvent.SearchChanged(it)) },
                placeholder = stringResource(Res.string.articles_search_placeholder),
                trailing = SearchTrailing.Clear,
                modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.L, vertical = Spacing.S),
            )
            if (state.search.isActive) {
                SearchResults(state.search, contentPadding, onEvent)
            } else {
                Feed(state, contentPadding, onEvent)
            }
        }
    }
}

@Composable
private fun Feed(
    state: ArticleListUiState,
    contentPadding: PaddingValues,
    onEvent: (ArticleListUiEvent) -> Unit,
) {
    // Around the skeleton too, so the loaded list finds everything but its rows in place.
    PullToRefresh(isRefreshing = state.isPullRefreshing, onRefresh = { onEvent(ArticleListUiEvent.Refresh) }) {
        StatefulContent(
            state = state.articles,
            emptyTitle = stringResource(Res.string.articles_list_empty_title),
            emptyBody = stringResource(Res.string.articles_list_empty_body),
            emptyIcon = AppIcons.CloudOff,
            emptyActionLabel = stringResource(Res.string.articles_list_retry),
            onEmptyAction = { onEvent(ArticleListUiEvent.Refresh) },
            errorBody = stringResource(Res.string.articles_list_error_body),
            onRetry = { onEvent(ArticleListUiEvent.Refresh) },
            modifier = Modifier.fillMaxSize(),
            // Only while articles download: before cached ones it would be on screen for one frame that doesn't move.
            loading = { ArticleListSkeleton() },
            showLoading = !state.isReadingCache,
        ) { articles ->
            ArticleList(
                articles = articles,
                isLoadingMore = state.isLoadingMore,
                endReached = state.endReached,
                loadMoreError = state.loadMoreError,
                contentPadding = contentPadding,
                onLoadMore = { onEvent(ArticleListUiEvent.LoadMore) },
                onRetryLoadMore = { onEvent(ArticleListUiEvent.RetryLoadMore) },
                onArticleClick = { onEvent(ArticleListUiEvent.ArticleClicked(it)) },
            )
        }
    }
}

/** The results of what is typed, from the server; a new query's results load under a bar while the previous ones stay. */
@Composable
private fun SearchResults(
    search: SearchState<ArticleUiModel>,
    contentPadding: PaddingValues,
    onEvent: (ArticleListUiEvent) -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        StatefulContent(
            state = search.results,
            emptyTitle = stringResource(Res.string.articles_search_empty_title),
            emptyBody = stringResource(Res.string.articles_search_empty_body),
            emptyIcon = AppIcons.Search,
            errorBody = stringResource(Res.string.articles_search_error_body),
            onRetry = { onEvent(ArticleListUiEvent.RetrySearch) },
            modifier = Modifier.fillMaxSize(),
            loading = { ArticleListSkeleton() },
        ) { articles ->
            ArticleList(
                articles = articles,
                isLoadingMore = search.isLoadingMore,
                endReached = search.endReached,
                loadMoreError = search.loadMoreError,
                contentPadding = contentPadding,
                onLoadMore = { onEvent(ArticleListUiEvent.SearchLoadMore) },
                onRetryLoadMore = { onEvent(ArticleListUiEvent.SearchLoadMore) },
                onArticleClick = { onEvent(ArticleListUiEvent.ArticleClicked(it)) },
            )
        }
        if (search.isSearching && search.results is LoadState.Content) {
            ProgressBar(Modifier.fillMaxWidth().align(Alignment.TopCenter), determinate = false)
        }
    }
}

internal val SampleArticles = listOf(
    ArticleUiModel(1, "Starship clears its 12th flight", "The booster was caught again.", null, "SpaceNews", "3 Dec 2026", "https://example.com/1"),
    ArticleUiModel(2, "Artemis crew names its capsule", "A name for the next lunar flight.", null, "NASA", "2 Dec 2026", "https://example.com/2"),
)

@PreviewScreenSizes
@PreviewFontScale
@PreviewLightDark
@PreviewRtl
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun ArticleListContentPreview() {
    ArticleListScreen(ArticleListUiState(articles = LoadState.Content(SampleArticles), isLoadingMore = true), onEvent = {})
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun ArticleListLoadingPreview() {
    ArticleListScreen(ArticleListUiState(isRefreshing = true), onEvent = {})
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun ArticleListEmptyPreview() {
    ArticleListScreen(ArticleListUiState(articles = LoadState.Empty), onEvent = {})
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun ArticleListEndPreview() {
    ArticleListScreen(ArticleListUiState(articles = LoadState.Content(SampleArticles), endReached = true), onEvent = {})
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun ArticleListLoadMoreErrorPreview() {
    ArticleListScreen(ArticleListUiState(articles = LoadState.Content(SampleArticles), loadMoreError = UiText.Dynamic("No internet connection")), onEvent = {})
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun ArticleListErrorPreview() {
    ArticleListScreen(ArticleListUiState(articles = LoadState.Error(UiText.Dynamic("No internet connection"))), onEvent = {})
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun ArticleListSearchingPreview() {
    val search = SearchState(query = "Starship", results = LoadState.Content(SampleArticles), isSearching = true)
    ArticleListScreen(ArticleListUiState(articles = LoadState.Content(SampleArticles), search = search), onEvent = {})
}