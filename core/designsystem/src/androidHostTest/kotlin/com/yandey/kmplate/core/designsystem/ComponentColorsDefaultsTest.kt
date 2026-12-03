package com.yandey.kmplate.core.designsystem

import androidx.compose.ui.graphics.Color
import io.kotest.assertions.assertSoftly
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.serialization.json.JsonObject
import java.lang.reflect.Method
import kotlin.test.Test

/**
 * Every implemented component's colors override (spec `groups.colors.call`, e.g. `ContentCardDefaults.colors`):
 * each argument lands in the same-named field, so a swapped positional argument can't recolor a component, and a colors
 * object built without arguments keeps every theme color (all [Color.Unspecified]).
 */
class ComponentColorsDefaultsTest {
    private val factories: List<Pair<String, Method>> = IMPLEMENTED.mapNotNull { name ->
        val colorsGroup = (SpecFiles.component(name)["groups"] as? JsonObject)?.get("colors") as? JsonObject
        colorsGroup?.let { name to colorsFactory(it.string("call").substringBefore(".colors")) }
    }

    @Test
    fun everyColorsArgument_landsInTheSameNamedField() {
        factories.shouldNotBeEmpty()
        assertSoftly {
            factories.forEach { (component, factory) ->
                // A distinct color per parameter (Color is an inline class: the JVM method takes its packed Long).
                val arguments = factory.parameters.indices.map { Color(0xFF000001L + it).packed() }
                val colors = factory.invoke(defaultsInstance(factory), *arguments.toTypedArray())
                factory.parameters.forEachIndexed { index, parameter ->
                    withClue("$component colors(${parameter.name})") { colors.color(parameter.name) shouldBe Color(0xFF000001L + index) }
                }
            }
        }
    }

    @Test
    fun colorsWithoutArguments_keepEveryThemeColor() {
        assertSoftly {
            factories.forEach { (component, factory) ->
                val colors = factory.returnType.getConstructor().newInstance()
                factory.parameters.forEach { parameter -> withClue("$component ${parameter.name}") { colors.color(parameter.name) shouldBe Color.Unspecified } }
            }
        }
    }
}

/** `colors-<hash>(long, long, …)`: the mangled JVM name of a function with Color parameters; not the `$default` bridge. */
private fun colorsFactory(defaultsName: String): Method = Class.forName("$COMPONENT_PACKAGE.$defaultsName").methods
    .first { (it.name == "colors" || it.name.startsWith("colors-")) && !it.name.endsWith("\$default") && it.parameterCount > 0 }

private fun defaultsInstance(factory: Method): Any = factory.declaringClass.getField("INSTANCE").get(null)

private fun Color.packed(): Long = value.toLong()

private fun Any.color(property: String): Color {
    val getter = "get" + property.replaceFirstChar(Char::uppercase)
    val method = javaClass.methods.first { it.name == getter || it.name.startsWith("$getter-") }
    return Color((method.invoke(this) as Long).toULong())
}