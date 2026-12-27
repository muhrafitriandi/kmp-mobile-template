package com.yandey.kmplate.core.webview

import android.graphics.Bitmap
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread
import kotlin.test.Test

/**
 * A 404 that really comes from a server, on the device itself: an answer made up in `shouldInterceptRequest`, as in the other
 * tests, isn't reported by the web view of every Android version.
 */
class MissingPageTest : WebViewTest() {
    @Test
    fun aMissingPage_fails() = ServerSocket(0, 1, InetAddress.getByName(LOOPBACK)).use { server ->
        thread(isDaemon = true) { answerNotFound(server) }

        load("http://$LOOPBACK:${server.localPort}/faq", LoopbackClient())

        waitFor { state.status == WebPageStatus.FAILED }
    }

    /** Lets the test's own server through, which has no `https` address. What it does with an answer is the real client's. */
    private inner class LoopbackClient : WebPageClient(WebSites.parse("help.example.com"), state) {
        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? = null

        override fun onPageStarted(
            view: WebView,
            url: String,
            favicon: Bitmap?,
        ) = Unit
    }

    private companion object {
        const val LOOPBACK = "127.0.0.1"
        val NOT_FOUND = listOf("HTTP/1.1 404 Not Found", "Content-Type: text/html", "Content-Length: 4", "Connection: close", "", "Gone").joinToString("\r\n")

        /** Until the test closes the [server]. Reads the request first, or the answer can be lost with the connection. */
        fun answerNotFound(server: ServerSocket) {
            while (!server.isClosed) {
                try {
                    server.accept().use { socket ->
                        socket.getInputStream().bufferedReader().lineSequence().takeWhile { it.isNotEmpty() }.count()
                        socket.getOutputStream().write(NOT_FOUND.encodeToByteArray())
                    }
                } catch (_: IOException) {
                    // The web view gave this connection up, or the test is over.
                }
            }
        }
    }
}