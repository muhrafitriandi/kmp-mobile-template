package com.yandey.kmplate.feature.publishers.presentation.home

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.designsystem.component.ListRow
import com.yandey.kmplate.core.designsystem.component.PullToRefresh
import com.yandey.kmplate.core.designsystem.component.ShimmerState
import com.yandey.kmplate.core.designsystem.component.TopBar
import com.yandey.kmplate.core.designsystem.component.TopBarDefaults
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.layout.ScreenScaffold
import com.yandey.kmplate.core.designsystem.layout.Skeleton
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.preview.PreviewRtl
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.core.presentation.state.StatefulContent
import com.yandey.kmplate.feature.publishers.presentation.generated.resources.Res
import com.yandey.kmplate.feature.publishers.presentation.generated.resources.publishers_home_empty_body
import com.yandey.kmplate.feature.publishers.presentation.generated.resources.publishers_home_empty_title
import com.yandey.kmplate.feature.publishers.presentation.generated.resources.publishers_home_error_body
import com.yandey.kmplate.feature.publishers.presentation.generated.resources.publishers_home_title
import com.yandey.kmplate.feature.publishers.presentation.model.PublisherUiModel
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PublishersHomeScreen(state: PublishersHomeUiState, onEvent: (PublishersHomeUiEvent) -> Unit) {
    ScreenScaffold(
        topBar = {
            TopBar(
                title = stringResource(Res.string.publishers_home_title),
                navigationIcon = AppIcons.ArrowBack,
                onNavigationClick = { onEvent(PublishersHomeUiEvent.BackClicked) },
                navigationContentDescription = stringResource(TopBarDefaults.backContentDescription),
            )
        },
    ) { contentPadding ->
        PullToRefresh(
            isRefreshing = state.isPullRefreshing,
            onRefresh = { onEvent(PublishersHomeUiEvent.Refresh) },
            modifier = Modifier.fillMaxSize(),
        ) {
            StatefulContent(
                state = state.publishers,
                emptyTitle = stringResource(Res.string.publishers_home_empty_title),
                emptyBody = stringResource(Res.string.publishers_home_empty_body),
                errorBody = stringResource(Res.string.publishers_home_error_body),
                onRetry = { onEvent(PublishersHomeUiEvent.Refresh) },
                modifier = Modifier.fillMaxSize(),
                // Only while rows load from the server: before local ones it would show for one frame that doesn't move.
                loading = { PublishersSkeleton() },
                showLoading = !state.isReadingCache,
            ) { rows ->
                LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding) {
                    items(rows, key = { it.name }) { row -> PublisherRow(row) }
                }
            }
        }
    }
}

/** The loading list: [PublisherRow]s in their placeholder mode, where the loaded rows will be; lazy like them, so they draw fast. */
@Composable
private fun PublishersSkeleton() {
    Skeleton { shimmer -> LazyColumn(userScrollEnabled = false) { items(SKELETON_ROWS) { PublisherRow(placeholderRow, shimmer) } } }
}

/** One row; with [shimmer], its placeholder (the skeleton is the real row, so it lines up). */
@Composable
private fun PublisherRow(row: PublisherUiModel, shimmer: ShimmerState? = null) {
    ListRow(headline = row.name, showDivider = true, shimmer = shimmer)
}

private const val SKELETON_ROWS = 8

// The skeleton's sample row: drawn as shimmer lines, never shown or read.
private val placeholderRow = PublisherUiModel("A publisher")

private val previewRows = listOf(PublisherUiModel("ESA"), PublisherUiModel("NASA"))

@PreviewFontScale
@PreviewLightDark
@PreviewRtl
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun PublishersHomeContentPreview() {
    PublishersHomeScreen(PublishersHomeUiState(publishers = LoadState.Content(previewRows)), onEvent = {})
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun PublishersHomeEmptyPreview() {
    PublishersHomeScreen(PublishersHomeUiState(publishers = LoadState.Empty), onEvent = {})
}