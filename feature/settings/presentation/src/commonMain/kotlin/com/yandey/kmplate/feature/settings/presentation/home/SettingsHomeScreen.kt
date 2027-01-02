package com.yandey.kmplate.feature.settings.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.common.locale.AppLanguage
import com.yandey.kmplate.core.common.report.TrialCrash
import com.yandey.kmplate.core.designsystem.component.BottomSheet
import com.yandey.kmplate.core.designsystem.component.ConfirmDialog
import com.yandey.kmplate.core.designsystem.component.LabeledRadioButton
import com.yandey.kmplate.core.designsystem.component.LabeledSwitch
import com.yandey.kmplate.core.designsystem.component.ListRow
import com.yandey.kmplate.core.designsystem.component.SectionHeader
import com.yandey.kmplate.core.designsystem.component.SegmentedControl
import com.yandey.kmplate.core.designsystem.component.TopBar
import com.yandey.kmplate.core.designsystem.component.TopBarDefaults
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.layout.ScreenScaffold
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.preview.PreviewRtl
import com.yandey.kmplate.core.designsystem.theme.Spacing
import com.yandey.kmplate.feature.settings.domain.model.ThemePreference
import com.yandey.kmplate.feature.settings.presentation.generated.resources.Res
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_about
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_appearance
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_delete_data
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_delete_data_cancel
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_delete_data_confirm
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_delete_data_text
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_delete_data_title
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_delete_data_what
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_dynamic_color
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_environment
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_home_title
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_language
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_language_follow_phone
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_privacy
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_theme_dark
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_theme_light
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_theme_system
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_version
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SettingsHomeScreen(state: SettingsHomeUiState, onEvent: (SettingsHomeUiEvent) -> Unit) {
    ScreenScaffold(
        topBar = {
            TopBar(
                title = stringResource(Res.string.settings_home_title),
                navigationIcon = AppIcons.ArrowBack,
                onNavigationClick = { onEvent(SettingsHomeUiEvent.Back) },
                navigationContentDescription = stringResource(TopBarDefaults.backContentDescription),
            )
        },
    ) { contentPadding ->
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding).padding(Spacing.L),
            verticalArrangement = Arrangement.spacedBy(Spacing.M),
        ) {
            SectionHeader(title = stringResource(Res.string.settings_appearance))
            val themes = ThemePreference.entries
            SegmentedControl(
                options = themes.map { stringResource(it.label) },
                selected = setOf(themes.indexOf(state.themePreference)),
                onSelectionChange = { selection -> selection.firstOrNull()?.let { onEvent(SettingsHomeUiEvent.ThemeSelected(themes[it])) } },
                modifier = Modifier.fillMaxWidth(),
            )
            if (state.canUseDynamicColor) {
                LabeledSwitch(
                    label = stringResource(Res.string.settings_dynamic_color),
                    checked = state.dynamicColor,
                    onCheckedChange = { onEvent(SettingsHomeUiEvent.DynamicColorChanged(it)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            ListRow(
                headline = stringResource(Res.string.settings_language),
                supportingText = languageName(state.language),
                onClick = { onEvent(SettingsHomeUiEvent.LanguageClicked) },
            )
            SectionHeader(title = stringResource(Res.string.settings_privacy))
            ListRow(
                headline = stringResource(Res.string.settings_delete_data),
                supportingText = stringResource(Res.string.settings_delete_data_what),
                onClick = { onEvent(SettingsHomeUiEvent.DeleteDataClicked) },
                enabled = !state.isDeleting,
            )
            SectionHeader(title = stringResource(Res.string.settings_about))
            ListRow(headline = stringResource(Res.string.settings_version), supportingText = state.appVersion, onClick = { TrialCrash.report() })
            ListRow(headline = stringResource(Res.string.settings_environment), supportingText = state.environment, onClick = { TrialCrash.crash() })
        }
    }
    if (state.languagesOpen) {
        BottomSheet(onDismissRequest = { onEvent(SettingsHomeUiEvent.LanguagesDismissed) }, skipPartiallyExpanded = true) {
            Languages(selected = state.language, onSelect = { onEvent(SettingsHomeUiEvent.LanguageSelected(it)) })
        }
    }
    if (state.confirmDeleteOpen) ConfirmDelete(onEvent)
}

@Composable
private fun ConfirmDelete(onEvent: (SettingsHomeUiEvent) -> Unit) {
    ConfirmDialog(
        title = stringResource(Res.string.settings_delete_data_title),
        text = stringResource(Res.string.settings_delete_data_text),
        confirmText = stringResource(Res.string.settings_delete_data_confirm),
        dismissText = stringResource(Res.string.settings_delete_data_cancel),
        destructive = true,
        onConfirm = { onEvent(SettingsHomeUiEvent.DeleteDataConfirmed) },
        onDismiss = { onEvent(SettingsHomeUiEvent.DeleteDataDismissed) },
    )
}

/** The phone's language, then every language the app ships: a new one shows up by itself (`AppLanguage`). */
@Composable
private fun Languages(selected: AppLanguage?, onSelect: (AppLanguage?) -> Unit) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(start = Spacing.L, end = Spacing.L, bottom = Spacing.L)) {
        SectionHeader(title = stringResource(Res.string.settings_language))
        (listOf(null) + AppLanguage.entries).forEach { language ->
            LabeledRadioButton(
                label = languageName(language),
                onClick = { onSelect(language) },
                modifier = Modifier.fillMaxWidth(),
                selected = language == selected,
            )
        }
    }
}

/** A language in itself, so a user who can't read the current one finds their own. */
@Composable
private fun languageName(language: AppLanguage?): String = language?.ownName ?: stringResource(Res.string.settings_language_follow_phone)

private val ThemePreference.label: StringResource
    get() = when (this) {
        ThemePreference.SYSTEM -> Res.string.settings_theme_system
        ThemePreference.LIGHT -> Res.string.settings_theme_light
        ThemePreference.DARK -> Res.string.settings_theme_dark
    }

@PreviewFontScale
@PreviewLightDark
@PreviewRtl
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun SettingsHomeScreenPreview() {
    SettingsHomeScreen(
        SettingsHomeUiState(
            themePreference = ThemePreference.DARK,
            canUseDynamicColor = true,
            language = AppLanguage.INDONESIAN,
            appVersion = "1.4.0",
            environment = "qa",
        ),
        onEvent = {},
    )
}

@PreviewFontScale
@PreviewLightDark
@PreviewRtl
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun LanguagesPreview() {
    Languages(selected = null, onSelect = {})
}