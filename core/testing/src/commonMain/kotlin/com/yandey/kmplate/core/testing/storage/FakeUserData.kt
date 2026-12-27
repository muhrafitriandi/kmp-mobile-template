package com.yandey.kmplate.core.testing.storage

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.storage.UserData

/** A [UserData] that only counts the calls. */
class FakeUserData : UserData {
    /** When set, every call fails with it. */
    var failure: DataError.Local? = null

    /** How often everything was removed. */
    var removals: Int = 0
        private set

    override suspend fun removeAll(): EmptyResult<DataError.Local> {
        failure?.let { return Result.Failure(it) }
        removals++
        return Result.Success(Unit)
    }
}