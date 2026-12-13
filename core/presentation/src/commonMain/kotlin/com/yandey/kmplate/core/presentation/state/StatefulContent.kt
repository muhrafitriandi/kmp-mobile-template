package com.yandey.kmplate.core.presentation.state

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.designsystem.component.EmptyState
import com.yandey.kmplate.core.designsystem.component.ShimmerLayout
import com.yandey.kmplate.core.designsystem.component.ShimmerTemplate
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.Spacing
import com.yandey.kmplate.core.presentation.generated.resources.Res
import com.yandey.kmplate.core.presentation.generated.resources.common_retry
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.presentation.text.asString
import org.jetbrains.compose.resources.stringResource

/** Shimmer rows of the default loading state: enough to fill a phone screen. */
private const val LOADING_ROWS = 6

/**
 * Draws a [LoadState] (ADR 0011), so every screen's loading, empty and error UI looks the same: a list-row shimmer, an
 * [EmptyState] with [emptyTitle], or a full-screen [LoadState.Error] with a retry button (when [onRetry] is given). The
 * screen draws only [content]. Secondary work (refresh, load more) stays inside [content], over the value.
 *
 * @param emptyActionLabel the empty state's button, e.g. "Retry" or "Back", shown when [onEmptyAction] is given too
 * @param errorBody a line under the error message, e.g. what retrying does
 * @param loading replaces the shimmer, e.g. `{}` when the value comes from a local cache in a frame
 */
@Composable
public fun <T> StatefulContent(
    state: LoadState<T>,
    emptyTitle: String,
    modifier: Modifier = Modifier,
    emptyBody: String? = null,
    emptyIcon: Painter? = AppIcons.Inbox,
    emptyActionLabel: String? = null,
    onEmptyAction: (() -> Unit)? = null,
    errorBody: String? = null,
    onRetry: (() -> Unit)? = null,
    loading: @Composable () -> Unit = { ShimmerTemplate(Modifier.padding(Spacing.L), layout = ShimmerLayout.ListRow, rows = LOADING_ROWS) },
    content: @Composable (T) -> Unit,
) {
    Box(modifier) {
        when (state) {
            LoadState.Loading -> loading()

            is LoadState.Content -> content(state.value)

            LoadState.Empty -> EmptyState(
                title = emptyTitle,
                body = emptyBody,
                icon = emptyIcon,
                primaryActionLabel = emptyActionLabel.takeIf { onEmptyAction != null },
                onPrimaryActionClick = onEmptyAction,
                modifier = Modifier.fillMaxSize().padding(Spacing.L),
            )

            is LoadState.Error -> EmptyState(
                title = state.message.asString(),
                body = errorBody,
                icon = AppIcons.CloudOff,
                primaryActionLabel = onRetry?.let { stringResource(Res.string.common_retry) },
                onPrimaryActionClick = onRetry,
                modifier = Modifier.fillMaxSize().padding(Spacing.L),
            )
        }
    }
}

@Composable
private fun StatefulContentPreview(state: LoadState<String>) {
    StatefulContent(
        state = state,
        emptyTitle = "No trips yet",
        emptyBody = "Plan your first trip and it shows up here.",
        emptyActionLabel = "Plan a trip",
        onEmptyAction = {},
        errorBody = "Pull down or tap Retry.",
        onRetry = {},
        modifier = Modifier.fillMaxSize(),
    ) { Text(it, Modifier.padding(Spacing.L)) }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun StatefulContentLoadingPreview() = StatefulContentPreview(LoadState.Loading)

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun StatefulContentContentPreview() = StatefulContentPreview(LoadState.Content("Lisbon, 3 nights"))

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun StatefulContentEmptyPreview() = StatefulContentPreview(LoadState.Empty)

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun StatefulContentErrorPreview() = StatefulContentPreview(LoadState.Error(UiText.Dynamic("No internet connection")))