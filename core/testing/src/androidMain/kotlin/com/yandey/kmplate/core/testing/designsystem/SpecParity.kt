package com.yandey.kmplate.core.testing.designsystem

import androidx.compose.ui.graphics.Color
import io.kotest.assertions.assertSoftly
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.lang.reflect.Method

/**
 * "The playground's options are the code's options", for one module's part of the spec (`"module"` in
 * docs/design-system/scripts/spec.js: `kit` is core:designsystem, `catalog` is core:designsystem-catalog, ADR 0014).
 * Each module's `DesignSystemSpecParityTest` calls these checks from its Android host tests: every component of
 * [module] has a public composable in [componentPackage] with every spec parameter and callback, every enum those
 * parameters use has exactly the spec's entries in order, and every colors override keeps its arguments apart.
 * Parameter names come from the bytecode (spec.parity turns on -java-parameters). Compose's extra parameters
 * ($composer, $changed, $default) are ignored. Enums are looked up in [enumPackages], in order.
 */
class SpecParity(
    private val module: String,
    private val componentPackage: String,
    private val enumPackages: List<String>,
) {
    private val specEnums = SpecFiles.spec.obj("enums")

    /** This module's components, as the spec lists them. */
    val components: List<JsonObject> = SpecFiles.components.filter { it.string("module") == module }

    fun everyComponentExistsAsAPublicComposable() {
        components.shouldNotBeEmpty()
        assertSoftly {
            components.forEach { component ->
                val name = component.string("name")
                withClue("$componentPackage.${name}Kt has no public $name(...)") { composable(name).shouldNotBeNull() }
            }
        }
    }

    fun everySpecParameterAndCallbackIsAKotlinParameter() {
        assertSoftly {
            components.forEach { component ->
                val name = component.string("name")
                val kotlinParameters = composable(name)?.parameters?.map { it.name }.orEmpty()
                val missing = expectedParameters(component).filterNot { it in kotlinParameters }
                withClue("$name is missing spec parameters (Kotlin has $kotlinParameters)") { missing.shouldBeEmpty() }
            }
        }
    }

    fun everyEnumTheComponentsUseMatchesTheSpecEntriesInOrder() {
        val used = components.flatMap { component -> component.params().mapNotNull { it["enum"]?.jsonPrimitive?.content } }.toSet()
        assertSoftly {
            used.forEach { enumName ->
                val expected = specEnums.getValue(enumName).jsonArray.map { it.jsonPrimitive.content }
                withClue("enum $enumName (spec: $expected)") { kotlinEnumEntries(enumName).shouldNotBeNull() shouldContainExactly expected }
            }
        }
    }

    fun everySpecEnumWithAKotlinCounterpartMatchesIt() {
        assertSoftly {
            specEnums.forEach { (enumName, entries) ->
                val kotlinEntries = kotlinEnumEntries(enumName) ?: return@forEach
                withClue("enum $enumName") { kotlinEntries shouldContainExactly entries.jsonArray.map { it.jsonPrimitive.content } }
            }
        }
    }

    /**
     * Every colors override (spec `groups.colors.call`, e.g. `ContentCardDefaults.colors`): each argument lands in the
     * same-named field, so a swapped positional argument can't recolor a component.
     */
    fun everyColorsArgumentLandsInTheSameNamedField() {
        val factories = colorsFactories()
        factories.shouldNotBeEmpty()
        assertSoftly {
            factories.forEach { (component, factory) ->
                // A distinct color per parameter (Color is an inline class: the JVM method takes its packed Long).
                val arguments = factory.parameters.indices.map { Color(FIRST_TEST_COLOR + it).packed() }
                val colors = factory.invoke(defaultsInstance(factory), *arguments.toTypedArray())
                factory.parameters.forEachIndexed { index, parameter ->
                    withClue("$component colors(${parameter.name})") { colors.color(parameter.name) shouldBe Color(FIRST_TEST_COLOR + index) }
                }
            }
        }
    }

    /** A colors object built without arguments keeps every theme color (all [Color.Unspecified]). */
    fun colorsWithoutArgumentsKeepEveryThemeColor() {
        assertSoftly {
            colorsFactories().forEach { (component, factory) ->
                val colors = factory.returnType.getConstructor().newInstance()
                factory.parameters.forEach { parameter -> withClue("$component ${parameter.name}") { colors.color(parameter.name) shouldBe Color.Unspecified } }
            }
        }
    }

    private fun colorsFactories(): List<Pair<String, Method>> = components.mapNotNull { component ->
        val colorsGroup = (component["groups"] as? JsonObject)?.get("colors") as? JsonObject
        colorsGroup?.let { component.string("name") to colorsFactory(it.string("call").substringBefore(".colors")) }
    }

    /** Composables with inline-class parameters (Dp, Color) get a mangled JVM name: `PillButton-AbC12`. */
    private fun composable(name: String): Method? = classOrNull("$componentPackage.${name}Kt")
        ?.methods
        ?.filter { it.name == name || it.name.startsWith("$name-") }
        ?.maxByOrNull { it.parameterCount }

    private fun kotlinEnumEntries(enumName: String): List<String>? = enumPackages.firstNotNullOfOrNull { classOrNull("$it.$enumName") }
        ?.takeIf { it.isEnum }
        ?.enumConstants
        ?.map { (it as Enum<*>).name }

    /** `colors-<hash>(long, long, …)`: the mangled JVM name of a function with Color parameters; not the `$default` bridge. */
    private fun colorsFactory(defaultsName: String): Method = Class.forName("$componentPackage.$defaultsName").methods
        .first { (it.name == "colors" || it.name.startsWith("colors-")) && !it.name.endsWith("\$default") && it.parameterCount > 0 }

    private companion object {
        const val FIRST_TEST_COLOR = 0xFF000001L
    }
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

private fun classOrNull(name: String): Class<*>? = try {
    Class.forName(name)
} catch (_: ClassNotFoundException) {
    null
}

private fun defaultsInstance(factory: Method): Any = factory.declaringClass.getField("INSTANCE").get(null)

private fun Color.packed(): Long = value.toLong()

private fun Any.color(property: String): Color {
    val getter = "get" + property.replaceFirstChar(Char::uppercase)
    val method = javaClass.methods.first { it.name == getter || it.name.startsWith("$getter-") }
    return Color((method.invoke(this) as Long).toULong())
}