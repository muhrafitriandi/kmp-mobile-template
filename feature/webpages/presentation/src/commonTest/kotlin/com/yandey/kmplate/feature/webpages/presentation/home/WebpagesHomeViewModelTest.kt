package com.yandey.kmplate.feature.webpages.presentation.home

import com.yandey.kmplate.core.testing.viewmodel.runViewModelTest
import com.yandey.kmplate.core.testing.viewmodel.test
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class WebpagesHomeViewModelTest {
    @Test
    fun eachRow_opensItsPage_andBackLeaves() = runViewModelTest {
        val vm = WebpagesHomeViewModel()

        vm.test {
            vm.onEvent(WebpagesHomeUiEvent.SiteClicked)
            effects.awaitItem() shouldBe WebpagesHomeUiEffect.OpenSite
            vm.onEvent(WebpagesHomeUiEvent.FeedbackClicked)
            effects.awaitItem() shouldBe WebpagesHomeUiEffect.OpenFeedback
            vm.onEvent(WebpagesHomeUiEvent.BackClicked)
            effects.awaitItem() shouldBe WebpagesHomeUiEffect.GoBack
        }
    }
}