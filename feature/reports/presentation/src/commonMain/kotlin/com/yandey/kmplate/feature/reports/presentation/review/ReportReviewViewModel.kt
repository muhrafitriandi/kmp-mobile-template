package com.yandey.kmplate.feature.reports.presentation.review

import com.yandey.kmplate.core.common.result.fold
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.feature.reports.domain.model.ReportDraft
import com.yandey.kmplate.feature.reports.domain.model.ReportsError
import com.yandey.kmplate.feature.reports.domain.usecase.ObserveReportDraftUseCase
import com.yandey.kmplate.feature.reports.domain.usecase.SendReportUseCase
import com.yandey.kmplate.feature.reports.presentation.generated.resources.Res
import com.yandey.kmplate.feature.reports.presentation.generated.resources.reports_sent
import com.yandey.kmplate.feature.reports.presentation.mapper.toMessage
import org.koin.core.annotation.KoinViewModel

/** Shows the draft and sends it. What is sent is the stored draft, read again at that moment, not what this screen shows. */
@KoinViewModel
internal class ReportReviewViewModel(
    observeDraft: ObserveReportDraftUseCase,
    private val sendReport: SendReportUseCase,
    private val messages: UserMessageController,
) : MviViewModel<ReportReviewUiState, ReportReviewUiEvent, ReportReviewUiEffect>(ReportReviewUiState()) {
    init {
        // Sent, or over: the screen keeps showing the report while it closes, or until the user finds out by sending it.
        collectIntoState(observeDraft()) { draft -> if (draft == ReportDraft()) this else copy(draft = draft) }
    }

    override fun onEvent(event: ReportReviewUiEvent) = when (event) {
        ReportReviewUiEvent.Send -> send()
        ReportReviewUiEvent.Back -> sendEffect(ReportReviewUiEffect.GoBack)
    }

    private fun send() {
        launchSingle(Work.SEND, busy = { copy(isSending = it) }) {
            sendReport().fold(
                onSuccess = {
                    messages.post(UiText.Resource(Res.string.reports_sent))
                    sendEffect(ReportReviewUiEffect.Finish)
                },
                onFailure = { error ->
                    messages.post(error.toMessage())
                    if (error == ReportsError.DraftOver) sendEffect(ReportReviewUiEffect.StartAgain)
                },
            )
        }
    }

    private enum class Work { SEND }
}