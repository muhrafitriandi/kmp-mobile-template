package com.yandey.kmplate.core.notification

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.storage.UserDataStore
import org.koin.core.annotation.Single

/** The shown ones, and the pictures of those that wait. The waiting ones are background tasks, which `core:background` removes. */
@Single
internal class NotificationsUserData(
    private val tray: NotificationTray,
    private val pictures: NotificationPictures,
) : UserDataStore {
    override val name = "notifications"

    override suspend fun clear(): EmptyResult<DataError.Local> {
        tray.removeAll()
        return if (pictures.forgetAll()) Result.Success(Unit) else Result.Failure(DataError.Local.UNKNOWN)
    }
}