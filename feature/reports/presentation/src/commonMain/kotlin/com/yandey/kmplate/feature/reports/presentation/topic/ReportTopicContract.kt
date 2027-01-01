package com.yandey.kmplate.feature.reports.presentation.topic

import com.yandey.kmplate.feature.reports.domain.model.ReportDraft
import com.yandey.kmplate.feature.reports.domain.model.ReportTopic

/** [confirmingDiscard]: Back asks before it throws the draft away. */
internal data class ReportTopicUiState(
    val draft: ReportDraft = ReportDraft(),
    val confirmingDiscard: Boolean = false,
) {
    val hasDraft: Boolean get() = draft != ReportDraft()
}

internal sealed interface ReportTopicUiEvent {
    data class TopicPicked(val topic: ReportTopic) : ReportTopicUiEvent

    data object Next : ReportTopicUiEvent

    /** Back leaves the flow, so it asks first while there is a draft. */
    data object Back : ReportTopicUiEvent

    data object DiscardDraft : ReportTopicUiEvent

    data object KeepDraft : ReportTopicUiEvent
}

internal sealed interface ReportTopicUiEffect {
    data object OpenDetails : ReportTopicUiEffect

    data object GoBack : ReportTopicUiEffect
}