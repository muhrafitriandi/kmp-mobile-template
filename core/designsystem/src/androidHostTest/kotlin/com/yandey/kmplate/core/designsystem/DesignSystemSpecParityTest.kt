package com.yandey.kmplate.core.designsystem

import com.yandey.kmplate.core.testing.designsystem.SpecFiles
import com.yandey.kmplate.core.testing.designsystem.SpecParity
import com.yandey.kmplate.core.testing.designsystem.string
import io.kotest.matchers.collections.shouldBeEmpty
import kotlin.test.Test

internal const val COMPONENT_PACKAGE = "com.yandey.kmplate.core.designsystem.component"

/**
 * The kit's part of docs/design-system/scripts/spec.js (`"module": "kit"`) against this module's code: [SpecParity]
 * has the checks. The catalog's part is checked in core:designsystem-catalog the same way.
 */
class DesignSystemSpecParityTest {
    // ToggleableState (On, Off, Indeterminate) and Orientation (Horizontal, Vertical) are Compose's own enums; the spec uses them as is.
    private val parity = SpecParity(
        module = "kit",
        componentPackage = COMPONENT_PACKAGE,
        enumPackages = listOf(COMPONENT_PACKAGE, "com.yandey.kmplate.core.designsystem.money", "androidx.compose.ui.state", "androidx.compose.foundation.gestures"),
    )

    @Test
    fun everySpecComponent_isInTheKitOrTheCatalog() {
        SpecFiles.components.map { it.string("name") to it.string("module", fallback = "") }.filterNot { (_, module) -> module in MODULES }.shouldBeEmpty()
    }

    @Test
    fun everyKitComponent_existsAsAPublicComposable() = parity.everyComponentExistsAsAPublicComposable()

    @Test
    fun everySpecParameterAndCallback_isAKotlinParameter() = parity.everySpecParameterAndCallbackIsAKotlinParameter()

    @Test
    fun everyEnumTheComponentsUse_matchesTheSpecEntriesInOrder() = parity.everyEnumTheComponentsUseMatchesTheSpecEntriesInOrder()

    @Test
    fun everySpecEnumWithAKotlinCounterpart_matchesIt() = parity.everySpecEnumWithAKotlinCounterpartMatchesIt()

    @Test
    fun everyColorsArgument_landsInTheSameNamedField() = parity.everyColorsArgumentLandsInTheSameNamedField()

    @Test
    fun colorsWithoutArguments_keepEveryThemeColor() = parity.colorsWithoutArgumentsKeepEveryThemeColor()

    private companion object {
        val MODULES = setOf("kit", "catalog")
    }
}