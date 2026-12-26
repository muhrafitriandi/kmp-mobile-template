package com.yandey.kmplate.feature.registration.testing

import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.feature.registration.domain.model.Profile
import com.yandey.kmplate.feature.registration.domain.model.ProfileStatus
import com.yandey.kmplate.feature.registration.domain.model.RegistrationError
import com.yandey.kmplate.feature.registration.domain.repository.ProfileRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * An in-memory [ProfileRepository]: [takenUsernames] are unavailable, and saving one is refused the way the backend does
 * ([usernameTaken]). Saving keeps the profile as sent, or as pending while [offline]. Failures are set per call, every call
 * is recorded.
 */
class FakeProfileRepository(var takenUsernames: Set<String> = setOf("astronaut")) : ProfileRepository {
    val profile = MutableStateFlow<Profile?>(null)
    val availabilityChecks = mutableListOf<String>()
    val saved = mutableListOf<Profile>()

    /** When set, the availability check fails with it. */
    var availabilityFailure: DataError? = null

    /** When set, saving fails with it. */
    var saveFailure: RegistrationError? = null

    /** When true, saving keeps the profile as pending, the way the repository does when the backend can't be reached. */
    var offline: Boolean = false

    /** When set, saving waits until the test completes it: the submitting state can be asserted. */
    var saveGate: CompletableDeferred<Unit>? = null

    /** What sending a photo returns. */
    var photoResult: Result<String, DataError> = Result.Success("photo-1")

    /** When set, a photo stays at half way until the test completes it. */
    var photoGate: CompletableDeferred<Unit>? = null
    val sentPhotos = mutableListOf<LocalFile>()

    override fun observeProfile(): Flow<Profile?> = profile

    override suspend fun isUsernameAvailable(username: String): Result<Boolean, DataError> {
        availabilityChecks += username
        availabilityFailure?.let { return Result.Failure(it) }
        return Result.Success(username !in takenUsernames)
    }

    override suspend fun sendPhoto(photo: LocalFile, onProgress: (Float) -> Unit): Result<String, DataError> {
        sentPhotos += photo
        onProgress(HALF_WAY)
        photoGate?.await()
        return photoResult
    }

    override suspend fun save(profile: Profile): Result<Profile, RegistrationError> {
        saveGate?.await()
        val failure = saveFailure ?: usernameTaken().takeIf { profile.username in takenUsernames }
        if (failure != null) return Result.Failure(failure)
        val kept = profile.copy(status = if (offline) ProfileStatus.Pending else ProfileStatus.Sent)
        saved += kept
        this.profile.value = kept
        return Result.Success(kept)
    }

    companion object {
        /** The progress a photo waiting for [photoGate] shows. */
        const val HALF_WAY: Float = 0.5f

        /** The backend's text for a username taken by the time of saving. */
        const val USERNAME_TAKEN_MESSAGE: String = "Someone took this username a moment ago. Pick another one."

        /** What saving a taken username returns: the backend's refusal, naming its `username` field. */
        fun usernameTaken(): RegistrationError.Rejected = RegistrationError.Rejected(listOf(DataError.Api.FieldError("username", USERNAME_TAKEN_MESSAGE)))
    }
}