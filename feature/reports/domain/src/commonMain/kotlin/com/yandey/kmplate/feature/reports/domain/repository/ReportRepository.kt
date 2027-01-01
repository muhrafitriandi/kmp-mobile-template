package com.yandey.kmplate.feature.reports.domain.repository

import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.feature.reports.domain.model.ReportDraft
import com.yandey.kmplate.feature.reports.domain.model.ReportsError
import kotlinx.coroutines.flow.Flow

/** The one report the user writes. Every step reads and changes the same draft, so no step hands its input to the next. */
interface ReportRepository {
    /** The draft, then every change: an empty one at the start, and again once it is sent, discarded or over. */
    fun observeDraft(): Flow<ReportDraft>

    suspend fun changeDraft(change: (ReportDraft) -> ReportDraft): EmptyResult<ReportsError>

    suspend fun discardDraft(): EmptyResult<ReportsError>

    /** Sends the stored draft and empties it. A failure keeps it, so the user can try again. */
    suspend fun send(): EmptyResult<ReportsError>
}