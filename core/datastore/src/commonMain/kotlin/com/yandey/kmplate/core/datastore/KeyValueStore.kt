package com.yandey.kmplate.core.datastore

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import kotlinx.coroutines.flow.StateFlow

/**
 * One typed preferences file (kmp-data-layer, "DataStore"): a `@Serializable` data class with defaults, read and written
 * as a whole. Bind one per file, by its type, with [KeyValueStoreFactory.create]: `KeyValueStore<AppSettingsPreferences>`
 * needs no qualifier.
 */
interface KeyValueStore<T> {
    /** The stored value. The default until the file is read, and after an unreadable file was reset to the default. */
    val data: StateFlow<T>

    /** Writes `transform(current)` atomically: concurrent updates run one after another, none is lost. */
    suspend fun update(transform: (T) -> T): EmptyResult<DataError.Local>
}