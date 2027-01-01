package com.yandey.kmplate.feature.privatenote.presentation.home

import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.platform.ExternalActionError
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.testing.platform.FakeExternalActions
import com.yandey.kmplate.core.testing.viewmodel.runViewModelTest
import com.yandey.kmplate.core.testing.viewmodel.test
import com.yandey.kmplate.core.unlock.UnlockResult
import com.yandey.kmplate.feature.privatenote.presentation.generated.resources.Res
import com.yandey.kmplate.feature.privatenote.presentation.generated.resources.privatenote_unavailable
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlin.test.Test

class PrivateNoteHomeViewModelTest {
    private val messages = UserMessageController()
    private val externalActions = FakeExternalActions()
    private val viewModel by lazy { PrivateNoteHomeViewModel(messages, externalActions) }

    @Test
    fun theNote_opensOnlyAfterAYes() = runViewModelTest {
        viewModel.test {
            states.expectMostRecentItem().access shouldBe NoteAccess.CLOSED
            viewModel.onEvent(PrivateNoteHomeUiEvent.OpenClicked)
            effects.awaitItem() shouldBe PrivateNoteHomeUiEffect.AskForOwner
            states.expectNoEvents()

            viewModel.onEvent(PrivateNoteHomeUiEvent.UnlockAnswered(UnlockResult.UNLOCKED))
            states.awaitItem().access shouldBe NoteAccess.OPEN
        }
    }

    @Test
    fun aRefusedCheck_leavesItClosed() = runViewModelTest {
        viewModel.onEvent(PrivateNoteHomeUiEvent.UnlockAnswered(UnlockResult.REFUSED))

        viewModel.state.value.access shouldBe NoteAccess.CLOSED
    }

    @Test
    fun aCheckThatCouldntRun_leavesItClosed_andSaysSo() = runViewModelTest {
        viewModel.onEvent(PrivateNoteHomeUiEvent.UnlockAnswered(UnlockResult.UNAVAILABLE))

        viewModel.state.value.access shouldBe NoteAccess.CLOSED
        messages.current.filterNotNull().first().text shouldBe UiText.Resource(Res.string.privatenote_unavailable)
    }

    @Test
    fun aPhoneWithoutScreenLock_leadsToTheSettings_andCanTryAgainAfterwards() = runViewModelTest {
        viewModel.onEvent(PrivateNoteHomeUiEvent.UnlockAnswered(UnlockResult.NO_SCREEN_LOCK))
        viewModel.state.value.access shouldBe NoteAccess.NEEDS_SCREEN_LOCK

        viewModel.onEvent(PrivateNoteHomeUiEvent.SettingsClicked)
        externalActions.calls shouldBe listOf("openSystemSettings ScreenLock")

        viewModel.onEvent(PrivateNoteHomeUiEvent.Left)
        viewModel.state.value.access shouldBe NoteAccess.CLOSED
    }

    @Test
    fun aPhoneWithoutFingerprintOrFace_leadsToWhereOneIsAdded() = runViewModelTest {
        viewModel.onEvent(PrivateNoteHomeUiEvent.UnlockAnswered(UnlockResult.NO_BIOMETRICS))
        viewModel.state.value.access shouldBe NoteAccess.NEEDS_BIOMETRICS

        viewModel.onEvent(PrivateNoteHomeUiEvent.SettingsClicked)

        externalActions.calls shouldBe listOf("openSystemSettings Biometrics")
    }

    @Test
    fun whereThatPageCantBeOpened_theAppsOwnOpens() = runViewModelTest {
        externalActions.nextResult = Result.Failure(ExternalActionError.NoHandler)

        viewModel.onEvent(PrivateNoteHomeUiEvent.SettingsClicked)

        externalActions.calls shouldBe listOf("openSystemSettings ScreenLock", "openAppSettings")
    }

    @Test
    fun leaving_closesItAgain() = runViewModelTest {
        viewModel.onEvent(PrivateNoteHomeUiEvent.UnlockAnswered(UnlockResult.UNLOCKED))

        viewModel.onEvent(PrivateNoteHomeUiEvent.Left)

        viewModel.state.value.access shouldBe NoteAccess.CLOSED
    }
}