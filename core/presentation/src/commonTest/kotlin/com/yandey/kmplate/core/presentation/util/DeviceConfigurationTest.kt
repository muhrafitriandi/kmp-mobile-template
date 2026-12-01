package com.yandey.kmplate.core.presentation.util

import androidx.window.core.layout.WindowSizeClass
import com.yandey.kmplate.core.presentation.util.DeviceConfiguration.DESKTOP
import com.yandey.kmplate.core.presentation.util.DeviceConfiguration.MOBILE_LANDSCAPE
import com.yandey.kmplate.core.presentation.util.DeviceConfiguration.MOBILE_PORTRAIT
import com.yandey.kmplate.core.presentation.util.DeviceConfiguration.TABLET_LANDSCAPE
import com.yandey.kmplate.core.presentation.util.DeviceConfiguration.TABLET_PORTRAIT
import kotlin.test.Test
import kotlin.test.assertEquals

class DeviceConfigurationTest {
    private fun classify(widthDp: Int, heightDp: Int) = DeviceConfiguration.fromWindowSizeClass(WindowSizeClass(widthDp, heightDp))

    @Test
    fun realDeviceSizes_mapToTheExpectedConfiguration() {
        val cases = mapOf(
            (411 to 891) to MOBILE_PORTRAIT, // phone
            (891 to 411) to MOBILE_LANDSCAPE, // phone on its side, wide
            (800 to 360) to MOBILE_LANDSCAPE, // phone on its side, narrower than "expanded": used to fall through to DESKTOP
            (673 to 841) to TABLET_PORTRAIT, // unfolded foldable
            (800 to 1280) to TABLET_PORTRAIT, // tablet
            (1280 to 800) to TABLET_LANDSCAPE, // tablet on its side
            (1440 to 1024) to DESKTOP, // large window
        )

        cases.forEach { (size, expected) -> assertEquals(expected, classify(size.first, size.second), "size=$size") }
    }

    @Test
    fun boundaries_belongToTheLargerClass() {
        assertEquals(MOBILE_PORTRAIT, classify(widthDp = 599, heightDp = 480))
        assertEquals(TABLET_PORTRAIT, classify(widthDp = 600, heightDp = 480))
        assertEquals(TABLET_LANDSCAPE, classify(widthDp = 840, heightDp = 480))
        assertEquals(MOBILE_LANDSCAPE, classify(widthDp = 840, heightDp = 479))
        assertEquals(DESKTOP, classify(widthDp = 840, heightDp = 900))
    }
}