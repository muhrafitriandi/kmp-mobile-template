package com.yandey.kmplate.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlin.test.Test

/** Guards the generated theme against a wrong regeneration (owner decision: Seed mode, #6750A4). */
class ThemeTokensTest {
    @Test
    fun lightPrimary_isTheApprovedSeed() {
        LightColors.primary shouldBe Color(0xFF6750A4)
    }

    @Test
    fun darkScheme_isNotTheLightOne() {
        DarkColors.primary shouldNotBe LightColors.primary
        DarkColors.surface shouldNotBe LightColors.surface
    }

    @Test
    fun extendedColors_differPerScheme_andPairContainersWithContent() {
        listOf(LightExtendedColors, DarkExtendedColors).forEach { colors ->
            colors.success shouldNotBe colors.onSuccess
            colors.warningContainer shouldNotBe colors.onWarningContainer
            colors.info shouldNotBe colors.onInfo
        }
        DarkExtendedColors.success shouldNotBe LightExtendedColors.success
    }
}