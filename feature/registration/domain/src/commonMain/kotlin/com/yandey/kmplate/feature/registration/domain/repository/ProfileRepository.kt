package com.yandey.kmplate.feature.registration.domain.repository

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.feature.registration.domain.model.Profile
import com.yandey.kmplate.feature.registration.domain.model.RegistrationError
import kotlinx.coroutines.flow.Flow

interface ProfileRepository {
    /** The saved profile, or null before one is created. */
    fun observeProfile(): Flow<Profile?>

    /** Whether [username] (already normalized) is free. */
    suspend fun isUsernameAvailable(username: String): Result<Boolean, DataError>

    /** Saves [profile], unless the backend refuses it ([RegistrationError.Rejected]: say, its username is taken by now). */
    suspend fun save(profile: Profile): EmptyResult<RegistrationError>
}