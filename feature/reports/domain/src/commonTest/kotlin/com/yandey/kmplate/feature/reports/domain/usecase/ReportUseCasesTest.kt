package com.yandey.kmplate.feature.reports.domain.usecase

import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.feature.reports.domain.model.ReportDraft
import com.yandey.kmplate.feature.reports.domain.model.ReportTopic
import com.yandey.kmplate.feature.reports.domain.model.ReportsError
import com.yandey.kmplate.feature.reports.testing.FakeReportRepository
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class ReportUseCasesTest {
    private val repository = FakeReportRepository()

    @Test
    fun aDraft_isChangedStepByStep_andSent() = runTest {
        val changeDraft = ChangeReportDraftUseCase(repository)
        changeDraft { it.copy(topic = ReportTopic.CRASH) }
        changeDraft { it.copy(details = "On start") }

        ObserveReportDraftUseCase(repository)().first() shouldBe ReportDraft(ReportTopic.CRASH, "On start")
        SendReportUseCase(repository)() shouldBe Result.Success(Unit)
        repository.sent shouldBe listOf(ReportDraft(ReportTopic.CRASH, "On start"))
    }

    @Test
    fun discarding_andAFailure_comeFromTheRepository() = runTest {
        repository.draft.value = ReportDraft(details = "On start")

        DiscardReportDraftUseCase(repository)() shouldBe Result.Success(Unit)
        repository.draft.value shouldBe ReportDraft()

        repository.failure = ReportsError.DraftOver
        SendReportUseCase(repository)() shouldBe Result.Failure(ReportsError.DraftOver)
    }

    @Test
    fun aDraft_isComplete_withATopicAndRealDetails() {
        ReportDraft(ReportTopic.IDEA, "x").isComplete shouldBe true
        listOf(ReportDraft(), ReportDraft(ReportTopic.IDEA), ReportDraft(ReportTopic.IDEA, " \n"), ReportDraft(details = "x")).forEach { it.isComplete shouldBe false }
    }
}