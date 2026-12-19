package com.yandey.kmplate.feature.settings.presentation.home

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import com.yandey.kmplate.feature.settings.domain.model.ThemePreference
import com.yandey.kmplate.feature.settings.presentation.generated.resources.Res
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_dynamic_color
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_home_back
import com.yandey.kmplate.feature.settings.presentation.generated.resources.settings_theme_dark
import com.yandey.kmplate.feature.settings.presentation.model.AppearanceChoiceUiModel
import io.kotest.matchers.shouldBe
import org.jetbrains.compose.resources.getString
import kotlin.test.Test

/** On a device and the iOS simulator (`*UiTest` never runs on the host JVM). */
@OptIn(ExperimentalTestApi::class)
class SettingsHomeUiTest {
    @Test
    fun theSettingsAndAppInfo_areShown_andEveryControlSendsItsEvent() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<SettingsHomeUiEvent>()
        val state = SettingsHomeUiState(
            appearance = AppearanceChoiceUiModel(themePreference = ThemePreference.SYSTEM, dynamicColor = true),
            appVersion = "2.0.1",
            environment = "qa",
        )
        setContent { AppTheme(dynamicColor = false) { SettingsHomeScreen(state, onEvent = { events += it }) } }

        onNodeWithText("2.0.1").assertIsDisplayed()
        onNodeWithText("qa").assertIsDisplayed()
        onNodeWithText(getString(Res.string.settings_theme_dark)).performClick()
        onNodeWithText(getString(Res.string.settings_dynamic_color)).performClick()
        onNodeWithContentDescription(getString(Res.string.settings_home_back)).performClick()

        events shouldBe listOf(
            SettingsHomeUiEvent.ThemeSelected(ThemePreference.DARK),
            SettingsHomeUiEvent.DynamicColorChanged(false),
            SettingsHomeUiEvent.Back,
        )
    }

    @Test
    fun beforeTheStoreIsRead_theAppearanceControlsAreNotDrawn() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent { AppTheme(dynamicColor = false) { SettingsHomeScreen(SettingsHomeUiState(appVersion = "2.0.1"), onEvent = {}) } }

        onNodeWithText("2.0.1").assertIsDisplayed()
        onNodeWithText(getString(Res.string.settings_dynamic_color)).assertDoesNotExist()
        onNodeWithText(getString(Res.string.settings_theme_dark)).assertDoesNotExist()
    }
}