package com.yandey.kmplate.core.designsystem.catalog

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds

/** What the read-only catalog components show and tell screen readers, on a device and the iOS simulator. */
@OptIn(ExperimentalTestApi::class)
class CatalogDisplayUiTest {
    @Test
    fun avatarGroup_readsAsOneGroupOfPeople() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent { AppTheme(dynamicColor = false) { AvatarGroup(avatars = List(6) { AvatarData("P$it") }, maxVisible = 4) } }

        onNodeWithContentDescription("6 people").assertIsDisplayed()
    }

    @Test
    fun countdown_readsTheWholeTimeAtOnce() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent { AppTheme(dynamicColor = false) { Countdown(remaining = 93_784.seconds) } }

        onNodeWithContentDescription("1 days 2 hours 3 min 4 sec").assertIsDisplayed()
    }

    @Test
    fun receiptSummary_totalsWhatIsShown() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent {
            AppTheme(dynamicColor = false) {
                // Tax is switched on without an amount: no tax row.
                ReceiptSummary(lines = listOf(ReceiptLine("Hike", 9_600), ReceiptLine("Gear", 2_450)), showDiscount = true, discount = 1_000, showTax = true)
            }
        }

        onNodeWithText("$110.50").assertIsDisplayed()
        onNodeWithText("-$10.00").assertIsDisplayed()
        onNodeWithText("Tax").assertDoesNotExist()
    }

    @Test
    fun statCardAndUsageBar_showTheirNumbers() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent {
            AppTheme(dynamicColor = false) {
                Column {
                    StatCard(label = "Balance", value = 482_000, format = StatFormat.Money, deltaPercent = 12.4f)
                    UsageBar(segments = listOf(UsageSegment("Photos", 0.38f, Color.Red), UsageSegment("Videos", 0.22f, Color.Blue)))
                }
            }
        }

        onNodeWithText("$4,820.00").assertIsDisplayed()
        onNodeWithText("+12.4%").assertIsDisplayed()
        onNodeWithContentDescription("Photos 38%, Videos 22%").assertIsDisplayed()
    }

    @Test
    fun chatBubble_showsTheStatus_onlyOnSentMessages() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent {
            AppTheme(dynamicColor = false) {
                Column {
                    ChatBubble(text = "See you there", status = MessageStatus.Read)
                    ChatBubble(text = "Great", sender = MessageSender.Other, status = MessageStatus.Read)
                }
            }
        }

        onAllNodesWithContentDescription("Read", useUnmergedTree = true).assertCountEquals(1)
        onNodeWithText("See you there").assertIsDisplayed()
    }
}