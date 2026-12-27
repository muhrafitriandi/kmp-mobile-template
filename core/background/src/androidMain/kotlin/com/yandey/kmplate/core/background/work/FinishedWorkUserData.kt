package com.yandey.kmplate.core.background.work

import com.yandey.kmplate.core.background.BackgroundSchedulerImpl
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.mapError
import com.yandey.kmplate.core.common.storage.UserDataStore
import org.koin.core.annotation.Single

/** WorkManager keeps finished and cancelled work, with its input, for a day. On iOS the queue is a store of `core:datastore`. */
@Single
internal class FinishedWorkUserData(private val scheduler: BackgroundSchedulerImpl) : UserDataStore {
    override val name = "finished tasks"

    override suspend fun clear(): EmptyResult<DataError.Local> = scheduler.forgetFinished().mapError { DataError.Local.UNKNOWN }
}