package com.yandey.kmplate.feature.reports.presentation.review

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.testing.viewmodel.runViewModelTest
import com.yandey.kmplate.core.testing.viewmodel.test
import com.yandey.kmplate.feature.reports.domain.model.ReportDraft
import com.yandey.kmplate.feature.reports.domain.model.ReportTopic
import com.yandey.kmplate.feature.reports.domain.model.ReportsError
import com.yandey.kmplate.feature.reports.domain.usecase.ObserveReportDraftUseCase
import com.yandey.kmplate.feature.reports.domain.usecase.SendReportUseCase
import com.yandey.kmplate.feature.reports.testing.FakeReportRepository
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlin.test.Test

class ReportReviewViewModelTest {
    private val draft = ReportDraft(ReportTopic.IDEA, details = "A dark map")
    private val repository = FakeReportRepository(draft)

    private fun viewModel() = ReportReviewViewModel(ObserveReportDraftUseCase(repository), SendReportUseCase(repository), UserMessageController())

    @Test
    fun sending_closesTheFlow_andSendsOnce() = runViewModelTest {
        repository.gate = CompletableDeferred()
        val vm = viewModel()
        vm.test {
            vm.onEvent(ReportReviewUiEvent.Send)
            vm.onEvent(ReportReviewUiEvent.Send)
            vm.state.value shouldBe ReportReviewUiState(draft, isSending = true)

            repository.gate?.complete(Unit)

            effects.awaitItem() shouldBe ReportReviewUiEffect.Finish
            repository.sent shouldBe listOf(draft)
            states.expectMostRecentItem() shouldBe ReportReviewUiState(draft, isSending = false)
        }
    }

    @Test
    fun aFailedSend_staysOnTheScreen_withTheDraft() = runViewModelTest {
        repository.failure = ReportsError.Data(DataError.Network.NO_INTERNET)
        val vm = viewModel()

        vm.onEvent(ReportReviewUiEvent.Send)

        vm.state.value shouldBe ReportReviewUiState(draft)
        repository.draft.value shouldBe draft
    }

    @Test
    fun aDraftThatIsOver_startsAgain() = runViewModelTest {
        repository.failure = ReportsError.DraftOver
        val vm = viewModel()
        vm.test {
            states.expectMostRecentItem()
            vm.onEvent(ReportReviewUiEvent.Send)
            effects.awaitItem() shouldBe ReportReviewUiEffect.StartAgain
            states.cancelAndIgnoreRemainingEvents()
        }
    }
}