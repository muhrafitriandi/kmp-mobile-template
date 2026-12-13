package com.yandey.kmplate.core.common.locale

/**
 * The languages the app's strings ship in (composeResources `values-<code>`), as ISO 639 codes; the first is the
 * default, the one in `values/`. `LocalizationTest` reads this list: every module needs each language's strings, and
 * iOS `CFBundleLocalizations` must list the same languages.
 */
public object AppLanguages {
    /** Every shipped language; the first is the default. */
    public val supported: List<String> = listOf("en", "id")

    /** The language in `values/`, shown when the device's language isn't shipped. */
    public val default: String = supported.first()

    /** Old ISO 639 codes that Android can still report, to the current ones. */
    private val legacyCodes = mapOf("in" to "id", "iw" to "he", "ji" to "yi")

    /**
     * The locale the UI shows on a device set to [deviceTag]: the tag itself (with the current language code) when
     * the app ships its language, otherwise [default], because Compose resources then fall back to `values/`.
     * "id-ID" and "in-ID" give "id-ID", "fr-FR" gives "en".
     */
    public fun uiLocaleTag(deviceTag: String): String {
        val parts = deviceTag.replace('_', '-').split('-')
        val language = parts.first().lowercase().let { legacyCodes[it] ?: it }
        return if (language in supported) (listOf(language) + parts.drop(1)).joinToString("-") else default
    }
}