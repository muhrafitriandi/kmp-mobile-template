package com.yandey.kmplate.feature.settings.data.repository

import com.yandey.kmplate.core.common.coroutines.ApplicationScope
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.storage.AppDirectories
import com.yandey.kmplate.core.datastore.DataStoreKeyValueStoreFactory
import com.yandey.kmplate.core.testing.coroutines.TestAppDispatchers
import com.yandey.kmplate.core.testing.security.FakeDataCipher
import com.yandey.kmplate.core.testing.time.TestClock
import com.yandey.kmplate.feature.settings.data.local.AppSettingsStore
import com.yandey.kmplate.feature.settings.data.local.SettingsFiles
import com.yandey.kmplate.feature.settings.domain.model.AppSettings
import com.yandey.kmplate.feature.settings.domain.model.ThemePreference
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/** The repository on the real store and a real file, built the way Koin builds it (device and simulator only: `*IntegrationTest`). */
class SettingsRepositoryIntegrationTest {
    private val directory: Path = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "settings_test_${Random.nextLong()}"
    private val file: Path = directory / SettingsFiles.APP_SETTINGS

    @BeforeTest
    fun createDirectory() = FileSystem.SYSTEM.createDirectories(directory)

    @AfterTest
    fun deleteDirectory() = FileSystem.SYSTEM.deleteRecursively(directory, mustExist = false)

    private fun TestScope.repository() = SettingsRepositoryImpl(
        AppSettingsStore(
            DataStoreKeyValueStoreFactory(
                AppDirectories(files = directory.toString(), cache = directory.toString()),
                TestAppDispatchers(StandardTestDispatcher(testScheduler)),
                ApplicationScope(backgroundScope),
                FakeDataCipher(),
                TestClock(),
            ),
        ),
    )

    @Test
    fun aChange_isObserved_andWrittenToTheSettingsFile() = runTest {
        val repository = repository()

        repository.setThemePreference(ThemePreference.DARK) shouldBe Result.Success(Unit)

        repository.observeSettings().first { it.themePreference == ThemePreference.DARK }
        FileSystem.SYSTEM.read(file) { readUtf8() } shouldContain "\"DARK\""
    }

    @Test
    fun aFileFromANewerOrOlderVersion_readsWhatItCan() = runTest {
        FileSystem.SYSTEM.write(file) { writeUtf8("""{"themePreference":"SEPIA","dynamicColor":false,"fontScale":1.2}""") }

        repository().observeSettings().first { !it.dynamicColor } shouldBe AppSettings(themePreference = ThemePreference.SYSTEM, dynamicColor = false)
    }
}