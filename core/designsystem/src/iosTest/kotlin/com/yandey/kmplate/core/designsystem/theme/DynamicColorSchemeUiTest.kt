package com.yandey.kmplate.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.nulls.shouldBeNull
import kotlin.test.Test

/** iOS has no dynamic color: `dynamicColorScheme` is null, so `AppTheme` falls back to the generated scheme. */
@OptIn(ExperimentalTestApi::class)
class DynamicColorSchemeUiTest {
    @Test
    fun hasNoDynamicScheme() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var light: ColorScheme? = ColorSchemeSentinel
        var dark: ColorScheme? = ColorSchemeSentinel
        setContent {
            light = dynamicColorScheme(dark = false)
            dark = dynamicColorScheme(dark = true)
        }
        waitForIdle()

        isDynamicColorAvailable.shouldBeFalse()
        light.shouldBeNull()
        dark.shouldBeNull()
    }

    private companion object {
        /** Not null, so a composition that never ran fails the test instead of passing it. */
        val ColorSchemeSentinel = androidx.compose.material3.lightColorScheme()
    }
}