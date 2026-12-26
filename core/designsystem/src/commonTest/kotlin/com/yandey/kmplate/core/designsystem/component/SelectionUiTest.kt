package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDate
import kotlin.test.Test

/** Selection behavior on a device and the iOS simulator (`*UiTest` never runs on the host JVM). Labels are test data, not app strings. */
@OptIn(ExperimentalTestApi::class)
class SelectionUiTest {
    @Test
    fun labeledCheckbox_wholeRowToggles() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent {
            var state by remember { mutableStateOf(ToggleableState.Off) }
            AppTheme(dynamicColor = false) {
                LabeledCheckbox(label = "Terms", onClick = { state = if (state == ToggleableState.On) ToggleableState.Off else ToggleableState.On }, state = state)
            }
        }

        onNodeWithText("Terms").assertIsOff().performClick()
        waitForIdle()

        onNodeWithText("Terms").assertIsOn()
    }

    @Test
    fun labeledRadioButton_exposesSelection() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var clicks = 0
        setContent { AppTheme(dynamicColor = false) { LabeledRadioButton(label = "Card", onClick = { clicks++ }, selected = true) } }

        onNodeWithText("Card").assertIsSelected().performClick()

        clicks shouldBe 1
    }

    @Test
    fun labeledSwitch_reportsTheNewValue() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var checked = false
        setContent { AppTheme(dynamicColor = false) { LabeledSwitch(label = "Wi-Fi", onCheckedChange = { checked = it }) } }

        onNodeWithText("Wi-Fi").performClick()

        checked shouldBe true
    }

    @Test
    fun disabledSwitch_ignoresTaps() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var changes = 0
        setContent { AppTheme(dynamicColor = false) { LabeledSwitch(label = "Sync", onCheckedChange = { changes++ }, enabled = false) } }

        onNodeWithText("Sync").assertIsNotEnabled().performClick()

        changes shouldBe 0
    }

    @Test
    fun filterChip_exposesItsSelectedState() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var clicks = 0
        setContent { AppTheme(dynamicColor = false) { Chip(text = "Open now", onClick = { clicks++ }, type = ChipType.Filter, selected = true) } }

        onNodeWithText("Open now").assertIsSelected().performClick()

        clicks shouldBe 1
    }

    @Test
    fun popupMenu_itemClick_runsThatItem() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var tapped = ""
        setContent {
            AppTheme(dynamicColor = false) {
                Box { PopupMenu(items = listOf(MenuItem("Edit", onClick = { tapped = "Edit" }), MenuItem("Delete", onClick = { tapped = "Delete" })), onDismissRequest = {}) }
            }
        }

        onNodeWithText("Delete").performClick()

        tapped shouldBe "Delete"
    }

    @Test
    fun calendarStrip_theArrows_selectTheSameDayOfAnotherWeek() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var selected by mutableStateOf(LocalDate(2026, 6, 28))
        setContent { AppTheme(dynamicColor = false) { CalendarStrip(selectedDate = selected, onDateSelected = { selected = it }) } }

        onNodeWithContentDescription("Next week").performClick()
        selected shouldBe LocalDate(2026, 7, 5)
        onNodeWithText("July 2026").assertIsDisplayed()

        onNodeWithContentDescription("Previous week").performClick()
        selected shouldBe LocalDate(2026, 6, 28)
    }

    @Test
    fun calendarStrip_tapReportsThatDay() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var picked: LocalDate? = null
        setContent {
            AppTheme(dynamicColor = false) { CalendarStrip(selectedDate = LocalDate(2026, 6, 18), onDateSelected = { picked = it }, showWeekdayLabels = false) }
        }

        onNodeWithText("20").performClick()

        picked shouldBe LocalDate(2026, 6, 20)
    }

    @Test
    fun calendarStrip_inANarrowWindow_startsAtTheSelectedDay_andScrollsToTheOthers() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent {
            AppTheme(dynamicColor = false) {
                CalendarStrip(selectedDate = LocalDate(2026, 6, 21), onDateSelected = {}, Modifier.requiredWidth(288.dp), showWeekdayLabels = false)
            }
        }
        waitForIdle()

        onNodeWithText("21").assertIsDisplayed().assertWidthIsAtLeast(48.dp)
        onNodeWithText("15").performScrollTo().assertIsDisplayed().assertWidthIsAtLeast(48.dp)
    }

    @Test
    fun colorSwatchPicker_tapReportsTheIndex() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var picked = -1
        setContent {
            AppTheme(dynamicColor = false) {
                ColorSwatchPicker(colors = listOf(Color.Red, Color.Blue), selectedIndex = 0, onColorSelected = { picked = it })
            }
        }

        onNodeWithContentDescription("Color 2").performClick()

        picked shouldBe 1
    }

    @Test
    fun ratingBar_tapPicksAWholeStar() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var rating = 0f
        setContent { AppTheme(dynamicColor = false) { RatingBar(value = rating, onValueChange = { rating = it }, allowHalf = false) } }

        onNodeWithContentDescription("Rate 4 of 5").performClick()

        rating shouldBe 4f
    }
}