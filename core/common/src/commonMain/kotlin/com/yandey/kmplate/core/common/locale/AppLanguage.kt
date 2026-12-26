package com.yandey.kmplate.core.common.locale

/**
 * The languages the app's strings ship in (composeResources `values-<code>`); the first is the default, the one in
 * `values/`. `LocalizationTest` reads this list: every module needs each language's strings, and iOS
 * `CFBundleLocalizations` and Android's `locales_config.xml` must list the same languages.
 *
 * @property code The ISO 639 code.
 * @property ownName Its name in itself, as a list of languages shows it.
 */
enum class AppLanguage(
    val code: String,
    val ownName: String,
) {
    /** The default, shown when the app doesn't ship the phone's language. */
    ENGLISH("en", "English"),

    /** Bahasa Indonesia. */
    INDONESIAN("id", "Bahasa Indonesia"),
    ;

    /**
     * The locale for a user who picked this language on a phone set to [phoneTags]: the phone's own variant of it, so
     * English on a British phone ("en-GB") keeps British dates, otherwise the code alone.
     */
    fun tagOn(phoneTags: List<String>): String = phoneTags.firstOrNull { of(it) == this }?.let(::uiLocaleTag) ?: code

    /** The default, and finding a language by its tag. */
    companion object {
        /** The language in `values/`. */
        val DEFAULT: AppLanguage = entries.first()

        /** Old ISO 639 codes that Android can still report, to the current ones. */
        private val legacyCodes = mapOf("in" to "id", "iw" to "he", "ji" to "yi")

        /** The language of [tag] ("in-ID" gives [INDONESIAN]), or null when the app doesn't ship it. */
        fun of(tag: String): AppLanguage? {
            val code = tag.parts().first().lowercase().let { legacyCodes[it] ?: it }
            return entries.firstOrNull { it.code == code }
        }

        /**
         * The locale the UI shows on a device set to [deviceTag]: the tag itself (with the current language code) when
         * the app ships its language, otherwise [DEFAULT], because Compose resources then fall back to `values/`.
         * "id-ID" and "in-ID" give "id-ID", "fr-FR" gives "en".
         */
        fun uiLocaleTag(deviceTag: String): String {
            val language = of(deviceTag) ?: return DEFAULT.code
            return (listOf(language.code) + deviceTag.parts().drop(1)).joinToString("-")
        }

        private fun String.parts(): List<String> = replace('_', '-').split('-')
    }
}