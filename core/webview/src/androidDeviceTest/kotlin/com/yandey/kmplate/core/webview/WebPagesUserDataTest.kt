package com.yandey.kmplate.core.webview

import android.webkit.CookieManager
import androidx.test.platform.app.InstrumentationRegistry
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.testing.coroutines.TestAppDispatchers
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlin.test.Test

/** On the device's own web view, whose cookies every page of the app shares. */
class WebPagesUserDataTest : WebViewTest() {
    private val data = WebPagesUserData(InstrumentationRegistry.getInstrumentation().targetContext, TestAppDispatchers(Dispatchers.Main))

    @Test
    fun aSignInKeptByAPage_isGone() {
        load("<title>Help</title>") // the first web view makes its folder
        val cookies = CookieManager.getInstance()
        cookies.setCookie(PAGE, "session=ada; Max-Age=3600")
        cookies.getCookie(PAGE).shouldNotBeNull()

        runBlocking { data.clear() } shouldBe Result.Success(Unit)

        cookies.getCookie(PAGE).shouldBeNull()
    }
}