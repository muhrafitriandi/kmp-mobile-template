package com.yandey.kmplate.feature.settings.data.local

import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.datastore.DataStoreFiles
import com.yandey.kmplate.core.datastore.createDataStore
import com.yandey.kmplate.core.testing.coroutines.TestAppDispatchers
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
import kotlin.test.Test

/** The real store on a real file (device and simulator only: `*IntegrationTest`). */
class AppSettingsStoreIntegrationTest {
    private val file: Path = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "settings_test_${Random.nextLong()}${DataStoreFiles.EXTENSION}"

    @AfterTest
    fun deleteFile() = FileSystem.SYSTEM.delete(file, mustExist = false)

    private fun TestScope.store(): AppSettingsStore = AppSettingsStoreImpl(
        dataStore = createDataStore(AppSettingsSerializer, TestAppDispatchers(StandardTestDispatcher(testScheduler))) { file.toString() },
        appScope = backgroundScope,
    )

    @Test
    fun anUpdate_isObserved_andWrittenToTheFile() = runTest {
        val store = store()

        store.update { it.copy(themePreference = ThemePreference.DARK) } shouldBe Result.Success(Unit)

        store.settings.first { it.themePreference == ThemePreference.DARK }
        FileSystem.SYSTEM.read(file) { readUtf8() } shouldContain "\"DARK\""
    }

    @Test
    fun aFileFromANewerOrOlderVersion_readsWhatItCan() = runTest {
        FileSystem.SYSTEM.write(file) { writeUtf8("""{"themePreference":"SEPIA","dynamicColor":false,"fontScale":1.2}""") }

        store().settings.first { !it.dynamicColor } shouldBe AppSettings(themePreference = ThemePreference.SYSTEM, dynamicColor = false)
    }
}