package com.yandey.kmplate.core.designsystem.theme

import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlin.test.Test

/** Android's side of `dynamicColorScheme`: the wallpaper schemes from Android 12 (API 31), none before. */
@OptIn(ExperimentalTestApi::class)
class DynamicColorSchemeUiTest {
    @Test
    fun givesALightAndADarkScheme_fromAndroid12() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var light: ColorScheme? = null
        var dark: ColorScheme? = null
        setContent {
            light = dynamicColorScheme(dark = false)
            dark = dynamicColorScheme(dark = true)
        }
        waitForIdle()

        isDynamicColorAvailable shouldBe (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            light.shouldNotBeNull().background shouldNotBe dark.shouldNotBeNull().background
        } else {
            light.shouldBeNull()
            dark.shouldBeNull()
        }
    }
}