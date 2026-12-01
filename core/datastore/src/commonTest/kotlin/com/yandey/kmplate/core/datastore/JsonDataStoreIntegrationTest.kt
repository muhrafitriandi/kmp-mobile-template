package com.yandey.kmplate.core.datastore

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.Buffer
import okio.FileSystem
import okio.Path
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Real files on the device / simulator file system (excluded from host JVM runs by the `*IntegrationTest` filter). */
class JsonDataStoreIntegrationTest {
    private val file: Path = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "datastore_test_${Random.nextLong()}${DataStoreFiles.EXTENSION}"

    @AfterTest
    fun deleteFile() = FileSystem.SYSTEM.delete(file, mustExist = false)

    @Test
    fun aValueWritten_isReadBackByANewInstance() = runTest {
        val dispatchers = TestAppDispatchers(StandardTestDispatcher(testScheduler))
        createDataStore(TestSettingsSerializer, dispatchers) { file.toString() }.updateData { it.copy(themeMode = "DARK") }

        // Read the file itself: a second DataStore on the same file is not allowed while the first one is alive.
        val stored = FileSystem.SYSTEM.read(file) { readUtf8() }
        assertEquals("DARK", TestSettingsSerializer.readFrom(Buffer().writeUtf8(stored)).themeMode)
    }

    @Test
    fun aCorruptFile_resetsToDefaults() = runTest {
        FileSystem.SYSTEM.write(file) { writeUtf8("{ corrupt") }
        val dispatchers = TestAppDispatchers(StandardTestDispatcher(testScheduler))

        assertEquals(TestSettings(), createDataStore(TestSettingsSerializer, dispatchers) { file.toString() }.data.first())
    }

    @Test
    fun concurrentUpdates_areAppliedOneAfterAnother_noneIsLost() = runTest {
        val dispatchers = TestAppDispatchers(StandardTestDispatcher(testScheduler))
        val store = createDataStore(TestSettingsSerializer, dispatchers) { file.toString() }
        val updates = 50

        (1..updates).map { async { store.updateData { it.copy(launchCount = it.launchCount + 1) } } }.awaitAll()

        assertEquals(updates, store.data.first().launchCount)
    }
}