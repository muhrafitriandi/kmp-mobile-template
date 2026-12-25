package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.shouldBe
import kotlin.test.Test

/** The clickable [ListRow] is laid out by hand, so it is compared with the M3 `ListItem` it stands in for. */
@OptIn(ExperimentalTestApi::class, ExperimentalMaterial3ExpressiveApi::class)
class ListRowUiTest {
    @Test
    fun aClickableRow_oneLine_isLaidOutLikeMaterials() = comparesWithMaterial(headline = "Glacier hike", overline = null, supporting = null, slotSize = null)

    @Test
    fun aClickableRow_withEverything_isLaidOutLikeMaterials() = comparesWithMaterial(headline = "Glacier hike", overline = "Weekend", supporting = "Saturday", slotSize = 24.dp)

    @Test
    fun aClickableRow_withLongTexts_isLaidOutLikeMaterials() =
        comparesWithMaterial(headline = "Glacier hike ".repeat(12), overline = "Weekend", supporting = "Saturday, with a lake swim ".repeat(8), slotSize = 56.dp)

    @Test
    fun aDisabledRow_ignoresClicks() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var clicks = 0
        setContent { AppTheme(dynamicColor = false) { ListRow(headline = "Sold out", enabled = false, onClick = { clicks++ }) } }

        onNodeWithText("Sold out").assertIsNotEnabled().performClick()

        clicks shouldBe 0
    }

    private fun comparesWithMaterial(
        headline: String,
        overline: String?,
        supporting: String?,
        slotSize: Dp?,
    ) = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent {
            AppTheme(dynamicColor = false) {
                Column {
                    Box(Modifier.testTag("ours")) {
                        ListRow(
                            headline,
                            overline = overline,
                            supportingText = supporting,
                            leadingContent = slot(
                                "ours-start",
                                slotSize,
                            ),
                            trailingContent = slot("ours-end", slotSize),
                            onClick = {
                            },
                        )
                    }
                    Box(Modifier.testTag("material")) {
                        ListItem(
                            onClick = {},
                            leadingContent = slot("material-start", slotSize),
                            trailingContent = slot("material-end", slotSize),
                            overlineContent = overline?.let { { Text(it) } },
                            supportingContent = supporting?.let { { Text(it) } },
                        ) { Text(headline) }
                    }
                }
            }
        }

        bounds("ours").height shouldBe bounds("material").height
        if (slotSize != null) {
            listOf("start", "end").forEach { inRow("ours", it) shouldBe inRow("material", it) }
        }
    }

    private fun slot(tag: String, size: Dp?): (@Composable () -> Unit)? = size?.let { { Box(Modifier.size(it).testTag(tag)) } }

    private fun ComposeUiTest.bounds(tag: String): DpRect = onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot()

    /** Where a slot is, from its own row's top left corner. */
    private fun ComposeUiTest.inRow(row: String, slot: String): Pair<Dp, Dp> {
        val outer = bounds(row)
        val inner = bounds("$row-$slot")
        return inner.left - outer.left to inner.top - outer.top
    }
}