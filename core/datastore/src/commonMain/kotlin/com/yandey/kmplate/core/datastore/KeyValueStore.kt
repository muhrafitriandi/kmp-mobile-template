package com.yandey.kmplate.core.datastore

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.startup.Preload
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * One typed preferences file (kmp-data-layer, "DataStore"): a `@Serializable` data class with defaults, read and written
 * as a whole. Each file is its own class (`@Single internal class ProfileStore(factory: KeyValueStoreFactory) :
 * KeyValueStore<ProfilePreferences> by factory.createPersistent(…)`), injected by that class: Koin keys a binding by class without
 * type arguments, so two bindings of `KeyValueStore<…>` itself would replace each other. A file the first frame shows is
 * a [PreloadedKeyValueStore] instead.
 */
interface KeyValueStore<T> {
    /** The stored value, then every change. Its first value comes from the file, never a placeholder: a missing or unreadable file gives the default. */
    val data: Flow<T>

    /** The stored value now: waits for the file's first read when it hasn't happened yet. */
    suspend fun current(): T

    /** Writes `transform(current)` atomically: concurrent updates run one after another, none is lost. */
    suspend fun update(transform: (T) -> T): EmptyResult<DataError.Local>
}

/**
 * A file read before the app's first frame (ADR 0023), for a value the first frame shows (the theme). It is its own
 * [Preload]: a `@Single(binds = [Preload::class])` class delegating to `KeyValueStoreFactory.createPreloaded` (Koin binds
 * only the interfaces a class names), and `LaunchGate` waits for it. Only once that read is done does [value] hold the stored value; [data] waits for it.
 */
interface PreloadedKeyValueStore<T> :
    KeyValueStore<T>,
    Preload {
    /** The stored value, for a synchronous read after the launch gate. The default before the file is read. */
    val value: StateFlow<T>
}