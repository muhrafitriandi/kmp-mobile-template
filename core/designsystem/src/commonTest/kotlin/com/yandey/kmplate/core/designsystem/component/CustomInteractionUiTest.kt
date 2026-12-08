package com.yandey.kmplate.core.designsystem.component

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.shouldBe
import kotlin.test.Test

/** Interactive 8d components on a device and the iOS simulator (`*UiTest` never runs on the host JVM). Labels are test data. */
@OptIn(ExperimentalTestApi::class)
class CustomInteractionUiTest {
    @Test
    fun quantityStepper_stepsUp_andDisablesPlusAtTheMax() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var value by mutableIntStateOf(9)
        setContent { AppTheme(dynamicColor = false) { QuantityStepper(value = value, onValueChange = { value = it }, max = 10) } }

        onNodeWithContentDescription("Increase by 1").performClick()

        value shouldBe 10
        onNodeWithText("10").assertIsDisplayed()
        onNodeWithContentDescription("Increase by 1").assertIsNotEnabled()
        onNodeWithContentDescription("Decrease by 1").assertIsEnabled()
    }

    @Test
    fun expandableSection_opensOnTap_andAnnouncesItsState() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var expanded by mutableStateOf(false)
        setContent {
            AppTheme(dynamicColor = false) {
                ExpandableSection(title = "Cancellation policy", expanded = expanded, onExpandedChange = { expanded = it }) { Text("Full refund until 48 h before") }
            }
        }
        onNodeWithText("Full refund until 48 h before").assertDoesNotExist()

        onNodeWithText("Cancellation policy").performClick()

        expanded shouldBe true
        onNodeWithText("Full refund until 48 h before").assertIsDisplayed()
        onNodeWithText("Cancellation policy").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Expanded"))
    }

    @Test
    fun swipeRevealRow_offersItsActions_toScreenReaders() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val clicked = mutableListOf<Int>()
        setContent { AppTheme(dynamicColor = false) { SampleSwipeRow { clicked += it } } }

        onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions)).performCustomAccessibilityActionWithLabel("Archive")

        clicked shouldBe listOf(1)
    }

    @Test
    fun swipeRevealRow_fullSwipe_runsTheFirstAction() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val clicked = mutableListOf<Int>()
        setContent { AppTheme(dynamicColor = false) { SampleSwipeRow { clicked += it } } }

        onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions)).performTouchInput { swipeLeft() }
        waitForIdle()

        clicked shouldBe listOf(0)
    }

    @Test
    fun couponTicket_copyAction_callsBack() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var copies = 0
        setContent { AppTheme(dynamicColor = false) { CouponTicket(title = "Early bird", discount = "20% off", code = "TRIP20", onCopyCode = { copies++ }) } }

        onNodeWithText("Copy").performClick()

        copies shouldBe 1
    }

    @Test
    fun fileAttachment_offersRetryWhenFailed_andRemoveWhenDone() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val calls = mutableListOf<String>()
        var state by mutableStateOf(UploadState.Failed)
        setContent {
            AppTheme(dynamicColor = false) {
                FileAttachment(fileName = "visa.pdf", sizeBytes = 1_024, state = state, onRetry = { calls += "retry" }, onRemove = { calls += "remove" })
            }
        }

        onNodeWithContentDescription("Retry upload").performClick()
        state = UploadState.Done
        onNodeWithContentDescription("Remove").performClick()

        calls shouldBe listOf("retry", "remove")
    }
}

@Composable
private fun SampleSwipeRow(onActionClick: (Int) -> Unit) {
    SwipeRevealRow(
        actions = listOf(SwipeAction("Delete", AppIcons.Delete, Color.Red), SwipeAction("Archive", AppIcons.Inventory2, Color.Blue)),
        onActionClick = onActionClick,
    ) { ListRow(headline = "Flight to Lisbon") }
}