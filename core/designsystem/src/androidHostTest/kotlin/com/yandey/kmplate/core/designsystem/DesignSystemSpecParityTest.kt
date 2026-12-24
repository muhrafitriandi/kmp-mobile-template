package com.yandey.kmplate.core.designsystem

import io.kotest.assertions.assertSoftly
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldNotBeNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.lang.reflect.Method
import kotlin.test.Test

internal const val COMPONENT_PACKAGE = "com.yandey.kmplate.core.designsystem.component"

// ToggleableState (On, Off, Indeterminate) and Orientation (Horizontal, Vertical) are Compose's own enums; the spec uses them as is.
private val ENUM_PACKAGES = listOf(
    COMPONENT_PACKAGE,
    "com.yandey.kmplate.core.designsystem.money",
    "androidx.compose.ui.state",
    "androidx.compose.foundation.gestures",
)

/** Every component in the spec, by batch; `theSpec_hasNoComponentMissingHere` keeps it complete. */
internal val IMPLEMENTED = listOf(
    // 8a
    "PillButton", "BoxButton", "CircleIconButton", "SquareIconButton", "SegmentedControl", "FloatingButton",
    // 8b
    "InputField", "PasswordField", "CurrencyField", "PhoneField", "PasswordStrengthMeter", "CodeInput", "SearchField",
    "Chip", "LabeledCheckbox", "LabeledRadioButton", "LabeledSwitch", "ValueSlider", "RangeValueSlider", "PopupMenu",
    "CalendarStrip", "ColorSwatchPicker", "RatingBar",
    // 8c
    "ContentCard", "ListRow", "Separator", "ConfirmDialog", "BottomSheet", "TopBar", "BottomNavBar", "TabBar",
    "MessageBar", "ProgressBar", "ProgressRing", "MorphLoader", "LoadingOverlay", "CountBadge",
    "InlineBanner", "EmptyState", "SectionHeader",
    // 8d
    "ExpandableSection", "SwipeRevealRow", "Timeline", "CouponTicket", "ReceiptSummary", "CornerBadge",
    "StatCard", "UsageBar", "Countdown", "FileAttachment", "ChatBubble", "StatusTag",
    "Shimmer", "Avatar", "AvatarGroup", "QuantityStepper", "StepIndicator",
    // Used by the reference feature (the articles list)
    "PullToRefresh",
    // Messages and decisions from the app or the API
    "MessageSheet",
)

/**
 * "The playground's options are the code's options": every component the spec (docs/design-system/scripts/spec.js)
 * defines and this module implements has a public composable with every spec parameter and callback, and every enum
 * those parameters use has exactly the spec's entries, in order. Parameter names come from the bytecode (spec.parity
 * turns on -java-parameters). Compose's extra parameters ($composer, $changed, $default) are ignored.
 */
class DesignSystemSpecParityTest {
    private val components = SpecFiles.spec.getValue("components").jsonArray.map { it.jsonObject }
    private val specEnums = SpecFiles.spec.obj("enums")

    @Test
    fun everyImplementedComponent_existsAsAPublicComposable() {
        val specNames = components.map { it.string("name") }
        assertSoftly {
            IMPLEMENTED.forEach { name ->
                withClue("$name is not in spec.js") { specNames shouldContain name }
                withClue("component.${name}Kt has no public $name(...)") { composable(name).shouldNotBeNull() }
            }
        }
    }

    @Test
    fun theSpec_hasNoComponentMissingHere() {
        components.map { it.string("name") }.filterNot { it in IMPLEMENTED }.shouldBeEmpty()
    }

    @Test
    fun everySpecParameterAndCallback_isAKotlinParameter() {
        assertSoftly {
            implementedSpecs().forEach { component ->
                val name = component.string("name")
                val kotlinParameters = composable(name)?.parameters?.map { it.name }.orEmpty()
                val missing = expectedParameters(component).filterNot { it in kotlinParameters }
                withClue("$name is missing spec parameters (Kotlin has $kotlinParameters)") { missing.shouldBeEmpty() }
            }
        }
    }

    @Test
    fun everyEnumTheComponentsUse_matchesTheSpecEntriesInOrder() {
        val used = implementedSpecs().flatMap { component -> component.params().mapNotNull { it["enum"]?.jsonPrimitive?.content } }.toSet()
        assertSoftly {
            used.forEach { enumName ->
                val expected = specEnums.getValue(enumName).jsonArray.map { it.jsonPrimitive.content }
                withClue("enum $enumName (spec: $expected)") { kotlinEnumEntries(enumName).shouldNotBeNull() shouldContainExactly expected }
            }
        }
    }

    @Test
    fun everySpecEnumWithAKotlinCounterpart_matchesIt() {
        assertSoftly {
            specEnums.forEach { (enumName, entries) ->
                val kotlinEntries = kotlinEnumEntries(enumName) ?: return@forEach
                withClue("enum $enumName") { kotlinEntries shouldContainExactly entries.jsonArray.map { it.jsonPrimitive.content } }
            }
        }
    }

    private fun implementedSpecs() = components.filter { it.string("name") in IMPLEMENTED }
}

private fun JsonObject.params() = getValue("params").jsonArray.map { it.jsonObject }

/**
 * Grouped parameters (colors, border, modifier) are one Kotlin parameter each; range ends and list items are part of another.
 * `kotlinOnly` parameters have no playground control but are part of the API all the same; `previewOnly` controls only pose
 * the preview and aren't.
 */
private fun expectedParameters(component: JsonObject): Set<String> {
    val groups = component["groups"]?.jsonObject
    val parameters = component.params().filterNot { "rangePart" in it || "inItems" in it || "previewOnly" in it }.map { param ->
        val group = param["group"]?.jsonPrimitive?.contentOrNull
        if (group != null) groups!!.obj(group).string("kotlinName") else param.string("kotlinName", param.string("name"))
    }
    val callbacks = component["callbacks"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty()
    val kotlinOnly = component["kotlinOnly"]?.jsonArray?.map { it.jsonObject.string("name") }.orEmpty()
    return (parameters + callbacks + kotlinOnly).toSet()
}

/** Composables with inline-class parameters (Dp, Color) get a mangled JVM name: `PillButton-AbC12`. */
private fun composable(name: String): Method? = classOrNull("$COMPONENT_PACKAGE.${name}Kt")
    ?.methods
    ?.filter { it.name == name || it.name.startsWith("$name-") }
    ?.maxByOrNull { it.parameterCount }

private fun kotlinEnumEntries(enumName: String): List<String>? = ENUM_PACKAGES.firstNotNullOfOrNull { classOrNull("$it.$enumName") }
    ?.takeIf { it.isEnum }
    ?.enumConstants
    ?.map { (it as Enum<*>).name }

private fun classOrNull(name: String): Class<*>? = try {
    Class.forName(name)
} catch (_: ClassNotFoundException) {
    null
}