package com.yandey.kmplate.core.designsystem.layout

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.designsystem.component.FloatingButton
import com.yandey.kmplate.core.designsystem.component.TopBar
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.comparables.shouldBeGreaterThanOrEqualTo
import kotlin.test.Test

/** The frame every screen uses, on a device and the iOS simulator. Labels are test data, not app strings. */
@OptIn(ExperimentalTestApi::class)
class ScreenScaffoldUiTest {
    @Test
    fun theContent_startsBelowTheTopBar_andItsLastRowIsReachable() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent {
            AppTheme(dynamicColor = false) {
                ScreenScaffold(topBar = { TopBar(title = "Title") }) { contentPadding ->
                    LazyColumn(Modifier.fillMaxSize().testTag(LIST), contentPadding = contentPadding) {
                        items(ROW_COUNT) { Text("Row $it") }
                    }
                }
            }
        }

        val topBarBottom = onNodeWithText("Title").getUnclippedBoundsInRoot().bottom
        onNodeWithText("Row 0").getUnclippedBoundsInRoot().top shouldBeGreaterThanOrEqualTo topBarBottom
        onNodeWithTag(LIST).performScrollToNode(hasText("Row ${ROW_COUNT - 1}"))
        onNodeWithText("Row ${ROW_COUNT - 1}").assertIsDisplayed()
    }

    @Test
    fun theFloatingButton_isShown() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent {
            AppTheme(dynamicColor = false) {
                ScreenScaffold(
                    topBar = { TopBar(title = "Title") },
                    floatingButton = { FloatingButton(icon = AppIcons.Add, contentDescription = "Add", onClick = {}) },
                ) { contentPadding -> Text("Body", Modifier.fillMaxSize().padding(contentPadding)) }
            }
        }

        onNodeWithContentDescription("Add").assertIsDisplayed()
    }

    private companion object {
        const val LIST = "list"
        const val ROW_COUNT = 41
    }
}