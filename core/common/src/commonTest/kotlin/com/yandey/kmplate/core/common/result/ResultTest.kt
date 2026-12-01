package com.yandey.kmplate.core.common.result

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.fail

class ResultTest {
    private enum class TestError : Error { FIRST, SECOND }

    private enum class OtherError : Error { MAPPED }

    private val success: Result<Int, TestError> = Result.Success(2)
    private val failure: Result<Int, TestError> = Result.Failure(TestError.FIRST)

    @Test
    fun map_transformsSuccess_andKeepsFailureUntouched() {
        assertEquals(Result.Success("2"), success.map { it.toString() })
        assertSame(failure, failure.map { fail("transform must not run on a failure") })
    }

    @Test
    fun mapError_transformsFailure_andKeepsSuccessUntouched() {
        assertEquals(Result.Failure(OtherError.MAPPED), failure.mapError { OtherError.MAPPED })
        assertSame(success, success.mapError { fail("transform must not run on a success") })
    }

    @Test
    fun flatMap_canTurnSuccessIntoFailure_andStopsAtTheFirstFailure() {
        assertEquals(Result.Failure(TestError.SECOND), success.flatMap { Result.Failure(TestError.SECOND) })
        assertSame(failure, failure.flatMap { fail("transform must not run on a failure") })
    }

    @Test
    fun fold_callsExactlyOneBranch() {
        assertEquals("ok 2", success.fold(onSuccess = { "ok $it" }, onFailure = { fail("wrong branch") }))
        assertEquals("FIRST", failure.fold(onSuccess = { fail("wrong branch") }, onFailure = { it.name }))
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

        assertSame(success, chained)
        assertEquals(listOf("success 2", "failure FIRST"), seen)
    }

    @Test
    fun getOrNull_returnsDataOrNull_evenWhenTheDataItselfIsNull() {
        assertEquals(2, success.getOrNull())
        assertNull(failure.getOrNull())
        assertNull(Result.Success(null).getOrNull())
    }

    @Test
    fun asEmptyResult_dropsTheData_andKeepsTheError() {
        assertEquals(Result.Success(Unit), success.asEmptyResult())
        assertEquals(Result.Failure(TestError.FIRST), failure.asEmptyResult())
    }
}