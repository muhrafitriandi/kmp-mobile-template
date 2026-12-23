package com.yandey.kmplate.core.testing.error

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.presentation.error.ErrorDecision
import com.yandey.kmplate.core.presentation.error.ErrorPresenter
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

/** Records the errors shown and answers them in order from [decisions], then with [ErrorDecision.Closed]. */
class FakeErrorPresenter(vararg decisions: ErrorDecision) : ErrorPresenter {
    private val answers = ArrayDeque(decisions.toList())
    val shown = mutableListOf<DataError>()

    override suspend fun show(error: DataError): ErrorDecision {
        shown += error
        delay(READING_TIME)
        return answers.removeFirstOrNull() ?: ErrorDecision.Closed
    }

    private companion object {
        /** Virtual time: a real user's answer never comes in the same instant, while the failed call is still finishing. */
        val READING_TIME = 1.seconds
    }
}