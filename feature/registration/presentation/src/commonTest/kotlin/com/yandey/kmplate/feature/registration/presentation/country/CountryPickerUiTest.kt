package com.yandey.kmplate.feature.registration.presentation.country

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.testing.ui.checkInEveryUserSetting
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.shouldBe
import kotlin.test.Test

/** On a device and the iOS simulator (`*UiTest` never runs on the host JVM). */
@OptIn(ExperimentalTestApi::class)
class CountryPickerUiTest {
    @Test
    fun everyState_worksWithTheUsersSettings() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        checkInEveryUserSetting {
            sample("Country picker") { CountryPickerPreview() }
        }
    }

    @Test
    fun theCurrentChoice_isSelected_andATapPicksAnother() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val picked = mutableListOf<String?>()
        setContent { AppTheme(dynamicColor = false) { CountryPickerScreen(selected = "JP", onPick = { picked += it }, onBack = {}) } }

        onNodeWithText("Japan").assertIsSelected()
        onNodeWithText("No country").assertIsNotSelected()
        onNodeWithText("Germany").performClick()
        onNodeWithText("No country").performClick()

        picked shouldBe listOf("DE", null)
    }
}