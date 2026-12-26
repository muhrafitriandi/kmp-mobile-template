package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import kotlin.test.Test

/**
 * KMP-6301: a sheet or a menu opens in a window of its own, which Android Studio measures as nothing, so its preview was
 * empty. In a preview it has to be in the layout, where it takes up space.
 */
@OptIn(ExperimentalTestApi::class)
class PreviewUiTest {
    @Test
    fun aSheet_isInTheLayoutOfItsPreview() = previewShows("Try again") { MessageSheetPreview() }

    @Test
    fun aMenu_isInTheLayoutOfItsPreview() = previewShows("Share") { PopupMenuStatesPreview() }

    private fun previewShows(text: String, preview: @Composable () -> Unit) = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                AppTheme(dynamicColor = false) { Box(Modifier.testTag(PREVIEW)) { preview() } }
            }
        }

        onNodeWithTag(PREVIEW).assertHeightIsAtLeast(100.dp)
        onNodeWithText(text).assertIsDisplayed()
    }

    private companion object {
        const val PREVIEW = "preview"
    }
}