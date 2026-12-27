package com.yandey.kmplate.feature.privatenote.presentation.home

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.testing.ui.checkInEveryUserSetting
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import com.yandey.kmplate.feature.privatenote.presentation.generated.resources.Res
import com.yandey.kmplate.feature.privatenote.presentation.generated.resources.privatenote_note
import com.yandey.kmplate.feature.privatenote.presentation.generated.resources.privatenote_open
import io.kotest.matchers.shouldBe
import org.jetbrains.compose.resources.getString
import kotlin.test.Test

/** On a device and the iOS simulator (`*UiTest` never runs on the host JVM). */
@OptIn(ExperimentalTestApi::class)
class PrivateNoteHomeUiTest {
    @Test
    fun theScreen_worksWithTheUsersSettings() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        checkInEveryUserSetting {
            sample("Closed") { PrivateNoteHomeClosedPreview() }
            sample("Open") { PrivateNoteHomeOpenPreview() }
        }
    }

    @Test
    fun aClosedNote_isNotOnTheScreen() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<PrivateNoteHomeUiEvent>()
        setContent { AppTheme(dynamicColor = false) { PrivateNoteHomeScreen(PrivateNoteHomeUiState(), onEvent = { events += it }) } }

        onNodeWithText(getString(Res.string.privatenote_note)).assertDoesNotExist()
        onNodeWithText(getString(Res.string.privatenote_open)).performClick()

        events shouldBe listOf(PrivateNoteHomeUiEvent.OpenClicked)
    }

    @Test
    fun anOpenNote_canBeRead() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent { AppTheme(dynamicColor = false) { PrivateNoteHomeScreen(PrivateNoteHomeUiState(isOpen = true), onEvent = {}) } }

        onNodeWithText(getString(Res.string.privatenote_note)).assertIsDisplayed()
    }
}