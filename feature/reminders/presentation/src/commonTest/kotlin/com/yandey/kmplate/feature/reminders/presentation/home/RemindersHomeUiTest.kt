package com.yandey.kmplate.feature.reminders.presentation.home

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.testing.platform.FakePickedFiles
import com.yandey.kmplate.core.testing.ui.checkInEveryUserSetting
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.Res
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_hour
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_picture_change
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_picture_remove
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_remind_me
import io.kotest.matchers.shouldBe
import org.jetbrains.compose.resources.getString
import kotlin.test.Test

/** On a device and the iOS simulator (`*UiTest` never runs on the host JVM). */
@OptIn(ExperimentalTestApi::class)
class RemindersHomeUiTest {
    @Test
    fun theScreen_worksWithTheUsersSettings() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        checkInEveryUserSetting { sample("Reminders") { RemindersHomePreview() } }
    }

    @Test
    fun aReminder_needsAText() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<RemindersHomeUiEvent>()
        setContent { AppTheme(dynamicColor = false) { RemindersHomeScreen(RemindersHomeUiState(), onEvent = { events += it }) } }

        onNodeWithText(getString(Res.string.reminders_remind_me)).assertIsNotEnabled()
        onNodeWithText(getString(Res.string.reminders_hour)).performClick()

        events shouldBe listOf(RemindersHomeUiEvent.DelayPicked(ReminderDelay.HOUR))
    }

    @Test
    fun aPicture_canBeReplaced_orRemoved() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<RemindersHomeUiEvent>()
        setContent { AppTheme(dynamicColor = false) { RemindersHomeScreen(RemindersHomeUiState(picture = FakePickedFiles.photo()), onEvent = { events += it }) } }

        onNodeWithText(getString(Res.string.reminders_picture_change)).performClick()
        onNodeWithContentDescription(getString(Res.string.reminders_picture_remove)).performClick()

        events shouldBe listOf(RemindersHomeUiEvent.PickPicture, RemindersHomeUiEvent.RemovePicture)
    }
}