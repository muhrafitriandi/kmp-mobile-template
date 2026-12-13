package com.yandey.kmplate.feature.registration.domain.usecase

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.feature.registration.domain.repository.ProfileRepository
import org.koin.core.annotation.Factory

@Factory
class CheckUsernameAvailabilityUseCase(private val repository: ProfileRepository) {
    suspend operator fun invoke(username: String): Result<Boolean, DataError> = repository.isUsernameAvailable(username)
}