package com.yandey.kmplate.architecture

import io.kotest.matchers.collections.shouldBeEmpty
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test

/**
 * Every module with strings ships them in every supported locale, with the same keys, the same placeholders and the
 * same array sizes (kmp-compose-components, "String resources"). A missing translation fails here, not in front of a user.
 */
class LocalizationTest {
    private val repoRoot = File("..").canonicalFile // the test runs in architecture-test/

    private val defaultFiles: List<File> by lazy {
        repoRoot.walkTopDown()
            .onEnter { it.name != BUILD_DIRECTORY && !it.name.startsWith(".") }
            .filter { it.name == STRINGS_FILE && it.parentFile.name == DEFAULT_VALUES && it.parentFile.parentFile.name == COMPOSE_RESOURCES }
            .toList()
    }

    @Test
    fun stringResources_areFound() {
        (if (defaultFiles.isEmpty()) listOf("no composeResources/values/strings.xml under $repoRoot") else emptyList()).shouldBeEmpty()
    }

    @Test
    fun everyLocale_hasEveryKey_withTheSamePlaceholders() {
        val problems = defaultFiles.flatMap { default ->
            val english = Strings.read(default)
            SUPPORTED_LOCALES.flatMap { locale ->
                val file = File(default.parentFile.parentFile, "$DEFAULT_VALUES-$locale/$STRINGS_FILE")
                val where = file.relativeTo(repoRoot).invariantSeparatorsPath
                if (!file.exists()) return@flatMap listOf("$where is missing")
                english.differencesTo(Strings.read(file)).map { "$where: $it" }
            }
        }

        problems.shouldBeEmpty()
    }

    @Test
    fun legacyLocaleCodes_areExactCopies() {
        val problems = defaultFiles.flatMap { default ->
            LEGACY_CODES.mapNotNull { (locale, legacy) ->
                val file = File(default.parentFile.parentFile, "$DEFAULT_VALUES-$locale/$STRINGS_FILE")
                val copy = File(default.parentFile.parentFile, "$DEFAULT_VALUES-$legacy/$STRINGS_FILE")
                val where = copy.relativeTo(repoRoot).invariantSeparatorsPath
                when {
                    !copy.exists() -> "$where is missing (copy of $DEFAULT_VALUES-$locale)"
                    file.exists() && copy.readText() != file.readText() -> "$where differs from $DEFAULT_VALUES-$locale: copy it again"
                    else -> null
                }
            }
        }

        problems.shouldBeEmpty()
    }

    /** Keys to text (with placeholders) and arrays to their sizes. */
    private data class Strings(
        val texts: Map<String, String>,
        val arrays: Map<String, Int>,
    ) {
        fun differencesTo(other: Strings): List<String> = buildList {
            (texts.keys - other.texts.keys).forEach { add("missing string $it") }
            (other.texts.keys - texts.keys).forEach { add("string $it is not in the default locale") }
            texts.keys.intersect(other.texts.keys).filter { placeholders(texts.getValue(it)) != placeholders(other.texts.getValue(it)) }
                .forEach { add("string $it has other placeholders than the default locale") }
            (arrays.keys - other.arrays.keys).forEach { add("missing string-array $it") }
            arrays.keys.intersect(other.arrays.keys).filter { arrays[it] != other.arrays[it] }
                .forEach { add("string-array $it has ${other.arrays[it]} items, not ${arrays[it]}") }
        }

        companion object {
            private val PLACEHOLDER = Regex("""%\d+\$[a-z]""")

            fun placeholders(text: String): Set<String> = PLACEHOLDER.findAll(text).map { it.value }.toSet()

            fun read(file: File): Strings {
                val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
                fun elements(tag: String) = root.getElementsByTagName(tag).let { list -> (0 until list.length).map { list.item(it) as Element } }
                return Strings(
                    texts = elements("string").associate { it.getAttribute("name") to it.textContent },
                    arrays = elements("string-array").associate { it.getAttribute("name") to it.getElementsByTagName("item").length },
                )
            }
        }
    }

    private companion object {
        /** Add a locale here and to iOS `CFBundleLocalizations`; this test then lists every file it needs. */
        val SUPPORTED_LOCALES = listOf("id")

        /**
         * Android's `java.util.Locale` reports some languages by their old ISO code (Indonesian as `in`), and Compose
         * resources match that code as is; iOS uses the new one. So `values-in` is an exact copy of `values-id`.
         */
        val LEGACY_CODES = mapOf("id" to "in")
        const val STRINGS_FILE = "strings.xml"
        const val DEFAULT_VALUES = "values"
        const val COMPOSE_RESOURCES = "composeResources"
        const val BUILD_DIRECTORY = "build"
    }
}