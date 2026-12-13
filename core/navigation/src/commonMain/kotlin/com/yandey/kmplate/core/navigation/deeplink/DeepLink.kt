package com.yandey.kmplate.core.navigation.deeplink

import com.yandey.kmplate.core.navigation.NavRoute

/**
 * A link that opens the app, `scheme://host/segment/…?key=value`, split into what a [DeepLinkParser] needs. Plain Kotlin,
 * so the same parsing runs on Android and iOS. Segments and query values are percent-decoded; an empty segment is dropped.
 *
 * @property scheme The scheme, lowercased, e.g. "kmplate".
 * @property host The host, lowercased: the feature the link belongs to.
 * @property path The decoded path segments.
 * @property query The decoded query parameters; a repeated key keeps its last value.
 */
public data class DeepLink(
    val scheme: String,
    val host: String,
    val path: List<String>,
    val query: Map<String, String>,
) {
    /** Parses a URL into a [DeepLink]. */
    public companion object {
        /** `null` when [url] isn't `scheme://host…`. */
        public fun parse(url: String): DeepLink? {
            val match = DEEP_LINK.matchEntire(url.trim()) ?: return null
            val (scheme, host, path, query) = match.destructured
            return DeepLink(
                scheme = scheme.lowercase(),
                host = host.lowercase(),
                path = path.split('/').filter { it.isNotEmpty() }.map(::percentDecode),
                query = query.split('&').filter { it.isNotEmpty() }.associate { pair ->
                    percentDecode(pair.substringBefore('=')) to percentDecode(pair.substringAfter('=', ""))
                },
            )
        }

        private val DEEP_LINK = Regex("""([A-Za-z][A-Za-z0-9+.-]*)://([^/?#]+)([^?#]*)(?:\?([^#]*))?(?:#.*)?""")
    }
}

/** One feature's links: the back stack to show for a link it owns, or `null` when the link isn't its own or is malformed. */
public fun interface DeepLinkParser {
    /** The back stack for [link], or `null` when this feature doesn't own it or it is malformed. */
    public fun parse(link: DeepLink): List<NavRoute>?
}

/**
 * The back stack for [url]: the first parser's answer, or just [startRoute] for anything no parser understands (unknown
 * host, bad id, not a link). A deep link never leaves the user on an empty or wrong screen.
 */
public fun resolveDeepLink(
    url: String,
    parsers: List<DeepLinkParser>,
    startRoute: NavRoute,
): List<NavRoute> {
    val link = DeepLink.parse(url) ?: return listOf(startRoute)
    return parsers.firstNotNullOfOrNull { it.parse(link) }?.takeIf { it.isNotEmpty() } ?: listOf(startRoute)
}

private fun percentDecode(text: String): String {
    if ('%' !in text) return text
    val bytes = ArrayList<Byte>(text.length)
    var index = 0
    while (index < text.length) {
        val char = text[index]
        val hex = if (char == '%' && index + 2 <= text.lastIndex) text.substring(index + 1, index + ESCAPE_LENGTH).toIntOrNull(HEX) else null
        if (hex != null) {
            bytes += hex.toByte()
            index += ESCAPE_LENGTH
        } else {
            char.toString().encodeToByteArray().forEach { bytes += it }
            index++
        }
    }
    return bytes.toByteArray().decodeToString()
}

private const val HEX = 16
private const val ESCAPE_LENGTH = 3