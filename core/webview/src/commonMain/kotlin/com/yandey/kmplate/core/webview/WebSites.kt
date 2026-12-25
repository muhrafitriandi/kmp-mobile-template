package com.yandey.kmplate.core.webview

import androidx.compose.runtime.Immutable
import com.yandey.kmplate.core.common.result.Error
import com.yandey.kmplate.core.common.result.Result

/** Why a page can't be shown in the app. */
enum class WebPageError : Error {
    /** Its site isn't in the environment's list, or it isn't an ordinary `https` address. */
    SITE_NOT_ALLOWED,
}

/**
 * The sites the app shows inside itself, from `<ENV>_CORE_WEBVIEW_ALLOWED_SITES_STRING`: host names separated by commas
 * (`help.example.com`, or `https://help.example.com/`), `*.example.com` for every site below one, or `none`. Inject it into a
 * ViewModel and turn a URL into a [WebAddress], the only thing [WebPage] shows.
 */
class WebSites internal constructor(private val hosts: Set<String>) {
    /** [url] as an address that may be shown, or why not. */
    fun address(url: String): Result<WebAddress, WebPageError> {
        val trimmed = url.trim()
        return if (allows(trimmed)) Result.Success(WebAddress(trimmed, this)) else Result.Failure(WebPageError.SITE_NOT_ALLOWED)
    }

    /**
     * Reads the host itself and refuses whatever a browser could read another way: a user name ("https://help.example.com@evil.test"),
     * a backslash, spaces, a port. A parser that is more lenient than the web view would let such a URL through.
     */
    internal fun allows(url: String): Boolean {
        val host = HTTPS_URL.matchEntire(url)?.groupValues?.get(1)?.lowercase() ?: return false
        return host in hosts || hosts.any { it.startsWith(ANY_BELOW) && host.endsWith(it.removePrefix("*")) }
    }

    /** Where messages may come from, as the web view's rules write it: each entry of the list with `https` in front. */
    internal val origins: Set<String> get() = hosts.mapTo(mutableSetOf()) { "https://$it" }

    /** Creates the list. */
    companion object {
        /**
         * Reads the environment's value. An app never calls this itself: it injects [WebSites], and a ViewModel's test makes its own
         * with `WebSites.parse("help.example.com")`.
         * Fails, and so stops the app at start-up, on an entry that isn't a host name, so a typo never ships as "nothing is allowed", or as too much.
         */
        fun parse(value: String): WebSites {
            if (value.trim() == NO_SITES) return WebSites(emptySet())
            // A site's plain address, as a browser shows it, can only mean its host. One with a path, a port or `http` can't.
            val hosts = value.split(',').map { it.trim().lowercase().removePrefix("https://").removeSuffix("/") }
            val invalid = hosts.filterNot { HOST.matches(it.removePrefix(ANY_BELOW)) }
            check(invalid.isEmpty()) {
                "Invalid ALLOWED_SITES entries $invalid; expected \"$NO_SITES\" or host names such as help.example.com or *.example.com, comma-separated"
            }
            return WebSites(hosts.toSet())
        }

        private const val NO_SITES = "none"
        private const val ANY_BELOW = "*."

        /** At least two labels, so `*.com` and `localhost` aren't sites. */
        private val HOST = Regex("""[a-z0-9]([a-z0-9-]*[a-z0-9])?(\.[a-z0-9]([a-z0-9-]*[a-z0-9])?)+""")
        private val HTTPS_URL = Regex("""https://([a-z0-9.-]+)([/?#][^\s\\]*)?""", RegexOption.IGNORE_CASE)
    }
}

/**
 * A page on one of the allowed sites, from [WebSites.address], or one that ships with the app, from [BundledPages]. There is no
 * other way to make one, so an unchecked URL can't reach [WebPage].
 *
 * @property url The page's URL.
 */
@Immutable
class WebAddress internal constructor(
    val url: String,
    internal val sites: WebSites,
    internal val html: String? = null,
) {
    override fun equals(other: Any?): Boolean = other is WebAddress && other.url == url && other.html == html

    override fun hashCode(): Int = url.hashCode()

    override fun toString(): String = "WebAddress($url)"
}