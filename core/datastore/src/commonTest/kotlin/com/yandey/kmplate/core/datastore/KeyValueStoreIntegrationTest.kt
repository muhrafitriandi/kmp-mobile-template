package com.yandey.kmplate.core.datastore

import com.yandey.kmplate.core.common.coroutines.ApplicationScope
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.storage.AppDirectories
import com.yandey.kmplate.core.testing.security.FakeDataCipher
import com.yandey.kmplate.core.testing.time.TestClock
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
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

    private val cipher = FakeDataCipher()

    private fun TestScope.factory(scope: CoroutineScope = backgroundScope) = DataStoreKeyValueStoreFactory(
        AppDirectories(files = directory.toString(), cache = directory.toString()),
        TestAppDispatchers(StandardTestDispatcher(testScheduler)),
        ApplicationScope(scope),
        cipher,
        TestClock(),
    )

    @Test
    fun anUpdate_isObserved_andWrittenToTheNamedFileInTheAppDirectory() = runTest {
        val store = factory().createPersistent(FILE_NAME, TestSettingsSerializer)

        store.update { it.copy(themeMode = "DARK") } shouldBe Result.Success(Unit)

        store.data.first { it.themeMode == "DARK" }
        FileSystem.SYSTEM.read(file) { readUtf8() } shouldContain "\"DARK\""
    }

    @Test
    fun clearing_putsOpenStoresBackToTheirDefault_andDeletesTheOthers() = runTest {
        val unopened = listOf("other_store.json", "crashed_write.json.tmp").map { directory / it }
        val noStore = directory / "app.db"
        (unopened + noStore).forEach { path -> FileSystem.SYSTEM.write(path) { writeUtf8("ada") } }
        val factory = factory()
        val store = factory.createPersistent(FILE_NAME, TestSettingsSerializer)
        val preloaded = factory.createPreloaded("preloaded.json", TestSettingsSerializer)
        listOf(store, preloaded).forEach { opened -> opened.update { it.copy(themeMode = "DARK") } }

        factory.clear() shouldBe Result.Success(Unit)

        store.current() shouldBe TestSettings()
        preloaded.data.first { it == TestSettings() }
        FileSystem.SYSTEM.read(file) { readUtf8() } shouldNotContain "DARK"
        unopened.filter { FileSystem.SYSTEM.exists(it) } shouldBe emptyList()
        FileSystem.SYSTEM.exists(noStore) shouldBe true
    }

    @Test
    fun aStoredFile_isTheFirstValue_neverTheDefault() = runTest {
        FileSystem.SYSTEM.write(file) { writeUtf8("""{"themeMode":"LIGHT","launchCount":3}""") }

        val store = factory().createPersistent(FILE_NAME, TestSettingsSerializer)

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
        factory().createPersistent(FILE_NAME, TestSettingsSerializer).current() shouldBe TestSettings()

        FileSystem.SYSTEM.write(directory / OTHER_FILE) { writeUtf8("{ corrupt") }
        val corrupt = factory().createPreloaded(OTHER_FILE, TestSettingsSerializer)
        corrupt.await()
        corrupt.value.value shouldBe TestSettings()
    }

    @Test
    fun aCorruptFile_readsAsTheDefault_andTheNextUpdateRewritesIt() = runTest {
        FileSystem.SYSTEM.write(file) { writeUtf8("{ corrupt") }
        val store = factory().createPersistent(FILE_NAME, TestSettingsSerializer)

        store.update { it.copy(launchCount = it.launchCount + 1) } shouldBe Result.Success(Unit)

        store.data.first { it.launchCount == 1 } shouldBe TestSettings(launchCount = 1)
    }

    @Test
    fun concurrentUpdates_areAppliedOneAfterAnother_noneIsLost() = runTest {
        val store = factory().createPersistent(FILE_NAME, TestSettingsSerializer)
        val updates = 50

        (1..updates).map { async { store.update { it.copy(launchCount = it.launchCount + 1) } } }.awaitAll()

        store.data.first { it.launchCount == updates }
    }

    @Test
    fun aPlainFile_isEncryptedWhenItsStoreIsFirstOpened_andKeepsItsValue() = runTest {
        FileSystem.SYSTEM.write(file) { writeUtf8(PLAIN) }

        factory().createPersistent(FILE_NAME, TestSettingsSerializer, encrypted = true).current() shouldBe TestSettings(themeMode = "DARK", launchCount = 3)

        FileSystem.SYSTEM.read(file) { readUtf8() } shouldNotContain "DARK"
        FileSystem.SYSTEM.list(directory) shouldBe listOf(file)
    }

    @Test
    fun withoutAKey_aPlainFileIsStillRead_andLeftForTheNextStart() = runTest {
        FileSystem.SYSTEM.write(file) { writeUtf8(PLAIN) }
        cipher.failure = DataError.Local.UNKNOWN

        factory().createPersistent(FILE_NAME, TestSettingsSerializer, encrypted = true).current() shouldBe TestSettings(themeMode = "DARK", launchCount = 3)

        FileSystem.SYSTEM.read(file) { readUtf8() } shouldBe PLAIN
    }

    @Test
    fun withoutAKey_anUpdateFails_andTheEncryptedFileIsNotReset() = runTest {
        val firstRun = CoroutineScope(coroutineContext + Job())
        factory(firstRun).createPersistent(FILE_NAME, TestSettingsSerializer, encrypted = true).update { it.copy(launchCount = 5) } shouldBe Result.Success(Unit)
        firstRun.coroutineContext.job.cancelAndJoin()
        val store = factory().createPersistent(FILE_NAME, TestSettingsSerializer, encrypted = true)

        cipher.failure = DataError.Local.UNKNOWN
        store.current() shouldBe TestSettings()
        store.update { it.copy(launchCount = 1) } shouldBe Result.Failure(DataError.Local.UNKNOWN)

        cipher.failure = null
        store.current() shouldBe TestSettings(launchCount = 5)
    }

    private companion object {
        const val FILE_NAME = "test_settings.json"
        const val OTHER_FILE = "test_other.json"
        const val PLAIN = """{"themeMode":"DARK","launchCount":3}"""
    }
}