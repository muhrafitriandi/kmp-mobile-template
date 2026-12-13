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
}