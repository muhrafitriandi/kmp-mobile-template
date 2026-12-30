package com.yandey.kmplate.feature.privatenote.presentation.home

import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.unlock.UnlockResult
import com.yandey.kmplate.feature.privatenote.presentation.generated.resources.Res
import com.yandey.kmplate.feature.privatenote.presentation.generated.resources.privatenote_no_screen_lock
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
internal class PrivateNoteHomeViewModel(private val messages: UserMessageController) :
    MviViewModel<PrivateNoteHomeUiState, PrivateNoteHomeUiEvent, PrivateNoteHomeUiEffect>(PrivateNoteHomeUiState()) {
    override fun onEvent(event: PrivateNoteHomeUiEvent) = when (event) {
        PrivateNoteHomeUiEvent.OpenClicked -> sendEffect(PrivateNoteHomeUiEffect.AskForOwner)
        is PrivateNoteHomeUiEvent.UnlockAnswered -> onAnswer(event.result)
        PrivateNoteHomeUiEvent.Left -> updateState { copy(isOpen = false) }
        PrivateNoteHomeUiEvent.BackClicked -> sendEffect(PrivateNoteHomeUiEffect.GoBack)
    }

    private fun onAnswer(result: UnlockResult) = when (result) {
        UnlockResult.UNLOCKED -> updateState { copy(isOpen = true) }

        // The system has already told the user why. The button stays for another try.
        UnlockResult.REFUSED -> Unit

        UnlockResult.NO_SCREEN_LOCK -> messages.post(UiText.Resource(Res.string.privatenote_no_screen_lock))
    }
}