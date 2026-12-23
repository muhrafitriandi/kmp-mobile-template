package com.yandey.kmplate.core.presentation.sheet

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.designsystem.component.ButtonStyle
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.test.Test

/** The app-level host: a sheet's buttons answer its caller, and the next sheet follows. Device and simulator only. */
@OptIn(ExperimentalTestApi::class)
class SheetHostUiTest {
    private val controller = SheetController()
    private val offline = SheetMessage(
        title = UiText.Dynamic("You are offline"),
        description = UiText.Dynamic("Your changes are kept"),
        // No such host: the fallback icon takes the picture's place.
        image = SheetImage.Url("https://kmplate-sheet.invalid/offline.png", fallback = SheetIcon.Offline),
        primary = SheetButton(UiText.Dynamic("Try again")),
        secondary = SheetButton(UiText.Dynamic("Later"), style = ButtonStyle.Text),
    )

    private fun ComposeUiTest.showHost() {
        setContent { AppTheme(dynamicColor = false) { SheetHost(controller) } }
    }

    private fun ComposeUiTest.tap(text: String) {
        // The sheet slides in: tap only once it has arrived and settled.
        waitUntil { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        waitForIdle()
        onNodeWithText(text).performClick()
    }

    @Test
    fun aButton_answersTheCaller_andClosesTheSheet() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        showHost()
        var result: SheetResult? = null
        CoroutineScope(Dispatchers.Main).launch { result = controller.show(offline) }

        tap("Later")
        waitUntil { result != null }

        result shouldBe SheetResult.Secondary
        waitUntil { onAllNodesWithText("You are offline").fetchSemanticsNodes().isEmpty() }
    }

    @Test
    fun theNextSheet_followsWhenTheFirstIsAnswered() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        showHost()
        controller.post(offline)
        controller.post(offline.copy(title = UiText.Dynamic("New terms"), image = SheetImage.Icon(SheetIcon.Info)))

        tap("Try again")

        waitUntil { onAllNodesWithText("New terms").fetchSemanticsNodes().isNotEmpty() }
        waitForIdle()
        onNodeWithText("New terms").assertIsDisplayed()
    }

    @Test
    fun theSameSheetAgain_opensAgain() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        showHost()
        val results = mutableListOf<SheetResult>()
        // As a retry that fails at once does: asked again in the same main-thread turn as the answer.
        CoroutineScope(Dispatchers.Main.immediate).launch { repeat(2) { results += controller.show(offline) } }

        tap("Try again")
        waitUntil { results.size == 1 }
        tap("Later")
        waitUntil { results.size == 2 }

        results shouldBe listOf(SheetResult.Primary, SheetResult.Secondary)
    }
}