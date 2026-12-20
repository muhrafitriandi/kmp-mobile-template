package com.yandey.kmplate.core.datastore

import com.yandey.kmplate.core.common.coroutines.ApplicationScope
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.storage.AppDirectories
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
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

/** The factory's stores on real files in a real directory (device and simulator only: `*IntegrationTest`). */
class KeyValueStoreIntegrationTest {
    private val directory: Path = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "kv_test_${Random.nextLong()}"
    private val file: Path = directory / FILE_NAME

    @BeforeTest
    fun createDirectory() = FileSystem.SYSTEM.createDirectories(directory)

    @AfterTest
    fun deleteDirectory() = FileSystem.SYSTEM.deleteRecursively(directory, mustExist = false)

    private fun TestScope.factory() =
        DataStoreKeyValueStoreFactory(AppDirectories(directory.toString()), TestAppDispatchers(StandardTestDispatcher(testScheduler)), ApplicationScope(backgroundScope))

    @Test
    fun anUpdate_isObserved_andWrittenToTheNamedFileInTheAppDirectory() = runTest {
        val store = factory().create(FILE_NAME, TestSettingsSerializer)

        store.update { it.copy(themeMode = "DARK") } shouldBe Result.Success(Unit)

        store.data.first { it.themeMode == "DARK" }
        FileSystem.SYSTEM.read(file) { readUtf8() } shouldContain "\"DARK\""
    }

    @Test
    fun aStoredFile_isTheFirstValue_neverTheDefault() = runTest {
        FileSystem.SYSTEM.write(file) { writeUtf8("""{"themeMode":"LIGHT","launchCount":3}""") }

        val store = factory().create(FILE_NAME, TestSettingsSerializer)

        store.current() shouldBe TestSettings(themeMode = "LIGHT", launchCount = 3)
        store.data.first() shouldBe TestSettings(themeMode = "LIGHT", launchCount = 3)
    }

    @Test
    fun aPreloadedStore_holdsTheStoredValue_onceItsPreloadIsDone() = runTest {
        FileSystem.SYSTEM.write(file) { writeUtf8("""{"themeMode":"DARK","launchCount":7}""") }
        val store = factory().createPreloaded(FILE_NAME, TestSettingsSerializer)

        store.name shouldBe FILE_NAME
        store.await()

        store.value.value shouldBe TestSettings(themeMode = "DARK", launchCount = 7)
        store.data.first() shouldBe TestSettings(themeMode = "DARK", launchCount = 7)
    }

    @Test
    fun aMissingFile_andACorruptOne_readAsTheDefault_andReleaseThePreload() = runTest {
        factory().create(FILE_NAME, TestSettingsSerializer).current() shouldBe TestSettings()

        FileSystem.SYSTEM.write(directory / OTHER_FILE) { writeUtf8("{ corrupt") }
        val corrupt = factory().createPreloaded(OTHER_FILE, TestSettingsSerializer)
        corrupt.await()
        corrupt.value.value shouldBe TestSettings()
    }

    @Test
    fun aCorruptFile_readsAsTheDefault_andTheNextUpdateRewritesIt() = runTest {
        FileSystem.SYSTEM.write(file) { writeUtf8("{ corrupt") }
        val store = factory().create(FILE_NAME, TestSettingsSerializer)

        store.update { it.copy(launchCount = it.launchCount + 1) } shouldBe Result.Success(Unit)

        store.data.first { it.launchCount == 1 } shouldBe TestSettings(launchCount = 1)
    }

    @Test
    fun concurrentUpdates_areAppliedOneAfterAnother_noneIsLost() = runTest {
        val store = factory().create(FILE_NAME, TestSettingsSerializer)
        val updates = 50

        (1..updates).map { async { store.update { it.copy(launchCount = it.launchCount + 1) } } }.awaitAll()

        store.data.first { it.launchCount == updates }
    }

    private companion object {
        const val FILE_NAME = "test_settings.json"
        const val OTHER_FILE = "test_other.json"
    }
}