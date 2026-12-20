package com.yandey.kmplate.core.datastore

import androidx.datastore.core.DataStore
import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import com.yandey.kmplate.core.common.coroutines.ApplicationScope
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.asEmptyResult
import com.yandey.kmplate.core.common.storage.AppDirectories
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.koin.core.annotation.Single

/**
 * Builds every [KeyValueStore] in the app's files directory, so a feature's store is common code only: no platform
 * source sets, no path. Each file is its own annotated class that calls [create] once (`@Single internal class
 * AppSettingsStore(factory: KeyValueStoreFactory) : KeyValueStore<AppSettingsPreferences> by factory.create(…)`): a
 * second store on the same file throws on its first read. A unit test of such a class hands it a fake with
 * `FakeKeyValueStore.asFactory()` (`core:testing`).
 */
interface KeyValueStoreFactory {
    /** [fileName] follows `<feature>_<name>.json`. */
    fun <T> create(fileName: String, serializer: JsonDataStoreSerializer<T>): KeyValueStore<T>
}

/** The app's [KeyValueStoreFactory]: DataStore files in [AppDirectories], read and written in the [ApplicationScope]. */
@Single
class DataStoreKeyValueStoreFactory(
    private val directories: AppDirectories,
    private val dispatchers: AppDispatchers,
    private val appScope: ApplicationScope,
) : KeyValueStoreFactory {
    override fun <T> create(fileName: String, serializer: JsonDataStoreSerializer<T>): KeyValueStore<T> {
        require(fileName.endsWith(DataStoreFiles.EXTENSION)) { "A store file ends with ${DataStoreFiles.EXTENSION}: [$fileName]" }
        val path = directories.file(fileName)
        return DataStoreKeyValueStore(createDataStore(serializer, dispatchers, parent = appScope.coroutineContext[Job]) { path }, serializer.defaultValue, appScope)
    }
}

/**
 * The file is read once, eagerly, in the app scope; [data] then follows every write, so reads are synchronous after
 * startup. [awaitFirstRead] returns only after [data] holds the read value, so a value read once it returns is the stored
 * one, never the default. A read that fails still releases it: the launch must not wait for a broken file.
 */
internal class DataStoreKeyValueStore<T>(
    private val dataStore: DataStore<T>,
    defaultValue: T,
    scope: CoroutineScope,
) : KeyValueStore<T> {
    private val state = MutableStateFlow(defaultValue)
    private val firstRead = CompletableDeferred<Unit>()

    override val data: StateFlow<T> = state.asStateFlow()

    init {
        scope.launch {
            dataStore.data.collect {
                state.value = it
                firstRead.complete(Unit)
            }
        }.invokeOnCompletion { firstRead.complete(Unit) }
    }

    override suspend fun awaitFirstRead() = firstRead.await()

    override suspend fun update(transform: (T) -> T): EmptyResult<DataError.Local> = safeDataStoreCall { dataStore.updateData { transform(it) } }.asEmptyResult()
}