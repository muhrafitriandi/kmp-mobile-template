package com.yandey.kmplate.feature.registration.data.repository

import com.yandey.kmplate.core.background.ExistingTaskPolicy
import com.yandey.kmplate.core.background.NoPayload
import com.yandey.kmplate.core.background.TaskConstraints
import com.yandey.kmplate.core.background.TaskContext
import com.yandey.kmplate.core.background.TaskOutcome
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.getOrNull
import com.yandey.kmplate.core.network.connectivity.ConnectivityObserver
import com.yandey.kmplate.core.network.connectivity.ConnectivityStatus
import com.yandey.kmplate.core.testing.background.FakeBackgroundScheduler
import com.yandey.kmplate.core.testing.datastore.FakeKeyValueStore
import com.yandey.kmplate.core.testing.datastore.asFactory
import com.yandey.kmplate.core.testing.platform.FakePickedFiles
import com.yandey.kmplate.core.testing.sync.FakePendingWriteStore
import com.yandey.kmplate.feature.registration.data.background.RegistrationTasks
import com.yandey.kmplate.feature.registration.data.background.SendLeftoverProfilesHandler
import com.yandey.kmplate.feature.registration.data.background.SendPendingProfilesHandler
import com.yandey.kmplate.feature.registration.data.local.PhotoServiceLocalDataSource
import com.yandey.kmplate.feature.registration.data.local.ProfilePreferences
import com.yandey.kmplate.feature.registration.data.local.ProfileServiceLocalDataSource
import com.yandey.kmplate.feature.registration.data.local.ProfileStore
import com.yandey.kmplate.feature.registration.data.local.StoredProfile
import com.yandey.kmplate.feature.registration.data.local.TakenUsernamesLocalDataSource
import com.yandey.kmplate.feature.registration.data.sync.PROFILE_WRITES
import com.yandey.kmplate.feature.registration.data.sync.ProfileWriteSender
import com.yandey.kmplate.feature.registration.domain.model.Profile
import com.yandey.kmplate.feature.registration.domain.model.ProfileStatus
import com.yandey.kmplate.feature.registration.domain.model.RegistrationError
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldBeStrictlyIncreasing
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldEndWith
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class ProfileRepositoryImplTest {
    private val store = FakeKeyValueStore(ProfilePreferences())
    private val profileStore = ProfileStore(store.asFactory())
    private val connectivity = object : ConnectivityObserver {
        override val status = MutableStateFlow(ConnectivityStatus.AVAILABLE)
    }
    private val service = ProfileServiceLocalDataSource(TakenUsernamesLocalDataSource(), connectivity)
    private val pendingWrites = FakePendingWriteStore()
    private val scheduler = FakeBackgroundScheduler()
    private val repository = ProfileRepositoryImpl(profileStore, TakenUsernamesLocalDataSource(), service, PhotoServiceLocalDataSource(connectivity), pendingWrites, scheduler)
    private val sendTask = SendPendingProfilesHandler(pendingWrites, ProfileWriteSender(service, profileStore))
    private val theServersRefusal = RegistrationError.Rejected(
        listOf(DataError.Api.FieldError("username", ProfileServiceLocalDataSource.USERNAME_TAKEN_MESSAGE)),
    )
    private val ada = Profile(username = "ada_lovelace", email = "ada@example.com", age = 36, status = ProfileStatus.Pending)
    private val sentAda = ada.copy(status = ProfileStatus.Sent)

    private suspend fun runSendTask() = sendTask.run(NoPayload, TaskContext(attempt = 1, runId = "test"))

    @Test
    fun noProfile_untilOneIsSaved_andThenItIsStoredWithoutAPassword() = runTest {
        repository.observeProfile().first() shouldBe null

        repository.save(ada) shouldBe Result.Success(sentAda)

        repository.observeProfile().first() shouldBe sentAda
        store.value.value shouldBe ProfilePreferences(StoredProfile(username = "ada_lovelace", email = "ada@example.com", age = 36))
        service.created shouldBe listOf("ada_lovelace")
        pendingWrites.writes.shouldBeEmpty()
    }

    @Test
    fun anErrorWithItsOwnSheet_keepsItsNotice_andNothingIsStored() = runTest {
        repository.save(ada.copy(username = "paused_ada")) shouldBe Result.Failure(RegistrationError.Data(ProfileServiceLocalDataSource.PAUSED))

        repository.observeProfile().first() shouldBe null
        pendingWrites.writes.shouldBeEmpty()
    }

    @Test
    fun aPhoto_isSentWithProgress_andKeptWithTheProfile() = runTest {
        val steps = mutableListOf<Float>()

        val id = repository.sendPhoto(FakePickedFiles.photo()) { steps += it }.getOrNull().shouldNotBeNull()

        id shouldEndWith ".jpeg"
        steps.shouldBeStrictlyIncreasing()
        steps.last() shouldBe 1f
        repository.save(ada.copy(photoId = id))
        repository.observeProfile().first()?.photoId shouldBe id
    }

    @Test
    fun aConnectionLostHalfWay_stopsThePhoto() = runTest {
        val result = repository.sendPhoto(FakePickedFiles.photo()) { if (it >= 0.5f) connectivity.status.value = ConnectivityStatus.UNAVAILABLE }

        result shouldBe Result.Failure(DataError.Network.NO_INTERNET)
    }

    @Test
    fun theChosenCountry_isKeptWithTheProfile() = runTest {
        repository.save(ada.copy(country = "JP"))

        repository.observeProfile().first() shouldBe sentAda.copy(country = "JP")
        store.value.value.profile?.country shouldBe "JP"
    }

    @Test
    fun aListedName_andTheSavedProfilesName_areTaken() = runTest {
        TakenUsernamesLocalDataSource.TAKEN.forEach { repository.isUsernameAvailable(it) shouldBe Result.Success(false) }
        repository.isUsernameAvailable("ada_lovelace") shouldBe Result.Success(true)

        repository.save(ada)

        repository.isUsernameAvailable("ada_lovelace") shouldBe Result.Success(false)
        repository.save(ada.copy(email = "other@example.com")) shouldBe Result.Failure(theServersRefusal)
    }

    @Test
    fun theBackend_refusesWhatTheClientCannotKnow_withOneFieldErrorPerInput_inItsOwnWords() = runTest {
        val result = repository.save(ada.copy(username = "site_admin", email = "ada@mailinator.com"))

        result shouldBe Result.Failure(
            RegistrationError.Rejected(
                listOf(
                    DataError.Api.FieldError("username", ProfileServiceLocalDataSource.USERNAME_RESERVED_MESSAGE),
                    DataError.Api.FieldError("email", ProfileServiceLocalDataSource.DISPOSABLE_EMAIL_MESSAGE),
                ),
            ),
        )
        repository.save(ada.copy(username = "astronaut")) shouldBe Result.Failure(theServersRefusal)
        repository.observeProfile().first() shouldBe null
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

    @Test
    fun offline_theProfileIsKeptAsPending_andQueuedWithTheKeyOfTheAttempt_andItsSendIsScheduled() = runTest {
        connectivity.status.value = ConnectivityStatus.UNAVAILABLE

        repository.save(ada) shouldBe Result.Success(ada)

        repository.observeProfile().first() shouldBe ada
        service.created.shouldBeEmpty()
        val write = pendingWrites.writes.single()
        write.kind shouldBe PROFILE_WRITES
        write.payload shouldBe """{"username":"ada_lovelace","email":"ada@example.com","age":36}"""
        val task = scheduler.enqueued.single()
        task.definition shouldBe RegistrationTasks.SendPendingProfiles
        task.constraints shouldBe TaskConstraints.Connected
        task.policy shouldBe ExistingTaskPolicy.Replace
    }

    @Test
    fun backOnline_theSendTaskSendsItOnce_andTheKeptProfileBecomesSent() = runTest {
        connectivity.status.value = ConnectivityStatus.UNAVAILABLE
        repository.save(ada)
        connectivity.status.value = ConnectivityStatus.AVAILABLE

        runSendTask() shouldBe TaskOutcome.Success
        runSendTask() shouldBe TaskOutcome.Success

        service.created shouldBe listOf("ada_lovelace")
        repository.observeProfile().first() shouldBe sentAda
        pendingWrites.writes.shouldBeEmpty()
    }

    @Test
    fun stillOffline_theSendIsRetried_andTheWriteStaysQueued() = runTest {
        connectivity.status.value = ConnectivityStatus.UNAVAILABLE
        repository.save(ada)

        runSendTask().shouldBeInstanceOf<TaskOutcome.Retry>()

        pendingWrites.writes.single().attempts shouldBe 1
        repository.observeProfile().first() shouldBe ada
    }

    @Test
    fun aProfileThatOutlivedEveryRetry_isSentByThePeriodicTask() = runTest {
        connectivity.status.value = ConnectivityStatus.UNAVAILABLE
        repository.save(ada)
        connectivity.status.value = ConnectivityStatus.AVAILABLE
        val leftovers = SendLeftoverProfilesHandler(pendingWrites, ProfileWriteSender(service, profileStore))

        repeat(2) { leftovers.run(NoPayload, TaskContext(attempt = 1, runId = "test")) shouldBe TaskOutcome.Success }

        service.created shouldBe listOf("ada_lovelace")
        repository.observeProfile().first() shouldBe sentAda
    }

    @Test
    fun aRequestThatArrivedBeforeItsAnswerWasLost_isNotSavedTwice() = runTest {
        connectivity.status.value = ConnectivityStatus.UNAVAILABLE
        repository.save(ada)
        connectivity.status.value = ConnectivityStatus.AVAILABLE
        // The first attempt reached the server after all; only its answer never came back.
        service.create(ada.username, ada.email, registered = null, requestKey = pendingWrites.writes.single().requestKey) shouldBe Result.Success(Unit)

        runSendTask() shouldBe TaskOutcome.Success

        service.created shouldBe listOf("ada_lovelace")
        repository.observeProfile().first() shouldBe sentAda
    }

    @Test
    fun aQueuedProfileTheServerRefusesOnceSent_isRejected_andLeavesTheQueue() = runTest {
        connectivity.status.value = ConnectivityStatus.UNAVAILABLE
        repository.save(ada)
        connectivity.status.value = ConnectivityStatus.AVAILABLE
        // Someone else registered the name in the meantime.
        service.create(ada.username, "someone@example.com", registered = null, requestKey = "someone-else")

        runSendTask() shouldBe TaskOutcome.Success

        repository.observeProfile().first() shouldBe ada.copy(status = ProfileStatus.Rejected)
        pendingWrites.writes.shouldBeEmpty()
    }
}