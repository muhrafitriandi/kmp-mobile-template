package com.yandey.kmplate.feature.reports.data.repository

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.mapError
import com.yandey.kmplate.core.common.result.onSuccess
import com.yandey.kmplate.feature.reports.data.local.ReportDraftStore
import com.yandey.kmplate.feature.reports.data.local.ReportServiceLocalDataSource
import com.yandey.kmplate.feature.reports.data.mapper.toDomain
import com.yandey.kmplate.feature.reports.data.mapper.toPreferences
import com.yandey.kmplate.feature.reports.domain.model.ReportDraft
import com.yandey.kmplate.feature.reports.domain.model.ReportsError
import com.yandey.kmplate.feature.reports.domain.repository.ReportRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Factory

@Factory
internal class ReportRepositoryImpl(
    private val store: ReportDraftStore,
    private val service: ReportServiceLocalDataSource,
) : ReportRepository {
    override fun observeDraft(): Flow<ReportDraft> = store.data.map { it.toDomain() }

    override suspend fun changeDraft(change: (ReportDraft) -> ReportDraft): EmptyResult<ReportsError> =
        store.update { stored -> change(stored.toDomain()).toPreferences() }.mapError(ReportsError::Data)

    override suspend fun discardDraft(): EmptyResult<ReportsError> = store.clear().mapError(ReportsError::Data)

    override suspend fun send(): EmptyResult<ReportsError> {
        // Read here, not taken from the screen: what it shows may be over by now (ADR 0044).
        if (!store.current().toDomain().isComplete) return Result.Failure(ReportsError.DraftOver)
        return service.send().mapError(ReportsError::Data).onSuccess { store.clear() }
    }
}