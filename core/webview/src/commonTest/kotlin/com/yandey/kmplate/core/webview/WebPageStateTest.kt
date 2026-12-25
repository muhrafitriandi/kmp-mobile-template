package com.yandey.kmplate.core.webview

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class WebPageStateTest {
    private val state = WebPageState(onExternalLink = {})

    @Test
    fun aFailedPage_staysFailed_whenItAlsoFinishes_untilTheUserTriesAgain() {
        state.canGoBack = true
        state.onFailed()
        state.onLoaded()

        state.status shouldBe WebPageStatus.FAILED
        state.canGoBack shouldBe false // there is no page to go back in

        state.retry()
        state.status shouldBe WebPageStatus.LOADING
        state.onLoaded()
        state.status shouldBe WebPageStatus.LOADED
    }

    /** The failure replaces the web view on the screen, and the state lives on: what it still holds is a leak (ADR 0036). */
    @Test
    fun aFailedPage_letsGoOfItsWebView() {
        var webViewUsed = false
        state.goBack = { webViewUsed = true }

        state.onFailed()
        state.goBack()

        webViewUsed shouldBe false
    }

    @Test
    fun aRefusedNavigation_failsOnlyAPageThatNeverShowed() {
        state.onRefused()
        state.status shouldBe WebPageStatus.FAILED

        state.retry()
        state.onLoaded()
        state.onRefused()
        state.status shouldBe WebPageStatus.LOADED
    }
}