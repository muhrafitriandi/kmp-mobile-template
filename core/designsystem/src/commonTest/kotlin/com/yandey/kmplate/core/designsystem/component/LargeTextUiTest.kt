package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.assertions.withClue
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlin.math.abs
import kotlin.test.Test

/** Making room for large text must not take anything else away (KMP-6303). */
@OptIn(ExperimentalTestApi::class)
class LargeTextUiTest {
    @Test
    fun segmentedControl_keepsItsCheck_atEveryTextSize_howeverNarrowItIs() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var textSize by mutableStateOf(1f)
        var width by mutableStateOf(Dp.Unspecified)
        setContent {
            WithTextSize(textSize) {
                SegmentedControl(
                    options = listOf("Day", "Week", "Month"),
                    selected = setOf(1),
                    onSelectionChange = {},
                    modifier = Modifier.width(width).testTag(CONTROL),
                    colors = SegmentedControlDefaults.colors(activeContentColor = Color.Red),
                    // Its own color, so that only the check is red.
                    textStyle = MaterialTheme.typography.labelLarge.copy(color = Color.Blue),
                )
            }
        }

        TextSizes.forEach { size ->
            textSize = size
            width = Dp.Unspecified
            waitForIdle()
            withClue("as wide as it wants, text size $size") { showsRed() shouldBe true }
            // A parent that shrinks to its content, like a preview in Android Studio, measures it again at the width it took.
            width = onNodeWithTag(CONTROL).getUnclippedBoundsInRoot().width
            waitForIdle()
            withClue("at exactly that width, text size $size") { showsRed() shouldBe true }
            width = 240.dp
            waitForIdle()
            withClue("in a narrow place, text size $size") { showsRed() shouldBe true }
        }
    }

    /** The theme choice in the settings, on the narrowest phone: three words that need a little of the padding M3 leaves. */
    @Test
    fun segmentedControl_showsWholeWords_onANarrowPhone() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var textSize by mutableStateOf(1f)
        setContent {
            WithTextSize(textSize) { SegmentedControl(options = listOf("System", "Light", "Dark"), selected = setOf(0), onSelectionChange = {}, modifier = Modifier.width(288.dp)) }
        }

        TextSizes.forEach { size ->
            textSize = size
            waitForIdle()
            val layout = mutableListOf<TextLayoutResult>()
            onNodeWithText("System").fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(layout)
            withClue("text size $size: the width of \"System\" and of its place") {
                (layout.single().multiParagraph.maxIntrinsicWidth <= layout.single().size.width + 1) shouldBe
                    true
            }
        }
    }

    @Test
    fun timelineDiag() = runComposeUiTest {
        var textSize by mutableStateOf(1f)
        var fresh by mutableStateOf(0)
        val out = StringBuilder()
        setContent {
            androidx.compose.runtime.key(fresh) {
                WithTextSize(textSize) {
                    Timeline(events = listOf(TimelineEvent("Order placed", "09:12"), TimelineEvent("Packed", "11:40")), currentIndex = 1, marker = TimelineMarker.Number)
                }
            }
        }
        fun note(what: String) {
            out.append("DIAG $what:")
            listOf("1", "Order placed", "09:12", "2", "Packed", "11:40").forEach {
                val b = onNodeWithText(it, useUnmergedTree = true).getUnclippedBoundsInRoot()
                out.append(" $it[${b.top.value * 3.5f} ${b.bottom.value * 3.5f}]")
            }
            out.append(" || ")
        }
        TextSizes.forEach { textSize = it; waitForIdle(); note("changed $it"); fresh++; waitForIdle(); note("fresh $it") }
        error(out.toString())
    }

    /** The marker was beside the title alone, so the time below it made the text hang under a large marker. */
    @Test
    fun timeline_keepsAMarkerBesideTheMiddleOfTheTitleAndTime() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var textSize by mutableStateOf(1f)
        setContent {
            WithTextSize(textSize) {
                Timeline(events = listOf(TimelineEvent("Order placed", "09:12"), TimelineEvent("Packed", "11:40")), currentIndex = 1, marker = TimelineMarker.Number)
            }
        }
        fun bounds(text: String) = onNodeWithText(text, useUnmergedTree = true).getUnclippedBoundsInRoot()

        TextSizes.forEach { size ->
            textSize = size
            waitForIdle()
            listOf(Triple("1", "Order placed", "09:12"), Triple("2", "Packed", "11:40")).forEach { (number, title, time) ->
                val marker = (bounds(number).top + bounds(number).bottom) / 2
                val text = (bounds(title).top + bounds(time).bottom) / 2
                withClue("text size $size: the middle of marker $number and of its text") { abs((marker - text).value) shouldBeLessThan 1.5f }
            }
        }
    }

    /** The stub went below the body from 150% on, also where there was plenty of room beside it. */
    @Test
    fun couponTicket_keepsItsStubBesideTheBody_whileTheWordsFit() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var textSize by mutableStateOf(1f)
        var width by mutableStateOf(328.dp)
        setContent {
            WithTextSize(textSize) { CouponTicket(title = "Early bird", discount = "20% off", modifier = Modifier.width(width), code = "TRIP20", expiry = "Ends 30 June") }
        }
        fun stubIsBeside() = onNodeWithText("TRIP20").getUnclippedBoundsInRoot().left > onNodeWithText("20% off").getUnclippedBoundsInRoot().right

        TextSizes.forEach { size ->
            textSize = size
            waitForIdle()
            withClue("text size $size") { stubIsBeside() shouldBe true }
        }
        width = 200.dp
        waitForIdle()
        withClue("no room for the words beside it") { stubIsBeside() shouldBe false }
    }

    @Test
    fun aLargeButton_growsWithTheText_andNeverBreaksAWord() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var textSize by mutableStateOf(1f)
        setContent {
            WithTextSize(textSize) {
                Column(Modifier.width(280.dp)) {
                    PillButton(text = "Large", onClick = {}, size = ComponentSize.Large)
                    PillButton(text = "Registrieren", onClick = {}, size = ComponentSize.Large)
                }
            }
        }
        fun heightOf(label: String) = onNodeWithText(label, useUnmergedTree = true).getUnclippedBoundsInRoot().height
        val normal = heightOf("Large")

        textSize = 2f
        waitForIdle()

        withClue("a word that fits takes the whole text size") { heightOf("Large") shouldBeGreaterThan normal * 1.35f }
        val layout = mutableListOf<TextLayoutResult>()
        onNodeWithText("Registrieren", useUnmergedTree = true).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(layout)
        withClue("lines of one long word") { layout.single().lineCount shouldBe 1 }
    }

    @Test
    fun componentsThatFitTheirLabels_workInAParentThatAsksForTheirSize() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent {
            WithTextSize(2f) {
                Column {
                    InTheirOwnSize { SegmentedControl(options = listOf("Day", "Week"), selected = setOf(0), onSelectionChange = {}) }
                    InTheirOwnSize { CouponTicket(title = "Weekend", discount = "15%", code = "WKND15") }
                    InTheirOwnSize { StepIndicator(steps = listOf(StepItem("Cart"), StepItem("Payment")), currentStep = 0) }
                    InTheirOwnSize { BottomNavBar(items = listOf(NavItem("Home", AppIcons.Home), NavItem("Saved", AppIcons.Bookmark)), selectedIndex = 0, onItemSelected = {}) }
                }
            }
        }

        listOf("Week", "WKND15", "Payment", "Saved").forEach { onNodeWithText(it).assertIsDisplayed() }
    }

    private fun ComposeUiTest.showsRed(): Boolean {
        val pixels = onNodeWithTag(CONTROL).captureToImage().toPixelMap()
        return (0 until pixels.height).any { y -> (0 until pixels.width).any { x -> pixels[x, y].run { red > 0.8f && green < 0.4f && blue < 0.4f } } }
    }

    @Composable
    private fun WithTextSize(size: Float, content: @Composable () -> Unit) {
        AppTheme(dynamicColor = false) {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, size), content = content)
        }
    }

    @Composable
    private fun InTheirOwnSize(content: @Composable () -> Unit) {
        Box(Modifier.width(IntrinsicSize.Max).height(IntrinsicSize.Min)) { content() }
    }

    private companion object {
        const val CONTROL = "control"
        val TextSizes = listOf(0.85f, 1f, 1.15f, 1.3f, 1.5f, 1.8f, 2f)
    }
}