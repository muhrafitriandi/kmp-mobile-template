package com.yandey.kmplate.core.testing.datastore

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.datastore.KeyValueStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** An in-memory [KeyValueStore] for unit tests of the classes that use one. The real store is tested on a device. */
class FakeKeyValueStore<T>(initial: T) : KeyValueStore<T> {
    override val data = MutableStateFlow(initial)

    /** In memory, so there is nothing to read: [data] already holds the value. */
    override suspend fun awaitFirstRead() = Unit

    /** When set, every update fails with it and changes nothing. */
    var failure: DataError.Local? = null

    override suspend fun update(transform: (T) -> T): EmptyResult<DataError.Local> {
        failure?.let { return Result.Failure(it) }
        data.update(transform)
        return Result.Success(Unit)
    }
}