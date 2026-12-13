package com.yandey.kmplate.core.designsystem.component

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
    fun stepIndicator_announcesEachStepsState() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent { AppTheme(dynamicColor = false) { StepIndicator(steps = listOf(StepItem("Cart"), StepItem("Payment"), StepItem("Review")), currentStep = 1) } }

        onNodeWithText("Cart").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Completed"))
        onNodeWithText("Payment").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Current step"))
        onNodeWithText("Review").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Not started"))
    }

    @Test
    fun shimmerAndTemplate_announceLoadingOnce_each() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        mainClock.autoAdvance = false
        setContent {
            AppTheme(dynamicColor = false) {
                Column {
                    Shimmer(shape = ShimmerShape.TextLines)
                    ShimmerTemplate(layout = ShimmerLayout.Profile)
                }
            }
        }

        onAllNodesWithContentDescription("Loading").assertCountEquals(2)
    }

    @Test
    fun cornerBadge_showsItsTextOverTheContent() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent { AppTheme(dynamicColor = false) { CornerBadge(text = "NEW") { StatusTag(text = "Glacier hike") } } }

        onNodeWithText("NEW").assertExists()
        onNodeWithText("Glacier hike").assertIsDisplayed()
    }
}