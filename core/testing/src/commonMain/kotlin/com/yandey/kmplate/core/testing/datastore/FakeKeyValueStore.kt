package com.yandey.kmplate.core.testing.datastore

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.datastore.JsonDataStoreSerializer
import com.yandey.kmplate.core.datastore.KeyValueStore
import com.yandey.kmplate.core.datastore.KeyValueStoreFactory
import com.yandey.kmplate.core.datastore.PreloadedKeyValueStore
import com.yandey.kmplate.core.datastore.TemporaryKeyValueStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlin.time.Duration

/**
 * An in-memory store for unit tests of the classes that use one, of any kind. A temporary one is over when the test calls [clear]. The real store is tested on a device.
 * Seed and inspect it through [value]; it is always read, so [await] returns at once.
 */
class FakeKeyValueStore<T>(
    initial: T,
    override val name: String = "fake.json",
    private val default: T = initial,
) : PreloadedKeyValueStore<T>,
    TemporaryKeyValueStore<T> {
    override val value = MutableStateFlow(initial)

    override val data: Flow<T> = value

    override suspend fun current(): T = value.value

    override suspend fun await() = Unit

    /** When set, every update fails with it and changes nothing. */
    var failure: DataError.Local? = null

    override suspend fun update(transform: (T) -> T): EmptyResult<DataError.Local> {
        failure?.let { return Result.Failure(it) }
        value.update(transform)
        return Result.Success(Unit)
    }

    override suspend fun clear(): EmptyResult<DataError.Local> = update { default }
}

/**
 * A [KeyValueStoreFactory] that hands this fake to every call: the unit test of a class that takes a store class builds
 * that class on it (`AppSettingsStore(store.asFactory())`) and keeps the fake to seed and inspect it.
 */
fun <T> FakeKeyValueStore<T>.asFactory(): KeyValueStoreFactory = object : KeyValueStoreFactory {
    // The store class asks for the type this fake holds: the test builds the fake for that store.
    @Suppress("UNCHECKED_CAST")
    override fun <R> createPersistent(
        fileName: String,
        serializer: JsonDataStoreSerializer<R>,
        encrypted: Boolean,
    ): KeyValueStore<R> = this@asFactory as KeyValueStore<R>

    @Suppress("UNCHECKED_CAST")
    override fun <R> createPreloaded(
        fileName: String,
        serializer: JsonDataStoreSerializer<R>,
        encrypted: Boolean,
    ): PreloadedKeyValueStore<R> = this@asFactory as PreloadedKeyValueStore<R>

    @Suppress("UNCHECKED_CAST")
    override fun <R> createTemporary(
        fileName: String,
        serializer: JsonDataStoreSerializer<R>,
        expiresAfter: Duration,
        atMost: Duration,
        encrypted: Boolean,
    ): TemporaryKeyValueStore<R> = this@asFactory as TemporaryKeyValueStore<R>
}