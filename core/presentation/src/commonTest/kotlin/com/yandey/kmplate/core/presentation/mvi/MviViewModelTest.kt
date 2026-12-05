package com.yandey.kmplate.core.presentation.mvi

import io.kotest.assertions.withClue
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MviViewModelTest {
    private class CounterViewModel : MviViewModel<Int, CounterViewModel.Event, Int>(initialState = 0) {
        enum class Event { INCREMENT, ANNOUNCE }

        override fun onEvent(event: Event) = when (event) {
            Event.INCREMENT -> updateState { this + 1 }
            Event.ANNOUNCE -> sendEffect(state.value)
        }
    }

    /** Records every started, finished and cancelled job; [gate] holds the work until completed. */
    private class WorkViewModel : MviViewModel<Unit, WorkViewModel.Event, Nothing>(initialState = Unit) {
        enum class Event { SUBMIT, SEARCH, REFRESH }

        var gate = CompletableDeferred<Unit>()
        val started = mutableListOf<String>()
        val finished = mutableListOf<String>()

        override fun onEvent(event: Event) {
            when (event) {
                Event.SUBMIT -> launchSingle(Event.SUBMIT) { work("submit") }
                Event.REFRESH -> launchSingle(Event.REFRESH) { work("refresh") }
                Event.SEARCH -> launchLatest(Event.SEARCH) { work("search${started.size}") }
            }
        }

        fun submitNow() = launchSingle(Event.SUBMIT) { work("submit") }

        fun isSubmitting() = isRunning(Event.SUBMIT)

        private suspend fun work(name: String) {
            started += name
            gate.await()
            finished += name
        }
    }

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun updateState_appliesEveryReductionInOrder() {
        val viewModel = CounterViewModel()

        repeat(3) { viewModel.onEvent(CounterViewModel.Event.INCREMENT) }

        viewModel.state.value shouldBe 3
    }

    @Test
    fun effectsSentBeforeAnyoneCollects_areDeliveredInOrder_evenBeyondTheBufferSize() = runTest {
        val viewModel = CounterViewModel()
        val count = 100 // more than Channel.BUFFERED (64): nothing may be dropped

        repeat(count) {
            viewModel.onEvent(CounterViewModel.Event.INCREMENT)
            viewModel.onEvent(CounterViewModel.Event.ANNOUNCE)
        }

        viewModel.effects.take(count).toList() shouldBe (1..count).toList()
    }

    @Test
    fun aDeliveredEffect_isNotReplayedToTheNextCollector() = runTest {
        val viewModel = CounterViewModel()
        viewModel.onEvent(CounterViewModel.Event.ANNOUNCE)
        viewModel.effects.take(1).toList() shouldBe listOf(0)

        val replayed = mutableListOf<Int>()
        backgroundScope.launch { viewModel.effects.collect { replayed += it } }
        advanceUntilIdle()

        withClue("replayed: $replayed") { replayed.isEmpty() shouldBe true }
    }

    @Test
    fun launchSingle_ignoresTheSameKey_whileItRuns() {
        val viewModel = WorkViewModel()

        viewModel.submitNow().shouldNotBeNull()
        viewModel.submitNow().shouldBeNull()
        viewModel.onEvent(WorkViewModel.Event.SUBMIT)
        viewModel.isSubmitting() shouldBe true
        viewModel.gate.complete(Unit)

        viewModel.isSubmitting() shouldBe false

        viewModel.started shouldBe listOf("submit")
        viewModel.finished shouldBe listOf("submit")
    }

    @Test
    fun launchSingle_runsAgain_onceTheJobFinished() {
        val viewModel = WorkViewModel()
        viewModel.gate.complete(Unit)

        viewModel.onEvent(WorkViewModel.Event.SUBMIT)
        viewModel.onEvent(WorkViewModel.Event.SUBMIT)

        viewModel.finished shouldBe listOf("submit", "submit")
    }

    @Test
    fun launchSingle_runsAgain_afterTheJobWasCancelled() {
        val viewModel = WorkViewModel()

        viewModel.submitNow().shouldNotBeNull().cancel()
        viewModel.gate.complete(Unit)
        viewModel.onEvent(WorkViewModel.Event.SUBMIT)

        viewModel.started shouldBe listOf("submit", "submit")
        viewModel.finished shouldBe listOf("submit")
    }

    @Test
    fun launchSingle_keysAreIndependent() {
        val viewModel = WorkViewModel()

        viewModel.onEvent(WorkViewModel.Event.SUBMIT)
        viewModel.onEvent(WorkViewModel.Event.REFRESH)

        viewModel.started shouldBe listOf("submit", "refresh")
    }

    @Test
    fun launchLatest_cancelsThePreviousJob_soOnlyTheLastFinishes() {
        val viewModel = WorkViewModel()

        repeat(3) { viewModel.onEvent(WorkViewModel.Event.SEARCH) }
        viewModel.gate.complete(Unit)

        viewModel.started shouldBe listOf("search0", "search1", "search2")
        viewModel.finished shouldBe listOf("search2")
    }
}