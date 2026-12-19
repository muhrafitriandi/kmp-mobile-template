package com.yandey.kmplate.core.designsystem.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.ThemeMode
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.assertions.withClue
import io.kotest.matchers.ints.shouldBeGreaterThan
import kotlin.test.Test

/**
 * KMP-3704: the switch must draw its track and thumb in the theme's colors, in light and dark, checked and unchecked,
 * with the generated scheme and with wallpaper colors (Android 12+; elsewhere the same generated scheme). A
 * [LabeledSwitch] with no color overrides once drew no track and no thumb when checked.
 */
@OptIn(ExperimentalTestApi::class)
class LabeledSwitchUiTest {
    @Test
    fun aCheckedSwitch_isDrawn_inEveryTheme() = switchIsDrawn(checked = true, dynamicColor = false)

    @Test
    fun anUncheckedSwitch_isDrawn_inEveryTheme() = switchIsDrawn(checked = false, dynamicColor = false)

    @Test
    fun aCheckedSwitch_isDrawn_inEveryTheme_withWallpaperColors() = switchIsDrawn(checked = true, dynamicColor = true)

    @Test
    fun anUncheckedSwitch_isDrawn_inEveryTheme_withWallpaperColors() = switchIsDrawn(checked = false, dynamicColor = true)

    private fun switchIsDrawn(checked: Boolean, dynamicColor: Boolean) = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var mode by mutableStateOf(ThemeMode.LIGHT)
        var track = Color.Unspecified
        var thumb = Color.Unspecified
        setContent {
            AppTheme(themeMode = mode, dynamicColor = dynamicColor) {
                val scheme = MaterialTheme.colorScheme
                track = if (checked) scheme.primary else scheme.surfaceContainerHighest
                thumb = if (checked) scheme.onPrimary else scheme.outline
                Surface {
                    LabeledSwitch(label = "Wallpaper colors", checked = checked, onCheckedChange = {}, modifier = Modifier.testTag(SWITCH))
                }
            }
        }

        // The reported steps: light and dark in turn, then back to the system's.
        for (next in listOf(ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.LIGHT, ThemeMode.SYSTEM)) {
            mode = next
            waitForIdle()
            val pixels = onNodeWithTag(SWITCH).captureToImage().toPixelMap()
            val trackPixels = pixels.count(track)
            val thumbPixels = pixels.count(thumb)
            withClue("$next, checked=$checked, dynamicColor=$dynamicColor: $trackPixels track pixels, $thumbPixels thumb pixels") {
                trackPixels shouldBeGreaterThan MIN_TRACK_PIXELS
                thumbPixels shouldBeGreaterThan MIN_THUMB_PIXELS
            }
        }
    }

    private fun PixelMap.count(color: Color): Int = (0 until width).sumOf { x -> (0 until height).count { y -> this[x, y] == color } }

    private companion object {
        const val SWITCH = "switch"

        // Lower bounds at a density of 1. The track is 52 × 32 dp less the thumb and the rounded ends (about 900 px).
        // The thumb is a 24 dp circle when checked and 16 dp when unchecked (about 200 px).
        const val MIN_TRACK_PIXELS = 300
        const val MIN_THUMB_PIXELS = 100
    }
}