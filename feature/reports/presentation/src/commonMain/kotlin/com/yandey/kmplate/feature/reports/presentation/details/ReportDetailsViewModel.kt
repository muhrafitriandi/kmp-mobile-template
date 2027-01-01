package com.yandey.kmplate.feature.reports.presentation.details

import androidx.lifecycle.viewModelScope
import com.yandey.kmplate.core.common.result.onFailure
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import com.yandey.kmplate.feature.reports.domain.usecase.ChangeReportDraftUseCase
import com.yandey.kmplate.feature.reports.domain.usecase.ObserveReportDraftUseCase
import com.yandey.kmplate.feature.reports.presentation.mapper.toMessage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

/** Starts from the stored text once; from then on the field is ahead of the store, and every change is saved. */
@KoinViewModel
internal class ReportDetailsViewModel(
    private val observeDraft: ObserveReportDraftUseCase,
    private val changeDraft: ChangeReportDraftUseCase,
    private val messages: UserMessageController,
) : MviViewModel<ReportDetailsUiState, ReportDetailsUiEvent, ReportDetailsUiEffect>(ReportDetailsUiState()) {
    init {
        viewModelScope.launch {
            val stored = observeDraft().first().details
            updateState { copy(details = stored) }
        }
    }

    override fun onEvent(event: ReportDetailsUiEvent) = when (event) {
        is ReportDetailsUiEvent.DetailsChanged -> change(event.details)
        ReportDetailsUiEvent.Next -> sendEffect(ReportDetailsUiEffect.OpenReview)
        ReportDetailsUiEvent.Back -> sendEffect(ReportDetailsUiEffect.GoBack)
    }

    private fun change(details: String) {
        updateState { copy(details = details) }
        launchLatest(Work.SAVE) { changeDraft { it.copy(details = details) }.onFailure { messages.post(it.toMessage()) } }
    }

    private enum class Work { SAVE }
}