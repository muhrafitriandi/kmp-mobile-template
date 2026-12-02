package com.yandey.kmplate.core.presentation.mvi

import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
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
}