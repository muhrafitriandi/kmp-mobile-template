package com.yandey.kmplate.core.common.result

import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import kotlin.test.Test
import kotlin.test.fail

class ResultTest {
    private enum class TestError : Error { FIRST, SECOND }

    private enum class OtherError : Error { MAPPED }

    private val success: Result<Int, TestError> = Result.Success(2)
    private val failure: Result<Int, TestError> = Result.Failure(TestError.FIRST)

    @Test
    fun map_transformsSuccess_andKeepsFailureUntouched() {
        success.map { it.toString() } shouldBe Result.Success("2")
        failure.map { fail("transform must not run on a failure") } shouldBeSameInstanceAs failure
    }

    @Test
    fun mapError_transformsFailure_andKeepsSuccessUntouched() {
        failure.mapError { OtherError.MAPPED } shouldBe Result.Failure(OtherError.MAPPED)
        success.mapError { fail("transform must not run on a success") } shouldBeSameInstanceAs success
    }

    @Test
    fun flatMap_canTurnSuccessIntoFailure_andStopsAtTheFirstFailure() {
        success.flatMap { Result.Failure(TestError.SECOND) } shouldBe Result.Failure(TestError.SECOND)
        failure.flatMap<Int, TestError, Int> { fail("transform must not run on a failure") } shouldBeSameInstanceAs failure
    }

    @Test
    fun fold_callsExactlyOneBranch() {
        success.fold(onSuccess = { "ok $it" }, onFailure = { fail("wrong branch") }) shouldBe "ok 2"
        failure.fold(onSuccess = { fail("wrong branch") }, onFailure = { it.name }) shouldBe "FIRST"
    }

    @Test
    fun onSuccessAndOnFailure_runOnlyOnTheirBranch_andReturnTheSameResult() {
        val seen = mutableListOf<String>()

        val chained = success
            .onSuccess { seen += "success $it" }
            .onFailure { seen += "failure $it" }
        failure
            .onSuccess { seen += "success $it" }
            .onFailure { seen += "failure $it" }

        chained shouldBeSameInstanceAs success
        seen shouldBe listOf("success 2", "failure FIRST")
    }

    @Test
    fun getOrElse_returnsData_orTheFallbackForTheError() {
        success.getOrElse { fail("fallback must not run on a success") } shouldBe 2
        failure.getOrElse { error -> if (error == TestError.FIRST) -1 else -2 } shouldBe -1
    }

    @Test
    fun getOrElse_canReturnEarlyFromTheCaller() {
        fun firstStep(result: Result<Int, TestError>): String {
            val data = result.getOrElse { return "stopped at $it" }
            return "got $data"
        }
        firstStep(success) shouldBe "got 2"
        firstStep(failure) shouldBe "stopped at FIRST"
    }

    @Test
    fun getOrNull_returnsDataOrNull_evenWhenTheDataItselfIsNull() {
        success.getOrNull() shouldBe 2
        failure.getOrNull() shouldBe null
        Result.Success(null).getOrNull() shouldBe null
    }

    @Test
    fun asEmptyResult_dropsTheData_andKeepsTheError() {
        success.asEmptyResult() shouldBe Result.Success(Unit)
        failure.asEmptyResult() shouldBe Result.Failure(TestError.FIRST)
    }

    @Test
    fun zip_combinesTwoSuccesses_andReturnsTheFirstFailureInReadingOrder() {
        val three: Result<Int, TestError> = Result.Success(3)
        val second: Result<Int, TestError> = Result.Failure(TestError.SECOND)

        success.zip(three) { a, b -> a * b } shouldBe Result.Success(6)
        failure.zip(second) { _, _ -> fail("transform must not run when one fails") } shouldBeSameInstanceAs failure
        success.zip(second) { _, _ -> fail("transform must not run when one fails") } shouldBeSameInstanceAs second
        second.zip(failure) { _, _ -> fail("transform must not run when one fails") } shouldBeSameInstanceAs second
    }

    @Test
    fun recover_turnsAnExpectedFailureIntoAFallback_orAnotherError_andKeepsSuccess() {
        failure.recover { Result.Success(0) } shouldBe Result.Success(0)
        failure.recover { Result.Failure(OtherError.MAPPED) } shouldBe Result.Failure(OtherError.MAPPED)
        failure.recover { if (it == TestError.SECOND) Result.Success(0) else Result.Failure(it) } shouldBe failure
        success.recover<Int, TestError, OtherError> { fail("transform must not run on a success") } shouldBeSameInstanceAs success
    }

    @Test
    fun andThen_keepsTheValue_whenTheStepSucceeds_andReturnsTheStepsFailure() {
        val seen = mutableListOf<Int>()

        success.andThen {
            seen += it
            Result.Success(Unit)
        } shouldBeSameInstanceAs success
        success.andThen { Result.Failure(TestError.SECOND) } shouldBe Result.Failure(TestError.SECOND)
        failure.andThen { fail("the step must not run after a failure") } shouldBeSameInstanceAs failure
        seen shouldBe listOf(2)
    }
}