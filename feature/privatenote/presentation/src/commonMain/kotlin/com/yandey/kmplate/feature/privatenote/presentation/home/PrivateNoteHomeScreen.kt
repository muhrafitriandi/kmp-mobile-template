package com.yandey.kmplate.feature.privatenote.presentation.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.yandey.kmplate.core.designsystem.preview.PreviewRtl
import com.yandey.kmplate.core.designsystem.theme.Spacing
import com.yandey.kmplate.feature.privatenote.presentation.generated.resources.Res
import com.yandey.kmplate.feature.privatenote.presentation.generated.resources.privatenote_closed
import com.yandey.kmplate.feature.privatenote.presentation.generated.resources.privatenote_closed_body
import com.yandey.kmplate.feature.privatenote.presentation.generated.resources.privatenote_no_biometrics
import com.yandey.kmplate.feature.privatenote.presentation.generated.resources.privatenote_no_biometrics_body
import com.yandey.kmplate.feature.privatenote.presentation.generated.resources.privatenote_no_lock
import com.yandey.kmplate.feature.privatenote.presentation.generated.resources.privatenote_no_lock_body
import com.yandey.kmplate.feature.privatenote.presentation.generated.resources.privatenote_note
import com.yandey.kmplate.feature.privatenote.presentation.generated.resources.privatenote_open
import com.yandey.kmplate.feature.privatenote.presentation.generated.resources.privatenote_settings
import com.yandey.kmplate.feature.privatenote.presentation.generated.resources.privatenote_title
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PrivateNoteHomeScreen(state: PrivateNoteHomeUiState, onEvent: (PrivateNoteHomeUiEvent) -> Unit) {
    ScreenScaffold(
        topBar = {
            TopBar(
                title = stringResource(Res.string.privatenote_title),
                navigationIcon = AppIcons.ArrowBack,
                onNavigationClick = { onEvent(PrivateNoteHomeUiEvent.BackClicked) },
                navigationContentDescription = stringResource(TopBarDefaults.backContentDescription),
            )
        },
    ) { contentPadding ->
        Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding).padding(Spacing.L)) {
            when (state.access) {
                NoteAccess.OPEN -> Text(stringResource(Res.string.privatenote_note), style = MaterialTheme.typography.bodyLarge)

                NoteAccess.CLOSED -> EmptyState(
                    title = stringResource(Res.string.privatenote_closed),
                    icon = AppIcons.Lock,
                    body = stringResource(Res.string.privatenote_closed_body),
                    primaryActionLabel = stringResource(Res.string.privatenote_open),
                    onPrimaryActionClick = { onEvent(PrivateNoteHomeUiEvent.OpenClicked) },
                )

                NoteAccess.NEEDS_SCREEN_LOCK -> EmptyState(
                    title = stringResource(Res.string.privatenote_no_lock),
                    icon = AppIcons.Lock,
                    body = stringResource(Res.string.privatenote_no_lock_body),
                    primaryActionLabel = stringResource(Res.string.privatenote_settings),
                    onPrimaryActionClick = { onEvent(PrivateNoteHomeUiEvent.SettingsClicked) },
                )

                NoteAccess.NEEDS_BIOMETRICS -> EmptyState(
                    title = stringResource(Res.string.privatenote_no_biometrics),
                    icon = AppIcons.Lock,
                    body = stringResource(Res.string.privatenote_no_biometrics_body),
                    primaryActionLabel = stringResource(Res.string.privatenote_settings),
                    onPrimaryActionClick = { onEvent(PrivateNoteHomeUiEvent.SettingsClicked) },
                )
            }
        }
    }
}

@PreviewFontScale
@PreviewLightDark
@PreviewRtl
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun PrivateNoteHomeClosedPreview() {
    PrivateNoteHomeScreen(PrivateNoteHomeUiState(), onEvent = {})
}

@PreviewLightDark
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun PrivateNoteHomeOpenPreview() {
    PrivateNoteHomeScreen(PrivateNoteHomeUiState(NoteAccess.OPEN), onEvent = {})
}

@PreviewFontScale
@PreviewLightDark
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun PrivateNoteHomeNeedsScreenLockPreview() {
    PrivateNoteHomeScreen(PrivateNoteHomeUiState(NoteAccess.NEEDS_SCREEN_LOCK), onEvent = {})
}

@PreviewFontScale
@PreviewLightDark
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun PrivateNoteHomeNeedsBiometricsPreview() {
    PrivateNoteHomeScreen(PrivateNoteHomeUiState(NoteAccess.NEEDS_BIOMETRICS), onEvent = {})
}