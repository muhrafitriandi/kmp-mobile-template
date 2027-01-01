package com.yandey.kmplate.feature.privatenote.presentation.home

import com.yandey.kmplate.core.unlock.UnlockResult

/** Closed until the phone's owner opened it, and again once they left. Never saved. */
internal data class PrivateNoteHomeUiState(val access: NoteAccess = NoteAccess.CLOSED)

internal enum class NoteAccess {
    CLOSED,

    /** Closed, and the phone has no screen lock that could open it. */
    NEEDS_SCREEN_LOCK,

    /** Closed, and only a fingerprint or face could open it, but the phone has none. */
    NEEDS_BIOMETRICS,
    OPEN,
}

internal sealed interface PrivateNoteHomeUiEvent {
    data object OpenClicked : PrivateNoteHomeUiEvent

    data object SettingsClicked : PrivateNoteHomeUiEvent

    data class UnlockAnswered(val result: UnlockResult) : PrivateNoteHomeUiEvent

    /** The app went to the background, or another screen covers this one. */
    data object Left : PrivateNoteHomeUiEvent

    data object BackClicked : PrivateNoteHomeUiEvent
}

internal sealed interface PrivateNoteHomeUiEffect {
    data object AskForOwner : PrivateNoteHomeUiEffect

    data object GoBack : PrivateNoteHomeUiEffect
}