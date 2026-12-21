package com.yandey.kmplate.core.testing.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize

/**
 * Runs [content] as if the window were [size], whatever the device or simulator is: `currentDeviceConfiguration()`
 * reads the window from `LocalWindowInfo`, so a phone emulator can test the tablet layout (compose-adaptive-layouts).
 * Only the decision changes: the content is still drawn in the real window.
 */
@Composable
fun WindowOfSize(size: DpSize, content: @Composable () -> Unit) {
    val real = LocalWindowInfo.current
    val density = LocalDensity.current
    val window = remember(real, density, size) {
        object : WindowInfo {
            override val isWindowFocused: Boolean get() = real.isWindowFocused
            override val containerDpSize: DpSize = size
            override val containerSize: IntSize = with(density) { IntSize(size.width.roundToPx(), size.height.roundToPx()) }
        }
    }
    CompositionLocalProvider(LocalWindowInfo provides window, content = content)
}