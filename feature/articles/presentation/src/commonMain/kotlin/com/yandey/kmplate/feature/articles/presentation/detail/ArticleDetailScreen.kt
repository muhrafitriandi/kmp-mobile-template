package com.yandey.kmplate.feature.articles.presentation.detail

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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.designsystem.component.BoxButton
import com.yandey.kmplate.core.designsystem.component.CircleIconButton
import com.yandey.kmplate.core.designsystem.component.ShimmerState
import com.yandey.kmplate.core.designsystem.component.TopBar
import com.yandey.kmplate.core.designsystem.component.TopBarDefaults
import com.yandey.kmplate.core.designsystem.component.shimmer
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.layout.ScreenScaffold
import com.yandey.kmplate.core.designsystem.layout.Skeleton
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.preview.PreviewRtl
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.ShapeTokens
import com.yandey.kmplate.core.designsystem.theme.Spacing
import com.yandey.kmplate.core.presentation.image.RemoteImage
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.core.presentation.state.StatefulContent
import com.yandey.kmplate.core.presentation.state.contentOrNull
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.feature.articles.presentation.generated.resources.Res
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_detail_error_body
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_detail_not_found_back
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_detail_not_found_body
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_detail_not_found_title
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_detail_read_on_site
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_detail_share
import com.yandey.kmplate.feature.articles.presentation.list.SampleArticles
import com.yandey.kmplate.feature.articles.presentation.model.ArticleUiModel
import com.yandey.kmplate.feature.articles.presentation.sourceAndDate
import kotlinx.datetime.LocalDate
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
            errorBody = stringResource(Res.string.articles_detail_error_body),
            onRetry = { onEvent(ArticleDetailUiEvent.Retry) },
            modifier = Modifier.fillMaxSize(),
            // A cached article arrives in a frame: the skeleton is only for one loaded from the server.
            loading = { ArticleSkeleton(contentPadding) },
            showLoading = !state.isReadingCache,
        ) { article ->
            ArticleContent(article, contentPadding, Modifier.fillMaxSize(), picture = state.picture, onEvent = onEvent)
        }
    }
}

/** The article loading from the server: [ArticleContent] in its placeholder mode, where the article will be. */
@Composable
private fun ArticleSkeleton(contentPadding: PaddingValues) {
    Skeleton { shimmer -> ArticleContent(PlaceholderArticle, contentPadding, Modifier, shimmer, onEvent = {}) }
}

/** The article; with [shimmer], its placeholder (the skeleton is the real layout, so it lines up). */
@Composable
private fun ArticleContent(
    article: ArticleUiModel,
    contentPadding: PaddingValues,
    modifier: Modifier,
    shimmer: ShimmerState? = null,
    picture: PictureDownload = PictureDownload.None,
    onEvent: (ArticleDetailUiEvent) -> Unit,
) {
    Column(modifier.verticalScroll(rememberScrollState()).padding(contentPadding).padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        if (article.imageUrl != null || shimmer != null) {
            // Decorative: the title below says what the article is.
            RemoteImage(
                url = article.imageUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().aspectRatio(IMAGE_ASPECT_RATIO).shimmer(shimmer, ShapeTokens.Large),
                shape = ShapeTokens.Large,
            )
        }
        Text(
            article.title,
            modifier = Modifier.semantics { heading() }.shimmer(shimmer),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            article.sourceAndDate(),
            modifier = Modifier.shimmer(shimmer),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(article.summary, modifier = Modifier.shimmer(shimmer), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        BoxButton(
            text = stringResource(Res.string.articles_detail_read_on_site, article.siteName),
            onClick = { onEvent(ArticleDetailUiEvent.ReadOnSite) },
            modifier = Modifier.shimmer(shimmer, ShapeTokens.Small),
            trailingIcon = AppIcons.Link,
        )
        if (article.imageUrl != null) ArticlePicture(picture, onEvent)
    }
}

// The skeleton's sample article: typical lengths, drawn as shimmer, never shown or read.
private val PlaceholderArticle = ArticleUiModel(
    id = 0,
    title = "A typical headline of a space news article, about this long",
    summary = "A summary of two or three lines, about as long as the ones the server sends for most of its articles today.",
    imageUrl = null,
    siteName = "SpaceNews",
    publishedOn = LocalDate(2026, 12, 3),
    url = "",
)

@PreviewScreenSizes
@PreviewFontScale
@PreviewLightDark
@PreviewRtl
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ArticleDetailContentPreview() {
    ArticleDetailScreen(ArticleDetailUiState(article = LoadState.Content(SampleArticles.first())), onEvent = {})
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ArticleDetailLoadingPreview() {
    ArticleDetailScreen(ArticleDetailUiState(isRefreshing = true), onEvent = {})
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ArticleDetailErrorPreview() {
    ArticleDetailScreen(ArticleDetailUiState(article = LoadState.Error(UiText.Dynamic("No internet connection"))), onEvent = {})
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ArticleDetailNotFoundPreview() {
    ArticleDetailScreen(ArticleDetailUiState(article = LoadState.Empty), onEvent = {})
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ArticleDetailDownloadingPreview() {
    ArticleDetailScreen(ArticleDetailUiState(LoadState.Content(PreviewArticle), picture = PictureDownload.Running(progress = 0.4f)), onEvent = {})
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ArticleDetailDownloadedPreview() {
    val file = LocalFile(path = "", name = "starship.jpg", mimeType = "image/jpeg", sizeBytes = 1_800_000)
    ArticleDetailScreen(ArticleDetailUiState(LoadState.Content(PreviewArticle), picture = PictureDownload.Done(file)), onEvent = {})
}

private val PreviewArticle = SampleArticles.first().copy(imageUrl = "https://example.com/starship.jpg")