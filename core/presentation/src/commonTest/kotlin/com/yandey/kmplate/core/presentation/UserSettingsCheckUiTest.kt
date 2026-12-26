package com.yandey.kmplate.core.presentation

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.testing.ui.checkInEveryUserSetting
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import kotlin.test.Test

/** The check itself, on screens that are wrong on purpose. */
@OptIn(ExperimentalTestApi::class)
class UserSettingsCheckUiTest {
    @Test
    fun aButtonWiderThanANarrowWindow_isCutOffThere_andOnlyThere() {
        val message = problemsOf { Action(Modifier.requiredWidth(340.dp)) }

        message shouldContain "NARROW_WINDOW: \"Save\" is cut off"
        message shouldNotContain "DARK_THEME"
    }

    @Test
    fun aButtonBelowTheScreen_cantBeReached_unlessTheScreenScrolls() {
        problemsOf { Box(Modifier.fillMaxSize()) { Action(Modifier.offset(y = 3_000.dp)) } } shouldContain "\"Save\" can't be reached"

        runComposeUiTest {
            enablePlatformAccessibilityChecks()
            checkInEveryUserSetting {
                sample("scrolls") {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        repeat(60) { Text("Line") }
                        Action(Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }

    @Test
    fun aButtonInARowThatScrolls_belowTheScreenOfAPageThatScrolls_isReached() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        checkInEveryUserSetting {
            sample("row in a page") {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    repeat(60) { Text("Line") }
                    Row(Modifier.horizontalScroll(rememberScrollState())) { repeat(8) { Action(Modifier.width(120.dp)) } }
                }
            }
        }
    }

    @Test
    fun aLabelThatNoLongerFits_isFoundWithLargeText() {
        val message = problemsOf { Button(onClick = {}, Modifier.width(110.dp)) { Text("Continue", maxLines = 1, overflow = TextOverflow.Ellipsis) } }

        message shouldContain "LARGE_TEXT: the text of \"Continue\" is cut off"
        message shouldNotContain "RIGHT_TO_LEFT"
    }

    @Test
    fun aWordBrokenInTwo_isFoundWithLargeText_andAWrappedSentenceIsFine() {
        val message = problemsOf {
            Column {
                Text("Search", Modifier.width(70.dp))
                Text("Two words", Modifier.width(120.dp))
            }
        }

        message shouldContain "LARGE_TEXT: a word of \"Search\" is broken"
        message shouldNotContain "Two words"
        message shouldNotContain "RIGHT_TO_LEFT"
    }

    @Test
    fun aTextInAPlaceThatIsTooLow_isFoundWithLargeText() {
        val message = problemsOf { Box(Modifier.height(24.dp)) { Text("Paid") } }

        message shouldContain "LARGE_TEXT: \"Paid\" is cut off"
        message shouldNotContain "RIGHT_TO_LEFT"
    }

    @Composable
    private fun Action(modifier: Modifier) = Button(onClick = {}, modifier) { Text("Save") }

    private fun problemsOf(content: @Composable () -> Unit): String {
        val error = shouldThrow<AssertionError> {
            runComposeUiTest {
                enablePlatformAccessibilityChecks()
                checkInEveryUserSetting { sample("wrong", content) }
            }
        }
        return error.message.orEmpty()
    }
}