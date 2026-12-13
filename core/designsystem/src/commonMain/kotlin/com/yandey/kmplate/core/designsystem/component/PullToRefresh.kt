package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults as M3PullToRefreshDefaults

/**
 * Color overrides for [PullToRefresh]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property containerColor The container color.
 * @property indicatorColor The indicator color.
 */
@Immutable
public data class PullToRefreshColors(
    val containerColor: Color = Color.Unspecified,
    val indicatorColor: Color = Color.Unspecified,
)

/** Default values for [PullToRefresh]. */
public object PullToRefreshDefaults {
    /** [PullToRefreshColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    public fun colors(containerColor: Color = Color.Unspecified, indicatorColor: Color = Color.Unspecified): PullToRefreshColors =
        PullToRefreshColors(containerColor, indicatorColor)
}

/**
 * Wraps scrollable [content]: pulling it down past the top calls [onRefresh]; the indicator stays while [isRefreshing]
 * is true. Screen readers keep using the content; the refresh is also offered where the screen has a retry.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun PullToRefresh(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    colors: PullToRefreshColors = PullToRefreshDefaults.colors(),
    content: @Composable BoxScope.() -> Unit,
) {
    val state = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier,
        state = state,
        indicator = {
            M3PullToRefreshDefaults.Indicator(
                state = state,
                isRefreshing = isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter),
                containerColor = colors.containerColor.takeOrElse { MaterialTheme.colorScheme.surfaceContainerHigh },
                color = colors.indicatorColor.takeOrElse { MaterialTheme.colorScheme.primary },
            )
        },
        content = content,
    )
}

@Composable
private fun SampleList() = LazyColumn(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
    items(3) { ListRow(headline = "Article ${it + 1}", supportingText = "SpaceNews", modifier = Modifier.fillMaxWidth()) }
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun PullToRefreshRefreshingPreview() {
    PullToRefresh(isRefreshing = true, onRefresh = {}) { SampleList() }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun PullToRefreshIdlePreview() {
    Box { PullToRefresh(isRefreshing = false, onRefresh = {}) { SampleList() } }
}