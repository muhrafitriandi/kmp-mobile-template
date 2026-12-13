package com.yandey.kmplate.core.datastore

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import kotlinx.coroutines.flow.StateFlow

/**
 * One typed preferences file (kmp-data-layer, "DataStore"): a `@Serializable` data class with defaults, read and written
 * as a whole. Bind one per file with [KeyValueStoreFactory.create], named by its file (`@Named(SettingsFiles.APP_SETTINGS)`)
 * on the binding and on the parameter: Koin keys a binding by class without type arguments, so two unnamed stores collide.
 */
public interface KeyValueStore<T> {
    /** The stored value. The default until the file is read, and after an unreadable file was reset to the default. */
    public val data: StateFlow<T>

    /** Writes `transform(current)` atomically: concurrent updates run one after another, none is lost. */
    public suspend fun update(transform: (T) -> T): EmptyResult<DataError.Local>
}