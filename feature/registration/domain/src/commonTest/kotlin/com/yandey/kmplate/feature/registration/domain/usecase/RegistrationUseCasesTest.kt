package com.yandey.kmplate.feature.registration.domain.usecase

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.validation.ValidationError
import com.yandey.kmplate.feature.registration.domain.model.NewProfile
import com.yandey.kmplate.feature.registration.domain.model.Profile
import com.yandey.kmplate.feature.registration.domain.model.ProfileInput
import com.yandey.kmplate.feature.registration.domain.model.ProfileStatus
import com.yandey.kmplate.feature.registration.domain.model.RegistrationError
import com.yandey.kmplate.feature.registration.domain.validation.ProfileRuleError
import com.yandey.kmplate.feature.registration.testing.FakeProfileRepository
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class RegistrationUseCasesTest {
    private val repository = FakeProfileRepository(takenUsernames = setOf("astronaut"))
    private val createProfile = CreateProfileUseCase(repository)
    private val valid = NewProfile(username = "ada_lovelace", email = "ada@example.com", age = 36, password = "analytical1")

    @Test
    fun aValidProfile_isSaved_withoutItsPassword_andObserved() = runTest {
        val expected = Profile(username = "ada_lovelace", email = "ada@example.com", age = 36, status = ProfileStatus.Sent)

        createProfile(valid) shouldBe Result.Success(expected)
        ObserveProfileUseCase(repository)().first() shouldBe expected
    }

    @Test
    fun theUseCase_normalizesAgain_soAnUnnormalizedInputIsStillSavedCorrectly() = runTest {
        createProfile(valid.copy(username = " Ada_Lovelace ", email = "ADA@example.com ")) shouldBe
            Result.Success(Profile(username = "ada_lovelace", email = "ada@example.com", age = 36, status = ProfileStatus.Sent))
    }

    @Test
    fun eachRule_isCheckedAgain_andNamesItsInput() = runTest {
        createProfile(valid.copy(username = "ada")) shouldBe
            Result.Failure(RegistrationError.InvalidInput(ProfileInput.USERNAME, ValidationError.TooShort(8)))
        createProfile(valid.copy(email = "ada@")) shouldBe Result.Failure(RegistrationError.InvalidInput(ProfileInput.EMAIL, ValidationError.InvalidEmail))
        createProfile(valid.copy(age = 17)) shouldBe Result.Failure(RegistrationError.InvalidInput(ProfileInput.AGE, ValidationError.TooSmall(18)))
        createProfile(valid.copy(password = "password")) shouldBe
            Result.Failure(RegistrationError.InvalidInput(ProfileInput.PASSWORD, ProfileRuleError.PasswordNeedsDigit))
        createProfile(valid.copy(country = "XX")) shouldBe Result.Failure(RegistrationError.InvalidInput(ProfileInput.COUNTRY, ValidationError.NotAnOption))
        repository.saved.shouldBeEmpty()
    }

    @Test
    fun aChosenCountry_isSaved_andNoneIsFine() = runTest {
        createProfile(valid.copy(country = "JP")) shouldBe Result.Success(Profile("ada_lovelace", "ada@example.com", 36, ProfileStatus.Sent, country = "JP"))
        createProfile(valid.copy(country = null)) shouldBe Result.Success(Profile("ada_lovelace", "ada@example.com", 36, ProfileStatus.Sent))
    }

    @Test
    fun theFirstFailingInput_wins() = runTest {
        createProfile(NewProfile(username = "", email = "", age = 0, password = "")) shouldBe
            Result.Failure(RegistrationError.InvalidInput(ProfileInput.USERNAME, ValidationError.Required))
    }

    @Test
    fun aBackendRefusal_andAFullDisk_reachTheCaller() = runTest {
        createProfile(valid.copy(username = "astronaut")) shouldBe Result.Failure(FakeProfileRepository.usernameTaken())

        repository.saveFailure = RegistrationError.Data(DataError.Local.DISK_FULL)
        createProfile(valid) shouldBe Result.Failure(RegistrationError.Data(DataError.Local.DISK_FULL))
    }

    @Test
    fun theAvailabilityCheck_passesTheNameThrough() = runTest {
        CheckUsernameAvailabilityUseCase(repository)("astronaut") shouldBe Result.Success(false)
        CheckUsernameAvailabilityUseCase(repository)("ada_lovelace") shouldBe Result.Success(true)
    }
}