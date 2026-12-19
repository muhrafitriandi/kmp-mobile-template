package com.yandey.kmplate.core.designsystem.theme

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class ThemeModeTest {
    @Test
    fun system_followsTheSystem_andAForcedModeIgnoresIt() {
        ThemeMode.SYSTEM.isDark(systemDark = true) shouldBe true
        ThemeMode.SYSTEM.isDark(systemDark = false) shouldBe false
        ThemeMode.DARK.isDark(systemDark = false) shouldBe true
        ThemeMode.LIGHT.isDark(systemDark = true) shouldBe false
    }
}