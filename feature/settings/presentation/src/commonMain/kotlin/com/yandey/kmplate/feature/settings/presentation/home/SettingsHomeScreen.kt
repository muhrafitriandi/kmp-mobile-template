package com.yandey.kmplate.feature.settings.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.designsystem.component.LabeledSwitch
import com.yandey.kmplate.core.designsystem.component.ListRow
import com.yandey.kmplate.core.designsystem.component.MessageBar
import com.yandey.kmplate.core.designsystem.component.SectionHeader
import com.yandey.kmplate.core.designsystem.component.SegmentedControl
import com.yandey.kmplate.core.designsystem.component.TopBar
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.preview.PreviewRtl
import com.yandey.kmplate.core.designsystem.theme.Spacing
import com.yandey.kmplate.feature.settings.domain.model.ThemePreference
import com.yandey.kmplate.feature.settings.presentation.generated.resources.Res
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_about
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_appearance
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_dynamic_color
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_environment
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_home_back
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_home_title
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_theme_dark
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_theme_light
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_theme_system
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_version
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SettingsHomeScreen(
    state: SettingsHomeUiState,
    onEvent: (SettingsHomeUiEvent) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Scaffold(
        topBar = {
            TopBar(
                title = stringResource(Res.string.settings_home_title),
                navigationIcon = AppIcons.ArrowBack,
                onNavigationClick = { onEvent(SettingsHomeUiEvent.Back) },
                navigationContentDescription = stringResource(Res.string.settings_home_back),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) { MessageBar(message = it.visuals.message) } },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(Spacing.L),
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
            LabeledSwitch(
                label = stringResource(Res.string.settings_dynamic_color),
                checked = state.dynamicColor,
                onCheckedChange = { onEvent(SettingsHomeUiEvent.DynamicColorChanged(it)) },
                modifier = Modifier.fillMaxWidth(),
            )
            SectionHeader(title = stringResource(Res.string.settings_about))
            ListRow(headline = stringResource(Res.string.settings_version), supportingText = state.appVersion)
            ListRow(headline = stringResource(Res.string.settings_environment), supportingText = state.environment)
        }
    }
}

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
private fun SettingsHomeScreenPreview() {
    SettingsHomeScreen(
        SettingsHomeUiState(themePreference = ThemePreference.DARK, appVersion = "1.4.0", environment = "qa"),
        onEvent = {},
    )
}