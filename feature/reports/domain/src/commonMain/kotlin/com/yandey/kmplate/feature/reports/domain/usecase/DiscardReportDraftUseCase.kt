package com.yandey.kmplate.feature.reports.domain.usecase

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.feature.reports.domain.model.ReportsError
import com.yandey.kmplate.feature.reports.domain.repository.ReportRepository
import org.koin.core.annotation.Factory

@Factory
class DiscardReportDraftUseCase(private val repository: ReportRepository) {
    suspend operator fun invoke(): EmptyResult<ReportsError> = repository.discardDraft()
}