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

    /** `AppLanguages.supported` in core:common, read from its source: the one list of the app's languages. */
    private val appLanguages: List<String> by lazy {
        val source = File(repoRoot, APP_LANGUAGES_SOURCE).readText()
        val list = checkNotNull(SUPPORTED_DECLARATION.find(source)) { "no `val supported = listOf(...)` in $APP_LANGUAGES_SOURCE" }
        QUOTED.findAll(list.groupValues[1]).map { it.groupValues[1] }.toList()
    }

    /** Every language but the default, which lives in `values/`. */
    private val translatedLocales: List<String> get() = appLanguages.drop(1)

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
            translatedLocales.flatMap { locale ->
                val file = File(default.parentFile.parentFile, "$DEFAULT_VALUES-$locale/$STRINGS_FILE")
                val where = file.relativeTo(repoRoot).invariantSeparatorsPath
                if (!file.exists()) return@flatMap listOf("$where is missing")
                english.differencesTo(Strings.read(file)).map { "$where: $it" }
            }
        }

        problems.shouldBeEmpty()
    }

    @Test
    fun legacyLocaleCodes_areLeftToTheBuild() {
        // The CMP convention plugin builds `values-in/` from `values-id/`; a hand-written copy would only drift from it.
        val handWritten = defaultFiles.flatMap { default ->
            LEGACY_CODES.values.map { legacy -> File(default.parentFile.parentFile, "$DEFAULT_VALUES-$legacy") }.filter { it.exists() }
        }

        handWritten.map { it.relativeTo(repoRoot).invariantSeparatorsPath }.shouldBeEmpty()
    }

    @Test
    fun ios_declaresTheAppLanguages() {
        val plist = File(repoRoot, IOS_INFO_PLIST).readText()
        val declared = BUNDLE_LOCALIZATIONS.find(plist)?.groupValues?.get(1)?.let { array -> PLIST_STRING.findAll(array).map { it.groupValues[1] }.toList() }

        val problems = if (declared == appLanguages) emptyList() else listOf("$IOS_INFO_PLIST CFBundleLocalizations is $declared, not $appLanguages")
        problems.shouldBeEmpty()
    }

    @Test
    fun android_offersTheAppLanguages() {
        val declared = LOCALE_NAME.findAll(File(repoRoot, ANDROID_LOCALES).readText()).map { it.groupValues[1] }.toList()

        val problems = if (declared == appLanguages) emptyList() else listOf("$ANDROID_LOCALES lists $declared, not $appLanguages")
        problems.shouldBeEmpty()
    }

    @Test
    fun android_keepsTheScreenOpen_whenTheLanguageChanges() {
        // Without this the system starts the activity again, and the screen is black for a moment (ADR 0039).
        val handled = CONFIG_CHANGES.find(File(repoRoot, ANDROID_MANIFEST).readText())?.groupValues?.get(1)?.split('|').orEmpty()

        (listOf("locale", "layoutDirection") - handled.toSet()).map { "$ANDROID_MANIFEST configChanges lacks $it" }.shouldBeEmpty()
    }

    /** Keys to text (with placeholders), arrays to their sizes, and plurals to their text per quantity. */
    private data class Strings(
        val texts: Map<String, String>,
        val arrays: Map<String, Int>,
        val plurals: Map<String, Map<String, String>>,
    ) {
        fun differencesTo(other: Strings): List<String> = buildList {
            (texts.keys - other.texts.keys).forEach { add("missing string $it") }
            (other.texts.keys - texts.keys).forEach { add("string $it is not in the default locale") }
            texts.keys.intersect(other.texts.keys).filter { placeholders(texts.getValue(it)) != placeholders(other.texts.getValue(it)) }
                .forEach { add("string $it has other placeholders than the default locale") }
            (arrays.keys - other.arrays.keys).forEach { add("missing string-array $it") }
            arrays.keys.intersect(other.arrays.keys).filter { arrays[it] != other.arrays[it] }
                .forEach { add("string-array $it has ${other.arrays[it]} items, not ${arrays[it]}") }
            addAll(pluralDifferencesTo(other))
        }

        /**
         * Each language has its own quantities (Indonesian only `other`, English `one` and `other`), so only `other` is
         * required. A translated `other` takes the placeholders of the default `other`; any other quantity may drop some
         * ("One article") but never adds one.
         */
        private fun pluralDifferencesTo(other: Strings): List<String> = buildList {
            (plurals.keys - other.plurals.keys).forEach { add("missing plurals $it") }
            (other.plurals.keys - plurals.keys).forEach { add("plurals $it is not in the default locale") }
            listOf(this@Strings, other).forEach { strings ->
                strings.plurals.filterValues { OTHER !in it }.keys.forEach { add("plurals $it has no `$OTHER` item") }
            }
            plurals.keys.intersect(other.plurals.keys).forEach { name ->
                val expected = placeholders(plurals.getValue(name)[OTHER].orEmpty())
                if (placeholders(other.plurals.getValue(name)[OTHER].orEmpty()) != expected) add("plurals $name has other placeholders than the default locale")
                (plurals.getValue(name).values + other.plurals.getValue(name).values)
                    .filterNot { expected.containsAll(placeholders(it)) }
                    .forEach { add("plurals $name has a placeholder its `$OTHER` item lacks: $it") }
            }
        }

        companion object {
            private val PLACEHOLDER = Regex("""%\d+\$[a-z]""")
            private const val OTHER = "other"

            fun placeholders(text: String): Set<String> = PLACEHOLDER.findAll(text).map { it.value }.toSet()

            fun read(file: File): Strings {
                val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
                fun elements(tag: String) = root.getElementsByTagName(tag).let { list -> (0 until list.length).map { list.item(it) as Element } }
                return Strings(
                    texts = elements("string").associate { it.getAttribute("name") to it.textContent },
                    arrays = elements("string-array").associate { it.getAttribute("name") to it.getElementsByTagName("item").length },
                    plurals = elements("plurals").associate { plural ->
                        val items = plural.getElementsByTagName("item").let { list -> (0 until list.length).map { list.item(it) as Element } }
                        plural.getAttribute("name") to items.associate { it.getAttribute("quantity") to it.textContent }
                    },
                )
            }
        }
    }

    private companion object {
        /** Add a language to `AppLanguages.supported`; this test then lists every file it needs and checks what Android and iOS offer. */
        const val APP_LANGUAGES_SOURCE = "core/common/src/commonMain/kotlin/com/yandey/kmplate/core/common/locale/AppLanguages.kt"
        const val IOS_INFO_PLIST = "iosApp/iosApp/Info.plist"
        const val ANDROID_LOCALES = "androidApp/src/main/res/xml/locales_config.xml"
        const val ANDROID_MANIFEST = "androidApp/src/main/AndroidManifest.xml"
        val CONFIG_CHANGES = Regex("""android:configChanges="([^"]+)"""")
        val LOCALE_NAME = Regex("""<locale android:name="([^"]+)"""")
        val SUPPORTED_DECLARATION = Regex("""val supported: List<String> = listOf\(([^)]*)\)""")
        val QUOTED = Regex(""""([^"]+)"""")
        val BUNDLE_LOCALIZATIONS = Regex("""<key>CFBundleLocalizations</key>\s*<array>(.*?)</array>""", RegexOption.DOT_MATCHES_ALL)
        val PLIST_STRING = Regex("""<string>([^<]+)</string>""")

        /**
         * Android's `java.util.Locale` reports some languages by their old ISO code (Indonesian as `in`), and Compose
         * resources match that code as is; iOS uses the new one. The build adds those folders
         * (`ComposeResourcesConfig.LEGACY_LOCALE_CODES` in build-logic), so a module never writes one.
         */
        val LEGACY_CODES = mapOf("id" to "in", "he" to "iw", "yi" to "ji")
        const val STRINGS_FILE = "strings.xml"
        const val DEFAULT_VALUES = "values"
        const val COMPOSE_RESOURCES = "composeResources"
        const val BUILD_DIRECTORY = "build"
    }
}