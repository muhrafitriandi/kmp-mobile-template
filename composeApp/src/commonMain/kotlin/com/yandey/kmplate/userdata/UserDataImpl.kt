package com.yandey.kmplate.userdata

import co.touchlab.kermit.Logger
import com.yandey.kmplate.core.background.BackgroundScheduler
import com.yandey.kmplate.core.background.BackgroundWork
import com.yandey.kmplate.core.common.coroutines.ApplicationScope
import com.yandey.kmplate.core.common.report.CrashReporter
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.mapError
import com.yandey.kmplate.core.common.result.onFailure
import com.yandey.kmplate.core.common.storage.UserData
import com.yandey.kmplate.core.common.storage.UserDataStore
import kotlinx.coroutines.async
import org.koin.core.annotation.Single

/**
 * Background tasks stop first, or they could store something again, and the periodic ones are scheduled when all is gone.
 * In the app scope: a user who leaves the screen still wants the rest removed.
 */
@Single
internal class UserDataImpl(
    private val stores: List<UserDataStore>,
    private val scheduler: BackgroundScheduler,
    private val backgroundWork: BackgroundWork,
    private val scope: ApplicationScope,
    private val crashReporter: CrashReporter,
    logger: Logger,
) : UserData {
    private val logger = logger.withTag("UserData")

    override suspend fun removeAll(): EmptyResult<DataError.Local> = scope.async {
        val tasks = scheduler.cancelAll().onFailure { logger.e { "background tasks: not cancelled ($it)" } }.mapError { DataError.Local.UNKNOWN }
        val cleared = stores.map { store -> store.clear().onFailure { logger.e { "${store.name}: not removed ($it)" } } }
        crashReporter.setUserId(null)
        backgroundWork.schedulePeriodic()
        (cleared + tasks).firstOrNull { it is Result.Failure } ?: tasks
    }.await()
}