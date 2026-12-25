package com.yandey.kmplate.core.webview

/** What to do when a page wants to go somewhere. */
internal enum class NavigationDecision {
    LOAD,

    /** A link the user tapped that leaves the allowed sites: the screen decides, usually with the browser. */
    OPEN_OUTSIDE,
    REFUSE,
}

/**
 * The one rule for both platforms. The page itself stays on the allowed sites; content it embeds ([mainFrame] false, such as a
 * video) is the site's own choice and only has to be `https`.
 */
internal fun WebSites.decide(
    url: String,
    mainFrame: Boolean,
    tapped: Boolean,
): NavigationDecision = when {
    !mainFrame -> if (url.startsWith("https://", ignoreCase = true) || url in EMPTY_FRAMES) NavigationDecision.LOAD else NavigationDecision.REFUSE
    allows(url) -> NavigationDecision.LOAD
    tapped -> NavigationDecision.OPEN_OUTSIDE
    else -> NavigationDecision.REFUSE
}

private val EMPTY_FRAMES = setOf("about:blank", "about:srcdoc")