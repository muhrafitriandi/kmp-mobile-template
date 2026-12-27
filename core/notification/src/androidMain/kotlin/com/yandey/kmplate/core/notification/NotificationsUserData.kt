package com.yandey.kmplate.core.notification

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.storage.UserDataStore
import org.koin.core.annotation.Single

/** The shown ones. Those that wait are background tasks, which `core:background` removes. */
@Single
internal class NotificationsUserData(private val tray: NotificationTray) : UserDataStore {
    override val name = "notifications"

    override suspend fun clear(): EmptyResult<DataError.Local> {
        tray.removeAll()
        return Result.Success(Unit)
    }
}