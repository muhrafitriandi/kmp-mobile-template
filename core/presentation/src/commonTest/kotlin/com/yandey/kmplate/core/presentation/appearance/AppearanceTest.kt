package com.yandey.kmplate.core.presentation.appearance

import com.yandey.kmplate.core.designsystem.theme.ThemeMode
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class AppearanceTest {
    @Test
    fun theDefaultAppearance_followsTheSystem() {
        // ADR 0013: until the user picks otherwise, the system's theme and the wallpaper colors (where the platform has them).
        Appearance() shouldBe Appearance(themeMode = ThemeMode.SYSTEM, dynamicColor = true)
    }
}