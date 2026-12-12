package com.yandey.kmplate.core.presentation.mvi

import androidx.lifecycle.SavedStateHandle
import com.yandey.kmplate.core.testing.viewmodel.runViewModelTest
import com.yandey.kmplate.core.testing.viewmodel.test
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlin.test.Test

class MviViewModelHelpersTest {
    private data class State(
        val total: Int = 0,
        val isBusy: Boolean = false,
        val draft: String = "",
        val notSaved: String = "",
    )

    private class HelpersViewModel(
        numbers: MutableSharedFlow<Int>,
        handle: SavedStateHandle,
    ) : MviViewModel<State, HelpersViewModel.Event, String>(State()) {
        sealed interface Event {
            data object Work : Event

            data class Draft(val text: String) : Event

            data class NotSaved(val text: String) : Event
        }

        var gate = CompletableDeferred<Unit>()

        init {
            collectIntoState(numbers) { copy(total = total + it) }
            saveInHandle(handle, KEY_DRAFT, field = { it.draft }, restore = { copy(draft = it) })
        }

        override fun onEvent(event: Event) {
            when (event) {
                Event.Work -> launchSingle(Event.Work, busy = { copy(isBusy = it) }) {
                    gate.await()
                    sendEffect("done")
                }

                is Event.Draft -> updateState { copy(draft = event.text) }

                is Event.NotSaved -> updateState { copy(notSaved = event.text) }
            }
        }

        fun cancelWork() = gate.cancel()
    }

    private val numbers = MutableSharedFlow<Int>()

    private fun viewModel(handle: SavedStateHandle = SavedStateHandle()) = HelpersViewModel(numbers, handle)

    @Test
    fun collectIntoState_foldsEveryValueIntoTheState() = runViewModelTest {
        val vm = viewModel()

        numbers.emit(2)
        numbers.emit(3)

        vm.state.value.total shouldBe 5
    }

    @Test
    fun launchSingle_withBusy_setsTheFlagWhileTheWorkRuns() = runViewModelTest {
        val vm = viewModel()

        vm.test {
            states.awaitItem().isBusy shouldBe false
            vm.onEvent(HelpersViewModel.Event.Work)
            states.awaitItem().isBusy shouldBe true
            vm.onEvent(HelpersViewModel.Event.Work) // ignored: still running, the flag stays
            vm.gate.complete(Unit)
            effects.awaitItem() shouldBe "done"
            states.awaitItem().isBusy shouldBe false
        }
    }

    @Test
    fun launchSingle_withBusy_clearsTheFlag_onCancellation() = runViewModelTest {
        val vm = viewModel()
        vm.onEvent(HelpersViewModel.Event.Work)
        vm.state.value.isBusy shouldBe true

        vm.cancelWork()

        vm.state.value.isBusy shouldBe false
    }

    @Test
    fun saveInHandle_restoresTheSavedField_andSavesOnlyThatField() = runViewModelTest {
        val handle = SavedStateHandle(mapOf("draft" to "half-typed"))
        val vm = viewModel(handle)

        vm.state.value.draft shouldBe "half-typed"

        vm.onEvent(HelpersViewModel.Event.Draft("half-typed, then more"))
        vm.onEvent(HelpersViewModel.Event.NotSaved("secret"))

        handle.get<String>("draft") shouldBe "half-typed, then more"
        handle.keys() shouldBe setOf("draft")
    }

    @Test
    fun saveInHandle_writesNothing_untilTheFieldChanges() = runViewModelTest {
        val handle = SavedStateHandle()
        val vm = viewModel(handle)

        vm.onEvent(HelpersViewModel.Event.NotSaved("x"))

        handle.get<String>("draft").shouldBeNull()
    }

    private companion object {
        const val KEY_DRAFT = "draft"
    }
}