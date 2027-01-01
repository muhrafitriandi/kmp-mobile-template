package com.yandey.kmplate.feature.privatenote.presentation.home

import com.yandey.kmplate.core.common.result.onFailure
import com.yandey.kmplate.core.platform.ExternalActions
import com.yandey.kmplate.core.platform.SystemSettingsPage
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.unlock.UnlockResult
import com.yandey.kmplate.feature.privatenote.presentation.generated.resources.Res
import com.yandey.kmplate.feature.privatenote.presentation.generated.resources.privatenote_unavailable
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
internal class PrivateNoteHomeViewModel(
    private val messages: UserMessageController,
    private val externalActions: ExternalActions,
) : MviViewModel<PrivateNoteHomeUiState, PrivateNoteHomeUiEvent, PrivateNoteHomeUiEffect>(PrivateNoteHomeUiState()) {
    override fun onEvent(event: PrivateNoteHomeUiEvent) = when (event) {
        PrivateNoteHomeUiEvent.OpenClicked -> sendEffect(PrivateNoteHomeUiEffect.AskForOwner)
        PrivateNoteHomeUiEvent.SettingsClicked -> openSettings()
        is PrivateNoteHomeUiEvent.UnlockAnswered -> onAnswer(event.result)
        PrivateNoteHomeUiEvent.Left -> updateState { copy(access = NoteAccess.CLOSED) }
        PrivateNoteHomeUiEvent.BackClicked -> sendEffect(PrivateNoteHomeUiEffect.GoBack)
    }

    private fun onAnswer(result: UnlockResult) = when (result) {
        UnlockResult.UNLOCKED -> updateState { copy(access = NoteAccess.OPEN) }

        // The system has already told the user why. The button stays for another try.
        UnlockResult.REFUSED -> Unit

        UnlockResult.NO_SCREEN_LOCK -> updateState { copy(access = NoteAccess.NEEDS_SCREEN_LOCK) }

        UnlockResult.NO_BIOMETRICS -> updateState { copy(access = NoteAccess.NEEDS_BIOMETRICS) }

        UnlockResult.UNAVAILABLE -> messages.post(UiText.Resource(Res.string.privatenote_unavailable))
    }

    /** iOS opens no page but the app's own. From there it is one step back to the phone's settings. */
    private fun openSettings() {
        val page = if (state.value.access == NoteAccess.NEEDS_BIOMETRICS) SystemSettingsPage.Biometrics else SystemSettingsPage.ScreenLock
        externalActions.openSystemSettings(page).onFailure { externalActions.openAppSettings() }
    }
}