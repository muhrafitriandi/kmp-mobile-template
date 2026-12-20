package com.yandey.kmplate.feature.articles.presentation.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.yandey.kmplate.core.designsystem.component.CircleIconButton
import com.yandey.kmplate.core.designsystem.component.ListRow
import com.yandey.kmplate.core.designsystem.component.MenuItem
import com.yandey.kmplate.core.designsystem.component.PopupMenu
import com.yandey.kmplate.core.designsystem.component.PullToRefresh
import com.yandey.kmplate.core.designsystem.component.ShimmerState
import com.yandey.kmplate.core.designsystem.component.TopBar
import com.yandey.kmplate.core.designsystem.component.shimmer
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.layout.ScreenScaffold
import com.yandey.kmplate.core.designsystem.layout.Skeleton
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.preview.PreviewRtl
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.ShapeTokens
import com.yandey.kmplate.core.designsystem.theme.Spacing
import com.yandey.kmplate.core.presentation.paging.PagedLazyColumn
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.core.presentation.state.StatefulContent
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.feature.articles.presentation.generated.resources.Res
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_background_tasks
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_empty_body
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_empty_title
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_end
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_error_body
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_form_sample
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_more
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_retry
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_settings
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_title
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_source_and_date
import com.yandey.kmplate.feature.articles.presentation.model.ArticleUiModel
import org.jetbrains.compose.resources.pluralStringResource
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
                ),
                onDismissRequest = { onEvent(ArticleListUiEvent.MenuDismissed) },
                showLeadingIcons = true,
            )
        }
    }
}

private val ThumbnailSize = 56.dp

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
            loading = { ArticleListSkeleton() },
        ) { articles ->
            PullToRefresh(isRefreshing = state.isRefreshing, onRefresh = { onEvent(ArticleListUiEvent.Refresh) }) {
                ArticleList(articles, state, contentPadding, onEvent)
            }
        }
    }
}

@Composable
private fun ArticleList(
    articles: List<ArticleUiModel>,
    state: ArticleListUiState,
    contentPadding: PaddingValues,
    onEvent: (ArticleListUiEvent) -> Unit,
) {
    PagedLazyColumn(
        items = articles,
        key = { it.id },
        isLoadingMore = state.isLoadingMore,
        endReached = state.endReached,
        onLoadMore = { onEvent(ArticleListUiEvent.LoadMore) },
        loadMoreError = state.loadMoreError,
        onRetryLoadMore = { onEvent(ArticleListUiEvent.RetryLoadMore) },
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = Spacing.S, bottom = Spacing.S + contentPadding.calculateBottomPadding()),
        endOfList = {
            Text(
                pluralStringResource(Res.plurals.articles_list_end, articles.size, articles.size),
                modifier = Modifier.fillMaxWidth().padding(Spacing.L),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        },
    ) { article ->
        ArticleRow(article) { onEvent(ArticleListUiEvent.ArticleClicked(article.id)) }
    }
}

/** The loading list: [ArticleRow]s in their placeholder mode, where the loaded rows will be. */
@Composable
private fun ArticleListSkeleton() {
    Skeleton(Modifier.padding(top = Spacing.S)) { shimmer ->
        repeat(SKELETON_ROWS) { ArticleRow(PlaceholderArticle, shimmer = shimmer, onClick = {}) }
    }
}

/** An article row; with [shimmer], its placeholder (the skeleton is the real row, so it lines up). */
@Composable
private fun ArticleRow(
    article: ArticleUiModel,
    shimmer: ShimmerState? = null,
    onClick: () -> Unit,
) {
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
                modifier = Modifier.size(ThumbnailSize).clip(ShapeTokens.Small).background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .shimmer(shimmer, ShapeTokens.Small),
            )
        },
        shimmer = shimmer,
    )
}

private const val SKELETON_ROWS = 8

// The skeleton's sample article: a typical title (two lines on a phone), drawn as shimmer lines, never shown or read.
private val PlaceholderArticle = ArticleUiModel(0, "A typical headline of a space news article, about this long", "", null, "SpaceNews", "3 Dec 2026", "")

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