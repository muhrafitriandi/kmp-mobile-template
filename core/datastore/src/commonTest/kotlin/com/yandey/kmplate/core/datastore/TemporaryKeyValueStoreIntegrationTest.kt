package com.yandey.kmplate.core.datastore

import com.yandey.kmplate.core.common.coroutines.ApplicationScope
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.storage.AppDirectories
import com.yandey.kmplate.core.testing.coroutines.TestAppDispatchers
import com.yandey.kmplate.core.testing.security.FakeDataCipher
import com.yandey.kmplate.core.testing.time.TestClock
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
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
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds

/** What temporary stores leave on the disk, across starts of the app (device and simulator only: `*IntegrationTest`). */
class TemporaryKeyValueStoreIntegrationTest {
    private val directory: Path = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "temporary_test_${Random.nextLong()}"
    private val folder = directory / DataStoreFiles.TEMPORARY_FOLDER
    private val clock = TestClock()

    @BeforeTest
    fun createDirectory() = FileSystem.SYSTEM.createDirectories(directory)

    @AfterTest
    fun deleteDirectory() = FileSystem.SYSTEM.deleteRecursively(directory, mustExist = false)

    private fun files() = FileSystem.SYSTEM.listOrNull(folder).orEmpty().map { it.name }

    private fun KeyValueStoreFactory.draft(name: String, encrypted: Boolean = false) =
        createTemporary(name, TestSettingsSerializer, expiresAfter = 1.days, atMost = 7.days, encrypted = encrypted)

    /** One start of the app: everything it opened is closed at the end. */
    private suspend fun TestScope.appRun(block: suspend (DataStoreKeyValueStoreFactory) -> Unit) {
        val scope = CoroutineScope(coroutineContext + Job(coroutineContext.job))
        val directories = AppDirectories(files = directory.toString(), cache = directory.toString())
        try {
            block(DataStoreKeyValueStoreFactory(directories, TestAppDispatchers(StandardTestDispatcher(testScheduler)), ApplicationScope(scope), FakeDataCipher(), clock))
        } finally {
            scope.coroutineContext.job.cancelAndJoin()
        }
    }

    @Test
    fun aDraft_isStillThereAfterARestart_untilItIsOver() = runTest {
        appRun { it.draft("a.json").update { draft -> draft.copy(launchCount = 1) } shouldBe Result.Success(Unit) }

        clock.advanceBy(1.days - 1.milliseconds)
        appRun { it.draft("a.json").current().launchCount shouldBe 1 }

        clock.advanceBy(1.milliseconds)
        appRun { it.draft("a.json").current() shouldBe TestSettings() }
        FileSystem.SYSTEM.read(folder / "a.json") { readUtf8() } shouldBe ""
    }

    @Test
    fun atTheStart_whatIsOverIsDeleted_andNothingElse() = runTest {
        appRun { factory ->
            listOf(factory.draft("old.json"), factory.draft("old_secret.json", encrypted = true)).forEach { draft -> draft.update { it.copy(launchCount = 1) } }
        }
        clock.advanceBy(12.hours)
        appRun { it.draft("young.json").update { draft -> draft.copy(launchCount = 2) } }
        listOf("crashed.json.tmp", "empty.json", "unknown.json").forEach { name -> FileSystem.SYSTEM.write(folder / name) { writeUtf8(if (name == "empty.json") "" else "ada") } }
        clock.advanceBy(12.hours)

        appRun { factory ->
            factory.deleteExpired()

            files() shouldContainExactlyInAnyOrder listOf("young.json")
            factory.draft("young.json").current().launchCount shouldBe 2
        }
    }

    @Test
    fun aStoreThatIsOpen_isLeftToItself() = runTest {
        appRun { factory ->
            val draft = factory.draft("a.json")
            draft.update { it.copy(launchCount = 1) }
            clock.advanceBy(1.days)

            factory.deleteExpired()
            draft.update { it.copy(launchCount = it.launchCount + 5) }

            draft.current().launchCount shouldBe 5
            files() shouldContainExactlyInAnyOrder listOf("a.json")
        }
    }

    @Test
    fun removingTheUsersData_emptiesOpenDrafts_andDeletesTheOthers() = runTest {
        appRun { it.draft("closed.json").update { draft -> draft.copy(themeMode = "ada") } }

        appRun { factory ->
            val open = factory.draft("open.json")
            open.update { it.copy(themeMode = "ada") }

            factory.clear() shouldBe Result.Success(Unit)

            open.current() shouldBe TestSettings()
            files().filterNot { it == "open.json" }.shouldBeEmpty()
            FileSystem.SYSTEM.read(folder / "open.json") { readUtf8() } shouldNotContain "ada"
        }
    }

    @Test
    fun aPersistentStore_andATemporaryOneOfTheSameName_areTwoFiles() = runTest {
        appRun { factory ->
            val persistent = factory.createPersistent("a.json", TestSettingsSerializer)
            val draft = factory.draft("a.json")
            persistent.update { it.copy(launchCount = 1) }
            draft.update { it.copy(launchCount = 2) }

            draft.clear() shouldBe Result.Success(Unit)

            persistent.current().launchCount shouldBe 1
            draft.current() shouldBe TestSettings()
        }
    }
}