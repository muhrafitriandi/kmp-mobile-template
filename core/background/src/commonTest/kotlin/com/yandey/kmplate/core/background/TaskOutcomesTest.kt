package com.yandey.kmplate.core.background

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlin.test.Test

class TaskOutcomesTest {
    @Test
    fun aSuccess_isASuccess() {
        Result.Success(Unit).toTaskOutcome() shouldBe TaskOutcome.Success
    }

    @Test
    fun transientNetworkErrors_retry() {
        listOf(
            DataError.Network.NO_INTERNET,
            DataError.Network.REQUEST_TIMEOUT,
            DataError.Network.TOO_MANY_REQUESTS,
            DataError.Network.SERVER_ERROR,
            DataError.Network.SERVICE_UNAVAILABLE,
            DataError.Network.UPDATE_REQUIRED,
            DataError.Network.UNAUTHORIZED,
            DataError.Network.UNKNOWN,
            DataError.Api(code = "TOKEN_EXPIRED", needsLogin = true),
        ).forEach { Result.Failure(it).toTaskOutcome().shouldBeInstanceOf<TaskOutcome.Retry>() }
    }

    @Test
    fun everyOtherError_failsForGood() {
        val permanent = DataError.Network.entries - setOf(
            DataError.Network.NO_INTERNET,
            DataError.Network.REQUEST_TIMEOUT,
            DataError.Network.TOO_MANY_REQUESTS,
            DataError.Network.SERVER_ERROR,
            DataError.Network.SERVICE_UNAVAILABLE,
            DataError.Network.UPDATE_REQUIRED,
            DataError.Network.UNAUTHORIZED,
            DataError.Network.UNKNOWN,
        )
        (permanent + DataError.Local.entries + DataError.Api(code = "VALIDATION_ERROR"))
            .forEach { it.toTaskOutcome().shouldBeInstanceOf<TaskOutcome.Failure>() }
    }

    @Test
    fun theReason_namesTheError_withoutTheBackendsText() {
        DataError.Api(code = "GONE", message = "user@example.com was deleted").toTaskOutcome() shouldBe TaskOutcome.Failure("api GONE")
    }
}