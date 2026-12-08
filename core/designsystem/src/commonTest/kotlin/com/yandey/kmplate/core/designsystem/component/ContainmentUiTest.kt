package com.yandey.kmplate.core.designsystem.component

import androidx.compose.material3.Text
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.shouldBe
import kotlin.test.Test

/** Containment behavior on a device and the iOS simulator (`*UiTest` never runs on the host JVM). Labels are test data, not app strings. */
@OptIn(ExperimentalTestApi::class)
class ContainmentUiTest {
    @Test
    fun contentCard_click_callsOnClick() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var clicks = 0
        setContent { AppTheme(dynamicColor = false) { ContentCard(title = "Glacier hike", onClick = { clicks++ }) } }

        onNodeWithText("Glacier hike").performClick()

        clicks shouldBe 1
    }

    @Test
    fun disabledContentCard_ignoresClicks() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var clicks = 0
        setContent { AppTheme(dynamicColor = false) { ContentCard(title = "Sold out", onClick = { clicks++ }, enabled = false) } }

        onNodeWithText("Sold out").assertIsNotEnabled().performClick()

        clicks shouldBe 0
    }

    @Test
    fun listRow_click_callsOnClick() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var clicks = 0
        setContent { AppTheme(dynamicColor = false) { ListRow(headline = "Wi-Fi", supportingText = "Connected", onClick = { clicks++ }) } }

        onNodeWithText("Connected").performClick()

        clicks shouldBe 1
    }

    @Test
    fun confirmDialog_runsConfirmAndDismiss() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val calls = mutableListOf<String>()
        setContent {
            AppTheme(dynamicColor = false) {
                ConfirmDialog(title = "Discard draft?", confirmText = "Discard", dismissText = "Keep", onConfirm = { calls += "confirm" }, onDismiss = { calls += "dismiss" })
            }
        }

        onNodeWithText("Discard draft?").assertIsDisplayed()
        onNodeWithText("Keep").performClick()
        onNodeWithText("Discard").performClick()

        calls shouldBe listOf("dismiss", "confirm")
    }

    @Test
    fun bottomSheet_showsItsContent() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent { AppTheme(dynamicColor = false) { BottomSheet(onDismissRequest = {}) { Text("Share trip") } } }

        onNodeWithText("Share trip").assertIsDisplayed()
    }

    @Test
    fun sectionHeader_isAHeading_andItsActionCallsBack() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var clicks = 0
        setContent { AppTheme(dynamicColor = false) { SectionHeader(title = "Upcoming trips", actionLabel = "See all", onActionClick = { clicks++ }) } }

        onNode(isHeading()).assertIsDisplayed()
        onNodeWithText("See all").performClick()

        clicks shouldBe 1
    }

    @Test
    fun emptyState_actionsCallBack() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val calls = mutableListOf<String>()
        setContent {
            AppTheme(dynamicColor = false) {
                EmptyState(
                    title = "No trips yet",
                    primaryActionLabel = "Plan a trip",
                    onPrimaryActionClick = { calls += "primary" },
                    secondaryActionLabel = "Import",
                    onSecondaryActionClick = { calls += "secondary" },
                )
            }
        }

        onNodeWithText("Plan a trip").performClick()
        onNodeWithText("Import").performClick()

        calls shouldBe listOf("primary", "secondary")
    }
}