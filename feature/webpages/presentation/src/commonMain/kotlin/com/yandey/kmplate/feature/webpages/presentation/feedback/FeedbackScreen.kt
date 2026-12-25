package com.yandey.kmplate.feature.webpages.presentation.feedback

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.designsystem.component.PillButton
import com.yandey.kmplate.core.designsystem.component.TopBar
import com.yandey.kmplate.core.designsystem.component.TopBarDefaults
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.layout.ScreenScaffold
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.Spacing
import com.yandey.kmplate.core.webview.WebAddress
import com.yandey.kmplate.feature.webpages.presentation.generated.resources.Res
import com.yandey.kmplate.feature.webpages.presentation.generated.resources.webpages_feedback_clear
import com.yandey.kmplate.feature.webpages.presentation.generated.resources.webpages_feedback_heard
import com.yandey.kmplate.feature.webpages.presentation.generated.resources.webpages_feedback_nothing
import com.yandey.kmplate.feature.webpages.presentation.generated.resources.webpages_feedback_title
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** The [page] above, and below it what the app heard from it: native text and a button that answers the page. */
@Composable
internal fun FeedbackScreen(
    state: FeedbackUiState,
    onEvent: (FeedbackUiEvent) -> Unit,
    page: @Composable (WebAddress) -> Unit,
) {
    ScreenScaffold(
        topBar = {
            TopBar(
                title = stringResource(Res.string.webpages_feedback_title),
                navigationIcon = AppIcons.ArrowBack,
                onNavigationClick = { onEvent(FeedbackUiEvent.BackClicked) },
                navigationContentDescription = stringResource(TopBarDefaults.backContentDescription),
            )
        },
    ) { contentPadding ->
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth()) { state.address?.let { page(it) } }
            Column(
                modifier = Modifier.fillMaxWidth().padding(contentPadding).padding(Spacing.L),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                Text(
                    text = state.stars?.let { pluralStringResource(Res.plurals.webpages_feedback_heard, it, it) } ?: stringResource(Res.string.webpages_feedback_nothing),
                    style = MaterialTheme.typography.bodyLarge,
                )
                PillButton(
                    text = stringResource(Res.string.webpages_feedback_clear),
                    onClick = { onEvent(FeedbackUiEvent.ClearClicked) },
                    enabled = state.stars != null,
                )
            }
        }
    }
}

@PreviewFontScale
@PreviewLightDark
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun FeedbackRatedPreview() {
    FeedbackScreen(FeedbackUiState(stars = 4), onEvent = {}, page = {})
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun FeedbackNothingPreview() {
    FeedbackScreen(FeedbackUiState(), onEvent = {}, page = {})
}