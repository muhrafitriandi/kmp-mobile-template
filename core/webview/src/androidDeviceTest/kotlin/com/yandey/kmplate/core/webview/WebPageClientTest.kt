package com.yandey.kmplate.core.webview

import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class WebPageClientTest : WebViewTest() {
    @Test
    fun anAllowedPage_loads() {
        load(page = "<title>Help</title>")

        waitFor { state.status == WebPageStatus.LOADED }
        onMain { webView.title } shouldBe "Help"
    }

    @Test
    fun aPageThatRedirectsOutsideTheAllowedSites_neverGetsThere() {
        load(page = """<title>Help</title><meta http-equiv="refresh" content="0;url=$OUTSIDE">""")

        waitFor { state.status != WebPageStatus.LOADING }
        settle()
        requested shouldContain PAGE
        requested shouldNotContain OUTSIDE
        onMain { webView.url } shouldBe PAGE
    }

    @Test
    fun aFormThatPostsOutsideTheAllowedSites_isNotSent() {
        load(javaScript = true, page = """<form method="post" action="$OUTSIDE"><input name="a" value="1"></form><script>document.forms[0].submit()</script>""")

        waitFor { state.status == WebPageStatus.FAILED }
        requested shouldNotContain OUTSIDE
    }

    @Test
    fun scripts_runOnlyWhenAskedFor() {
        val page = "<title>Off</title><script>document.title = 'On'</script>"

        load(page)
        waitFor { state.status == WebPageStatus.LOADED }
        onMain { webView.title } shouldBe "Off"
        destroy()

        state.retry()
        load(page, javaScript = true)
        waitFor { state.status == WebPageStatus.LOADED }
        onMain { webView.title } shouldBe "On"
    }

    @Test
    fun theDevicesFiles_areOutOfReach() {
        load(page = "", javaScript = true)

        onMain { webView.settings.allowFileAccess } shouldBe false
        onMain { webView.settings.allowContentAccess } shouldBe false
    }

    @Test
    fun aMissingPage_fails() {
        load(page = null)

        waitFor { state.status == WebPageStatus.FAILED }
    }
}