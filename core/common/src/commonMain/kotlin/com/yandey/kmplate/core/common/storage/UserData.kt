package com.yandey.kmplate.core.common.storage

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult

/**
 * Everything the app keeps on the device (ADR 0042), for signing out or a user who wants their data removed. Injected into
 * ViewModels; tests use `FakeUserData` (`core:testing`).
 */
interface UserData {
    /**
     * Leaves the app as after a fresh install: no preferences, database rows, secrets, pictures, copied files, web page data
     * or waiting background tasks. It finishes even when the caller is cancelled. A failure means that something is
     * still there, and that everything else is gone: calling it again is safe.
     */
    suspend fun removeAll(): EmptyResult<DataError.Local>
}

/**
 * One place that keeps data on the device, bound as an annotated class of its own next to the storage: [UserData] collects
 * every one. New storage needs one too, and `UserDataTest` in `:architecture-test` fails without it.
 */
interface UserDataStore {
    /** What it holds, for the log when it can't be cleared. */
    val name: String

    /** Removes everything it holds, also what an earlier process wrote. The app keeps running and may use it again at once. */
    suspend fun clear(): EmptyResult<DataError.Local>
}