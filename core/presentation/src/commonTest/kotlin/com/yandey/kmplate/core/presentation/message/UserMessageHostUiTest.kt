package com.yandey.kmplate.core.presentation.message

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.test.Test

/** The app-level host: a message survives a screen change, and its action reaches the caller. Device and simulator only. */
@OptIn(ExperimentalTestApi::class)
class UserMessageHostUiTest {
    private val controller = UserMessageController()
    private val screen = mutableStateOf("First screen")

    private fun ComposeUiTest.showApp() {
        setContent {
            AppTheme(dynamicColor = false) {
                Box(Modifier.fillMaxSize()) {
                    // Stands in for the navigation host: the screen is replaced, the host above it stays.
                    Text(screen.value)
                    UserMessageHost(controller, Modifier.align(Alignment.BottomCenter))
                }
            }
        }
    }

    @Test
    fun aMessageSentWhileNavigating_appearsOnTheNextScreen() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        showApp()

        controller.post(UserMessage(UiText.Dynamic("Article saved"), duration = MessageDuration.Indefinite))
        screen.value = "Second screen"

        onNodeWithText("Second screen").assertIsDisplayed()
        onNodeWithText("Article saved").assertIsDisplayed()
    }

    @Test
    fun tappingTheAction_returnsActionPerformed_toTheCaller() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        showApp()
        var outcome: MessageResult? = null

        CoroutineScope(Dispatchers.Main).launch { outcome = controller.show(UserMessage(UiText.Dynamic("Offline"), UiText.Dynamic("Retry"))) }
        // The bar slides in from a real-thread launch: tap only once it has arrived and settled, or iOS refuses the touch.
        waitUntil { onAllNodesWithText("Retry").fetchSemanticsNodes().isNotEmpty() }
        waitForIdle()
        onNodeWithText("Retry").assertIsDisplayed().performClick()
        waitUntil { outcome != null }

        outcome shouldBe MessageResult.ActionPerformed
        // The bar leaves with an exit animation: wait for it rather than assert it is already gone.
        waitUntil { onAllNodesWithText("Offline").fetchSemanticsNodes().isEmpty() }
    }
}