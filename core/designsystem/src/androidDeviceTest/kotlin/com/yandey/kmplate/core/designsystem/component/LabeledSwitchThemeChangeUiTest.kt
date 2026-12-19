package com.yandey.kmplate.core.designsystem.component

import android.os.Build
import androidx.compose.foundation.layout.padding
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
import com.yandey.kmplate.core.designsystem.theme.Spacing
import com.yandey.kmplate.core.designsystem.theme.ThemeMode
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.assertions.withClue
import io.kotest.matchers.ints.shouldBeGreaterThan
import kotlin.test.Test

/**
 * KMP-3704: with wallpaper colors on (Android 12+), the switch disappeared after a change between light and dark. The
 * switch must draw its track in the current scheme's color after every change, checked and unchecked.
 */
@OptIn(ExperimentalTestApi::class)
class LabeledSwitchThemeChangeUiTest {
    @Test
    fun aCheckedSwitch_staysDrawn_whenTheThemeChanges_withDynamicColor() = switchStaysDrawn(checked = true)

    @Test
    fun anUncheckedSwitch_staysDrawn_whenTheThemeChanges_withDynamicColor() = switchStaysDrawn(checked = false)

    private fun switchStaysDrawn(checked: Boolean) = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var mode by mutableStateOf(ThemeMode.LIGHT)
        var track = Color.Unspecified
        setContent {
            AppTheme(themeMode = mode, dynamicColor = true) {
                track = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest
                Surface {
                    LabeledSwitch(
                        label = "Wallpaper colors",
                        checked = checked,
                        onCheckedChange = {},
                        modifier = Modifier.testTag(SWITCH).padding(Spacing.L),
                    )
                }
            }
        }

        for (next in listOf(ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.SYSTEM)) {
            mode = next
            waitForIdle()
            val trackPixels = onNodeWithTag(SWITCH).captureToImage().toPixelMap().count(track)
            withClue("SDK ${Build.VERSION.SDK_INT}, $next, checked=$checked: $trackPixels pixels of the track color $track") {
                trackPixels shouldBeGreaterThan MIN_TRACK_PIXELS
            }
        }
    }

    private fun PixelMap.count(color: Color): Int = (0 until width).sumOf { x -> (0 until height).count { y -> this[x, y] == color } }

    private companion object {
        const val SWITCH = "switch"

        // The track is 52 × 32 dp: thousands of pixels on any phone, minus the thumb and the rounded ends.
        const val MIN_TRACK_PIXELS = 300
    }
}