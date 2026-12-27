package com.yandey.kmplate.feature.settings.presentation.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.common.locale.AppLanguage
import com.yandey.kmplate.core.designsystem.component.TopBarDefaults
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.testing.ui.checkInEveryUserSetting
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import com.yandey.kmplate.feature.settings.domain.model.ThemePreference
import com.yandey.kmplate.feature.settings.presentation.generated.resources.Res
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_delete_data
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_delete_data_cancel
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_delete_data_confirm
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_dynamic_color
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_language_follow_phone
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_theme_dark
import io.kotest.matchers.shouldBe
import org.jetbrains.compose.resources.getString
import kotlin.test.Test

/** On a device and the iOS simulator (`*UiTest` never runs on the host JVM). */
@OptIn(ExperimentalTestApi::class)
class SettingsHomeUiTest {
    @Test
    fun everyState_worksWithTheUsersSettings() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        checkInEveryUserSetting {
            sample("Settings home") { SettingsHomeScreenPreview() }
            sample("Languages") { LanguagesPreview() }
        }
    }

    @Test
    fun theSettingsAndAppInfo_areShown_andEveryControlSendsItsEvent() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<SettingsHomeUiEvent>()
        val state = SettingsHomeUiState(themePreference = ThemePreference.SYSTEM, dynamicColor = true, canUseDynamicColor = true, appVersion = "2.0.1", environment = "qa")
        setContent { AppTheme(dynamicColor = false) { SettingsHomeScreen(state, onEvent = { events += it }) } }

        onNodeWithText("2.0.1").performScrollTo().assertIsDisplayed()
        onNodeWithText("qa").performScrollTo().assertIsDisplayed()
        onNodeWithText(getString(Res.string.settings_theme_dark)).performScrollTo().performClick()
        onNodeWithText(getString(Res.string.settings_dynamic_color)).performClick()
        onNodeWithContentDescription(getString(TopBarDefaults.backContentDescription)).performClick()

        events shouldBe listOf(
            SettingsHomeUiEvent.ThemeSelected(ThemePreference.DARK),
            SettingsHomeUiEvent.DynamicColorChanged(false),
            SettingsHomeUiEvent.Back,
        )
    }

    @Test
    fun theLanguageRow_opensTheList_whichNamesEachLanguageInItself() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<SettingsHomeUiEvent>()
        var state by mutableStateOf(SettingsHomeUiState(language = AppLanguage.INDONESIAN))
        setContent { AppTheme(dynamicColor = false) { SettingsHomeScreen(state, onEvent = { events += it }) } }

        onNodeWithText("Bahasa Indonesia").performClick()
        state = state.copy(languagesOpen = true)

        onNode(hasText("Bahasa Indonesia") and isSelectable()).assertIsSelected()
        onNode(hasText("English") and isSelectable()).assertIsNotSelected().performClick()
        onNode(hasText(getString(Res.string.settings_language_follow_phone)) and isSelectable()).performClick()

        events shouldBe listOf(SettingsHomeUiEvent.LanguageClicked, SettingsHomeUiEvent.LanguageSelected(AppLanguage.ENGLISH), SettingsHomeUiEvent.LanguageSelected(null))
    }

    @Test
    fun deletingTheData_isConfirmedInADialog() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<SettingsHomeUiEvent>()
        var state by mutableStateOf(SettingsHomeUiState())
        setContent { AppTheme(dynamicColor = false) { SettingsHomeScreen(state, onEvent = { events += it }) } }

        onNodeWithText(getString(Res.string.settings_delete_data)).performScrollTo().performClick()
        state = state.copy(confirmDeleteOpen = true)
        onNodeWithText(getString(Res.string.settings_delete_data_cancel)).performClick()
        onNodeWithText(getString(Res.string.settings_delete_data_confirm)).performClick()

        events shouldBe listOf(SettingsHomeUiEvent.DeleteDataClicked, SettingsHomeUiEvent.DeleteDataDismissed, SettingsHomeUiEvent.DeleteDataConfirmed)
    }

    @Test
    fun withoutWallpaperColors_theirSwitchIsNotShown() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent { AppTheme(dynamicColor = false) { SettingsHomeScreen(SettingsHomeUiState(canUseDynamicColor = false), onEvent = {}) } }

        onNodeWithText(getString(Res.string.settings_theme_dark)).assertIsDisplayed()
        onNodeWithText(getString(Res.string.settings_dynamic_color)).assertDoesNotExist()
    }
}