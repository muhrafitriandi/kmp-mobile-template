package com.yandey.kmplate.feature.articles.presentation.list

import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.yandey.kmplate.core.designsystem.component.ListRow
import com.yandey.kmplate.core.designsystem.component.ShimmerState
import com.yandey.kmplate.core.designsystem.component.shimmer
import com.yandey.kmplate.core.designsystem.layout.Skeleton
import com.yandey.kmplate.core.designsystem.theme.ShapeTokens
import com.yandey.kmplate.core.designsystem.theme.Spacing
import com.yandey.kmplate.core.presentation.paging.PagedLazyColumn
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.feature.articles.presentation.generated.resources.Res
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_list_end
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_source_and_date
import com.yandey.kmplate.feature.articles.presentation.model.ArticleUiModel
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val ThumbnailSize = 56.dp

/** A paged list of articles; the feed and the search results pass their own paging flags and events. */
@Composable
internal fun ArticleList(
    articles: List<ArticleUiModel>,
    isLoadingMore: Boolean,
    endReached: Boolean,
    loadMoreError: UiText?,
    contentPadding: PaddingValues,
    onLoadMore: () -> Unit,
    onRetryLoadMore: () -> Unit,
    onArticleClick: (Long) -> Unit,
) {
    println("M4802 listCompose")
    PagedLazyColumn(
        items = articles,
        key = { it.id },
        isLoadingMore = isLoadingMore,
        endReached = endReached,
        onLoadMore = onLoadMore,
        loadMoreError = loadMoreError,
        onRetryLoadMore = onRetryLoadMore,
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
        androidx.compose.foundation.layout.Box(Modifier.drawWithContentLog()) { ArticleRow(article) { onArticleClick(article.id) } }
    }
}

/** The loading list: [ArticleRow]s in their placeholder mode, where the loaded rows will be. */
@Composable
internal fun ArticleListSkeleton() {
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
private fun Modifier.drawWithContentLog(): Modifier = drawBehind { println("M4802 rowDraw") }
