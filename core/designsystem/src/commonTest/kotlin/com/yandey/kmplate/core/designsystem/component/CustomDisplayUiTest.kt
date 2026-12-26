package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import com.yandey.kmplate.core.designsystem.layout.Skeleton
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.comparables.shouldBeLessThan
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds

/**
 * What the read-only 8d components show and tell screen readers, on a device and the iOS simulator. Shimmer animates
 * forever, so that test pauses the clock: Compose would never be idle.
 */
@OptIn(ExperimentalTestApi::class)
class CustomDisplayUiTest {
    @Test
    fun avatar_showsInitials_andAnnouncesPresence() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent { AppTheme(dynamicColor = false) { Avatar(initials = "al", status = PresenceStatus.Online) } }

        onNodeWithText("AL").assertIsDisplayed()
        onNode(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Online")).assertExists()
    }

    @Test
    fun avatarGroup_readsAsOneGroupOfPeople() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent { AppTheme(dynamicColor = false) { AvatarGroup(avatars = List(6) { AvatarData("P$it") }, maxVisible = 4) } }

        onNodeWithContentDescription("6 people").assertIsDisplayed()
    }

    @Test
    fun stepIndicator_announcesEachStepsState() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent { AppTheme(dynamicColor = false) { StepIndicator(steps = listOf(StepItem("Cart"), StepItem("Payment"), StepItem("Review")), currentStep = 1) } }

        onNodeWithText("Cart").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Completed"))
        onNodeWithText("Payment").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Current step"))
        onNodeWithText("Review").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Not started"))
    }

    @Test
    fun aChatBubble_leavesRoomAtTheOtherSide_andFitsAShortText() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent {
            AppTheme(dynamicColor = false) {
                Column(Modifier.width(300.dp)) {
                    ChatBubble(text = "A long answer. ".repeat(20).trim(), sender = MessageSender.Other, replyTo = "7?")
                    ChatBubble(text = "OK", sender = MessageSender.Other)
                }
            }
        }

        onNodeWithText("A long answer.", substring = true).getUnclippedBoundsInRoot().right shouldBeLessThan 235.dp
        onNodeWithText("OK").getUnclippedBoundsInRoot().width shouldBeLessThan 60.dp
    }

    @Test
    fun countdown_readsTheWholeTimeAtOnce() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent { AppTheme(dynamicColor = false) { Countdown(remaining = 93_784.seconds) } }

        onNodeWithContentDescription("1 days 2 hours 3 min 4 sec").assertIsDisplayed()
    }

    @Test
    fun shimmerAndSkeleton_announceLoadingOnce_each() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        mainClock.autoAdvance = false
        setContent {
            AppTheme(dynamicColor = false) {
                Column {
                    Shimmer(shape = ShimmerShape.TextLines)
                    Skeleton { shimmer -> repeat(3) { ListRow(headline = "Placeholder row", supportingText = "Placeholder text", shimmer = shimmer) } }
                }
            }
        }

        onAllNodesWithContentDescription("Loading").assertCountEquals(2)
        onNodeWithText("Placeholder row").assertDoesNotExist()
    }

    @Test
    fun aPlaceholder_hidesItsContentFromScreenReaders_andANullShimmer_showsIt() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        mainClock.autoAdvance = false
        setContent {
            AppTheme(dynamicColor = false) {
                val shimmer = rememberShimmer()
                Column {
                    Text("Placeholder title", Modifier.shimmer(shimmer))
                    Text("Real title", Modifier.shimmer(null))
                }
            }
        }

        onNodeWithText("Placeholder title").assertDoesNotExist()
        onNodeWithText("Real title").assertIsDisplayed()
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
    fun chatBubbleAndCornerBadge_showTheirText() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent {
            AppTheme(dynamicColor = false) {
                Column {
                    ChatBubble(text = "See you there", status = MessageStatus.Read)
                    ChatBubble(text = "Great", sender = MessageSender.Other, status = MessageStatus.Read)
                    CornerBadge(text = "NEW") { StatusTag(text = "Glacier hike") }
                }
            }
        }

        // Only the sent message shows its status.
        onAllNodesWithContentDescription("Read", useUnmergedTree = true).assertCountEquals(1)
        onNodeWithText("NEW").assertExists()
        onNodeWithText("Glacier hike").assertIsDisplayed()
    }
}