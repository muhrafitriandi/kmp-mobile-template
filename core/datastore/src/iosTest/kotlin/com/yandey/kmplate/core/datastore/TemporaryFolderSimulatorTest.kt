package com.yandey.kmplate.core.datastore

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.cinterop.ExperimentalForeignApi
import okio.FileSystem
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import kotlin.random.Random
import kotlin.test.Test

/** iOS keeps no list of what to back up: each folder says it itself. */
@OptIn(ExperimentalForeignApi::class)
class TemporaryFolderSimulatorTest {
    @Test
    fun theFolder_isCreated_andMarkedAsNotForTheBackup() {
        val folder = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "temporary_folder_test_${Random.nextLong()}"
        try {
            keepOutOfBackups(folder)

            FileSystem.SYSTEM.list(folder).shouldBeEmpty()
            val values = NSURL.fileURLWithPath(folder.toString()).resourceValuesForKeys(listOf(NSURLIsExcludedFromBackupKey), error = null)
            values?.get(NSURLIsExcludedFromBackupKey) shouldBe true
        } finally {
            FileSystem.SYSTEM.deleteRecursively(folder)
        }
    }
}