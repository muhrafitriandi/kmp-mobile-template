package com.yandey.kmplate.feature.reports.domain.usecase

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.feature.reports.domain.model.ReportDraft
import com.yandey.kmplate.feature.reports.domain.model.ReportsError
import com.yandey.kmplate.feature.reports.domain.repository.ReportRepository
import org.koin.core.annotation.Factory

/** One step changes only its own part: `changeDraft { it.copy(topic = topic) }`. */
@Factory
class ChangeReportDraftUseCase(private val repository: ReportRepository) {
    suspend operator fun invoke(change: (ReportDraft) -> ReportDraft): EmptyResult<ReportsError> = repository.changeDraft(change)
}