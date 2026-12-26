package com.yandey.kmplate.core.common.locale

/**
 * The languages the app's strings ship in (composeResources `values-<code>`), as ISO 639 codes; the first is the
 * default, the one in `values/`. `LocalizationTest` reads this list: every module needs each language's strings, and
 * iOS `CFBundleLocalizations` must list the same languages.
 */
object AppLanguages {
    /** Every shipped language; the first is the default. */
    val supported: List<String> = listOf("en", "id")

    /** The language in `values/`, shown when the device's language isn't shipped. */
    val default: String = supported.first()

    /** Each language's name in itself, as a list of languages shows it. */
    val names: Map<String, String> = mapOf("en" to "English", "id" to "Bahasa Indonesia")

    /** Old ISO 639 codes that Android can still report, to the current ones. */
    private val legacyCodes = mapOf("in" to "id", "iw" to "he", "ji" to "yi")

    /**
     * The locale the UI shows on a device set to [deviceTag]: the tag itself (with the current language code) when
     * the app ships its language, otherwise [default], because Compose resources then fall back to `values/`.
     * "id-ID" and "in-ID" give "id-ID", "fr-FR" gives "en".
     */
    fun uiLocaleTag(deviceTag: String): String {
        val language = codeOf(deviceTag) ?: return default
        return (listOf(language) + deviceTag.parts().drop(1)).joinToString("-")
    }

    /** The language of [tag] as its code in [supported] ("in-ID" gives "id"), or null when the app doesn't ship it. */
    fun codeOf(tag: String): String? = tag.parts().first().lowercase().let { legacyCodes[it] ?: it }.takeIf { it in supported }

    /**
     * The locale for a user who picked [code] on a phone set to [phoneTags]: the phone's own variant of it, so "en" on a
     * British phone ("en-GB") keeps British dates, otherwise the code alone.
     */
    fun tagOf(code: String, phoneTags: List<String>): String = phoneTags.firstOrNull { codeOf(it) == code }?.let(::uiLocaleTag) ?: code

    private fun String.parts(): List<String> = replace('_', '-').split('-')
}