package com.yandey.kmplate.core.designsystem.layout

import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.window.core.layout.WindowSizeClass
import androidx.window.core.layout.WindowSizeClass.Companion.HEIGHT_DP_EXPANDED_LOWER_BOUND
import androidx.window.core.layout.WindowSizeClass.Companion.HEIGHT_DP_MEDIUM_LOWER_BOUND
import androidx.window.core.layout.WindowSizeClass.Companion.WIDTH_DP_EXPANDED_LOWER_BOUND
import androidx.window.core.layout.WindowSizeClass.Companion.WIDTH_DP_MEDIUM_LOWER_BOUND

/** The [DeviceConfiguration] of the current window; recomposes when the window size class changes. */
@Composable
public fun currentDeviceConfiguration(): DeviceConfiguration = DeviceConfiguration.fromWindowSizeClass(currentWindowAdaptiveInfoV2().windowSizeClass)

/** The window category an adaptive layout branches on (compose-adaptive-layouts). */
public enum class DeviceConfiguration {
    MOBILE_PORTRAIT,
    MOBILE_LANDSCAPE,
    TABLET_PORTRAIT,
    TABLET_LANDSCAPE,
    DESKTOP,
    ;

    /** True for a phone, in either orientation. */
    public val isMobile: Boolean get() = this == MOBILE_PORTRAIT || this == MOBILE_LANDSCAPE

    /** True when there is room for two panes side by side: a tablet in landscape, or a desktop window. */
    public val isWideScreen: Boolean get() = this == TABLET_LANDSCAPE || this == DESKTOP

    /** Builds a [DeviceConfiguration] from a window size class. */
    public companion object {
        /** Checked in this order; the first match wins. A short window is always a phone on its side, whatever its width. */
        public fun fromWindowSizeClass(windowSizeClass: WindowSizeClass): DeviceConfiguration = with(windowSizeClass) {
            when {
                minHeightDp < HEIGHT_DP_MEDIUM_LOWER_BOUND -> MOBILE_LANDSCAPE
                minWidthDp < WIDTH_DP_MEDIUM_LOWER_BOUND -> MOBILE_PORTRAIT
                minWidthDp < WIDTH_DP_EXPANDED_LOWER_BOUND -> TABLET_PORTRAIT
                minHeightDp < HEIGHT_DP_EXPANDED_LOWER_BOUND -> TABLET_LANDSCAPE
                else -> DESKTOP
            }
        }
    }
}