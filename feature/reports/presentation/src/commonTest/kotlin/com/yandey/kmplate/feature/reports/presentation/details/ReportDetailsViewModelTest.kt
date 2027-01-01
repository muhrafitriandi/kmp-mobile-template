package com.yandey.kmplate.feature.reports.presentation.details

import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.testing.viewmodel.runViewModelTest
import com.yandey.kmplate.core.testing.viewmodel.test
import com.yandey.kmplate.feature.reports.domain.model.ReportDraft
import com.yandey.kmplate.feature.reports.domain.model.ReportTopic
import com.yandey.kmplate.feature.reports.domain.usecase.ChangeReportDraftUseCase
import com.yandey.kmplate.feature.reports.domain.usecase.ObserveReportDraftUseCase
import com.yandey.kmplate.feature.reports.testing.FakeReportRepository
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class ReportDetailsViewModelTest {
    private val repository = FakeReportRepository(ReportDraft(ReportTopic.CRASH, details = "On start"))

    private fun viewModel() = ReportDetailsViewModel(ObserveReportDraftUseCase(repository), ChangeReportDraftUseCase(repository), UserMessageController())

    @Test
    fun theStoredText_isFilledIn_andEveryChangeIsSaved() = runViewModelTest {
        val vm = viewModel()
        vm.state.value.details shouldBe "On start"

        vm.onEvent(ReportDetailsUiEvent.DetailsChanged("On start, always"))

        vm.state.value.details shouldBe "On start, always"
        repository.draft.value shouldBe ReportDraft(ReportTopic.CRASH, details = "On start, always")
    }

    @Test
    fun aDraftThatEndsWhileTheUserTypes_leavesTheFieldAlone() = runViewModelTest {
        val vm = viewModel()

        repository.draft.value = ReportDraft()

        vm.state.value.details shouldBe "On start"
    }
}