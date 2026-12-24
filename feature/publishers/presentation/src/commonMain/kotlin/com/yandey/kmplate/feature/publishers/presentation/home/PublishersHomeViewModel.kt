package com.yandey.kmplate.feature.publishers.presentation.home

import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import com.yandey.kmplate.core.presentation.state.LoadState
import com.yandey.kmplate.feature.publishers.domain.usecase.ObservePublishersUseCase
import com.yandey.kmplate.feature.publishers.domain.usecase.RefreshPublishersUseCase
import com.yandey.kmplate.feature.publishers.presentation.mapper.toMessage
import com.yandey.kmplate.feature.publishers.presentation.mapper.toUiModel
import org.koin.core.annotation.KoinViewModel

/**
 * Shows the stored list right away and refreshes it only when it is old (the screen is opened or visible again), or
 * always (pull to refresh). A failure with nothing listed fills the screen; with rows listed it is a message and the rows stay.
 */
@KoinViewModel
internal class PublishersHomeViewModel(
    observePublishers: ObservePublishersUseCase,
    private val refreshPublishers: RefreshPublishersUseCase,
    private val messages: UserMessageController,
) : MviViewModel<PublishersHomeUiState, PublishersHomeUiEvent, PublishersHomeUiEffect>(PublishersHomeUiState()) {
    private val localRows = collectIntoState(observePublishers()) { rows -> withPublishers(rows.map { it.toUiModel() }) }

    init {
        refresh(onlyIfStale = true)
    }

    override fun onEvent(event: PublishersHomeUiEvent) = when (event) {
        PublishersHomeUiEvent.ScreenStarted -> refresh(onlyIfStale = true)

        PublishersHomeUiEvent.Refresh -> {
            updateState { refreshRequested() }
            refresh(onlyIfStale = false)
        }

        PublishersHomeUiEvent.BackClicked -> sendEffect(PublishersHomeUiEffect.GoBack)
    }

    // A second Refresh while one runs is ignored; the flag only shows progress.
    private fun refresh(onlyIfStale: Boolean) {
        launchRefresh(Work.REFRESH, localRows, busy = { refreshing(it) }, refresh = { refreshPublishers(onlyIfStale) }) { error ->
            if (state.value.publishers is LoadState.Content) {
                messages.post(error.toMessage())
            } else {
                updateState { copy(publishers = LoadState.Error(error.toMessage())) }
            }
        }
    }

    private enum class Work { REFRESH }
}