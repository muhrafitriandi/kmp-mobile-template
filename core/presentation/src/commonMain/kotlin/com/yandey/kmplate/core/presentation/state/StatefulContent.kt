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
import com.yandey.kmplate.core.designsystem.component.ListRow
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.layout.Skeleton
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.Spacing
import com.yandey.kmplate.core.presentation.generated.resources.Res
import com.yandey.kmplate.core.presentation.generated.resources.common_retry
import com.yandey.kmplate.core.presentation.launch.HoldLaunchScreen
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.presentation.text.asString
import org.jetbrains.compose.resources.stringResource

/** Placeholder rows of the default loading state: enough to fill a phone screen. */
private const val LOADING_ROWS = 8

// The default skeleton's sample text: drawn as shimmer lines, never shown or read, so not a string resource.
private const val PLACEHOLDER_HEADLINE = "A row's headline text"
private const val PLACEHOLDER_SUPPORTING = "A shorter line of supporting text"

/**
 * Draws a [LoadState] (ADR 0011), so every screen's loading, empty and error UI looks the same: a skeleton, an
 * [EmptyState] with [emptyTitle], or a full-screen [LoadState.Error] with a retry button (when [onRetry] is given). The
 * screen draws only [content]. Secondary work (refresh, load more) stays inside [content], over the value.
 *
 * @param emptyActionLabel the empty state's button, e.g. "Retry" or "Back", shown when [onEmptyAction] is given too
 * @param errorBody a line under the error message, e.g. what retrying does
 * @param loading the skeleton: `ListRow` placeholders by default. A screen whose rows look different passes a
 *   [Skeleton] of its own rows in their placeholder mode, so it lines up with the loaded list. It keeps moving while the
 *   content is built under it ([SkeletonHandover])
 * @param showLoading false while the value comes from a local source, which takes a moment: nothing is drawn then,
 *   and an app that is starting keeps its launch screen (ADR 0023)
 */
@Composable
fun <T> StatefulContent(
    state: LoadState<T>,
    emptyTitle: String,
    modifier: Modifier = Modifier,
    emptyBody: String? = null,
    emptyIcon: Painter? = AppIcons.Inbox,
    emptyActionLabel: String? = null,
    onEmptyAction: (() -> Unit)? = null,
    errorBody: String? = null,
    onRetry: (() -> Unit)? = null,
    loading: @Composable () -> Unit = { ListRowSkeleton() },
    showLoading: Boolean = true,
    content: @Composable (T) -> Unit,
) {
    val handover = rememberSkeletonHandover(state, showLoading)
    Box(modifier) {
        when (state) {
            // The skeleton is below, where it can stay over arriving content. Without one the screen is blank.
            LoadState.Loading -> if (!showLoading) HoldLaunchScreen()

            is LoadState.Content -> HandedOverContent(handover) { content(state.value) }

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
        // One call for both, so the shimmer goes on where it was.
        val showSkeleton = if (state is LoadState.Content) handover.isRunning else state == LoadState.Loading && showLoading
        if (showSkeleton) loading()
    }
}

/** The default skeleton: two-line list rows, a list's `Spacing.S` from the top like a loaded one. */
@Composable
private fun ListRowSkeleton() {
    Skeleton(Modifier.padding(top = Spacing.S)) { shimmer ->
        repeat(LOADING_ROWS) { ListRow(headline = PLACEHOLDER_HEADLINE, supportingText = PLACEHOLDER_SUPPORTING, shimmer = shimmer) }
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
internal fun StatefulContentLoadingPreview() = StatefulContentPreview(LoadState.Loading)

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun StatefulContentContentPreview() = StatefulContentPreview(LoadState.Content("Lisbon, 3 nights"))

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun StatefulContentEmptyPreview() = StatefulContentPreview(LoadState.Empty)

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun StatefulContentErrorPreview() = StatefulContentPreview(LoadState.Error(UiText.Dynamic("No internet connection")))