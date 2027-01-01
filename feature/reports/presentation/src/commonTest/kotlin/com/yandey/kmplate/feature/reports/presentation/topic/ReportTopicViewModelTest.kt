package com.yandey.kmplate.feature.reports.presentation.topic

import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.testing.viewmodel.runViewModelTest
import com.yandey.kmplate.core.testing.viewmodel.test
import com.yandey.kmplate.feature.reports.domain.model.ReportDraft
import com.yandey.kmplate.feature.reports.domain.model.ReportTopic
import com.yandey.kmplate.feature.reports.domain.usecase.ChangeReportDraftUseCase
import com.yandey.kmplate.feature.reports.domain.usecase.DiscardReportDraftUseCase
import com.yandey.kmplate.feature.reports.domain.usecase.ObserveReportDraftUseCase
import com.yandey.kmplate.feature.reports.testing.FakeReportRepository
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class ReportTopicViewModelTest {
    private val repository = FakeReportRepository()

    private fun viewModel() = ReportTopicViewModel(
        ObserveReportDraftUseCase(repository),
        ChangeReportDraftUseCase(repository),
        DiscardReportDraftUseCase(repository),
        UserMessageController(),
    )

    @Test
    fun aDraftFromAnEarlierVisit_isFilledIn_andAPickChangesOnlyTheTopic() = runViewModelTest {
        repository.draft.value = ReportDraft(ReportTopic.CRASH, details = "On start")
        val vm = viewModel()
        vm.state.value.draft.topic shouldBe ReportTopic.CRASH

        vm.onEvent(ReportTopicUiEvent.TopicPicked(ReportTopic.IDEA))

        vm.state.value.draft shouldBe ReportDraft(ReportTopic.IDEA, details = "On start")
    }

    @Test
    fun back_withoutADraft_leaves() = runViewModelTest {
        val vm = viewModel()
        vm.test {
            states.expectMostRecentItem()
            vm.onEvent(ReportTopicUiEvent.Back)
            effects.awaitItem() shouldBe ReportTopicUiEffect.GoBack
        }
    }

    @Test
    fun back_withADraft_asks_andKeepsOrDiscardsIt() = runViewModelTest {
        repository.draft.value = ReportDraft(ReportTopic.IDEA)
        val vm = viewModel()

        vm.onEvent(ReportTopicUiEvent.Back)
        vm.state.value.confirmingDiscard shouldBe true
        vm.onEvent(ReportTopicUiEvent.KeepDraft)
        vm.state.value.confirmingDiscard shouldBe false
        repository.draft.value shouldBe ReportDraft(ReportTopic.IDEA)

        vm.test {
            vm.onEvent(ReportTopicUiEvent.Back)
            vm.onEvent(ReportTopicUiEvent.DiscardDraft)
            effects.awaitItem() shouldBe ReportTopicUiEffect.GoBack
            states.expectMostRecentItem() shouldBe ReportTopicUiState()
        }
    }
}