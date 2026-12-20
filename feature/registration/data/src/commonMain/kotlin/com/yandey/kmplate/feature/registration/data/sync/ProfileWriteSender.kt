package com.yandey.kmplate.feature.registration.data.sync

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.onSuccess
import com.yandey.kmplate.core.common.sync.PendingWriteSender
import com.yandey.kmplate.feature.registration.data.local.ProfileServiceLocalDataSource
import com.yandey.kmplate.feature.registration.data.local.ProfileStore
import com.yandey.kmplate.feature.registration.data.local.StoredProfileStatus
import com.yandey.kmplate.feature.registration.data.local.sentUsername
import org.koin.core.annotation.Factory

/**
 * Sends a profile that was saved offline, and moves the kept profile to its server's answer: sent, or refused. A write for a
 * profile the user has replaced since changes nothing on the device.
 */
@Factory
internal class ProfileWriteSender(
    private val service: ProfileServiceLocalDataSource,
    private val store: ProfileStore,
) : PendingWriteSender {
    override suspend fun send(payload: String, requestKey: String): EmptyResult<DataError> {
        val write = ProfileWriteJson.decodeFromString(ProfileWrite.serializer(), payload)
        return service.create(write.username, write.email, registered = store.sentUsername(), requestKey = requestKey)
            .onSuccess { mark(write, StoredProfileStatus.SENT) }
    }

    override suspend fun onRejected(payload: String, error: DataError) {
        mark(ProfileWriteJson.decodeFromString(ProfileWrite.serializer(), payload), StoredProfileStatus.REJECTED)
    }

    // A failed write of the status is shown as it was; the server's answer is what counts.
    private suspend fun mark(write: ProfileWrite, status: StoredProfileStatus) {
        store.update { preferences ->
            val kept = preferences.profile?.takeIf { it.username == write.username && it.status == StoredProfileStatus.PENDING }
            if (kept == null) preferences else preferences.copy(profile = kept.copy(status = status))
        }
    }
}