package com.yandey.kmplate.feature.registration.data.repository

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.flatMap
import com.yandey.kmplate.core.common.result.map
import com.yandey.kmplate.core.common.result.mapError
import com.yandey.kmplate.core.datastore.KeyValueStore
import com.yandey.kmplate.feature.registration.data.local.ProfileFiles
import com.yandey.kmplate.feature.registration.data.local.ProfilePreferences
import com.yandey.kmplate.feature.registration.data.local.ProfileServiceLocalDataSource
import com.yandey.kmplate.feature.registration.data.local.TakenUsernamesLocalDataSource
import com.yandey.kmplate.feature.registration.data.mapper.toDomain
import com.yandey.kmplate.feature.registration.data.mapper.toStored
import com.yandey.kmplate.feature.registration.data.remote.RegistrationApiCodes
import com.yandey.kmplate.feature.registration.domain.model.Profile
import com.yandey.kmplate.feature.registration.domain.model.RegistrationError
import com.yandey.kmplate.feature.registration.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Named

/**
 * The profile in its `KeyValueStore`; usernames are taken when they are on the local list or the saved profile's. Saving asks
 * the stand-in backend first and turns its validation refusal into [RegistrationError.Rejected].
 */
@Factory
internal class ProfileRepositoryImpl(
    @Named(ProfileFiles.PROFILE) private val store: KeyValueStore<ProfilePreferences>,
    private val takenUsernames: TakenUsernamesLocalDataSource,
    private val service: ProfileServiceLocalDataSource,
) : ProfileRepository {
    override fun observeProfile(): Flow<Profile?> = store.data.map { it.profile?.toDomain() }.distinctUntilChanged()

    override suspend fun isUsernameAvailable(username: String): Result<Boolean, DataError> =
        takenUsernames.isTaken(username).map { taken -> !taken && store.data.value.profile?.username != username }

    override suspend fun save(profile: Profile): EmptyResult<RegistrationError> =
        service.create(profile.username, profile.email, registered = store.data.value.profile?.username).mapError(::toRegistrationError).flatMap {
            store.update { it.copy(profile = profile.toStored()) }.mapError { RegistrationError.Data(it) }
        }

    /** A validation refusal that names inputs becomes [RegistrationError.Rejected], with the server's text kept as it is. */
    private fun toRegistrationError(error: DataError): RegistrationError =
        if (error is DataError.Api && error.code == RegistrationApiCodes.VALIDATION_ERROR && error.fieldErrors.isNotEmpty()) {
            RegistrationError.Rejected(error.fieldErrors)
        } else {
            RegistrationError.Data(error)
        }
}