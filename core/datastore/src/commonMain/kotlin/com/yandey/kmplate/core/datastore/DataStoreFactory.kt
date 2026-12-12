package com.yandey.kmplate.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.core.okio.OkioStorage
import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import okio.FileSystem
import okio.Path.Companion.toPath

/**
 * One DataStore per file, created exactly once (a second instance on the same file throws). Features don't call this: they
 * get a [KeyValueStore] from [KeyValueStoreFactory]. A corrupt file resets to the serializer's default instead of failing
 * every read.
 */
internal fun <T> createDataStore(
    serializer: JsonDataStoreSerializer<T>,
    dispatchers: AppDispatchers,
    producePath: () -> String,
): DataStore<T> = DataStoreFactory.create(
    storage = OkioStorage(fileSystem = systemFileSystem, serializer = serializer, producePath = { producePath().toPath() }),
    corruptionHandler = ReplaceFileCorruptionHandler { serializer.defaultValue },
    scope = CoroutineScope(dispatchers.io + SupervisorJob()),
)

/** Okio's `FileSystem.SYSTEM` exists on every platform but not in common code. */
internal expect val systemFileSystem: FileSystem

/** File names follow `<feature>_<name>.json` (kmp-data-layer). */
object DataStoreFiles {
    const val EXTENSION = ".json"
}