package com.yandey.kmplate.feature.webpages.presentation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.designsystem.component.EmptyState
import com.yandey.kmplate.core.designsystem.component.ProgressBar
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.Spacing
import com.yandey.kmplate.feature.webpages.presentation.generated.resources.Res
import com.yandey.kmplate.feature.webpages.presentation.generated.resources.webpages_failed_body
import com.yandey.kmplate.feature.webpages.presentation.generated.resources.webpages_failed_retry
import com.yandey.kmplate.feature.webpages.presentation.generated.resources.webpages_failed_title
import org.jetbrains.compose.resources.stringResource

/** `WebPage`'s `loading`: over the page until it has loaded once. */
@Composable
internal fun PageLoading() = ProgressBar(Modifier.fillMaxWidth(), determinate = false)

/** `WebPage`'s `failed`: no network, a page that isn't there, or a device without a web view. */
@Composable
internal fun PageFailed(onRetry: () -> Unit) = EmptyState(
    title = stringResource(Res.string.webpages_failed_title),
    body = stringResource(Res.string.webpages_failed_body),
    icon = AppIcons.CloudOff,
    primaryActionLabel = stringResource(Res.string.webpages_failed_retry),
    onPrimaryActionClick = onRetry,
    modifier = Modifier.fillMaxSize().padding(Spacing.L),
)

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun PageFailedPreview() {
    PageFailed(onRetry = {})
}