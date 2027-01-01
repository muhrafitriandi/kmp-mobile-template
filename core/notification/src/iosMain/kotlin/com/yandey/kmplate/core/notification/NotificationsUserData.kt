package com.yandey.kmplate.core.notification

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.storage.UserDataStore
import org.koin.core.annotation.Single

/** The shown and the scheduled ones. */
@Single
internal class NotificationsUserData : UserDataStore {
    override val name = "notifications"

    override suspend fun clear(): EmptyResult<DataError.Local> {
        notificationCenter()?.run {
            removeAllPendingNotificationRequests()
            removeAllDeliveredNotifications()
        }
        return Result.Success(Unit)
    }
}