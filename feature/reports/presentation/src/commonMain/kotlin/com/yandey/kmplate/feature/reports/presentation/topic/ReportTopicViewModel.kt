package com.yandey.kmplate.feature.reports.presentation.topic

import com.yandey.kmplate.core.common.result.fold
import com.yandey.kmplate.core.common.result.onFailure
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import com.yandey.kmplate.feature.reports.domain.model.ReportTopic
import com.yandey.kmplate.feature.reports.domain.usecase.ChangeReportDraftUseCase
import com.yandey.kmplate.feature.reports.domain.usecase.DiscardReportDraftUseCase
import com.yandey.kmplate.feature.reports.domain.usecase.ObserveReportDraftUseCase
import com.yandey.kmplate.feature.reports.presentation.mapper.toMessage
import org.koin.core.annotation.KoinViewModel

/** The first step, which is also the way out: a draft from an earlier visit is filled in, and Back can discard it. */
@KoinViewModel
internal class ReportTopicViewModel(
    observeDraft: ObserveReportDraftUseCase,
    private val changeDraft: ChangeReportDraftUseCase,
    private val discardDraft: DiscardReportDraftUseCase,
    private val messages: UserMessageController,
) : MviViewModel<ReportTopicUiState, ReportTopicUiEvent, ReportTopicUiEffect>(ReportTopicUiState()) {
    init {
        collectIntoState(observeDraft()) { copy(draft = it) }
    }

    override fun onEvent(event: ReportTopicUiEvent) = when (event) {
        is ReportTopicUiEvent.TopicPicked -> pick(event.topic)
        ReportTopicUiEvent.Next -> sendEffect(ReportTopicUiEffect.OpenDetails)
        ReportTopicUiEvent.Back -> if (state.value.hasDraft) updateState { copy(confirmingDiscard = true) } else sendEffect(ReportTopicUiEffect.GoBack)
        ReportTopicUiEvent.DiscardDraft -> discard()
        ReportTopicUiEvent.KeepDraft -> updateState { copy(confirmingDiscard = false) }
    }

    private fun pick(topic: ReportTopic) {
        launchLatest(Work.PICK) { changeDraft { it.copy(topic = topic) }.onFailure { messages.post(it.toMessage()) } }
    }

    private fun discard() {
        updateState { copy(confirmingDiscard = false) }
        launchSingle(Work.DISCARD) {
            discardDraft().fold(
                onSuccess = { sendEffect(ReportTopicUiEffect.GoBack) },
                onFailure = { messages.post(it.toMessage()) },
            )
        }
    }

    private enum class Work { PICK, DISCARD }
}