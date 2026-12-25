package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlin.test.Test

/** Button behavior on a device and the iOS simulator (`*UiTest` never runs on the host JVM). Labels are test data, not app strings. */
@OptIn(ExperimentalTestApi::class)
class ButtonsUiTest {
    @Test
    fun pillButton_click_callsOnClick() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var clicks = 0
        setContent { AppTheme(dynamicColor = false) { PillButton(text = "Save", onClick = { clicks++ }) } }

        onNodeWithText("Save").performClick()

        clicks shouldBe 1
    }

    @Test
    fun toggleButton_exposesItsCheckedState_andFlipsOnClick() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent {
            var checked by remember { mutableStateOf(false) }
            AppTheme(dynamicColor = false) { BoxButton(text = "Follow", onClick = { checked = !checked }, checked = checked) }
        }

        onNodeWithText("Follow").assertIsOff().performClick()
        waitForIdle()

        onNodeWithText("Follow").assertIsOn()
    }

    @Test
    fun disabledButton_ignoresClicks() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var clicks = 0
        setContent { AppTheme(dynamicColor = false) { PillButton(text = "Pay", onClick = { clicks++ }, enabled = false) } }

        onNodeWithText("Pay").assertIsNotEnabled().performClick()

        clicks shouldBe 0
    }

    @Test
    fun iconButton_isFoundByItsContentDescription() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var clicks = 0
        setContent {
            AppTheme(dynamicColor = false) { CircleIconButton(icon = AppIcons.Favorite, contentDescription = "Like", onClick = { clicks++ }, checked = false) }
        }

        onNodeWithContentDescription("Like").assertIsOff().performClick()

        clicks shouldBe 1
    }

    @Test
    fun segmentedControl_single_reportsOnlyTheTappedOption() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var selection = setOf(0)
        setContent {
            AppTheme(dynamicColor = false) { SegmentedControl(options = listOf("Day", "Week", "Month"), selected = setOf(0), onSelectionChange = { selection = it }) }
        }

        onNodeWithText("Month").performClick()

        selection shouldBe setOf(2)
    }

    @Test
    fun segmentedControl_multi_addsAndRemovesTheTappedOption() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val changes = mutableListOf<Set<Int>>()
        setContent {
            AppTheme(dynamicColor = false) {
                SegmentedControl(options = listOf("A", "B"), selected = setOf(0), onSelectionChange = { changes += it }, selection = SegmentedSelection.Multi)
            }
        }

        onNodeWithText("B").performClick()
        onNodeWithText("A").performClick()

        changes shouldBe listOf(setOf(0, 1), emptySet())
    }

    @Test
    fun floatingButton_collapsesToItsIcon_andKeepsItsName() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var expanded by mutableStateOf(true)
        setContent {
            AppTheme(dynamicColor = false) { FloatingButton(icon = AppIcons.Edit, contentDescription = null, onClick = {}, text = "Compose", expanded = expanded) }
        }
        // M3 clears the label's own semantics, so the collapse shows as width; the name comes from the text.
        val fab = onNodeWithContentDescription("Compose")
        val expandedWidth = fab.assertIsDisplayed().getUnclippedBoundsInRoot().width

        expanded = false
        mainClock.advanceTimeBy(ANIMATION_MILLIS)

        fab.assertIsDisplayed().getUnclippedBoundsInRoot().width shouldBeLessThan expandedWidth
    }

    @Test
    fun pillButton_wrapsALabelThatDoesntFit_andKeepsItsTrailingIcon() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent {
            AppTheme(dynamicColor = false) {
                Column {
                    PillButton(text = "Go", onClick = {}, trailingIcon = AppIcons.Add)
                    PillButton(text = "Continue with email", onClick = {}, Modifier.width(180.dp).testTag("long"), trailingIcon = AppIcons.Add)
                }
            }
        }
        val label = onNodeWithText("Continue with email", useUnmergedTree = true).getUnclippedBoundsInRoot()

        onNodeWithText("Go", useUnmergedTree = true).getUnclippedBoundsInRoot().height shouldBeLessThan label.height
        // 24 dp of padding, the icon and the space before it stay beside the label.
        label.right shouldBeLessThan onNodeWithTag("long").getUnclippedBoundsInRoot().right - 24.dp
    }

    private companion object {
        const val ANIMATION_MILLIS = 2_000L
    }
}