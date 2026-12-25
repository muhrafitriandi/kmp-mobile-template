package com.yandey.kmplate.core.webview

import org.koin.core.annotation.Single

/**
 * Reads a page that ships with the app, for [WebPage]. Inject it into a ViewModel, with the HTML in the feature's
 * `composeResources/files`:
 *
 * ```
 * val address = bundledPages.read { Res.readBytes("files/feedback.html") }
 * ```
 *
 * An interface, because a test can't always read or draw the page: a host test has no resources, and Compose's test scene on
 * iOS can't hold a web view. It uses `BundledPages { bundledPage("<p>Hi</p>") }`.
 */
fun interface BundledPages {
    /** The page whose HTML [bytes] returns. */
    suspend fun read(bytes: suspend () -> ByteArray): WebAddress
}

@Single
internal class BundledPagesImpl : BundledPages {
    override suspend fun read(bytes: suspend () -> ByteArray): WebAddress = bundledPage(bytes().decodeToString())
}

/**
 * [html] as a page of the app: it needs no network and no entry in the allowed sites. It is alone on an address of its own, so
 * every link in it leaves the app through `onExternalLink`, and it can only embed `https` content.
 *
 * Never build [html] from a text of a user or a server: that text could bring a script. Send it with a [WebBridge] instead.
 */
fun bundledPage(html: String): WebAddress = WebAddress("https://$BUNDLED_HOST/", WebSites(setOf(BUNDLED_HOST)), html)

/** `.invalid` never leads to a site (RFC 2606), so no real page can claim to be this one. */
private const val BUNDLED_HOST = "app.invalid"