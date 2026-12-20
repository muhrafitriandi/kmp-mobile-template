package com.yandey.kmplate.core.testing.datastore

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.datastore.JsonDataStoreSerializer
import com.yandey.kmplate.core.datastore.KeyValueStore
import com.yandey.kmplate.core.datastore.KeyValueStoreFactory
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

/**
 * A [KeyValueStoreFactory] that hands this fake to every `create` call: the unit test of a class that takes a store
 * class builds that class on it (`AppSettingsStore(store.asFactory())`) and keeps the fake to seed and inspect it.
 */
fun <T> FakeKeyValueStore<T>.asFactory(): KeyValueStoreFactory = object : KeyValueStoreFactory {
    // The store class asks for the type this fake holds: the test builds the fake for that store.
    @Suppress("UNCHECKED_CAST")
    override fun <R> create(fileName: String, serializer: JsonDataStoreSerializer<R>): KeyValueStore<R> = this@asFactory as KeyValueStore<R>
}