package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.shouldBe
import kotlin.test.Test

/**
 * Communication behavior on a device and the iOS simulator (`*UiTest` never runs on the host JVM). Labels are test
 * data, not app strings. The loading indicators animate forever, so those tests pause the clock: Compose would never be idle.
 */
@OptIn(ExperimentalTestApi::class)
class CommunicationUiTest {
    @Test
    fun messageBar_actionAndDismiss_callBack() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val calls = mutableListOf<String>()
        setContent {
            AppTheme(dynamicColor = false) {
                MessageBar(message = "Trip deleted", actionLabel = "Undo", onActionClick = { calls += "action" }, withDismissAction = true, onDismiss = { calls += "dismiss" })
            }
        }

        onNodeWithText("Undo").performClick()
        onNodeWithContentDescription("Dismiss").performClick()

        calls shouldBe listOf("action", "dismiss")
    }

    @Test
    fun blockingLoadingOverlay_swallowsTaps_andAnnouncesLoading() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        mainClock.autoAdvance = false
        var clicks = 0
        setContent {
            AppTheme(dynamicColor = false) {
                Box {
                    PillButton(text = "Pay", onClick = { clicks++ })
                    LoadingOverlay()
                }
            }
        }

        onNodeWithText("Pay").performClick()

        clicks shouldBe 0
        onNodeWithContentDescription("Loading").assertIsDisplayed().assert(!hasClickAction())
    }

    @Test
    fun inlineLoadingOverlay_letsTapsThrough() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        mainClock.autoAdvance = false
        var clicks = 0
        setContent {
            AppTheme(dynamicColor = false) {
                Box {
                    PillButton(text = "Pay", onClick = { clicks++ })
                    LoadingOverlay(mode = LoadingMode.Inline, message = "Saving")
                }
            }
        }

        onNodeWithText("Pay").performClick()

        clicks shouldBe 1
        onNodeWithContentDescription("Saving").assertIsDisplayed()
    }

    @Test
    fun hiddenLoadingOverlay_drawsNothing() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        mainClock.autoAdvance = false
        setContent { AppTheme(dynamicColor = false) { LoadingOverlay(visible = false) } }

        onNodeWithContentDescription("Loading").assertDoesNotExist()
    }

    @Test
    fun countBadge_capsAt999() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent { AppTheme(dynamicColor = false) { BadgedBox(badge = { CountBadge(count = 1200) }) { Icon(AppIcons.Notifications, contentDescription = null) } } }

        onNodeWithText("999+").assertIsDisplayed()
    }

    @Test
    fun inlineBanner_actionsAndDismiss_callBack() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val calls = mutableListOf<String>()
        setContent {
            AppTheme(dynamicColor = false) {
                InlineBanner(
                    message = "You're offline",
                    tone = StatusTone.Warning,
                    primaryActionLabel = "Retry",
                    onPrimaryActionClick = { calls += "primary" },
                    secondaryActionLabel = "Details",
                    onSecondaryActionClick = { calls += "secondary" },
                    dismissible = true,
                    onDismiss = { calls += "dismiss" },
                )
            }
        }

        onNodeWithText("Retry").performClick()
        onNodeWithText("Details").performClick()
        onNodeWithContentDescription("Dismiss").performClick()

        calls shouldBe listOf("primary", "secondary", "dismiss")
    }
}