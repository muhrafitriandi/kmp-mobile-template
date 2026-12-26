package com.yandey.kmplate.feature.registration.domain.usecase

import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.feature.registration.domain.repository.ProfileRepository
import org.koin.core.annotation.Factory

/** Uploads the photo as soon as it is picked, so saving the profile only names it (`NewProfile.photoId`). */
@Factory
class SendProfilePhotoUseCase(private val repository: ProfileRepository) {
    suspend operator fun invoke(photo: LocalFile, onProgress: (Float) -> Unit): Result<String, DataError> = repository.sendPhoto(photo, onProgress)
}