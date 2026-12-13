package com.yandey.kmplate.core.presentation.form

import app.cash.turbine.test
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Error
import com.yandey.kmplate.core.common.validation.AsyncValidation
import com.yandey.kmplate.core.common.validation.Rules
import com.yandey.kmplate.core.common.validation.length
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.testing.validation.FakeAsyncValidator
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.milliseconds

/** Virtual time: the debounce and cancellation are asserted exactly, with no real waiting. */
class AsyncChecksTest {
    private enum class F { USERNAME }

    private data object Taken : Error

    private val taken = UiText.Dynamic("Taken")
    private val available = FakeAsyncValidator<String, Error>()
    private val schema = FormSchema<F>(messages = { error -> taken.takeIf { error == Taken } })
        .apply { text(F.USERNAME, Rules.length(min = 3), async = available) }
    private val state = MutableStateFlow(schema.initialState())

    private fun TestScope.startChecks() {
        schema.runAsyncChecks(backgroundScope, state, form = { it }) { change -> state.update(change) }
        runCurrent()
    }

    private fun type(text: String) = state.update { it.onChange(schema, F.USERNAME, text) }

    private val username get() = state.value[F.USERNAME]

    @Test
    fun aCheck_runsOnlyOnceTheSyncRulesPass_andAfterTheDebounce() = runTest {
        startChecks()
        type("ab")
        advanceTimeBy(1_000)
        available.calls.shouldBeEmpty()
        username.async shouldBe AsyncCheck.Idle

        type("abc")
        username.isValidating shouldBe true
        advanceTimeBy(ASYNC_CHECK_DEBOUNCE - 1.milliseconds)
        available.calls.shouldBeEmpty()
        advanceTimeBy(2)
        available.calls shouldContainExactly listOf("abc")
        username.async shouldBe AsyncCheck.Done
        state.value.canSubmit shouldBe true
    }

    @Test
    fun typingAgain_duringTheDebounce_checksOnlyTheLatestValue() = runTest {
        startChecks()
        type("abc")
        advanceTimeBy(200)
        type("abcd")
        advanceTimeBy(1_000)
        available.calls shouldContainExactly listOf("abcd")
    }

    @Test
    fun aRunningCheck_isCancelledByANewValue_andItsResultNeverLands() = runTest {
        startChecks()
        available.hold = CompletableDeferred()
        available.result = AsyncValidation.Invalid(Taken)
        type("abc")
        advanceTimeBy(1_000)
        available.calls shouldContainExactly listOf("abc")

        type("ab") // fails the sync rule: the running check is cancelled, nothing new starts
        available.hold?.complete(Unit)
        advanceTimeBy(1_000)
        available.calls shouldContainExactly listOf("abc")
        username.async shouldBe AsyncCheck.Idle
        username.error shouldBe com.yandey.kmplate.core.common.validation.ValidationError.TooShort(3).toUiText()
    }

    @Test
    fun theCheckingState_isVisibleWhileTheCheckRuns() = runTest {
        startChecks()
        available.hold = CompletableDeferred()
        state.test {
            awaitItem()[F.USERNAME].async shouldBe AsyncCheck.Idle
            type("abc")
            awaitItem()[F.USERNAME].isValidating shouldBe true
            advanceTimeBy(1_000)
            expectNoEvents() // still checking: the validator is held
            available.hold?.complete(Unit)
            awaitItem()[F.USERNAME].async shouldBe AsyncCheck.Done
        }
    }

    @Test
    fun anInvalidResult_isTheFieldsError_throughTheFormsMessages() = runTest {
        startChecks()
        available.result = AsyncValidation.Invalid(Taken)
        type("abc")
        advanceTimeBy(1_000)

        username.error shouldBe taken
        state.value.isValid shouldBe false
        state.value.attemptSubmit(schema).state[F.USERNAME].visibleError shouldBe taken
    }

    @Test
    fun anUnavailableCheck_isAHint_neverInvalid() = runTest {
        startChecks()
        available.result = AsyncValidation.Unavailable(DataError.Network.NO_INTERNET)
        type("abc")
        advanceTimeBy(1_000)

        username.async shouldBe AsyncCheck.Unavailable(AsyncUnavailableMessage)
        username.error.shouldBeNull()
        state.value.canSubmit shouldBe true
    }
}