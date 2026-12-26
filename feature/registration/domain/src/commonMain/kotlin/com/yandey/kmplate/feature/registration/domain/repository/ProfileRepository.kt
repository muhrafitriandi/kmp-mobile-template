package com.yandey.kmplate.feature.registration.domain.repository

import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.feature.registration.domain.model.Profile
import com.yandey.kmplate.feature.registration.domain.model.ProfileStatus
import com.yandey.kmplate.feature.registration.domain.model.RegistrationError
import kotlinx.coroutines.flow.Flow

interface ProfileRepository {
    /** The saved profile, or null before one is created. */
    fun observeProfile(): Flow<Profile?>

    /** Whether [username] (already normalized) is free. */
    suspend fun isUsernameAvailable(username: String): Result<Boolean, DataError>

    /**
     * Uploads [photo] before the profile is saved, and returns the server's name for it. [onProgress] gets the share that was
     * sent, from 0 to 1. Cancel the coroutine to stop it.
     */
    suspend fun sendPhoto(photo: LocalFile, onProgress: (Float) -> Unit): Result<String, DataError>

    /**
     * Sends [profile] to the backend and keeps it, unless the backend refuses it ([RegistrationError.Rejected]: say, its
     * username is taken by now). Offline, it is kept as [ProfileStatus.Pending] and sent once the network is back. Returns
     * the profile as kept, with its status.
     */
    suspend fun save(profile: Profile): Result<Profile, RegistrationError>
}