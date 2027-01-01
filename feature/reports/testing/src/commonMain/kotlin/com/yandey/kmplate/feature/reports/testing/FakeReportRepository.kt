package com.yandey.kmplate.feature.reports.testing

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.feature.reports.domain.model.ReportDraft
import com.yandey.kmplate.feature.reports.domain.model.ReportsError
import com.yandey.kmplate.feature.reports.domain.repository.ReportRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** In-memory [ReportRepository]: seed and read [draft], fail every command with [failure], hold [send] with [gate]. */
class FakeReportRepository(initial: ReportDraft = ReportDraft()) : ReportRepository {
    val draft = MutableStateFlow(initial)
    var failure: ReportsError? = null
    var gate: CompletableDeferred<Unit>? = null

    /** Every report that was sent, in order. */
    val sent = mutableListOf<ReportDraft>()

    override fun observeDraft(): Flow<ReportDraft> = draft

    override suspend fun changeDraft(change: (ReportDraft) -> ReportDraft): EmptyResult<ReportsError> = unlessFailing { draft.update(change) }

    override suspend fun discardDraft(): EmptyResult<ReportsError> = unlessFailing { draft.value = ReportDraft() }

    override suspend fun send(): EmptyResult<ReportsError> {
        gate?.await()
        return unlessFailing {
            sent += draft.value
            draft.value = ReportDraft()
        }
    }

    private fun unlessFailing(command: () -> Unit): EmptyResult<ReportsError> {
        failure?.let { return Result.Failure(it) }
        command()
        return Result.Success(Unit)
    }
}