package com.yandey.kmplate.appearance

import com.yandey.kmplate.core.designsystem.theme.ThemeMode
import io.kotest.matchers.shouldBe
import platform.UIKit.UIUserInterfaceStyle
import kotlin.test.Test

class SystemBarsFollowThemeTest {
    @Test
    fun aForcedMode_forcesTheWindowsStyle_andSystemLeavesItUnset() {
        ThemeMode.SYSTEM.toUserInterfaceStyle() shouldBe UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified
        ThemeMode.LIGHT.toUserInterfaceStyle() shouldBe UIUserInterfaceStyle.UIUserInterfaceStyleLight
        ThemeMode.DARK.toUserInterfaceStyle() shouldBe UIUserInterfaceStyle.UIUserInterfaceStyleDark
    }
}