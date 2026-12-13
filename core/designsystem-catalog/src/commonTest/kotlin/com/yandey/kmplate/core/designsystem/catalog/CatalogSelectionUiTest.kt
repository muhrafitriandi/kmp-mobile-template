package com.yandey.kmplate.core.designsystem.catalog

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDate
import kotlin.test.Test

/** Catalog selection components on a device and the iOS simulator (`*UiTest` never runs on the host JVM). Labels are test data, not app strings. */
@OptIn(ExperimentalTestApi::class)
class CatalogSelectionUiTest {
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