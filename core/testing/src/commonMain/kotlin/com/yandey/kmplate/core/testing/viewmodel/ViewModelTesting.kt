package com.yandey.kmplate.core.testing.viewmodel

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.turbineScope
import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import com.yandey.kmplate.core.testing.coroutines.TestAppDispatchers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

/**
 * `runTest` for a ViewModel test: `Dispatchers.Main` (behind `viewModelScope`) is an [UnconfinedTestDispatcher] on the
 * test's scheduler for the length of [testBody], and [testBody] gets [TestAppDispatchers] on it for the use cases and
 * repositories it builds. Unconfined: an event's work runs before `onEvent` returns, so the state can be asserted right
 * after it. A test that must see a state in between holds the work with a gate (`CompletableDeferred`) in its fake.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun runViewModelTest(testBody: suspend TestScope.(dispatchers: TestAppDispatchers) -> Unit): TestResult {
    val dispatcher = UnconfinedTestDispatcher()
    Dispatchers.setMain(dispatcher)
    try {
        return runTest(dispatcher) { testBody(TestAppDispatchers(dispatcher)) }
    } finally {
        Dispatchers.resetMain()
    }
}

/** The ViewModel's [states] (current state first) and [effects], as Turbine receivers. */
class ViewModelTurbines<S, F>(
    val states: ReceiveTurbine<S>,
    val effects: ReceiveTurbine<F>,
)

/**
 * Collects state and effects together while [validate] runs. Every effect must be consumed (`effects.awaitItem()`): an
 * unexpected one fails the test. States left unread are ignored, because the current state is also readable as
 * `viewModel.state.value`.
 */
suspend fun <S, F> MviViewModel<S, *, F>.test(validate: suspend ViewModelTurbines<S, F>.() -> Unit) {
    turbineScope {
        val states = state.testIn(this)
        val effects = effects.testIn(this)
        ViewModelTurbines(states, effects).validate()
        effects.ensureAllEventsConsumed()
        effects.cancel()
        states.cancelAndIgnoreRemainingEvents()
    }
}