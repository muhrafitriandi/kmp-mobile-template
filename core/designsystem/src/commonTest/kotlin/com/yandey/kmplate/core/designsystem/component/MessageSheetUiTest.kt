package com.yandey.kmplate.core.designsystem.component

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.shouldBe
import kotlin.test.Test

/** Labels are test data, not app strings. */
@OptIn(ExperimentalTestApi::class)
class MessageSheetUiTest {
    private val calls = mutableListOf<String>()

    private fun ComposeUiTest.showSheet(
        primary: SheetAction = SheetAction("Try again"),
        secondary: SheetAction? = SheetAction("Not now", style = ButtonStyle.Text),
        layout: SheetActionLayout = SheetActionLayout.Stacked,
        description: String? = "Our servers are busy.",
        extra: (@Composable () -> Unit)? = null,
    ) {
        setContent {
            AppTheme(dynamicColor = false) {
                MessageSheet(
                    title = "We couldn't load your trips",
                    primaryAction = primary,
                    onPrimaryClick = { calls += "primary" },
                    onDismissRequest = { calls += "dismiss" },
                    description = description,
                    icon = AppIcons.Inbox,
                    secondaryAction = secondary,
                    onSecondaryClick = { calls += "secondary" },
                    actionLayout = layout,
                    content = extra?.let { { it() } },
                )
            }
        }
        waitForIdle()
    }

    @Test
    fun theTitleIsAHeading_andTheTextAndExtraContentShow() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        showSheet(extra = { Text("Code 503") })

        onNode(isHeading()).assertIsDisplayed()
        onNodeWithText("Our servers are busy.").assertIsDisplayed()
        onNodeWithText("Code 503").assertIsDisplayed()
    }

    @Test
    fun eachButton_callsBack_andLeavesClosingToTheCaller() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        showSheet()

        onNodeWithText("Not now").performClick()
        onNodeWithText("Try again").performClick()

        calls shouldBe listOf("secondary", "primary")
        onNodeWithText("Try again").assertIsDisplayed()
    }

    @Test
    fun aLoadingOrDisabledButton_ignoresTaps() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        showSheet(primary = SheetAction("Saving", loading = true), secondary = SheetAction("Later", enabled = false))

        onNodeWithText("Saving").assertIsNotEnabled().performClick()
        onNodeWithText("Later").assertIsNotEnabled().performClick()

        calls shouldBe emptyList()
    }

    @Test
    fun sideBySideButtons_shareARow_withThePrimaryLast() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        showSheet(layout = SheetActionLayout.SideBySide)

        val primary = onNodeWithText("Try again").getUnclippedBoundsInRoot()
        val secondary = onNodeWithText("Not now").getUnclippedBoundsInRoot()
        (secondary.right <= primary.left) shouldBe true
        (secondary.top == primary.top) shouldBe true
    }

    @Test
    fun aLongText_scrolls_andTheButtonsStayOnScreen() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        showSheet(description = "Our servers are busy. ".repeat(200))

        onNodeWithText("Try again").assertIsDisplayed().assertIsEnabled()
        onNodeWithText("Not now").assertIsDisplayed()
    }
}