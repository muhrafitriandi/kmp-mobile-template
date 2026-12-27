package com.yandey.kmplate.feature.privatenote.presentation.home

import com.yandey.kmplate.core.unlock.UnlockResult

/** Closed until the phone's owner opened it, and again once they left. Never saved. */
internal data class PrivateNoteHomeUiState(val isOpen: Boolean = false)

internal sealed interface PrivateNoteHomeUiEvent {
    data object OpenClicked : PrivateNoteHomeUiEvent

    data class UnlockAnswered(val result: UnlockResult) : PrivateNoteHomeUiEvent

    /** The app went to the background, or another screen covers this one. */
    data object Left : PrivateNoteHomeUiEvent

    data object BackClicked : PrivateNoteHomeUiEvent
}

internal sealed interface PrivateNoteHomeUiEffect {
    data object AskForOwner : PrivateNoteHomeUiEffect

    data object GoBack : PrivateNoteHomeUiEffect
}