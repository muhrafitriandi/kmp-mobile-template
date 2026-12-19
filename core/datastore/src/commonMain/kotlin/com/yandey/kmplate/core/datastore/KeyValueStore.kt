package com.yandey.kmplate.core.datastore

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.startup.Preload
import kotlinx.coroutines.flow.StateFlow

/**
 * One typed preferences file (kmp-data-layer, "DataStore"): a `@Serializable` data class with defaults, read and written
 * as a whole. Bind one per file with [KeyValueStoreFactory.create], named by its file (`@Named(SettingsFiles.APP_SETTINGS)`)
 * on the binding and on the parameter: Koin keys a binding by class without type arguments, so two unnamed stores collide.
 */
interface KeyValueStore<T> {
    /**
     * The stored value. The default until the file is read, and after an unreadable file was reset to the default. A file
     * the first frame shows is read before it ([preload]): then [data] holds the stored value from the first frame.
     */
    val data: StateFlow<T>

    /** Returns once the file has been read and [data] holds its value (or, for a file that can't be read, the default). */
    suspend fun awaitFirstRead()

    /** Writes `transform(current)` atomically: concurrent updates run one after another, none is lost. */
    suspend fun update(transform: (T) -> T): EmptyResult<DataError.Local>
}

/**
 * This file, read before the app's first frame (ADR 0023): bind the result as a `@Single` [Preload] next to the store.
 * [name] is the file's name, for the log line when the read outlasts the launch limit.
 */
fun KeyValueStore<*>.preload(name: String): Preload = Preload(name) { awaitFirstRead() }