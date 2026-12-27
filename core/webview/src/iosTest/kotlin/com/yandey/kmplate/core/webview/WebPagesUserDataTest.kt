package com.yandey.kmplate.core.webview

import com.yandey.kmplate.core.testing.coroutines.TestAppDispatchers
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import platform.Foundation.NSDate
import platform.Foundation.NSHTTPCookie
import platform.Foundation.NSHTTPCookieDomain
import platform.Foundation.NSHTTPCookieExpires
import platform.Foundation.NSHTTPCookieName
import platform.Foundation.NSHTTPCookiePath
import platform.Foundation.NSHTTPCookieValue
import platform.Foundation.NSRunLoop
import platform.Foundation.dateWithTimeIntervalSinceNow
import platform.Foundation.runUntilDate
import platform.WebKit.WKWebsiteDataStore
import kotlin.test.Test

/** On the simulator's own web view, whose cookies every page of the app shares. */
class WebPagesUserDataTest {
    private val cookies = WKWebsiteDataStore.defaultDataStore().httpCookieStore

    @Test
    fun aSignInKeptByAPage_isGone() {
        waitUntilDone { done -> cookies.setCookie(signIn()) { done() } }
        cookieNames() shouldBe listOf("session")

        waitUntilDone { done ->
            CoroutineScope(Dispatchers.Main).launch {
                WebPagesUserData(TestAppDispatchers(Dispatchers.Main)).clear()
                done()
            }
        }

        cookieNames() shouldBe emptyList()
    }

    private fun signIn(): NSHTTPCookie = checkNotNull(
        NSHTTPCookie.cookieWithProperties(
            mapOf(
                NSHTTPCookieDomain to "help.example.com",
                NSHTTPCookiePath to "/",
                NSHTTPCookieName to "session",
                NSHTTPCookieValue to "ada",
                NSHTTPCookieExpires to NSDate.dateWithTimeIntervalSinceNow(3600.0),
            ),
        ),
    )

    private fun cookieNames(): List<String> {
        var names = emptyList<String>()
        waitUntilDone { done ->
            cookies.getAllCookies { all ->
                names = all.orEmpty().filterIsInstance<NSHTTPCookie>().map { it.name }
                done()
            }
        }
        return names
    }

    /** The web view answers on the main thread, which is the test's own. */
    private fun waitUntilDone(start: (done: () -> Unit) -> Unit) {
        var isDone = false
        start { isDone = true }
        repeat(100) { if (!isDone) NSRunLoop.mainRunLoop.runUntilDate(NSDate.dateWithTimeIntervalSinceNow(0.1)) }
        check(isDone) { "The web view did not answer in ten seconds" }
    }
}