package com.yandey.kmplate.feature.registration.data.repository

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.testing.datastore.FakeKeyValueStore
import com.yandey.kmplate.feature.registration.data.local.ProfilePreferences
import com.yandey.kmplate.feature.registration.data.local.StoredProfile
import com.yandey.kmplate.feature.registration.data.local.TakenUsernamesLocalDataSource
import com.yandey.kmplate.feature.registration.domain.model.Profile
import com.yandey.kmplate.feature.registration.domain.model.RegistrationError
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class ProfileRepositoryImplTest {
    private val store = FakeKeyValueStore(ProfilePreferences())
    private val repository = ProfileRepositoryImpl(store, TakenUsernamesLocalDataSource())
    private val ada = Profile(username = "ada_lovelace", email = "ada@example.com", age = 36)

    @Test
    fun noProfile_untilOneIsSaved_andThenItIsStoredWithoutAPassword() = runTest {
        repository.observeProfile().first() shouldBe null

        repository.save(ada) shouldBe Result.Success(Unit)

        repository.observeProfile().first() shouldBe ada
        store.data.value shouldBe ProfilePreferences(StoredProfile(username = "ada_lovelace", email = "ada@example.com", age = 36))
    }

    @Test
    fun aListedName_andTheSavedProfilesName_areTaken() = runTest {
        TakenUsernamesLocalDataSource.TAKEN.forEach { repository.isUsernameAvailable(it) shouldBe Result.Success(false) }
        repository.isUsernameAvailable("ada_lovelace") shouldBe Result.Success(true)

        repository.save(ada)

        repository.isUsernameAvailable("ada_lovelace") shouldBe Result.Success(false)
        repository.save(ada.copy(email = "other@example.com")) shouldBe Result.Failure(RegistrationError.UsernameTaken)
    }

    @Test
    fun theLookup_takesItsDelay_soTheCheckingStateIsVisible() = runTest {
        repository.isUsernameAvailable("ada_lovelace")

        currentTime shouldBe TakenUsernamesLocalDataSource.LOOKUP_DELAY.inWholeMilliseconds
    }

    @Test
    fun aFullDisk_isARegistrationError_andNothingIsSaved() = runTest {
        store.failure = DataError.Local.DISK_FULL

        repository.save(ada) shouldBe Result.Failure(RegistrationError.Data(DataError.Local.DISK_FULL))
        repository.observeProfile().first() shouldBe null
    }
}