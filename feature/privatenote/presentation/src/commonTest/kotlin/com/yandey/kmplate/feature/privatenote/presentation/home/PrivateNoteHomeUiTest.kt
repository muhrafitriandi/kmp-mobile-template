package com.yandey.kmplate.feature.privatenote.presentation.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.testing.ui.checkInEveryUserSetting
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import com.yandey.kmplate.feature.privatenote.presentation.generated.resources.Res
import com.yandey.kmplate.feature.privatenote.presentation.generated.resources.privatenote_no_biometrics
import com.yandey.kmplate.feature.privatenote.presentation.generated.resources.privatenote_no_lock
import com.yandey.kmplate.feature.privatenote.presentation.generated.resources.privatenote_note
import com.yandey.kmplate.feature.privatenote.presentation.generated.resources.privatenote_open
import com.yandey.kmplate.feature.privatenote.presentation.generated.resources.privatenote_settings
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
            sample("Needs a screen lock") { PrivateNoteHomeNeedsScreenLockPreview() }
            sample("Needs a fingerprint or face") { PrivateNoteHomeNeedsBiometricsPreview() }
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
    fun whenThePhoneMissesSomething_theButtonLeadsToTheSettings() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<PrivateNoteHomeUiEvent>()
        var access by mutableStateOf(NoteAccess.NEEDS_SCREEN_LOCK)
        setContent { AppTheme(dynamicColor = false) { PrivateNoteHomeScreen(PrivateNoteHomeUiState(access), onEvent = { events += it }) } }

        onNodeWithText(getString(Res.string.privatenote_no_lock)).assertIsDisplayed()
        onNodeWithText(getString(Res.string.privatenote_settings)).performClick()
        access = NoteAccess.NEEDS_BIOMETRICS
        onNodeWithText(getString(Res.string.privatenote_no_biometrics)).assertIsDisplayed()
        onNodeWithText(getString(Res.string.privatenote_settings)).performClick()

        events shouldBe listOf(PrivateNoteHomeUiEvent.SettingsClicked, PrivateNoteHomeUiEvent.SettingsClicked)
    }

    @Test
    fun anOpenNote_canBeRead() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent { AppTheme(dynamicColor = false) { PrivateNoteHomeScreen(PrivateNoteHomeUiState(NoteAccess.OPEN), onEvent = {}) } }

        onNodeWithText(getString(Res.string.privatenote_note)).assertIsDisplayed()
    }
}