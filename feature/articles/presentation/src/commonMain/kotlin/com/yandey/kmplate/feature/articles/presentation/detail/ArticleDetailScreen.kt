package com.yandey.kmplate.feature.articles.presentation.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.tooling.preview.PreviewWrapper
import coil3.compose.AsyncImage
import com.yandey.kmplate.core.designsystem.component.BoxButton
import com.yandey.kmplate.core.designsystem.component.CircleIconButton
import com.yandey.kmplate.core.designsystem.component.TopBar
import com.yandey.kmplate.core.designsystem.component.TopBarDefaults
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.layout.ScreenScaffold
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.preview.PreviewRtl
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.ShapeTokens
import com.yandey.kmplate.core.designsystem.theme.Spacing
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.core.presentation.state.StatefulContent
import com.yandey.kmplate.core.presentation.state.contentOrNull
import com.yandey.kmplate.feature.articles.presentation.generated.resources.Res
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_detail_not_found_back
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_detail_not_found_body
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_detail_not_found_title
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_detail_read_on_site
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_detail_share
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_source_and_date
import com.yandey.kmplate.feature.articles.presentation.list.SampleArticles
import com.yandey.kmplate.feature.articles.presentation.model.ArticleUiModel
import org.jetbrains.compose.resources.stringResource

private const val IMAGE_ASPECT_RATIO = 16f / 9f

@Composable
internal fun ArticleDetailScreen(state: ArticleDetailUiState, onEvent: (ArticleDetailUiEvent) -> Unit) {
    ScreenScaffold(
        topBar = {
            TopBar(
                title = state.article.contentOrNull()?.siteName.orEmpty(),
                navigationIcon = AppIcons.ArrowBack,
                onNavigationClick = { onEvent(ArticleDetailUiEvent.Back) },
                navigationContentDescription = stringResource(TopBarDefaults.backContentDescription),
                actions = {
                    // Only an article that is shown can be shared.
                    if (state.article is LoadState.Content) {
                        CircleIconButton(
                            icon = AppIcons.Share,
                            contentDescription = stringResource(Res.string.articles_detail_share),
                            onClick = { onEvent(ArticleDetailUiEvent.Share) },
                        )
                    }
                },
            )
        },
    ) { contentPadding ->
        StatefulContent(
            state = state.article,
            emptyTitle = stringResource(Res.string.articles_detail_not_found_title),
            emptyBody = stringResource(Res.string.articles_detail_not_found_body),
            emptyIcon = AppIcons.Info,
            emptyActionLabel = stringResource(Res.string.articles_detail_not_found_back),
            onEmptyAction = { onEvent(ArticleDetailUiEvent.Back) },
            modifier = Modifier.fillMaxSize(),
            // Loading from the local cache takes a frame: nothing to show yet.
            loading = {},
        ) { article ->
            ArticleContent(article, contentPadding, Modifier.fillMaxSize()) { onEvent(ArticleDetailUiEvent.ReadOnSite) }
        }
    }
}

@Composable
private fun ArticleContent(
    article: ArticleUiModel,
    contentPadding: PaddingValues,
    modifier: Modifier,
    onReadOnSite: () -> Unit,
) {
    Column(modifier.verticalScroll(rememberScrollState()).padding(contentPadding).padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        if (article.imageUrl != null) {
            // Decorative: the title below says what the article is.
            AsyncImage(
                model = article.imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().aspectRatio(IMAGE_ASPECT_RATIO).clip(ShapeTokens.Large).background(MaterialTheme.colorScheme.surfaceContainerHighest),
            )
        }
        Text(
            article.title,
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            stringResource(Res.string.articles_source_and_date, article.siteName, article.publishedLabel),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(article.summary, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        BoxButton(text = stringResource(Res.string.articles_detail_read_on_site, article.siteName), onClick = onReadOnSite, trailingIcon = AppIcons.Link)
    }
}

@PreviewScreenSizes
@PreviewFontScale
@PreviewLightDark
@PreviewRtl
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun ArticleDetailContentPreview() {
    ArticleDetailScreen(ArticleDetailUiState(article = LoadState.Content(SampleArticles.first())), onEvent = {})
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun ArticleDetailNotFoundPreview() {
    ArticleDetailScreen(ArticleDetailUiState(article = LoadState.Empty), onEvent = {})
}