package com.yandey.kmplate.feature.webpages.presentation.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.designsystem.component.ListRow
import com.yandey.kmplate.core.designsystem.component.TopBar
import com.yandey.kmplate.core.designsystem.component.TopBarDefaults
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.layout.ScreenScaffold
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.preview.PreviewRtl
import com.yandey.kmplate.feature.webpages.presentation.generated.resources.Res
import com.yandey.kmplate.feature.webpages.presentation.generated.resources.webpages_feedback_summary
import com.yandey.kmplate.feature.webpages.presentation.generated.resources.webpages_feedback_title
import com.yandey.kmplate.feature.webpages.presentation.generated.resources.webpages_home_title
import com.yandey.kmplate.feature.webpages.presentation.generated.resources.webpages_site_summary
import com.yandey.kmplate.feature.webpages.presentation.generated.resources.webpages_site_title
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun WebpagesHomeScreen(onEvent: (WebpagesHomeUiEvent) -> Unit) {
    ScreenScaffold(
        topBar = {
            TopBar(
                title = stringResource(Res.string.webpages_home_title),
                navigationIcon = AppIcons.ArrowBack,
                onNavigationClick = { onEvent(WebpagesHomeUiEvent.BackClicked) },
                navigationContentDescription = stringResource(TopBarDefaults.backContentDescription),
            )
        },
    ) { contentPadding ->
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding)) {
            ListRow(
                headline = stringResource(Res.string.webpages_site_title),
                supportingText = stringResource(Res.string.webpages_site_summary),
                showDivider = true,
                onClick = { onEvent(WebpagesHomeUiEvent.SiteClicked) },
            )
            ListRow(
                headline = stringResource(Res.string.webpages_feedback_title),
                supportingText = stringResource(Res.string.webpages_feedback_summary),
                onClick = { onEvent(WebpagesHomeUiEvent.FeedbackClicked) },
            )
        }
    }
}

@PreviewFontScale
@PreviewLightDark
@PreviewRtl
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun WebpagesHomePreview() {
    WebpagesHomeScreen(onEvent = {})
}