package com.yandey.kmplate.feature.articles.presentation.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.yandey.kmplate.core.designsystem.component.CircleIconButton
import com.yandey.kmplate.core.designsystem.component.EmptyState
import com.yandey.kmplate.core.designsystem.component.ListRow
import com.yandey.kmplate.core.designsystem.component.MessageBar
import com.yandey.kmplate.core.designsystem.component.ProgressRing
import com.yandey.kmplate.core.designsystem.component.PullToRefresh
import com.yandey.kmplate.core.designsystem.component.ShimmerLayout
import com.yandey.kmplate.core.designsystem.component.ShimmerTemplate
import com.yandey.kmplate.core.designsystem.component.TopBar
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.preview.PreviewRtl
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.ShapeTokens
import com.yandey.kmplate.core.designsystem.theme.Spacing
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.presentation.text.asString
import com.yandey.kmplate.feature.articles.presentation.generated.resources.Res
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_empty_body
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_empty_title
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_error_body
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_retry
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_settings
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_title
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_source_and_date
import com.yandey.kmplate.feature.articles.presentation.model.ArticleUiModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import org.jetbrains.compose.resources.stringResource

/** LoadMore is sent when the last visible row is this close to the end (kmp-data-layer skill, "Offline-first pagination" section). */
private const val LOAD_MORE_THRESHOLD = 5
private val ThumbnailSize = 56.dp

@Composable
internal fun ArticleListScreen(
    state: ArticleListUiState,
    onEvent: (ArticleListUiEvent) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Scaffold(
        topBar = {
            TopBar(
                title = stringResource(Res.string.articles_list_title),
                actions = {
                    CircleIconButton(
                        icon = AppIcons.Settings,
                        contentDescription = stringResource(Res.string.articles_list_settings),
                        onClick = { onEvent(ArticleListUiEvent.SettingsClicked) },
                    )
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) { MessageBar(message = it.visuals.message) } },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            val retry = stringResource(Res.string.articles_list_retry)
            when {
                state.isInitialLoading -> ShimmerTemplate(Modifier.padding(Spacing.L), layout = ShimmerLayout.ListRow, rows = SHIMMER_ROWS)

                state.fullScreenError != null -> FullScreenMessage(state.fullScreenError, stringResource(Res.string.articles_list_error_body), retry) {
                    onEvent(ArticleListUiEvent.Refresh)
                }

                state.isEmpty -> FullScreenMessage(UiText.Resource(Res.string.articles_list_empty_title), stringResource(Res.string.articles_list_empty_body), retry) {
                    onEvent(ArticleListUiEvent.Refresh)
                }

                else -> PullToRefresh(isRefreshing = state.isRefreshing, onRefresh = { onEvent(ArticleListUiEvent.Refresh) }) {
                    ArticleList(state, onEvent)
                }
            }
        }
    }
}

private const val SHIMMER_ROWS = 6

@Composable
private fun FullScreenMessage(
    title: UiText,
    body: String,
    retry: String,
    onRetry: () -> Unit,
) {
    EmptyState(
        title = title.asString(),
        body = body,
        icon = AppIcons.CloudOff,
        primaryActionLabel = retry,
        onPrimaryActionClick = onRetry,
        modifier = Modifier.fillMaxSize().padding(Spacing.L),
    )
}

@Composable
private fun ArticleList(state: ArticleListUiState, onEvent: (ArticleListUiEvent) -> Unit) {
    val listState = rememberLazyListState()
    LoadMoreWhenNearTheEnd(listState) { onEvent(ArticleListUiEvent.LoadMore) }
    LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(vertical = Spacing.S)) {
        items(state.articles, key = { it.id }) { article ->
            ArticleRow(article) { onEvent(ArticleListUiEvent.ArticleClicked(article.id)) }
        }
        if (state.isLoadingMore) {
            item(key = "loading-more") {
                Box(Modifier.fillMaxWidth().padding(Spacing.L), contentAlignment = Alignment.Center) { ProgressRing(determinate = false) }
            }
        }
    }
}

/** Fires on every new (count, last visible) pair near the end, so a short list keeps loading until it fills the screen. */
@Composable
private fun LoadMoreWhenNearTheEnd(listState: LazyListState, onLoadMore: () -> Unit) {
    LaunchedEffect(listState) {
        snapshotFlow { listState.layoutInfo.let { it.totalItemsCount to (it.visibleItemsInfo.lastOrNull()?.index ?: -1) } }
            .distinctUntilChanged()
            .filter { (total, lastVisible) -> total > 0 && lastVisible >= total - 1 - LOAD_MORE_THRESHOLD }
            .collect { onLoadMore() }
    }
}

@Composable
private fun ArticleRow(article: ArticleUiModel, onClick: () -> Unit) {
    ListRow(
        headline = article.title,
        overline = stringResource(Res.string.articles_source_and_date, article.siteName, article.publishedLabel),
        onClick = onClick,
        leadingContent = {
            // Decorative: the title says what the article is.
            AsyncImage(
                model = article.imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(ThumbnailSize).clip(ShapeTokens.Small).background(MaterialTheme.colorScheme.surfaceContainerHighest),
            )
        },
    )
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
    ArticleListScreen(ArticleListUiState(articles = SampleArticles, isLoadingMore = true), onEvent = {})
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
    ArticleListScreen(ArticleListUiState(), onEvent = {})
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun ArticleListErrorPreview() {
    ArticleListScreen(ArticleListUiState(fullScreenError = UiText.Dynamic("No internet connection")), onEvent = {})
}