package com.yandey.kmplate.core.platform

import com.yandey.kmplate.core.common.result.Result

/** The URLs [ExternalActions.openUrl] hands to another app. */
object ExternalUrls {
    /**
     * The schemes another app may receive. An allowlist, not a blocklist: `file:` would expose app files, `intent:` and
     * custom schemes can start arbitrary components, and `javascript:` runs code in a browser.
     */
    val ALLOWED_SCHEMES: Set<String> = setOf("https", "http", "mailto", "tel")

    /** [url] trimmed, if its scheme is allowed and something follows it; otherwise [ExternalActionError.UnsupportedUrl]. */
    fun validate(url: String): Result<String, ExternalActionError> {
        val trimmed = url.trim()
        val scheme = trimmed.substringBefore(':', missingDelimiterValue = "").lowercase()
        val rest = trimmed.substringAfter(':', missingDelimiterValue = "").removePrefix("//")
        val valid = scheme in ALLOWED_SCHEMES && rest.isNotBlank() && trimmed.none { it.isWhitespace() }
        return if (valid) Result.Success(trimmed) else Result.Failure(ExternalActionError.UnsupportedUrl)
    }
}