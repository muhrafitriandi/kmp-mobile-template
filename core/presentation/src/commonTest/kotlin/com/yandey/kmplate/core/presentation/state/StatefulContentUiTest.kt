package com.yandey.kmplate.core.presentation.state

import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.presentation.generated.resources.Res
import com.yandey.kmplate.core.presentation.generated.resources.common_retry
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.shouldBe
import org.jetbrains.compose.resources.getString
import kotlin.test.Test

/** Each `LoadState` as drawn by `StatefulContent`, on a device and the iOS simulator (`*UiTest` never runs on the host JVM). */
@OptIn(ExperimentalTestApi::class)
class StatefulContentUiTest {
    private val state = mutableStateOf<LoadState<String>>(LoadState.Loading)
    private var retries = 0
    private var emptyActions = 0

    private fun ComposeUiTest.show() {
        setContent {
            AppTheme(dynamicColor = false) {
                StatefulContent(
                    state = state.value,
                    emptyTitle = "Nothing yet",
                    emptyActionLabel = "Reload",
                    onEmptyAction = { emptyActions++ },
                    errorBody = "Tap Retry",
                    onRetry = { retries++ },
                ) { Text("Value: $it") }
            }
        }
    }

    @Test
    fun content_showsOnlyTheValue() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        state.value = LoadState.Content("a")
        show()

        onNodeWithText("Value: a").assertIsDisplayed()
        onNodeWithText("Nothing yet").assertDoesNotExist()
    }

    @Test
    fun loading_showsNoContent_untilTheValueArrives() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        show()
        onNodeWithText("Value: a").assertDoesNotExist()

        state.value = LoadState.Content("a")

        onNodeWithText("Value: a").assertIsDisplayed()
    }

    @Test
    fun empty_showsItsTitle_andItsAction() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        state.value = LoadState.Empty
        show()

        onNodeWithText("Nothing yet").assertIsDisplayed()
        onNodeWithText("Reload").performClick()

        emptyActions shouldBe 1
    }

    @Test
    fun error_showsTheMessage_andRetries() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        state.value = LoadState.Error(UiText.Dynamic("No internet"))
        show()

        onNodeWithText("No internet").assertIsDisplayed()
        onNodeWithText("Tap Retry").assertIsDisplayed()
        onNodeWithText(getString(Res.string.common_retry)).performClick()

        retries shouldBe 1
    }
}