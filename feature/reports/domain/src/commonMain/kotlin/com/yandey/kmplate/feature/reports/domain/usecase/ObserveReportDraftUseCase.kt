package com.yandey.kmplate.feature.reports.domain.usecase

import com.yandey.kmplate.feature.reports.domain.model.ReportDraft
import com.yandey.kmplate.feature.reports.domain.repository.ReportRepository
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Factory

@Factory
class ObserveReportDraftUseCase(private val repository: ReportRepository) {
    operator fun invoke(): Flow<ReportDraft> = repository.observeDraft()
}