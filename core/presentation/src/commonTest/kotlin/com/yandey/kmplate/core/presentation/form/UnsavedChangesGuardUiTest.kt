package com.yandey.kmplate.core.presentation.form

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.shouldBe
import org.jetbrains.compose.resources.getString
import kotlin.test.Test

/** On a device and the iOS simulator (`*UiTest` never runs on the host JVM). */
@OptIn(ExperimentalTestApi::class)
class UnsavedChangesGuardUiTest {
    @Test
    fun systemBack_onAnEditedForm_goesToOnBack_andTheDialogDecides() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        // The platform's back (Android's back, the iOS swipe) arrives through the window's dispatcher, like this input.
        val systemBack = DirectNavigationEventInput()
        val events = mutableListOf<String>()
        var asking by mutableStateOf(false)
        setContent {
            val dispatcher = checkNotNull(LocalNavigationEventDispatcherOwner.current).navigationEventDispatcher
            DisposableEffect(dispatcher) {
                dispatcher.addInput(systemBack)
                onDispose { dispatcher.removeInput(systemBack) }
            }
            AppTheme(dynamicColor = false) {
                UnsavedChangesGuard(
                    edited = true,
                    asking = asking,
                    onBack = {
                        events += "back"
                        asking = true
                    },
                    onDiscard = { events += "discard" },
                    onKeepEditing = {
                        events += "keep"
                        asking = false
                    },
                )
            }
        }

        runOnIdle { systemBack.backCompleted() }
        onNodeWithText(getString(UnsavedChangesGuardDefaults.keepEditingText)).assertIsDisplayed().performClick()
        runOnIdle { systemBack.backCompleted() }
        onNodeWithText(getString(UnsavedChangesGuardDefaults.discardText)).performClick()

        events shouldBe listOf("back", "keep", "back", "discard")
    }
}