package com.yandey.kmplate.feature.reports.presentation.details

/** [details] is null until the stored text is read: the field can't be typed into before, or the text would replace the input. */
internal data class ReportDetailsUiState(val details: String? = null)

internal sealed interface ReportDetailsUiEvent {
    data class DetailsChanged(val details: String) : ReportDetailsUiEvent

    data object Next : ReportDetailsUiEvent

    data object Back : ReportDetailsUiEvent
}

internal sealed interface ReportDetailsUiEffect {
    data object OpenReview : ReportDetailsUiEffect

    data object GoBack : ReportDetailsUiEffect
}