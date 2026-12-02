package com.yandey.kmplate.core.designsystem

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File

/** The design system spec files at the repository root (tests run in the module directory, so walk up to find them). */
internal object SpecFiles {
    private const val SPEC_PATH = "docs/design-system/scripts/spec.js"
    private const val TOKENS_PATH = "docs/design-system/styles/tokens.css"
    private const val SPEC_MARKER = "window.DS_SPEC = "
    private val CSS_PX_VARIABLE = Regex("""--([\w-]+):\s*(-?[\d.]+)px;""")

    val spec: JsonObject by lazy {
        val source = find(SPEC_PATH).readText()
        Json.parseToJsonElement(source.substring(source.indexOf(SPEC_MARKER) + SPEC_MARKER.length).trim().removeSuffix(";")).jsonObject
    }

    /** `--md-space-l: 16px;` → "md-space-l" to 16. Only pixel values. */
    val cssPixels: Map<String, Float> by lazy {
        CSS_PX_VARIABLE.findAll(find(TOKENS_PATH).readText()).associate { it.groupValues[1] to it.groupValues[2].toFloat() }
    }

    fun component(name: String): JsonObject = spec.getValue("components").jsonArray.map { it.jsonObject }.first { it.string("name") == name }

    private fun find(path: String): File = generateSequence(File("").absoluteFile) { it.parentFile }.map { File(it, path) }.firstOrNull { it.isFile }
        ?: error("$path not found above ${File("").absolutePath}")
}

internal fun JsonObject.string(key: String, fallback: String? = null): String = this[key]?.jsonPrimitive?.content ?: fallback ?: error("no $key in $this")

internal fun JsonObject.obj(key: String): JsonObject = getValue(key).jsonObject

internal fun JsonObject.float(key: String): Float = getValue(key).jsonPrimitive.content.toFloat()

internal fun JsonElement?.stringOrNull(): String? = (this as? kotlinx.serialization.json.JsonPrimitive)?.takeIf { it.isString }?.content