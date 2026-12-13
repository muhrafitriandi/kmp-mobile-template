package com.yandey.kmplate.core.presentation.paging

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.designsystem.component.InlineBanner
import com.yandey.kmplate.core.designsystem.component.ListRow
import com.yandey.kmplate.core.designsystem.component.ProgressRing
import com.yandey.kmplate.core.designsystem.component.StatusTone
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.Spacing
import com.yandey.kmplate.core.presentation.generated.resources.Res
import com.yandey.kmplate.core.presentation.generated.resources.common_retry
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.presentation.text.asString
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import org.jetbrains.compose.resources.stringResource

/** [onLoadMore] runs when the last visible row is this close to the end (kmp-data-layer skill, "Offline-first pagination"). */
public const val LOAD_MORE_THRESHOLD: Int = 5

private object FooterKeys {
    const val LOADING = "paged-list-loading"
    const val ERROR = "paged-list-error"
    const val END = "paged-list-end"
}

/**
 * A list driven by the offline-first pager's state (`OfflineFirstPager`): it asks for the next page near the end, and
 * shows a load-more footer, an error row with retry, or [endOfList]. While [loadMoreError] is shown it stops asking, so
 * a failing page isn't retried in a loop: [onRetryLoadMore] asks again. A short list keeps asking until it fills the
 * screen, because every new (row count, last visible row) pair near the end asks once.
 *
 * @param isLoadingMore a page is loading: the footer shows progress and no new request is made
 * @param endReached no next page: no request is made, and [endOfList] is shown if given
 */
@Composable
public fun <T> PagedLazyColumn(
    items: List<T>,
    key: (T) -> Any,
    isLoadingMore: Boolean,
    endReached: Boolean,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier,
    loadMoreError: UiText? = null,
    onRetryLoadMore: () -> Unit = onLoadMore,
    state: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(vertical = Spacing.S),
    endOfList: (@Composable LazyItemScope.() -> Unit)? = null,
    itemContent: @Composable LazyItemScope.(T) -> Unit,
) {
    val canLoadMore = items.isNotEmpty() && !endReached && !isLoadingMore && loadMoreError == null
    LoadMoreNearTheEnd(state, canLoadMore, onLoadMore)
    LazyColumn(modifier, state = state, contentPadding = contentPadding) {
        items(items, key = key, itemContent = itemContent)
        when {
            isLoadingMore -> item(key = FooterKeys.LOADING) {
                Box(Modifier.fillMaxWidth().padding(Spacing.L), contentAlignment = Alignment.Center) { ProgressRing(determinate = false) }
            }

            loadMoreError != null -> item(key = FooterKeys.ERROR) {
                InlineBanner(
                    message = loadMoreError.asString(),
                    tone = StatusTone.Error,
                    icon = AppIcons.CloudOff,
                    primaryActionLabel = stringResource(Res.string.common_retry),
                    onPrimaryActionClick = onRetryLoadMore,
                    modifier = Modifier.fillMaxWidth().padding(Spacing.L),
                )
            }

            endReached && endOfList != null -> item(key = FooterKeys.END, content = endOfList)
        }
    }
}

@Composable
private fun LoadMoreNearTheEnd(
    state: LazyListState,
    canLoadMore: Boolean,
    onLoadMore: () -> Unit,
) {
    val currentCanLoadMore by rememberUpdatedState(canLoadMore)
    val currentOnLoadMore by rememberUpdatedState(onLoadMore)
    LaunchedEffect(state) {
        // canLoadMore is part of the key: a list that may load again (an error retried, a refresh done) asks once more.
        snapshotFlow { Triple(state.layoutInfo.totalItemsCount, state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1, currentCanLoadMore) }
            .distinctUntilChanged()
            .filter { (total, lastVisible, can) -> can && total > 0 && lastVisible >= total - 1 - LOAD_MORE_THRESHOLD }
            .collect { currentOnLoadMore() }
    }
}

@Composable
private fun PagedLazyColumnPreview(
    isLoadingMore: Boolean = false,
    endReached: Boolean = false,
    loadMoreError: UiText? = null,
) {
    PagedLazyColumn(
        items = (1..3).toList(),
        key = { it },
        isLoadingMore = isLoadingMore,
        endReached = endReached,
        onLoadMore = {},
        loadMoreError = loadMoreError,
        endOfList = { Text("That's everything", Modifier.fillMaxWidth().padding(Spacing.L)) },
    ) { ListRow(headline = "Trip $it") }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun PagedLazyColumnLoadingMorePreview() = PagedLazyColumnPreview(isLoadingMore = true)

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun PagedLazyColumnErrorPreview() = PagedLazyColumnPreview(loadMoreError = UiText.Dynamic("No internet connection"))

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun PagedLazyColumnEndPreview() = PagedLazyColumnPreview(endReached = true)