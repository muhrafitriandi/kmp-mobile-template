package com.yandey.kmplate.feature.privatenote.presentation.home

import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.testing.viewmodel.runViewModelTest
import com.yandey.kmplate.core.testing.viewmodel.test
import com.yandey.kmplate.core.unlock.UnlockResult
import com.yandey.kmplate.feature.privatenote.presentation.generated.resources.Res
import com.yandey.kmplate.feature.privatenote.presentation.generated.resources.privatenote_no_screen_lock
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlin.test.Test

class PrivateNoteHomeViewModelTest {
    private val messages = UserMessageController()
    private val viewModel by lazy { PrivateNoteHomeViewModel(messages) }

    @Test
    fun theNote_opensOnlyAfterAYes() = runViewModelTest {
        viewModel.test {
            states.expectMostRecentItem().isOpen shouldBe false
            viewModel.onEvent(PrivateNoteHomeUiEvent.OpenClicked)
            effects.awaitItem() shouldBe PrivateNoteHomeUiEffect.AskForOwner
            states.expectNoEvents()

            viewModel.onEvent(PrivateNoteHomeUiEvent.UnlockAnswered(UnlockResult.UNLOCKED))
            states.awaitItem().isOpen shouldBe true
        }
    }

    @Test
    fun aRefusedCheck_leavesItClosed() = runViewModelTest {
        viewModel.onEvent(PrivateNoteHomeUiEvent.UnlockAnswered(UnlockResult.REFUSED))

        viewModel.state.value.isOpen shouldBe false
    }

    @Test
    fun aPhoneWithoutPasscode_leavesItClosed_andSaysWhy() = runViewModelTest {
        viewModel.onEvent(PrivateNoteHomeUiEvent.UnlockAnswered(UnlockResult.NO_SCREEN_LOCK))

        viewModel.state.value.isOpen shouldBe false
        messages.current.filterNotNull().first().text shouldBe UiText.Resource(Res.string.privatenote_no_screen_lock)
    }

    @Test
    fun leaving_closesItAgain() = runViewModelTest {
        viewModel.onEvent(PrivateNoteHomeUiEvent.UnlockAnswered(UnlockResult.UNLOCKED))

        viewModel.onEvent(PrivateNoteHomeUiEvent.Left)

        viewModel.state.value.isOpen shouldBe false
    }
}