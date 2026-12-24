package com.yandey.kmplate.core.presentation.state

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.presentation.generated.resources.Res
import com.yandey.kmplate.core.presentation.generated.resources.common_retry
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.ints.shouldBeLessThan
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
    fun aSkeleton_staysOverTheArrivingRows_whichAreBuiltAFewPerFrame() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        mainClock.autoAdvance = false // frame by frame; the shimmer never ends
        val built = mutableSetOf<Int>()
        val rows = mutableStateOf<LoadState<Int>>(LoadState.Loading)
        setContent {
            AppTheme(dynamicColor = false) {
                StatefulContent(rows.value, emptyTitle = "Nothing yet", modifier = Modifier.size(300.dp)) { count ->
                    LazyColumn(Modifier.fillMaxSize()) {
                        items(count) { index ->
                            SideEffect { built += index }
                            Text("Row $index", Modifier.height(50.dp))
                        }
                    }
                }
            }
        }
        mainClock.advanceTimeByFrame()

        rows.value = LoadState.Content(20)
        repeat(3) { mainClock.advanceTimeByFrame() }
        waitForIdle()
        onNodeWithContentDescription("Loading").assertIsDisplayed()
        onNodeWithText("Row 0").assertIsNotDisplayed()
        built.size shouldBeLessThan 6

        mainClock.advanceTimeBy(500)
        waitForIdle()
        onNodeWithContentDescription("Loading").assertDoesNotExist()
        onNodeWithText("Row 0").assertIsDisplayed()
        onNodeWithText("Row 5").assertIsDisplayed()
    }

    @Test
    fun aValueFromALocalSource_showsNoSkeleton_beforeOrWhileItArrives() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        mainClock.autoAdvance = false
        setContent {
            AppTheme(dynamicColor = false) {
                StatefulContent(state.value, emptyTitle = "Nothing yet", showLoading = false) { Text("Value: $it") }
            }
        }
        mainClock.advanceTimeByFrame()
        onNodeWithContentDescription("Loading").assertDoesNotExist()

        state.value = LoadState.Content("a")
        mainClock.advanceTimeByFrame()
        waitForIdle()

        onNodeWithContentDescription("Loading").assertDoesNotExist()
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