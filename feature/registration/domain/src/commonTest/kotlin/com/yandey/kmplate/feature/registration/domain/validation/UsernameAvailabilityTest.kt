package com.yandey.kmplate.feature.registration.domain.validation

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.validation.AsyncValidation
import com.yandey.kmplate.feature.registration.domain.model.RegistrationError
import com.yandey.kmplate.feature.registration.domain.usecase.CheckUsernameAvailabilityUseCase
import com.yandey.kmplate.feature.registration.testing.FakeProfileRepository
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class UsernameAvailabilityTest {
    private val repository = FakeProfileRepository(takenUsernames = setOf("astronaut"))
    private val availability = UsernameAvailability(CheckUsernameAvailabilityUseCase(repository))

    @Test
    fun aFreeName_isValid_andATakenOne_isInvalid() = runTest {
        availability.validate("ada_lovelace") shouldBe AsyncValidation.Valid
        availability.validate("astronaut") shouldBe AsyncValidation.Invalid(RegistrationError.UsernameTaken)
        repository.availabilityChecks shouldBe listOf("ada_lovelace", "astronaut")
    }

    @Test
    fun aFailedLookup_isUnavailable_neverInvalid() = runTest {
        repository.availabilityFailure = DataError.Network.NO_INTERNET

        availability.validate("ada_lovelace") shouldBe AsyncValidation.Unavailable(DataError.Network.NO_INTERNET)
    }
}