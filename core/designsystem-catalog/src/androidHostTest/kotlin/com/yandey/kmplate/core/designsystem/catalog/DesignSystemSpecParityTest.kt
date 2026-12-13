package com.yandey.kmplate.core.designsystem.catalog

import com.yandey.kmplate.core.testing.designsystem.SpecParity
import kotlin.test.Test

/** The catalog's part of docs/design-system/scripts/spec.js (`"module": "catalog"`, ADR 0014) against this module's code. */
class DesignSystemSpecParityTest {
    // Catalog components also take the kit's enums (StatusTone, ComponentSize, …).
    private val parity = SpecParity(
        module = "catalog",
        componentPackage = "com.yandey.kmplate.core.designsystem.catalog",
        enumPackages = listOf(
            "com.yandey.kmplate.core.designsystem.catalog",
            "com.yandey.kmplate.core.designsystem.component",
            "com.yandey.kmplate.core.designsystem.money",
            "androidx.compose.ui.state",
            "androidx.compose.foundation.gestures",
        ),
    )

    @Test
    fun everyCatalogComponent_existsAsAPublicComposable() = parity.everyComponentExistsAsAPublicComposable()

    @Test
    fun everySpecParameterAndCallback_isAKotlinParameter() = parity.everySpecParameterAndCallbackIsAKotlinParameter()

    @Test
    fun everyEnumTheComponentsUse_matchesTheSpecEntriesInOrder() = parity.everyEnumTheComponentsUseMatchesTheSpecEntriesInOrder()

    @Test
    fun everyColorsArgument_landsInTheSameNamedField() = parity.everyColorsArgumentLandsInTheSameNamedField()

    @Test
    fun colorsWithoutArguments_keepEveryThemeColor() = parity.colorsWithoutArgumentsKeepEveryThemeColor()
}