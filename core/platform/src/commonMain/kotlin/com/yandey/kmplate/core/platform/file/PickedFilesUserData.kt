package com.yandey.kmplate.core.platform.file

import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.storage.UserDataStore
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Single

/** The copies of what the user picked. */
@Single
internal class PickedFilesUserData(
    private val copies: PickedCopies,
    private val dispatchers: AppDispatchers,
) : UserDataStore {
    override val name = "picked files"

    override suspend fun clear(): EmptyResult<DataError.Local> = withContext(dispatchers.io) { copies.deleteAll() }
}