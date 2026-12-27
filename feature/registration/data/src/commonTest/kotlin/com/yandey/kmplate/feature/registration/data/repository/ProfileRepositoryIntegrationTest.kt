package com.yandey.kmplate.feature.registration.data.repository

import com.yandey.kmplate.core.common.coroutines.ApplicationScope
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.storage.AppDirectories
import com.yandey.kmplate.core.datastore.DataStoreKeyValueStoreFactory
import com.yandey.kmplate.core.network.connectivity.ConnectivityObserver
import com.yandey.kmplate.core.network.connectivity.ConnectivityStatus
import com.yandey.kmplate.core.testing.background.FakeBackgroundScheduler
import com.yandey.kmplate.core.testing.coroutines.TestAppDispatchers
import com.yandey.kmplate.core.testing.security.FakeDataCipher
import com.yandey.kmplate.core.testing.sync.FakePendingWriteStore
import com.yandey.kmplate.core.testing.time.TestClock
import com.yandey.kmplate.feature.registration.data.local.PhotoServiceLocalDataSource
import com.yandey.kmplate.feature.registration.data.local.ProfileFiles
import com.yandey.kmplate.feature.registration.data.local.ProfileServiceLocalDataSource
import com.yandey.kmplate.feature.registration.data.local.ProfileStore
import com.yandey.kmplate.feature.registration.data.local.TakenUsernamesLocalDataSource
import com.yandey.kmplate.feature.registration.domain.model.Profile
import com.yandey.kmplate.feature.registration.domain.model.ProfileStatus
import com.yandey.kmplate.feature.registration.domain.model.RegistrationError
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/**
 * The repository on the real store and a real file, built the way Koin builds it (device and simulator only:
 * `*IntegrationTest`). The profile file isn't preloaded, so a read right after launch must wait for the file.
 */
class ProfileRepositoryIntegrationTest {
    private val directory: Path = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "profile_test_${Random.nextLong()}"

    @BeforeTest
    fun createDirectory() = FileSystem.SYSTEM.createDirectories(directory)

    @AfterTest
    fun deleteDirectory() = FileSystem.SYSTEM.deleteRecursively(directory, mustExist = false)

    private fun TestScope.repository() = TakenUsernamesLocalDataSource().let { taken ->
        ProfileRepositoryImpl(
            ProfileStore(
                DataStoreKeyValueStoreFactory(
                    AppDirectories(files = directory.toString(), cache = directory.toString()),
                    TestAppDispatchers(StandardTestDispatcher(testScheduler)),
                    ApplicationScope(backgroundScope),
                    FakeDataCipher(),
                    TestClock(),
                ),
            ),
            taken,
            ProfileServiceLocalDataSource(taken, AlwaysOnline),
            PhotoServiceLocalDataSource(AlwaysOnline),
            FakePendingWriteStore(),
            FakeBackgroundScheduler(),
        )
    }

    @Test
    fun theSavedProfilesName_isTaken_fromTheFirstSaveAfterALaunch() = runTest {
        // A profile saved in an earlier run of the app.
        FileSystem.SYSTEM.write(directory / ProfileFiles.PROFILE) {
            writeUtf8("""{"profile":{"username":"ada_lovelace","email":"ada@example.com","age":36}}""")
        }

        // Before KMP-4201 the save read the store's default ("no profile") before the file was read: the backend saw no
        // registered name, accepted ada_lovelace again, and the new profile replaced the saved one.
        repository().save(Profile(username = "ada_lovelace", email = "other@example.com", age = 40, status = ProfileStatus.Pending)) shouldBe Result.Failure(
            RegistrationError.Rejected(listOf(DataError.Api.FieldError("username", ProfileServiceLocalDataSource.USERNAME_TAKEN_MESSAGE))),
        )
    }

    private object AlwaysOnline : ConnectivityObserver {
        override val status = MutableStateFlow(ConnectivityStatus.AVAILABLE)
    }
}