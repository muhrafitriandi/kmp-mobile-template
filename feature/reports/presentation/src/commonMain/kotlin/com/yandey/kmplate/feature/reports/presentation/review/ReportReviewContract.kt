package com.yandey.kmplate.feature.reports.presentation.review

import com.yandey.kmplate.feature.reports.domain.model.ReportDraft

internal data class ReportReviewUiState(
    val draft: ReportDraft = ReportDraft(),
    val isSending: Boolean = false,
)

internal sealed interface ReportReviewUiEvent {
    data object Send : ReportReviewUiEvent

    data object Back : ReportReviewUiEvent
}

internal sealed interface ReportReviewUiEffect {
    /** The report was sent: the whole flow closes. */
    data object Finish : ReportReviewUiEffect

    /** The draft was over: back to the first step. */
    data object StartAgain : ReportReviewUiEffect

    data object GoBack : ReportReviewUiEffect
}