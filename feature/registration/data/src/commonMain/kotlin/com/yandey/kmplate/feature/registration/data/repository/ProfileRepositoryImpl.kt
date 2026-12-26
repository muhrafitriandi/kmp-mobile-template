package com.yandey.kmplate.feature.registration.data.repository

import com.yandey.kmplate.core.background.BackgroundScheduler
import com.yandey.kmplate.core.background.ExistingTaskPolicy
import com.yandey.kmplate.core.background.NoPayload
import com.yandey.kmplate.core.background.OneTimeTask
import com.yandey.kmplate.core.background.TaskConstraints
import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.flatMap
import com.yandey.kmplate.core.common.result.isTransient
import com.yandey.kmplate.core.common.result.map
import com.yandey.kmplate.core.common.result.mapError
import com.yandey.kmplate.core.common.result.onSuccess
import com.yandey.kmplate.core.common.sync.Outbox
import com.yandey.kmplate.core.common.sync.PendingWriteStore
import com.yandey.kmplate.core.common.sync.newRequestKey
import com.yandey.kmplate.feature.registration.data.background.RegistrationTasks
import com.yandey.kmplate.feature.registration.data.local.PhotoServiceLocalDataSource
import com.yandey.kmplate.feature.registration.data.local.ProfileServiceLocalDataSource
import com.yandey.kmplate.feature.registration.data.local.ProfileStore
import com.yandey.kmplate.feature.registration.data.local.TakenUsernamesLocalDataSource
import com.yandey.kmplate.feature.registration.data.local.sentUsername
import com.yandey.kmplate.feature.registration.data.mapper.toDomain
import com.yandey.kmplate.feature.registration.data.mapper.toStored
import com.yandey.kmplate.feature.registration.data.mapper.toWrite
import com.yandey.kmplate.feature.registration.data.remote.RegistrationApiCodes
import com.yandey.kmplate.feature.registration.data.sync.PROFILE_WRITES
import com.yandey.kmplate.feature.registration.data.sync.ProfileWrite
import com.yandey.kmplate.feature.registration.data.sync.ProfileWriteJson
import com.yandey.kmplate.feature.registration.domain.model.Profile
import com.yandey.kmplate.feature.registration.domain.model.ProfileStatus
import com.yandey.kmplate.feature.registration.domain.model.RegistrationError
import com.yandey.kmplate.feature.registration.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Factory

/**
 * The profile in its [ProfileStore]; usernames are taken when they are on the local list or the saved profile's. Saving asks
 * the stand-in backend first and turns its validation refusal into [RegistrationError.Rejected]. When the backend can't be
 * reached, the profile is kept as pending and queued in the outbox with the request key of that attempt (ADR 0027), and a
 * background task sends it once the network is back.
 */
@Factory
internal class ProfileRepositoryImpl(
    private val store: ProfileStore,
    private val takenUsernames: TakenUsernamesLocalDataSource,
    private val service: ProfileServiceLocalDataSource,
    private val photos: PhotoServiceLocalDataSource,
    pendingWrites: PendingWriteStore,
    private val scheduler: BackgroundScheduler,
) : ProfileRepository {
    private val outbox = Outbox(PROFILE_WRITES, pendingWrites)

    override fun observeProfile(): Flow<Profile?> = store.data.map { it.profile?.toDomain() }.distinctUntilChanged()

    override suspend fun isUsernameAvailable(username: String): Result<Boolean, DataError> =
        takenUsernames.isTaken(username).map { taken -> !taken && store.current().profile?.username != username }

    override suspend fun sendPhoto(photo: LocalFile, onProgress: (Float) -> Unit): Result<String, DataError> = photos.send(photo, onProgress)

    override suspend fun save(profile: Profile): Result<Profile, RegistrationError> {
        val requestKey = newRequestKey()
        return when (val sent = service.create(profile.username, profile.email, registered = store.sentUsername(), requestKey = requestKey)) {
            is Result.Success -> keep(profile.copy(status = ProfileStatus.Sent))
            is Result.Failure -> if (sent.error.isTransient) queue(profile, requestKey) else Result.Failure(toRegistrationError(sent.error))
        }
    }

    // The key of the attempt that failed: if that request did arrive, the queued one is answered without a second save.
    private suspend fun queue(profile: Profile, requestKey: String): Result<Profile, RegistrationError> =
        outbox.add(ProfileWriteJson.encodeToString(ProfileWrite.serializer(), profile.toWrite()), requestKey)
            .mapError { RegistrationError.Data(it) }
            .flatMap { keep(profile.copy(status = ProfileStatus.Pending)) }
            .onSuccess { scheduleSend() }

    private suspend fun keep(profile: Profile): Result<Profile, RegistrationError> =
        store.update { it.copy(profile = profile.toStored()) }.mapError { RegistrationError.Data(it) }.map { profile }

    // Replace, not Keep: a send that is running may have read the queue before this write. Sending it twice is safe (one key).
    // Should scheduling fail, the write stays queued and the next offline save schedules the send again.
    private suspend fun scheduleSend() {
        scheduler.enqueue(
            OneTimeTask(RegistrationTasks.SendPendingProfiles, NoPayload, policy = ExistingTaskPolicy.Replace, constraints = TaskConstraints.Connected),
        )
    }

    /** A validation refusal that names inputs becomes [RegistrationError.Rejected], with the server's text kept as it is. */
    private fun toRegistrationError(error: DataError): RegistrationError =
        if (error is DataError.Api && error.code == RegistrationApiCodes.VALIDATION_ERROR && error.fieldErrors.isNotEmpty()) {
            RegistrationError.Rejected(error.fieldErrors)
        } else {
            RegistrationError.Data(error)
        }
}