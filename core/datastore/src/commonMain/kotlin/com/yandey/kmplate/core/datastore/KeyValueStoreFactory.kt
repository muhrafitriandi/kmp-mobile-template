package com.yandey.kmplate.core.datastore

import androidx.datastore.core.DataStore
import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import com.yandey.kmplate.core.common.di.KoinQualifiers
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.asEmptyResult
import com.yandey.kmplate.core.common.storage.AppDirectories
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single

/**
 * Builds every [KeyValueStore] in the app's files directory, so a feature's store is common code only: no platform
 * source sets, no path. Call [create] once per file, from a `@Single` binding named by the file name: a second store on the same
 * file throws on its first read.
 */
@Single
public class KeyValueStoreFactory(
    private val directories: AppDirectories,
    private val dispatchers: AppDispatchers,
    @Named(KoinQualifiers.APP_SCOPE) private val appScope: CoroutineScope,
) {
    /** [fileName] follows `<feature>_<name>.json`. */
    public fun <T> create(fileName: String, serializer: JsonDataStoreSerializer<T>): KeyValueStore<T> {
        require(fileName.endsWith(DataStoreFiles.EXTENSION)) { "A store file ends with ${DataStoreFiles.EXTENSION}: [$fileName]" }
        val path = directories.file(fileName)
        return DataStoreKeyValueStore(createDataStore(serializer, dispatchers, parent = appScope.coroutineContext[Job]) { path }, serializer.defaultValue, appScope)
    }
}

/** The [StateFlow] is shared eagerly in the app scope, so reads are synchronous after startup. */
internal class DataStoreKeyValueStore<T>(
    private val dataStore: DataStore<T>,
    defaultValue: T,
    scope: CoroutineScope,
) : KeyValueStore<T> {
    override val data: StateFlow<T> = dataStore.data.stateIn(scope, SharingStarted.Eagerly, defaultValue)

    override suspend fun update(transform: (T) -> T): EmptyResult<DataError.Local> = safeDataStoreCall { dataStore.updateData { transform(it) } }.asEmptyResult()
}