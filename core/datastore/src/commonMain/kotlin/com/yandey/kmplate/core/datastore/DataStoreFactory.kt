package com.yandey.kmplate.core.datastore

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.core.okio.OkioSerializer
import androidx.datastore.core.okio.OkioStorage
import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import com.yandey.kmplate.core.common.report.UnexpectedFailures
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import okio.FileSystem
import okio.Path.Companion.toPath

/**
 * One DataStore per file, created exactly once (a second instance on the same file throws while the first one's scope is
 * active). Features don't call this: they get a [KeyValueStore] from [KeyValueStoreFactory]. A corrupt file resets to the
 * serializer's default instead of failing every read, and is reported. Its scope is a child of [parent] (the app scope), so cancelling that
 * releases the file: a test that starts the Koin graph again can open it again.
 */
internal fun <T> createDataStore(
    serializer: OkioSerializer<T>,
    dispatchers: AppDispatchers,
    parent: Job? = null,
    migrations: List<DataMigration<T>> = emptyList(),
    producePath: () -> String,
): DataStore<T> = DataStoreFactory.create(
    storage = OkioStorage(fileSystem = systemFileSystem, serializer = serializer, producePath = { producePath().toPath() }),
    corruptionHandler = ReplaceFileCorruptionHandler { corruption ->
        // The user loses this file's values. Without the cause: a decoding error quotes the file.
        UnexpectedFailures.report(CorruptionException(corruption.message.orEmpty()))
        serializer.defaultValue
    },
    migrations = migrations,
    scope = CoroutineScope(dispatchers.io + SupervisorJob(parent)),
)

/** Okio's `FileSystem.SYSTEM` exists on every platform but not in common code. */
internal expect val systemFileSystem: FileSystem

/** File names follow `<feature>_<name>.json` (kmp-data-layer). */
object DataStoreFiles {
    /** The extension every store file ends with. */
    const val EXTENSION: String = ".json"

    /** The folder of temporary stores (ADR 0044). The backup rules in `:androidApp` name it too. */
    const val TEMPORARY_FOLDER: String = "temporary"
}