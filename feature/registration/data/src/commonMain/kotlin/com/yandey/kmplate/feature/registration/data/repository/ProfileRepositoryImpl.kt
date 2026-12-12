package com.yandey.kmplate.feature.registration.data.repository

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.flatMap
import com.yandey.kmplate.core.common.result.map
import com.yandey.kmplate.core.common.result.mapError
import com.yandey.kmplate.core.datastore.KeyValueStore
import com.yandey.kmplate.feature.registration.data.local.ProfilePreferences
import com.yandey.kmplate.feature.registration.data.local.TakenUsernamesLocalDataSource
import com.yandey.kmplate.feature.registration.data.mapper.toDomain
import com.yandey.kmplate.feature.registration.data.mapper.toStored
import com.yandey.kmplate.feature.registration.domain.model.Profile
import com.yandey.kmplate.feature.registration.domain.model.RegistrationError
import com.yandey.kmplate.feature.registration.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Factory

/** The profile in its `KeyValueStore`; usernames are taken when they are on the local list or the saved profile's. */
@Factory
internal class ProfileRepositoryImpl(
    private val store: KeyValueStore<ProfilePreferences>,
    private val takenUsernames: TakenUsernamesLocalDataSource,
) : ProfileRepository {
    override fun observeProfile(): Flow<Profile?> = store.data.map { it.profile?.toDomain() }.distinctUntilChanged()

    override suspend fun isUsernameAvailable(username: String): Result<Boolean, DataError> =
        takenUsernames.isTaken(username).map { taken -> !taken && store.data.value.profile?.username != username }

    override suspend fun save(profile: Profile): EmptyResult<RegistrationError> =
        isUsernameAvailable(profile.username).mapError { RegistrationError.Data(it) }.flatMap { available ->
            if (!available) {
                Result.Failure(RegistrationError.UsernameTaken)
            } else {
                store.update { it.copy(profile = profile.toStored()) }.mapError { RegistrationError.Data(it) }
            }
        }
}