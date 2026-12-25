package com.yandey.kmplate.feature.webpages.presentation.feedback

import com.yandey.kmplate.core.testing.viewmodel.runViewModelTest
import com.yandey.kmplate.core.testing.viewmodel.test
import com.yandey.kmplate.core.webview.bundledPage
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlin.test.Test

class FeedbackViewModelTest {
    private fun viewModel() = FeedbackViewModel { bundledPage(PAGE) }

    @Test
    fun thePage_isShown_onceItIsRead() = runViewModelTest {
        val html = CompletableDeferred<String>()
        val vm = FeedbackViewModel { bundledPage(html.await()) }
        vm.state.value.address.shouldBeNull()

        html.complete(PAGE)

        vm.state.value.address shouldBe bundledPage(PAGE)
    }

    @Test
    fun aPageThatIsReady_isToldItsQuestion_everyTimeItStarts() = runViewModelTest {
        val vm = viewModel()

        vm.test {
            repeat(2) {
                vm.onEvent(FeedbackUiEvent.PageSaid(FromFeedbackPage.Ready))
                effects.awaitItem() shouldBe FeedbackUiEffect.ShowQuestion
            }
        }
    }

    @Test
    fun aRating_isShown_untilItIsCleared_orThePageStartsAgain() = runViewModelTest {
        val vm = viewModel()
        vm.onEvent(FeedbackUiEvent.PageSaid(FromFeedbackPage.Rated(stars = 4)))
        vm.state.value.stars shouldBe 4

        vm.test {
            vm.onEvent(FeedbackUiEvent.ClearClicked)
            effects.awaitItem() shouldBe FeedbackUiEffect.ClearPage
            vm.state.value.stars.shouldBeNull()

            vm.onEvent(FeedbackUiEvent.PageSaid(FromFeedbackPage.Rated(stars = 1)))
            vm.onEvent(FeedbackUiEvent.PageSaid(FromFeedbackPage.Ready))
            effects.awaitItem() shouldBe FeedbackUiEffect.ShowQuestion
            vm.state.value.stars.shouldBeNull()
        }
    }

    @Test
    fun aRatingThePageCantOffer_isIgnored() = runViewModelTest {
        val vm = viewModel()

        listOf(0, 6, -1, Int.MAX_VALUE).forEach { vm.onEvent(FeedbackUiEvent.PageSaid(FromFeedbackPage.Rated(it))) }

        vm.state.value.stars.shouldBeNull()
    }

    @Test
    fun back_leaves() = runViewModelTest {
        val vm = viewModel()

        vm.test {
            vm.onEvent(FeedbackUiEvent.BackClicked)
            effects.awaitItem() shouldBe FeedbackUiEffect.GoBack
        }
    }

    private companion object {
        const val PAGE = "<p>How was it?</p>"
    }
}