package com.yandey.kmplate.feature.webpages.presentation.site

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.designsystem.component.EmptyState
import com.yandey.kmplate.core.designsystem.component.TopBar
import com.yandey.kmplate.core.designsystem.component.TopBarDefaults
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.layout.ScreenScaffold
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.Spacing
import com.yandey.kmplate.core.webview.WebAddress
import com.yandey.kmplate.feature.webpages.presentation.generated.resources.Res
import com.yandey.kmplate.feature.webpages.presentation.generated.resources.webpages_site_not_allowed_body
import com.yandey.kmplate.feature.webpages.presentation.generated.resources.webpages_site_not_allowed_title
import com.yandey.kmplate.feature.webpages.presentation.generated.resources.webpages_site_title
import org.jetbrains.compose.resources.stringResource

/** [page] draws the web page itself. It is a slot because neither a preview nor a UI test on iOS can hold a platform's view. */
@Composable
internal fun SiteScreen(
    state: SiteUiState,
    onEvent: (SiteUiEvent) -> Unit,
    page: @Composable (WebAddress) -> Unit,
) {
    ScreenScaffold(
        topBar = {
            TopBar(
                title = stringResource(Res.string.webpages_site_title),
                navigationIcon = AppIcons.ArrowBack,
                onNavigationClick = { onEvent(SiteUiEvent.BackClicked) },
                navigationContentDescription = stringResource(TopBarDefaults.backContentDescription),
            )
        },
    ) { contentPadding ->
        if (state.address != null) {
            page(state.address)
        } else {
            EmptyState(
                title = stringResource(Res.string.webpages_site_not_allowed_title),
                body = stringResource(Res.string.webpages_site_not_allowed_body, SITE_URL),
                icon = AppIcons.Lock,
                modifier = Modifier.fillMaxSize().padding(contentPadding).padding(Spacing.L),
            )
        }
    }
}

@PreviewFontScale
@PreviewLightDark
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun SiteNotAllowedPreview() {
    SiteScreen(SiteUiState(), onEvent = {}, page = {})
}